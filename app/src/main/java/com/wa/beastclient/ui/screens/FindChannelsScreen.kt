package com.wa.beastclient.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.wa.beastclient.R
import com.wa.beastclient.core.service.Social
import com.wa.beastclient.domain.social.ChannelHit
import com.wa.beastclient.domain.social.ChannelPage
import com.wa.beastclient.domain.social.ChannelPost
import com.wa.beastclient.domain.social.ChannelPreview
import com.wa.beastclient.domain.social.parseChannelPage
import com.wa.beastclient.domain.social.parseChannelPreview
import com.wa.beastclient.domain.social.plus
import com.wa.beastclient.ui.MainViewModel
import com.wa.beastclient.ui.followChannel
import com.wa.beastclient.ui.muteChannel
import com.wa.beastclient.ui.unfollowChannel
import com.wa.beastclient.ui.components.formatChatListTime
import com.wa.beastclient.ui.icons.Icon
import com.wa.beastclient.ui.theme.LocalWaColors
import com.wa.beastclient.ui.theme.contrastingContentColor
import kotlinx.coroutines.launch

/** 950, 12K, 3.4M: the way the phone's language writes it. */
internal fun shortCount(n: Long, locale: java.util.Locale = java.util.Locale.getDefault()): String = runCatching {
    android.icu.text.CompactDecimalFormat.getInstance(locale, android.icu.text.CompactDecimalFormat.CompactStyle.SHORT).format(n)
}.getOrDefault(n.toString())

@Composable
private fun followersText(n: Long) = pluralStringResource(R.plurals.invite_link_followers, n.coerceAtMost(1_000_000L).toInt(), shortCount(n))

@Composable
private fun ChannelPhoto(url: String, size: Dp) {
    val colors = LocalWaColors.current
    Box(Modifier.size(size).clip(CircleShape).background(colors.accentGreen.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
        Icon(Icons.Rounded.Campaign, null, tint = colors.accentGreen, modifier = Modifier.size(size * 0.5f))
        if (url.isNotBlank()) AsyncImage(url, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
    }
}

@Composable
private fun ChannelName(channel: ChannelHit, big: Boolean = false) {
    val colors = LocalWaColors.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            channel.name, color = colors.textPrimary, fontSize = if (big) 22.sp else 16.sp, fontWeight = FontWeight.Medium,
            maxLines = if (big) 2 else 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false)
        )
        if (channel.verified) {
            Spacer(Modifier.width(4.dp))
            Icon(Icons.Rounded.Verified, stringResource(R.string.channel_verified), tint = colors.blueTick, modifier = Modifier.size(if (big) 20.dp else 16.dp))
        }
    }
}

/** Suggested channels, search, and a look inside before following. Searches only when asked to. */
@Composable
internal fun FindChannelsScreen(
    viewModel: MainViewModel,
    followed: Set<String>,
    onBack: () -> Unit,
    onOpenChat: (String) -> Unit
) {
    val colors = LocalWaColors.current
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current
    var query by remember { mutableStateOf("") }
    var searching by remember { mutableStateOf(false) }
    var searched by remember { mutableStateOf("") }
    var suggested by remember { mutableStateOf<ChannelPage?>(null) }
    var found by remember { mutableStateOf<ChannelPage?>(null) }
    var busy by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    var openJid by remember { mutableStateOf<ChannelHit?>(null) }

    suspend fun load(words: String, cursor: String): ChannelPage? {
        val answer = if (words.isEmpty()) viewModel.social("channel.suggested", emptyMap(), Social.KEEP_MS)
        else viewModel.social("channel.search", mapOf("text" to words, "cursor" to cursor), Social.KEEP_MS)
        return answer?.let(::parseChannelPage)
    }
    LaunchedEffect(Unit) {
        suggested = load("", "")
        failed = suggested == null
        busy = false
    }
    fun search() {
        val words = query.trim()
        if (words.isEmpty() || busy) return
        keyboard?.hide()
        busy = true
        searched = words
        found = null
        scope.launch {
            found = load(words, "")
            failed = found == null
            busy = false
        }
    }
    fun more() {
        val page = found ?: return
        if (busy || page.next.isBlank()) return
        busy = true
        scope.launch {
            load(searched, page.next)?.let { found = page.plus(it) }
            busy = false
        }
    }

    PickerPage(
        title = stringResource(R.string.channel_find),
        subtitle = null,
        query = query,
        onQuery = {
            query = it
            if (it.isEmpty()) searched = ""
        },
        searching = searching,
        onSearching = { searching = it },
        searchHint = stringResource(R.string.channel_search_hint),
        onSearch = ::search,
        onBack = onBack
    ) {
        val page = if (searched.isEmpty()) suggested else found
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
            if (searched.isEmpty() && !page?.channels.isNullOrEmpty()) {
                item(key = "label") { SectionLabel(stringResource(R.string.channel_suggested)) }
            }
            items(page?.channels.orEmpty(), key = { it.jid }) { c ->
                Row(
                    Modifier.fillMaxWidth().clickable { openJid = c }.padding(horizontal = 16.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ChannelPhoto(c.picture, 48.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        ChannelName(c)
                        Text(followersText(c.followers), color = colors.textSecondary, fontSize = 14.sp, maxLines = 1)
                    }
                    if (c.jid in followed) Text(stringResource(R.string.channel_following), color = colors.textSecondary, fontSize = 14.sp)
                }
            }
            if (busy) item(key = "busy") {
                Box(Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = colors.accentGreen) }
            } else if (page == null || page.channels.isEmpty()) item(key = "empty") {
                Text(
                    stringResource(if (failed) R.string.channel_load_failed else R.string.channel_none_found),
                    color = colors.textSecondary, fontSize = 15.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(32.dp)
                )
            } else if (page.next.isNotBlank()) item(key = "more") {
                TextButton(onClick = ::more, modifier = Modifier.fillMaxWidth().padding(8.dp)) {
                    Text(stringResource(R.string.channel_show_more), color = colors.accentGreen)
                }
            }
        }
    }

    openJid?.let { hit -> ChannelPreviewScreen(hit, viewModel, hit.jid in followed, { openJid = null }, onOpenChat) }
}

/** What a channel posts, before or after following it. */
@Composable
private fun ChannelPreviewScreen(
    hit: ChannelHit,
    viewModel: MainViewModel,
    followed: Boolean,
    onBack: () -> Unit,
    onOpenChat: (String) -> Unit
) {
    val colors = LocalWaColors.current
    val scope = rememberCoroutineScope()
    var preview by remember(hit.jid) { mutableStateOf<ChannelPreview?>(null) }
    var loading by remember(hit.jid) { mutableStateOf(true) }
    var muted by remember(hit.jid) { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    LaunchedEffect(hit.jid) {
        preview = viewModel.social("channel.preview", mapOf("jid" to hit.jid), Social.KEEP_MS)?.let(::parseChannelPreview)
        muted = preview?.muted == true
        loading = false
    }
    val channel = preview?.channel ?: hit
    BackHandler(onBack = onBack)
    PickerPage(
        title = channel.name,
        subtitle = null,
        onBack = onBack,
        actions = if (!followed) null else ({
            IconButton(enabled = !busy, onClick = {
                busy = true
                scope.launch {
                    if (viewModel.muteChannel(hit.jid, !muted)) muted = !muted
                    busy = false
                }
            }) {
                Icon(
                    if (muted) Icons.Rounded.NotificationsOff else Icons.Rounded.NotificationsActive,
                    stringResource(if (muted) R.string.channel_unmute else R.string.channel_mute), tint = colors.textPrimary
                )
            }
        })
    ) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp)) {
            item(key = "head") {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ChannelPhoto(channel.picture, 96.dp)
                    ChannelName(channel, big = true)
                    Text(followersText(channel.followers), color = colors.textSecondary, fontSize = 15.sp)
                    if (channel.description.isNotBlank()) Text(
                        channel.description, color = colors.textPrimary, fontSize = 15.sp, textAlign = TextAlign.Center,
                        maxLines = 8, overflow = TextOverflow.Ellipsis
                    )
                    val change: (suspend () -> Unit) -> Unit = { action ->
                        if (!busy) {
                            busy = true
                            scope.launch { action(); busy = false }
                        }
                    }
                    if (followed) Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilledAction(stringResource(R.string.channel_open), busy) { onOpenChat(hit.jid) }
                        OutlinedButton(
                            onClick = { change { viewModel.unfollowChannel(hit.jid) } }, enabled = !busy,
                            border = BorderStroke(1.dp, colors.textSecondary.copy(alpha = 0.5f))
                        ) {
                            Text(stringResource(R.string.channel_unfollow), color = colors.textPrimary)
                        }
                    } else FilledAction(stringResource(R.string.invite_link_follow), busy) { change { viewModel.followChannel(channel) } }
                }
            }
            if (loading) item(key = "busy") {
                Box(Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = colors.accentGreen) }
            }
            val posts = preview?.posts.orEmpty()
            if (posts.isNotEmpty()) item(key = "posts") { SectionLabel(stringResource(R.string.channel_recent)) }
            items(posts, key = { it.id }) { ChannelPostBubble(it) }
        }
    }
}

@Composable
private fun FilledAction(label: String, busy: Boolean, onClick: () -> Unit) {
    val colors = LocalWaColors.current
    Button(
        onClick = onClick, enabled = !busy,
        colors = ButtonDefaults.buttonColors(containerColor = colors.accentGreen, contentColor = colors.accentGreen.contrastingContentColor())
    ) { Text(label, fontWeight = FontWeight.Medium) }
}

private val POST_KINDS = mapOf(
    "IMAGE" to R.string.chat_photo,
    "VIDEO" to R.string.chat_video,
    "GIF" to R.string.chat_video,
    "AUDIO" to R.string.ui_contact_info_audio,
    "PTT" to R.string.full_screen_media_viewer_voice_message,
    "DOCUMENT" to R.string.contact_info_document,
    "STICKER" to R.string.ui_chat_sticker,
    "POLL" to R.string.poll_label
)

@Composable
private fun ChannelPostBubble(post: ChannelPost) {
    val colors = LocalWaColors.current
    Column(
        Modifier.padding(horizontal = 16.dp, vertical = 4.dp).widthIn(max = 340.dp).clip(RoundedCornerShape(12.dp))
            .background(colors.pillInactiveBg).padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        POST_KINDS[post.kind]?.let { Text(stringResource(it), color = colors.accentGreen, fontSize = 13.sp, fontWeight = FontWeight.Medium) }
        if (post.text.isNotBlank()) Text(post.text, color = colors.textPrimary, fontSize = 15.sp, maxLines = 12, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(formatChatListTime(post.time), color = colors.textSecondary, fontSize = 12.sp)
            if (post.reactions > 0) Text(
                stringResource(R.string.channel_reactions, shortCount(post.reactions)),
                color = colors.textSecondary, fontSize = 12.sp, modifier = Modifier.padding(start = 10.dp)
            )
        }
    }
}
