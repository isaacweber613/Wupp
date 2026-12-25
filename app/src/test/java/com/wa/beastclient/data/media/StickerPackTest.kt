package com.wa.beastclient.data.media

import android.app.Application
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class StickerPackTest {
    @Test
    fun packsAreKeptRenamedMovedAndDeleted() {
        val app = RuntimeEnvironment.getApplication()
        val store = CustomStickerStore.getInstance(app)
        val source = File(app.cacheDir, "s.webp").apply { writeText("sticker") }
        assertTrue(store.addToPack(source, " Cats "))
        assertFalse(store.addToPack(source, "Cats"))
        assertTrue(store.addToPack(source, "Dogs"))
        source.delete()

        store.refresh()
        assertEquals(listOf("Cats", "Dogs"), store.stickers.value.map { it.pack }.sorted())
        assertTrue(store.stickers.value.all { File(it.filePath).readText() == "sticker" })

        store.renamePack("Dogs", "Puppies")
        store.moveToPack(store.stickers.value.first { it.pack == "Cats" }.id, CustomStickerStore.PACK_NAME)
        assertEquals(listOf("", "Puppies"), store.stickers.value.map { it.pack }.sorted())

        val file = File(store.stickers.value.first { it.pack == "Puppies" }.filePath)
        store.deletePack("Puppies")
        store.refresh()
        assertFalse(file.exists())
        assertEquals(listOf(""), store.stickers.value.map { it.pack })
    }
}
