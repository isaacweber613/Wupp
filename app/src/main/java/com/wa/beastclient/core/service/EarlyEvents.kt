package com.wa.beastclient.core.service

import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

/**
 * Deletes, reactions and pins that arrive before the message they belong to. They wait here until
 * it comes, also across a restart: kept only in memory, a deleted message could come back and stay.
 */
internal class EarlyEvents(
    private val prefs: SharedPreferences,
    /** How many events one message can collect; the newest win. */
    private val perMessage: Int = 1,
    private val maxMessages: Int = 500
) {
    private val waiting = LinkedHashMap<String, List<String>>()

    init {
        prefs.all.forEach { (id, saved) ->
            val events = runCatching {
                JSONArray(saved as String).let { arr -> List(arr.length()) { arr.getString(it) } }
            }.getOrNull()
            if (events != null) waiting[id] = events
        }
    }

    @Synchronized
    fun add(messageId: String, event: JSONObject) {
        val events = (waiting.remove(messageId).orEmpty() + event.toString()).takeLast(perMessage)
        waiting[messageId] = events
        val edit = prefs.edit().putString(messageId, JSONArray(events).toString())
        // Full: the oldest one goes, not all of them.
        while (waiting.size > maxMessages) {
            val oldest = waiting.keys.first()
            waiting.remove(oldest)
            edit.remove(oldest)
        }
        edit.apply()
    }

    @Synchronized
    operator fun contains(messageId: String): Boolean = messageId in waiting

    /** Hands over what waited for [messageId], oldest first. */
    @Synchronized
    fun take(messageId: String): List<JSONObject> {
        val events = waiting.remove(messageId) ?: return emptyList()
        prefs.edit().remove(messageId).apply()
        return events.map(::JSONObject)
    }

    @Synchronized
    fun clear() {
        waiting.clear()
        prefs.edit().clear().apply()
    }
}
