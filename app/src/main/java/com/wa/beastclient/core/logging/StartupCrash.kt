package com.wa.beastclient.core.logging

import android.app.ActivityManager
import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.Process
import com.wa.beastclient.StartupCrashActivity

/**
 * Notices when the app dies before it could open, and shows a page with the report instead of
 * nothing. The page runs in a process of its own, so whatever broke the app can't break it too.
 */
object StartupCrash {
    private const val PROCESS_SUFFIX = ":crash"

    /** On screen this long means it opened; later crashes go to the normal crash notice. */
    private const val OPENED_AFTER_MS = 5_000L

    @Volatile private var opening = true

    fun isCrashProcess(context: Context): Boolean = processName(context).endsWith(PROCESS_SUFFIX)

    /** Called when the main screen is up. */
    fun onScreenShown() {
        if (opening) Handler(Looper.getMainLooper()).postDelayed({ opening = false }, OPENED_AFTER_MS)
    }

    /** From the crash handler, after the report is saved. */
    fun showIfNotOpened(context: Context) {
        if (!opening || !isInFront()) return
        context.startActivity(
            Intent(context, StartupCrashActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        )
    }

    /** Someone is opening the app, rather than Android waking it for a message. */
    private fun isInFront(): Boolean {
        val state = ActivityManager.RunningAppProcessInfo()
        ActivityManager.getMyMemoryState(state)
        return state.importance <= ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND
    }

    private fun processName(context: Context): String =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            Application.getProcessName()
        } else {
            (context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager)
                ?.runningAppProcesses?.firstOrNull { it.pid == Process.myPid() }?.processName.orEmpty()
        }
}
