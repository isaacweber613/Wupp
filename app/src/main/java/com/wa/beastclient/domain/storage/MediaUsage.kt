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

/** Bytes that "delete downloaded media" would free: by kind, and by kind for each chat. The counts are files. */
data class MediaUsage(
    val byKind: Map<MediaKind, Long> = emptyMap(),
    val byChat: Map<String, Map<MediaKind, Long>> = emptyMap(),
    val filesByKind: Map<MediaKind, Int> = emptyMap(),
    val filesByChat: Map<String, Map<MediaKind, Int>> = emptyMap()
) {
    val total: Long get() = byKind.values.sum()
    fun of(chatJid: String?): Map<MediaKind, Long> = if (chatJid == null) byKind else byChat[chatJid].orEmpty()
    fun filesOf(chatJid: String?): Map<MediaKind, Int> = if (chatJid == null) filesByKind else filesByChat[chatJid].orEmpty()
}

/** A file used in more than one chat counts in the total only: clearing one chat keeps it. */
internal fun mediaUsage(refs: List<MessageMediaRef>, sizeOf: (String) -> Long): MediaUsage {
    val removable = planDownloadedMediaCleanup(refs, chatJid = null).files
    val byKind = HashMap<MediaKind, Long>()
    val byChat = HashMap<String, HashMap<MediaKind, Long>>()
    val filesByKind = HashMap<MediaKind, Int>()
    val filesByChat = HashMap<String, HashMap<MediaKind, Int>>()
    refs.filter { it.localMediaPath in removable }.groupBy { it.localMediaPath }.forEach { (path, users) ->
        val size = sizeOf(path)
        if (size <= 0L) return@forEach
        val kind = MediaKind.of(users.first().msgType)
        byKind.merge(kind, size, Long::plus)
        filesByKind.merge(kind, 1, Int::plus)
        users.map { it.chatJid }.distinct().singleOrNull()?.let { chat ->
            byChat.getOrPut(chat) { HashMap() }.merge(kind, size, Long::plus)
            filesByChat.getOrPut(chat) { HashMap() }.merge(kind, 1, Int::plus)
        }
    }
    return MediaUsage(byKind, byChat, filesByKind, filesByChat)
}
