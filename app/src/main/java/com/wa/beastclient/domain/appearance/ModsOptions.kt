package com.wa.beastclient.domain.appearance

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Choices on the Mods page that no other setting holds. */
data class ModsConfig(
    /** Color of the bars on top in the Teal theme. */
    val headerArgb: Long = HEADER_TEAL,
    /** Show [headerName] (or the account's own name) on the home header instead of the app's name. */
    val ownNameInHeader: Boolean = false,
    val headerName: String = "",
    val showAirplane: Boolean = true,
    val showNightToggle: Boolean = true,
    /** Tapping the name on the home header opens locked chats. */
    val titleOpensLocked: Boolean = true,
    val hidePlusButton: Boolean = false,
    /** 0 = square photos, 100 = round. */
    val photoCorners: Int = 100,
    val hideCallButtons: Boolean = false,
    val hideStatusLine: Boolean = false,
    /** Swipe a chat to pin or archive it. */
    val swipeChats: Boolean = false,
    /** Connection and unread count above the chats. */
    val statusStrip: Boolean = false,
    /** Speeds the button on a video status steps through. */
    val statusSpeeds: List<Float> = StatusSpeeds.DEFAULT,
    /** The Communities tab and filter. Groups inside a community always show with the other chats. */
    val showCommunities: Boolean = false,
    /** Your sent messages never show blue ticks here, even when they were read. */
    val hideIncomingReads: Boolean = false,
    /** All, Chats, Groups and Unread on top of the archived chats. */
    val archivedTabs: Boolean = false
) {
    companion object {
        const val HEADER_TEAL = 0xFF008069L
        /** The first one is the default; the second is the darker teal of 2019. */
        val HEADER_COLORS = listOf(
            HEADER_TEAL, 0xFF075E54L, 0xFF0B57D0L, 0xFF6750A4L, 0xFFB3261EL, 0xFFAD5700L, 0xFF37474FL, 0xFF111111L
        )
    }
}

internal fun modsToMap(c: ModsConfig): Map<String, String> = linkedMapOf(
    "headerArgb" to c.headerArgb.toString(),
    "ownNameInHeader" to c.ownNameInHeader.toString(),
    "headerName" to c.headerName,
    "showAirplane" to c.showAirplane.toString(),
    "showNightToggle" to c.showNightToggle.toString(),
    "titleOpensLocked" to c.titleOpensLocked.toString(),
    "hidePlusButton" to c.hidePlusButton.toString(),
    "photoCorners" to c.photoCorners.toString(),
    "hideCallButtons" to c.hideCallButtons.toString(),
    "hideStatusLine" to c.hideStatusLine.toString(),
    "swipeChats" to c.swipeChats.toString(),
    "statusStrip" to c.statusStrip.toString(),
    "statusSpeeds" to StatusSpeeds.toText(c.statusSpeeds),
    "showCommunities" to c.showCommunities.toString(),
    "hideIncomingReads" to c.hideIncomingReads.toString(),
    "archivedTabs" to c.archivedTabs.toString()
)

/** Missing or broken values fall back to the defaults. */
internal fun modsFromMap(m: Map<String, String>): ModsConfig {
    val d = ModsConfig()
    fun flag(key: String, default: Boolean) = m[key]?.toBooleanStrictOrNull() ?: default
    return ModsConfig(
        headerArgb = m["headerArgb"]?.toLongOrNull() ?: d.headerArgb,
        ownNameInHeader = flag("ownNameInHeader", d.ownNameInHeader),
        headerName = m["headerName"] ?: d.headerName,
        showAirplane = flag("showAirplane", d.showAirplane),
        showNightToggle = flag("showNightToggle", d.showNightToggle),
        titleOpensLocked = flag("titleOpensLocked", d.titleOpensLocked),
        hidePlusButton = flag("hidePlusButton", d.hidePlusButton),
        photoCorners = m["photoCorners"]?.toIntOrNull()?.coerceIn(0, 100) ?: d.photoCorners,
        hideCallButtons = flag("hideCallButtons", d.hideCallButtons),
        hideStatusLine = flag("hideStatusLine", d.hideStatusLine),
        swipeChats = flag("swipeChats", d.swipeChats),
        statusStrip = flag("statusStrip", d.statusStrip),
        statusSpeeds = StatusSpeeds.fromText(m["statusSpeeds"]),
        showCommunities = flag("showCommunities", d.showCommunities),
        hideIncomingReads = flag("hideIncomingReads", d.hideIncomingReads),
        archivedTabs = flag("archivedTabs", d.archivedTabs)
    )
}

object ModsOptions {
    private var prefs: SharedPreferences? = null
    private val _config = MutableStateFlow(ModsConfig())
    val config: StateFlow<ModsConfig> = _config.asStateFlow()

    @Synchronized
    fun init(context: Context) {
        val p = prefs ?: context.applicationContext
            .getSharedPreferences("mods_options", Context.MODE_PRIVATE).also { prefs = it }
        _config.value = modsFromMap(p.all.mapNotNull { (k, v) -> (v as? String)?.let { k to it } }.toMap())
    }

    fun update(transform: (ModsConfig) -> ModsConfig) {
        val next = transform(_config.value)
        _config.value = next
        prefs?.edit()?.apply { modsToMap(next).forEach { (k, v) -> putString(k, v) } }?.apply()
    }
}
