package com.wa.beastclient.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wa.beastclient.R
import com.wa.beastclient.data.db.ChatEntity
import com.wa.beastclient.data.db.MessageEntity
import com.wa.beastclient.ui.icons.StockIcons
import com.wa.beastclient.ui.theme.LocalWaColors

internal fun searchStarred(messages: List<MessageEntity>, chatNames: Map<String, String>, query: String): List<MessageEntity> {
    val q = query.trim()
    if (q.isEmpty()) return messages
    return messages.filter {
        it.body.contains(q, ignoreCase = true) || it.senderName.contains(q, ignoreCase = true) ||
            chatNames[it.chatJid].orEmpty().contains(q, ignoreCase = true)
    }
}

/** Every starred message, newest first. A tap opens the chat at that message. */
@Composable
internal fun StarredScreen(
    messages: List<MessageEntity>,
    chats: List<ChatEntity>,
    preview: (MessageEntity) -> String,
    time: (Long) -> String,
    onBack: () -> Unit,
    onOpen: (MessageEntity) -> Unit
) {
    val colors = LocalWaColors.current
    var query by remember { mutableStateOf("") }
    var searching by remember { mutableStateOf(false) }
    val chatsByJid = remember(chats) { chats.associateBy { it.jid } }
    val shown = remember(messages, chatsByJid, query) { searchStarred(messages, chatsByJid.mapValues { it.value.name }, query) }
    PickerPage(
        title = stringResource(R.string.ui_home_starred_messages),
        subtitle = null,
        onBack = onBack,
        query = query,
        onQuery = { query = it },
        searching = searching,
        onSearching = { searching = it }
    ) {
        if (messages.isEmpty()) {
            Column(
                Modifier.fillMaxSize().padding(horizontal = 48.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center
            ) {
                Icon(StockIcons.Star, null, tint = colors.textSecondary, modifier = Modifier.size(72.dp))
                Spacer(Modifier.height(16.dp))
                Text(stringResource(R.string.star_empty), color = colors.textSecondary, fontSize = 15.sp, textAlign = TextAlign.Center)
            }
            return@PickerPage
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
            items(shown, key = { it.id }) { m ->
                val chat = chatsByJid[m.chatJid]
                val you = stringResource(R.string.ui_call_you)
                val chatName = chat?.name.orEmpty().ifBlank { m.chatJid.substringBefore("@") }
                val who = when {
                    m.isFromMe -> "$you \u25B8 $chatName"
                    chat?.isGroup == true -> "${m.senderName.ifBlank { m.senderJid.substringBefore("@") }} \u25B8 $chatName"
                    else -> "$chatName \u25B8 $you"
                }
                Column(Modifier.fillMaxWidth().clickable { onOpen(m) }.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ContactAvatar(jid = m.chatJid, avatarPath = chat?.avatarPath, isGroup = chat?.isGroup == true, size = 28.dp)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            who, color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium,
                            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)
                        )
                        Text(time(m.timestamp), color = colors.textSecondary, fontSize = 12.sp, modifier = Modifier.padding(start = 8.dp))
                    }
                    Box(
                        Modifier.padding(start = 38.dp, top = 6.dp).widthIn(max = 300.dp).clip(RoundedCornerShape(10.dp))
                            .background(if (m.isFromMe) colors.outgoingBubble else colors.incomingBubble)
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                preview(m), color = colors.textPrimary, fontSize = 15.sp, maxLines = 6,
                                overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false)
                            )
                            Icon(
                                Icons.Rounded.Star, null, tint = colors.textSecondary,
                                modifier = Modifier.padding(start = 8.dp).size(12.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
