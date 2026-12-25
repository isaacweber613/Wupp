package com.wa.beastclient.ui.components

import android.os.SystemClock
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventTimeoutCancellationException
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.wa.beastclient.R
import com.wa.beastclient.ui.theme.LocalWaColors

/** Holds shorter than this are a slip of the finger, not a voice message. */
private const val MIN_HOLD_MS = 1_000L

/**
 * The mic button. A tap starts recording and shows the recording panel. Holding it records until
 * the finger lifts, which sends; sliding sideways cancels, sliding up keeps recording hands-free.
 */
@Composable
internal fun holdToRecord(
    enabled: Boolean,
    slidePx: MutableFloatState,
    /** Starts recording; the argument says whether the button is being held. Returns false if it couldn't. */
    start: (held: Boolean) -> Boolean,
    onLock: () -> Unit,
    onCancel: () -> Unit,
    onRelease: () -> Unit
): Modifier {
    val latestStart by rememberUpdatedState(start)
    val latestLock by rememberUpdatedState(onLock)
    val latestCancel by rememberUpdatedState(onCancel)
    val latestRelease by rememberUpdatedState(onRelease)
    // Toward the text box: left in left-to-right languages, right in Arabic.
    val side = if (LocalLayoutDirection.current == LayoutDirection.Rtl) 1f else -1f
    if (!enabled) return Modifier
    return Modifier
        .semantics {
            role = Role.Button
            onClick { latestStart(false) }
        }
        .pointerInput(side) {
            val cancelAt = 110.dp.toPx()
            val lockAt = 90.dp.toPx()
            awaitEachGesture {
                val down = awaitFirstDown()
                down.consume()
                val held = try {
                    val up = withTimeout(viewConfiguration.longPressTimeoutMillis) { waitForUpOrCancellation() }
                    if (up != null) latestStart(false)
                    false
                } catch (_: PointerEventTimeoutCancellationException) {
                    true
                }
                if (!held || !latestStart(true)) return@awaitEachGesture
                val startedAt = SystemClock.uptimeMillis()
                var finished = false
                try {
                    while (!finished) {
                        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                        if (change == null) break
                        val dx = change.position.x - down.position.x
                        val dy = change.position.y - down.position.y
                        change.consume()
                        when {
                            change.changedToUp() || !change.pressed -> {
                                finished = true
                                if (SystemClock.uptimeMillis() - startedAt < MIN_HOLD_MS) latestCancel() else latestRelease()
                            }
                            dx * side > cancelAt -> { finished = true; latestCancel() }
                            -dy > lockAt -> { finished = true; latestLock() }
                            else -> slidePx.floatValue = if (dx * side > 0f) dx else 0f
                        }
                    }
                } finally {
                    slidePx.floatValue = 0f
                    // The gesture was taken away (a call came in, the screen changed): never send by accident.
                    if (!finished) latestCancel()
                }
            }
        }
}

/** What the text box shows while the mic is held: a blinking mic, the time and "Slide to cancel". */
@Composable
internal fun HoldToRecordRow(
    elapsedSec: Int,
    slidePx: () -> Float,
    background: Color,
    modifier: Modifier = Modifier
) {
    val colors = LocalWaColors.current
    val blink = rememberInfiniteTransition(label = "hold_rec")
    val micAlpha by blink.animateFloat(
        initialValue = 1f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(700, easing = LinearEasing), RepeatMode.Reverse),
        label = "hold_rec_mic"
    )
    Row(
        modifier = modifier
            .background(background)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.Mic,
            contentDescription = null,
            tint = colors.antiDeleteRed,
            modifier = Modifier
                .size(22.dp)
                .graphicsLayer { alpha = micAlpha }
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = "%d:%02d".format(elapsedSec / 60, elapsedSec % 60),
            color = colors.textPrimary,
            fontSize = 17.sp
        )
        Row(
            modifier = Modifier
                .weight(1f)
                .graphicsLayer {
                    translationX = slidePx() * 0.6f
                    alpha = (1f - kotlin.math.abs(slidePx()) / 110.dp.toPx()).coerceIn(0f, 1f)
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = stringResource(R.string.voice_slide_to_cancel),
                color = colors.textSecondary,
                fontSize = 15.sp,
                maxLines = 1
            )
        }
    }
}

/** The little lock above the held mic: slide up to it to keep recording without holding. */
@Composable
internal fun SlideUpToLockHint() {
    val colors = LocalWaColors.current
    val up = with(LocalDensity.current) { (-84).dp.roundToPx() }
    Popup(
        alignment = Alignment.BottomCenter,
        offset = IntOffset(0, up),
        properties = PopupProperties(focusable = false, dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        Column(
            modifier = Modifier
                .clip(CircleShape)
                .background(colors.incomingBubble)
                .padding(horizontal = 10.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Rounded.Lock, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(20.dp))
            Spacer(Modifier.height(8.dp))
            Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(20.dp))
        }
    }
}
