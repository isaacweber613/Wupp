package com.wa.beastclient.domain.storage

import com.wa.beastclient.data.db.MessageMediaRef
import org.junit.Assert.assertEquals
import org.junit.Test

class MediaUsageTest {
    private fun ref(id: String, chat: String, path: String, type: String, viewOnce: Boolean = false) =
        MessageMediaRef(id = id, chatJid = chat, localMediaPath = path, isViewOnce = viewOnce, msgType = type)

    private val refs = listOf(
        ref("a", "1", "/a", "IMAGE"), ref("b", "1", "/b", "PTT"), ref("c", "2", "/c", "VIDEO"),
        ref("d", "1", "/shared", "IMAGE"), ref("e", "2", "/shared", "IMAGE"), ref("f", "2", "/once", "IMAGE", viewOnce = true)
    )

    @Test
    fun everyFileCountsOnce() {
        val u = mediaUsage(refs) { if (it == "/shared") 100L else 10L }
        assertEquals(130L, u.total)
        assertEquals(mapOf(MediaKind.PHOTO to 110L, MediaKind.VOICE to 10L, MediaKind.VIDEO to 10L), u.byKind)
        assertEquals(mapOf(MediaKind.PHOTO to 10L, MediaKind.VOICE to 10L), u.of("1"))
        assertEquals(mapOf(MediaKind.VIDEO to 10L), u.of("2"))
    }

    @Test
    fun clearsOneKindOrOnlyThePickedMessages() {
        assertEquals(setOf("/b"), planDownloadedMediaCleanup(refs, "1", MediaKind.VOICE).files)
        assertEquals(setOf("/a"), planDownloadedMediaCleanup(refs, "1", MediaKind.PHOTO).files)
        assertEquals(listOf("c"), planDownloadedMediaCleanup(refs, null, only = setOf("c", "f")).messageIds)
        // Both chats' messages picked: nothing else needs the file.
        assertEquals(setOf("/shared"), planDownloadedMediaCleanup(refs, null, only = setOf("d", "e")).files)
        val one = planDownloadedMediaCleanup(refs, null, only = setOf("d"))
        assertEquals(listOf("d"), one.messageIds)
        assertEquals(emptySet<String>(), one.files)
    }
}
