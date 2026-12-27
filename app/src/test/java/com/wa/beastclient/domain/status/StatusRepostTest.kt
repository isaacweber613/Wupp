package com.wa.beastclient.domain.status

import com.wa.beastclient.data.db.StatusEntity
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StatusRepostTest {
    private fun status(type: String, mime: String = "", caption: String = "", revoked: Boolean = false) =
        StatusEntity(id = "s", senderJid = "1@s.whatsapp.net", caption = caption, msgType = type, mimeType = mime, timestamp = 1L, isRevoked = revoked)

    private fun can(status: StatusEntity, private: Boolean = false, file: Boolean = true) = StatusRepost.canRepost(status, private, file)

    @Test
    fun textPhotosAndVideosCanBeReposted() {
        assertTrue(can(status("TEXT", caption = "Hello"), file = false))
        assertTrue(can(status("IMAGE", "image/jpeg")))
        assertTrue(can(status("VIDEO", "video/mp4")))
    }

    @Test
    fun nothingToPostMeansNoRepost() {
        assertFalse(can(status("TEXT")))
        assertFalse(can(status("IMAGE", "image/jpeg"), file = false))
        assertFalse(can(status("PTT", "audio/ogg")))
    }

    @Test
    fun privateAndDeletedStatusesStayWithTheirOwner() {
        assertFalse(can(status("IMAGE", "image/jpeg"), private = true))
        assertFalse(can(status("TEXT", caption = "Only for you"), private = true))
        assertFalse(can(status("IMAGE", "image/jpeg", revoked = true)))
    }
}
