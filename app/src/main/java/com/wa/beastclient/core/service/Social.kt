package com.wa.beastclient.core.service

import com.wa.beastclient.domain.stealth.StealthMatrixManager
import com.wa.bridge.whatsbridge.Whatsbridge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/** Answers kept for a while, so opening the same page again asks WhatsApp nothing. */
internal class SocialCache(private val now: () -> Long) {
    private class Entry(val json: String, val at: Long)

    private val entries = object : LinkedHashMap<String, Entry>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: Map.Entry<String, Entry>) = size > 60
    }

    @Synchronized
    fun get(key: String, keepMs: Long): String? = entries[key]?.takeIf { now() - it.at < keepMs }?.json

    @Synchronized
    fun put(key: String, json: String) {
        entries[key] = Entry(json, now())
    }

    @Synchronized
    fun forget(part: String) {
        entries.keys.removeAll { part in it }
    }
}

/** Communities, events and finding channels. Every request here starts with a tap; nothing repeats. */
internal object Social {
    const val KEEP_MS = 10 * 60_000L

    class NotConnected : Exception()

    /** Made-up answers for looking at the screens without an account. Debug builds only. */
    @Volatile
    var demo: ((action: String, args: JSONObject) -> JSONObject?)? = null

    private val cache = SocialCache(android.os.SystemClock::elapsedRealtime)

    /** [keepMs] above 0 reuses an answer no older than that. */
    suspend fun call(action: String, args: Map<String, Any?>, keepMs: Long = 0L): JSONObject = withContext(Dispatchers.IO) {
        val json = JSONObject(args)
        demo?.let { made -> return@withContext made(action, json) ?: error("no demo answer") }
        // One account must never see what another one looked up.
        val key = "${WaRealtimeService.bridgeStatus.value.ownJid}|$action|${args.toSortedMap()}"
        if (keepMs > 0L) cache.get(key, keepMs)?.let { return@withContext JSONObject(it) }
        if (StealthMatrixManager.config.value.offlineMode || !WaRealtimeService.bridgeStatus.value.isLoggedIn) throw NotConnected()
        val answer = Whatsbridge.socialActionJson(action, json.toString())
        if (keepMs > 0L) cache.put(key, answer)
        JSONObject(answer)
    }

    /** After a change, the next look at [jid] asks again. */
    fun forget(jid: String) = cache.forget(jid)
}
