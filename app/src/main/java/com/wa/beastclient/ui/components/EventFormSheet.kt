package com.wa.beastclient.ui.components

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wa.beastclient.R
import com.wa.beastclient.domain.social.ChatEvent
import com.wa.beastclient.domain.social.EventFormProblem
import com.wa.beastclient.domain.social.checkEventForm
import com.wa.beastclient.ui.icons.Icon
import com.wa.beastclient.ui.theme.LocalWaColors
import com.wa.beastclient.ui.theme.LocalWuppUse24Hour
import com.wa.beastclient.ui.theme.WuppRadius
import com.wa.beastclient.ui.theme.WuppTextSize
import com.wa.beastclient.ui.theme.contrastingContentColor
import java.util.Calendar

/** The next full hour. */
internal fun defaultEventStart(now: Long): Long = Calendar.getInstance().apply {
    timeInMillis = now
    add(Calendar.HOUR_OF_DAY, 1)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
}.timeInMillis

/** Asks for a date, then a time. */
private fun pickDateTime(context: android.content.Context, at: Long, use24Hour: Boolean, onPicked: (Long) -> Unit) {
    val c = Calendar.getInstance().apply { timeInMillis = at }
    DatePickerDialog(context, { _, y, m, d ->
        TimePickerDialog(context, { _, hour, minute ->
            c.set(y, m, d, hour, minute, 0)
            onPicked(c.timeInMillis)
        }, c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), use24Hour).show()
    }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show()
}

/** Makes an event, or changes [editing]. [onSend] gets "" or the kind of call link to add. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EventFormSheet(editing: ChatEvent?, onSend: (ChatEvent, call: String) -> Unit, onDismiss: () -> Unit) {
    val colors = LocalWaColors.current
    val context = LocalContext.current
    val use24Hour = LocalWuppUse24Hour.current
    var name by rememberSaveable { mutableStateOf(editing?.name.orEmpty()) }
    var description by rememberSaveable { mutableStateOf(editing?.description.orEmpty()) }
    var start by rememberSaveable { mutableLongStateOf(editing?.start?.takeIf { it > 0L } ?: defaultEventStart(System.currentTimeMillis())) }
    var end by rememberSaveable { mutableLongStateOf(editing?.end ?: 0L) }
    var place by rememberSaveable { mutableStateOf(editing?.place.orEmpty()) }
    var call by rememberSaveable { mutableStateOf("") }

    // The same place keeps its spot on the map.
    val sameSpot = editing?.takeIf { it.place == place.trim() }
    val event = ChatEvent(
        name.trim(), description.trim(), start, end, place.trim(),
        address = sameSpot?.address.orEmpty(), lat = sameSpot?.lat ?: 0.0, lng = sameSpot?.lng ?: 0.0, link = editing?.link.orEmpty()
    )
    val problem = checkEventForm(event, System.currentTimeMillis(), editing != null)
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = colors.accentGreen,
        unfocusedBorderColor = colors.divider,
        focusedTextColor = colors.textPrimary,
        unfocusedTextColor = colors.textPrimary,
        focusedLabelColor = colors.accentGreen,
        unfocusedLabelColor = colors.textSecondary,
        cursorColor = colors.accentGreen
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.elevatedBar
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp).navigationBarsPadding().imePadding(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(if (editing == null) R.string.event_create else R.string.event_edit),
                    color = colors.textPrimary, fontSize = WuppTextSize.TitleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, stringResource(R.string.common_close), tint = colors.textSecondary) }
            }
            Column(
                Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name, onValueChange = { if (it.length <= 100) name = it },
                    label = { Text(stringResource(R.string.event_name)) }, singleLine = true, colors = fieldColors,
                    shape = RoundedCornerShape(WuppRadius.Large), modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description, onValueChange = { if (it.length <= 2048) description = it },
                    label = { Text(stringResource(R.string.event_description)) }, maxLines = 5, colors = fieldColors,
                    shape = RoundedCornerShape(WuppRadius.Large), modifier = Modifier.fillMaxWidth()
                )
                Row(
                    Modifier.fillMaxWidth().clickable {
                        pickDateTime(context, start, use24Hour) { picked ->
                            // The end moves along, so the event stays as long as it was.
                            if (end > 0L) end = (picked + (end - start)).coerceAtLeast(picked + 60_000L)
                            start = picked
                        }
                    }.padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Schedule, null, tint = colors.textSecondary, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(14.dp))
                    Text(eventTimeText(start, 0L, use24Hour), color = colors.textPrimary, fontSize = WuppTextSize.BodyLarge, modifier = Modifier.weight(1f))
                    if (end == 0L) TextButton(onClick = { end = start + 3_600_000L }) {
                        Text(stringResource(R.string.event_add_end), color = colors.accentGreen)
                    }
                }
                if (end > 0L) Row(
                    Modifier.fillMaxWidth().clickable { pickDateTime(context, end, use24Hour) { end = it } }.padding(start = 36.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        stringResource(R.string.event_ends, eventTimeText(end, 0L, use24Hour)),
                        color = colors.textPrimary, fontSize = WuppTextSize.BodyLarge, modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { end = 0L }) {
                        Icon(Icons.Rounded.Close, stringResource(R.string.event_remove_end), tint = colors.textSecondary, modifier = Modifier.size(20.dp))
                    }
                }
                val timeProblem = when (problem) {
                    EventFormProblem.STARTS_IN_PAST -> R.string.event_starts_in_past
                    EventFormProblem.ENDS_BEFORE_START -> R.string.event_ends_before_start
                    else -> null
                }
                if (timeProblem != null) Text(stringResource(timeProblem), color = colors.antiDeleteRed, fontSize = WuppTextSize.BodySmall)
                OutlinedTextField(
                    value = place, onValueChange = { if (it.length <= 200) place = it },
                    label = { Text(stringResource(R.string.event_place)) },
                    leadingIcon = { Icon(Icons.Rounded.LocationOn, null, tint = colors.textSecondary) },
                    singleLine = true, colors = fieldColors, shape = RoundedCornerShape(WuppRadius.Large), modifier = Modifier.fillMaxWidth()
                )
                if (event.link.isBlank()) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Call, stringResource(R.string.event_call_link), tint = colors.textSecondary, modifier = Modifier.size(22.dp))
                    listOf("" to R.string.event_no_call, "audio" to R.string.event_voice_call, "video" to R.string.event_video_call).forEach { (kind, label) ->
                        FilterChip(
                            selected = call == kind,
                            onClick = { call = kind },
                            label = { Text(stringResource(label), fontSize = WuppTextSize.Label) },
                            colors = FilterChipDefaults.filterChipColors(
                                labelColor = colors.textPrimary,
                                selectedContainerColor = colors.accentGreen,
                                selectedLabelColor = colors.accentGreen.contrastingContentColor()
                            )
                        )
                    }
                }
            }
            Button(
                onClick = { onSend(event, call) },
                enabled = problem == null,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accentGreen, contentColor = colors.accentGreen.contrastingContentColor()
                ),
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
            ) {
                Text(stringResource(if (editing == null) R.string.common_send else R.string.common_save), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
