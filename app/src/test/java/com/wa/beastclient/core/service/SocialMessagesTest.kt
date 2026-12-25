package com.wa.beastclient.core.service

import android.app.Application
import androidx.room.Room
import org.robolectric.RuntimeEnvironment
import com.wa.beastclient.data.db.ChatEntity
import com.wa.beastclient.data.db.MessageEntity
import com.wa.beastclient.data.db.WaUiDatabase
import com.wa.beastclient.domain.social.ChatEvent
import com.wa.beastclient.domain.social.LiveShare
import com.wa.beastclient.domain.social.parseChatEvent
import com.wa.beastclient.domain.social.parseLiveShare
import com.wa.beastclient.ui.components.eventTimeText
import java.time.ZoneId
import java.util.Locale
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class SocialMessagesTest {
    private lateinit var db: WaUiDatabase
    private val dao get() = db.waDao()
    private val group = "1@g.us"
    private val sender = "5@s.whatsapp.net"

    @Before
    fun open() {
        db = Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), WaUiDatabase::class.java)
            .allowMainThreadQueries().build()
    }

    @After
    fun close() = db.close()

    private fun live(id: String, seq: Long, started: Long, updated: Long, from: String = sender) = MessageEntity(
        id = id, chatJid = group, senderJid = from, timestamp = started, body = "4$seq.00000, -74.00000 (Live location)",
        msgType = "LOCATION", mimeType = "location/live", interactiveJson = LiveShare(seq, started, updated).toCardJson()
    )

    private fun update(id: String, from: String, interactive: String, body: String = "") = JSONObject()
        .put("id", id).put("senderJid", from).put("isFromMe", false).put("body", body).put("interactive", JSONObject(interactive))

    private suspend fun share(id: String) = parseLiveShare(dao.getMessage(id)!!.interactiveJson)!!

    @Test
    fun `a new position moves the card that is there`() = runBlocking {
        dao.upsertMessage(live("a", 1, 1_000_000, 1_000_000))
        assertTrue(SocialMessages.absorbLiveMove(dao, live("b", 2, 1_010_000, 1_050_000)))
        assertEquals("42.00000, -74.00000 (Live location)", dao.getMessage("a")!!.body)
        assertEquals("keeps when it began", 1_000_000L, share("a").started)
        assertTrue("an older one is dropped", SocialMessages.absorbLiveMove(dao, live("c", 1, 1_000_000, 1_020_000)))
        assertEquals(2L, share("a").seq)
    }

    @Test
    fun `a new share ends the old card and other people are left alone`() = runBlocking {
        dao.upsertMessage(live("a", 1, 1_000_000, 1_000_000))
        assertFalse(SocialMessages.absorbLiveMove(dao, live("x", 1, 5_000_000, 5_000_000, from = "6@s.whatsapp.net")))
        assertFalse(share("a").ended)
        assertFalse(SocialMessages.absorbLiveMove(dao, live("b", 1, 5_000_000, 5_000_000)))
        assertTrue(share("a").ended)
    }

    @Test
    fun `only the sender can move a live location, and an ended one stays ended`() = runBlocking {
        dao.upsertMessage(live("a", 1, 1_000_000, 1_000_000))
        SocialMessages.onCardUpdate(dao, update("a", "6@s.whatsapp.net", LiveShare(9, 1_000_000, 2_000_000).toCardJson()))
        assertEquals(1L, share("a").seq)
        SocialMessages.onCardUpdate(dao, update("a", sender, LiveShare(9, 1_000_000, 2_000_000, ended = true).toCardJson()))
        SocialMessages.onCardUpdate(dao, update("a", sender, LiveShare(10, 1_000_000, 3_000_000).toCardJson()))
        assertEquals(10L, share("a").seq)
        assertTrue(share("a").ended)
    }

    @Test
    fun `an edited or cancelled event replaces its card`() = runBlocking {
        val event = ChatEvent("Lunch", start = 10)
        dao.upsertMessage(MessageEntity(id = "e", chatJid = group, senderJid = sender, timestamp = 1, body = "Lunch", msgType = "EVENT", interactiveJson = event.toCardJson()))
        SocialMessages.onCardUpdate(dao, update("e", sender, event.copy(name = "Dinner", canceled = true).toCardJson(), "Dinner"))
        val saved = dao.getMessage("e")!!
        assertEquals("Dinner", saved.body)
        assertTrue(parseChatEvent(saved.interactiveJson)!!.canceled)
        SocialMessages.onCardUpdate(dao, update("missing", sender, event.toCardJson()))
    }

    @Test
    fun `a group taken out of a community loses its parent`() = runBlocking {
        dao.upsertChat(ChatEntity(jid = group, name = "g", isGroup = true, parentGroupJid = "9@g.us"))
        dao.upsertChat(ChatEntity(jid = "2@g.us", name = "h", isGroup = true, parentGroupJid = "9@g.us"))
        SocialMessages.clearOldParents(dao, listOf(ChatEntity(jid = group, name = "g", isGroup = true)))
        assertEquals("", dao.getChat(group)!!.parentGroupJid)
        assertEquals("9@g.us", dao.getChat("2@g.us")!!.parentGroupJid)
        dao.clearCommunityGroups("9@g.us")
        assertEquals("", dao.getChat("2@g.us")!!.parentGroupJid)
    }

    @Test
    fun `answers are kept for a while and forgotten after a change`() {
        var now = 0L
        val cache = SocialCache { now }
        cache.put("me|community.info|{jid=1@g.us}", "x")
        cache.put("me|community.info|{jid=2@g.us}", "y")
        assertEquals("x", cache.get("me|community.info|{jid=1@g.us}", 100))
        assertNull("another account never sees it", cache.get("you|community.info|{jid=1@g.us}", 100))
        cache.forget("1@g.us")
        assertNull(cache.get("me|community.info|{jid=1@g.us}", 100))
        assertEquals("y", cache.get("me|community.info|{jid=2@g.us}", 100))
        now = 100
        assertNull(cache.get("me|community.info|{jid=2@g.us}", 100))
    }

    @Test
    fun `event times`() {
        val utc = ZoneId.of("UTC")
        val start = 1_767_270_600_000L // Thu, Jan 1 2026, 12:30
        fun text(end: Long) = eventTimeText(start, end, true, utc, Locale.US)
        assertEquals("", eventTimeText(0, 0, true, utc, Locale.US))
        assertTrue(text(0), "Jan 1" in text(0) && text(0).endsWith("12:30"))
        assertTrue(text(start + 3_600_000), text(start + 3_600_000).endsWith("12:30 – 13:30"))
        assertTrue(text(start + 86_400_000), "Jan 2" in text(start + 86_400_000))
    }
}
