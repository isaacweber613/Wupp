package com.wa.beastclient.data.db

import android.app.Application
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

/** With no wipe-and-start-over left, every version needs a way up to today's. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class MigrationChainTest {
    private val schemaDir = File("schemas/com.wa.beastclient.data.db.WaUiDatabase")

    @Test
    fun noStepIsMissing() {
        assertEquals(
            (1 until WaUiDatabase.VERSION).map { it to it + 1 },
            WaUiDatabase.ALL_MIGRATIONS.map { it.startVersion to it.endVersion }
        )
    }

    /** Every saved schema upgrades to today's shape (Room checks it on open) and keeps its rows. */
    @Test
    fun everySavedVersionOpensWithItsChats() {
        val context = RuntimeEnvironment.getApplication()
        val versions = schemaDir.listFiles()!!.mapNotNull { it.nameWithoutExtension.toIntOrNull() }.sorted()
        for (version in versions) {
            val file = context.getDatabasePath("chain_$version.db").apply { parentFile?.mkdirs(); delete() }
            SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
                val schema = JSONObject(File(schemaDir, "$version.json").readText()).getJSONObject("database")
                createFromSchema(db, schema)
                insertRow(db, "chats", mapOf("jid" to "c@s.whatsapp.net", "name" to "C"))
                insertRow(db, "messages", mapOf("id" to "m1", "chat_jid" to "c@s.whatsapp.net", "body" to "hello"))
                db.version = version
            }
            val room = Room.databaseBuilder(context, WaUiDatabase::class.java, file.absolutePath)
                .addMigrations(*WaUiDatabase.ALL_MIGRATIONS).allowMainThreadQueries().build()
            try {
                room.openHelper.writableDatabase.query("SELECT body, (SELECT name FROM chats) FROM messages").use {
                    it.moveToFirst()
                    assertEquals("from $version", "hello" to "C", it.getString(0) to it.getString(1))
                }
            } finally {
                room.close()
                file.delete()
            }
        }
    }

    /** An older app over newer data stops with an error and leaves the file alone. */
    @Test
    fun newerDataIsNeverWiped() {
        val context = RuntimeEnvironment.getApplication()
        val file = context.getDatabasePath("newer.db").apply { parentFile?.mkdirs(); delete() }
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            db.execSQL("CREATE TABLE keep (x TEXT)")
            db.execSQL("INSERT INTO keep VALUES ('safe')")
            db.version = WaUiDatabase.VERSION + 1
        }
        val room = Room.databaseBuilder(context, WaUiDatabase::class.java, file.absolutePath)
            .addMigrations(*WaUiDatabase.ALL_MIGRATIONS).allowMainThreadQueries().build()
        assertThrows(Exception::class.java) { room.openHelper.writableDatabase }
        room.close()
        SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY).use { db ->
            db.rawQuery("SELECT x FROM keep", null).use { it.moveToFirst(); assertEquals("safe", it.getString(0)) }
        }
        file.delete()
    }

    private fun insertRow(db: SQLiteDatabase, table: String, given: Map<String, String>) {
        val names = ArrayList<String>()
        val values = ArrayList<Any>()
        db.rawQuery("PRAGMA table_info(`$table`)", null).use { c ->
            while (c.moveToNext()) {
                val name = c.getString(1)
                val value: Any? = given[name] ?: if (c.getInt(3) == 1 && c.isNull(4)) (if (c.getString(2) == "INTEGER") 0 else "") else null
                if (value != null) {
                    names += name
                    values += value
                }
            }
        }
        db.execSQL("INSERT INTO $table (${names.joinToString()}) VALUES (${names.joinToString { "?" }})", values.toTypedArray())
    }

    private fun createFromSchema(db: SQLiteDatabase, schema: JSONObject) {
        val entities = schema.getJSONArray("entities")
        for (i in 0 until entities.length()) {
            val e = entities.getJSONObject(i)
            val name = e.getString("tableName")
            db.execSQL(e.getString("createSql").replace("\${TABLE_NAME}", name))
            val indices = e.optJSONArray("indices") ?: JSONArray()
            for (j in 0 until indices.length()) db.execSQL(indices.getJSONObject(j).getString("createSql").replace("\${TABLE_NAME}", name))
            val triggers = e.optJSONArray("contentSyncTriggers") ?: JSONArray()
            for (j in 0 until triggers.length()) db.execSQL(triggers.getString(j))
        }
        val setup = schema.getJSONArray("setupQueries")
        for (i in 0 until setup.length()) db.execSQL(setup.getString(i))
    }
}
