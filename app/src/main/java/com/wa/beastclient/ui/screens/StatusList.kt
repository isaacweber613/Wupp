package com.wa.beastclient.ui.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.wa.beastclient.R
import com.wa.beastclient.core.i18n.appString
import com.wa.beastclient.core.service.HiddenStatuses
import com.wa.beastclient.core.service.WaRealtimeService
import com.wa.beastclient.data.db.StatusEntity
import com.wa.beastclient.ui.theme.LocalWaColors
import com.wa.beastclient.ui.theme.contrastingContentColor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** One piece of the ring around a status photo. */
internal enum class RingPart { NEW, SEEN, DELETED }

internal fun statusRingParts(items: List<StatusEntity>, seen: (StatusEntity) -> Boolean): List<RingPart> =
    items.map {
        when {
            it.isRevoked -> RingPart.DELETED
            seen(it) -> RingPart.SEEN
            else -> RingPart.NEW
        }
    }

/** Start and sweep of each ring piece in degrees, clockwise from the top, with a gap between pieces. */
internal fun ringArcs(count: Int, gapDegrees: Float = 14f): List<Pair<Float, Float>> {
    if (count <= 0) return emptyList()
    if (count == 1) return listOf(-90f to 360f)
    val step = 360f / count
    // With many updates the gap shrinks, so every piece stays longer than its gap.
    val gap = minOf(gapDegrees, step * 0.4f)
    return List(count) { i -> (-90f + i * step + gap / 2f) to (step - gap) }
}

/** The "Status" line with the button for who can see your status. */
@Composable
internal fun StatusListHeader(onPrivacy: () -> Unit) {
    val colors = LocalWaColors.current
    Row(
        modifier = Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            stringResource(R.string.ui_home_status),
            color = colors.textPrimary, fontSize = 21.sp, fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        Box(
            modifier = Modifier.size(32.dp).clip(CircleShape).background(colors.elevatedBar).clickable(onClick = onPrivacy),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Rounded.Lock, contentDescription = stringResource(R.string.status_privacy_button),
                tint = colors.textPrimary, modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
internal fun StatusListLabel(@StringRes label: Int, open: Boolean = true, onToggle: (() -> Unit)? = null) {
    val color = LocalWaColors.current.textSecondary
    Row(
        modifier = Modifier.fillMaxWidth()
            .then(if (onToggle != null) Modifier.clickable(onClick = onToggle).height(48.dp) else Modifier.height(40.dp))
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(stringResource(label), color = color, fontSize = 15.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
        if (onToggle != null) {
            Icon(if (open) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = color)
        }
    }
}

/** Asks before muting or unmuting someone's status updates. */
@Composable
internal fun StatusMuteDialog(jid: String, name: String, muted: Boolean, onHidden: () -> Unit = {}, onDismiss: () -> Unit) {
    val colors = LocalWaColors.current
    val context = LocalContext.current.applicationContext
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.elevatedBar,
        title = { Text(stringResource(if (muted) R.string.status_unmute_title else R.string.status_mute_title, name), color = colors.textPrimary, fontSize = 20.sp) },
        text = {
            Column {
                Text(stringResource(if (muted) R.string.status_unmute_text else R.string.status_mute_text), color = colors.textSecondary, fontSize = 15.sp)
                Text(
                    stringResource(R.string.status_hide_completely),
                    color = colors.brightGreen,
                    fontSize = 15.sp,
                    modifier = Modifier
                        .padding(top = 12.dp)
                        .clickable {
                            onDismiss()
                            HiddenStatuses.hide(context, jid, name)
                            android.widget.Toast.makeText(context, appString(R.string.status_hidden_toast, name), android.widget.Toast.LENGTH_LONG).show()
                            onHidden()
                        }
                        .padding(vertical = 8.dp)
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onDismiss()
                // Outlives the dialog, so closing it doesn't cancel the change.
                CoroutineScope(Dispatchers.IO).launch { WaRealtimeService.setStatusMuted(context, jid, !muted) }
            }) { Text(stringResource(if (muted) R.string.call_unmute else R.string.per_chat_quick_controls_mute), color = colors.brightGreen) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel), color = colors.textSecondary) } }
    )
}

/**
 * A row of the status list: the newest update as a round picture, a ring with one piece per
 * update, the name and the time. [fallback] draws the profile photo when an update has no picture.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun StatusListRow(
    name: String,
    detail: String,
    detailIsWarning: Boolean,
    ring: List<RingPart>,
    picture: StatusEntity?,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    onAdd: (() -> Unit)? = null,
    fallback: @Composable () -> Unit
) {
    val colors = LocalWaColors.current
    val image = rememberStatusCardImage(picture)
    Row(
        modifier = Modifier.fillMaxWidth().height(77.dp).combinedClickable(onClick = onClick, onLongClick = onLongClick).padding(start = 12.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(56.dp), contentAlignment = Alignment.Center) {
            val seenColor = colors.textSecondary.copy(alpha = 0.55f)
            if (ring.isNotEmpty()) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val line = 2.dp.toPx()
                    val box = Size(size.width - line, size.height - line)
                    ringArcs(ring.size).forEachIndexed { i, (start, sweep) ->
                        drawArc(
                            color = when (ring[i]) {
                                RingPart.NEW -> colors.brightGreen
                                RingPart.SEEN -> seenColor
                                RingPart.DELETED -> colors.antiDeleteRed
                            },
                            startAngle = start,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = Offset(line / 2, line / 2),
                            size = box,
                            style = Stroke(line, cap = StrokeCap.Round)
                        )
                    }
                }
            }
            Box(modifier = Modifier.size(48.dp).clip(CircleShape), contentAlignment = Alignment.Center) {
                if (image != null) {
                    AsyncImage(model = image, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                } else {
                    fallback()
                }
            }
            if (onAdd != null) {
                Box(
                    modifier = Modifier.align(Alignment.BottomEnd).size(22.dp).clip(CircleShape)
                        .background(colors.appSurface).padding(2.dp).clip(CircleShape)
                        .background(colors.brightGreen).clickable(onClick = onAdd),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.Add, contentDescription = stringResource(R.string.home_add_status),
                        tint = colors.brightGreen.contrastingContentColor(), modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
        Spacer(Modifier.width(13.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                name, color = colors.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.Medium,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Text(
                detail, color = if (detailIsWarning) colors.antiDeleteRed else colors.textSecondary, fontSize = 15.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** The pencil and camera buttons over the status list. */
@Composable
internal fun StatusListButtons(accent: Color, onText: () -> Unit, onCamera: () -> Unit) {
    val colors = LocalWaColors.current
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(20.dp)) {
        FloatingActionButton(
            onClick = onText,
            containerColor = colors.elevatedBar,
            contentColor = colors.textPrimary,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.size(42.dp)
        ) {
            Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.home_text_status), modifier = Modifier.size(22.dp))
        }
        FloatingActionButton(
            onClick = onCamera,
            containerColor = accent,
            contentColor = accent.contrastingContentColor(),
            shape = RoundedCornerShape(16.dp)
        ) {
            Icon(
                Icons.Rounded.AddAPhoto, contentDescription = stringResource(R.string.home_camera_status),
                // The plus sits on the trailing side.
                modifier = Modifier.size(24.dp).graphicsLayer { scaleX = -1f }
            )
        }
    }
}
