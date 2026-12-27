package com.wa.beastclient

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.wa.beastclient.core.logging.AppLogManager
import com.wa.beastclient.ui.theme.LocaleHelper

/** Shown when the app couldn't open. Plain views only: nothing from the app's own screens may run here. */
class StartupCrashActivity : Activity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(runCatching { LocaleHelper.wrapContext(newBase) }.getOrDefault(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val report = AppLogManager.readCrashReport(this).orEmpty()
        val gap = (16 * resources.displayMetrics.density).toInt()
        val night = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
        val ink = if (night) Color.WHITE else Color.BLACK
        fun text(value: String, size: Float) = TextView(this).apply {
            text = value
            textSize = size
            setTextColor(ink)
            setPadding(0, 0, 0, gap)
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(text(getString(R.string.startup_crash_title), 22f))
            addView(text(getString(R.string.startup_crash_text), 16f))
            addView(Button(context).apply {
                setText(R.string.startup_crash_copy)
                isEnabled = report.isNotBlank()
                setOnClickListener {
                    // The clipboard has a size limit; the reason is at the top.
                    getSystemService(ClipboardManager::class.java)
                        .setPrimaryClip(ClipData.newPlainText("Tealo", report.take(100_000)))
                    setText(R.string.startup_crash_copied)
                }
            })
            addView(Button(context).apply {
                setText(R.string.startup_crash_try_again)
                setOnClickListener {
                    startActivity(
                        Intent(context, TealoActivity::class.java)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                    )
                    finish()
                }
            })
            addView(text(report.take(4_000), 12f).apply {
                typeface = Typeface.MONOSPACE
                textDirection = View.TEXT_DIRECTION_LTR
                setTextIsSelectable(true)
                setPadding(0, gap, 0, 0)
            })
        }
        setContentView(ScrollView(this).apply {
            clipToPadding = false
            addView(content)
            setOnApplyWindowInsetsListener { v, insets ->
                @Suppress("DEPRECATION")
                v.setPadding(
                    gap + insets.systemWindowInsetLeft, gap + insets.systemWindowInsetTop,
                    gap + insets.systemWindowInsetRight, gap + insets.systemWindowInsetBottom
                )
                insets
            }
        })
    }
}
