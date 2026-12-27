package com.wa.beastclient.domain.scheduling

import com.wa.beastclient.R

import com.wa.beastclient.core.i18n.appString

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import android.util.Log
import com.wa.beastclient.core.service.WaRealtimeService
import com.wa.beastclient.domain.accounts.AccountManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Manages scheduled and recurring outbound messages with persistence,
 * exact/inexact OS alarm scheduling, and background dispatch.
 */
object ScheduledMessageManager {
    private const val TAG = "ScheduledMsgMgr"
    private const val PREFS_BASE = "wupp_scheduled_messages"
    private const val KEY_MESSAGES_JSON = "scheduled_messages_json"
    private const val ALARM_REQUEST_CODE = 88301

    private val _messages = MutableStateFlow<List<ScheduledMessage>>(emptyList())
    val messages: StateFlow<List<ScheduledMessage>> = _messages.asStateFlow()

    @Volatile
    private var initialized = false

    private lateinit var prefs: SharedPreferences

    fun init(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            reloadLocked(context)
            initialized = true
        }
    }

    fun reloadForActiveAccount(context: Context) {
        synchronized(this) {
            reloadLocked(context)
            initialized = true
        }
    }

    private fun reloadLocked(context: Context) {
        AccountManager.init(context)
        prefs = AccountManager.getScopedPreferences(context, PREFS_BASE)
        val raw = prefs.getString(KEY_MESSAGES_JSON, null)
        _messages.value = decodeMessagesJson(raw)
    }

    fun scheduleMessage(context: Context, item: ScheduledMessage) {
        init(context)
        synchronized(this) {
            val current = _messages.value.toMutableList()
            current.removeAll { it.id == item.id }
            current.add(0, item)
            _messages.value = current
            persistLocked()
        }
        scheduleNextAlarm(context)
    }

    fun updateScheduledMessage(context: Context, item: ScheduledMessage) {
        init(context)
        synchronized(this) {
            val current = _messages.value.toMutableList()
            val index = current.indexOfFirst { it.id == item.id }
            if (index != -1) {
                takeBack(context, current[index])
                current[index] = item.copy(attempts = 0, retryAtMs = 0L, messageId = "")
                _messages.value = current
                persistLocked()
            }
        }
        scheduleNextAlarm(context)
    }

    fun pauseScheduledMessage(context: Context, id: String) {
        init(context)
        synchronized(this) {
            val current = _messages.value.map {
                if (it.id == id) {
                    takeBack(context, it)
                    it.copy(status = ScheduledStatus.PAUSED, attempts = 0, retryAtMs = 0L, messageId = "")
                } else {
                    it
                }
            }
            _messages.value = current
            persistLocked()
        }
        scheduleNextAlarm(context)
    }

    fun resumeScheduledMessage(context: Context, id: String) {
        init(context)
        val now = System.currentTimeMillis()
        synchronized(this) {
            val current = _messages.value.map {
                if (it.id == id) {
                    val nextEpoch = if (it.scheduledEpochMs <= now) {
                        computeNextTriggerEpoch(it.scheduledEpochMs, it.repeatType, it.customDaysOfWeek, now) ?: (now + 60_000L)
                    } else {
                        it.scheduledEpochMs
                    }
                    it.copy(
                        status = ScheduledStatus.PENDING,
                        scheduledEpochMs = nextEpoch,
                        failureReason = null,
                        attempts = 0,
                        retryAtMs = 0L
                    )
                } else {
                    it
                }
            }
            _messages.value = current
            persistLocked()
        }
        scheduleNextAlarm(context)
    }

    fun deleteScheduledMessage(context: Context, id: String) {
        init(context)
        synchronized(this) {
            _messages.value.firstOrNull { it.id == id }?.let { takeBack(context, it) }
            val current = _messages.value.filterNot { it.id == id }
            _messages.value = current
            persistLocked()
        }
        scheduleNextAlarm(context)
    }

    /** Paused, changed or deleted while its message waits in the chat: that copy must not go out. */
    private fun takeBack(context: Context, item: ScheduledMessage) {
        if (item.messageId.isBlank() || item.status == ScheduledStatus.SENT) return
        val appCtx = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            com.wa.beastclient.core.service.MessageOutbox.withdraw(appCtx, item.messageId)
        }
    }

    fun retryScheduledMessage(context: Context, id: String) {
        init(context)
        synchronized(this) {
            val now = System.currentTimeMillis()
            val current = _messages.value.map {
                if (it.id == id) {
                    it.copy(
                        status = ScheduledStatus.PENDING,
                        retryAtMs = now + 2_000L,
                        attempts = 0,
                        failureReason = null
                    )
                } else {
                    it
                }
            }
            _messages.value = current
            persistLocked()
        }
        scheduleNextAlarm(context)
    }

    /**
     * Inspects all pending messages and dispatches any whose scheduled time has arrived.
     * Returns the count of messages processed.
     */
    suspend fun processDueMessages(context: Context): Int = processing.withLock { processDueLocked(context) }

    /** The alarm and the watchdog can fire together; the second one then finds nothing left to send. */
    private val processing = Mutex()

    private suspend fun processDueLocked(context: Context): Int = withContext(Dispatchers.IO) {
        init(context)
        val now = System.currentTimeMillis()
        val dueList: List<ScheduledMessage>
        synchronized(ScheduledMessageManager) {
            dueList = _messages.value.filter {
                it.status == ScheduledStatus.PENDING && it.dueAtMs <= now
            }
        }
        if (dueList.isEmpty()) return@withContext 0

        Log.i(TAG, "Processing ${dueList.size} due scheduled message(s)")

        // Wait briefly (up to 4s) if companion socket is establishing after alarm wakeup
        var waitLoops = 0
        while (!runCatching { com.wa.bridge.whatsbridge.Whatsbridge.isLoggedIn() }.getOrDefault(false) && waitLoops < 8) {
            kotlinx.coroutines.delay(500L)
            waitLoops++
        }

        var processedCount = 0

        for ((index, item) in dueList.withIndex()) {
            if (index > 0) {
                // Pace outbound scheduled messages to avoid rapid burst flags
                kotlinx.coroutines.delay(1000L)
            }
            val outcome = trySend(context, item)
            val updatedNow = System.currentTimeMillis()
            synchronized(ScheduledMessageManager) {
                val current = _messages.value.toMutableList()
                val idx = current.indexOfFirst { it.id == item.id }
                if (idx != -1) {
                    if (outcome is ScheduledOutcome.Sent) processedCount++
                    current[idx] = ScheduledRetryPolicy.after(item, outcome, updatedNow)
                    _messages.value = current
                    persistLocked()
                }
            }
        }

        scheduleNextAlarm(context)
        processedCount
    }

    /** One try. The first puts the message in the chat; later ones resend that same message. */
    private suspend fun trySend(context: Context, item: ScheduledMessage): ScheduledOutcome {
        val dao = com.wa.beastclient.data.db.WaUiDatabase.getInstance(context).waDao()
        val messageId = item.messageId.ifBlank {
            val sent = runCatching {
                WaRealtimeService.sendTextMessage(
                    context = context,
                    chatJid = item.chatJid,
                    text = item.text,
                    quoted = null,
                    ghostMentionEveryone = false,
                    requireLinkedSession = true
                )
            }.getOrElse { Result.failure(it) }
            sent.getOrNull()?.id ?: return ScheduledOutcome.Failed(
                sent.exceptionOrNull()?.message?.takeIf { it.isNotBlank() }
                    ?: appString(R.string.scheduled_message_failed_to_send_message)
            )
        }
        if (item.messageId.isNotBlank() &&
            dao.getMessage(messageId)?.deliveryStatus == com.wa.beastclient.core.service.OutboxStatus.FAILED
        ) {
            com.wa.beastclient.core.service.MessageOutbox.retry(context, messageId)
        }
        if (!com.wa.beastclient.core.service.MessageOutbox.isQueued(context, messageId)) return ScheduledOutcome.Sent
        return if (dao.getMessage(messageId)?.deliveryStatus == com.wa.beastclient.core.service.OutboxStatus.FAILED) {
            ScheduledOutcome.Failed(appString(R.string.scheduled_message_failed_to_send_message), messageId)
        } else {
            // In the chat with a clock; it leaves by itself when the connection is back.
            ScheduledOutcome.Waiting(messageId)
        }
    }

    fun scheduleNextAlarm(context: Context) {
        val appCtx = context.applicationContext
        val now = System.currentTimeMillis()
        val nextPending = _messages.value
            .filter { it.status == ScheduledStatus.PENDING }
            .minByOrNull { it.dueAtMs }

        val alarmManager = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(appCtx, ScheduledMessageReceiver::class.java).apply {
            action = ScheduledMessageReceiver.ACTION_FIRE_SCHEDULED
        }
        val pi = PendingIntent.getBroadcast(
            appCtx,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (nextPending == null) {
            alarmManager.cancel(pi)
            return
        }

        val triggerAt = nextPending.dueAtMs.coerceAtLeast(now + 1_000L)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            } else {
                alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            }
        }.onFailure {
            runCatching {
                alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            }
        }
    }

    private fun persistLocked() {
        if (!::prefs.isInitialized) return
        prefs.edit()
            .putString(KEY_MESSAGES_JSON, encodeMessagesJson(_messages.value))
            .apply()
    }

    internal fun encodeMessagesJson(list: List<ScheduledMessage>): String {
        if (list.isEmpty()) return "[]"
        val arr = JSONArray()
        for (item in list) {
            val obj = JSONObject().apply {
                put("id", item.id)
                put("chatJid", item.chatJid)
                put("chatTitle", item.chatTitle)
                put("text", item.text)
                put("scheduledEpochMs", item.scheduledEpochMs)
                put("repeatType", item.repeatType.name)
                put("status", item.status.name)
                put("createdAtMs", item.createdAtMs)
                put("lastTriggeredAtMs", item.lastTriggeredAtMs)
                item.failureReason?.let { put("failureReason", it) }
                put("attempts", item.attempts)
                put("retryAtMs", item.retryAtMs)
                put("messageId", item.messageId)

                val daysArr = JSONArray()
                item.customDaysOfWeek.forEach { daysArr.put(it) }
                put("customDaysOfWeek", daysArr)
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    internal fun decodeMessagesJson(raw: String?): List<ScheduledMessage> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            val result = ArrayList<ScheduledMessage>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val daysArr = obj.optJSONArray("customDaysOfWeek")
                val customDays = ArrayList<Int>()
                if (daysArr != null) {
                    for (d in 0 until daysArr.length()) {
                        customDays.add(daysArr.getInt(d))
                    }
                }
                result.add(
                    ScheduledMessage(
                        id = obj.optString("id"),
                        chatJid = obj.optString("chatJid"),
                        chatTitle = obj.optString("chatTitle"),
                        text = obj.optString("text"),
                        scheduledEpochMs = obj.optLong("scheduledEpochMs"),
                        repeatType = ScheduledRepeatType.fromStorageKey(obj.optString("repeatType")),
                        customDaysOfWeek = customDays,
                        status = ScheduledStatus.fromStorageKey(obj.optString("status")),
                        createdAtMs = obj.optLong("createdAtMs"),
                        lastTriggeredAtMs = obj.optLong("lastTriggeredAtMs"),
                        failureReason = if (obj.has("failureReason")) obj.getString("failureReason") else null,
                        attempts = obj.optInt("attempts"),
                        retryAtMs = obj.optLong("retryAtMs"),
                        messageId = obj.optString("messageId")
                    )
                )
            }
            result
        }.getOrDefault(emptyList())
    }
}
