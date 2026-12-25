package com.wa.beastclient.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.wa.beastclient.R
import com.wa.beastclient.core.service.WaRealtimeService
import com.wa.beastclient.data.db.ChatEntity
import com.wa.beastclient.data.db.ContactEntity
import com.wa.beastclient.domain.contacts.ContactDirectory
import com.wa.beastclient.domain.contacts.DirectoryPerson
import com.wa.beastclient.domain.stealth.StealthMatrixManager
import com.wa.beastclient.ui.components.PhotoCropDialog
import com.wa.beastclient.ui.theme.LocalWaColors
import com.wa.beastclient.ui.theme.contrastingContentColor
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Everyone who can be messaged, one entry per person, in the order the pickers show them. */
@Composable
private fun rememberPeople(chats: List<ChatEntity>, contacts: List<ContactEntity>, ownJid: String): List<DirectoryPerson> =
    remember(chats, contacts, ownJid) {
        ContactDirectory.build(
            contacts = contacts,
            chats = chats,
            ownJid = ownJid,
            lidToPn = HashMap(WaRealtimeService.persistedLidToPn)
        ).sortedWith(contactPickerOrder)
    }

/** People you know; with a search, also strangers from your groups. */
internal fun searchPeople(people: List<DirectoryPerson>, query: String): List<DirectoryPerson> {
    val q = query.trim().lowercase()
    if (q.isEmpty()) return people.filter { it.isKnown }
    val digits = q.filter { it.isDigit() }
    return people.filter { it.matchesPickerQuery(q, digits) }
}

/** The page behind the new chat button: start a group, add a contact, or pick who to write to. */
@Composable
internal fun SelectContactScreen(
    ownJid: String,
    chats: List<ChatEntity>,
    contacts: List<ContactEntity>,
    onBack: () -> Unit,
    onSelectChat: (String) -> Unit,
    onNewGroup: () -> Unit,
    onOpenQrScanner: () -> Unit,
    onFindUsername: (String) -> Unit
) {
    val context = LocalContext.current
    val colors = LocalWaColors.current
    var query by remember { mutableStateOf("") }
    var searching by remember { mutableStateOf(false) }
    val people = rememberPeople(chats, contacts, ownJid)
    val known = remember(people) { people.count { it.isKnown } }
    val shown = remember(people, query) { searchPeople(people, query) }
    val self = remember(ownJid, chats, contacts) {
        val jid = StealthMatrixManager.canonicalSelfChatJid(ownJid)
        if (jid.isBlank()) return@remember null
        val chat = chats.firstOrNull { StealthMatrixManager.isSelfChatJid(it.jid, ownJid) }
        val contact = contacts.firstOrNull { StealthMatrixManager.isSelfChatJid(it.jid, ownJid) }
        ChatEntity(
            jid = chat?.jid?.takeIf { it.isNotBlank() } ?: jid,
            name = chat?.name?.takeIf { it.isNotBlank() } ?: contact?.name.orEmpty().ifBlank { "+${jid.substringBefore("@")}" },
            avatarPath = chat?.avatarPath?.takeIf { it.isNotBlank() } ?: contact?.avatarPath
        )
    }
    val noContactsApp = stringResource(R.string.chat_no_contacts_app_available)
    PickerPage(
        title = stringResource(R.string.ui_home_select_contact),
        subtitle = pluralStringResource(R.plurals.contact_count, known, known),
        query = query,
        onQuery = { query = it },
        searching = searching,
        onSearching = { searching = it },
        onBack = onBack
    ) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
            if (query.isBlank()) {
                item(key = "new_group") {
                    ActionRow(Icons.Rounded.GroupAdd, stringResource(R.string.group_new), onNewGroup)
                }
                item(key = "new_contact") {
                    ActionRow(Icons.Rounded.PersonAdd, stringResource(R.string.ui_home_new_contact), {
                        val insert = Intent(ContactsContract.Intents.Insert.ACTION).apply {
                            type = ContactsContract.RawContacts.CONTENT_TYPE
                        }
                        runCatching { context.startActivity(insert) }
                            .onFailure { Toast.makeText(context, noContactsApp, Toast.LENGTH_SHORT).show() }
                    }) {
                        IconButton(onClick = onOpenQrScanner) {
                            Icon(
                                Icons.Rounded.QrCode2,
                                stringResource(R.string.home_scan_or_show_qr_code),
                                tint = colors.textSecondary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }
            if (query.isBlank() || query.trim().startsWith("@")) {
                item(key = "find_username") {
                    ActionRow(Icons.Rounded.AlternateEmail, stringResource(R.string.username_find_title), {
                        onFindUsername(query.trim().takeIf { it.startsWith("@") }.orEmpty())
                    })
                }
            }
            if (query.isBlank()) {
                item(key = "label") { SectionLabel(stringResource(R.string.contacts_label)) }
                self?.let { me ->
                    item(key = "self") {
                        PersonRow(
                            jid = me.jid,
                            name = stringResource(R.string.contact_you_name, me.name),
                            about = stringResource(R.string.home_message_yourself),
                            avatarPath = me.avatarPath,
                            onClick = { onSelectChat(me.jid) }
                        )
                    }
                }
            }
            val digits = query.filter { it.isDigit() }
            if (digits.length >= 6 &&
                !StealthMatrixManager.isSelfChatJid("$digits@s.whatsapp.net", ownJid) &&
                shown.none { it.phone.filter { c -> c.isDigit() } == digits }
            ) {
                item(key = "direct") {
                    ActionRow(Icons.Rounded.PersonAdd, stringResource(R.string.home_start_chat_with, digits), {
                        onSelectChat("$digits@s.whatsapp.net")
                    })
                }
            }
            items(shown, key = { it.jid }) { p ->
                PersonRow(p.jid, p.displayName, p.aboutText, p.avatarPath, onClick = { onSelectChat(p.jid) })
            }
        }
    }
}

/** Ticks one or more people, for a new group or to add to one. [skip] hides people already in it. */
@Composable
internal fun PickPeopleScreen(
    title: String,
    ownJid: String,
    chats: List<ChatEntity>,
    contacts: List<ContactEntity>,
    initial: List<DirectoryPerson> = emptyList(),
    skip: (DirectoryPerson) -> Boolean = { false },
    doneIcon: ImageVector = Icons.AutoMirrored.Rounded.ArrowForward,
    onBack: () -> Unit,
    onDone: (List<DirectoryPerson>) -> Unit
) {
    val colors = LocalWaColors.current
    var query by remember { mutableStateOf("") }
    var searching by remember { mutableStateOf(false) }
    var picked by remember { mutableStateOf(initial) }
    val everyone = rememberPeople(chats, contacts, ownJid)
    val people = remember(everyone, skip) { everyone.filterNot(skip) }
    val shown = remember(people, query) { searchPeople(people, query) }
    fun toggle(p: DirectoryPerson) {
        picked = if (picked.any { it.jid == p.jid }) picked.filterNot { it.jid == p.jid } else picked + p
    }
    PickerPage(
        title = title,
        subtitle = if (picked.isEmpty()) stringResource(R.string.group_add_members).takeIf { it != title }
        else stringResource(R.string.group_picked_of, picked.size, people.count { it.isKnown }),
        query = query,
        onQuery = { query = it },
        searching = searching,
        onSearching = { searching = it },
        onBack = onBack,
        fab = if (picked.isEmpty()) null else ({
            RoundFab(doneIcon, stringResource(R.string.common_done)) { onDone(picked) }
        })
    ) {
        if (picked.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp),
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
            ) {
                items(picked, key = { it.jid }) { p -> PickedPerson(p) { toggle(p) } }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(colors.divider))
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp)) {
            items(shown, key = { it.jid }) { p ->
                PersonRow(
                    p.jid, p.displayName, p.aboutText, p.avatarPath,
                    ticked = picked.any { it.jid == p.jid },
                    onClick = { toggle(p) }
                )
            }
        }
    }
}

/** Pick people, then give the group a name and a photo. */
@Composable
internal fun NewGroupScreen(
    ownJid: String,
    chats: List<ChatEntity>,
    contacts: List<ContactEntity>,
    onBack: () -> Unit,
    onCreate: suspend (name: String, photo: File?, people: List<DirectoryPerson>) -> Boolean
) {
    val colors = LocalWaColors.current
    val scope = rememberCoroutineScope()
    var people by remember { mutableStateOf<List<DirectoryPerson>>(emptyList()) }
    var naming by remember { mutableStateOf(false) }
    if (!naming) {
        PickPeopleScreen(
            title = stringResource(R.string.group_new),
            ownJid = ownJid,
            chats = chats,
            contacts = contacts,
            initial = people,
            onBack = onBack,
            onDone = {
                people = it
                naming = true
            }
        )
        return
    }
    var name by remember { mutableStateOf("") }
    var photo by remember { mutableStateOf<File?>(null) }
    var busy by remember { mutableStateOf(false) }
    val pickPhoto = rememberSquarePhotoPicker { photo = it }
    PickerPage(
        title = stringResource(R.string.group_new),
        subtitle = null,
        onBack = { if (!busy) naming = false },
        fab = {
            RoundFab(Icons.Rounded.Check, stringResource(R.string.group_create), busy) {
                if (name.isNotBlank() && !busy) {
                    busy = true
                    scope.launch {
                        // Creating a group asks WhatsApp once; a second tap must not make a second group.
                        if (!onCreate(name.trim(), photo, people)) busy = false
                    }
                }
            }
        }
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.size(52.dp).clip(CircleShape).background(colors.pillInactiveBg)
                    .clickable(role = Role.Button, onClick = pickPhoto),
                contentAlignment = Alignment.Center
            ) {
                photo?.let {
                    AsyncImage(it, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                } ?: Icon(
                    Icons.Rounded.PhotoCamera,
                    stringResource(R.string.photo_change),
                    tint = colors.textSecondary,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            // WhatsApp takes up to 100 characters.
            TextField(
                value = name,
                onValueChange = { if (it.length <= 100) name = it },
                placeholder = { Text(stringResource(R.string.group_name)) },
                singleLine = true,
                colors = plainFieldColors(underline = true),
                modifier = Modifier.weight(1f)
            )
        }
        SectionLabel(stringResource(R.string.group_members_count, people.size))
        LazyRow(contentPadding = PaddingValues(horizontal = 12.dp)) {
            items(people, key = { it.jid }) { p -> PickedPerson(p, null) }
        }
    }
}

/** Opens the photo picker, then a square crop. [onPhoto] gets a JPEG no larger than 640 by 640. */
@Composable
internal fun rememberSquarePhotoPicker(onPhoto: (File) -> Unit): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var cropping by remember { mutableStateOf<File?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) scope.launch {
            cropping = withContext(Dispatchers.IO) {
                runCatching {
                    File(context.cacheDir, "wupp_crop_source_${System.currentTimeMillis()}").also { out ->
                        context.contentResolver.openInputStream(uri)!!.use { input -> out.outputStream().use(input::copyTo) }
                    }
                }.getOrNull()
            }
        }
    }
    cropping?.let { source ->
        PhotoCropDialog(
            sourceFile = source,
            square = true,
            onCancel = { cropping = null; source.delete() },
            onDone = { cropped ->
                cropping = null
                source.delete()
                scope.launch {
                    withContext(Dispatchers.IO) { shrinkProfilePhoto(cropped) }?.let(onPhoto)
                }
            }
        )
    }
    return {
        com.wa.beastclient.domain.security.AppLockManager.suspendNextBackgroundLock()
        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }
}

private fun shrinkProfilePhoto(file: File): File? = runCatching {
    val raw = android.graphics.BitmapFactory.decodeFile(file.absolutePath) ?: return null
    val side = minOf(raw.width, raw.height)
    val square = android.graphics.Bitmap.createBitmap(raw, (raw.width - side) / 2, (raw.height - side) / 2, side, side)
    val small = if (side > 640) android.graphics.Bitmap.createScaledBitmap(square, 640, 640, true) else square
    file.outputStream().use { small.compress(android.graphics.Bitmap.CompressFormat.JPEG, 88, it) }
    file
}.getOrNull()

/** A full page with a back arrow, a title and, when [onQuery] is given, search. */
@Composable
internal fun PickerPage(
    title: String,
    subtitle: String?,
    onBack: () -> Unit,
    query: String = "",
    onQuery: ((String) -> Unit)? = null,
    searching: Boolean = false,
    onSearching: (Boolean) -> Unit = {},
    searchHint: String = stringResource(R.string.ui_in_app_contact_picker_search_name_or_number),
    onSearch: (() -> Unit)? = null,
    actions: (@Composable () -> Unit)? = null,
    fab: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalWaColors.current
    val back = {
        if (searching) {
            onSearching(false)
            onQuery?.invoke("")
        } else onBack()
        Unit
    }
    BackHandler(onBack = back)
    Box(Modifier.fillMaxSize().background(colors.appSurface).navigationBarsPadding().imePadding()) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Row(Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = back) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.full_screen_status_viewer_back), tint = colors.textPrimary)
                }
                if (searching && onQuery != null) {
                    val focus = remember { FocusRequester() }
                    LaunchedEffect(Unit) { focus.requestFocus() }
                    TextField(
                        value = query,
                        onValueChange = onQuery,
                        placeholder = { Text(searchHint) },
                        singleLine = true,
                        keyboardOptions = if (onSearch != null) KeyboardOptions(imeAction = ImeAction.Search) else KeyboardOptions.Default,
                        keyboardActions = KeyboardActions(onSearch = { onSearch?.invoke() }),
                        colors = plainFieldColors(underline = false),
                        modifier = Modifier.weight(1f).focusRequester(focus)
                    )
                } else {
                    Column(Modifier.weight(1f).padding(start = 8.dp)) {
                        Text(title, color = colors.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (subtitle != null) Text(subtitle, color = colors.textSecondary, fontSize = 13.sp, maxLines = 1)
                    }
                    if (onQuery != null) IconButton(onClick = { onSearching(true) }) {
                        Icon(Icons.Rounded.Search, stringResource(R.string.ui_home_appearance_search), tint = colors.textPrimary)
                    }
                    actions?.invoke()
                }
            }
            content()
        }
        if (fab != null) Box(Modifier.align(Alignment.BottomEnd).padding(20.dp)) { fab() }
    }
}

@Composable
internal fun RoundFab(icon: ImageVector, label: String, busy: Boolean = false, onClick: () -> Unit) {
    val colors = LocalWaColors.current
    val ink = colors.accentGreen.contrastingContentColor()
    FloatingActionButton(onClick = onClick, containerColor = colors.accentGreen, contentColor = ink) {
        if (busy) CircularProgressIndicator(Modifier.size(24.dp), color = ink, strokeWidth = 2.5.dp) else Icon(icon, label)
    }
}

@Composable
internal fun SectionLabel(text: String) = Text(
    text,
    color = LocalWaColors.current.textSecondary,
    fontSize = 14.sp,
    fontWeight = FontWeight.Medium,
    modifier = Modifier.padding(start = 16.dp, top = 14.dp, bottom = 8.dp)
)

@Composable
internal fun ActionRow(icon: ImageVector, label: String, onClick: () -> Unit, trailing: (@Composable () -> Unit)? = null) {
    val colors = LocalWaColors.current
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(42.dp).clip(CircleShape).background(colors.accentGreen), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = colors.accentGreen.contrastingContentColor(), modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(14.dp))
        Text(label, color = colors.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
        trailing?.invoke()
    }
}

@Composable
internal fun PersonRow(
    jid: String,
    name: String,
    about: String,
    avatarPath: String?,
    ticked: Boolean = false,
    isGroup: Boolean = false,
    onClick: (() -> Unit)?
) {
    val colors = LocalWaColors.current
    Row(
        Modifier.fillMaxWidth().let { if (onClick != null) it.clickable(onClick = onClick) else it }.padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box {
            ContactAvatar(jid = jid, avatarPath = avatarPath, isGroup = isGroup, size = 42.dp)
            if (ticked) Box(
                Modifier.align(Alignment.BottomEnd).size(20.dp).clip(CircleShape).background(colors.appSurface).padding(1.5.dp)
                    .clip(CircleShape).background(colors.accentGreen),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.Check, stringResource(R.string.group_person_picked),
                    tint = colors.accentGreen.contrastingContentColor(), modifier = Modifier.size(14.dp)
                )
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(name, color = colors.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (about.isNotBlank()) {
                Text(about, color = colors.textSecondary, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun PickedPerson(person: DirectoryPerson, onRemove: (() -> Unit)?) {
    val colors = LocalWaColors.current
    Column(
        Modifier.width(68.dp).let { if (onRemove != null) it.clickable(onClick = onRemove) else it }.padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box {
            ContactAvatar(jid = person.jid, avatarPath = person.avatarPath, isGroup = false, size = 48.dp)
            if (onRemove != null) Box(
                Modifier.align(Alignment.BottomEnd).size(20.dp).clip(CircleShape).background(colors.pillInactiveBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Close, stringResource(R.string.group_unpick), tint = colors.textPrimary, modifier = Modifier.size(13.dp))
            }
        }
        Text(person.displayName, color = colors.textSecondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
internal fun plainFieldColors(underline: Boolean) = LocalWaColors.current.let { colors ->
    TextFieldDefaults.colors(
        focusedContainerColor = Color.Transparent,
        unfocusedContainerColor = Color.Transparent,
        focusedIndicatorColor = if (underline) colors.accentGreen else Color.Transparent,
        unfocusedIndicatorColor = if (underline) colors.divider else Color.Transparent,
        focusedTextColor = colors.textPrimary,
        unfocusedTextColor = colors.textPrimary,
        cursorColor = colors.accentGreen,
        focusedPlaceholderColor = colors.textSecondary,
        unfocusedPlaceholderColor = colors.textSecondary
    )
}
