package com.wa.beastclient.ui.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.wa.beastclient.R
import com.wa.beastclient.core.audio.RecordingAudioFocus
import com.wa.beastclient.data.media.LayoutCell
import com.wa.beastclient.data.media.OpusOggVoiceRecorder
import com.wa.beastclient.data.media.StatusLayouts
import com.wa.beastclient.ui.icons.Icon
import com.wa.beastclient.ui.theme.WuppRadius
import com.wa.beastclient.ui.theme.WuppTextSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** Backgrounds for text and voice statuses. */
private val STATUS_BACKGROUNDS = listOf(
    Color(0xFF1F384A),
    Color(0xFF1B5E20),
    Color(0xFF4A2545),
    Color(0xFF6B3A26),
    Color(0xFF283593),
    Color(0xFF263238)
)

private const val MAX_TEXT = 700

/** WhatsApp's limit for one voice status. */
private const val MAX_VOICE_MS = 60_000L

private val SendGreen = Color(0xFF21C063)

/** A full-screen page over everything else, with a close button at the top. */
@Composable
private fun StatusEditorPage(
    background: Color,
    onClose: () -> Unit,
    topEnd: @Composable () -> Unit = {},
    content: @Composable BoxScope.() -> Unit
) {
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(background)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            content()
            Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                RoundButton(Icons.Rounded.Close, stringResource(R.string.common_close), onClick = onClose)
                topEnd()
            }
        }
    }
}

@Composable
private fun RoundButton(icon: ImageVector, label: String, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.28f))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(24.dp))
    }
}

@Composable
private fun SendButton(busy: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .padding(16.dp)
            .size(56.dp)
            .clip(CircleShape)
            .background(SendGreen)
            .clickable(enabled = !busy, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (busy) {
            CircularProgressIndicator(color = Color.Black, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
        } else {
            Icon(
                Icons.AutoMirrored.Rounded.Send,
                contentDescription = stringResource(R.string.common_send),
                tint = Color.Black,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
internal fun StatusTextEditor(
    busy: Boolean,
    initialText: String = "",
    onClose: () -> Unit,
    onSend: (text: String, backgroundArgb: Int) -> Unit
) {
    var text by rememberSaveable { mutableStateOf(initialText.take(MAX_TEXT)) }
    var colorIndex by rememberSaveable { mutableIntStateOf(0) }
    val background = STATUS_BACKGROUNDS[colorIndex]
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }

    StatusEditorPage(
        background = background,
        onClose = onClose,
        topEnd = {
            RoundButton(Icons.Rounded.Palette, stringResource(R.string.status_change_color)) {
                colorIndex = (colorIndex + 1) % STATUS_BACKGROUNDS.size
            }
        }
    ) {
        val size = when {
            text.length < 80 -> 34.sp
            text.length < 250 -> 26.sp
            else -> 19.sp
        }
        val style = TextStyle(
            color = Color.White,
            fontSize = size,
            lineHeight = size * 1.25f,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center
        )
        // A tap anywhere brings the keyboard back.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                    runCatching { focus.requestFocus() }
                }
                .padding(top = 68.dp, bottom = 84.dp, start = 28.dp, end = 28.dp),
            contentAlignment = Alignment.Center
        ) {
            if (text.isEmpty()) {
                Text(stringResource(R.string.status_composer_placeholder), style = style, color = Color.White.copy(alpha = 0.55f))
            }
            BasicTextField(
                value = text,
                onValueChange = { text = it.take(MAX_TEXT) },
                textStyle = style,
                cursorBrush = SolidColor(Color.White),
                enabled = !busy,
                modifier = Modifier.fillMaxWidth().focusRequester(focus).verticalScroll(rememberScrollState())
            )
        }
        if (text.isNotBlank()) {
            SendButton(busy, Modifier.align(Alignment.BottomEnd)) { onSend(text.trim(), background.toArgb()) }
        }
    }
}

private enum class VoiceStep { READY, RECORDING, SAVING, DONE }

@Composable
internal fun StatusVoiceEditor(
    busy: Boolean,
    onClose: () -> Unit,
    onSend: (file: File, seconds: Int, wave: String, backgroundArgb: Int) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var step by remember { mutableStateOf(VoiceStep.READY) }
    var elapsedMs by remember { mutableLongStateOf(0L) }
    var level by remember { mutableIntStateOf(0) }
    var recorder by remember { mutableStateOf<OpusOggVoiceRecorder?>(null) }
    var file by remember { mutableStateOf<File?>(null) }
    var wave by remember { mutableStateOf("") }
    var colorIndex by rememberSaveable { mutableIntStateOf(0) }
    val background = STATUS_BACKGROUNDS[colorIndex]
    val sounds = remember { VoicePreview() }

    DisposableEffect(Unit) {
        onDispose {
            sounds.stop()
            RecordingAudioFocus.release()
            val open = recorder
            val leftover = file
            // Closing the encoder can take a moment, so it happens off the main thread.
            Thread {
                open?.cancelAndDelete()
                leftover?.delete()
            }.start()
        }
    }

    fun start() {
        sounds.stop()
        file?.delete()
        file = null
        val next = OpusOggVoiceRecorder(File(context.cacheDir, "status_voice_${System.currentTimeMillis()}.ogg"))
        RecordingAudioFocus.request(context)
        if (next.start()) {
            elapsedMs = 0L
            recorder = next
            step = VoiceStep.RECORDING
        } else {
            RecordingAudioFocus.release()
            Toast.makeText(context, R.string.main_view_model_unable_to_access_microphone_to_record, Toast.LENGTH_SHORT).show()
        }
    }

    fun stop() {
        val done = recorder ?: return
        if (step != VoiceStep.RECORDING) return
        step = VoiceStep.SAVING
        scope.launch {
            val ok = withContext(Dispatchers.IO) { done.stopAndFinalize() }
            RecordingAudioFocus.release()
            recorder = null
            if (ok) {
                wave = done.waveformCsv()
                file = done.outputFile
                step = VoiceStep.DONE
            } else {
                done.outputFile.delete()
                step = VoiceStep.READY
                Toast.makeText(context, R.string.main_view_model_unable_to_access_microphone_to_record, Toast.LENGTH_SHORT).show()
            }
        }
    }

    val askMic = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            start()
        } else {
            Toast.makeText(context, R.string.chat_microphone_permission_required_to_record_voice, Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(step) {
        if (step != VoiceStep.RECORDING) return@LaunchedEffect
        val from = android.os.SystemClock.elapsedRealtime()
        while (step == VoiceStep.RECORDING) {
            elapsedMs = (android.os.SystemClock.elapsedRealtime() - from).coerceAtMost(MAX_VOICE_MS)
            level = recorder?.currentLevel ?: 0
            if (elapsedMs >= MAX_VOICE_MS) stop()
            delay(60L)
        }
    }
    // Leaving the app ends the recording, so it never runs unseen.
    androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_STOP) {
        stop()
        sounds.stop()
    }

    StatusEditorPage(
        background = background,
        onClose = onClose,
        topEnd = {
            RoundButton(Icons.Rounded.Palette, stringResource(R.string.status_change_color)) {
                colorIndex = (colorIndex + 1) % STATUS_BACKGROUNDS.size
            }
        }
    ) {
        Column(
            modifier = Modifier.align(Alignment.Center).padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(28.dp)
        ) {
            Text(
                text = "%d:%02d".format(elapsedMs / 60_000L, elapsedMs / 1000L % 60L),
                color = Color.White,
                fontSize = 40.sp,
                fontWeight = FontWeight.Medium
            )
            val label = stringResource(
                when (step) {
                    VoiceStep.RECORDING -> R.string.status_voice_stop
                    VoiceStep.DONE -> if (sounds.playing) R.string.full_screen_media_viewer_pause else R.string.full_screen_media_viewer_play
                    else -> R.string.status_voice_hint
                }
            )
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(150.dp)) {
                if (step == VoiceStep.RECORDING) {
                    Box(
                        Modifier
                            .size(96.dp)
                            .graphicsLayer {
                                val s = 1f + level / 100f * 0.5f
                                scaleX = s
                                scaleY = s
                            }
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.18f))
                    )
                }
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .clip(CircleShape)
                        .background(if (step == VoiceStep.RECORDING) Color(0xFFE5484D) else Color.White.copy(alpha = 0.22f))
                        .clickable(enabled = !busy && step != VoiceStep.SAVING) {
                            when (step) {
                                VoiceStep.READY -> {
                                    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                                        PackageManager.PERMISSION_GRANTED
                                    if (granted) start() else askMic.launch(Manifest.permission.RECORD_AUDIO)
                                }
                                VoiceStep.RECORDING -> stop()
                                VoiceStep.DONE -> file?.let { sounds.toggle(it) }
                                VoiceStep.SAVING -> Unit
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when (step) {
                            VoiceStep.RECORDING -> Icons.Rounded.Stop
                            VoiceStep.DONE -> if (sounds.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow
                            else -> Icons.Rounded.Mic
                        },
                        contentDescription = label,
                        tint = Color.White,
                        modifier = Modifier.size(44.dp)
                    )
                }
            }
            if (step == VoiceStep.DONE) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(enabled = !busy) {
                            sounds.stop()
                            file?.delete()
                            file = null
                            elapsedMs = 0L
                            step = VoiceStep.READY
                        }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                    Text(stringResource(R.string.status_voice_again), color = Color.White, fontSize = WuppTextSize.BodyLarge)
                }
            } else {
                Text(label, color = Color.White.copy(alpha = 0.8f), fontSize = WuppTextSize.BodyLarge, textAlign = TextAlign.Center)
            }
        }
        val ready = file
        if (step == VoiceStep.DONE && ready != null) {
            SendButton(busy, Modifier.align(Alignment.BottomEnd)) {
                sounds.stop()
                onSend(ready, (elapsedMs / 1000L).toInt().coerceAtLeast(1), wave, background.toArgb())
            }
        }
    }
}

/** Plays the recording back before it is sent. */
private class VoicePreview {
    var playing by mutableStateOf(false)
        private set
    private var player: MediaPlayer? = null

    fun toggle(file: File) {
        if (playing) {
            stop()
            return
        }
        player = runCatching {
            MediaPlayer().apply {
                setDataSource(file.absolutePath)
                setOnCompletionListener { stop() }
                prepare()
                start()
            }
        }.getOrNull()
        playing = player != null
    }

    fun stop() {
        runCatching { player?.release() }
        player = null
        playing = false
    }
}

/** Puts the picked photos in one picture. Tap two photos to swap them. */
@Composable
internal fun StatusLayoutEditor(photos: List<Uri>, onClose: () -> Unit, onDone: (File) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var bitmaps by remember { mutableStateOf<List<Bitmap>>(emptyList()) }
    var chosen by remember { mutableIntStateOf(0) }
    var selected by remember { mutableIntStateOf(-1) }
    var working by remember { mutableStateOf(false) }

    LaunchedEffect(photos) {
        val loaded = withContext(Dispatchers.IO) { photos.mapNotNull { loadLayoutPhoto(context, it) } }
        if (loaded.size < StatusLayouts.MIN_PHOTOS) {
            Toast.makeText(context, R.string.status_layout_pick_more, Toast.LENGTH_SHORT).show()
            onClose()
        } else {
            bitmaps = loaded
        }
    }

    StatusEditorPage(background = Color.Black, onClose = onClose) {
        val templates = StatusLayouts.forCount(bitmaps.size)
        val cells = templates.getOrNull(chosen)
        if (cells == null) {
            CircularProgressIndicator(color = SendGreen, modifier = Modifier.align(Alignment.Center))
            return@StatusEditorPage
        }
        Column(modifier = Modifier.fillMaxSize().padding(top = 68.dp)) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                BoxWithConstraints(
                    Modifier
                        .aspectRatio(StatusLayouts.WIDTH / StatusLayouts.HEIGHT.toFloat(), matchHeightConstraintsFirst = true)
                        .clip(RoundedCornerShape(WuppRadius.Large))
                ) {
                    cells.forEachIndexed { i, cell ->
                        val photo = bitmaps.getOrNull(i) ?: return@forEachIndexed
                        Image(
                            bitmap = remember(photo) { photo.asImageBitmap() },
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .offset(maxWidth * cell.x, maxHeight * cell.y)
                                .size(maxWidth * cell.w, maxHeight * cell.h)
                                .padding(1.5.dp)
                                .then(if (selected == i) Modifier.border(3.dp, SendGreen) else Modifier)
                                .clickable(enabled = !working) {
                                    when (selected) {
                                        -1 -> selected = i
                                        i -> selected = -1
                                        else -> {
                                            bitmaps = bitmaps.toMutableList().also { list ->
                                                val moved = list[selected]
                                                list[selected] = list[i]
                                                list[i] = moved
                                            }
                                            selected = -1
                                        }
                                    }
                                }
                        )
                    }
                }
            }
            val changeLabel = stringResource(R.string.status_layout_change)
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                templates.forEachIndexed { i, option ->
                    LayoutIcon(option, active = i == chosen, label = changeLabel) { chosen = i }
                }
                Box(Modifier.weight(1f))
                SendButton(working, Modifier) {
                    working = true
                    scope.launch {
                        val out = File(context.cacheDir, "status_layout_${System.currentTimeMillis()}.jpg")
                        val ok = withContext(Dispatchers.Default) {
                            runCatching { StatusLayouts.render(bitmaps, cells, out) }.getOrDefault(false)
                        }
                        working = false
                        if (ok) onDone(out) else Toast.makeText(context, R.string.status_post_failed, Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }
}

/** A small drawing of a layout. */
@Composable
private fun LayoutIcon(cells: List<LayoutCell>, active: Boolean, label: String, onClick: () -> Unit) {
    BoxWithConstraints(
        Modifier
            .size(30.dp, 48.dp)
            .clickable(onClick = onClick)
            .semantics {
                contentDescription = label
                selected = active
            }
    ) {
        cells.forEach { cell ->
            Box(
                Modifier
                    .offset(maxWidth * cell.x, maxHeight * cell.y)
                    .size(maxWidth * cell.w, maxHeight * cell.h)
                    .padding(1.dp)
                    .background(if (active) SendGreen else Color.White.copy(alpha = 0.45f), RoundedCornerShape(2.dp))
            )
        }
    }
}

/** Reads a photo the right way up, about as large as the finished layout needs. */
private fun loadLayoutPhoto(context: Context, uri: Uri): Bitmap? = runCatching {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            var sample = 1
            while (minOf(info.size.width, info.size.height) / (sample * 2) >= StatusLayouts.WIDTH) sample *= 2
            decoder.setTargetSampleSize(sample)
        }
    } else {
        @Suppress("DEPRECATION")
        MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
    }
}.getOrNull()
