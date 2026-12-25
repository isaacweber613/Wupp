package com.wa.beastclient.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.AirplanemodeInactive
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wa.beastclient.R
import com.wa.beastclient.domain.appearance.ModsConfig
import com.wa.beastclient.ui.theme.LocalWaColors
import com.wa.beastclient.ui.theme.tealBarColor
import kotlin.math.floor

/** Narrow icon-only tabs; everything else shows its name. */
private const val COMMUNITIES_TAB = 2
private const val YOU_TAB = 3

internal data class TopTabsHeaderActions(
    val onToggleAirplane: () -> Unit = {},
    val onToggleNight: () -> Unit = {},
    val onSearch: (String) -> Unit = {},
    val onCamera: () -> Unit = {},
    val onTitle: () -> Unit = {},
    val onSelectTab: (Int) -> Unit = {}
)

/**
 * Home's top bar in the Teal layout: the name with small tools beside it, and the tabs right
 * under it. Also drawn as the live preview on the Mods page.
 */
@Composable
internal fun TopTabsHomeHeader(
    title: String,
    tabs: List<Int>,
    currentTab: Int,
    /** Where a finger swipe is right now, as page + fraction in [tabs] order; null when resting. */
    livePosition: (() -> Float?)?,
    unreadChats: Int,
    unreadGroups: Int,
    mods: ModsConfig,
    airplaneOn: Boolean,
    showCamera: Boolean,
    searchQuery: String,
    actions: TopTabsHeaderActions,
    menu: List<Pair<Int, () -> Unit>>,
    modifier: Modifier = Modifier,
    underStatusBar: Boolean = false,
    /** False for the preview on the Mods page: it only shows, taps do nothing. */
    interactive: Boolean = true
) {
    val dark = LocalWaColors.current.isDark
    val bar = tealBarColor(dark)
    val tint = Color.White
    var searching by rememberSaveable { mutableStateOf(false) }
    if (searchQuery.isNotEmpty() && !searching) searching = true
    Column(modifier = modifier.fillMaxWidth().background(bar).then(if (underStatusBar) Modifier.statusBarsPadding() else Modifier)) {
        Row(
            modifier = Modifier.fillMaxWidth().height(56.dp).padding(start = 16.dp, end = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (searching) {
                HeaderSearchField(
                    query = searchQuery,
                    onQuery = actions.onSearch,
                    onClose = {
                        searching = false
                        actions.onSearch("")
                    }
                )
            } else {
                Text(
                    text = title,
                    color = tint,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .clickable(enabled = mods.titleOpensLocked, onClick = actions.onTitle)
                        .padding(vertical = 8.dp)
                )
                if (mods.showAirplane) {
                    HeaderIcon(
                        if (airplaneOn) Icons.Rounded.AirplanemodeActive else Icons.Rounded.AirplanemodeInactive,
                        R.string.mods_airplane, actions.onToggleAirplane
                    )
                }
                if (mods.showNightToggle) {
                    HeaderIcon(
                        if (dark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        R.string.mods_night_mode, actions.onToggleNight
                    )
                }
                HeaderIcon(Icons.Rounded.Search, R.string.ui_home_appearance_search) { searching = interactive }
                if (showCamera) HeaderIcon(Icons.Outlined.PhotoCamera, R.string.chat_camera, actions.onCamera)
                var menuOpen by remember { mutableStateOf(false) }
                Box {
                    HeaderIcon(Icons.Rounded.MoreVert, R.string.home_menu) { menuOpen = menu.isNotEmpty() }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        menu.forEach { (label, action) ->
                            DropdownMenuItem(
                                text = { Text(stringResource(label), fontSize = 16.sp) },
                                onClick = {
                                    menuOpen = false
                                    action()
                                }
                            )
                        }
                    }
                }
            }
        }
        HeaderTabs(tabs.filter { it != YOU_TAB }, currentTab, livePosition, unreadChats, unreadGroups, bar, actions.onSelectTab)
    }
}

@Composable
private fun HeaderIcon(icon: ImageVector, label: Int, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(44.dp)) {
        Icon(icon, contentDescription = stringResource(label), tint = Color.White, modifier = Modifier.size(23.dp))
    }
}

@Composable
private fun RowScope.HeaderSearchField(query: String, onQuery: (String) -> Unit, onClose: () -> Unit) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    HeaderIcon(Icons.AutoMirrored.Rounded.ArrowBack, R.string.full_screen_status_viewer_back, onClose)
    BasicTextField(
        value = query,
        onValueChange = onQuery,
        singleLine = true,
        textStyle = TextStyle(color = Color.White, fontSize = 18.sp),
        cursorBrush = SolidColor(Color.White),
        modifier = Modifier.weight(1f).padding(start = 8.dp).focusRequester(focus),
        decorationBox = { field ->
            if (query.isEmpty()) {
                Text(stringResource(R.string.ui_home_appearance_search), color = Color.White.copy(alpha = 0.7f), fontSize = 18.sp)
            }
            field()
        }
    )
}

@Composable
private fun HeaderTabs(
    tabs: List<Int>,
    currentTab: Int,
    livePosition: (() -> Float?)?,
    unreadChats: Int,
    unreadGroups: Int,
    bar: Color,
    onSelectTab: (Int) -> Unit
) {
    // Left edge and width of each tab, so the line can glide between tabs of different widths.
    val spans = remember(tabs) { mutableStateMapOf<Int, Pair<Float, Float>>() }
    val resting by animateFloatAsState(tabs.indexOf(currentTab).coerceAtLeast(0).toFloat(), label = "top_tab_line")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .drawWithContent {
                drawContent()
                val pos = (livePosition?.invoke() ?: resting).coerceIn(0f, (tabs.size - 1).coerceAtLeast(0).toFloat())
                val from = floor(pos).toInt()
                val a = spans[from] ?: return@drawWithContent
                val b = spans[from + 1] ?: a
                val t = pos - from
                drawRect(
                    color = Color.White,
                    topLeft = Offset(a.first + (b.first - a.first) * t, size.height - 3.dp.toPx()),
                    size = Size(a.second + (b.second - a.second) * t, 3.dp.toPx())
                )
            },
        verticalAlignment = Alignment.CenterVertically
    ) {
        tabs.forEachIndexed { index, id ->
            val active = id == currentTab
            val name = stringResource(topTabTitle(id))
            Row(
                modifier = Modifier
                    .then(if (id == COMMUNITIES_TAB) Modifier.width(52.dp) else Modifier.weight(1f))
                    .fillMaxHeight()
                    .onGloballyPositioned { spans[index] = it.positionInParent().x to it.size.width.toFloat() }
                    .clickable(role = Role.Tab) { onSelectTab(id) }
                    .semantics {
                        selected = active
                        contentDescription = name
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                val ink = if (active) Color.White else Color.White.copy(alpha = 0.7f)
                if (id == COMMUNITIES_TAB) {
                    Icon(Icons.Rounded.Groups, contentDescription = null, tint = ink, modifier = Modifier.size(24.dp))
                } else {
                    Text(
                        text = name.uppercase(),
                        color = ink,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
                val count = when (id) {
                    0 -> unreadChats
                    4 -> unreadGroups
                    else -> 0
                }
                if (count > 0) {
                    Spacer(Modifier.width(5.dp))
                    Box(
                        modifier = Modifier.clip(CircleShape).background(ink).padding(horizontal = 6.dp, vertical = 1.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(if (count > 999) "999+" else count.toString(), color = bar, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

private fun topTabTitle(tab: Int): Int = when (tab) {
    4 -> R.string.nav_groups
    1 -> R.string.mods_tab_status
    6 -> R.string.nav_channels
    COMMUNITIES_TAB -> R.string.nav_communities
    5 -> R.string.nav_calls
    else -> R.string.nav_chats
}

/** The round plus button of the Teal layout. It opens a short column of shortcuts. */
@Composable
internal fun PlusShortcutsButton(
    lastSeenHidden: Boolean,
    onNewChat: () -> Unit,
    onMessageNumber: () -> Unit,
    onToggleLastSeen: () -> Unit,
    onMods: () -> Unit
) {
    val colors = LocalWaColors.current
    var open by remember { mutableStateOf(false) }
    val turn by animateFloatAsState(if (open) 45f else 0f, label = "plus_turn")
    androidx.activity.compose.BackHandler(enabled = open) { open = false }
    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        AnimatedVisibility(
            visible = open,
            enter = fadeIn() + scaleIn(transformOrigin = androidx.compose.ui.graphics.TransformOrigin(1f, 1f)),
            exit = fadeOut() + scaleOut(transformOrigin = androidx.compose.ui.graphics.TransformOrigin(1f, 1f))
        ) {
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                @Composable
                fun shortcut(icon: ImageVector, label: Int, action: () -> Unit) {
                    val run = {
                        open = false
                        action()
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(label),
                            color = colors.textPrimary,
                            fontSize = 14.sp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.elevatedBar)
                                .clickable(onClick = run)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Box(modifier = Modifier.width(56.dp), contentAlignment = Alignment.Center) {
                            SmallFloatingActionButton(
                                onClick = run,
                                shape = CircleShape,
                                containerColor = colors.brightGreen,
                                contentColor = Color.White
                            ) { Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp)) }
                        }
                    }
                }
                shortcut(Icons.Rounded.Tune, R.string.mods_title, onMods)
                shortcut(
                    if (lastSeenHidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                    if (lastSeenHidden) R.string.mods_show_last_seen else R.string.mods_freeze_last_seen,
                    onToggleLastSeen
                )
                shortcut(Icons.Rounded.Dialpad, R.string.mods_message_number, onMessageNumber)
                shortcut(Icons.AutoMirrored.Rounded.Chat, R.string.ui_home_appearance_new_chat, onNewChat)
            }
        }
        FloatingActionButton(
            onClick = { open = !open },
            shape = CircleShape,
            containerColor = colors.brightGreen,
            contentColor = Color.White
        ) {
            Icon(
                Icons.Rounded.Add,
                contentDescription = stringResource(R.string.mods_shortcuts),
                modifier = Modifier.size(26.dp).rotate(turn)
            )
        }
    }
}

/** Opens a chat with a number that isn't saved. Nothing is sent or looked up until a message goes out. */
@Composable
internal fun MessageNumberDialog(onDismiss: () -> Unit, onOpen: (jid: String) -> Unit) {
    val colors = LocalWaColors.current
    var number by rememberSaveable { mutableStateOf("") }
    val digits = number.filter { it.isDigit() }.trimStart('0')
    // Phone numbers with their country code have 7 to 15 digits (ITU E.164).
    val valid = digits.length in 7..15
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.elevatedBar,
        title = { Text(stringResource(R.string.mods_message_number), color = colors.textPrimary) },
        text = {
            OutlinedTextField(
                value = number,
                onValueChange = { number = it },
                singleLine = true,
                label = { Text(stringResource(R.string.mods_number_hint)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.brightGreen,
                    focusedLabelColor = colors.brightGreen,
                    cursorColor = colors.brightGreen,
                    unfocusedBorderColor = colors.textSecondary
                )
            )
        },
        confirmButton = {
            TextButton(enabled = valid, onClick = { onOpen("$digits@s.whatsapp.net") }) {
                Text(stringResource(R.string.mods_open_chat), color = if (valid) colors.brightGreen else colors.textSecondary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel), color = colors.textSecondary) }
        }
    )
}
