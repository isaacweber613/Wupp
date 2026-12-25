package com.wa.beastclient.domain.social

import com.wa.beastclient.data.db.ChatEntity
import com.wa.beastclient.data.db.PollVoteEntity
import org.json.JSONArray
import org.json.JSONObject

private fun JSONArray?.objects(): List<JSONObject> =
    if (this == null) emptyList() else (0 until length()).mapNotNull { optJSONObject(it) }

private fun parseOrNull(json: String): JSONObject? =
    json.takeIf { it.isNotBlank() }?.let { runCatching { JSONObject(it) }.getOrNull() }

// Communities

data class CommunityGroup(
    val jid: String,
    val name: String,
    val size: Int,
    val announcements: Boolean = false,
    val general: Boolean = false,
    val hidden: Boolean = false
)

data class CommunityPerson(val jid: String, val phoneJid: String, val admin: Boolean, val owner: Boolean)

data class CommunityInfo(
    val jid: String,
    val name: String,
    val description: String,
    val size: Int,
    val membersCanAddGroups: Boolean,
    val people: List<CommunityPerson>,
    val groups: List<CommunityGroup>
)

fun parsePeople(json: JSONObject): List<CommunityPerson> = json.optJSONArray("people").objects().mapNotNull { p ->
    val jid = p.optString("jid").ifBlank { return@mapNotNull null }
    CommunityPerson(jid, p.optString("phoneJid"), p.optBoolean("admin") || p.optBoolean("owner"), p.optBoolean("owner"))
}

fun parseCommunity(json: JSONObject): CommunityInfo? {
    val jid = json.optString("jid").ifBlank { return null }
    return CommunityInfo(
        jid = jid,
        name = json.optString("name"),
        description = json.optString("description"),
        size = json.optInt("size"),
        membersCanAddGroups = json.optBoolean("membersCanAddGroups"),
        people = parsePeople(json),
        groups = json.optJSONArray("groups").objects().mapNotNull { g ->
            val id = g.optString("jid").ifBlank { return@mapNotNull null }
            CommunityGroup(
                id, g.optString("name"), g.optInt("size"),
                g.optBoolean("announcements"), g.optBoolean("general"), g.optBoolean("hidden")
            )
        }
    )
}

private fun userPart(jid: String) = jid.substringBefore("@").substringBefore(":")

/** This account among [people], under its phone number or its hidden id. */
fun findMe(people: List<CommunityPerson>, ownJid: String, ownLid: String): CommunityPerson? {
    val mine = listOf(ownJid, ownLid).map(::userPart).filter { it.isNotBlank() }
    return people.firstOrNull { p -> userPart(p.jid) in mine || (p.phoneJid.isNotBlank() && userPart(p.phoneJid) in mine) }
}

/** What a community page lists: the announcement group, the groups you are in and the ones you can join. */
data class CommunityLists(val announcements: ChatEntity?, val mine: List<ChatEntity>, val others: List<CommunityGroup>)

fun communityLists(communityJid: String, chats: List<ChatEntity>, info: CommunityInfo?): CommunityLists {
    val inCommunity = info?.groups.orEmpty().associateBy { it.jid }
    val mine = chats.filter { it.isGroup && !it.isCommunityParent && (it.parentGroupJid == communityJid || it.jid in inCommunity) }
    val announcements = mine.firstOrNull { it.isDefaultSubgroup || inCommunity[it.jid]?.announcements == true }
    val known = mine.map { it.jid }.toSet()
    return CommunityLists(
        announcements = announcements,
        mine = mine.filter { it.jid != announcements?.jid }
            .sortedWith(compareByDescending<ChatEntity> { it.lastMessageTimestamp }.thenBy { it.name.lowercase() }),
        others = inCommunity.values.filter { it.jid !in known && !it.announcements }.sortedBy { it.name.lowercase() }
    )
}

/** Your groups that aren't in any community yet. */
fun groupsToAdd(chats: List<ChatEntity>, query: String = ""): List<ChatEntity> = chats
    .filter { it.isGroup && !it.isCommunityParent && it.parentGroupJid.isBlank() && it.name.contains(query.trim(), ignoreCase = true) }
    .sortedWith(compareByDescending<ChatEntity> { it.lastMessageTimestamp }.thenBy { it.name.lowercase() })

// Channels

data class ChannelHit(
    val jid: String,
    val name: String,
    val description: String,
    val followers: Long,
    val verified: Boolean,
    val picture: String
)

data class ChannelPage(val channels: List<ChannelHit>, val next: String)

data class ChannelPost(val id: String, val kind: String, val text: String, val time: Long, val reactions: Long)

data class ChannelPreview(val channel: ChannelHit, val following: Boolean, val muted: Boolean, val posts: List<ChannelPost>)

private fun parseChannel(c: JSONObject): ChannelHit? {
    val jid = c.optString("jid").takeIf { it.endsWith("@newsletter") } ?: return null
    return ChannelHit(
        jid, c.optString("name").ifBlank { jid.substringBefore("@") }, c.optString("description"),
        c.optLong("followers"), c.optBoolean("verified"), c.optString("picture")
    )
}

fun parseChannelPage(json: JSONObject): ChannelPage =
    ChannelPage(json.optJSONArray("channels").objects().mapNotNull(::parseChannel), json.optString("next"))

/** A later page can repeat channels; each one shows once. */
fun ChannelPage.plus(more: ChannelPage) = ChannelPage((channels + more.channels).distinctBy { it.jid }, more.next)

fun parseChannelPreview(json: JSONObject): ChannelPreview? = parseChannel(json)?.let { channel ->
    ChannelPreview(
        channel, json.optBoolean("following"), json.optBoolean("muted"),
        json.optJSONArray("posts").objects()
            .map { ChannelPost(it.optString("id"), it.optString("kind"), it.optString("text"), it.optLong("time"), it.optLong("reactions")) }
            .sortedByDescending { it.time }
    )
}

// Events

data class ChatEvent(
    val name: String,
    val description: String = "",
    val start: Long = 0L,
    val end: Long = 0L,
    val place: String = "",
    val address: String = "",
    val lat: Double = 0.0,
    val lng: Double = 0.0,
    val link: String = "",
    val canceled: Boolean = false
) {
    val isVideoCall: Boolean get() = "/video/" in link

    /** Over once its end passes. Without an end, a day after it starts. */
    fun isOver(now: Long): Boolean = start > 0L && now > (if (end > 0L) end else start + 24 * 3_600_000L)

    fun toCardJson(): String = JSONObject().put(
        "event",
        JSONObject().put("name", name).put("description", description).put("start", start).put("end", end)
            .put("place", place).put("address", address).put("lat", lat).put("lng", lng).put("link", link).put("canceled", canceled)
    ).toString()
}

fun eventFromJson(e: JSONObject): ChatEvent = ChatEvent(
    name = e.optString("name"),
    description = e.optString("description"),
    start = e.optLong("start"),
    end = e.optLong("end"),
    place = e.optString("place"),
    address = e.optString("address"),
    lat = e.optDouble("lat", 0.0),
    lng = e.optDouble("lng", 0.0),
    // Only a web link may be opened from someone else's event.
    link = e.optString("link").takeIf { it.startsWith("https://") }.orEmpty(),
    canceled = e.optBoolean("canceled")
)

fun parseChatEvent(cardJson: String): ChatEvent? = parseOrNull(cardJson)?.optJSONObject("event")?.let(::eventFromJson)

enum class EventAnswer { GOING, MAYBE, NOT_GOING }

data class EventAnswers(val people: Map<EventAnswer, List<PollVoteEntity>>, val mine: EventAnswer?, val guests: Int) {
    fun count(answer: EventAnswer): Int = people[answer].orEmpty().size + if (answer == EventAnswer.GOING) guests else 0
}

/** Answers are kept like poll votes: ["GOING"], or ["GOING", "+1"] with a guest. */
fun tallyAnswers(votes: List<PollVoteEntity>): EventAnswers {
    val byAnswer = EventAnswer.entries.associateWith { mutableListOf<PollVoteEntity>() }
    var mine: EventAnswer? = null
    var guests = 0
    for (vote in votes) {
        val parts = runCatching { JSONArray(vote.optionsJson) }.getOrNull() ?: continue
        val answer = EventAnswer.entries.firstOrNull { it.name == parts.optString(0) } ?: continue
        byAnswer.getValue(answer) += vote
        if (vote.voter == PollVoteEntity.ME) mine = answer
        if (answer == EventAnswer.GOING) guests += parts.optString(1).removePrefix("+").toIntOrNull()?.coerceAtLeast(0) ?: 0
    }
    return EventAnswers(byAnswer.mapValues { (_, v) -> v.sortedBy { it.updatedAt } }, mine, guests)
}

/** Null when the form can be sent. */
enum class EventFormProblem { NO_NAME, STARTS_IN_PAST, ENDS_BEFORE_START }

fun checkEventForm(event: ChatEvent, now: Long, isEdit: Boolean): EventFormProblem? = when {
    event.name.isBlank() -> EventFormProblem.NO_NAME
    !isEdit && event.start < now - 60_000L -> EventFormProblem.STARTS_IN_PAST
    event.end != 0L && event.end <= event.start -> EventFormProblem.ENDS_BEFORE_START
    else -> null
}

// Live location

/** The longest anyone can share for. */
const val LIVE_LOCATION_MAX_MS = 8 * 3_600_000L

data class LiveShare(val seq: Long, val started: Long, val updated: Long, val until: Long = 0L, val ended: Boolean = false) {
    fun isOver(now: Long): Boolean = ended || now >= (if (until > 0L) until else started + LIVE_LOCATION_MAX_MS)

    /** The clock of the sender and the server differ a little, so the start can move by some seconds. */
    fun isSameShareAs(other: LiveShare): Boolean = kotlin.math.abs(started - other.started) < 60_000L

    fun isNewerThan(other: LiveShare): Boolean = if (seq != other.seq) seq > other.seq else updated > other.updated

    fun toCardJson(): String = JSONObject().put(
        "live",
        JSONObject().put("seq", seq).put("started", started).put("updated", updated).put("until", until).put("ended", ended)
    ).toString()
}

fun parseLiveShare(cardJson: String): LiveShare? = parseOrNull(cardJson)?.optJSONObject("live")?.let {
    LiveShare(it.optLong("seq"), it.optLong("started"), it.optLong("updated"), it.optLong("until"), it.optBoolean("ended"))
}
