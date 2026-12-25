package com.wa.beastclient.ui.screens

import com.wa.beastclient.data.db.MessageEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class StarredSearchTest {
    private fun msg(id: String, chat: String, sender: String, body: String) =
        MessageEntity(id = id, chatJid = chat, senderJid = "x", senderName = sender, timestamp = 1, body = body)

    @Test
    fun findsByTextSenderAndChatName() {
        val all = listOf(msg("1", "a", "Nora", "Address is 5 Main"), msg("2", "b", "Marcus", "see you"))
        val names = mapOf("a" to "Family", "b" to "Work")
        fun ids(q: String) = searchStarred(all, names, q).map { it.id }
        assertEquals(listOf("1", "2"), ids("  "))
        assertEquals(listOf("1"), ids("main"))
        assertEquals(listOf("2"), ids("marcus"))
        assertEquals(listOf("1"), ids("FAMILY"))
        assertEquals(emptyList<String>(), ids("zzz"))
    }
}
