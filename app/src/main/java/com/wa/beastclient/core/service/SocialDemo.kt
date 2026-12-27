package com.wa.beastclient.core.service

import android.content.Context
import com.wa.beastclient.BuildConfig
import com.wa.beastclient.data.db.ChatEntity
import com.wa.beastclient.data.db.MessageEntity
import com.wa.beastclient.data.db.PollEntity
import com.wa.beastclient.data.db.PollVoteEntity
import com.wa.beastclient.data.db.WaDao
import com.wa.beastclient.data.db.WaUiDatabase
import com.wa.beastclient.domain.social.ChatEvent
import com.wa.beastclient.domain.social.LiveShare
import org.json.JSONArray
import org.json.JSONObject

/** Made-up communities, events, live locations and channels for the debug `demo_ui` screens. Nothing is sent. */
internal object SocialDemo {
    const val ME = "15550100200@s.whatsapp.net"
    private const val COMMUNITY = "120363900000000001@g.us"
    private const val NEWS = "120363900000000002@g.us"
    private const val GARDEN = "120363900000000003@g.us"
    private const val RIDES = "120363900000000004@g.us"
    private const val CHOIR = "120363900000000006@g.us"
    private const val NORA = "15550178123@s.whatsapp.net"
    private const val MARCUS = "15550198811@s.whatsapp.net"
    private const val ELENA = "15550192834@s.whatsapp.net"
    private const val HOUR = 3_600_000L

    private fun person(jid: String, admin: Boolean = false, owner: Boolean = false) =
        JSONObject().put("jid", jid).put("phoneJid", jid).put("admin", admin).put("owner", owner)

    private fun group(jid: String, name: String, size: Int, announcements: Boolean = false) =
        JSONObject().put("jid", jid).put("name", name).put("size", size).put("announcements", announcements)

    private fun channel(n: Int, name: String, followers: Long, verified: Boolean = false) = JSONObject()
        .put("jid", "12036390000000010$n@newsletter").put("name", name).put("followers", followers).put("verified", verified)
        .put("description", "News and photos from $name.").put("picture", "")

    private const val TRAIL_NOTES = "120363900000000101@newsletter"

    /** A channel with an open poll and the posted result of an earlier one. Voting needs a real account. */
    private suspend fun channelPolls(dao: WaDao, now: Long) {
        dao.upsertChats(
            listOf(
                ChatEntity(
                    jid = TRAIL_NOTES, name = "Trail Notes", lastMessageId = "demo_poll_open", lastMessageType = "POLL",
                    lastMessagePreview = "📊 Which trail should we map next?", lastMessageTimestamp = now - 30 * 60_000L
                )
            )
        )
        suspend fun poll(id: String, question: String, minutesAgo: Long, selectable: Int, totals: String) {
            val options = JSONArray(JSONObject(totals).keys().asSequence().toList()).toString()
            dao.upsertMessage(
                MessageEntity(
                    id = id, chatJid = TRAIL_NOTES, senderJid = TRAIL_NOTES, senderName = "Trail Notes", isFromMe = false,
                    timestamp = now - minutesAgo * 60_000L, body = question, msgType = "POLL"
                )
            )
            dao.upsertPoll(PollEntity(id, TRAIL_NOTES, options, selectable))
            dao.applyPollVote(PollVoteEntity(id, PollVoteEntity.TOTALS, "", totals, now))
        }
        poll("demo_poll_result", "Best season for the ridge walk?", 26 * 60, 0, """{"Spring":812,"Autumn":1940}""")
        poll("demo_poll_open", "Which trail should we map next?", 30, 1, """{"North loop":1204,"River path":873,"Old quarry":96}""")
        dao.applyPollVote(PollVoteEntity("demo_poll_open", PollVoteEntity.ME, "", """["River path"]""", now))
    }

    suspend fun start(context: Context) {
        check(BuildConfig.DEBUG)
        val now = System.currentTimeMillis()
        val groups = mutableListOf(
            group(NEWS, "Maple Street", 48, announcements = true), group(GARDEN, "Garden club", 21),
            group(RIDES, "Shared rides", 17), group("120363900000000005@g.us", "Book swap", 12)
        )
        val channels = listOf(
            channel(1, "Trail Notes", 3_412_000, verified = true), channel(2, "City Weather", 88_400), channel(3, "Small Kitchens", 950)
        )
        Social.demo = { action, args ->
            when (action) {
                "community.info" -> JSONObject().put("jid", args.getString("jid")).put("name", "Maple Street")
                    .put("description", "Neighbours on Maple Street").put("size", 48)
                    .put("people", JSONArray(listOf(person(ME, true, true), person(NORA, true))))
                    .put("groups", JSONArray(groups))
                "community.members" -> JSONObject().put("people", JSONArray(listOf(NORA, MARCUS, ELENA).map { person(it) }))
                "community.create" -> JSONObject().put("jid", COMMUNITY).put("name", args.optString("name"))
                "community.create_group" -> JSONObject().put("jid", "120363900000000009@g.us").put("name", args.optString("name"))
                    .also { groups += group("120363900000000009@g.us", args.optString("name"), 1) }
                "community.join" -> JSONObject().put("jid", args.optString("group"))
                "community.link", "community.unlink" -> {
                    val changed = args.optString("people").split(",")
                    if (action == "community.unlink") groups.removeAll { it.getString("jid") in changed }
                    else changed.forEach { groups += group(it, "Choir", 8) }
                    JSONObject().put("done", JSONArray(changed)).put("failed", JSONArray())
                }
                "channel.suggested" -> JSONObject().put("channels", JSONArray(channels)).put("next", "")
                "channel.search" -> JSONObject().put("next", "").put(
                    "channels", JSONArray(channels.filter { it.getString("name").contains(args.optString("text"), true) })
                )
                "channel.preview" -> JSONObject(channels.first { it.getString("jid") == args.getString("jid") }.toString()).put(
                    "posts",
                    JSONArray()
                        .put(JSONObject().put("id", "1").put("kind", "IMAGE").put("text", "The north loop is open again.").put("time", now - HOUR).put("reactions", 1240))
                        .put(JSONObject().put("id", "2").put("kind", "TEXT").put("text", "Rain expected on Friday, so pack a jacket.").put("time", now - 26 * HOUR).put("reactions", 87))
                )
                else -> JSONObject()
            }
        }

        val dao = WaUiDatabase.getInstance(context).waDao()
        channelPolls(dao, now)
        dao.upsertChats(
            listOf(
                ChatEntity(jid = COMMUNITY, name = "Maple Street", aboutText = "Neighbours on Maple Street", isGroup = true, isCommunityParent = true, lastMessageTimestamp = now - HOUR),
                ChatEntity(
                    jid = NEWS, name = "Maple Street", isGroup = true, parentGroupJid = COMMUNITY, isDefaultSubgroup = true,
                    lastMessagePreview = "Street cleaning is on Monday", lastMessageTimestamp = now - HOUR
                ),
                ChatEntity(
                    jid = GARDEN, name = "Garden club", isGroup = true, parentGroupJid = COMMUNITY, lastMessageId = "demo_event_1",
                    lastMessagePreview = "📅 Planting day", lastMessageType = "EVENT", lastMessageSenderName = "Nora Field", lastMessageTimestamp = now - 5 * 60_000L
                ),
                ChatEntity(jid = RIDES, name = "Shared rides", isGroup = true, lastMessagePreview = "Leaving at 8", lastMessageTimestamp = now - 2 * HOUR),
                ChatEntity(jid = CHOIR, name = "Choir", isGroup = true, lastMessagePreview = "New songs are up", lastMessageTimestamp = now - 3 * HOUR)
            )
        )

        fun message(id: String, sender: String, name: String, minutesAgo: Long, type: String, body: String, card: String) = MessageEntity(
            id = id, chatJid = GARDEN, senderJid = sender, senderName = name, isFromMe = sender.startsWith("me@"),
            timestamp = now - minutesAgo * 60_000L, body = body, msgType = type, mimeType = if (type == "LOCATION") "application/x-wa-location-live" else "", interactiveJson = card
        )
        val planting = ChatEvent(
            "Planting day", "Bring gloves and a small shovel.", now + 26 * HOUR, now + 28 * HOUR, "Community garden",
            link = "https://call.whatsapp.com/video/demo"
        )
        val meeting = ChatEvent("Budget meeting", start = now + 50 * HOUR, place = "Library")
        val move = LiveShare(3, now - 20 * 60_000L, now - 60_000L)
        listOf(
                message("demo_event_3", NORA, "Nora Field", 60, "EVENT", "Seed swap", ChatEvent("Seed swap", start = now + 5 * HOUR, canceled = true).toCardJson()),
                message("demo_live_2", MARCUS, "Marcus Chen", 50, "LOCATION", "40.7411, -73.9897 (Live location)", LiveShare(9, now - 50 * 60_000L, now - 30 * 60_000L, ended = true).toCardJson()),
                message("demo_live_1", MARCUS, "Marcus Chen", 20, "LOCATION", "40.7484, -73.9857 (Live location)", move.toCardJson()),
                message("demo_event_2", "me@s.whatsapp.net", "You", 10, "EVENT", meeting.name, meeting.toCardJson()),
                message("demo_event_1", NORA, "Nora Field", 5, "EVENT", planting.name, planting.toCardJson())
        ).forEach { dao.upsertMessage(it) }
        for ((voter, options) in listOf(NORA to """["GOING","+1"]""", MARCUS to """["MAYBE"]""", ELENA to """["NOT_GOING"]""")) {
            dao.applyPollVote(PollVoteEntity("demo_event_1", voter, voter, options, now))
        }
    }
}
