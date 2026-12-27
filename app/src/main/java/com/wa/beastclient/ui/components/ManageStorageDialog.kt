package com.wa.beastclient.ui.components

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.wa.beastclient.R
import com.wa.beastclient.data.db.ChatEntity
import com.wa.beastclient.domain.storage.FileTotal
import com.wa.beastclient.domain.storage.MediaKind
import com.wa.beastclient.domain.storage.MediaUsage
import com.wa.beastclient.ui.screens.ContactAvatar
import com.wa.beastclient.ui.screens.chatListTitle
import com.wa.beastclient.ui.theme.LocalWaColors
import kotlinx.coroutines.launch

private class ClearRequest(val chatJid: String?, val kind: MediaKind?, val label: String, val total: FileTotal)

private fun MediaKind.label(): Int = when (this) {
    MediaKind.PHOTO -> R.string.storage_kind_photos
    MediaKind.VIDEO -> R.string.storage_kind_videos
    MediaKind.VOICE -> R.string.storage_kind_voice
    MediaKind.DOCUMENT -> R.string.storage_kind_documents
    MediaKind.STICKER -> R.string.storage_kind_stickers
}

/** Saved media by kind and by chat; tap to clear. [chats] decides which chats may be named here. */
@Composable
fun ManageStorageDialog(
    chats: List<ChatEntity>,
    hidesAvatar: (String) -> Boolean,
    onLoad: suspend () -> MediaUsage,
    onClear: suspend (chatJid: String?, kind: MediaKind?) -> Long,
    onDismiss: () -> Unit
) {
    val colors = LocalWaColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var usage by remember { mutableStateOf<MediaUsage?>(null) }
    var openChat by remember { mutableStateOf<ChatEntity?>(null) }
    var asking by remember { mutableStateOf<ClearRequest?>(null) }
    LaunchedEffect(Unit) { usage = onLoad() }
    val back = { if (openChat != null) openChat = null else onDismiss() }

    Dialog(onDismissRequest = back, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Column(Modifier.fillMaxSize().background(colors.appSurface).statusBarsPadding().navigationBarsPadding()) {
            val chat = openChat
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = back, modifier = Modifier.padding(horizontal = 4.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.full_screen_status_viewer_back), tint = colors.textPrimary)
                }
                Text(
                    chat?.let { chatListTitle(it) } ?: stringResource(R.string.storage_by_chat_type),
                    color = colors.textPrimary, fontSize = 20.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
            val all = usage ?: return@Column
            val kinds = all.of(chat?.jid)
            val counts = all.filesOf(chat?.jid)
            val total = kinds.values.sum()
            val everything = stringResource(R.string.storage_kind_all)
            LazyColumn(Modifier.fillMaxSize()) {
                item {
                    Column(Modifier.padding(horizontal = 24.dp, vertical = 16.dp)) {
                        Text(formatBytesCompact(total), color = colors.textPrimary, fontSize = 34.sp)
                        Text(
                            stringResource(if (total > 0L) R.string.storage_downloaded_chat_media else R.string.storage_no_downloaded_media),
                            color = colors.textSecondary, fontSize = 14.sp
                        )
                        if (total > 0L) {
                            Text(stringResource(R.string.storage_tap_to_clear), color = colors.textSecondary, fontSize = 14.sp)
                        }
                    }
                }
                items(MediaKind.entries.filter { (kinds[it] ?: 0L) > 0L }.sortedByDescending { kinds[it] }) { kind ->
                    val label = stringResource(kind.label())
                    val bytes = kinds.getValue(kind)
                    SizeRow(label, bytes) { asking = ClearRequest(chat?.jid, kind, label, FileTotal(counts[kind] ?: 0, bytes)) }
                }
                if (total > 0L) item {
                    SizeRow(everything, total, colors.antiDeleteRed) { asking = ClearRequest(chat?.jid, null, everything, FileTotal(counts.values.sum(), total)) }
                }
                if (chat == null) {
                    val rows = chats.mapNotNull { c -> all.of(c.jid).values.sum().takeIf { it > 0L }?.let { c to it } }
                        .sortedByDescending { it.second }
                    if (rows.isNotEmpty()) item {
                        HorizontalDivider(Modifier.padding(vertical = 8.dp), color = colors.divider)
                        Text(
                            stringResource(R.string.nav_chats), color = colors.textSecondary, fontSize = 14.sp,
                            fontWeight = FontWeight.Medium, modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
                        )
                    }
                    items(rows, key = { it.first.jid }) { (c, bytes) ->
                        Row(
                            Modifier.fillMaxWidth().clickable { openChat = c }.padding(horizontal = 24.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ContactAvatar(jid = c.jid, avatarPath = c.avatarPath, isGroup = c.isGroup, size = 44.dp, hideAvatar = hidesAvatar(c.jid))
                            Text(
                                chatListTitle(c), color = colors.textPrimary, fontSize = 17.sp, maxLines = 1,
                                overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(horizontal = 16.dp)
                            )
                            Text(formatBytesCompact(bytes), color = colors.textSecondary, fontSize = 14.sp)
                        }
                    }
                }
            }
        }
        asking?.let { ask ->
            AlertDialog(
                onDismissRequest = { asking = null },
                containerColor = colors.elevatedBar,
                title = { Text(stringResource(R.string.storage_delete_downloaded_media_title), color = colors.textPrimary) },
                text = {
                    Text(
                        "${ask.label}: ${fileTotalText(ask.total)}\n\n${stringResource(R.string.storage_clear_note)}",
                        color = colors.textSecondary, fontSize = 15.sp
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        asking = null
                        scope.launch {
                            val freed = onClear(ask.chatJid, ask.kind)
                            usage = onLoad()
                            Toast.makeText(
                                context, context.getString(R.string.storage_downloaded_media_deleted, formatBytesCompact(freed)), Toast.LENGTH_SHORT
                            ).show()
                        }
                    }) { Text(stringResource(R.string.storage_delete_downloaded_media_confirm), color = colors.antiDeleteRed) }
                },
                dismissButton = {
                    TextButton(onClick = { asking = null }) { Text(stringResource(R.string.common_cancel), color = colors.textSecondary) }
                }
            )
        }
    }
}

@Composable
private fun SizeRow(label: String, bytes: Long, color: Color = LocalWaColors.current.textPrimary, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 24.dp, vertical = 14.dp)) {
        Text(label, color = color, fontSize = 17.sp, modifier = Modifier.weight(1f))
        Text(formatBytesCompact(bytes), color = LocalWaColors.current.textSecondary, fontSize = 14.sp)
    }
}
