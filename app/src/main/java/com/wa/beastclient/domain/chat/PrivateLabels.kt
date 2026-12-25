package com.wa.beastclient.domain.chat

import android.content.Context
import com.wa.beastclient.domain.accounts.AccountManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import java.io.File

/**
 * Things only you see: your own photo for a chat, nicknames for group members, and a notification
 * sound per chat. Kept in the media folder, so a chat backup takes them along.
 */
data class PrivateLabelsData(
    /** Chat to the file name of the photo. */
    val photos: Map<String, String> = emptyMap(),
    val nicknames: Map<String, String> = emptyMap(),
    /** Chat to the sound's address; empty means silent. */
    val sounds: Map<String, String> = emptyMap()
)

object PrivateLabels {
    private const val FILE = "labels.json"
    @Volatile private var dir: File? = null
    private val _data = MutableStateFlow(PrivateLabelsData())
    val data: StateFlow<PrivateLabelsData> = _data.asStateFlow()

    fun init(context: Context) {
        if (dir == null) reload(context)
    }

    @Synchronized
    fun reload(context: Context) {
        AccountManager.init(context)
        val folder = File(AccountManager.dataDir(context), "media/private_labels")
        dir = folder
        _data.value = decode(File(folder, FILE).takeIf { it.isFile }?.readText())
    }

    fun photo(chatJid: String): String? =
        _data.value.photos[chatJid]?.let { name -> dir?.let { File(it, name).absolutePath } }

    /** The first nickname among the ids one person can have. */
    fun nickname(ids: List<String>): String? {
        val names = _data.value.nicknames
        return if (names.isEmpty()) null else ids.firstNotNullOfOrNull { names[it] }
    }

    /** Null means no sound of its own; empty means silent. */
    fun sound(chatJid: String): String? = _data.value.sounds[chatJid]

    @Synchronized
    fun setPhoto(chatJid: String, picture: File?) {
        val folder = dir ?: return
        val old = _data.value.photos[chatJid]
        val name = picture?.let { src ->
            // A new name each time, so no cache keeps showing the old one.
            "${Integer.toHexString(chatJid.hashCode())}_${System.currentTimeMillis()}.jpg".also {
                folder.mkdirs()
                src.copyTo(File(folder, it), overwrite = true)
            }
        }
        save { it.copy(photos = it.photos.with(chatJid, name)) }
        old?.let { File(folder, it).delete() }
    }

    @Synchronized
    fun setNickname(ids: List<String>, name: String) =
        save { d -> d.copy(nicknames = ids.filter { it.isNotBlank() }.fold(d.nicknames) { m, id -> m.with(id, name.trim().ifEmpty { null }) }) }

    @Synchronized
    fun setSound(chatJid: String, uri: String?) = save { it.copy(sounds = it.sounds.with(chatJid, uri)) }

    private fun Map<String, String>.with(key: String, value: String?) = if (value == null) this - key else this + (key to value)

    private fun save(change: (PrivateLabelsData) -> PrivateLabelsData) {
        val folder = dir ?: return
        val next = change(_data.value)
        _data.value = next
        folder.mkdirs()
        val part = File(folder, "$FILE.part")
        part.writeText(encode(next))
        if (!part.renameTo(File(folder, FILE))) part.copyTo(File(folder, FILE), overwrite = true)
    }

    internal fun encode(d: PrivateLabelsData): String = JSONObject()
        .put("photos", JSONObject(d.photos as Map<*, *>))
        .put("nicknames", JSONObject(d.nicknames as Map<*, *>))
        .put("sounds", JSONObject(d.sounds as Map<*, *>))
        .toString()

    internal fun decode(text: String?): PrivateLabelsData = runCatching {
        val o = JSONObject(text ?: return PrivateLabelsData())
        fun map(key: String) = o.optJSONObject(key)?.let { m -> m.keys().asSequence().associateWith { m.getString(it) } }.orEmpty()
        PrivateLabelsData(map("photos"), map("nicknames"), map("sounds"))
    }.getOrDefault(PrivateLabelsData())
}
