package com.wa.beastclient.core.service

import android.content.Context
import com.wa.beastclient.domain.accounts.AccountManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * People whose status updates are muted, the same list as on the phone. Maps the part before the
 * "@" of each of a person's addresses to the address WhatsApp keeps the mute under.
 */
object MutedStatuses {
    private const val PREFS_BASE = "tealo_muted_statuses"
    private const val KEY_PEOPLE = "people"
    private const val KEY_IMPORTED = "imported"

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

    /** [addresses] are all known addresses of one person; the first is the one WhatsApp uses. */
    fun set(context: Context, addresses: List<String>, muted: Boolean) {
        ensureLoaded(context)
        synchronized(lock) {
            val next = withChange(_people.value, addresses, muted)
            if (next == _people.value) return
            _people.value = next
            prefs(context).edit().putString(KEY_PEOPLE, encode(next)).apply()
        }
    }

    /** Mutes made before this device was linked are fetched once per account. */
    fun needsImport(context: Context): Boolean = !prefs(context).getBoolean(KEY_IMPORTED, false)

    fun markImported(context: Context) = prefs(context).edit().putBoolean(KEY_IMPORTED, true).apply()

    internal fun user(jid: String): String = jid.trim().substringBefore("@").substringBefore(":")

    fun isMuted(people: Map<String, String>, jid: String): Boolean = user(jid) in people

    internal fun withChange(current: Map<String, String>, addresses: List<String>, muted: Boolean): Map<String, String> {
        val clean = addresses.filter { user(it).isNotBlank() }
        val main = clean.firstOrNull() ?: return current
        val users = clean.map(::user).toSet()
        val keptUnder = users.mapNotNull { current[it] }.toSet()
        val others = current.filter { (u, address) -> u !in users && address !in keptUnder }
        return if (muted) others + users.associateWith { main } else others
    }

    internal fun encode(people: Map<String, String>): String =
        people.entries.joinToString("\n") { "${it.key} ${it.value}" }

    internal fun decode(raw: String): Map<String, String> =
        raw.lines().mapNotNull { line ->
            val parts = line.split(' ')
            if (parts.size == 2 && parts.all { it.isNotBlank() }) parts[0] to parts[1] else null
        }.toMap()
}
