package com.wa.beastclient.data.db

import android.app.Application
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class SearchMediaTest {
    @Before
    fun setUp() = WaUiDatabase.closeAndResetInstance()

    @After
    fun tearDown() = WaUiDatabase.closeAndResetInstance()

    @Test
    fun findsMediaByCaptionAndByChatButNeverViewOnce() = runBlocking {
        val dao = WaUiDatabase.getInstance(RuntimeEnvironment.getApplication()).waDao()
        suspend fun add(id: String, chat: String, type: String, body: String, once: Boolean = false) = dao.upsertMessage(
            MessageEntity(id = id, chatJid = chat, senderJid = "s", timestamp = id.length.toLong(), body = body, msgType = type, isViewOnce = once)
        )
        add("a", "nora", "IMAGE", "The beach house")
        add("bb", "nora", "TEXT", "beach tomorrow")
        add("ccc", "beach", "VIDEO", "")
        add("dddd", "nora", "DOCUMENT", "invoice.pdf")
        add("eeeee", "beach", "IMAGE", "beach", once = true)
        add("ffffff", "status@broadcast", "IMAGE", "beach")
        assertEquals(listOf("ccc", "a"), dao.searchMedia("beach", listOf("beach")).map { it.id })
        assertEquals(listOf("a"), dao.searchMedia("beach", emptyList()).map { it.id })
    }
}
