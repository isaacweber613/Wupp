package com.wa.beastclient.core.service

import android.content.Context
import android.content.SharedPreferences
import com.wa.beastclient.domain.accounts.AccountManager
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

data class OnlineAlertsConfig(val enabled: Boolean = true, val people: Set<String> = emptySet())

/**
 * "Nora is online" pop-ups while the app is open, for people you picked. WhatsApp only reports
 * someone's status after being asked, so it is asked for those people only, never for every chat.
 */
object OnlineAlerts {
    private const val PREFS = "online_alerts"
    private var prefs: SharedPreferences? = null
    private val _config = MutableStateFlow(OnlineAlertsConfig())
    val config: StateFlow<OnlineAlertsConfig> = _config.asStateFlow()

    private val _cameOnline = MutableSharedFlow<String>(extraBufferCapacity = 8, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    /** Chats of people who just came online. */
    val cameOnline: SharedFlow<String> = _cameOnline.asSharedFlow()

    fun init(context: Context) {
        if (prefs == null) reload(context)
    }

    @Synchronized
    fun reload(context: Context) {
        AccountManager.init(context)
        val p = AccountManager.getScopedPreferences(context, PREFS)
        // On from 0.5.0, once also for installs from before it. It does nothing until people are picked.
        if (!p.getBoolean("on_0_5", false)) p.edit().putBoolean("on_0_5", true).putBoolean("enabled", true).apply()
        _config.value = OnlineAlertsConfig(p.getBoolean("enabled", true), p.getStringSet("people", null).orEmpty().toSet())
        prefs = p
    }

    @Synchronized
    private fun update(next: OnlineAlertsConfig) {
        _config.value = next
        prefs?.edit()?.putBoolean("enabled", next.enabled)?.putStringSet("people", next.people)?.apply()
        watch()
    }

    fun setEnabled(on: Boolean) = update(_config.value.copy(enabled = on))

    fun toggle(jid: String) {
        val c = _config.value
        update(c.copy(people = if (jid in c.people) c.people - jid else c.people + jid))
    }

    /** Asks for the picked people's status. Repeats are held back by the per-person limit there. */
    fun watch() {
        val c = _config.value
        if (c.enabled) c.people.forEach { WaRealtimeService.subscribePresenceForChat(it) }
    }

    internal fun onPresence(jid: String, wasOnline: Boolean, isOnline: Boolean) {
        val c = _config.value
        if (c.enabled && isOnline && !wasOnline && jid in c.people && AppVisibilityTracker.isAnyScreenVisible) _cameOnline.tryEmit(jid)
    }
}
