package com.wa.beastclient.core

import android.content.Intent
import android.media.AudioManager
import com.wa.beastclient.core.calling.RingSilencer
import com.wa.beastclient.core.service.WaRealtimeService
import com.wa.beastclient.core.update.WuppUpdater
import com.wa.beastclient.data.db.ChatEntity
import com.wa.beastclient.data.db.MessageEntity
import com.wa.beastclient.domain.contacts.AvatarRevisions
import com.wa.beastclient.ui.callsToClear
import com.wa.beastclient.ui.chatsToMarkRead
import com.wa.beastclient.ui.components.moveTrim
import com.wa.beastclient.ui.screens.avatarCacheKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Fixes that came from the support group. */
class SupportGroupTest {
    @Test
    fun readAllLeavesArchivedHiddenAndStatusAlone() {
        val chats = listOf(
            ChatEntity(jid = "1@s.whatsapp.net", name = "a", unreadCount = 2),
            ChatEntity(jid = "2@s.whatsapp.net", name = "b"),
            ChatEntity(jid = "3@s.whatsapp.net", name = "c", unreadCount = 1, isArchived = true),
            ChatEntity(jid = "4@s.whatsapp.net", name = "d", unreadCount = 1),
            ChatEntity(jid = "status@broadcast", name = "s", unreadCount = 5)
        )
        assertEquals(listOf("1@s.whatsapp.net"), chatsToMarkRead(chats, hiddenJids = setOf("4")))
    }

    @Test
    fun clearingCallsKeepsThoseOfHiddenChats() {
        fun call(id: String, chat: String) =
            MessageEntity(id = id, chatJid = chat, senderJid = chat, timestamp = 1L, msgType = "CALL")
        val calls = listOf(call("A", "1@s.whatsapp.net"), call("B", "4@s.whatsapp.net"))
        assertEquals(listOf("A"), callsToClear(calls, hiddenJids = setOf("4")))
    }

    @Test
    fun aKeySilencesTheRingButStartingItDoesNot() {
        val volume = "android.media.VOLUME_CHANGED_ACTION"
        assertTrue(RingSilencer.silencesRing(Intent.ACTION_SCREEN_OFF, -1, 0L))
        assertTrue(RingSilencer.silencesRing(volume, AudioManager.STREAM_RING, 5_000L))
        assertFalse(RingSilencer.silencesRing(volume, AudioManager.STREAM_RING, 0L))
        assertFalse(RingSilencer.silencesRing(volume, AudioManager.STREAM_MUSIC, 5_000L))
    }

    @Test
    fun viewOncePhotosNeverShowInANotification() {
        val photo = MessageEntity(
            id = "M", chatJid = "1@s.whatsapp.net", senderJid = "1@s.whatsapp.net", timestamp = 1L,
            msgType = "IMAGE", mimeType = "image/jpeg", localMediaPath = "/x.jpg"
        )
        assertTrue(WaRealtimeService.isNotificationPicture(photo))
        assertTrue(WaRealtimeService.isNotificationPicture(photo.copy(msgType = "STICKER", mimeType = "image/webp")))
        assertFalse(WaRealtimeService.isNotificationPicture(photo.copy(isViewOnce = true)))
        assertFalse(WaRealtimeService.isNotificationPicture(photo.copy(localMediaPath = null)))
    }

    @Test
    fun aReplacedPhotoGetsANewCacheKey() {
        val jid = "901@s.whatsapp.net"
        val before = avatarCacheKey(jid, "/a.jpg", AvatarRevisions.of(jid))
        AvatarRevisions.bump(jid)
        assertNotEquals(before, avatarCacheKey(jid, "/a.jpg", AvatarRevisions.of(jid)))
        assertEquals(1, AvatarRevisions.of("901:7@s.whatsapp.net"))
    }

    @Test
    fun aSkippedUpdateStaysQuietUntilTheNextOne() {
        assertFalse(WuppUpdater.mayPromptByItself("v1.1", "v1.1", dismissedInCurrentVisit = false))
        assertTrue(WuppUpdater.mayPromptByItself("v1.2", "v1.1", dismissedInCurrentVisit = false))
        assertTrue(WuppUpdater.mayPromptByItself("v1.1", null, dismissedInCurrentVisit = false))
        assertFalse(WuppUpdater.mayPromptByItself("v1.2", null, dismissedInCurrentVisit = true))
    }

    @Test
    fun theEndsOfACutStayInOrderAndInsideTheVideo() {
        assertEquals(2_000L..10_000L, moveTrim(0L..10_000L, true, 2_000L, 10_000L))
        assertEquals(9_000L..10_000L, moveTrim(0L..10_000L, true, 99_000L, 10_000L))
        assertEquals(0L..10_000L, moveTrim(3_000L..10_000L, true, -50L, 10_000L))
        assertEquals(3_000L..4_000L, moveTrim(3_000L..10_000L, false, 0L, 10_000L))
        assertEquals(3_000L..10_000L, moveTrim(3_000L..8_000L, false, 99_000L, 10_000L))
    }
}
