package com.wa.beastclient.core.service

import android.content.Context
import com.wa.beastclient.domain.accounts.AccountManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * People whose status updates never show in the app, kept per account on this phone only.
 * Maps the part before the "@" of their address to the name to list them under.
 */
object HiddenStatuses {
    private const val PREFS_BASE = "tealo_hidden_statuses"
    private const val KEY_PEOPLE = "people"

    private val lock = Any()
    private val _people = MutableStateFlow<Map<String, String>>(emptyMap())
    val people: StateFlow<Map<String, String>> = _people.asStateFlow()
    @Volatile private var loadedFor: String? = null

    private fun prefs(context: Context) =
        AccountManager.getScopedPreferences(context.applicationContext, PREFS_BASE)

    fun ensureLoaded(context: Context) {
        val account = AccountManager.activeAccountId.value
        if (loadedFor == account) return
        synchronized(lock) {
            if (loadedFor == account) return
            _people.value = decode(prefs(context).getString(KEY_PEOPLE, null).orEmpty())
            loadedFor = account
        }
    }

    fun hide(context: Context, jid: String, name: String) =
        change(context) { it + (MutedStatuses.user(jid) to name.replace('\n', ' ').trim()) }

    /** [user] is a key of [people]. */
    fun show(context: Context, user: String) = change(context) { it - user }

    private fun change(context: Context, edit: (Map<String, String>) -> Map<String, String>) {
        ensureLoaded(context)
        synchronized(lock) {
            val next = edit(_people.value).filterKeys { it.isNotBlank() }
            _people.value = next
            prefs(context).edit().putString(KEY_PEOPLE, encode(next)).apply()
        }
    }

    fun isHidden(people: Map<String, String>, jid: String): Boolean = MutedStatuses.user(jid) in people

    internal fun encode(people: Map<String, String>): String =
        people.entries.joinToString("\n") { "${it.key} ${it.value}" }

    internal fun decode(raw: String): Map<String, String> =
        raw.lines().filter { it.isNotBlank() }.associate { it.substringBefore(' ') to it.substringAfter(' ', "") }
}
