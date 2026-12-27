package com.wa.beastclient.ui.components

import android.net.Uri
import androidx.annotation.OptIn
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.compose.ContentFrame
import androidx.media3.ui.compose.SURFACE_TYPE_TEXTURE_VIEW
import com.wa.beastclient.R
import com.wa.beastclient.data.media.VoiceNotePlaybackManager
import com.wa.beastclient.ui.icons.Icon
import com.wa.beastclient.ui.theme.LocalWaColors
import kotlinx.coroutines.delay
import java.io.File

/** One round video plays at a time: the one with sound, else the first one on screen, muted. */
internal object RoundVideoStage {
    val onScreen = mutableStateListOf<String>()
    var withSound by mutableStateOf<String?>(null)

    fun playsMuted(id: String): Boolean = withSound == null && onScreen.firstOrNull() == id
}

/**
 * A round video message. It plays silently by itself once it is on the phone; a tap starts it over
 * with sound, the next taps pause and go on. Nothing is sent while it plays.
 */
@kotlin.OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun RoundVideoBubble(
    messageId: String,
    file: File?,
    still: ImageBitmap?,
    downloading: Boolean,
    selecting: Boolean,
    onDownload: () -> Unit,
    onToggleSelect: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = LocalWaColors.current
    val sounding = file != null && RoundVideoStage.withSound == messageId
    var paused by remember(messageId, sounding) { mutableStateOf(false) }
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val inFront = lifecycleState.isAtLeast(Lifecycle.State.RESUMED)

    if (file != null) {
        DisposableEffect(messageId) {
            RoundVideoStage.onScreen += messageId
            onDispose {
                RoundVideoStage.onScreen -= messageId
                if (RoundVideoStage.withSound == messageId) RoundVideoStage.withSound = null
            }
        }
    }
    LaunchedEffect(inFront, sounding) { if (!inFront && sounding) paused = true }

    val widest = (LocalConfiguration.current.screenWidthDp - 72).coerceAtLeast(160)
    val side by animateDpAsState((if (sounding) 280 else 220).coerceAtMost(widest).dp, label = "round_video_size")
    val label = stringResource(if (file == null) R.string.round_video_download else R.string.chat_play_video)
    Box(
        modifier = modifier
            .size(side)
            .clip(CircleShape)
            .background(colors.incomingBubble)
            .combinedClickable(
                onClickLabel = label,
                onClick = {
                    when {
                        selecting -> onToggleSelect()
                        file == null -> if (!downloading) onDownload()
                        sounding -> paused = !paused
                        else -> {
                            VoiceNotePlaybackManager.stop(context)
                            RoundVideoStage.withSound = messageId
                        }
                    }
                },
                onLongClick = onLongClick
            ),
        contentAlignment = Alignment.Center
    ) {
        if (still != null) {
            Image(still, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
        when {
            file == null -> Badge(Icons.Rounded.Download.takeUnless { downloading })
            sounding -> {
                SoundingVideo(file, playing = !paused && inFront) { RoundVideoStage.withSound = null }
                if (paused) Badge(Icons.Rounded.PlayArrow)
            }
            RoundVideoStage.playsMuted(messageId) -> {
                StatusCardVideo(file, running = inFront && !selecting, modifier = Modifier.fillMaxSize())
                Icon(
                    Icons.AutoMirrored.Rounded.VolumeOff,
                    null,
                    tint = Color.White,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 14.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f))
                        .padding(5.dp)
                        .size(16.dp)
                )
            }
            else -> Badge(Icons.Rounded.PlayArrow)
        }
    }
}

/** The dark disc in the middle: an icon, or a spinner when [icon] is null. */
@Composable
private fun Badge(icon: ImageVector?) {
    Box(
        modifier = Modifier.size(52.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.5f)),
        contentAlignment = Alignment.Center
    ) {
        if (icon == null) CircularProgressIndicator(color = Color.White, strokeWidth = 2.5.dp, modifier = Modifier.size(26.dp))
        else Icon(icon, null, tint = Color.White, modifier = Modifier.size(30.dp))
    }
}

/** Plays once with sound and a ring that fills along; [onEnd] when it is over or can't play. */
@OptIn(UnstableApi::class)
@Composable
private fun SoundingVideo(file: File, playing: Boolean, onEnd: () -> Unit) {
    val context = LocalContext.current
    val view = LocalView.current
    val path = file.absolutePath
    var progress by remember(path) { mutableFloatStateOf(0f) }
    val player = remember(path) {
        ExoPlayer.Builder(context, DefaultRenderersFactory(context).setEnableDecoderFallback(true)).build().apply {
            // Takes the sound from music and voice messages, and stops when a call comes in.
            setAudioAttributes(
                AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MOVIE).build(),
                true
            )
            setHandleAudioBecomingNoisy(true)
            setMediaItem(MediaItem.fromUri(Uri.fromFile(file)))
            prepare()
        }
    }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) onEnd()
            }

            override fun onPlayerError(error: PlaybackException) = onEnd()
        }
        player.addListener(listener)
        view.keepScreenOn = true
        onDispose {
            view.keepScreenOn = false
            player.removeListener(listener)
            player.release()
        }
    }
    LaunchedEffect(player, playing) {
        player.playWhenReady = playing
        while (playing) {
            val total = player.duration
            if (total > 0) progress = (player.currentPosition.toFloat() / total).coerceIn(0f, 1f)
            delay(50)
        }
    }
    ContentFrame(player, Modifier.fillMaxSize(), SURFACE_TYPE_TEXTURE_VIEW, ContentScale.Crop, false) {}
    Canvas(Modifier.fillMaxSize()) {
        val line = 4.dp.toPx()
        drawArc(
            Color.White, -90f, 360f * progress, false,
            Offset(line, line), Size(size.width - 2 * line, size.height - 2 * line),
            style = Stroke(line, cap = StrokeCap.Round)
        )
    }
}
