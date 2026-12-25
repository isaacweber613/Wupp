package com.wa.beastclient.ui.components

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.wa.beastclient.R
import com.wa.beastclient.domain.scheduling.ScheduledMessage
import com.wa.beastclient.domain.scheduling.ScheduledStatus
import com.wa.beastclient.ui.icons.Icon
import com.wa.beastclient.ui.theme.LocalWaColors
import com.wa.beastclient.ui.theme.WuppTextSize

/** This chat's messages that still have to go out, the next one first. */
internal fun pendingFor(messages: List<ScheduledMessage>, chatJid: String): List<ScheduledMessage> =
    messages.filter { it.chatJid == chatJid && it.status == ScheduledStatus.PENDING }.sortedBy { it.dueAtMs }

/** Android 12 and later can hold back alarms of apps that weren't allowed to set exact ones. */
internal fun canSendOnTime(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
        context.getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() == true

/** The next scheduled message of this chat, above the message box. Nothing when there is none. */
@Composable
fun PendingScheduledBar(messages: List<ScheduledMessage>, chatJid: String, onOpen: () -> Unit) {
    val pending = remember(messages, chatJid) { pendingFor(messages, chatJid) }
    val next = pending.firstOrNull() ?: return
    val colors = LocalWaColors.current
    val context = LocalContext.current
    var onTime by remember { mutableStateOf(canSendOnTime(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { onTime = canSendOnTime(context) }
    Column(Modifier.fillMaxWidth().background(colors.appSurface)) {
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onOpen).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Schedule, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(20.dp))
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                val time = DateUtils.formatDateTime(
                    context, next.dueAtMs,
                    DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME or DateUtils.FORMAT_ABBREV_MONTH
                )
                Text(
                    if (pending.size == 1) time
                    else time + " · " + pluralStringResource(R.plurals.pending_scheduled_more, pending.size - 1, pending.size - 1),
                    color = colors.accentGreen, fontSize = WuppTextSize.Label, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Text(next.text, color = colors.textPrimary, fontSize = WuppTextSize.Body, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (!onTime) {
            Text(
                stringResource(R.string.pending_scheduled_late),
                color = colors.textSecondary,
                fontSize = WuppTextSize.Label,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        runCatching {
                            context.startActivity(
                                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}"))
                            )
                        }
                    }
                    .padding(start = 48.dp, end = 16.dp, bottom = 8.dp)
            )
        }
    }
}
