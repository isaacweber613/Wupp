package com.wa.beastclient.widget

import android.app.Application
import com.wa.beastclient.data.db.ChatEntity
import com.wa.beastclient.domain.stealth.GlobalStealthConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class ChatWidgetTest {
    private fun chat(id: String, at: Long) =
        ChatEntity(jid = "$id@s.whatsapp.net", name = "Name $id", lastMessagePreview = "hello $id", lastMessageType = "TEXT", lastMessageTimestamp = at)

    private val chats = listOf(
        chat("1", 10).copy(isPinned = true), chat("2", 30),
        chat("3", 40).copy(isLocked = true), chat("4", 50).copy(isArchived = true), chat("5", 20)
    )

    private fun rows(privacy: GlobalStealthConfig = GlobalStealthConfig(), lock: Boolean = false) =
        ChatWidget.contentFor("me", chats, privacy, lock).rows

    @Test
    fun newestFirstWithoutLockedOrArchived() = assertEquals(listOf("Name 2", "Name 5", "Name 1"), rows().map { it.name })

    @Test
    fun appLockShowsNoChats() {
        assertTrue(rows(lock = true).isEmpty())
        assertTrue(ChatWidget.contentFor("me", chats, GlobalStealthConfig(), true).appLocked)
    }

    @Test
    fun followsThePrivacySettings() {
        assertEquals("hello 2", rows().first().preview)
        assertTrue(rows(GlobalStealthConfig(notifyShowPreview = false)).all { it.preview.isEmpty() })
        assertTrue(rows(GlobalStealthConfig(hideChatContactNames = true)).none { "Name" in it.name || it.preview.isNotEmpty() })
    }
}
