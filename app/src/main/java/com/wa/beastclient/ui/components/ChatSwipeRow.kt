package com.wa.beastclient.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

internal enum class ChatSwipe { NONE, PIN, ARCHIVE }

/** [forwardPx] is how far the row moved toward the end of the line; pin is forward, archive is back. */
internal fun chatSwipeFor(forwardPx: Float, thresholdPx: Float): ChatSwipe = when {
    forwardPx >= thresholdPx -> ChatSwipe.PIN
    forwardPx <= -thresholdPx -> ChatSwipe.ARCHIVE
    else -> ChatSwipe.NONE
}

/**
 * Swipe a chat one way to pin it and the other way to archive it. The row takes sideways drags that
 * start on it, so the tabs only move when the swipe starts elsewhere.
 */
@Composable
internal fun ChatSwipeRow(
    enabled: Boolean,
    archived: Boolean,
    onPin: () -> Unit,
    onArchive: () -> Unit,
    content: @Composable () -> Unit
) {
    if (!enabled) {
        content()
        return
    }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val forward = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1f else 1f
    val offset = remember { Animatable(0f) }
    val pin by rememberUpdatedState(onPin)
    val archive by rememberUpdatedState(onArchive)
    Box(
        Modifier.pointerInput(forward) {
            val threshold = 88.dp.toPx()
            var moved = 0f
            var last = ChatSwipe.NONE
            fun settle() = scope.launch {
                offset.animateTo(0f, spring(Spring.DampingRatioNoBouncy, Spring.StiffnessMedium))
            }
            detectHorizontalDragGestures(
                onDragStart = {
                    moved = 0f
                    last = ChatSwipe.NONE
                },
                onDragEnd = {
                    when (last) {
                        ChatSwipe.PIN -> pin()
                        ChatSwipe.ARCHIVE -> archive()
                        ChatSwipe.NONE -> Unit
                    }
                    settle()
                },
                onDragCancel = { settle() }
            ) { change, amount ->
                change.consume()
                moved = (moved + amount).coerceIn(-size.width / 2f, size.width / 2f)
                val now = chatSwipeFor(moved * forward, threshold)
                if (now != last && now != ChatSwipe.NONE) ChatHaptics.swipeReply(context)
                last = now
                scope.launch { offset.snapTo(moved) }
            }
        }
    ) {
        Box(
            Modifier.matchParentSize()
                .graphicsLayer { alpha = if (offset.value == 0f) 0f else 1f }
                .background(Color(0xFF00805F))
        ) {
            Icon(
                Icons.Rounded.PushPin, null, tint = Color.White,
                modifier = Modifier.align(Alignment.CenterStart).padding(start = 28.dp).size(24.dp)
                    .graphicsLayer { alpha = if (offset.value * forward > 0f) 1f else 0f }
            )
            Icon(
                if (archived) Icons.Rounded.Unarchive else Icons.Rounded.Archive, null, tint = Color.White,
                modifier = Modifier.align(Alignment.CenterEnd).padding(end = 28.dp).size(24.dp)
                    .graphicsLayer { alpha = if (offset.value * forward < 0f) 1f else 0f }
            )
        }
        val surface = com.wa.beastclient.ui.theme.LocalWaColors.current.appSurface
        // Rows are see-through at rest, so a wallpaper still shows.
        Box(
            Modifier.absoluteOffset { IntOffset(offset.value.roundToInt(), 0) }
                .then(if (abs(offset.value) > 0f) Modifier.background(surface) else Modifier)
        ) { content() }
    }
}
