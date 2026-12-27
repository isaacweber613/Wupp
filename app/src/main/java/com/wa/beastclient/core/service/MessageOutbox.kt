package com.wa.beastclient.core.service

import android.content.Context
import android.os.SystemClock
import android.util.Log
import com.wa.beastclient.core.logging.AppLogManager
import com.wa.beastclient.data.db.MessageEntity
import com.wa.beastclient.data.db.OutboxEntity
import com.wa.beastclient.data.db.WaDao
import com.wa.beastclient.data.db.WaUiDatabase
import com.wa.beastclient.data.media.OutboundQualityMode
import com.wa.beastclient.domain.stealth.StealthMatrixManager
import com.wa.bridge.whatsbridge.Whatsbridge
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlin.random.Random

/** Delivery states of a message that hasn't reached WhatsApp yet. */
object OutboxStatus {
    /** Waiting for a connection (clock). */
    const val PENDING = "PENDING"
    /** WhatsApp turned it down several times while connected; waits for Retry. */
    const val FAILED = "FAILED"
}

/** One queued send: everything the bridge call needs, stored as JSON in the outbox row. */
sealed class OutboxSend {
    abstract val chatJid: String
    abstract val kind: String

    data class Text(
        override val chatJid: String,
        val text: String,
        val quotedId: String = "",
        val quotedSender: String = "",
        val quotedBody: String = "",
        val mentionsCsv: String = "",
        val ghostTyping: Boolean = false,
        val linkPreviewJson: String = "",
        /** Forward count, or [Whatsbridge.NOT_FORWARDED]. */
        val forwardingScore: Int = Whatsbridge.NOT_FORWARDED
    ) : OutboxSend() {
        override val kind = KIND_TEXT
    }

    data class Contact(
        override val chatJid: String,
        val displayName: String,
        val vcard: String,
        val quotedId: String = "",
        val quotedSender: String = "",
        val quotedBody: String = "",
        val forwardingScore: Int = Whatsbridge.NOT_FORWARDED
    ) : OutboxSend() {
        override val kind = KIND_CONTACT
    }

    data class Location(
        override val chatJid: String,
        val latitude: Double,
        val longitude: Double,
        val name: String = "",
        val address: String = "",
        val url: String = "",
        val quotedId: String = "",
        val quotedSender: String = "",
        val quotedBody: String = "",
        val forwardingScore: Int = Whatsbridge.NOT_FORWARDED
    ) : OutboxSend() {
        override val kind = KIND_LOCATION
    }

    data class Media(
        override val chatJid: String,
        val filePath: String,
        val mimeType: String,
        val caption: String,
        val wireMode: String,
        val isVoiceNote: Boolean,
        val durationSec: Long,
        val waveformCsv: String,
        val quotedId: String = "",
        val quotedSender: String = "",
        val quotedBody: String = "",
        /** Size and preview for photos and videos (#285); 0 / blank when there are none. */
        val width: Int = 0,
        val height: Int = 0,
        val thumbnailPath: String = "",
        val forwardingScore: Int = Whatsbridge.NOT_FORWARDED,
        /** A forward's source message, whose copy on WhatsApp's servers can be sent again. */
        val reuseMediaFromId: String = "",
        /** Still has to be shrunk or converted; null once it is ready to upload. */
        val prepare: Prepare? = null,
        /** What it was made from. Kept until it is sent: the chat may still be showing it. */
        val originalPath: String = ""
    ) : OutboxSend() {
        override val kind = KIND_MEDIA

        data class Prepare(val quality: OutboundQualityMode, val viewOnce: Boolean)
    }

    fun toJson(): String = JSONObject().apply {
        put("chatJid", chatJid)
        when (val s = this@OutboxSend) {
            is Text -> {
                put("text", s.text)
                putQuote(s.quotedId, s.quotedSender, s.quotedBody)
                put("mentionsCsv", s.mentionsCsv)
                put("ghostTyping", s.ghostTyping)
                put("linkPreviewJson", s.linkPreviewJson)
                put("forwardingScore", s.forwardingScore)
            }
            is Contact -> {
                put("displayName", s.displayName)
                put("vcard", s.vcard)
                putQuote(s.quotedId, s.quotedSender, s.quotedBody)
                put("forwardingScore", s.forwardingScore)
            }
            is Location -> {
                put("latitude", s.latitude)
                put("longitude", s.longitude)
                put("name", s.name)
                put("address", s.address)
                put("url", s.url)
                putQuote(s.quotedId, s.quotedSender, s.quotedBody)
                put("forwardingScore", s.forwardingScore)
            }
            is Media -> {
                put("filePath", s.filePath)
                put("mimeType", s.mimeType)
                put("caption", s.caption)
                put("wireMode", s.wireMode)
                put("isVoiceNote", s.isVoiceNote)
                put("durationSec", s.durationSec)
                put("waveformCsv", s.waveformCsv)
                putQuote(s.quotedId, s.quotedSender, s.quotedBody)
                put("width", s.width)
                put("height", s.height)
                put("thumbnailPath", s.thumbnailPath)
                put("forwardingScore", s.forwardingScore)
                put("reuseMediaFromId", s.reuseMediaFromId)
                put("originalPath", s.originalPath)
                s.prepare?.let {
                    put("prepareQuality", it.quality.name)
                    put("prepareViewOnce", it.viewOnce)
                }
            }
        }
    }.toString()

    companion object {
        const val KIND_TEXT = "TEXT"
        const val KIND_CONTACT = "CONTACT"
        const val KIND_LOCATION = "LOCATION"
        const val KIND_MEDIA = "MEDIA"

        private fun JSONObject.putQuote(id: String, sender: String, body: String) {
            put("quotedId", id)
            put("quotedSender", sender)
            put("quotedBody", body)
        }

        /** Null when the row can't be read back (unknown kind or broken JSON). */
        fun fromJson(kind: String, json: String): OutboxSend? = runCatching {
            val o = JSONObject(json)
            val chat = o.getString("chatJid")
            val qid = o.optString("quotedId")
            val qs = o.optString("quotedSender")
            val qb = o.optString("quotedBody")
            // Rows queued before forwards were marked have no count: they aren't forwards.
            val fwd = o.optInt("forwardingScore", Whatsbridge.NOT_FORWARDED)
            when (kind) {
                KIND_TEXT -> Text(
                    chatJid = chat,
                    text = o.getString("text"),
                    quotedId = qid,
                    quotedSender = qs,
                    quotedBody = qb,
                    mentionsCsv = o.optString("mentionsCsv"),
                    ghostTyping = o.optBoolean("ghostTyping"),
                    linkPreviewJson = o.optString("linkPreviewJson"),
                    forwardingScore = fwd
                )
                KIND_CONTACT -> Contact(chat, o.getString("displayName"), o.getString("vcard"), qid, qs, qb, fwd)
                KIND_LOCATION -> Location(
                    chatJid = chat,
                    latitude = o.getDouble("latitude"),
                    longitude = o.getDouble("longitude"),
                    name = o.optString("name"),
                    address = o.optString("address"),
                    url = o.optString("url"),
                    quotedId = qid,
                    quotedSender = qs,
                    quotedBody = qb,
                    forwardingScore = fwd
                )
                KIND_MEDIA -> Media(
                    chatJid = chat,
                    filePath = o.getString("filePath"),
                    mimeType = o.optString("mimeType"),
                    caption = o.optString("caption"),
                    wireMode = o.optString("wireMode"),
                    isVoiceNote = o.optBoolean("isVoiceNote"),
                    durationSec = o.optLong("durationSec"),
                    waveformCsv = o.optString("waveformCsv"),
                    quotedId = qid,
                    quotedSender = qs,
                    quotedBody = qb,
                    width = o.optInt("width"),
                    height = o.optInt("height"),
                    thumbnailPath = o.optString("thumbnailPath"),
                    forwardingScore = fwd,
                    reuseMediaFromId = o.optString("reuseMediaFromId"),
                    prepare = o.optString("prepareQuality").takeIf { it.isNotBlank() }?.let {
                        Media.Prepare(OutboundQualityMode.valueOf(it), o.optBoolean("prepareViewOnce"))
                    },
                    originalPath = o.optString("originalPath")
                )
                else -> null
            }
        }.getOrNull()
    }
}

/**
 * Messages sent with no connection: shown at once with a clock, kept in the `outbox`
 * table, and sent in order as soon as WhatsApp is connected again, when the clock turns into a
 * tick. Same idea as WhatsApp's own pending messages.
 *
 * Each message gets its WhatsApp id on the phone when it is written, and every try sends under
 * that id, so a try that reached WhatsApp but lost its answer can't give the other person a
 * second copy.
 *
 * A try that fails because the connection dropped doesn't count. One that WhatsApp turns down
 * while connected counts; after [MAX_ATTEMPTS] the message is marked [OutboxStatus.FAILED] and
 * waits for the user to tap Retry.
 */
object MessageOutbox {
    private const val TAG = "MessageOutbox"
    internal const val MAX_ATTEMPTS = 3

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /**
     * Two lanes send side by side, so a long upload to one chat doesn't hold up a text to another.
     * Inside a chat everything still goes out in order: only one lane can hold a chat's lock.
     */
    private val laneLocks = OutboxLane.entries.associateWith { Mutex() }
    private val chatLocks = ConcurrentHashMap<String, Mutex>()
    private fun chatLock(chatJid: String) = chatLocks.getOrPut(chatJid) { Mutex() }

    /** Chats whose last message was turned down, and when to try them again (elapsed time). */
    private val pausedUntil = ConcurrentHashMap<String, Long>()

    /** Photos and videos being shrunk or converted right now, so deleting one can stop it. */
    private val preparing = ConcurrentHashMap<String, Job>()
    private val withdrawing: MutableSet<String> = ConcurrentHashMap.newKeySet()

    /** A WhatsApp-format id made on the phone; works offline. */
    fun newMessageId(): String =
        runCatching { Whatsbridge.generateMessageId() }.getOrNull()?.takeIf { it.isNotBlank() }
            ?: fallbackMessageId()

    /** Same shape as the engine's ids ("3EB0" + 18 hex), for when the native library isn't loaded. */
    internal fun fallbackMessageId(random: Random = Random.Default): String {
        val hex = "0123456789ABCDEF"
        return buildString(22) {
            append("3EB0")
            repeat(18) { append(hex[random.nextInt(16)]) }
        }
    }

    /** Stands in for WhatsApp in the made-up chats of a debug build. */
    internal var pretendToSend: (suspend (OutboxSend) -> Unit)? = null

    /** WhatsApp is connected and the user hasn't paused it with Offline mode. */
    fun canSendNow(): Boolean =
        pretendToSend != null || !StealthMatrixManager.config.value.offlineMode &&
            runCatching { Whatsbridge.isConnected() && Whatsbridge.isLoggedIn() }.getOrDefault(false)

    /**
     * Saves [message] (its id must come from [newMessageId]) with a clock and sends it right
     * away when connected. Returns the message as it stands afterwards, or without [wait] as soon
     * as it is in the chat.
     */
    suspend fun submit(context: Context, message: MessageEntity, send: OutboxSend, wait: Boolean = true): MessageEntity {
        val dao = WaUiDatabase.getInstance(context).waDao()
        val pending = message.copy(deliveryStatus = OutboxStatus.PENDING)
        dao.enqueueOutgoingMessage(
            message = pending,
            row = OutboxEntity(
                messageId = pending.id,
                chatJid = send.chatJid,
                kind = send.kind,
                payloadJson = send.toJson(),
                createdAt = System.currentTimeMillis()
            )
        )
        if (wait) flushDetached(context, laneOf(send.kind, send.toJson())) else kick(context)
        return dao.getMessage(pending.id) ?: pending
    }

    /**
     * Sends on the outbox's own scope and waits for it. Leaving the chat cancels the caller, not
     * the send, so a message that went out is always marked sent.
     */
    private suspend fun flushDetached(context: Context, lane: OutboxLane) {
        val appCtx = context.applicationContext
        scope.launch { runLane(appCtx, lane) }.join()
    }

    /** Sends what's waiting, in the background. Safe to call often. */
    fun kick(context: Context) {
        val appCtx = context.applicationContext
        scope.launch { flush(appCtx) }
    }

    /** Puts a failed message back in the queue and tries it now. */
    suspend fun retry(context: Context, messageId: String) {
        val dao = WaUiDatabase.getInstance(context).waDao()
        val row = dao.getOutboxRow(messageId) ?: return
        dao.updateOutboxAttempt(messageId, attempts = 0, lastError = "")
        dao.markUnsent(row.messageId, OutboxStatus.PENDING)
        pausedUntil.remove(row.chatJid)
        flushDetached(context, laneOf(row.kind, row.payloadJson))
    }

    /** True when [messageId] hasn't gone out yet (so there is nothing to revoke or edit remotely). */
    suspend fun isQueued(context: Context, messageId: String): Boolean =
        WaUiDatabase.getInstance(context).waDao().getOutboxRow(messageId) != null

    /** Removes a message that hasn't gone out yet, from the queue and from the chat. */
    suspend fun withdraw(context: Context, messageId: String): Boolean {
        val dao = WaUiDatabase.getInstance(context).waDao()
        val chatJid = dao.getOutboxRow(messageId)?.chatJid ?: return false
        withdrawing += messageId
        try {
            preparing[messageId]?.cancel()
            return chatLock(chatJid).withLock {
                val row = dao.getOutboxRow(messageId) ?: return@withLock false
                dao.deleteOutboxRow(messageId)
                cleanUp(dao, row)
                dao.deleteMessageById(messageId)
                true
            }
        } finally {
            withdrawing -= messageId
            kick(context)
        }
    }

    /** Changes the text of a message that hasn't gone out yet. False if it already went out. */
    suspend fun editQueuedText(context: Context, messageId: String, newText: String): Boolean {
        val dao = WaUiDatabase.getInstance(context).waDao()
        val chatJid = dao.getOutboxRow(messageId)?.chatJid ?: return false
        val changed = chatLock(chatJid).withLock {
            val row = dao.getOutboxRow(messageId) ?: return@withLock false
            val send = OutboxSend.fromJson(row.kind, row.payloadJson) as? OutboxSend.Text
                ?: return@withLock false
            val msg = dao.getMessage(messageId) ?: return@withLock false
            dao.updateOutboxPayload(messageId, send.copy(text = newText).toJson())
            // Not "edited": the other person will only ever see this text.
            dao.upsertMessage(msg.copy(body = newText))
            true
        }
        // A lane may have passed this chat by while it was locked.
        kick(context)
        return changed
    }

    suspend fun flush(context: Context) = coroutineScope {
        OutboxLane.entries.forEach { lane -> launch { runLane(context, lane) } }
    }

    private suspend fun runLane(context: Context, lane: OutboxLane) {
        if (!canSendNow()) return
        val dao = WaUiDatabase.getInstance(context).waDao()
        laneLocks.getValue(lane).withLock {
            val passed = HashSet<String>()
            val busyChats = HashSet<String>()
            var sentThisRound = 0
            while (canSendNow()) {
                val now = SystemClock.elapsedRealtime()
                val paused = pausedUntil.filterValues { it > now }.keys
                val rows = dao.getOutbox()
                // Marked not sent, or being deleted: like WhatsApp, these don't hold back the next ones.
                val row = nextInLane(rows, lane, busyChats + paused, passed + withdrawing + dao.getFailedOutboxIds()) ?: break
                val lock = chatLock(row.chatJid)
                // The other lane is sending to this chat, and starts this one again when it is done.
                if (!lock.tryLock()) {
                    busyChats += row.chatJid
                    continue
                }
                val step = try {
                    sendRow(context, dao, row, apart = sentThisRound > 0)
                } finally {
                    lock.unlock()
                }
                when (step) {
                    LaneStep.SENT -> sentThisRound++
                    LaneStep.PASSED -> passed += row.messageId
                    LaneStep.GONE -> Unit
                    LaneStep.PAUSED -> Unit
                    LaneStep.CONNECTION_LOST -> return@withLock
                }
                // What comes next in this chat may be the other lane's. Read again: more may have been
                // written while this one went out.
                if (dao.getOutbox().any { it.chatJid == row.chatJid && laneOf(it.kind, it.payloadJson) != lane }) {
                    scope.launch { runLane(context, lane.other) }
                }
            }
        }
    }

    private enum class LaneStep { SENT, GONE, PASSED, PAUSED, CONNECTION_LOST }

    /** Sends one message; the caller holds its chat's lock. */
    private suspend fun sendRow(context: Context, dao: WaDao, listed: OutboxEntity, apart: Boolean): LaneStep {
        // Read again: it may have been deleted, edited or sent since the list was made.
        val row = dao.getOutboxRow(listed.messageId) ?: return LaneStep.GONE
        when (resolveQueuedRowAction(dao.getMessage(row.messageId)?.deliveryStatus)) {
            QueuedRowAction.DROP -> {
                dao.deleteOutboxRow(row.messageId)
                cleanUp(dao, row)
                return LaneStep.GONE
            }
            QueuedRowAction.WAIT_FOR_RETRY -> return LaneStep.PASSED
            QueuedRowAction.SEND -> Unit
        }
        val send = OutboxSend.fromJson(row.kind, row.payloadJson)
        if (send == null) {
            Log.w(TAG, "unreadable outbox row ${row.messageId} (${row.kind}); marking not sent")
            dao.updateOutboxAttempt(row.messageId, MAX_ATTEMPTS, "unreadable")
            dao.markUnsent(row.messageId, OutboxStatus.FAILED)
            return LaneStep.PASSED
        }
        var ready: OutboxSend = send
        val error = runCatching {
            if (send is OutboxSend.Media && send.prepare != null) ready = prepare(context, dao, row.messageId, send)
            // A backlog goes out a little apart rather than in one burst.
            if (apart) delay(backlogGapMs(Random.Default))
            // Deleted while it was being prepared.
            if (dao.getOutboxRow(row.messageId) == null) throw kotlin.coroutines.cancellation.CancellationException("deleted")
            sendAndConfirm(context, dao, row.messageId, ready)
        }.exceptionOrNull()
        val deleted = dao.getOutboxRow(row.messageId) == null
        if (error == null || deleted) {
            if (error == null && deleted) takeBack(row.messageId, send.chatJid) else if (error == null) dao.markOutboxSent(row.messageId)
            // Getting it ready changed the files.
            cleanUp(dao, row.copy(payloadJson = ready.toJson()))
            return if (deleted) LaneStep.GONE else LaneStep.SENT
        }
        if (row.messageId in withdrawing) return LaneStep.PASSED
        return when (val outcome = classifySendFailure(row.attempts, canSendNow(), error)) {
            is SendFailure.ConnectionLost -> {
                Log.i(TAG, "connection dropped while sending ${row.messageId}; will resend under the same id")
                LaneStep.CONNECTION_LOST
            }
            is SendFailure.Rejected -> {
                val reason = error.message.orEmpty().take(300)
                dao.updateOutboxAttempt(row.messageId, outcome.attempts, reason)
                if (outcome.giveUp) {
                    AppLogManager.log("WARN", TAG, "message ${row.messageId} not sent after ${outcome.attempts} tries: $reason")
                    dao.markUnsent(row.messageId, OutboxStatus.FAILED)
                }
                pause(context.applicationContext, row.chatJid, retryDelayMs(outcome.attempts))
                LaneStep.PAUSED
            }
        }
    }

    /** Deleted while it was going out: an upload can't be stopped, so delete it for the others as well. */
    private fun takeBack(messageId: String, chatJid: String) {
        if (pretendToSend != null) {
            Log.i("DemoSend", "taken back $chatJid")
            return
        }
        runCatching { Whatsbridge.revokeMessage(chatJid, messageId) }
            .onFailure { AppLogManager.log("WARN", TAG, "deleted while sending, could not take back $messageId: ${it.message}") }
    }

    /** A message was deleted: don't finish shrinking or converting its file. */
    fun stopPreparing(messageId: String) {
        preparing[messageId]?.cancel()
    }

    /** Shrinks or converts the file. Runs as its own job, so deleting the message can stop it. */
    private suspend fun prepare(context: Context, dao: WaDao, messageId: String, send: OutboxSend.Media): OutboxSend.Media =
        coroutineScope {
            val job = async { WaRealtimeService.finishOutboundMedia(context, dao, messageId, send) }
            preparing[messageId] = job
            try {
                job.await()
            } finally {
                preparing.remove(messageId)
            }
        }

    /** Later messages in the chat wait too, so the other person never gets them out of order. */
    private fun pause(context: Context, chatJid: String, waitMs: Long) {
        pausedUntil[chatJid] = SystemClock.elapsedRealtime() + waitMs
        scope.launch {
            delay(waitMs)
            flush(context)
        }
    }

    /** The server's answers we're waiting for, by message id: null = accepted, else its error code. */
    private val serverAnswers = java.util.concurrent.ConcurrentHashMap<String, CompletableDeferred<String?>>()

    /** The engine itself waits this long for the same answer. */
    private const val SERVER_ANSWER_MS = 30_000L

    /** WhatsApp's server accepted ([error] blank) or refused a message. Called straight from the engine. */
    fun onServerAnswer(messageId: String, error: String) {
        val code = error.ifBlank { null }
        synchronized(earlyAnswers) {
            val waiting = serverAnswers.remove(messageId)
            if (waiting != null) waiting.complete(code) else if (sendsWithoutId > 0) earlyAnswers[messageId] = code
        }
    }

    /** Answers that came while a send was still handing back its id. Empty when no such send runs. */
    private val earlyAnswers = HashMap<String, String?>()
    private var sendsWithoutId = 0

    /**
     * For something whose id is only known once [send] returns it. Runs [sent], then waits for the
     * server's answer: its error code, or null when accepted or silent. An answer that is faster
     * than [send] itself counts too.
     */
    suspend fun sendForRefusal(send: suspend () -> String, sent: suspend () -> Unit): String? {
        val answer = CompletableDeferred<String?>()
        synchronized(earlyAnswers) { sendsWithoutId++ }
        val id = try {
            send().also { id ->
                synchronized(earlyAnswers) {
                    if (id in earlyAnswers) answer.complete(earlyAnswers.remove(id)) else serverAnswers[id] = answer
                }
            }
        } finally {
            synchronized(earlyAnswers) { if (--sendsWithoutId == 0) earlyAnswers.clear() }
        }
        return try {
            sent()
            withTimeoutOrNull(SERVER_ANSWER_MS) { answer.await() }
        } finally {
            serverAnswers.remove(id)
        }
    }

    /**
     * Sends and waits until WhatsApp's server has it, so the tick means what it says. The engine
     * reports success as soon as the message leaves the phone, also when the server refuses it.
     */
    private suspend fun sendAndConfirm(context: Context, dao: WaDao, messageId: String, send: OutboxSend) {
        pretendToSend?.let { return it(send) }
        if (send.chatJid.endsWith("@newsletter")) return sendNow(context, dao, messageId, send)
        val answer = CompletableDeferred<String?>()
        serverAnswers[messageId] = answer
        try {
            sendNow(context, dao, messageId, send)
            // Look at the connection while waiting: when it drops, no answer is coming.
            val deadline = SystemClock.elapsedRealtime() + SERVER_ANSWER_MS
            while (!answer.isCompleted && SystemClock.elapsedRealtime() < deadline) {
                if (withTimeoutOrNull(1_000L) { answer.join() } == null) {
                    check(canSendNow()) { "connection lost before WhatsApp confirmed it" }
                }
            }
            if (answer.isCompleted) {
                answer.await()?.let { throw RefusedByServer(it) }
            } else {
                AppLogManager.log("WARN", TAG, "no answer from WhatsApp for $messageId; counting it as sent")
            }
        } finally {
            serverAnswers.remove(messageId)
        }
    }

    /** The bridge call for one queued message, under its own id. Throws when it didn't go out. */
    private suspend fun sendNow(context: Context, dao: WaDao, messageId: String, send: OutboxSend) {
        WaRealtimeService.markChatReadBeforeOutboundReplyIfNeeded(dao, send.chatJid)
        val sentId = when (send) {
            is OutboxSend.Text -> Whatsbridge.sendTextMessage(
                send.chatJid,
                send.text,
                send.quotedId,
                send.quotedSender,
                send.quotedBody,
                send.mentionsCsv,
                send.ghostTyping,
                send.linkPreviewJson,
                messageId,
                send.forwardingScore
            )
            is OutboxSend.Contact -> Whatsbridge.sendContactMessage(
                send.chatJid,
                send.displayName,
                send.vcard,
                send.quotedId,
                send.quotedSender,
                send.quotedBody,
                messageId,
                send.forwardingScore
            )
            is OutboxSend.Location -> Whatsbridge.sendLocationMessage(
                send.chatJid,
                send.latitude,
                send.longitude,
                send.name,
                send.address,
                send.url,
                send.quotedId,
                send.quotedSender,
                send.quotedBody,
                messageId,
                send.forwardingScore
            )
            is OutboxSend.Media -> {
                check(File(send.filePath).let { it.exists() && it.length() > 0L }) {
                    "media file is gone: ${send.filePath}"
                }
                if (send.width > 0 || send.thumbnailPath.isNotBlank()) {
                    // Used once, by the send right after it.
                    runCatching {
                        Whatsbridge.setOutboundMediaMeta(send.filePath, send.width, send.height, send.thumbnailPath)
                    }
                }
                Whatsbridge.sendMediaMessage(
                    send.chatJid,
                    send.filePath,
                    send.mimeType,
                    send.caption,
                    send.wireMode,
                    send.isVoiceNote,
                    send.durationSec,
                    send.waveformCsv,
                    send.quotedId,
                    send.quotedSender,
                    send.quotedBody,
                    messageId,
                    send.forwardingScore,
                    send.reuseMediaFromId
                )
            }
        }
        check(sentId.isNotBlank()) { "send returned no id" }
        if (sentId != messageId) {
            // Can't happen with a bridge that honours the id; keep the bubble's id either way.
            Log.w(TAG, "bridge sent $messageId as $sentId")
        }
    }

    private suspend fun cleanUp(dao: WaDao, row: OutboxEntity) {
        if (row.kind != OutboxSend.KIND_MEDIA) return
        val media = OutboxSend.fromJson(row.kind, row.payloadJson) as? OutboxSend.Media ?: return
        if (media.thumbnailPath.isNotBlank()) runCatching { File(media.thumbnailPath).delete() }
        // Forwarded while it was still waiting: the forward uses the same file.
        if (media.originalPath.isNotBlank() && dao.countMessagesUsingFile(media.originalPath) == 0) {
            runCatching { File(media.originalPath).delete() }
        }
    }
}

internal enum class OutboxLane {
    QUICK, MEDIA;

    val other: OutboxLane get() = if (this == QUICK) MEDIA else QUICK
}

/** Photos, videos and files can take long. A voice note is small, so it goes with the texts. */
internal fun laneOf(kind: String, payloadJson: String): OutboxLane =
    if (kind == OutboxSend.KIND_MEDIA && "\"isVoiceNote\":true" !in payloadJson) OutboxLane.MEDIA else OutboxLane.QUICK

/** The oldest message that is first in its chat and belongs to [lane]. [rows] are oldest first. */
internal fun nextInLane(rows: List<OutboxEntity>, lane: OutboxLane, closedChats: Set<String>, passed: Set<String>): OutboxEntity? {
    val seen = HashSet<String>()
    return rows.firstOrNull { row ->
        row.messageId !in passed && row.chatJid !in closedChats && seen.add(row.chatJid) && laneOf(row.kind, row.payloadJson) == lane
    }
}

/** The file can't be made ready, and trying again won't help. */
internal class CannotPrepare(message: String) : Exception(message)

internal enum class QueuedRowAction { SEND, DROP, WAIT_FOR_RETRY }

/** What to do with an outbox row, given its message's delivery status (null = message deleted). */
internal fun resolveQueuedRowAction(deliveryStatus: String?): QueuedRowAction = when {
    deliveryStatus == null -> QueuedRowAction.DROP
    // A receipt or a history sync already shows it reached WhatsApp.
    WaDao.deliveryRank(deliveryStatus) >= 1 -> QueuedRowAction.DROP
    deliveryStatus == OutboxStatus.FAILED -> QueuedRowAction.WAIT_FOR_RETRY
    else -> QueuedRowAction.SEND
}

internal sealed class SendFailure {
    /** The connection went away mid-send. Doesn't count as a try. */
    data object ConnectionLost : SendFailure()
    /** WhatsApp (or the bridge) said no while connected. */
    data class Rejected(val attempts: Int, val giveUp: Boolean) : SendFailure()
}

/** WhatsApp's server answered that it won't deliver the message. */
internal class RefusedByServer(val code: String) : Exception("WhatsApp refused it (code $code)")

/** 463: this account may not start chats with new people right now. Trying again only makes it worse. */
private const val CODE_NO_NEW_CHATS = "463"

internal fun classifySendFailure(previousAttempts: Int, stillConnected: Boolean, error: Throwable? = null): SendFailure {
    if (error is CannotPrepare || (error is RefusedByServer && error.code == CODE_NO_NEW_CHATS)) {
        return SendFailure.Rejected(previousAttempts + 1, giveUp = true)
    }
    if (!stillConnected) return SendFailure.ConnectionLost
    val attempts = previousAttempts + 1
    return SendFailure.Rejected(attempts, giveUp = attempts >= MessageOutbox.MAX_ATTEMPTS)
}

/** Wait before trying a turned-down message again: 5 s, then 15 s. */
internal fun retryDelayMs(attempts: Int): Long = if (attempts <= 1) 5_000L else 15_000L

/** Gap between messages when a backlog goes out, so it isn't one burst. */
internal fun backlogGapMs(random: Random): Long = 400L + random.nextLong(500L)
