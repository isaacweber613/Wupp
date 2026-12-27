package com.wa.beastclient.domain.storage

import android.content.Context
import com.wa.beastclient.domain.accounts.AccountManager
import java.io.File

/** How many files, and how much space they take. */
data class FileTotal(val count: Int = 0, val bytes: Long = 0L)

data class AccountStorage(
    val id: String,
    val label: String,
    val isActive: Boolean,
    val dbBytes: Long,
    val mediaBytes: Long,
    /** What "delete downloaded media" would free here. */
    val downloaded: FileTotal = FileTotal()
) {
    val bytes: Long get() = dbBytes + mediaBytes
}

data class AppStorageStats(
    val accounts: List<AccountStorage> = emptyList(),
    /** Fonts, wallpapers, updates, logs and link previews: one set for all accounts. */
    val sharedBytes: Long = 0L,
    val tempCacheBytes: Long = 0L
) {
    val dbBytes: Long get() = accounts.sumOf { it.dbBytes }
    val mediaBytes: Long get() = accounts.sumOf { it.mediaBytes }
    val total: Long get() = accounts.sumOf { it.bytes } + sharedBytes + tempCacheBytes
}

private val MEDIA_DIRS = listOf("media", "vault", "stickers", "wa_vault")
private val DB_NAMES = listOf("wa_ui.db", "wa_rust.db", "wa_protocol.db")

internal fun isDatabaseFile(name: String): Boolean = DB_NAMES.any { name == it || name.startsWith("$it-") }

object AppStorage {
    fun stats(context: Context): AppStorageStats {
        AccountManager.init(context)
        val active = AccountManager.activeAccountId.value
        val accounts = AccountManager.accounts.value.map { account ->
            val dir = AccountManager.dataDir(context, account.id)
            AccountStorage(
                id = account.id,
                label = account.displayTitle,
                isActive = account.id == active,
                dbBytes = dir.listFiles().orEmpty().filter { it.isFile && isDatabaseFile(it.name) }.sumOf { it.length() },
                mediaBytes = MEDIA_DIRS.sumOf { folderBytes(File(dir, it)) },
                downloaded = runCatching { downloaded(context, account.id) }.getOrDefault(FileTotal())
            )
        }
        // Counted as "everything else", so nothing the app keeps can go missing from the total.
        val everything = folderBytes(context.filesDir) + folderBytes(context.noBackupFilesDir) +
            (context.getExternalFilesDir(null)?.let(::folderBytes) ?: 0L)
        return AppStorageStats(
            accounts = accounts,
            sharedBytes = (everything - accounts.sumOf { it.bytes }).coerceAtLeast(0L),
            tempCacheBytes = folderBytes(context.cacheDir)
        )
    }

    private fun downloaded(context: Context, accountId: String): FileTotal =
        AccountMediaDb.open(context, accountId) { db ->
            fileTotal(context, planDownloadedMediaCleanup(AccountMediaDb.mediaRefs(db), chatJid = null).files)
        } ?: FileTotal()

    internal fun fileTotal(context: Context, paths: Collection<String>): FileTotal {
        val sizes = paths.mapNotNull { path -> ownedFile(context, path)?.takeIf { it.isFile }?.length() }
        return FileTotal(sizes.size, sizes.sum())
    }

    /** "Delete downloaded media" for an account that isn't open. Same rules as for the open one. */
    fun deleteDownloaded(context: Context, accountId: String): Long =
        AccountMediaDb.open(context, accountId) { db ->
            val plan = planDownloadedMediaCleanup(AccountMediaDb.mediaRefs(db), chatJid = null)
            val freed = deleteFiles(context, plan.files)
            AccountMediaDb.forgetFiles(db, plan.messageIds)
            freed
        } ?: 0L

    internal fun deleteFiles(context: Context, paths: Collection<String>): Long = paths.sumOf { path ->
        val file = ownedFile(context, path)
        val size = file?.takeIf { it.isFile }?.length() ?: 0L
        if (file?.delete() == true) size else 0L
    }

    /** Empties the cache, but keeps what a waiting message or your own voice status still needs. */
    fun clearCache(context: Context): Long {
        AccountManager.init(context)
        val used = runCatching { StorageSweep.usedByAnyAccount(context) }.getOrDefault(emptySet())
        val root = context.cacheDir ?: return 0L
        var freed = 0L
        root.walkBottomUp().filter { it != root }.forEach { file ->
            val size = if (file.isFile) file.length() else 0L
            // A folder only goes once it is empty.
            if (storageKey(file.path) !in used && file.delete()) freed += size
        }
        return freed
    }
}
