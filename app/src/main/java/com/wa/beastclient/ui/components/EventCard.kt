package com.wa.beastclient.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.CalendarContract
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wa.beastclient.R
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wa.beastclient.core.service.EventActions
import com.wa.beastclient.data.db.MessageEntity
import com.wa.beastclient.data.db.PollVoteEntity
import com.wa.beastclient.data.db.WaUiDatabase
import com.wa.beastclient.domain.social.ChatEvent
import com.wa.beastclient.domain.social.EventAnswer
import com.wa.beastclient.domain.social.parseChatEvent
import com.wa.beastclient.domain.social.tallyAnswers
import com.wa.beastclient.ui.icons.Icon
import com.wa.beastclient.ui.screens.ContactAvatar
import com.wa.beastclient.ui.theme.LocalWaColors
import com.wa.beastclient.ui.theme.LocalWuppUse24Hour
import com.wa.beastclient.ui.theme.WuppRadius
import com.wa.beastclient.ui.theme.WuppTextSize
import com.wa.beastclient.ui.theme.contrastingContentColor
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private fun clock(ms: Long, zone: ZoneId, locale: Locale, use24Hour: Boolean): String =
    DateTimeFormatter.ofPattern(if (use24Hour) "HH:mm" else "h:mm a", locale).format(Instant.ofEpochMilli(ms).atZone(zone))

/** "Fri, Jan 9, 7:00 PM – 9:00 PM". The end's date shows only when it is another day. */
internal fun eventTimeText(
    start: Long,
    end: Long,
    use24Hour: Boolean,
    zone: ZoneId = ZoneId.systemDefault(),
    locale: Locale = Locale.getDefault()
): String {
    if (start <= 0L) return ""
    fun day(ms: Long) = Instant.ofEpochMilli(ms).atZone(zone).toLocalDate()
    fun full(ms: Long): String {
        val pattern = android.text.format.DateFormat.getBestDateTimePattern(locale, "EEEMMMd") ?: "EEE, MMM d"
        return DateTimeFormatter.ofPattern(pattern, locale).format(day(ms)) + ", " + clock(ms, zone, locale, use24Hour)
    }
    return when {
        end <= start -> full(start)
        day(start) == day(end) -> full(start) + " – " + clock(end, zone, locale, use24Hour)
        else -> full(start) + " – " + full(end)
    }
}

private val ANSWER_LABELS = mapOf(
    EventAnswer.GOING to R.string.event_going,
    EventAnswer.MAYBE to R.string.event_maybe,
    EventAnswer.NOT_GOING to R.string.event_not_going
)

@Composable
private fun EventLine(icon: ImageVector, text: String, color: Color, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.Top) {
        Icon(icon, null, tint = color, modifier = Modifier.padding(top = 1.dp).size(17.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, color = color, fontSize = WuppTextSize.BodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

/** An event in a chat: what, when and where, your answer, and who is coming. A tap opens it. */
@Composable
internal fun EventCard(
    event: ChatEvent,
    votes: List<PollVoteEntity>,
    isMine: Boolean,
    canAnswer: Boolean,
    personName: (PollVoteEntity) -> String,
    onAnswer: (EventAnswer) -> Unit,
    onEdit: () -> Unit,
    onCancel: () -> Unit,
    onLongClick: () -> Unit
) {
    val colors = LocalWaColors.current
    val answers = remember(votes) { tallyAnswers(votes) }
    val over = event.isOver(System.currentTimeMillis())
    var open by remember { mutableStateOf(false) }

    Column(
        Modifier
            .widthIn(min = 250.dp, max = 300.dp)
            .clip(RoundedCornerShape(WuppRadius.Medium))
            .combinedClickable(onClick = { open = true }, onLongClick = onLongClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(colors.accentGreen.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (event.canceled) Icons.Rounded.EventBusy else Icons.Rounded.CalendarMonth, null,
                    tint = if (event.canceled) colors.antiDeleteRed else colors.accentGreen, modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    event.name.ifBlank { stringResource(R.string.event_label) },
                    color = colors.textPrimary,
                    fontSize = WuppTextSize.BodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    textDecoration = if (event.canceled) TextDecoration.LineThrough else null,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                if (event.canceled || over) Text(
                    stringResource(if (event.canceled) R.string.event_canceled else R.string.event_ended),
                    color = if (event.canceled) colors.antiDeleteRed else colors.textSecondary,
                    fontSize = WuppTextSize.Label
                )
            }
        }
        if (event.start > 0L) EventLine(Icons.Rounded.Schedule, eventTimeText(event.start, event.end, LocalWuppUse24Hour.current), colors.textSecondary)
        val place = event.place.ifBlank { event.address }
        if (place.isNotBlank()) EventLine(Icons.Rounded.LocationOn, place, colors.textSecondary)
        if (event.link.isNotBlank()) EventLine(
            if (event.isVideoCall) Icons.Rounded.Videocam else Icons.Rounded.Call,
            stringResource(if (event.isVideoCall) R.string.event_video_call else R.string.event_voice_call),
            colors.textSecondary
        )

        if (canAnswer && !event.canceled && !over) AnswerButtons(answers.mine, onAnswer)

        HorizontalDivider(color = colors.textSecondary.copy(alpha = 0.18f))
        Text(
            if (votes.isEmpty()) stringResource(R.string.event_no_answers)
            else stringResource(R.string.event_counts, answers.count(EventAnswer.GOING), answers.count(EventAnswer.MAYBE)),
            color = colors.accentGreen,
            fontSize = WuppTextSize.BodySmall,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)
        )
    }

    if (open) EventSheet(event, votes, isMine && !event.canceled && !over, personName, onEdit, onCancel) { open = false }
}

@Composable
private fun AnswerButtons(mine: EventAnswer?, onAnswer: (EventAnswer) -> Unit) {
    val colors = LocalWaColors.current
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        EventAnswer.entries.forEach { answer ->
            val picked = answer == mine
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = 36.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (picked) colors.accentGreen else colors.textSecondary.copy(alpha = 0.14f))
                    .clickable(role = Role.RadioButton) { if (!picked) onAnswer(answer) }
                    .semantics { selected = picked }
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    stringResource(ANSWER_LABELS.getValue(answer)),
                    color = if (picked) colors.accentGreen.contrastingContentColor() else colors.textPrimary,
                    fontSize = WuppTextSize.Label,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    maxLines = 2
                )
            }
        }
    }
}

/** Everything about the event, and who answered what. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EventSheet(
    event: ChatEvent,
    votes: List<PollVoteEntity>,
    canChange: Boolean,
    personName: (PollVoteEntity) -> String,
    onEdit: () -> Unit,
    onCancel: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalWaColors.current
    val context = LocalContext.current
    val answers = remember(votes) { tallyAnswers(votes) }
    var askCancel by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.elevatedBar
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 16.dp)
        ) {
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(event.name, color = colors.textPrimary, fontSize = WuppTextSize.Headline, fontWeight = FontWeight.SemiBold)
                if (event.start > 0L) EventLine(
                    Icons.Rounded.Schedule, eventTimeText(event.start, event.end, LocalWuppUse24Hour.current), colors.textPrimary
                )
                val place = listOf(event.place, event.address).filter { it.isNotBlank() }.distinct().joinToString(", ")
                if (place.isNotBlank()) EventLine(
                    Icons.Rounded.LocationOn, place, colors.accentGreen,
                    Modifier.fillMaxWidth().clickable { openPlace(context, event, place) }.padding(vertical = 4.dp)
                )
                if (event.description.isNotBlank()) Text(event.description, color = colors.textPrimary, fontSize = WuppTextSize.Body)
            }
            Spacer(Modifier.height(8.dp))
            if (!event.canceled) {
                if (event.link.isNotBlank()) SheetAction(
                    if (event.isVideoCall) Icons.Rounded.Videocam else Icons.Rounded.Call, stringResource(R.string.event_join_call)
                ) { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(event.link))) } }
                if (event.start > 0L) SheetAction(Icons.Rounded.CalendarMonth, stringResource(R.string.event_add_to_calendar)) {
                    addToCalendar(context, event, place = event.place.ifBlank { event.address })
                }
            }
            if (canChange) {
                SheetAction(Icons.Rounded.Edit, stringResource(R.string.event_edit)) { onDismiss(); onEdit() }
                SheetAction(Icons.Rounded.EventBusy, stringResource(R.string.event_cancel), colors.antiDeleteRed) { askCancel = true }
            }
            EventAnswer.entries.forEach { answer ->
                val people = answers.people[answer].orEmpty()
                if (people.isNotEmpty()) {
                    Text(
                        stringResource(R.string.event_answer_count, stringResource(ANSWER_LABELS.getValue(answer)), answers.count(answer)),
                        color = colors.textSecondary,
                        fontSize = WuppTextSize.BodySmall,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 4.dp)
                    )
                    people.forEach { vote ->
                        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            ContactAvatar(jid = vote.voterJid, avatarPath = null, isGroup = false, size = 36.dp)
                            Spacer(Modifier.width(12.dp))
                            Text(personName(vote), color = colors.textPrimary, fontSize = WuppTextSize.Body, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }

    if (askCancel) AlertDialog(
        onDismissRequest = { askCancel = false },
        containerColor = colors.elevatedBar,
        title = { Text(stringResource(R.string.event_cancel_question), color = colors.textPrimary) },
        text = { Text(stringResource(R.string.event_cancel_note), color = colors.textSecondary) },
        confirmButton = {
            TextButton(onClick = { askCancel = false; onDismiss(); onCancel() }) {
                Text(stringResource(R.string.event_cancel), color = colors.antiDeleteRed)
            }
        },
        dismissButton = { TextButton(onClick = { askCancel = false }) { Text(stringResource(R.string.common_close), color = colors.textSecondary) } }
    )
}

@Composable
private fun SheetAction(icon: ImageVector, label: String, tint: Color = LocalWaColors.current.textPrimary, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).padding(horizontal = 20.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(18.dp))
        Text(label, color = tint, fontSize = WuppTextSize.BodyLarge)
    }
}

private fun openPlace(context: Context, event: ChatEvent, place: String) {
    if (event.lat != 0.0 || event.lng != 0.0) {
        openLocationInMaps(context, ParsedLocationPayload(event.lat, event.lng, event.place, event.address))
    } else {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode(place)))) }
    }
}

private fun addToCalendar(context: Context, event: ChatEvent, place: String) {
    val intent = Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI)
        .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, event.start)
        .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, if (event.end > event.start) event.end else event.start + 3_600_000L)
        .putExtra(CalendarContract.Events.TITLE, event.name)
        .putExtra(CalendarContract.Events.DESCRIPTION, event.description)
        .putExtra(CalendarContract.Events.EVENT_LOCATION, place)
    runCatching { context.startActivity(intent) }
}

/** The event of a chat message, with its answers from the database and its own edit form. */
@Composable
internal fun EventMessage(
    msg: MessageEntity,
    canAnswer: Boolean,
    isSelectionMode: Boolean,
    personName: (PollVoteEntity) -> String,
    onToggleSelect: () -> Unit,
    onLongClick: () -> Unit
) {
    val context = LocalContext.current
    val dao = remember { WaUiDatabase.getInstance(context).waDao() }
    val votes by remember(msg.id) { dao.observePollVotes(msg.id) }.collectAsStateWithLifecycle(initialValue = emptyList())
    val event = remember(msg.interactiveJson, msg.body) { parseChatEvent(msg.interactiveJson) ?: ChatEvent(msg.body) }
    var editing by remember { mutableStateOf(false) }
    // Your tap shows at once, until the answer is saved or could not be sent.
    var pending by remember(msg.id) { mutableStateOf<EventAnswer?>(null) }
    val shown = remember(votes, pending) {
        pending?.let { mine ->
            votes.filter { it.voter != PollVoteEntity.ME } +
                PollVoteEntity(msg.id, PollVoteEntity.ME, "", "[\"${mine.name}\"]", System.currentTimeMillis())
        } ?: votes
    }
    Box {
        EventCard(
            event = event,
            votes = shown,
            isMine = msg.isFromMe,
            canAnswer = canAnswer,
            personName = personName,
            onAnswer = { answer ->
                if (pending == null) {
                    pending = answer
                    EventActions.answer(context, msg.id, answer) { pending = null }
                }
            },
            onEdit = { editing = true },
            onCancel = { EventActions.change(context, msg, event, "", cancel = true) },
            onLongClick = onLongClick
        )
        if (isSelectionMode) Box(
            Modifier.matchParentSize().combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onToggleSelect,
                onLongClick = onLongClick
            )
        )
    }
    if (editing) EventFormSheet(
        editing = event,
        onSend = { changed, call ->
            editing = false
            EventActions.change(context, msg, changed, call, cancel = false)
        },
        onDismiss = { editing = false }
    )
}
