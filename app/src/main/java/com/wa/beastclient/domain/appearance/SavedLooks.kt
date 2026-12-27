package com.wa.beastclient.domain.appearance

import android.content.Context
import android.content.SharedPreferences
import com.wa.beastclient.domain.stealth.StealthMatrixManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/** Everything about how the app looks, under a name you picked. */
data class SavedLook(
    val name: String,
    val settings: Map<String, Any>,
    val home: Map<String, String>,
    val mods: Map<String, String>
)

/** Looks you saved, newest first. Saving under a name that exists replaces that one. */
object SavedLooks {
    private const val KEY = "looks"
    private var prefs: SharedPreferences? = null
    private val _looks = MutableStateFlow<List<SavedLook>>(emptyList())
    val looks: StateFlow<List<SavedLook>> = _looks.asStateFlow()

    @Synchronized
    fun init(context: Context) {
        val p = prefs ?: context.applicationContext
            .getSharedPreferences("saved_looks", Context.MODE_PRIVATE).also { prefs = it }
        _looks.value = decode(p.getString(KEY, null))
    }

    fun saveCurrent(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        val look = SavedLook(
            clean, StealthMatrixManager.exportLook(), HomeAppearanceManager.exportPortable(), modsToMap(ModsOptions.config.value)
        )
        set(listOf(look) + _looks.value.filterNot { it.name.equals(clean, ignoreCase = true) })
    }

    fun use(look: SavedLook) {
        StealthMatrixManager.applyLook(look.settings)
        HomeAppearanceManager.importPortable(look.home)
        // Opening locked chats from the title is a choice about privacy, not about looks.
        ModsOptions.update { now -> modsFromMap(look.mods).copy(titleOpensLocked = now.titleOpensLocked, statusSpeeds = now.statusSpeeds, showCommunities = now.showCommunities) }
    }

    fun delete(look: SavedLook) = set(_looks.value - look)

    /** Wallpapers and fonts a saved look still needs, so changing yours doesn't delete them. */
    fun filesInUse(): Set<String> = _looks.value.flatMapTo(HashSet()) { look ->
        look.settings.values.filterIsInstance<String>().map { it.removePrefix("file:") }.filter { it.startsWith("/") }
    }

    private fun set(looks: List<SavedLook>) {
        _looks.value = looks
        prefs?.edit()?.putString(KEY, encode(looks))?.apply()
    }

    internal fun encode(looks: List<SavedLook>): String = JSONArray(
        looks.map {
            JSONObject()
                .put("name", it.name)
                .put("settings", JSONObject(it.settings))
                .put("home", JSONObject(it.home as Map<*, *>))
                .put("mods", JSONObject(it.mods as Map<*, *>))
        }
    ).toString()

    internal fun decode(text: String?): List<SavedLook> = runCatching {
        val all = JSONArray(text ?: return emptyList())
        (0 until all.length()).map { i ->
            val o = all.getJSONObject(i)
            fun texts(key: String) = o.getJSONObject(key).let { m -> m.keys().asSequence().associateWith { m.getString(it) } }
            val settings = o.getJSONObject("settings")
            SavedLook(o.getString("name"), settings.keys().asSequence().associateWith { settings.get(it) }, texts("home"), texts("mods"))
        }
    }.getOrDefault(emptyList())
}
