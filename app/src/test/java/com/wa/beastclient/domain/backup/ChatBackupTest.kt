package com.wa.beastclient.domain.backup

import android.app.Application
import com.wa.beastclient.data.db.ChatEntity
import com.wa.beastclient.data.db.MessageEntity
import com.wa.beastclient.data.db.WaDao
import com.wa.beastclient.data.db.WaUiDatabase
import com.wa.beastclient.domain.accounts.AccountManager
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipInputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class ChatBackupTest {
    private val context get() = RuntimeEnvironment.getApplication()
    private val password get() = "correct horse".toCharArray()
    private val own = "15550001111:3@s.whatsapp.net"
    private lateinit var dir: File
    private val dao: WaDao get() = WaUiDatabase.getInstance(context).waDao()

    @Before
    fun setUp() {
        WaUiDatabase.closeAndResetInstance()
        dir = AccountManager.dataDir(context)
    }

    @After
    fun tearDown() = WaUiDatabase.closeAndResetInstance()

    private fun message(id: String, body: String, path: String? = null, status: String = "READ") = MessageEntity(
        id = id, chatJid = "c@s.whatsapp.net", senderJid = "s@s.whatsapp.net", timestamp = 1, body = body,
        localMediaPath = path, deliveryStatus = status
    )

    private fun backUp(media: Boolean = true): ByteArray =
        ByteArrayOutputStream().also { ChatBackup.write(context, it, password, media, own) }.toByteArray()

    private fun restore(file: ByteArray, pass: CharArray = password, jid: String = own) =
        ChatBackup.restore(context, ByteArrayInputStream(file), pass, jid)

    private fun problem(block: () -> Unit): BackupException.Kind? = try {
        block()
        null
    } catch (e: BackupException) {
        e.kind
    }

    @Test
    fun bringsBackWhatIsMissingAndKeepsWhatIsHere() = runBlocking {
        val photo = File(dir, "media/p.jpg").apply { parentFile!!.mkdirs(); writeText("photo") }
        dao.upsertChat(ChatEntity(jid = "c@s.whatsapp.net", name = "Old name"))
        dao.upsertMessage(message("m1", "one", photo.absolutePath))
        dao.upsertMessage(message("m2", "two"))
        dao.upsertMessage(message("waiting", "not sent", status = "PENDING"))
        val file = backUp()

        dao.deleteMessageById("m1")
        dao.deleteMessageById("waiting")
        photo.delete()
        dao.upsertChat(ChatEntity(jid = "c@s.whatsapp.net", name = "New name"))
        dao.upsertMessage(message("m2", "two, changed"))
        dao.upsertMessage(message("m3", "newer"))

        assertEquals(1, restore(file).messages)
        assertEquals("one", dao.getMessage("m1")?.body)
        assertEquals("photo", File(dao.getMessage("m1")!!.localMediaPath!!).readText())
        assertEquals("two, changed", dao.getMessage("m2")?.body)
        assertEquals("newer", dao.getMessage("m3")?.body)
        assertEquals("New name", dao.getChat("c@s.whatsapp.net")?.name)
        // It would have been sent a second time.
        assertNull(dao.getMessage("waiting"))
        assertEquals(0, restore(file).messages)
    }

    @Test
    fun aPhotoThatIsNotInTheBackupCanBeDownloadedAgain() = runBlocking {
        val photo = File(dir, "media/q.jpg").apply { parentFile!!.mkdirs(); writeText("photo") }
        dao.upsertMessage(message("m1", "one", photo.absolutePath))
        val file = backUp(media = false)
        dao.deleteMessageById("m1")
        photo.delete()
        restore(file)
        assertNull(dao.getMessage("m1")!!.localMediaPath)
    }

    @Test
    fun theLoginNeverGoesIn() {
        File(dir, "wa_rust.db").writeText("secret login")
        File(dir, "accounts/x").apply { mkdirs() }.resolve("wa_rust.db").writeText("other login")
        File(dir, "media").mkdirs()
        File(dir, "media/a.jpg").writeText("a")
        val names = ArrayList<String>()
        ZipInputStream(BackupCipher.decrypt(ByteArrayInputStream(backUp()), password)).use { zip ->
            while (true) names += (zip.nextEntry ?: break).name
        }
        assertTrue("files/media/a.jpg" in names)
        assertFalse(names.any { "rust" in it })
    }

    @Test
    fun wrongPasswordDamageAndOtherAccountsChangeNothing() = runBlocking {
        dao.upsertMessage(message("m1", "one"))
        val file = backUp()
        dao.deleteMessageById("m1")
        assertEquals(BackupException.Kind.WRONG_PASSWORD, problem { restore(file, "something else".toCharArray()) })
        assertEquals(BackupException.Kind.OTHER_ACCOUNT, problem { restore(file, jid = "15559999999@s.whatsapp.net") })
        assertEquals(BackupException.Kind.DAMAGED, problem { restore(file.copyOf(file.size - 5)) })
        assertEquals(BackupException.Kind.NOT_A_BACKUP, problem { restore("hello, not a backup, just some text here".toByteArray()) })
        assertNull(dao.getMessage("m1"))
        assertFalse(File(context.noBackupFilesDir, "chat_restore").exists())
    }

    @Test
    fun onlyMediaFoldersCanBeWritten() {
        assertTrue(ChatBackup.isAllowed("files/media/avatars/a.jpg"))
        assertTrue(ChatBackup.isAllowed("links/a.jpg"))
        for (bad in listOf("files/wa_rust.db", "files/../wa_rust.db", "files/media/../../x", "../x", "files/accounts/a/b", "files/media\\..\\x", "x")) {
            assertFalse(bad, ChatBackup.isAllowed(bad))
        }
    }

    @Test
    fun everyTableIsEitherCopiedOrLeftOutOnPurpose() {
        val db = WaUiDatabase.getInstance(context).openHelper.writableDatabase
        val tables = ArrayList<String>()
        db.query("SELECT name FROM sqlite_master WHERE type = 'table'").use { while (it.moveToNext()) tables += it.getString(0) }
        val rest = tables.filterNot { it.startsWith("sqlite_") || it.startsWith("messages_fts") || it in setOf("android_metadata", "room_master_table", "outbox") }
        assertEquals(rest.sorted(), ChatBackup.TABLES.sorted())
    }

    @Test
    fun chunksCannotBeSwappedOrCut() {
        val plain = ByteArray(3 * (1 shl 20) + 77) { (it * 31).toByte() }
        val file = ByteArrayOutputStream().also { out -> BackupCipher.encrypt(out, password, rounds = 10).use { it.write(plain) } }.toByteArray()
        fun open(bytes: ByteArray) = BackupCipher.decrypt(ByteArrayInputStream(bytes), password).readBytes()
        assertArrayEquals(plain, open(file))
        val header = 8 + 1 + 4 + 16
        val chunk = 4 + (1 shl 20) + 16
        val swapped = file.copyOf().also {
            file.copyInto(it, header + chunk, header + 2 * chunk, header + 3 * chunk)
            file.copyInto(it, header + 2 * chunk, header + chunk, header + 2 * chunk)
        }
        assertEquals(BackupException.Kind.DAMAGED, problem { open(swapped) })
        assertEquals(BackupException.Kind.DAMAGED, problem { open(file.copyOf(header + 2 * chunk)) })
    }
}
