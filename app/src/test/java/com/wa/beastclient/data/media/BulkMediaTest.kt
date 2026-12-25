package com.wa.beastclient.data.media

import com.wa.beastclient.data.db.MessageEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class BulkMediaTest {
    private fun msg(type: String, mime: String = "", viewOnce: Boolean = false) =
        MessageEntity(id = "1", chatJid = "c", senderJid = "s", timestamp = 0, msgType = type, mimeType = mime, isViewOnce = viewOnce)

    @Test
    fun takesMediaButNeverViewOnceOrText() {
        listOf("IMAGE", "VIDEO", "PTT", "AUDIO", "DOCUMENT").forEach { assertTrue(it, BulkMedia.canTake(msg(it))) }
        assertFalse(BulkMedia.canTake(msg("TEXT")))
        assertFalse(BulkMedia.canTake(msg("IMAGE", viewOnce = true)))
    }

    @Test
    fun voiceNoteGetsAReadableNameAndCleanType() {
        val voice = msg("PTT", "audio/ogg; codecs=opus")
        assertTrue(BulkMedia.nameOf(voice, File("abc.ogg")).matches(Regex("Voice \\d{4}-\\d\\d-\\d\\d \\d\\d\\.\\d\\d\\.\\d\\d\\.ogg")))
        assertEquals("audio/ogg", BulkMedia.mimeOf(voice, File("abc.ogg")))
    }

    @Test
    fun sameSecondDoesNotOverwrite() {
        val used = HashSet<String>()
        assertEquals("Voice 1.ogg", BulkMedia.uniqueName("Voice 1.ogg", used))
        assertEquals("Voice 1 (2).ogg", BulkMedia.uniqueName("Voice 1.ogg", used))
        assertEquals("Voice 1 (3).ogg", BulkMedia.uniqueName("Voice 1.ogg", used))
    }

    @Test
    fun shareTypeFitsEveryFile() {
        assertEquals("audio/ogg", BulkMedia.commonMime(listOf("audio/ogg", "audio/ogg")))
        assertEquals("image/*", BulkMedia.commonMime(listOf("image/png", "image/jpeg")))
        assertEquals("*/*", BulkMedia.commonMime(listOf("image/png", "audio/ogg")))
    }
}
