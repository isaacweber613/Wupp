package com.wa.beastclient.domain.backup

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import android.provider.DocumentsContract
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.wa.beastclient.core.service.OutboxStatus
import com.wa.beastclient.data.db.WaUiDatabase
import com.wa.beastclient.domain.accounts.AccountManager
import com.wa.beastclient.domain.accounts.normalizeAccountPhoneDigits
import org.json.JSONObject
import java.io.File
import java.io.FileNotFoundException
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Chats and media in one encrypted file.
 *
 * The WhatsApp login never goes in. It keeps changing with every message, so an old copy put back
 * would break the link.
 *
 * Restoring only adds: messages that are missing come back, and nothing already on the phone is
 * changed or removed. The whole file is unpacked and checked first, and the chats go in as one
 * step, so a wrong password, a damaged file or a full phone leaves everything as it was.
 */
object ChatBackup {
    const val MIN_PASSWORD = 8
    const val FILE_EXTENSION = "tealo"

    private const val INFO = "info.json"
    private const val CHATS = "chats.db"
    private const val FILES = "files/"
    private const val LINKS = "links/"
    private const val LINKS_DIR = "link_previews"
    private const val FORMAT = 1

    /** The only folders that are ever packed or unpacked. */
    private val MEDIA_FOLDERS = listOf("media", "vault", "stickers")

    data class Written(val files: Int)
    data class Restored(val messages: Int, val files: Int)

    fun fileName(date: String): String = "Tealo $date.$FILE_EXTENSION"

    // ---- Back up ----

    fun write(
        context: Context,
        target: Uri,
        password: CharArray,
        withMedia: Boolean,
        ownJid: String,
        onProgress: (done: Int, total: Int) -> Unit
    ): Written {
        val out = context.contentResolver.openOutputStream(target, "wt")
            ?: throw BackupException(BackupException.Kind.NO_ACCESS)
        try {
            return write(context, out, password, withMedia, ownJid, onProgress)
        } catch (e: Throwable) {
            // Half a backup is worse than none: it looks like one.
            runCatching { DocumentsContract.deleteDocument(context.contentResolver, target) }
            throw e
        }
    }

    internal fun write(
        context: Context,
        out: OutputStream,
        password: CharArray,
        withMedia: Boolean,
        ownJid: String,
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> }
    ): Written = out.use {
        val work = workDir(context, "backup")
        try {
            val chats = File(work, CHATS)
            copyChats(context, chats)
            val dataDir = AccountManager.dataDir(context)
            val files = if (withMedia) mediaFiles(context, dataDir) else emptyList()
            var packed = 0
            ZipOutputStream(BackupCipher.encrypt(out.buffered(), password)).use { zip ->
                // Photos, videos and voice notes are compressed already.
                zip.setLevel(1)
                zip.putNextEntry(ZipEntry(INFO))
                zip.write(
                    JSONObject()
                        .put("format", FORMAT)
                        .put("account", normalizeAccountPhoneDigits(ownJid))
                        .put("dataDir", dataDir.absolutePath)
                        .put("linksDir", File(context.filesDir, LINKS_DIR).absolutePath)
                        .toString().toByteArray()
                )
                zip.closeEntry()
                zip.putNextEntry(ZipEntry(CHATS))
                chats.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
                files.forEachIndexed { i, (name, file) ->
                    onProgress(i, files.size)
                    // Media can be cleared while this runs.
                    val input = try {
                        file.inputStream()
                    } catch (_: FileNotFoundException) {
                        return@forEachIndexed
                    }
                    zip.putNextEntry(ZipEntry(name))
                    input.use { it.copyTo(zip) }
                    zip.closeEntry()
                    packed++
                }
            }
            Written(packed)
        } finally {
            work.deleteRecursively()
        }
    }

    /** A finished copy of the chats, without the messages still waiting to be sent. */
    private fun copyChats(context: Context, target: File) {
        val db = WaUiDatabase.getInstance(context).openHelper.writableDatabase
        val live = AccountManager.roomDatabaseFile(context)
        // Nobody can write while this is open, so the file and its log belong together.
        db.beginTransaction()
        try {
            live.copyTo(target, overwrite = true)
            File("${live.path}-wal").takeIf { it.exists() }?.copyTo(File("${target.path}-wal"), overwrite = true)
        } finally {
            db.endTransaction()
        }
        SQLiteDatabase.openDatabase(target.path, null, SQLiteDatabase.OPEN_READWRITE).use { copy ->
            copy.rawQuery("PRAGMA journal_mode=DELETE", null).use { it.moveToFirst() }
            // Restored later, these would be sent a second time.
            copy.execSQL("DELETE FROM outbox")
            copy.execSQL("DELETE FROM messages WHERE delivery_status = ?", arrayOf(OutboxStatus.PENDING))
        }
    }

    private fun mediaFiles(context: Context, dataDir: File): List<Pair<String, File>> {
        fun under(root: File, prefix: String) =
            root.walkTopDown().filter { it.isFile && it.length() > 0L }
                .map { prefix + it.relativeTo(root).invariantSeparatorsPath to it }
        return MEDIA_FOLDERS.flatMap { under(File(dataDir, it), "$FILES$it/") } +
            under(File(context.filesDir, LINKS_DIR), LINKS)
    }

    // ---- Restore ----

    fun restore(
        context: Context,
        source: Uri,
        password: CharArray,
        ownJid: String,
        onProgress: (done: Int, total: Int) -> Unit
    ): Restored {
        val input = context.contentResolver.openInputStream(source)
            ?: throw BackupException(BackupException.Kind.NO_ACCESS)
        return restore(context, input, password, ownJid, onProgress)
    }

    internal fun restore(
        context: Context,
        input: InputStream,
        password: CharArray,
        ownJid: String,
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> }
    ): Restored = input.use {
        val work = workDir(context, "restore")
        try {
            unpack(input, password, work)
            val info = JSONObject(File(work, INFO).takeIf { it.exists() }?.readText() ?: damaged())
            if (info.optInt("format") > FORMAT) throw BackupException(BackupException.Kind.TOO_NEW)
            val from = info.optString("account")
            val own = normalizeAccountPhoneDigits(ownJid)
            if (from.isNotBlank() && own.isNotBlank() && from != own) {
                throw BackupException(BackupException.Kind.OTHER_ACCOUNT)
            }
            val chats = File(work, CHATS).takeIf { it.exists() } ?: damaged()
            upgrade(context, chats)

            val dataDir = AccountManager.dataDir(context)
            val linksDir = File(context.filesDir, LINKS_DIR)
            val files = moveFiles(File(work, FILES), dataDir, onProgress) + moveFiles(File(work, LINKS), linksDir) { _, _ -> }
            val messages = merge(context, chats) { path ->
                relocate(path, info.optString("dataDir"), dataDir) ?: relocate(path, info.optString("linksDir"), linksDir)
            }
            Restored(messages, files)
        } finally {
            work.deleteRecursively()
        }
    }

    private fun damaged(): Nothing = throw BackupException(BackupException.Kind.DAMAGED)

    private fun unpack(input: InputStream, password: CharArray, work: File) {
        val plain = BackupCipher.decrypt(input.buffered(), password)
        val zip = ZipInputStream(plain)
        while (true) {
            val name = (zip.nextEntry ?: break).name
            if (!isAllowed(name)) damaged()
            val target = File(work, name)
            target.parentFile?.mkdirs()
            target.outputStream().use { zip.copyTo(it) }
        }
        // The zip can end before the file does; only the very end shows that nothing is missing.
        val rest = ByteArray(8192)
        while (plain.read(rest) >= 0) Unit
    }

    /** Never outside the media folders, so a crafted file can't replace the login or settings. */
    internal fun isAllowed(name: String): Boolean {
        if (name == INFO || name == CHATS) return true
        val parts = name.split('/')
        if ('\\' in name || parts.any { it.isEmpty() || it == "." || it == ".." }) return false
        return name.startsWith(LINKS) || (name.startsWith(FILES) && parts.size > 2 && parts[1] in MEDIA_FOLDERS)
    }

    /** Brings chats from an older version up to today's, with the same steps an app update uses. */
    private fun upgrade(context: Context, chats: File) {
        val version = try {
            SQLiteDatabase.openDatabase(chats.path, null, SQLiteDatabase.OPEN_READONLY).use { it.version }
        } catch (e: android.database.sqlite.SQLiteException) {
            throw BackupException(BackupException.Kind.DAMAGED, e)
        }
        if (version > WaUiDatabase.VERSION) throw BackupException(BackupException.Kind.TOO_NEW)
        val room = Room.databaseBuilder(context, WaUiDatabase::class.java, chats.path)
            .addMigrations(*WaUiDatabase.ALL_MIGRATIONS)
            .setJournalMode(RoomDatabase.JournalMode.TRUNCATE)
            .build()
        try {
            room.openHelper.writableDatabase
        } finally {
            room.close()
        }
    }

    private fun moveFiles(from: File, to: File, onProgress: (Int, Int) -> Unit): Int {
        val files = from.walkTopDown().filter { it.isFile }.toList()
        var moved = 0
        files.forEachIndexed { i, file ->
            onProgress(i, files.size)
            val target = File(to, file.relativeTo(from).path)
            if (target.exists()) return@forEachIndexed
            target.parentFile?.mkdirs()
            if (!file.renameTo(target)) file.copyTo(target)
            moved++
        }
        return moved
    }

    private fun relocate(path: String, oldRoot: String, newRoot: File): String? =
        if (oldRoot.isNotBlank() && path.startsWith("$oldRoot/")) {
            File(newRoot, path.removePrefix("$oldRoot/")).absolutePath
        } else {
            null
        }

    /** Adds what is missing. One transaction: all of it or nothing. Returns the messages added. */
    private fun merge(context: Context, chats: File, relocate: (String) -> String?): Int {
        val room = WaUiDatabase.getInstance(context)
        val db = room.openHelper.writableDatabase
        var messages = 0
        SQLiteDatabase.openDatabase(chats.path, null, SQLiteDatabase.OPEN_READONLY).use { old ->
            db.beginTransaction()
            try {
                TABLES.forEach { table ->
                    val added = mergeTable(old, db, table, relocate)
                    if (table == "messages") messages = added
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
        room.invalidationTracker.refreshVersionsAsync()
        return messages
    }

    /** Everything but the search index (it follows the messages) and the queue of unsent ones. */
    internal val TABLES = listOf(
        "chats", "messages", "message_edits", "statuses", "presence_logs", "profile_history", "privacy_rules",
        "group_receipts", "contacts", "message_reactions", "polls", "poll_votes", "contact_usernames", "starred_messages"
    )

    /** Rows here have only a running number, so equal content is what makes two of them the same. */
    private val NUMBERED = setOf("message_edits", "presence_logs", "profile_history")
    private val PATHS = setOf("local_media_path", "avatar_path", "link_thumb_path")

    private fun mergeTable(old: SQLiteDatabase, db: SupportSQLiteDatabase, table: String, relocate: (String) -> String?): Int {
        old.rawQuery("SELECT * FROM `$table`", null).use { row ->
            val numbered = table in NUMBERED
            val columns = row.columnNames.indices.filter { !(numbered && row.getColumnName(it) == "id") }
            val names = columns.map { row.getColumnName(it) }
            val known = if (numbered) existingRows(db, table, names) else null
            val list = names.joinToString { "`$it`" }
            val insert = db.compileStatement(
                "INSERT OR IGNORE INTO `$table` ($list) VALUES (${names.joinToString { "?" }})"
            )
            // A message that is here without its photo gets the photo back.
            val addMedia = if (table == "messages") {
                db.compileStatement(
                    "UPDATE messages SET local_media_path = ? WHERE id = ? AND (local_media_path IS NULL OR local_media_path = '')"
                )
            } else {
                null
            }
            var added = 0
            while (row.moveToNext()) {
                val values = columns.map { i ->
                    val value = row.value(i)
                    if (row.getColumnName(i) in PATHS && value is String && value.isNotBlank()) {
                        val path = relocate(value) ?: value
                        // Not in the backup and not here: leave it empty, so the app offers to download it.
                        if (File(path).isAbsolute && !File(path).exists()) (if (row.getColumnName(i) == "link_thumb_path") "" else null) else path
                    } else {
                        value
                    }
                }
                if (known != null && !known.add(values)) continue
                insert.clearBindings()
                values.forEachIndexed { i, v ->
                    when (v) {
                        null -> insert.bindNull(i + 1)
                        is Long -> insert.bindLong(i + 1, v)
                        is Double -> insert.bindDouble(i + 1, v)
                        is ByteArray -> insert.bindBlob(i + 1, v)
                        else -> insert.bindString(i + 1, v.toString())
                    }
                }
                if (insert.executeInsert() != -1L) {
                    added++
                } else if (addMedia != null) {
                    val path = values[names.indexOf("local_media_path")] as? String ?: continue
                    addMedia.bindString(1, path)
                    addMedia.bindString(2, values[names.indexOf("id")].toString())
                    addMedia.executeUpdateDelete()
                }
            }
            return added
        }
    }

    private fun existingRows(db: SupportSQLiteDatabase, table: String, names: List<String>): HashSet<List<Any?>> {
        val rows = HashSet<List<Any?>>()
        db.query("SELECT ${names.joinToString { "`$it`" }} FROM `$table`").use { row ->
            while (row.moveToNext()) rows += names.indices.map { row.value(it) }
        }
        return rows
    }

    private fun Cursor.value(i: Int): Any? = when (getType(i)) {
        Cursor.FIELD_TYPE_NULL -> null
        Cursor.FIELD_TYPE_INTEGER -> getLong(i)
        Cursor.FIELD_TYPE_FLOAT -> getDouble(i)
        Cursor.FIELD_TYPE_BLOB -> getBlob(i)
        else -> getString(i)
    }

    /** Inside the app's own storage, on the same disk as the media, and never backed up by Android. */
    private fun workDir(context: Context, name: String): File =
        File(context.noBackupFilesDir, "chat_$name").apply {
            deleteRecursively()
            mkdirs()
        }
}
