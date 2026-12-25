package com.wa.beastclient.core.service

import android.content.Context
import android.content.SharedPreferences
import com.wa.beastclient.data.db.MessageEntity
import com.wa.beastclient.data.db.WaDao
import com.wa.beastclient.domain.accounts.AccountManager
import com.wa.beastclient.domain.contacts.DeviceContactFallbackResolver
import com.wa.beastclient.ui.multiSendGapMs
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class AutoReplyConfig(
    val enabled: Boolean = false,
    val text: String = "",
    /** Also answer people who aren't in the phone's contacts. */
    val includeUnsaved: Boolean = false,
    /** When it was last switched on. */
    val since: Long = 0L
)

/**
 * Answers a one-to-one message by itself while it is switched on. A person gets the text once
 * per switch-on, and not at all once you have written to them yourself. That keeps two
 * automatic accounts from answering each other forever, and keeps the traffic low.
 */
object AutoReply {
    private const val PREFS = "auto_reply"
    private var prefs: SharedPreferences? = null
    private val sending = Mutex()
    private val _config = MutableStateFlow(AutoReplyConfig())
    val config: StateFlow<AutoReplyConfig> = _config.asStateFlow()

    fun init(context: Context) {
        if (prefs == null) reload(context)
    }

    /** Each account has its own text and switch. */
    @Synchronized
    fun reload(context: Context) {
        AccountManager.init(context)
        val p = AccountManager.getScopedPreferences(context, PREFS)
        _config.value = AutoReplyConfig(
            enabled = p.getBoolean("enabled", false),
            text = p.getString("text", null).orEmpty(),
            includeUnsaved = p.getBoolean("include_unsaved", false),
            since = p.getLong("since", 0L)
        )
        prefs = p
    }

    @Synchronized
    fun update(transform: (AutoReplyConfig) -> AutoReplyConfig) {
        val next = transform(_config.value)
        _config.value = next
        prefs?.edit()
            ?.putBoolean("enabled", next.enabled)
            ?.putString("text", next.text)
            ?.putBoolean("include_unsaved", next.includeUnsaved)
            ?.putLong("since", next.since)
            ?.apply()
    }

    fun setEnabled(on: Boolean) = update { it.copy(enabled = on, since = if (on) System.currentTimeMillis() else it.since) }

    /** Whether [msg] is the kind of message that may get an answer; the saved and once-only checks come after. */
    internal fun mayAnswer(c: AutoReplyConfig, msg: MessageEntity): Boolean =
        c.enabled && c.text.isNotBlank() && !msg.isFromMe && msg.timestamp >= c.since &&
            msg.msgType != "CALL" &&
            (msg.chatJid.endsWith("@s.whatsapp.net") || msg.chatJid.endsWith("@lid"))

    suspend fun onIncoming(context: Context, dao: WaDao, msg: MessageEntity) {
        init(context)
        if (!mayAnswer(_config.value, msg)) return
        if (WaRealtimeService.isOwnChat(msg.chatJid)) return
        // One at a time, so two quick messages from the same person can't both get an answer.
        sending.withLock {
            val c = _config.value
            if (!mayAnswer(c, msg)) return
            if (dao.countOwnMessagesSince(msg.chatJid, c.since) > 0) return
            if (!c.includeUnsaved && !DeviceContactFallbackResolver.hasSavedPhonebookContact(context, msg.chatJid)) return
            WaRealtimeService.sendTextMessage(
                context = context,
                chatJid = msg.chatJid,
                text = c.text,
                quoted = null,
                ghostMentionEveryone = false
            )
            // Many people may have written while the phone was offline. Answer them at the pace of
            // sending to several chats, not in one burst.
            delay(multiSendGapMs(Random.Default))
        }
    }
}
