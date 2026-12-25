package com.wa.beastclient.domain.scheduling

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class ScheduledRetryPolicyTest {
    private val nine = Calendar.getInstance().apply { set(2026, Calendar.DECEMBER, 1, 9, 0, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis
    private val once = ScheduledMessage(id = "a", chatJid = "c", text = "hi", scheduledEpochMs = nine)
    private val fail = ScheduledOutcome.Failed("no")

    @Test
    fun givesUpAfterFiveTriesFurtherAndFurtherApart() {
        var item = once
        var now = nine
        val waits = ArrayList<Long>()
        repeat(4) {
            item = ScheduledRetryPolicy.after(item, fail, now)
            assertEquals(ScheduledStatus.PENDING, item.status)
            waits += item.dueAtMs - now
            now = item.dueAtMs
        }
        assertEquals(waits.sorted().distinct(), waits)
        item = ScheduledRetryPolicy.after(item, fail, now)
        assertEquals(ScheduledStatus.FAILED, item.status)
        assertEquals("no", item.failureReason)
    }

    @Test
    fun lateTriesDontMoveARepeatingMessage() {
        val daily = once.copy(repeatType = ScheduledRepeatType.DAILY)
        val failed = ScheduledRetryPolicy.after(daily, fail, nine)
        val sent = ScheduledRetryPolicy.after(failed, ScheduledOutcome.Sent, failed.dueAtMs)
        assertEquals(9 to 0, Calendar.getInstance().apply { timeInMillis = sent.scheduledEpochMs }.let { it[Calendar.HOUR_OF_DAY] to it[Calendar.MINUTE] })
        assertEquals(sent.scheduledEpochMs, sent.dueAtMs)
        assertEquals("", sent.messageId)
    }

    @Test
    fun aRepeatingMessageGoesOnAfterADayThatFailed() {
        var item = once.copy(repeatType = ScheduledRepeatType.DAILY)
        repeat(5) { item = ScheduledRetryPolicy.after(item, fail, item.dueAtMs) }
        assertEquals(ScheduledStatus.PENDING, item.status)
        assertEquals("no", item.failureReason)
        assertTrue(item.scheduledEpochMs > nine)
    }

    @Test
    fun waitingForAConnectionIsNotAFailedTry() {
        val item = ScheduledRetryPolicy.after(once, ScheduledOutcome.Waiting("m1"), nine)
        assertEquals(0, item.attempts)
        assertEquals("m1", item.messageId)
        assertTrue(item.dueAtMs > nine)
    }

    @Test
    fun survivesBeingSavedAndOldListsStillLoad() {
        val item = ScheduledRetryPolicy.after(once, ScheduledOutcome.Failed("no", "m1"), nine)
        assertEquals(listOf(item), ScheduledMessageManager.decodeMessagesJson(ScheduledMessageManager.encodeMessagesJson(listOf(item))))
        val old = """[{"id":"a","chatJid":"c","chatTitle":"","text":"hi","scheduledEpochMs":$nine,"repeatType":"ONCE","status":"PENDING","createdAtMs":1,"lastTriggeredAtMs":0,"customDaysOfWeek":[]}]"""
        assertEquals(nine, ScheduledMessageManager.decodeMessagesJson(old).single().dueAtMs)
    }
}
