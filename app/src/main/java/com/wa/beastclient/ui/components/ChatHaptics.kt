package com.wa.beastclient.ui.components

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.View

/**
 * The short buzzes a chat makes. Lengths and strengths follow the stock app: a soft 30 ms tick
 * when a swipe is far enough to reply, a firmer 30 ms one for voice recording. Long presses use
 * the phone's own long-press buzz, which Compose already plays.
 *
 * Nothing plays when "touch feedback" is off in the phone's settings.
 */
internal object ChatHaptics {
    private const val TICK_MS = 30L
    private const val SOFT = 48
    private const val FIRM = 80

    fun swipeReply(context: Context) = tick(context, SOFT)

    fun voiceRecording(context: Context) = tick(context, FIRM)

    /** A reaction or other choice was made. */
    fun confirm(view: View) {
        view.performHapticFeedback(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.CONFIRM
            else HapticFeedbackConstants.VIRTUAL_KEY
        )
    }

    private fun tick(context: Context, amplitude: Int) {
        @Suppress("DEPRECATION")
        val enabled = Settings.System.getInt(
            context.contentResolver,
            Settings.System.HAPTIC_FEEDBACK_ENABLED,
            1
        ) != 0
        if (!enabled) return
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        } ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(TICK_MS, amplitude))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(TICK_MS)
            }
        }
    }
}
