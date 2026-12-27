package com.wa.beastclient.domain.storage

import android.app.Application
import com.wa.beastclient.data.db.MessageEntity
import com.wa.beastclient.data.db.StatusEntity
import com.wa.beastclient.data.db.WaDao
import com.wa.beastclient.data.db.WaUiDatabase
import com.wa.beastclient.domain.accounts.AccountManager
import kotlinx.coroutines.runBlocking
import org.junit.After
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
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class StorageSweepTest {
    private val context get() = RuntimeEnvironment.getApplication()
    private val dao: WaDao get() = WaUiDatabase.getInstance(context).waDao()
    private val day = 24L * 60L * 60L * 1000L
    private val now = System.currentTimeMillis()
    private var second = ""

    @Before
    fun setUp() {
        WaUiDatabase.closeAndResetInstance()
        AccountManager.init(context)
        AccountManager.setActiveAccount(context, AccountManager.DEFAULT_ACCOUNT_ID)
        second = AccountManager.createAccount(context, "Work").id
    }

    @After
    fun tearDown() {
        WaUiDatabase.closeAndResetInstance()
        AccountManager.setActiveAccount(context, AccountManager.DEFAULT_ACCOUNT_ID)
        AccountManager.accounts.value.filter { it.id != AccountManager.DEFAULT_ACCOUNT_ID }
            .forEach { AccountManager.removeInactiveAccount(context, it.id) }
    }

    private fun file(root: File, path: String, ageDays: Int = 3, size: Int = 10) = File(root, path).apply {
        parentFile!!.mkdirs()
        writeBytes(ByteArray(size))
        setLastModified(now - ageDays * day - 60_000)
    }

    private fun message(id: String, file: File? = null, chat: String = "c@s.whatsapp.net") = MessageEntity(
        id = id, chatJid = chat, senderJid = "s@s.whatsapp.net", timestamp = 1, msgType = "IMAGE", localMediaPath = file?.absolutePath
    )

    private fun <T> on(account: String, block: suspend () -> T): T {
        WaUiDatabase.closeAndResetInstance()
        AccountManager.setActiveAccount(context, account)
        return runBlocking { block() }
    }

    @Test
    fun onlyOldFilesNobodyUsesGo() {
        val main = AccountManager.dataDir(context, "default")
        val work = AccountManager.dataDir(context, second)
        val used = file(main, "media/out_hd_1.jpg")
        val original = file(main, "media/picked_1.jpg")
        val sending = file(main, "media/picked_2.jpg", ageDays = 0)
        val byId = file(main, "media/images/M1.jpg")
        val sound = file(main, "media/audio/M1__sound.ogg")
        val gone = file(main, "media/videos/OLDSTATUS.mp4")
        val thumb = file(main, "media/thumbs/GONE.jpg")
        val vault = file(main, "vault/viewonce/kept.jpg")
        val avatar = file(main, "media/avatars/x.jpg")
        val label = file(main, "media/private_labels/x.jpg")
        val workUsed = file(work, "media/images/W1.jpg")
        val workGone = file(work, "media/images/W2.jpg")
        val workLink = file(context.filesDir, "link_previews/W1.jpg")
        val linkGone = file(context.filesDir, "link_previews/GONE.jpg")
        on(second) { dao.upsertMessage(message("W1", workUsed)) }
        on("default") {
            dao.upsertMessage(message("M1"))
            dao.upsertMessage(message("M2", used))
        }

        StorageSweep.run(context, now)

        listOf(used, sending, byId, sound, vault, avatar, label, workUsed, workLink).forEach { assertTrue(it.path, it.exists()) }
        listOf(original, gone, thumb, workGone, linkGone).forEach { assertFalse(it.path, it.exists()) }
    }

    @Test
    fun aDamagedAccountStopsTheCleanupAndKeepsItsChats() {
        val original = file(AccountManager.dataDir(context, "default"), "media/picked_1.jpg")
        on("default") { dao.upsertMessage(message("M1")) }
        val chats = AccountManager.roomDatabaseFile(context, second).apply { writeText("not a database at all, but someone's chats") }
        assertTrue(runCatching { StorageSweep.run(context, now) }.isFailure)
        assertTrue(original.exists())
        assertTrue(chats.exists())
    }

    @Test
    fun anAccountWithoutChatsKeepsItsFiles() {
        val photo = file(AccountManager.dataDir(context, second), "media/images/A.jpg")
        on(second) { dao.getAllMediaPaths() }
        on("default") { dao.upsertMessage(message("M1")) }
        StorageSweep.run(context, now)
        assertTrue(photo.exists())
    }

    @Test
    fun scratchFilesGoButAWaitingPreviewAndAVoiceStatusStay() {
        val crop = file(context.cacheDir, "wupp_crop_1.jpg")
        val capture = file(context.cacheDir, "camera_captures/a.mp4")
        val foreign = file(context.cacheDir, "image_cache/1.0")
        val voice = file(context.cacheDir, "status_voice_1.ogg")
        on("default") { dao.upsertStatus(StatusEntity(id = "S1", senderJid = "me", timestamp = now, localMediaPath = voice.absolutePath)) }
        StorageSweep.run(context, now)
        assertFalse(crop.exists())
        assertFalse(capture.exists())
        assertTrue(foreign.exists())
        assertTrue(voice.exists())
        AppStorage.clearCache(context)
        assertFalse(foreign.exists())
        assertTrue(voice.exists())
    }

    @Test
    fun anExpiredStatusTakesItsPhotoUnlessAMessageUsesIt() = on("default") {
        val main = AccountManager.dataDir(context)
        val alone = file(main, "media/images/S1.jpg")
        val shared = file(main, "media/images/S2.jpg")
        val inVault = file(main, "vault/status/S3.jpg")
        listOf("S1" to alone, "S2" to shared, "S3" to inVault).forEach { (id, f) ->
            dao.upsertStatus(StatusEntity(id = id, senderJid = "a@s.whatsapp.net", timestamp = 1, localMediaPath = f.absolutePath))
        }
        dao.upsertMessage(message("M1", shared))
        purgeExpiredStatusesWithFiles(context, dao, now - day)
        assertFalse(alone.exists())
        assertTrue(shared.exists())
        assertTrue(inVault.exists())
        assertNull(dao.getStatusById("S1"))
    }

    @Test
    fun aDeletedChatTakesOnlyItsOwnFiles() = on("default") {
        val main = AccountManager.dataDir(context)
        val own = file(main, "media/images/A.jpg")
        val shared = file(main, "media/images/B.jpg")
        dao.upsertMessage(message("A", own))
        dao.upsertMessage(message("B", shared))
        dao.upsertMessage(message("C", shared, chat = "d@s.whatsapp.net"))
        deleteWithFiles(context, dao, dao.getMediaPathsForChat("c@s.whatsapp.net")) { dao.deleteMessagesForChat("c@s.whatsapp.net") }
        assertFalse(own.exists())
        assertTrue(shared.exists())
    }

    @Test
    fun everyAccountIsCountedAndTheClosedOneCanBeCleared() {
        val work = AccountManager.dataDir(context, second)
        val photo = file(work, "media/images/W1.jpg", size = 100)
        val once = file(work, "media/images/W2.jpg", size = 50)
        on(second) {
            dao.upsertMessage(message("W1", photo))
            dao.upsertMessage(message("W2", once).copy(isViewOnce = true))
        }
        on("default") { dao.upsertMessage(message("M1")) }
        val stats = AppStorage.stats(context).accounts.single { it.id == second }
        assertEquals(150L, stats.mediaBytes)
        assertEquals(FileTotal(1, 100L), stats.downloaded)
        assertEquals(100L, AppStorage.deleteDownloaded(context, second))
        assertFalse(photo.exists())
        assertTrue(once.exists())
        on(second) {
            assertNull(dao.getMessage("W1")!!.localMediaPath)
            assertEquals(once.absolutePath, dao.getMessage("W2")!!.localMediaPath)
        }
    }

    @Test
    fun aRemovedAccountLeavesNothingAndItsIdStartsClean() {
        val dir = AccountManager.dataDir(context, second)
        file(dir, "media/images/A.jpg")
        AccountManager.getScopedPreferences(context, "wupp_scheduled_messages", second).edit().putString("x", "y").commit()
        assertTrue(AccountManager.removeInactiveAccount(context, second))
        assertFalse(dir.exists())
        assertFalse(AccountManager.removedAccountsDir(context).exists())
        assertEquals(second, AccountManager.createAccount(context, "Again").id)
        assertTrue(AccountManager.getScopedPreferences(context, "wupp_scheduled_messages", second).all.isEmpty())
        // Cut off halfway: the next cleanup finishes it.
        val left = file(AccountManager.removedAccountsDir(context), "acc_9_1/media/images/B.jpg")
        AccountManager.deleteRemovedAccounts(context)
        assertFalse(left.exists())
    }

    @Test
    fun pathsAreComparedInsideTheAppFolder() {
        assertEquals(storageKey("/data/data/app/files/media/a.jpg"), storageKey("/data/user/0/app/files/media/a.jpg"))
        assertTrue(isVaultPath("/data/user/0/app/files/accounts/acc_2/vault/calls/a.wav"))
        assertFalse(isVaultPath("/data/user/0/app/files/media/files/vault/a.jpg"))
    }

    @Test
    fun `runs the first time and then once a day`() {
        val day = 24L * 60L * 60L * 1000L
        val now = 100L * day
        assertTrue(sweepDue(0L, now))
        assertFalse(sweepDue(now - day / 2, now))
        assertTrue(sweepDue(now - day - 1L, now))
        assertTrue(sweepDue(now + day, now))
    }
}
