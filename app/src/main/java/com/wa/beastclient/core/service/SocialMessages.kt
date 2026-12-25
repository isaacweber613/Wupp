package com.wa.beastclient.core.service

import android.content.Context
import android.widget.Toast
import com.wa.beastclient.R
import com.wa.beastclient.core.i18n.appString
import com.wa.beastclient.data.db.ChatEntity
import com.wa.beastclient.data.db.MessageEntity
import com.wa.beastclient.data.db.PollVoteEntity
import com.wa.beastclient.data.db.WaDao
import com.wa.beastclient.data.db.WaUiDatabase
import com.wa.beastclient.domain.social.ChatEvent
import com.wa.beastclient.domain.social.EventAnswer
import com.wa.beastclient.domain.social.LiveShare
import com.wa.beastclient.domain.social.eventFromJson
import com.wa.beastclient.domain.social.parseLiveShare
import com.wa.beastclient.domain.stealth.StealthMatrixManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** Saving events and live locations. Both live in the message's own card data, like business cards. */
internal object SocialMessages {

    /** An event was changed or cancelled, or a live location moved. */
    suspend fun onCardUpdate(dao: WaDao, json: JSONObject) {
        val msg = dao.getMessage(json.optString("id")) ?: return
        val card = json.optJSONObject("interactive") ?: return
        val body = json.optString("body").ifBlank { msg.body }
        if (msg.msgType == "EVENT" && card.has("event")) {
            dao.updateMessageCard(msg, body, card.toString())
            return
        }
        val next = parseLiveShare(card.toString()) ?: return
        val old = parseLiveShare(msg.interactiveJson) ?: return
        val sameSender = msg.isFromMe == json.optBoolean("isFromMe") && (
            msg.isFromMe || !msg.chatJid.endsWith("@g.us") ||
                listOf(json.optString("senderJid"), json.optString("altSenderJid")).any { user(it) == user(msg.senderJid) }
            )
        if (sameSender && next.isNewerThan(old)) dao.updateMessageCard(msg, body, moved(old, next).toCardJson())
    }

    /**
     * A new live position from someone already sharing moves the card that is there (true: nothing
     * more to save). When it is a new share, the old card ends.
     */
    suspend fun absorbLiveMove(dao: WaDao, msg: MessageEntity): Boolean {
        val next = parseLiveShare(msg.interactiveJson) ?: return false
        val current = dao.latestLiveLocation(msg.chatJid, msg.senderJid, msg.isFromMe) ?: return false
        val old = parseLiveShare(current.interactiveJson) ?: return false
        if (current.id == msg.id) return false
        if (next.isSameShareAs(old)) {
            if (next.isNewerThan(old)) dao.updateMessageCard(current, msg.body, moved(old, next).toCardJson())
            return true
        }
        if (next.started > old.started && !old.ended) dao.updateMessageCard(current, current.body, old.copy(ended = true).toCardJson())
        return false
    }

    /** The first message knows when sharing began and, from the history, when it stops. */
    fun moved(old: LiveShare, next: LiveShare): LiveShare =
        next.copy(started = old.started, until = if (next.until > 0L) next.until else old.until, ended = old.ended || next.ended)

    /** WhatsApp's own list says which community a group is in now, also when it was taken out of one. */
    suspend fun clearOldParents(dao: WaDao, synced: List<ChatEntity>) {
        for (g in synced) {
            if (g.parentGroupJid.isBlank() && dao.getChat(g.jid)?.parentGroupJid?.isNotBlank() == true) dao.setGroupParent(g.jid, "", false)
        }
    }

    private fun user(jid: String) = jid.substringBefore("@").substringBefore(":")

    private fun args(chat: String, id: String, event: ChatEvent, call: String) = mapOf(
        "chat" to chat, "id" to id, "name" to event.name, "description" to event.description,
        "start" to event.start, "end" to event.end, "place" to event.place,
        "address" to event.address, "lat" to event.lat, "lng" to event.lng, "call" to call, "link" to event.link
    )

    /** Sends a new event. [call] is "", "audio" or "video". The same checks as every other message. */
    suspend fun sendEvent(context: Context, chatJid: String, event: ChatEvent, call: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            WaRealtimeService.ensureOnlineForOutbound()
            val dao = WaUiDatabase.getInstance(context).waDao()
            val chat = WaRealtimeService.resolveCanonicalOutboundChatJid(context, dao, chatJid)
            val allowed = StealthMatrixManager.canInitiateOutboundMessage(
                dao = dao,
                chatJid = chat,
                ownJid = WaRealtimeService.bridgeStatus.value.ownJid,
                context = context,
                aliasJids = WaRealtimeService.findKnownAliasesFor(context, chat)
            )
            if (!allowed) error("ERROR_463_GUARD: first message to an unsaved contact")
            val made = Social.call("event.create", args(chat, "", event, call))
            WaRealtimeService.markChatReadBeforeOutboundReplyIfNeeded(dao, chat)
            val saved = eventFromJson(made.getJSONObject("event"))
            dao.upsertIncomingMessageAndRefreshChat(
                message = MessageEntity(
                    id = made.getString("id"),
                    chatJid = chat,
                    senderJid = WaRealtimeService.bridgeStatus.value.ownJid.ifBlank { "me@s.whatsapp.net" },
                    senderName = "You",
                    isFromMe = true,
                    timestamp = System.currentTimeMillis(),
                    body = saved.name,
                    msgType = "EVENT",
                    deliveryStatus = "SENT",
                    interactiveJson = saved.toCardJson()
                ),
                chatNameHint = "",
                isGroup = chat.endsWith("@g.us"),
                incrementUnread = false
            )
            Unit
        }
    }

    suspend fun changeEvent(context: Context, msg: MessageEntity, event: ChatEvent, call: String, cancel: Boolean): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val made = Social.call(if (cancel) "event.cancel" else "event.edit", args(msg.chatJid, msg.id, event, call))
                val saved = eventFromJson(made.getJSONObject("event"))
                WaUiDatabase.getInstance(context).waDao().updateMessageCard(msg, saved.name, saved.toCardJson())
            }
        }

    suspend fun answerEvent(context: Context, eventId: String, answer: EventAnswer): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            Social.call("event.answer", mapOf("id" to eventId, "answer" to answer.name))
            WaUiDatabase.getInstance(context).waDao().applyPollVote(
                PollVoteEntity(
                    pollId = eventId,
                    voter = PollVoteEntity.ME,
                    voterJid = WaRealtimeService.bridgeStatus.value.ownJid,
                    optionsJson = JSONArray(listOf(answer.name)).toString(),
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }
}

/** Sends, changes and answers events from a tap. Finishes even when the chat is closed meanwhile. */
internal object EventActions {
    private val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + Dispatchers.Main)

    private fun run(context: Context, onDone: (Boolean) -> Unit = {}, action: suspend (Context) -> Result<Unit>) {
        val app = context.applicationContext
        scope.launch {
            val result = action(app)
            result.exceptionOrNull()?.let { err ->
                android.util.Log.w("EventActions", "event request failed: ${err.message}")
                val raw = err.message.orEmpty()
                val text = when {
                    err is Social.NotConnected || raw == WaRealtimeService.OFFLINE_OUTBOUND_ERROR -> R.string.group_offline
                    raw.startsWith("ERROR_463_GUARD") -> R.string.poll_error_first_message
                    "key was not received" in raw -> R.string.event_no_key
                    else -> R.string.event_failed
                }
                Toast.makeText(app, appString(text), Toast.LENGTH_SHORT).show()
            }
            onDone(result.isSuccess)
        }
    }

    fun send(context: Context, chatJid: String, event: ChatEvent, call: String) =
        run(context) { SocialMessages.sendEvent(it, chatJid, event, call) }

    fun change(context: Context, msg: MessageEntity, event: ChatEvent, call: String, cancel: Boolean) =
        run(context) { SocialMessages.changeEvent(it, msg, event, call, cancel) }

    fun answer(context: Context, eventId: String, answer: EventAnswer, onDone: (Boolean) -> Unit) =
        run(context, onDone) { SocialMessages.answerEvent(it, eventId, answer) }
}
