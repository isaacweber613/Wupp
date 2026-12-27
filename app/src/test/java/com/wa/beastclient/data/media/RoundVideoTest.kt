package com.wa.beastclient.data.media

import android.app.Application
import com.wa.beastclient.data.db.MessageEntity
import com.wa.beastclient.ui.components.MediaAlbum
import org.json.JSONObject
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class RoundVideoTest {
    private fun video(card: String = "", viewOnce: Boolean = false, type: String = "VIDEO") = MessageEntity(
        id = "v", chatJid = "1@s.whatsapp.net", senderJid = "1@s.whatsapp.net", timestamp = 1L,
        msgType = type, isViewOnce = viewOnce, interactiveJson = card
    )

    @Test
    fun onlyAVideoMarkedRoundIsRound() {
        // The mark as this phone writes it, and as it comes in with a received message.
        assertTrue(RoundVideo.isRound(video(RoundVideo.CARD_JSON)))
        assertTrue(RoundVideo.isRound(video(JSONObject("""{ "ptv": true }""").toString())))
        assertFalse(RoundVideo.isRound(video()))
        assertFalse(RoundVideo.isRound(video("""{"event":{}}""")))
        assertFalse(RoundVideo.isRound(video(RoundVideo.CARD_JSON, viewOnce = true)))
        assertFalse(RoundVideo.isRound(video(RoundVideo.CARD_JSON, type = "IMAGE")))
    }

    @Test
    fun roundVideosStayOutOfAlbums() {
        assertTrue(MediaAlbum.canJoin(video()))
        assertFalse(MediaAlbum.canJoin(video(RoundVideo.CARD_JSON)))
    }
}
