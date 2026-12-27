package com.wa.beastclient.domain.chat

import com.wa.beastclient.data.db.MessageEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PrivateReplyTest {
    private val inGroup = MessageEntity(
        id = "M", chatJid = "120363@g.us", senderJid = "555@s.whatsapp.net", timestamp = 1L, body = "hi"
    )

    @Test
    fun theQuoteIsGivenOnceAndOnlyToTheRightChat() {
        PrivateReply.start("555@s.whatsapp.net", inGroup)
        assertEquals(inGroup, PrivateReply.take("555@s.whatsapp.net"))
        assertNull(PrivateReply.take("555@s.whatsapp.net"))

        PrivateReply.start("555@s.whatsapp.net", inGroup)
        assertNull(PrivateReply.take("777@s.whatsapp.net"))
        assertNull(PrivateReply.take("555@s.whatsapp.net"))
    }

    @Test
    fun onlyOtherPeoplesGroupMessagesOfferIt() {
        assertTrue(PrivateReply.isAvailable(inGroup))
        assertFalse(PrivateReply.isAvailable(inGroup.copy(isFromMe = true)))
        assertFalse(PrivateReply.isAvailable(inGroup.copy(chatJid = "555@s.whatsapp.net")))
        assertFalse(PrivateReply.isAvailable(inGroup.copy(msgType = "SYSTEM")))
    }

    @Test
    fun theGroupIsNamedOnlyWhenQuotedInAnotherChat() {
        assertEquals("555@s.whatsapp.net|120363@g.us", PrivateReply.quoteSource(inGroup, "555@s.whatsapp.net"))
        assertEquals("555@s.whatsapp.net", PrivateReply.quoteSource(inGroup, "120363@g.us"))
        assertEquals("", PrivateReply.quoteSource(null, "555@s.whatsapp.net"))
    }
}
