package com.wa.beastclient.domain.appearance

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.wa.beastclient.R
import com.wa.beastclient.core.shortcuts.AppShortcutManager

/** An icon and name the app can show in the launcher. [alias] is its entry in the manifest. */
enum class AppIcon(
    val alias: String,
    @StringRes val label: Int,
    @StringRes val colorName: Int,
    @DrawableRes val background: Int,
    @DrawableRes val foreground: Int
) {
    TEAL("MainActivity", R.string.app_name, R.string.theme_teal_label, R.drawable.ic_launcher_background, R.drawable.ic_launcher_foreground),
    NIGHT("IconNight", R.string.app_name, R.string.app_icon_night, R.drawable.ic_app_night_bg, R.drawable.ic_app_night_fg),
    BLUE("IconBlue", R.string.app_name, R.string.app_icon_blue, R.drawable.ic_app_blue_bg, R.drawable.ic_app_blue_fg),
    PURPLE("IconPurple", R.string.app_name, R.string.app_icon_purple, R.drawable.ic_app_purple_bg, R.drawable.ic_app_purple_fg),
    SUNSET("IconSunset", R.string.app_name, R.string.app_icon_sunset, R.drawable.ic_app_sunset_bg, R.drawable.ic_app_sunset_fg),
    LIGHT("IconLight", R.string.app_name, R.string.app_icon_light, R.drawable.ic_app_light_bg, R.drawable.ic_app_light_fg),
    NOTES("IconNotes", R.string.app_icon_notes, R.string.app_icon_notes, R.drawable.ic_app_notes_bg, R.drawable.ic_app_notes_fg),
    CALCULATOR("IconCalculator", R.string.app_icon_calculator, R.string.app_icon_calculator, R.drawable.ic_app_calc_bg, R.drawable.ic_app_calc_fg)
}

object AppIcons {
    private const val ALIAS_PACKAGE = "com.wa.beastclient"

    private fun component(context: Context, icon: AppIcon) =
        ComponentName(context.packageName, "$ALIAS_PACKAGE.${icon.alias}")

    /** The icon that is on now. Until one was picked, that's the default. */
    fun current(context: Context): AppIcon = AppIcon.entries.firstOrNull {
        context.packageManager.getComponentEnabledSetting(component(context, it)) ==
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED
    } ?: AppIcon.TEAL

    /** Turns [icon] on before the others go off, so the app is never without a launcher entry. */
    fun use(context: Context, icon: AppIcon) {
        val pm = context.packageManager
        fun set(which: AppIcon, state: Int) = pm.setComponentEnabledSetting(component(context, which), state, PackageManager.DONT_KILL_APP)
        AppShortcutManager.pointPinnedAtMainScreen(context)
        set(icon, PackageManager.COMPONENT_ENABLED_STATE_ENABLED)
        AppIcon.entries.filter { it != icon }.forEach { set(it, PackageManager.COMPONENT_ENABLED_STATE_DISABLED) }
    }
}
