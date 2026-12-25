package com.wa.beastclient.core.service

/**
 * When a mute ends. WhatsApp sends it in seconds with old chats and in milliseconds with new
 * changes, and older versions of this app saved it a thousand times too big. 0 or less means
 * the chat stays muted until someone unmutes it.
 */
internal object MuteEnd {
    fun toMillis(raw: Long): Long = when {
        raw <= 0L -> raw
        raw < 100_000_000_000L -> raw * 1_000L // seconds
        raw in 100_000_000_000_000L..9_000_000_000_000_000L -> raw / 1_000L // a thousand times too big
        else -> raw
    }

    fun isOver(raw: Long, now: Long = System.currentTimeMillis()): Boolean = raw > 0L && toMillis(raw) <= now
}
