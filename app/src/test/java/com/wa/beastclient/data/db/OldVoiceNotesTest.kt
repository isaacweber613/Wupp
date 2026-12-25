package com.wa.beastclient.data.db

import android.app.Application
import androidx.room.Room
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class OldVoiceNotesTest {
    private fun note(id: String, chat: String, mine: Boolean = false, type: String = "PTT") =
        MessageEntity(id = id, chatJid = chat, senderJid = chat, isFromMe = mine, timestamp = 1, msgType = type, deliveryStatus = "READ")

    @Test
    fun onlyReceivedVoiceNotesInReadChatsTurnPlayed() = runBlocking {
        val room = Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), WaUiDatabase::class.java)
            .allowMainThreadQueries().build()
        try {
            val dao = room.waDao()
            dao.upsertChat(ChatEntity(jid = "read", name = "A", lastMessageType = "PTT", lastMessageStatus = "READ"))
            dao.upsertChat(ChatEntity(jid = "waiting", name = "B", unreadCount = 1, lastMessageType = "PTT", lastMessageStatus = "READ"))
            listOf(note("old", "read"), note("mine", "read", mine = true), note("photo", "read", type = "IMAGE"), note("new", "waiting"))
                .forEach { dao.upsertMessage(it) }
            dao.markOldVoiceNotesPlayed()
            dao.markOldVoiceNotePreviewsPlayed()
            assertEquals(
                listOf("PLAYED", "READ", "READ", "READ"),
                listOf("old", "mine", "photo", "new").map { dao.getMessage(it)?.deliveryStatus }
            )
            assertEquals("PLAYED", dao.getChat("read")?.lastMessageStatus)
            assertEquals("READ", dao.getChat("waiting")?.lastMessageStatus)
        } finally {
            room.close()
        }
    }
}
