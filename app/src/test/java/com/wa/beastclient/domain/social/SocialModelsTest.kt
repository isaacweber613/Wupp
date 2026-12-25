package com.wa.beastclient.domain.social

import android.app.Application
import com.wa.beastclient.data.db.ChatEntity
import com.wa.beastclient.data.db.PollVoteEntity
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class SocialModelsTest {
    private val hour = 3_600_000L

    private fun community() = parseCommunity(
        JSONObject(
            """{"jid":"1@g.us","name":"Street","description":"d","size":30,"membersCanAddGroups":true,
            "people":[{"jid":"77@lid","phoneJid":"15550001@s.whatsapp.net","owner":true},{"jid":""},{"jid":"88@lid"}],
            "groups":[{"jid":"2@g.us","name":"Street","announcements":true},{"jid":"3@g.us","name":"Garden","size":4},
                      {"jid":"4@g.us","name":"Rides","size":9},{"name":"no id"}]}"""
        )
    )!!

    private fun group(jid: String, name: String = jid, parent: String = "", time: Long = 0) =
        ChatEntity(jid = jid, name = name, isGroup = true, parentGroupJid = parent, lastMessageTimestamp = time)

    @Test
    fun `community answer is read and broken rows are dropped`() {
        val c = community()
        assertEquals(listOf("77@lid", "88@lid"), c.people.map { it.jid })
        assertTrue("an owner is an admin too", c.people[0].admin)
        assertEquals(listOf("2@g.us", "3@g.us", "4@g.us"), c.groups.map { it.jid })
        assertTrue(c.membersCanAddGroups)
        assertNull(parseCommunity(JSONObject("{}")))
    }

    @Test
    fun `finds this account by phone number or hidden id`() {
        val people = community().people
        assertEquals("77@lid", findMe(people, "15550001:4@s.whatsapp.net", "")?.jid)
        assertEquals("88@lid", findMe(people, "", "88:2@lid")?.jid)
        assertNull(findMe(people, "", ""))
    }

    @Test
    fun `community page splits groups`() {
        val chats = listOf(
            group("1@g.us").copy(isCommunityParent = true), group("2@g.us", parent = "1@g.us"),
            group("3@g.us", parent = "1@g.us", time = 1), group("5@g.us", parent = "1@g.us", time = 9), group("6@g.us", parent = "9@g.us")
        )
        val lists = communityLists("1@g.us", chats, community())
        assertEquals("2@g.us", lists.announcements?.jid)
        assertEquals(listOf("5@g.us", "3@g.us"), lists.mine.map { it.jid })
        assertEquals(listOf("4@g.us"), lists.others.map { it.jid })
        assertEquals("works before WhatsApp answers", 3, communityLists("1@g.us", chats, null).mine.size)
    }

    @Test
    fun `only groups outside every community can be added`() {
        val chats = listOf(
            group("1@g.us", "Alpha"), group("2@g.us", "Beta", parent = "9@g.us"),
            group("3@g.us", "Alps").copy(isCommunityParent = true), ChatEntity(jid = "4@s.whatsapp.net", name = "Al")
        )
        assertEquals(listOf("1@g.us"), groupsToAdd(chats, " al ").map { it.jid })
        assertEquals(emptyList<ChatEntity>(), groupsToAdd(chats, "beta"))
    }

    @Test
    fun `channel pages join without repeats`() {
        val first = parseChannelPage(JSONObject("""{"channels":[{"jid":"1@newsletter","name":"A","followers":5},{"jid":"1@g.us"}],"next":"c"}"""))
        assertEquals(1, first.channels.size)
        val all = first.plus(parseChannelPage(JSONObject("""{"channels":[{"jid":"1@newsletter"},{"jid":"2@newsletter"}],"next":""}""")))
        assertEquals(listOf("1@newsletter", "2@newsletter"), all.channels.map { it.jid })
        assertEquals("a channel without a name shows its number", "2", all.channels[1].name)
        assertEquals("", all.next)
    }

    @Test
    fun `channel preview shows newest posts first`() {
        val p = parseChannelPreview(
            JSONObject("""{"jid":"1@newsletter","name":"A","following":true,"muted":true,"posts":[{"id":"a","time":1},{"id":"b","time":2}]}""")
        )!!
        assertEquals(listOf("b", "a"), p.posts.map { it.id })
        assertTrue(p.following && p.muted)
        assertNull(parseChannelPreview(JSONObject("""{"jid":"x@g.us"}""")))
    }

    @Test
    fun `event card survives saving and only opens web links`() {
        val event = ChatEvent("Lunch", "d", 10 * hour, 11 * hour, "Cafe", "1 Main St", 40.5, -73.5, "https://call.whatsapp.com/video/x", true)
        assertEquals(event, parseChatEvent(event.toCardJson()))
        assertTrue(event.isVideoCall)
        assertEquals("", parseChatEvent("""{"event":{"name":"x","link":"intent://evil"}}""")!!.link)
        assertNull(parseChatEvent("not json"))
        assertNull(parseChatEvent("""{"live":{}}"""))
    }

    @Test
    fun `event is over after its end, or a day after a start without one`() {
        assertFalse(ChatEvent("a", start = hour, end = 2 * hour).isOver(2 * hour))
        assertTrue(ChatEvent("a", start = hour, end = 2 * hour).isOver(2 * hour + 1))
        assertFalse(ChatEvent("a", start = hour).isOver(24 * hour))
        assertTrue(ChatEvent("a", start = hour).isOver(26 * hour))
        assertFalse("no date yet", ChatEvent("a").isOver(Long.MAX_VALUE))
    }

    @Test
    fun `answers are counted with guests and strange ones ignored`() {
        fun vote(who: String, json: String) = PollVoteEntity("e", who, who, json, 1)
        val t = tallyAnswers(
            listOf(
                vote(PollVoteEntity.ME, """["MAYBE"]"""), vote("a", """["GOING","+2"]"""), vote("b", """["GOING"]"""),
                vote("c", """["GOING","+-4"]"""), vote("d", "[]"), vote("e", "broken"), vote("f", """["LATER"]""")
            )
        )
        assertEquals(EventAnswer.MAYBE, t.mine)
        assertEquals(5, t.count(EventAnswer.GOING))
        assertEquals(1, t.count(EventAnswer.MAYBE))
        assertEquals(0, t.count(EventAnswer.NOT_GOING))
    }

    @Test
    fun `event form`() {
        val now = 100 * hour
        val ok = ChatEvent("a", start = now + hour)
        assertNull(checkEventForm(ok, now, isEdit = false))
        assertEquals(EventFormProblem.NO_NAME, checkEventForm(ok.copy(name = " "), now, false))
        assertEquals(EventFormProblem.STARTS_IN_PAST, checkEventForm(ok.copy(start = now - hour), now, false))
        assertNull("an event that began can still be edited", checkEventForm(ok.copy(start = now - hour), now, true))
        assertEquals(EventFormProblem.ENDS_BEFORE_START, checkEventForm(ok.copy(end = ok.start), now, false))
    }

    @Test
    fun `live share ends by its end time, by its sender or after eight hours`() {
        val share = LiveShare(1, started = 0, updated = 0)
        assertFalse(share.isOver(LIVE_LOCATION_MAX_MS - 1))
        assertTrue(share.isOver(LIVE_LOCATION_MAX_MS))
        assertTrue(share.copy(until = hour).isOver(hour))
        assertTrue(share.copy(ended = true).isOver(1))
        assertEquals(share, parseLiveShare(share.toCardJson()))
        assertNull(parseLiveShare(""))
    }

    @Test
    fun `later positions win and a new share is told apart`() {
        val a = LiveShare(5, started = 0, updated = 10)
        assertTrue(a.copy(seq = 6, updated = 1).isNewerThan(a))
        assertTrue(a.copy(updated = 11).isNewerThan(a))
        assertFalse(a.isNewerThan(a))
        assertTrue(a.isSameShareAs(a.copy(started = 59_000)))
        assertFalse(a.isSameShareAs(a.copy(started = 60_000)))
    }
}
