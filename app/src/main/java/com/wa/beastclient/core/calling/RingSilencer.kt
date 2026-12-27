package com.wa.beastclient.core.calling

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.content.ContextCompat

/**
 * Lets the power and volume keys quiet a ringing call, like the phone app does. The call screen
 * only sees keys while it is in front; when the call shows as a notification, or the screen goes
 * off, the system tells us instead.
 */
internal class RingSilencer(private val context: Context, private val onSilence: () -> Unit) {
    private var receiver: BroadcastReceiver? = null
    private var screenLock: PowerManager.WakeLock? = null

    fun start() {
        if (receiver != null) return
        val startedAt = SystemClock.elapsedRealtime()
        // With the screen kept on while it rings, "screen off" can only be the power key.
        keepScreenOn()
        val r = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, intent: Intent) {
                val elapsed = SystemClock.elapsedRealtime() - startedAt
                if (silencesRing(intent.action, intent.getIntExtra(EXTRA_VOLUME_STREAM_TYPE, -1), elapsed)) onSilence()
            }
        }
        val filter = IntentFilter(Intent.ACTION_SCREEN_OFF).apply { addAction(VOLUME_CHANGED_ACTION) }
        val registered = runCatching {
            // Only the system sends these two.
            ContextCompat.registerReceiver(context, r, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        }.isSuccess
        if (registered) receiver = r
    }

    fun stop() {
        receiver?.let { runCatching { context.unregisterReceiver(it) } }
        receiver = null
        screenLock?.let { lock -> runCatching { if (lock.isHeld) lock.release() } }
        screenLock = null
    }

    @Suppress("DEPRECATION")
    private fun keepScreenOn() {
        val power = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
        if (!power.isInteractive) return
        screenLock = runCatching {
            power.newWakeLock(PowerManager.SCREEN_DIM_WAKE_LOCK, "Tealo:Ringing").apply {
                setReferenceCounted(false)
                acquire(MAX_RING_MS)
            }
        }.getOrNull()
    }

    internal companion object {
        const val VOLUME_CHANGED_ACTION = "android.media.VOLUME_CHANGED_ACTION"
        const val EXTRA_VOLUME_STREAM_TYPE = "android.media.EXTRA_VOLUME_STREAM_TYPE"

        /** Changes this soon after the ringing starts come from starting it, not from a key. */
        const val SETTLE_MS = 700L

        /** WhatsApp stops ringing by itself well before this. */
        private const val MAX_RING_MS = 90_000L

        fun silencesRing(action: String?, volumeStream: Int, sinceStartMs: Long): Boolean = when (action) {
            Intent.ACTION_SCREEN_OFF -> true
            VOLUME_CHANGED_ACTION -> volumeStream == AudioManager.STREAM_RING && sinceStartMs >= SETTLE_MS
            else -> false
        }
    }
}
