package com.wa.beastclient.core.service

/**
 * Decides whether a 401 from WhatsApp ends the link or gets another try.
 *
 * Two tries, 30 seconds and then 3 minutes later. The count only starts over once a connection has
 * held for [STABLE_MS]: a session that connects and is turned away again right after would
 * otherwise be retried forever, which is the pattern that looks bad to WhatsApp.
 */
internal class SessionRetryPolicy {
    private var tries = 0
    private var connectedAtMs = -1L

    @Synchronized
    fun onConnected(nowMs: Long) {
        connectedAtMs = nowMs
    }

    /** How long to wait before the next try, or null when the sign-out is final. */
    @Synchronized
    fun onRejected(code: String, deviceRemoved: Boolean, nowMs: Long): Long? {
        if (connectedAtMs >= 0L && nowMs - connectedAtMs >= STABLE_MS) tries = 0
        connectedAtMs = -1L
        if (deviceRemoved || code.trim() != "401" || tries >= WAITS_MS.size) return null
        return WAITS_MS[tries++]
    }

    @Synchronized
    fun reset() {
        tries = 0
        connectedAtMs = -1L
    }

    companion object {
        val WAITS_MS = longArrayOf(30_000L, 180_000L)
        const val STABLE_MS = 10 * 60_000L
    }
}
