package com.wa.beastclient.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wa.beastclient.R
import com.wa.beastclient.core.service.OnlineAlerts
import com.wa.beastclient.data.db.ChatEntity
import com.wa.beastclient.ui.screens.ContactAvatar
import com.wa.beastclient.ui.screens.chatListTitle
import com.wa.beastclient.ui.theme.LocalWaColors
import kotlinx.coroutines.delay

/** Slides "Nora is online" in from the top for a moment; a tap opens the chat. */
@Composable
internal fun OnlinePopup(chats: List<ChatEntity>, openChatJid: String?, onOpen: (String) -> Unit, modifier: Modifier = Modifier) {
    val colors = LocalWaColors.current
    val currentChats by rememberUpdatedState(chats)
    val currentOpen by rememberUpdatedState(openChatJid)
    var person by remember { mutableStateOf<ChatEntity?>(null) }
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        OnlineAlerts.cameOnline.collect { jid ->
            // The open chat already says "online", and a locked chat's name stays private.
            person = currentChats.firstOrNull { it.jid == jid && !it.isLocked && jid != currentOpen } ?: return@collect
            visible = true
            delay(3_500L) // as long as a long Android toast
            visible = false
            delay(300L)
        }
    }
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically { -it } + fadeIn(),
        exit = slideOutVertically { -it } + fadeOut(),
        modifier = modifier
    ) {
        val chat = person ?: return@AnimatedVisibility
        Row(
            modifier = Modifier.statusBarsPadding().padding(8.dp).shadow(6.dp, CircleShape).clip(CircleShape)
                .background(colors.elevatedBar)
                .clickable {
                    visible = false
                    onOpen(chat.jid)
                }
                .padding(start = 6.dp, end = 18.dp, top = 6.dp, bottom = 6.dp).widthIn(max = 320.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ContactAvatar(jid = chat.jid, avatarPath = chat.avatarPath, isGroup = false, size = 34.dp)
            Text(
                stringResource(R.string.online_popup_text, chatListTitle(chat)),
                color = colors.textPrimary, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 10.dp)
            )
        }
    }
}
