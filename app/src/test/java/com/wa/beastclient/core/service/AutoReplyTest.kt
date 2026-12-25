package com.wa.beastclient.core.service

import com.wa.beastclient.data.db.MessageEntity
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoReplyTest {
    private val on = AutoReplyConfig(enabled = true, text = "Back at six", since = 1_000L)

    private fun message(
        chat: String = "15550001@s.whatsapp.net",
        fromMe: Boolean = false,
        at: Long = 2_000L,
        type: String = "TEXT"
    ) = MessageEntity(id = "m", chatJid = chat, senderJid = chat, senderName = "Nora", isFromMe = fromMe, timestamp = at, body = "hi", msgType = type)

    @Test
    fun answersANewOneToOneMessage() {
        assertTrue(AutoReply.mayAnswer(on, message()))
        assertTrue(AutoReply.mayAnswer(on, message(chat = "99@lid", type = "IMAGE")))
    }

    @Test
    fun staysQuietWhenOffOrEmpty() {
        assertFalse(AutoReply.mayAnswer(on.copy(enabled = false), message()))
        assertFalse(AutoReply.mayAnswer(on.copy(text = " "), message()))
    }

    @Test
    fun neverAnswersGroupsChannelsStatusesBotsCallsOrMyself() {
        for (chat in listOf("1@g.us", "1@newsletter", "status@broadcast", "1@bot")) {
            assertFalse(chat, AutoReply.mayAnswer(on, message(chat = chat)))
        }
        assertFalse(AutoReply.mayAnswer(on, message(fromMe = true)))
        assertFalse(AutoReply.mayAnswer(on, message(type = "CALL")))
    }

    @Test
    fun ignoresMessagesFromBeforeItWasSwitchedOn() = assertFalse(AutoReply.mayAnswer(on, message(at = 999L)))
}
