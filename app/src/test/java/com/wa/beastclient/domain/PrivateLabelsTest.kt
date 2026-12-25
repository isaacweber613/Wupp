package com.wa.beastclient.domain

import android.app.Application
import android.app.NotificationManager
import com.wa.beastclient.core.service.ChatSoundChannels
import com.wa.beastclient.domain.chat.PrivateLabels
import com.wa.beastclient.domain.contacts.ParticipantDisplayResolver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class PrivateLabelsTest {
    private val context get() = RuntimeEnvironment.getApplication()

    @Test
    fun survivesARestartAndCanBeTakenAway() {
        PrivateLabels.reload(context)
        val picture = File(context.cacheDir, "p.jpg").apply { writeText("a") }
        PrivateLabels.setPhoto("chat", picture)
        val first = PrivateLabels.photo("chat")!!
        PrivateLabels.setPhoto("chat", picture.apply { writeText("b") })
        assertFalse(File(first).exists())
        PrivateLabels.setNickname(listOf("1@s.whatsapp.net", "2@lid", ""), " Dev ")
        PrivateLabels.setSound("chat", "")

        PrivateLabels.reload(context)
        assertEquals("b", File(PrivateLabels.photo("chat")!!).readText())
        assertEquals("", PrivateLabels.sound("chat"))
        assertEquals("Dev", ParticipantDisplayResolver.resolve(rawJidOrText = "2@lid", explicitName = "Real").primary)
        assertEquals("Dev", ParticipantDisplayResolver.resolve(rawJidOrText = "1@s.whatsapp.net", explicitName = "Real").primary)

        PrivateLabels.setPhoto("chat", null)
        PrivateLabels.setNickname(listOf("1@s.whatsapp.net", "2@lid"), "")
        PrivateLabels.setSound("chat", null)
        assertNull(PrivateLabels.photo("chat"))
        assertNull(PrivateLabels.sound("chat"))
        assertEquals("~ Real", ParticipantDisplayResolver.resolve(rawJidOrText = "1@s.whatsapp.net", explicitName = "Real").primary)
    }

    @Test
    fun aNewSoundGetsANewChannelAndTheOldOneGoes() {
        PrivateLabels.reload(context)
        val manager = context.getSystemService(NotificationManager::class.java)
        assertEquals("normal", ChatSoundChannels.channelFor(manager, "chat", "Nora", "normal"))
        PrivateLabels.setSound("chat", "content://one")
        val one = ChatSoundChannels.channelFor(manager, "chat", "Nora", "normal")
        assertEquals("content://one", manager.getNotificationChannel(one).sound.toString())
        PrivateLabels.setSound("chat", "")
        val silent = ChatSoundChannels.channelFor(manager, "chat", "Nora", "normal")
        assertNotEquals(one, silent)
        assertNull(manager.getNotificationChannel(one))
        assertNull(manager.getNotificationChannel(silent).sound)
        assertTrue(manager.notificationChannels.size == 1)
        PrivateLabels.setSound("chat", null)
    }
}
