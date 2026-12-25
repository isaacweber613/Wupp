package com.wa.beastclient.ui.theme

import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wa.beastclient.domain.appearance.ModsOptions

/** True while a Teal theme is on: colored bars on top, white text on them. */
val LocalTealLook = staticCompositionLocalOf { false }

private val TealDarkBar = Color(0xFF1F2C34)

/** Fill of the top bars in the Teal look: the picked color by day, the classic grey-blue by night. */
@Composable
fun tealBarColor(isDark: Boolean): Color {
    val mods by ModsOptions.config.collectAsStateWithLifecycle()
    return if (isDark) TealDarkBar else Color(mods.headerArgb)
}

/** The current colors, changed for text and icons that sit on a Teal top bar. */
@Composable
fun tealBarColors(base: WaColors): WaColors {
    val bar = tealBarColor(base.isDark)
    return base.copy(
        appSurface = bar,
        elevatedBar = bar,
        textPrimary = if (base.isDark) base.textPrimary else Color.White,
        textSecondary = if (base.isDark) base.textSecondary else Color.White.copy(alpha = 0.82f),
        divider = Color.Transparent
    )
}

private var whiteIconUsers = 0

/** White clock and battery icons while a colored bar sits behind them. Counted, because screens overlap while one slides over another. */
@Composable
fun WhiteStatusBarIcons(enabled: Boolean) {
    val view = LocalView.current
    val isDark = LocalWaColors.current.isDark
    DisposableEffect(enabled, isDark) {
        val window = (view.context as? Activity)?.window
        if (!enabled || window == null) return@DisposableEffect onDispose {}
        val bars = WindowCompat.getInsetsController(window, view)
        whiteIconUsers++
        bars.isAppearanceLightStatusBars = false
        onDispose {
            whiteIconUsers--
            if (whiteIconUsers == 0) bars.isAppearanceLightStatusBars = !isDark
        }
    }
}

/** Read by the theme so a redraw doesn't turn the icons dark again. */
internal fun whiteStatusBarIconsWanted(): Boolean = whiteIconUsers > 0
