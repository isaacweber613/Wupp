package com.wa.beastclient.core.service

import android.app.Application
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.random.Random

/** Messages written offline wait in the outbox and go out under the id they were shown with. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class MessageOutboxTest {

    @Test
    fun everyKindOfQueuedSendSurvivesTheDatabaseRoundTrip() {
        val sends = listOf(
            OutboxSend.Text(
                chatJid = "123@s.whatsapp.net",
                text = "hi \"there\"\nnew line",
                quotedId = "3EB0Q",
                quotedSender = "456@s.whatsapp.net",
                quotedBody = "earlier",
                mentionsCsv = "789@s.whatsapp.net",
                ghostTyping = true,
                linkPreviewJson = """{"url":"https://example.com"}"""
            ),
            OutboxSend.Contact("g@g.us", "Ana", "BEGIN:VCARD\nFN:Ana\nEND:VCARD", "q", "s", "b"),
            OutboxSend.Location("123@s.whatsapp.net", 33.6844, 73.0479, "Park", "Main road", "https://maps", "", "", ""),
            OutboxSend.Media(
                chatJid = "123@s.whatsapp.net",
                filePath = "/data/media/a.jpg",
                mimeType = "image/jpeg",
                caption = "look",
                wireMode = "standard:viewonce",
                isVoiceNote = false,
                durationSec = 0,
                waveformCsv = "",
                width = 1080,
                height = 1920,
                thumbnailPath = "/cache/t.jpg"
            ),
            OutboxSend.Media(
                chatJid = "123@s.whatsapp.net",
                filePath = "/data/media/v.ogg",
                mimeType = "audio/ogg; codecs=opus",
                caption = "",
                wireMode = "original",
                isVoiceNote = true,
                durationSec = 7,
                waveformCsv = "1,2,3"
            ),
            // Forwards keep their forward count and the message whose server copy they reuse.
            OutboxSend.Text(chatJid = "123@s.whatsapp.net", text = "fwd", forwardingScore = 0),
            OutboxSend.Contact("g@g.us", "Ana", "BEGIN:VCARD", forwardingScore = 3),
            OutboxSend.Media(
                chatJid = "123@s.whatsapp.net",
                filePath = "/data/media/b.jpg",
                mimeType = "image/jpeg",
                caption = "",
                wireMode = "original",
                isVoiceNote = false,
                durationSec = 0,
                waveformCsv = "",
                forwardingScore = 127,
                reuseMediaFromId = "3EB0SOURCE"
            )
        )
        for (send in sends) {
            assertEquals(send, OutboxSend.fromJson(send.kind, send.toJson()))
        }
    }

    @Test
    fun rowsQueuedBeforeForwardMarksAreNotForwards() {
        val old = OutboxSend.fromJson(OutboxSend.KIND_TEXT, """{"chatJid":"x","text":"hi"}""") as OutboxSend.Text
        assertEquals(com.wa.bridge.whatsbridge.Whatsbridge.NOT_FORWARDED, old.forwardingScore)
        val media = OutboxSend.fromJson(
            OutboxSend.KIND_MEDIA,
            """{"chatJid":"x","filePath":"/a.jpg"}"""
        ) as OutboxSend.Media
        assertEquals("", media.reuseMediaFromId)
    }

    @Test
    fun unreadableRowsComeBackAsNull() {
        assertNull(OutboxSend.fromJson("STICKER_PACK", """{"chatJid":"x"}"""))
        assertNull(OutboxSend.fromJson(OutboxSend.KIND_TEXT, "not json"))
        assertNull(OutboxSend.fromJson(OutboxSend.KIND_TEXT, """{"chatJid":"x"}"""))
    }

    @Test
    fun offlineIdsLookLikeTheEnginesOwn() {
        val id = MessageOutbox.fallbackMessageId(Random(7))
        assertEquals(22, id.length)
        assertTrue(id.startsWith("3EB0"))
        assertTrue(id.all { it in "0123456789ABCDEF" })
    }

    @Test
    fun aDroppedConnectionNeverCountsAsATry() {
        assertEquals(SendFailure.ConnectionLost, classifySendFailure(previousAttempts = 2, stillConnected = false))
    }

    @Test
    fun turnedDownWhileConnectedGivesUpOnTheThirdTry() {
        assertEquals(SendFailure.Rejected(1, giveUp = false), classifySendFailure(0, stillConnected = true))
        // Not allowed to write to new people: never tried again on its own.
        assertEquals(SendFailure.Rejected(1, giveUp = true), classifySendFailure(0, stillConnected = true, RefusedByServer("463")))
        assertEquals(SendFailure.Rejected(1, giveUp = false), classifySendFailure(0, stillConnected = true, RefusedByServer("421")))
        assertEquals(SendFailure.Rejected(2, giveUp = false), classifySendFailure(1, stillConnected = true))
        assertEquals(SendFailure.Rejected(3, giveUp = true), classifySendFailure(2, stillConnected = true))
    }

    @Test
    fun rowsAreDroppedOnceTheirMessageIsGoneOrAlreadyDelivered() {
        assertEquals(QueuedRowAction.DROP, resolveQueuedRowAction(null))
        assertEquals(QueuedRowAction.DROP, resolveQueuedRowAction("SENT"))
        assertEquals(QueuedRowAction.DROP, resolveQueuedRowAction("DELIVERED"))
        assertEquals(QueuedRowAction.DROP, resolveQueuedRowAction("READ"))
        assertEquals(QueuedRowAction.SEND, resolveQueuedRowAction(OutboxStatus.PENDING))
        assertEquals(QueuedRowAction.WAIT_FOR_RETRY, resolveQueuedRowAction(OutboxStatus.FAILED))
    }

    @Test
    fun retriesAndBacklogArePacedNotBurst() {
        assertEquals(5_000L, retryDelayMs(1))
        assertEquals(15_000L, retryDelayMs(2))
        val random = Random(1)
        repeat(200) {
            val gap = backlogGapMs(random)
            assertTrue("gap $gap", gap in 400L..899L)
        }
    }

    @Test
    fun callNetworkEventsTravelOnTheCallChannel() {
        assertEquals(RealtimeEventRoute.CALL, resolveEventChannelRoute("CALL_NETWORK"))
    }

    @Test
    fun aRefusalFasterThanTheSendItselfStillCounts() = kotlinx.coroutines.runBlocking {
        var kept = false
        val code = MessageOutbox.sendForRefusal(
            send = { MessageOutbox.onServerAnswer("vote1", "479"); "vote1" },
            sent = { kept = true }
        )
        assertEquals("479", code)
        assertTrue(kept)
    }

    @Test
    fun aRefusalAfterTheSendCountsAndAnAcceptedOneIsNull() = kotlinx.coroutines.runBlocking {
        assertEquals("400", MessageOutbox.sendForRefusal({ "vote2" }) { MessageOutbox.onServerAnswer("vote2", "400") })
        assertNull(MessageOutbox.sendForRefusal({ "vote3" }) { MessageOutbox.onServerAnswer("vote3", "") })
    }

    private fun row(id: String, chat: String, kind: String) =
        com.wa.beastclient.data.db.OutboxEntity(messageId = id, chatJid = chat, kind = kind, payloadJson = "{}", createdAt = 0L)

    @Test
    fun aLongUploadDoesNotHoldUpOtherChatsButKeepsTheOrderInItsOwn() {
        val rows = listOf(
            row("video", "ann", OutboxSend.KIND_MEDIA),
            row("annText", "ann", OutboxSend.KIND_TEXT),
            row("bobText", "bob", OutboxSend.KIND_TEXT),
            row("bobPhoto", "bob", OutboxSend.KIND_MEDIA)
        )
        fun next(lane: OutboxLane, closed: Set<String> = emptySet(), passed: Set<String> = emptySet()) =
            nextInLane(rows, lane, closed, passed)?.messageId
        assertEquals("video", next(OutboxLane.MEDIA))
        assertEquals("bobText", next(OutboxLane.QUICK))
        // Ann's video is uploading, or was turned down: her text waits.
        assertEquals("bobText", next(OutboxLane.QUICK, closed = setOf("ann")))
        // Marked not sent: her text goes on without it.
        assertEquals("annText", next(OutboxLane.QUICK, passed = setOf("video")))
        assertEquals("bobPhoto", next(OutboxLane.MEDIA, passed = setOf("video", "bobText")))
        assertNull(next(OutboxLane.MEDIA, closed = setOf("ann", "bob")))
    }

    @Test
    fun aVoiceNoteGoesWithTheTexts() {
        val note = OutboxSend.Media("a@s.whatsapp.net", "/x/a.ogg", "audio/ogg", "", "auto", true, 3L, "")
        assertEquals(OutboxLane.QUICK, laneOf(note.kind, note.toJson()))
        // Words in a caption don't count.
        val file = note.copy(isVoiceNote = false, caption = "\"isVoiceNote\":true")
        assertEquals(OutboxLane.MEDIA, laneOf(file.kind, file.toJson()))
    }

    @Test
    fun aPhotoThatStillHasToBeShrunkRemembersHow() {
        val send = OutboxSend.Media(
            "a@s.whatsapp.net", "/x/a.jpg", "image/jpeg", "hi", "hd", false, 0L, "",
            prepare = OutboxSend.Media.Prepare(com.wa.beastclient.data.media.OutboundQualityMode.HD, viewOnce = true)
        )
        assertEquals(send, OutboxSend.fromJson(send.kind, send.toJson()))
        val ready = send.copy(prepare = null, originalPath = "/m/picked_1.mov")
        assertEquals(ready, OutboxSend.fromJson(ready.kind, ready.toJson()))
        assertTrue(classifySendFailure(0, true, CannotPrepare("x")) == SendFailure.Rejected(1, giveUp = true))
    }
}
