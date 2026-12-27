package com.wa.beastclient.core.calling

import android.annotation.SuppressLint
import android.content.Context
import android.net.wifi.WifiManager
import android.os.Build
import android.os.PowerManager

/** Keeps the phone and its Wi-Fi awake during a call, so the sound doesn't break up with the screen off. */
internal class CallAwakeLocks(context: Context) {
    private val cpu = (context.getSystemService(Context.POWER_SERVICE) as? PowerManager)
        ?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Tealo:Call")
        ?.apply { setReferenceCounted(false) }

    @Suppress("DEPRECATION")
    private val wifi = (context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager)
        ?.createWifiLock(
            // From Android 14 the older kind is turned into this one anyway.
            if (Build.VERSION.SDK_INT >= 34) WifiManager.WIFI_MODE_FULL_LOW_LATENCY else WifiManager.WIFI_MODE_FULL_HIGH_PERF,
            "Tealo:Call"
        )
        ?.apply { setReferenceCounted(false) }

    /** Held until [release]; a call has no set length. */
    @SuppressLint("WakelockTimeout")
    fun acquire() {
        runCatching { cpu?.acquire() }
        runCatching { wifi?.acquire() }
    }

    fun release() {
        runCatching { cpu?.takeIf { it.isHeld }?.release() }
        runCatching { wifi?.takeIf { it.isHeld }?.release() }
    }
}
