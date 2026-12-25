package com.wa.beastclient.ui

import com.wa.beastclient.R
import com.wa.beastclient.core.service.Social
import com.wa.beastclient.core.service.WaRealtimeService
import com.wa.beastclient.data.db.ChatEntity
import com.wa.beastclient.data.db.WaDao
import com.wa.beastclient.data.db.WaUiDatabase
import com.wa.beastclient.domain.social.ChannelHit
import com.wa.beastclient.domain.social.CommunityGroup
import com.wa.beastclient.domain.social.CommunityInfo
import com.wa.beastclient.domain.social.parseCommunity
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray

// What the community and channel pages do. Each runs once per tap, tells the person when it fails,
// and saves the result here so the lists are right before the next sync.

private suspend fun <T> MainViewModel.db(work: suspend (WaDao) -> T): T =
    withContext(Dispatchers.IO) { work(WaUiDatabase.getInstance(getApplication()).waDao()) }

private fun JSONArray?.strings(): List<String> = if (this == null) emptyList() else (0 until length()).map { optString(it) }

internal suspend fun MainViewModel.communityInfo(jid: String): CommunityInfo? {
    val info = social("community.info", mapOf("jid" to jid), Social.KEEP_MS)?.let(::parseCommunity) ?: return null
    db { dao ->
        for (g in info.groups) if (dao.getChat(g.jid) != null) dao.setGroupParent(g.jid, jid, g.announcements)
    }
    return info
}

/** Returns the new community's id. */
internal suspend fun MainViewModel.createCommunity(name: String, description: String, photo: File?): String? {
    val made = social("community.create", mapOf("name" to name, "description" to description)) ?: return null
    val jid = made.optString("jid").ifBlank { return null }
    db { dao ->
        dao.upsertSyncedGroups(
            listOf(
                ChatEntity(
                    jid = jid, name = name, aboutText = description, isGroup = true, isCommunityParent = true,
                    lastMessageTimestamp = System.currentTimeMillis()
                )
            )
        )
    }
    if (made.optBoolean("descriptionFailed")) toast(R.string.group_change_failed)
    if (photo != null) setPhoto(jid, photo)
    // WhatsApp makes the announcements group by itself; show it right away.
    communityInfo(jid)?.groups?.firstOrNull { it.announcements }?.let { addGroupRow(jid, it.jid, it.name.ifBlank { name }, announcements = true) }
    return jid
}

private suspend fun MainViewModel.addGroupRow(communityJid: String, jid: String, name: String, announcements: Boolean = false) = db { dao ->
    dao.upsertSyncedGroups(
        listOf(
            ChatEntity(
                jid = jid, name = name, isGroup = true, parentGroupJid = communityJid, isDefaultSubgroup = announcements,
                lastMessageTimestamp = System.currentTimeMillis()
            )
        )
    )
}

internal suspend fun MainViewModel.renameCommunity(jid: String, name: String): Boolean =
    renameGroup(jid, name).also { if (it) Social.forget(jid) }

internal suspend fun MainViewModel.describeCommunity(jid: String, text: String): Boolean {
    if (groupAction("description", jid, text) == null) return false
    Social.forget(jid)
    db { dao -> dao.getChat(jid)?.let { dao.upsertSyncedGroups(listOf(it.copy(aboutText = text))) } }
    return true
}

/** Puts groups in the community or takes them out. True when at least one went through. */
internal suspend fun MainViewModel.changeCommunityGroups(jid: String, groups: List<String>, add: Boolean): Boolean {
    val answer = social(if (add) "community.link" else "community.unlink", mapOf("jid" to jid, "people" to groups.joinToString(",")))
        ?: return false
    Social.forget(jid)
    val done = answer.optJSONArray("done").strings()
    db { dao -> done.forEach { dao.setGroupParent(it, if (add) jid else "", false) } }
    if (done.size < groups.size) toast(R.string.group_change_failed)
    return done.isNotEmpty()
}

internal suspend fun MainViewModel.createCommunityGroup(jid: String, name: String, photo: File?, people: List<String>): String? {
    val made = social("community.create_group", mapOf("jid" to jid, "name" to name, "people" to people.joinToString(","))) ?: return null
    val group = made.optString("jid").ifBlank { return null }
    Social.forget(jid)
    addGroupRow(jid, group, name)
    if (photo != null) setPhoto(group, photo)
    return group
}

/** False when it failed, or when an admin has to approve first. */
internal suspend fun MainViewModel.joinCommunityGroup(jid: String, group: CommunityGroup): Boolean {
    val answer = social("community.join", mapOf("jid" to jid, "group" to group.jid)) ?: return false
    if (answer.optBoolean("pending")) {
        toast(R.string.invite_link_request_sent)
        return false
    }
    Social.forget(jid)
    addGroupRow(jid, group.jid, group.name)
    return true
}

/** Leaves the community, or closes it for everyone. The chats stay here as ordinary groups. */
internal suspend fun MainViewModel.leaveCommunity(jid: String, deactivate: Boolean): Boolean {
    social(if (deactivate) "community.deactivate" else "community.leave", mapOf("jid" to jid)) ?: return false
    Social.forget(jid)
    db { dao ->
        dao.clearCommunityGroups(jid)
        dao.deleteChatRow(jid)
    }
    return true
}

internal suspend fun MainViewModel.followChannel(channel: ChannelHit): Boolean {
    if (Social.demo != null) {
        db { it.upsertSyncedNewsletters(listOf(ChatEntity(jid = channel.jid, name = channel.name, aboutText = channel.description))) }
        return true
    }
    val done = joinInviteLink(
        InviteLinkPreview(
            kind = INVITE_KIND_CHANNEL, code = "", jid = channel.jid, name = channel.name, description = channel.description,
            size = channel.followers, needsApproval = false, alreadyMember = false
        )
    ) != null
    if (done) Social.forget(channel.jid)
    return done
}

internal suspend fun MainViewModel.unfollowChannel(jid: String): Boolean {
    social("channel.unfollow", mapOf("jid" to jid)) ?: return false
    Social.forget(jid)
    return WaRealtimeService.deleteChats(getApplication(), listOf(jid), syncToWhatsApp = false).isSuccess
}

internal suspend fun MainViewModel.muteChannel(jid: String, muted: Boolean): Boolean {
    val done = WaRealtimeService.toggleChannelMute(getApplication(), jid, muted).isSuccess
    if (done) Social.forget(jid) else db { it.updateMuted(jid, !muted, 0L) }
    toast(
        when {
            !done -> R.string.social_failed
            muted -> R.string.main_view_model_channel_muted
            else -> R.string.main_view_model_channel_notifications_on
        }
    )
    return done
}
