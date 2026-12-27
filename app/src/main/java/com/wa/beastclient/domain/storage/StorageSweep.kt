package com.wa.beastclient.domain.storage

import android.content.Context
import android.util.Log
import com.wa.beastclient.data.db.StatusEntity
import com.wa.beastclient.data.db.WaDao
import com.wa.beastclient.data.db.WaUiDatabase
import com.wa.beastclient.data.media.MediaThumbs
import com.wa.beastclient.domain.accounts.AccountManager
import com.wa.beastclient.ui.camera.CameraUiLogic
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** A file on disk, reduced to what decides whether it is a leftover. */
internal data class DiskFile(val path: String, val name: String, val modifiedMs: Long)

/** The message a downloaded file or preview was saved for: `<id>.jpg`, `<id>__sound.ogg`, `<id>.jpg.part`. */
internal fun ownerIds(fileName: String): List<String> {
    val base = fileName.removeSuffix(".part").removeSuffix(".tmp")
    // Ids may hold a dot themselves, so both readings count.
    return listOf(base, base.substringBeforeLast('.')).map { it.removeSuffix("__sound") }.distinct()
}

/**
 * Files nothing points at: no chat, status, person or waiting message in any account uses the path
 * ([used]), none has the id the file is named after ([knownIds]), and it is a day old, the age at
 * which the app already treats camera files as leftovers. A send or download in progress is younger.
 */
internal fun orphanFiles(files: List<DiskFile>, used: Set<String>, nowMs: Long, knownIds: (Set<String>) -> Set<String>): List<DiskFile> {
    val unused = files.filter {
        CameraUiLogic.isStaleCapture(it.modifiedMs, nowMs) &&
            storageKey(it.path) !in used && storageKey(it.path.removeSuffix(".txt")) !in used
    }
    if (unused.isEmpty()) return emptyList()
    val known = knownIds(unused.flatMapTo(HashSet()) { ownerIds(it.name) })
    return unused.filter { file -> ownerIds(file.name).none { it in known } }
}

/** Our own scratch files in the cache folder, by the names the app gives them. Other files there are not ours. */
internal fun isScratchName(name: String): Boolean =
    SCRATCH_PREFIXES.any(name::startsWith) || (name.startsWith("chat_") && name.endsWith(".txt"))

private val SCRATCH_PREFIXES = listOf(
    "wupp_outbound_", "wupp_crop_", "status_post_", "status_voice_", "status_layout_", "video_part_", "outthumb_"
)
private val SCRATCH_DIRS = listOf("camera_captures", "bulk_share", "doc_preview", "shared_contacts", "shared_logs")

/** Folders where every file belongs to one message or status. The vault, stickers you made and avatars are not here. */
private val MESSAGE_MEDIA_DIRS = listOf(
    "media", "media/images", "media/videos", "media/audio", "media/stickers", "media/documents", "media/files",
    "media/thumbs", "media/sticker_thumbs"
)

/** Due when it never ran, a day after the last run, or when the clock was set back. */
internal fun sweepDue(lastRunMs: Long, nowMs: Long): Boolean =
    lastRunMs <= 0L || lastRunMs > nowMs || CameraUiLogic.isStaleCapture(lastRunMs, nowMs)

object StorageSweep {
    private const val TAG = "StorageSweep"
    private const val PREFS = "wupp_storage_sweep"
    private const val KEY_LAST_RUN = "last_run_ms"
    private const val LINK_PREVIEWS = "link_previews"
    private val running = Mutex()

    /** Removes leftovers, at most once a day. Phone-only. */
    suspend fun runIfDue(context: Context) = withContext(Dispatchers.IO) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        // Leftovers only count after a day, so looking more often finds nothing new.
        val last = prefs.getLong(KEY_LAST_RUN, 0L)
        if (!sweepDue(last, now)) return@withContext
        if (!running.tryLock()) return@withContext
        try {
            WaUiDatabase.getInstance(context).waDao().shortenHugeMessages()
            val freed = run(context, now)
            prefs.edit().putLong(KEY_LAST_RUN, now).apply()
            if (freed > 0L) com.wa.beastclient.core.logging.AppLogManager.log("INFO", TAG, "Removed $freed bytes of leftover files")
        } catch (t: Exception) {
            Log.w(TAG, "leftover sweep stopped: ${t.message}")
        } finally {
            running.unlock()
        }
    }

    internal fun run(context: Context, now: Long): Long {
        AccountManager.init(context)
        var freed = AccountManager.deleteRemovedAccounts(context)
        freed += sweepInstalledUpdates(context)
        freed += sweepAbandonedBackupWork(context, now)
        // If any account can't be read, what it uses is unknown: this throws and nothing below is touched.
        val used = usedByAnyAccount(context)
        freed += sweepScratch(context, used, now)
        freed += sweepMedia(context, used, now)
        return freed
    }

    /** What every account's chats use. Throws when one of them can't be read. */
    internal fun usedByAnyAccount(context: Context): Set<String> {
        val used = HashSet<String>()
        AccountManager.accounts.value.forEach { account ->
            AccountMediaDb.open(context, account.id) { used += AccountMediaDb.usedFiles(it) }
            used += favoriteStickerFiles(AccountManager.dataDir(context, account.id))
        }
        return used
    }

    /** A favourite normally has its own copy, but points at the chat's file if copying failed. */
    internal fun favoriteStickerFiles(dataDir: File): List<String> {
        val text = File(dataDir, "stickers/favorites/manifest.json").takeIf { it.isFile }?.readText()?.trim().orEmpty()
        val paths = ArrayList<String>()
        fun collect(value: Any?) {
            when (value) {
                is JSONObject -> value.keys().forEach { collect(value.opt(it)) }
                is JSONArray -> for (i in 0 until value.length()) collect(value.opt(i))
                is String -> if (value.startsWith("/")) paths += storageKey(value)
            }
        }
        if (text.startsWith("[")) collect(JSONArray(text)) else if (text.startsWith("{")) collect(JSONObject(text))
        return paths
    }

    private fun sweepMedia(context: Context, used: Set<String>, now: Long): Long {
        // An account without any chats may have lost them, and a backup can still bring them back.
        val withChats = AccountManager.accounts.value.map { it.id }.filter { id ->
            AccountMediaDb.open(context, id) { db ->
                db.rawQuery("SELECT 1 FROM messages LIMIT 1", null).use { it.moveToFirst() }
            } == true
        }
        val files = withChats.flatMap { id -> MESSAGE_MEDIA_DIRS.flatMap { filesIn(File(AccountManager.dataDir(context, id), it)) } } +
            // One folder for all accounts, so it can only be judged when every account has its chats.
            if (withChats.size == AccountManager.accounts.value.size) filesIn(File(context.filesDir, LINK_PREVIEWS)) else emptyList()
        return orphanFiles(files, used, now) { ids -> idsInAnyAccount(context, ids) }.sumOf { deleteFile(File(it.path)) }
    }

    private fun idsInAnyAccount(context: Context, wanted: Set<String>): Set<String> {
        val found = HashSet<String>()
        AccountManager.accounts.value.forEach { account ->
            AccountMediaDb.open(context, account.id) { db ->
                AccountMediaDb.forEachId(db) { id -> MediaThumbs.safeName(id).let { if (it in wanted) found += it } }
            }
        }
        return found
    }

    private fun sweepScratch(context: Context, used: Set<String>, now: Long): Long {
        val files = filesIn(context.cacheDir).filter { isScratchName(it.name) } +
            SCRATCH_DIRS.flatMap { filesIn(File(context.cacheDir, it)) }
        return files.filter { CameraUiLogic.isStaleCapture(it.modifiedMs, now) && storageKey(it.path) !in used }
            .sumOf { deleteFile(File(it.path)) }
    }

    /** The app was updated after this file was downloaded, so it has done its job. */
    private fun sweepInstalledUpdates(context: Context): Long {
        val updatedAt = context.packageManager.getPackageInfo(context.packageName, 0).lastUpdateTime
        return filesIn(File(context.filesDir, "updates")).filter { it.modifiedMs < updatedAt }.sumOf { deleteFile(File(it.path)) }
    }

    /** A backup or restore cut off halfway leaves its working copy, which can be as large as all the media. */
    private fun sweepAbandonedBackupWork(context: Context, now: Long): Long =
        listOf("chat_backup", "chat_restore").map { File(context.noBackupFilesDir, it) }
            .filter { dir -> dir.isDirectory && dir.walkTopDown().all { CameraUiLogic.isStaleCapture(it.lastModified(), now) } }
            .sumOf { dir -> folderBytes(dir).also { dir.deleteRecursively() } }

    private fun filesIn(dir: File): List<DiskFile> =
        dir.listFiles()?.filter { it.isFile }?.map { DiskFile(it.absolutePath, it.name, it.lastModified()) }.orEmpty()

    private fun deleteFile(file: File): Long {
        val size = file.length()
        return if (file.delete()) size else 0L
    }
}

internal fun folderBytes(dir: File): Long = dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }

/**
 * Runs [delete], which removes messages or statuses, then deletes the files only they used.
 * [paths] are the files they had before. Files in the Media Vault stay: those go by hand.
 */
internal suspend fun deleteWithFiles(context: Context, dao: WaDao, paths: List<String>, delete: suspend () -> Unit) {
    delete()
    if (paths.isEmpty()) return
    val stillUsed = dao.getAllMediaPaths().mapTo(HashSet(), ::storageKey)
    // A favorite sticker whose own copy failed still points at the chat's file.
    // When that list can't be read, nothing is deleted.
    val favorites = runCatching {
        AccountManager.accounts.value.flatMap { StorageSweep.favoriteStickerFiles(AccountManager.dataDir(context, it.id)) }
    }.getOrElse { return }
    stillUsed += favorites
    paths.distinct().filter { storageKey(it) !in stillUsed && !isVaultPath(it) }.forEach { path ->
        runCatching { ownedFile(context, path)?.delete() }
    }
}

internal fun isVaultPath(path: String): Boolean = Regex("^files/(accounts/[^/]+/)?vault/").containsMatchIn(storageKey(path))

/** Statuses past the time you keep them: the entries, their previews and their photos and videos. */
suspend fun purgeExpiredStatusesWithFiles(context: Context, dao: WaDao, cutoffMs: Long) {
    val expired: List<StatusEntity> = dao.getExpiredStatuses(cutoffMs)
    if (expired.isEmpty()) return
    deleteWithFiles(context, dao, expired.mapNotNull { it.localMediaPath?.takeIf(String::isNotBlank) }) {
        dao.purgeExpiredStatusesWithReceipts(cutoffMs)
    }
    expired.forEach { MediaThumbs.delete(context, it.id) }
}
