package com.wa.beastclient.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wa.beastclient.R
import com.wa.beastclient.ui.theme.LocalWaColors
import com.wa.beastclient.ui.theme.contrastingContentColor
import kotlinx.coroutines.delay

private const val LEVEL_EVERY_MS = 70L
private const val MAX_LEVELS = 80

/**
 * Voice recording in the Standard look: a full-width sheet with the time and the sound level on
 * top, and delete, a wide Pause button and a round send button below.
 */
@Composable
internal fun VoiceRecordingPanel(
    elapsedSec: Int,
    paused: Boolean,
    viewOnce: Boolean,
    /** Loudness right now, 0..100. */
    level: () -> Int,
    onToggleViewOnce: () -> Unit,
    onDelete: () -> Unit,
    onPauseOrResume: () -> Unit,
    onSend: () -> Unit
) {
    val colors = LocalWaColors.current
    val levels = remember { mutableStateListOf<Int>() }
    LaunchedEffect(paused) {
        while (!paused) {
            levels.add(level())
            if (levels.size > MAX_LEVELS) levels.removeAt(0)
            delay(LEVEL_EVERY_MS)
        }
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .background(colors.elevatedBar)
            .padding(top = 20.dp, bottom = 18.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .padding(start = 21.dp, end = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "%d:%02d".format(elapsedSec / 60, elapsedSec % 60),
                color = colors.textPrimary,
                fontSize = 20.sp
            )
            Spacer(Modifier.width(16.dp))
            // Newest sound on the right, older sound moves left.
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(30.dp)
            ) {
                val slot = 4.8.dp.toPx()
                val barW = 2.2.dp.toPx()
                val fit = (size.width / slot).toInt()
                val shown = levels.takeLast(fit)
                shown.forEachIndexed { i, value ->
                    val h = (size.height * (value / 100f)).coerceIn(barW, size.height)
                    drawRoundRect(
                        color = colors.textSecondary,
                        topLeft = Offset(size.width - (shown.size - i) * slot, (size.height - h) / 2f),
                        size = Size(barW, h),
                        cornerRadius = CornerRadius(barW / 2f)
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (viewOnce) colors.brightGreen else Color.Transparent)
                    .clickable(onClick = onToggleViewOnce),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_view_once_dashed),
                    contentDescription = stringResource(
                        if (viewOnce) R.string.chat_view_once_enabled else R.string.chat_enable_view_once
                    ),
                    tint = if (viewOnce) colors.brightGreen.contrastingContentColor() else colors.textPrimary,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
        Spacer(Modifier.height(19.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(if (colors.isDark) Color(0xFF321622) else colors.antiDeleteRed.copy(alpha = 0.14f).compositeOver(colors.elevatedBar))
                    .clickable(onClick = onDelete),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_trash_lined),
                    contentDescription = stringResource(R.string.chat_discard_voice_note),
                    tint = colors.antiDeleteRed,
                    modifier = Modifier.size(25.dp)
                )
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .clip(CircleShape)
                    .background(if (colors.isDark) Color(0xFF2A3033) else colors.pillInactiveBg)
                    .clickable(onClick = onPauseOrResume),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    painter = if (paused) rememberVectorPainter(Icons.Outlined.Mic) else painterResource(R.drawable.ic_pause_outline),
                    contentDescription = null,
                    tint = if (paused) colors.antiDeleteRed else colors.textPrimary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = stringResource(
                        if (paused) R.string.scheduled_messages_resume else R.string.full_screen_media_viewer_pause
                    ),
                    color = colors.textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(colors.brightGreen)
                    .clickable(onClick = onSend),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Send,
                    contentDescription = stringResource(R.string.chat_send_voice_note),
                    tint = colors.brightGreen.contrastingContentColor(),
                    modifier = Modifier.size(25.dp)
                )
            }
        }
    }
}
