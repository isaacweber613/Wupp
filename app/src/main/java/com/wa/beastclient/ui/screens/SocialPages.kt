package com.wa.beastclient.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import com.wa.beastclient.R
import com.wa.beastclient.data.db.ChatEntity
import com.wa.beastclient.ui.MainViewModel
import com.wa.beastclient.ui.createCommunity
import com.wa.beastclient.ui.theme.LocalWaColors

/** The community and find-channels pages, over Home. */
@Composable
internal fun SocialPages(
    viewModel: MainViewModel,
    chats: List<ChatEntity>,
    channels: List<ChatEntity>,
    newCommunity: Boolean,
    community: String?,
    findChannels: Boolean,
    onNewCommunity: (Boolean) -> Unit,
    onCommunity: (String?) -> Unit,
    onFindChannels: (Boolean) -> Unit,
    onOpenChat: (String) -> Unit
) {
    // Keeps the page drawn while it slides away.
    var lastCommunity by remember { mutableStateOf(community) }
    if (community != null) lastCommunity = community
    SlidingPage(community != null) {
        lastCommunity?.let { CommunityScreen(it, viewModel, chats, onBack = { onCommunity(null) }, onOpenChat = onOpenChat) }
    }
    SlidingPage(newCommunity) {
        NewCommunityScreen(onBack = { onNewCommunity(false) }) { name, description, photo ->
            val jid = viewModel.createCommunity(name, description, photo)
            if (jid != null) {
                onNewCommunity(false)
                onCommunity(jid)
            }
            jid != null
        }
    }
    SlidingPage(findChannels) {
        FindChannelsScreen(viewModel, remember(channels) { channels.map { it.jid }.toSet() }, onBack = { onFindChannels(false) }, onOpenChat = onOpenChat)
    }
}

@Composable
private fun SlidingPage(visible: Boolean, content: @Composable () -> Unit) = AnimatedVisibility(
    visible = visible,
    enter = slideInHorizontally { it / 5 } + fadeIn(tween(160)),
    exit = slideOutHorizontally { it / 5 } + fadeOut(tween(120))
) { content() }

/** "Channels", with the way to find more of them. */
@Composable
internal fun ChannelsHeader(onFindChannels: () -> Unit, fontWeight: FontWeight, fontSize: TextUnit, color: Color, modifier: Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.nav_channels), color = color, fontSize = fontSize, fontWeight = fontWeight, modifier = Modifier.weight(1f))
        TextButton(onClick = onFindChannels) {
            Text(stringResource(R.string.channel_find), color = LocalWaColors.current.accentGreen, fontWeight = FontWeight.Medium)
        }
    }
}
