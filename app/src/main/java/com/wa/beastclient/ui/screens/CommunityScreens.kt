package com.wa.beastclient.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.wa.beastclient.R
import com.wa.beastclient.core.service.Social
import com.wa.beastclient.core.service.WaRealtimeService
import com.wa.beastclient.data.db.ChatEntity
import com.wa.beastclient.domain.contacts.ParticipantDisplayResolver
import com.wa.beastclient.domain.social.CommunityGroup
import com.wa.beastclient.domain.social.CommunityInfo
import com.wa.beastclient.domain.social.CommunityPerson
import com.wa.beastclient.domain.social.communityLists
import com.wa.beastclient.domain.social.findMe
import com.wa.beastclient.domain.social.groupsToAdd
import com.wa.beastclient.domain.social.parsePeople
import com.wa.beastclient.ui.MainViewModel
import com.wa.beastclient.ui.changeCommunityGroups
import com.wa.beastclient.ui.communityInfo
import com.wa.beastclient.ui.createCommunityGroup
import com.wa.beastclient.ui.describeCommunity
import com.wa.beastclient.ui.joinCommunityGroup
import com.wa.beastclient.ui.leaveCommunity
import com.wa.beastclient.ui.renameCommunity
import com.wa.beastclient.ui.icons.Icon
import com.wa.beastclient.ui.theme.LocalWaColors
import com.wa.beastclient.ui.theme.contrastingContentColor
import java.io.File
import kotlinx.coroutines.launch

/** Rounds the tap area without cutting the camera badge in the corner. */
private val BadgeRoom = RoundedCornerShape(16.dp)

/** A community's square photo, or its icon. */
@Composable
internal fun CommunityPhoto(avatarPath: String?, size: Dp, icon: ImageVector? = null) {
    val colors = LocalWaColors.current
    Box(
        Modifier.size(size).clip(RoundedCornerShape(size * 0.26f)).background(colors.accentGreen.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center
    ) {
        val file = remember(avatarPath) { avatarPath?.takeIf { it.isNotBlank() }?.let(::File)?.takeIf { it.exists() } }
        when {
            icon != null -> Icon(icon, null, tint = colors.accentGreen, modifier = Modifier.size(size * 0.54f))
            file != null -> AsyncImage(file, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            else -> Icon(painterResource(R.drawable.ic_avatar_community), null, tint = colors.accentGreen, modifier = Modifier.size(size * 0.56f))
        }
    }
}

/** Name, description and photo, then the community is made. [onCreate] returns false when it failed. */
@Composable
internal fun NewCommunityScreen(onBack: () -> Unit, onCreate: suspend (name: String, description: String, photo: File?) -> Boolean) {
    val colors = LocalWaColors.current
    val scope = rememberCoroutineScope()
    var name by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var photo by remember { mutableStateOf<File?>(null) }
    var busy by remember { mutableStateOf(false) }
    val pickPhoto = rememberSquarePhotoPicker { photo = it }
    PickerPage(
        title = stringResource(R.string.ui_home_new_community),
        subtitle = null,
        onBack = { if (!busy) onBack() },
        fab = if (name.isBlank()) null else ({
            RoundFab(Icons.Rounded.Check, stringResource(R.string.community_create), busy) {
                if (!busy) {
                    // Asks WhatsApp once; a second tap must not make a second community.
                    busy = true
                    scope.launch { if (!onCreate(name.trim(), description.trim(), photo)) busy = false }
                }
            }
        })
    ) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(Modifier.clip(BadgeRoom).clickable(role = Role.Button, onClick = pickPhoto).padding(6.dp)) {
                CommunityPhoto(photo?.absolutePath, 100.dp)
                Box(
                    Modifier.align(Alignment.BottomEnd).offset(4.dp, 4.dp).size(32.dp).clip(CircleShape).background(colors.accentGreen),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.PhotoCamera, stringResource(R.string.photo_change),
                        tint = colors.accentGreen.contrastingContentColor(), modifier = Modifier.size(18.dp)
                    )
                }
            }
            TextField(
                value = name, onValueChange = { if (it.length <= 100) name = it },
                placeholder = { Text(stringResource(R.string.community_name)) }, singleLine = true,
                colors = plainFieldColors(underline = true), modifier = Modifier.fillMaxWidth()
            )
            TextField(
                value = description, onValueChange = { if (it.length <= 2048) description = it },
                placeholder = { Text(stringResource(R.string.community_description)) }, maxLines = 6,
                colors = plainFieldColors(underline = true), modifier = Modifier.fillMaxWidth()
            )
            Text(
                stringResource(R.string.community_announcements_note),
                color = colors.textSecondary, fontSize = 14.sp, textAlign = TextAlign.Center
            )
        }
    }
}

private enum class CommunityPage { HOME, ADD_GROUPS, NEW_GROUP, MEMBERS }

/** One community: its announcements, your groups, the ones you can join, and what an admin can change. */
@Composable
internal fun CommunityScreen(
    jid: String,
    viewModel: MainViewModel,
    chats: List<ChatEntity>,
    onBack: () -> Unit,
    onOpenChat: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val status by viewModel.bridgeStatus.collectAsStateWithLifecycle()
    var page by rememberSaveable(jid) { mutableStateOf(CommunityPage.HOME) }
    var info by remember(jid) { mutableStateOf<CommunityInfo?>(null) }
    var loading by remember(jid) { mutableStateOf(true) }
    var busy by remember(jid) { mutableStateOf(false) }
    val row = chats.firstOrNull { it.jid == jid }

    // Kept for a while, so going back and forth asks WhatsApp nothing.
    LaunchedEffect(jid) {
        info = viewModel.communityInfo(jid)
        loading = false
    }
    fun change(action: suspend () -> Boolean) {
        if (busy) return
        busy = true
        scope.launch {
            if (action()) info = viewModel.communityInfo(jid) ?: info
            busy = false
        }
    }
    val me = remember(info, status.ownJid, status.ownLid) { info?.let { findMe(it.people, status.ownJid, status.ownLid) } }

    when (page) {
        CommunityPage.HOME -> CommunityHome(
            jid = jid,
            row = row,
            info = info,
            loading = loading,
            busy = busy,
            isAdmin = me?.admin == true,
            isOwner = me?.owner == true,
            chats = chats,
            onBack = onBack,
            onOpenChat = onOpenChat,
            onPage = { page = it },
            onPhoto = { file -> change { viewModel.setPhoto(jid, file) } },
            onRename = { text -> change { viewModel.renameCommunity(jid, text) } },
            onDescribe = { text -> change { viewModel.describeCommunity(jid, text) } },
            onJoin = { group -> change { viewModel.joinCommunityGroup(jid, group) } },
            onTakeOut = { group -> change { viewModel.changeCommunityGroups(jid, listOf(group), add = false) } },
            onLeave = { deactivate ->
                if (!busy) {
                    busy = true
                    scope.launch { if (viewModel.leaveCommunity(jid, deactivate)) onBack() else busy = false }
                }
            }
        )
        CommunityPage.ADD_GROUPS -> AddGroupsScreen(chats, busy, onBack = { page = CommunityPage.HOME }) { picked ->
            change {
                viewModel.changeCommunityGroups(jid, picked, add = true).also { if (it) page = CommunityPage.HOME }
            }
        }
        CommunityPage.NEW_GROUP -> {
            val contacts by viewModel.allContacts.collectAsStateWithLifecycle()
            NewGroupScreen(
                ownJid = status.ownJid,
                chats = chats,
                contacts = contacts,
                onBack = { page = CommunityPage.HOME },
                onCreate = { name, photo, people ->
                    val made = viewModel.createCommunityGroup(jid, name, photo, people.map { it.phoneJid ?: it.jid })
                    if (made != null) {
                        info = viewModel.communityInfo(jid) ?: info
                        page = CommunityPage.HOME
                    }
                    made != null
                }
            )
        }
        CommunityPage.MEMBERS -> CommunityMembersScreen(jid, info?.people.orEmpty(), viewModel) { page = CommunityPage.HOME }
    }
}

@Composable
private fun CommunityHome(
    jid: String,
    row: ChatEntity?,
    info: CommunityInfo?,
    loading: Boolean,
    busy: Boolean,
    isAdmin: Boolean,
    isOwner: Boolean,
    chats: List<ChatEntity>,
    onBack: () -> Unit,
    onOpenChat: (String) -> Unit,
    onPage: (CommunityPage) -> Unit,
    onPhoto: (File) -> Unit,
    onRename: (String) -> Unit,
    onDescribe: (String) -> Unit,
    onJoin: (CommunityGroup) -> Unit,
    onTakeOut: (String) -> Unit,
    onLeave: (deactivate: Boolean) -> Unit
) {
    val colors = LocalWaColors.current
    val lists = remember(jid, chats, info) { communityLists(jid, chats, info) }
    val name = info?.name?.takeIf { it.isNotBlank() } ?: row?.name?.takeIf { it.isNotBlank() } ?: stringResource(R.string.glass_chrome_community)
    val description = info?.description ?: row?.aboutText.orEmpty()
    val groupCount = info?.groups?.size ?: (lists.mine.size + if (lists.announcements != null) 1 else 0)
    var editing by remember { mutableStateOf<String?>(null) }
    var asking by remember { mutableStateOf<String?>(null) }
    var takingOut by remember { mutableStateOf<ChatEntity?>(null) }
    val pickPhoto = rememberSquarePhotoPicker(onPhoto)

    PickerPage(
        title = name,
        subtitle = null,
        onBack = onBack,
        actions = if (loading || busy) ({
            CircularProgressIndicator(Modifier.padding(end = 16.dp).size(20.dp), color = colors.accentGreen, strokeWidth = 2.dp)
        }) else null
    ) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp)) {
            item(key = "head") {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(Modifier.clip(BadgeRoom).clickable(enabled = isAdmin, role = Role.Button, onClick = pickPhoto).padding(6.dp)) {
                        CommunityPhoto(row?.avatarPath, 100.dp)
                        if (isAdmin) Box(
                            Modifier.align(Alignment.BottomEnd).offset(4.dp, 4.dp).size(30.dp).clip(CircleShape).background(colors.accentGreen),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.PhotoCamera, stringResource(R.string.photo_change),
                                tint = colors.accentGreen.contrastingContentColor(), modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(name, color = colors.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
                    Text(
                        stringResource(R.string.glass_chrome_community) + " · " + pluralStringResource(R.plurals.community_groups, groupCount, groupCount),
                        color = colors.textSecondary, fontSize = 15.sp
                    )
                    if (description.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Text(description, color = colors.textPrimary, fontSize = 15.sp, textAlign = TextAlign.Center)
                    }
                }
            }
            lists.announcements?.let { a ->
                item(key = "announcements") {
                    GroupLine(
                        photo = { CommunityPhoto(null, 44.dp, Icons.Rounded.Campaign) },
                        name = stringResource(R.string.home_announcements),
                        about = stripPreviewEmoji(a.lastMessagePreview),
                        onClick = { onOpenChat(a.jid) }
                    )
                }
            }
            if (isAdmin || info?.membersCanAddGroups == true) {
                item(key = "new_group") { ActionRow(Icons.Rounded.GroupAdd, stringResource(R.string.group_new), { onPage(CommunityPage.NEW_GROUP) }) }
            }
            if (isAdmin) item(key = "add_groups") {
                ActionRow(Icons.Rounded.Group, stringResource(R.string.community_add_groups), { onPage(CommunityPage.ADD_GROUPS) })
            }
            if (lists.mine.isNotEmpty()) {
                item(key = "mine_label") { SectionLabel(stringResource(R.string.community_my_groups)) }
                items(lists.mine, key = { it.jid }) { g ->
                    GroupLine(
                        photo = { ContactAvatar(jid = g.jid, avatarPath = g.avatarPath, isGroup = true, size = 44.dp) },
                        name = g.name.ifBlank { g.jid.substringBefore("@") },
                        about = stripPreviewEmoji(g.lastMessagePreview),
                        onClick = { onOpenChat(g.jid) },
                        trailing = if (!isAdmin) null else ({
                            IconButton(onClick = { takingOut = g }) {
                                Icon(Icons.Rounded.RemoveCircleOutline, stringResource(R.string.community_remove_group), tint = colors.textSecondary)
                            }
                        })
                    )
                }
            }
            if (lists.others.isNotEmpty()) {
                item(key = "others_label") { SectionLabel(stringResource(R.string.community_other_groups)) }
                items(lists.others, key = { it.jid }) { g ->
                    GroupLine(
                        photo = { ContactAvatar(jid = g.jid, avatarPath = null, isGroup = true, size = 44.dp, hideAvatar = true) },
                        name = g.name.ifBlank { g.jid.substringBefore("@") },
                        about = if (g.size > 0) pluralStringResource(R.plurals.community_members, g.size, g.size) else "",
                        onClick = null,
                        trailing = {
                            TextButton(onClick = { onJoin(g) }, enabled = !busy) {
                                Text(stringResource(R.string.community_join), color = colors.accentGreen, fontWeight = FontWeight.Medium)
                            }
                        }
                    )
                }
            }
            item(key = "band") {
                Spacer(Modifier.height(8.dp))
                Box(Modifier.fillMaxWidth().height(8.dp).background(colors.elevatedBar.copy(alpha = 0.45f)))
            }
            item(key = "members") { PlainAction(Icons.Rounded.Group, stringResource(R.string.community_see_members)) { onPage(CommunityPage.MEMBERS) } }
            if (isAdmin) {
                item(key = "rename") { PlainAction(Icons.Rounded.Edit, stringResource(R.string.community_edit_name)) { editing = "name" } }
                item(key = "describe") { PlainAction(Icons.Rounded.Notes, stringResource(R.string.community_edit_description)) { editing = "description" } }
            }
            item(key = "exit") {
                PlainAction(Icons.AutoMirrored.Rounded.Logout, stringResource(R.string.community_exit), colors.antiDeleteRed) { asking = "exit" }
            }
            if (isOwner) item(key = "deactivate") {
                PlainAction(Icons.Rounded.DeleteForever, stringResource(R.string.community_deactivate), colors.antiDeleteRed) { asking = "deactivate" }
            }
        }
    }

    editing?.let { field ->
        val isName = field == "name"
        var draft by remember(field) { mutableStateOf(if (isName) name else description) }
        AlertDialog(
            onDismissRequest = { editing = null },
            containerColor = colors.elevatedBar,
            title = { Text(stringResource(if (isName) R.string.community_name else R.string.community_description), color = colors.textPrimary) },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { if (it.length <= if (isName) 100 else 2048) draft = it },
                    singleLine = isName, maxLines = if (isName) 1 else 6, modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(enabled = !isName || draft.isNotBlank(), onClick = {
                    editing = null
                    val text = draft.trim()
                    if (isName && text != name) onRename(text) else if (!isName && text != description) onDescribe(text)
                }) { Text(stringResource(R.string.common_save), color = colors.brightGreen) }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text(stringResource(R.string.common_cancel), color = colors.textSecondary) } }
        )
    }
    asking?.let { what ->
        val deactivate = what == "deactivate"
        AskDialog(
            title = stringResource(if (deactivate) R.string.community_deactivate_question else R.string.community_exit_question, name),
            text = stringResource(if (deactivate) R.string.community_deactivate_note else R.string.community_exit_note),
            action = stringResource(if (deactivate) R.string.community_deactivate else R.string.community_exit),
            onDismiss = { asking = null },
            onConfirm = { asking = null; onLeave(deactivate) }
        )
    }
    takingOut?.let { g ->
        AskDialog(
            title = stringResource(R.string.community_remove_group_question, g.name),
            text = stringResource(R.string.community_remove_group_note),
            action = stringResource(R.string.community_remove_group),
            onDismiss = { takingOut = null },
            onConfirm = { takingOut = null; onTakeOut(g.jid) }
        )
    }
}

@Composable
internal fun AskDialog(title: String, text: String, action: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    val colors = LocalWaColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.elevatedBar,
        title = { Text(title, color = colors.textPrimary) },
        text = { Text(text, color = colors.textSecondary) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(action, color = colors.antiDeleteRed) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel), color = colors.textSecondary) } }
    )
}

@Composable
private fun GroupLine(
    photo: @Composable () -> Unit,
    name: String,
    about: String,
    onClick: (() -> Unit)?,
    trailing: (@Composable () -> Unit)? = null
) {
    val colors = LocalWaColors.current
    Row(
        Modifier.fillMaxWidth().let { if (onClick != null) it.clickable(onClick = onClick) else it }.padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        photo()
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(name, color = colors.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (about.isNotBlank()) Text(about, color = colors.textSecondary, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        trailing?.invoke()
    }
}

@Composable
internal fun PlainAction(icon: ImageVector, label: String, tint: Color = LocalWaColors.current.textPrimary, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).padding(horizontal = 26.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(24.dp))
        Text(label, color = tint, fontSize = 16.sp)
    }
}

/** Ticks groups you already have, to put them in the community. */
@Composable
private fun AddGroupsScreen(chats: List<ChatEntity>, busy: Boolean, onBack: () -> Unit, onDone: (List<String>) -> Unit) {
    val colors = LocalWaColors.current
    var query by remember { mutableStateOf("") }
    var searching by remember { mutableStateOf(false) }
    var picked by remember { mutableStateOf(emptySet<String>()) }
    val shown = remember(chats, query) { groupsToAdd(chats, query) }
    PickerPage(
        title = stringResource(R.string.community_add_groups),
        subtitle = stringResource(R.string.community_add_groups_note),
        query = query,
        onQuery = { query = it },
        searching = searching,
        onSearching = { searching = it },
        searchHint = stringResource(R.string.community_search_groups),
        onBack = onBack,
        fab = if (picked.isEmpty()) null else ({
            RoundFab(Icons.Rounded.Check, stringResource(R.string.common_done), busy) { if (!busy) onDone(picked.toList()) }
        })
    ) {
        if (shown.isEmpty()) Text(
            stringResource(R.string.community_no_groups_to_add), color = colors.textSecondary, fontSize = 15.sp,
            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(32.dp)
        )
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp)) {
            items(shown, key = { it.jid }) { g ->
                PersonRow(
                    g.jid, g.name.ifBlank { g.jid.substringBefore("@") }, "", g.avatarPath,
                    ticked = g.jid in picked, isGroup = true,
                    onClick = { picked = if (g.jid in picked) picked - g.jid else picked + g.jid }
                )
            }
        }
    }
}

/** A phone number keeps its plus sign in front in Arabic too. */
private fun leftToRight(phone: String) = if (phone.isBlank()) "" else "\u2066$phone\u2069"

/** Everyone in the community's groups, admins first. */
@Composable
private fun CommunityMembersScreen(jid: String, admins: List<CommunityPerson>, viewModel: MainViewModel, onBack: () -> Unit) {
    val colors = LocalWaColors.current
    val status by viewModel.bridgeStatus.collectAsStateWithLifecycle()
    val meta by viewModel.participantMeta.collectAsStateWithLifecycle()
    val chats by viewModel.allChats.collectAsStateWithLifecycle()
    val contacts by viewModel.allContacts.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    var searching by remember { mutableStateOf(false) }
    var people by remember(jid) { mutableStateOf<List<CommunityPerson>?>(null) }
    LaunchedEffect(jid) {
        people = viewModel.social("community.members", mapOf("jid" to jid), Social.KEEP_MS)?.let(::parsePeople) ?: admins
    }
    val adminJids = remember(admins) { admins.filter { it.admin }.flatMap { listOf(it.jid, it.phoneJid) }.filter { it.isNotBlank() }.toSet() }
    val rows = remember(people, adminJids, meta, chats, contacts, status.ownJid) {
        val chatsByJid = chats.associateBy { it.jid }
        val contactsByJid = contacts.associateBy { it.jid }
        val lidToPn = HashMap(WaRealtimeService.persistedLidToPn)
        people.orEmpty().map { p ->
            val who = ParticipantDisplayResolver.resolve(
                rawJidOrText = p.phoneJid.ifBlank { p.jid },
                ownJid = status.ownJid,
                ownLid = status.ownLid,
                participantMeta = meta,
                chatsByJid = chatsByJid,
                contactsByJid = contactsByJid,
                lidToPn = lidToPn,
                prefixPushWithTilde = false
            )
            Triple(p.jid, who, p.jid in adminJids || p.phoneJid in adminJids)
        }.sortedWith(compareByDescending<Triple<String, *, Boolean>> { it.third }.thenBy { (_, who, _) ->
            (who as com.wa.beastclient.domain.contacts.ParticipantDisplayResult).primary.lowercase()
        })
    }
    val shown = remember(rows, query) { rows.filter { it.second.primary.contains(query.trim(), true) || it.second.secondaryPhone.contains(query.trim()) } }
    PickerPage(
        title = stringResource(R.string.community_members_title),
        subtitle = people?.let { pluralStringResource(R.plurals.community_members, it.size, it.size) },
        query = query,
        onQuery = { query = it },
        searching = searching,
        onSearching = { searching = it },
        onBack = onBack
    ) {
        if (people == null) Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = colors.accentGreen)
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
            items(shown, key = { it.first }) { (id, who, admin) ->
                PersonRow(
                    who.canonicalJid.ifBlank { id }, who.primary,
                    if (admin) stringResource(R.string.community_admin) else leftToRight(who.secondaryPhone), who.avatarPath, onClick = null
                )
            }
        }
    }
}
