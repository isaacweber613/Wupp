package com.wa.beastclient.domain.storage

import com.wa.beastclient.data.db.MessageMediaRef

enum class MediaKind {
    PHOTO, VIDEO, VOICE, DOCUMENT, STICKER;

    companion object {
        fun of(msgType: String): MediaKind = when (msgType.uppercase()) {
            "VIDEO", "GIF" -> VIDEO
            "PTT", "AUDIO" -> VOICE
            "DOCUMENT" -> DOCUMENT
            "STICKER" -> STICKER
            else -> PHOTO
        }
    }
}

/** Bytes that "delete downloaded media" would free: by kind, and by kind for each chat. */
data class MediaUsage(
    val byKind: Map<MediaKind, Long> = emptyMap(),
    val byChat: Map<String, Map<MediaKind, Long>> = emptyMap()
) {
    val total: Long get() = byKind.values.sum()
    fun of(chatJid: String?): Map<MediaKind, Long> = if (chatJid == null) byKind else byChat[chatJid].orEmpty()
}

/** A file used in more than one chat counts in the total only: clearing one chat keeps it. */
internal fun mediaUsage(refs: List<MessageMediaRef>, sizeOf: (String) -> Long): MediaUsage {
    val removable = planDownloadedMediaCleanup(refs, chatJid = null).files
    val byKind = HashMap<MediaKind, Long>()
    val byChat = HashMap<String, HashMap<MediaKind, Long>>()
    refs.filter { it.localMediaPath in removable }.groupBy { it.localMediaPath }.forEach { (path, users) ->
        val size = sizeOf(path)
        if (size <= 0L) return@forEach
        val kind = MediaKind.of(users.first().msgType)
        byKind.merge(kind, size, Long::plus)
        users.map { it.chatJid }.distinct().singleOrNull()?.let { chat ->
            byChat.getOrPut(chat) { HashMap() }.merge(kind, size, Long::plus)
        }
    }
    return MediaUsage(byKind, byChat)
}
