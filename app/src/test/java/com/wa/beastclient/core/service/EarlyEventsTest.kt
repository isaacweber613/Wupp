package com.wa.beastclient.core.service

import android.content.Context
import org.robolectric.annotation.Config
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class EarlyEventsTest {
    private val prefs = RuntimeEnvironment.getApplication().getSharedPreferences("early_test", Context.MODE_PRIVATE)

    private fun event(n: Int) = JSONObject().put("n", n)

    @Test
    fun aDeleteSurvivesARestartAndIsHandedOverOnce() {
        EarlyEvents(prefs).add("A", event(1))
        val afterRestart = EarlyEvents(prefs)
        assertTrue("A" in afterRestart)
        assertEquals(listOf(1), afterRestart.take("A").map { it.getInt("n") })
        assertTrue(afterRestart.take("A").isEmpty())
        assertFalse("A" in EarlyEvents(prefs))
    }

    @Test
    fun reactionsOnOneMessageKeepTheirOrder() {
        val events = EarlyEvents(prefs, perMessage = 2)
        (1..3).forEach { events.add("A", event(it)) }
        assertEquals(listOf(2, 3), events.take("A").map { it.getInt("n") })
    }

    @Test
    fun whenFullOnlyTheOldestGoes() {
        val events = EarlyEvents(prefs, maxMessages = 2)
        listOf("A", "B", "C").forEach { events.add(it, event(0)) }
        assertFalse("A" in events)
        assertTrue("B" in events && "C" in events)
    }
}
