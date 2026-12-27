package com.wa.beastclient.domain.storage

import android.content.Context
import android.database.DatabaseErrorHandler
import android.database.sqlite.SQLiteDatabase
import com.wa.beastclient.data.db.MessageMediaRef
import com.wa.beastclient.domain.accounts.AccountManager
import org.json.JSONObject
import java.io.File

/**
 * Reads which files the chats of any account use, also of an account that isn't open right now
 * (Room only ever has the active one open).
 */
internal object AccountMediaDb {
    /** Android's own handler deletes a database it thinks is damaged. These are people's chats, so never do that. */
    private val keepDamagedFile = DatabaseErrorHandler { }

    /** The mode Room uses. Without the flag Android would try to switch the file to another one. */
    private const val WAL_READWRITE = SQLiteDatabase.OPEN_READWRITE or SQLiteDatabase.ENABLE_WRITE_AHEAD_LOGGING

    /** Null when this account has no chats file yet. Throws when it can't be read. */
    fun <T> open(context: Context, accountId: String, block: (SQLiteDatabase) -> T): T? {
        val file = AccountManager.roomDatabaseFile(context, accountId)
        if (!file.isFile) return null
        return SQLiteDatabase.openDatabase(file.path, null, WAL_READWRITE, keepDamagedFile).use(block)
    }

    private const val FILE_COLUMNS =
        "SELECT local_media_path FROM messages UNION ALL SELECT link_thumb_path FROM messages " +
            "UNION ALL SELECT local_media_path FROM statuses UNION ALL SELECT avatar_path FROM chats " +
            "UNION ALL SELECT avatar_path FROM contacts UNION ALL SELECT avatar_path FROM profile_history"

    /** Every file the chats, statuses, people and waiting messages point at, as [storageKey]s. */
    fun usedFiles(db: SQLiteDatabase): Set<String> {
        val used = HashSet<String>()
        db.rawQuery(FILE_COLUMNS, null).use { row ->
            while (row.moveToNext()) row.getString(0)?.takeIf { it.isNotBlank() }?.let { used += storageKey(it) }
        }
        db.rawQuery("SELECT payload_json FROM outbox", null).use { row ->
            while (row.moveToNext()) {
                val send = JSONObject(row.getString(0))
                listOf("filePath", "thumbnailPath").forEach { name ->
                    send.optString(name).takeIf { it.isNotBlank() }?.let { used += storageKey(it) }
                }
            }
        }
        return used
    }

    /** Ids of all messages and statuses, one at a time: there can be hundreds of thousands. */
    fun forEachId(db: SQLiteDatabase, block: (String) -> Unit) {
        db.rawQuery("SELECT id FROM messages UNION ALL SELECT id FROM statuses", null).use { row ->
            while (row.moveToNext()) row.getString(0)?.let(block)
        }
    }

    fun mediaRefs(db: SQLiteDatabase): List<MessageMediaRef> = db.rawQuery(
        "SELECT id, chat_jid, local_media_path, is_view_once, is_deleted_by_sender, msg_type FROM messages " +
            "WHERE local_media_path IS NOT NULL AND local_media_path != ''",
        null
    ).use { row ->
        buildList {
            while (row.moveToNext()) {
                add(MessageMediaRef(row.getString(0), row.getString(1), row.getString(2), row.getInt(3) != 0, row.getInt(4) != 0, row.getString(5)))
            }
        }
    }

    fun forgetFiles(db: SQLiteDatabase, messageIds: List<String>) {
        db.beginTransaction()
        try {
            db.compileStatement("UPDATE messages SET local_media_path = NULL WHERE id = ?").use { update ->
                messageIds.forEach {
                    update.bindString(1, it)
                    update.executeUpdateDelete()
                }
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }
}

/**
 * The same file can be written as /data/data/… or /data/user/0/…, so files are compared by the
 * part after the app's own folder.
 */
internal fun storageKey(path: String): String {
    // Unit tests run on Windows too.
    val clean = path.replace('\\', '/')
    return when {
        "/files/" in clean -> "files/" + clean.substringAfter("/files/")
        "/cache/" in clean -> "cache/" + clean.substringAfter("/cache/")
        else -> clean
    }
}

/** [path] as a file, only when it sits inside the app's own storage; nothing else may ever be deleted. */
internal fun ownedFile(context: Context, path: String): File? = runCatching {
    val file = File(path).canonicalFile
    val roots = listOfNotNull(context.filesDir?.parentFile, context.getExternalFilesDir(null)?.parentFile)
        .map { it.canonicalPath + File.separator }
    file.takeIf { f -> roots.any { f.path.startsWith(it) } }
}.getOrNull()
