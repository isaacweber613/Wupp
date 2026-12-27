package com.wa.beastclient.ui.components

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.wa.beastclient.ui.theme.WuppRadius
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs

/** What the user changed on a video before sending it. */
data class VideoEdit(val partMs: LongRange? = null, val muted: Boolean = false) {
    val isChanged: Boolean get() = partMs != null || muted
}

/** WhatsApp sends video length in whole seconds, so a cut can't be shorter than one. */
internal const val MIN_TRIM_MS = 1_000L

/** The part left after dragging one end to [toMs]. The ends can't cross or leave the video. */
internal fun moveTrim(part: LongRange, movesStart: Boolean, toMs: Long, durationMs: Long): LongRange =
    if (movesStart) {
        toMs.coerceIn(0L, (part.last - MIN_TRIM_MS).coerceAtLeast(0L))..part.last
    } else {
        part.first..toMs.coerceIn((part.first + MIN_TRIM_MS).coerceAtMost(durationMs), durationMs)
    }

private const val STRIP_FRAMES = 8

/** Pictures from the video with an end to drag on each side. Time runs left to right in every language. */
@Composable
internal fun VideoTrimBar(
    file: File,
    durationMs: Long,
    part: LongRange,
    /** The new part, and the moment under the finger. */
    onDrag: (LongRange, Long) -> Unit,
    onDragEnd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val frames by produceState(emptyList<Bitmap>(), file.absolutePath, durationMs) {
        withContext(Dispatchers.IO) {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(file.absolutePath)
                repeat(STRIP_FRAMES) { i ->
                    val atUs = durationMs * 1_000L * i / STRIP_FRAMES
                    val full = retriever.getFrameAtTime(atUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC) ?: return@repeat
                    val scale = 160f / maxOf(full.width, full.height)
                    val small = if (scale >= 1f) full else Bitmap.createScaledBitmap(
                        full,
                        (full.width * scale).toInt().coerceAtLeast(1),
                        (full.height * scale).toInt().coerceAtLeast(1),
                        true
                    )
                    value = value + small
                }
            } catch (_: Exception) {
                // No pictures: the bar still works on a plain background.
            } finally {
                runCatching { retriever.release() }
            }
        }
    }
    val currentPart by rememberUpdatedState(part)
    val drag by rememberUpdatedState(onDrag)
    val dragEnd by rememberUpdatedState(onDragEnd)
    var movesStart by remember { mutableStateOf(true) }
    val density = LocalDensity.current

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(48.dp)
                // Up to the edge of the screen too: grabbing a handle a little outside the bar would
                // otherwise start the back swipe and close the video.
                .systemGestureExclusion { bar ->
                    val margin = with(density) { 48.dp.toPx() }
                    Rect(-margin, 0f, bar.size.width + margin, bar.size.height.toFloat())
                }
                .clip(RoundedCornerShape(WuppRadius.Medium))
                .background(Color(0xFF14171A))
                .pointerInput(durationMs) {
                    fun timeAt(x: Float) = (x / size.width * durationMs).toLong()
                    detectHorizontalDragGestures(
                        onDragStart = { at ->
                            val t = timeAt(at.x)
                            movesStart = abs(t - currentPart.first) <= abs(t - currentPart.last)
                        },
                        onDragEnd = { dragEnd() },
                        onDragCancel = { dragEnd() }
                    ) { change, _ ->
                        change.consume()
                        val moved = moveTrim(currentPart, movesStart, timeAt(change.position.x), durationMs)
                        drag(moved, if (movesStart) moved.first else moved.last)
                    }
                }
                .drawWithContent {
                    drawContent()
                    val left = size.width * part.first / durationMs
                    val right = size.width * part.last / durationMs
                    val shade = Color.Black.copy(alpha = 0.62f)
                    drawRect(shade, size = Size(left, size.height))
                    drawRect(shade, topLeft = Offset(right, 0f), size = Size(size.width - right, size.height))
                    val line = 2.dp.toPx()
                    drawRoundRect(
                        Color.White,
                        topLeft = Offset(left + line / 2, line / 2),
                        size = Size((right - left - line).coerceAtLeast(0f), size.height - line),
                        cornerRadius = CornerRadius(WuppRadius.Medium.toPx()),
                        style = Stroke(line)
                    )
                    val grip = Size(6.dp.toPx(), size.height * 0.5f)
                    listOf(left, right - grip.width).forEach { x ->
                        drawRoundRect(
                            Color.White,
                            topLeft = Offset(x, (size.height - grip.height) / 2),
                            size = grip,
                            cornerRadius = CornerRadius(grip.width / 2)
                        )
                    }
                }
        ) {
            Row(modifier = Modifier.fillMaxSize()) {
                frames.forEach { frame ->
                    Image(
                        bitmap = remember(frame) { frame.asImageBitmap() },
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }
        }
    }
}
