package com.wa.beastclient.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.text.format.DateUtils
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FolderCopy
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.SpaceDashboard
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.wa.beastclient.R
import com.wa.beastclient.core.service.WaRealtimeService
import com.wa.beastclient.data.media.OutboundQualityMode
import com.wa.beastclient.data.media.StatusLayouts
import com.wa.beastclient.data.media.StatusVideoSplitter
import com.wa.beastclient.data.db.StatusEntity
import com.wa.beastclient.domain.security.AppLockManager
import com.wa.beastclient.domain.status.StatusRepost
import com.wa.beastclient.ui.camera.MediaAlbum
import com.wa.beastclient.ui.camera.RecentMediaItem
import com.wa.beastclient.ui.camera.RecentMediaStore
import com.wa.beastclient.ui.icons.Icon
import com.wa.beastclient.ui.theme.LocalWaColors
import com.wa.beastclient.ui.theme.WuppTextSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

enum class StatusComposerMode {
    TEXT,
    MEDIA
}

private enum class StatusEditor { NONE, TEXT, VOICE }

private const val FIRST_SCREEN_ITEMS = 60

/**
 * "Add status": your recent photos and videos, the camera, and buttons for text, layout and voice.
 * [StatusComposerMode.TEXT] goes straight to the text page. A [repost] opens someone's status
 * ready to look over; nothing goes out before Send is tapped.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatusComposerSheet(
    initialMode: StatusComposerMode,
    repost: StatusEntity? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repostFile = remember(repost) { repost?.let(StatusRepost::fileOf) }
    val textOnly = if (repost != null) repostFile == null else initialMode == StatusComposerMode.TEXT
    var editor by remember { mutableStateOf(if (textOnly) StatusEditor.TEXT else StatusEditor.NONE) }
    var staged by remember { mutableStateOf<StagedOutboundMedia?>(null) }
    var stagedCaption by remember { mutableStateOf("") }
    var layoutPhotos by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }

    /** Runs one post and closes everything once it is out. A failed one stays open to try again. */
    fun post(onFailed: () -> Unit = {}, onPosted: () -> Unit = {}, send: suspend () -> Result<Int>) {
        if (busy) return
        busy = true
        scope.launch {
            val result = send()
            busy = false
            result.onSuccess { count ->
                Toast.makeText(context, context.resources.getQuantityString(R.plurals.status_posted_to, count, count), Toast.LENGTH_SHORT).show()
                onPosted()
                onDismiss()
            }.onFailure { err ->
                Toast.makeText(
                    context,
                    err.message?.takeIf { it.isNotBlank() } ?: context.getString(R.string.status_post_failed),
                    Toast.LENGTH_LONG
                ).show()
                onFailed()
            }
        }
    }

    fun stage(uri: Uri, mime: String, caption: String = "", onFailed: () -> Unit = {}) {
        if (busy) return
        busy = true
        scope.launch {
            val item = withContext(Dispatchers.IO) { copyStatusMedia(context, uri, mime) }
            busy = false
            if (item == null) {
                Toast.makeText(context, R.string.status_post_failed, Toast.LENGTH_SHORT).show()
                onFailed()
                return@launch
            }
            val parts = if (item.isVideo) StatusVideoSplitter.parts(item.durationSec * 1000L).size else 1
            if (parts > 1) Toast.makeText(context, context.getString(R.string.status_parts_note, parts), Toast.LENGTH_LONG).show()
            stagedCaption = caption
            staged = item
        }
    }

    LaunchedEffect(repost) {
        if (repost == null || repostFile == null) return@LaunchedEffect
        val mime = repost.mimeType.ifBlank { if (repost.msgType.equals("VIDEO", ignoreCase = true)) "video/mp4" else "image/jpeg" }
        stage(Uri.fromFile(repostFile), mime, repost.caption, onFailed = onDismiss)
    }

    val camera = com.wa.beastclient.ui.camera.rememberWuppCameraLauncher(maxPickItems = 1) { media ->
        media.firstOrNull()?.let { stage(it.uri, it.mimeType) }
    }
    val pickOne = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) stage(uri, context.contentResolver.getType(uri).orEmpty())
    }
    val pickForLayout = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(StatusLayouts.MAX_PHOTOS)
    ) { uris ->
        when {
            uris.isEmpty() -> Unit
            uris.size < StatusLayouts.MIN_PHOTOS ->
                Toast.makeText(context, R.string.status_layout_pick_more, Toast.LENGTH_SHORT).show()
            else -> layoutPhotos = uris.take(StatusLayouts.MAX_PHOTOS)
        }
    }

    if (!textOnly && repost == null) {
        val colors = LocalWaColors.current
        // A step lighter than the page behind it, so the sheet stands out.
        val sheetColor = lerp(colors.appSurface, colors.textPrimary, if (colors.isDark) 0.035f else 0f)
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = sheetColor,
            contentColor = colors.textPrimary,
            // Starts under the clock, like WhatsApp's.
            modifier = Modifier.statusBarsPadding(),
            contentWindowInsets = { WindowInsets.navigationBars },
            dragHandle = { SheetHandle() }
        ) {
            AddStatusContent(
                onClose = onDismiss,
                onText = { editor = StatusEditor.TEXT },
                onLayout = {
                    AppLockManager.suspendNextBackgroundLock()
                    pickForLayout.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                onVoice = { editor = StatusEditor.VOICE },
                onCamera = { camera.open() },
                onAllFiles = {
                    AppLockManager.suspendNextBackgroundLock()
                    pickOne.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                },
                onPick = { stage(it.uri, it.mimeType) }
            )
        }
        com.wa.beastclient.ui.camera.WuppCameraHost(camera)
    }

    if (layoutPhotos.isNotEmpty()) {
        StatusLayoutEditor(
            photos = layoutPhotos,
            onClose = { layoutPhotos = emptyList() },
            onDone = { file ->
                layoutPhotos = emptyList()
                stagedCaption = ""
                staged = StagedOutboundMedia(file, "image/jpeg", isVideo = false, durationSec = 0, fileSize = file.length())
            }
        )
    }

    when (editor) {
        StatusEditor.NONE -> Unit
        StatusEditor.TEXT -> StatusTextEditor(
            busy = busy,
            initialText = repost?.caption.orEmpty(),
            onClose = { if (textOnly) onDismiss() else editor = StatusEditor.NONE },
            onSend = { text, color ->
                post { WaRealtimeService.postStatus(context, text, color, null, "", "") }
            }
        )
        StatusEditor.VOICE -> StatusVoiceEditor(
            busy = busy,
            onClose = { editor = StatusEditor.NONE },
            onSend = { file, seconds, wave, color ->
                post { WaRealtimeService.postStatus(context, "", color, file, "audio/ogg; codecs=opus", "", seconds, wave) }
            }
        )
    }

    staged?.let { item ->
        OutboundMediaPreviewDialog(
            stagedItems = remember(item) { listOf(item) },
            recipientLabel = stringResource(R.string.status_my_status),
            initialCaption = stagedCaption,
            initialQualityMode = OutboundQualityMode.HD,
            allowViewOnce = false,
            onDismiss = {
                item.file.delete()
                staged = null
                if (repost != null) onDismiss()
            },
            onSendBatch = { items, _, _ ->
                val (media, caption) = items.first()
                staged = null
                val parts = if (media.isVideo) StatusVideoSplitter.parts(media.durationSec * 1000L) else emptyList()
                if (parts.size > 1) {
                    WaRealtimeService.postLongStatusVideo(context, media.file, media.mimeType, caption, parts)
                    Toast.makeText(context, context.getString(R.string.status_parts_started, parts.size), Toast.LENGTH_LONG).show()
                    onDismiss()
                } else {
                    post(
                        onFailed = {
                            stagedCaption = caption
                            staged = media
                        },
                        onPosted = { media.file.delete() }
                    ) { WaRealtimeService.postStatus(context, "", 0, media.file, media.mimeType, caption) }
                }
            }
        )
    }

    // While a picked file is read or a photo goes out. The text and voice pages show their own.
    if (busy && editor == StatusEditor.NONE) {
        Dialog(
            onDismissRequest = {},
            properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
        ) {
            CircularProgressIndicator(color = Color(0xFF21C063))
        }
    }
}

@Composable
private fun SheetHandle() {
    Box(
        Modifier
            .padding(top = 10.dp, bottom = 14.dp)
            .size(30.dp, 4.dp)
            .clip(CircleShape)
            .background(LocalWaColors.current.textSecondary)
    )
}

@Composable
private fun AddStatusContent(
    onClose: () -> Unit,
    onText: () -> Unit,
    onLayout: () -> Unit,
    onVoice: () -> Unit,
    onCamera: () -> Unit,
    onAllFiles: () -> Unit,
    onPick: (RecentMediaItem) -> Unit
) {
    val context = LocalContext.current
    val colors = LocalWaColors.current
    var refresh by remember { mutableIntStateOf(0) }
    var hasAccess by remember { mutableStateOf(RecentMediaStore.hasReadAccess(context, true)) }
    var album by remember { mutableStateOf<MediaAlbum?>(null) }
    val askAccess = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        hasAccess = RecentMediaStore.hasReadAccess(context, true)
        refresh++
    }
    LaunchedEffect(Unit) {
        if (!hasAccess) runCatching { askAccess.launch(RecentMediaStore.readPermissions(true)) }
    }
    // New photos, or access given in Settings, show up on the way back.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        hasAccess = RecentMediaStore.hasReadAccess(context, true)
        refresh++
    }
    val albums by produceState(emptyList<MediaAlbum>(), hasAccess, refresh) {
        if (hasAccess) value = RecentMediaStore.loadAlbums(context)
    }
    val media by produceState(emptyList<RecentMediaItem>(), hasAccess, refresh, album) {
        if (!hasAccess) return@produceState
        // The first screen right away, then everything.
        if (value.isEmpty() || refresh == 0) value = RecentMediaStore.loadRecent(context, true, FIRST_SCREEN_ITEMS, album?.id)
        value = RecentMediaStore.loadRecent(context, true, Int.MAX_VALUE, album?.id)
    }

    Box(Modifier.fillMaxWidth().fillMaxHeight()) {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxWidth().height(52.dp)) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 2.dp)
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onClose),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Close, stringResource(R.string.common_close), tint = colors.textPrimary, modifier = Modifier.size(26.dp))
                }
                Text(
                    text = stringResource(R.string.status_add_title),
                    color = colors.textPrimary,
                    fontSize = 22.sp,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                AddStatusButton(Icons.Rounded.Edit, stringResource(R.string.status_composer_text_tab), onText)
                AddStatusButton(Icons.Outlined.SpaceDashboard, stringResource(R.string.status_add_layout), onLayout)
                AddStatusButton(Icons.Rounded.Mic, stringResource(R.string.status_add_voice), onVoice)
            }
            var albumsOpen by remember { mutableStateOf(false) }
            Box(Modifier.padding(start = 12.dp, top = 14.dp, bottom = 4.dp)) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(enabled = albums.isNotEmpty()) { albumsOpen = true }
                        .padding(horizontal = 11.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = album?.name ?: stringResource(R.string.status_add_recents),
                        color = colors.textSecondary,
                        fontSize = WuppTextSize.BodyLarge,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Icon(Icons.Rounded.ArrowDropDown, null, tint = colors.textPrimary, modifier = Modifier.size(24.dp))
                }
                DropdownMenu(expanded = albumsOpen, onDismissRequest = { albumsOpen = false }, containerColor = colors.elevatedBar) {
                    (listOf(null) + albums).forEach { option ->
                        DropdownMenuItem(
                            text = {
                                Text(option?.name ?: stringResource(R.string.status_add_recents), color = colors.textPrimary, maxLines = 1)
                            },
                            onClick = {
                                album = option
                                albumsOpen = false
                            }
                        )
                    }
                }
            }
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                contentPadding = PaddingValues(bottom = 84.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item(key = "camera") {
                    Column(
                        modifier = Modifier
                            .aspectRatio(1f)
                            .border(1.dp, colors.divider)
                            .clickable(onClick = onCamera),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Outlined.PhotoCamera, null, tint = Color(0xFF21C063), modifier = Modifier.size(26.dp))
                        Text(
                            stringResource(R.string.chat_camera),
                            color = colors.textSecondary,
                            fontSize = WuppTextSize.BodyLarge,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                }
                if (!hasAccess) {
                    item(key = "access", span = { GridItemSpan(2) }) {
                        Box(
                            modifier = Modifier
                                .aspectRatio(2f)
                                .clickable { runCatching { askAccess.launch(RecentMediaStore.readPermissions(true)) } },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                stringResource(R.string.camera_recent_allow),
                                color = Color(0xFF21C063),
                                fontSize = WuppTextSize.BodyLarge,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
                items(media, key = { it.id }) { item -> MediaTile(item) { onPick(item) } }
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 15.dp, bottom = 15.dp)
                .size(54.dp)
                .clip(RoundedCornerShape(17.dp))
                .background(lerp(colors.elevatedBar, colors.textPrimary, 0.06f))
                .clickable(onClick = onAllFiles),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Outlined.FolderCopy, stringResource(R.string.status_add_all_files), tint = colors.textPrimary, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
private fun AddStatusButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    val colors = LocalWaColors.current
    val touch = remember { MutableInteractionSource() }
    // The name under the button works too; the ripple stays on the button.
    Column(
        modifier = Modifier
            .width(82.dp)
            .clickable(interactionSource = touch, indication = null, role = Role.Button, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(60.dp, 45.dp)
                .clip(CircleShape)
                .background(colors.textPrimary.copy(alpha = 0.12f))
                .indication(touch, LocalIndication.current),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.material3.Icon(icon, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(24.dp))
        }
        Text(
            text = label,
            color = colors.textPrimary,
            fontSize = 14.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}

@Composable
private fun MediaTile(item: RecentMediaItem, onClick: () -> Unit) {
    val context = LocalContext.current
    val thumb by produceState<Bitmap?>(null, item.id) { value = RecentMediaStore.thumbnail(context, item, 400) }
    val name = stringResource(if (item.isVideo) R.string.camera_mode_video else R.string.camera_mode_photo)
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .background(LocalWaColors.current.pillInactiveBg)
            .clickable(onClick = onClick)
            .semantics { contentDescription = name }
    ) {
        thumb?.let {
            Image(
                bitmap = remember(it) { it.asImageBitmap() },
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        if (item.isVideo) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(5.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.5f))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(Icons.Rounded.Videocam, null, tint = Color.White, modifier = Modifier.size(13.dp))
                Text(DateUtils.formatElapsedTime(item.durationMs / 1000L), color = Color.White, fontSize = 11.sp)
            }
        }
    }
}

/** Copies the picked photo or video to a cache file; null if it can't be read. */
private fun copyStatusMedia(context: Context, uri: Uri, rawMime: String): StagedOutboundMedia? = runCatching {
    val mime = rawMime.ifBlank { "image/jpeg" }
    val isVideo = mime.startsWith("video/", ignoreCase = true)
    val out = File(context.cacheDir, "status_post_${System.currentTimeMillis()}.${if (isVideo) "mp4" else "jpg"}")
    context.contentResolver.openInputStream(uri)?.use { input ->
        FileOutputStream(out).use { output -> input.copyTo(output) }
    }
    if (out.length() <= 0L) return@runCatching null
    val seconds = if (isVideo) ((videoLengthMs(out) + 500L) / 1000L).toInt() else 0
    StagedOutboundMedia(out, mime, isVideo, seconds, out.length())
}.getOrNull()

private fun videoLengthMs(file: File): Long {
    val retriever = android.media.MediaMetadataRetriever()
    return try {
        retriever.setDataSource(file.absolutePath)
        retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
    } catch (_: Exception) {
        0L
    } finally {
        runCatching { retriever.release() }
    }
}
