package com.wa.beastclient.ui.components

import com.wa.beastclient.domain.scheduling.ScheduledMessage
import com.wa.beastclient.domain.scheduling.ScheduledStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class PendingScheduledBarTest {
    private fun item(id: String, at: Long, chat: String = "a", status: ScheduledStatus = ScheduledStatus.PENDING, retry: Long = 0) =
        ScheduledMessage(id = id, chatJid = chat, text = id, scheduledEpochMs = at, status = status, retryAtMs = retry)

    @Test
    fun onlyThisChatsWaitingOnesNextFirst() {
        val all = listOf(
            item("late", 30), item("other", 1, chat = "b"), item("sent", 2, status = ScheduledStatus.SENT),
            item("paused", 3, status = ScheduledStatus.PAUSED), item("retrying", 5, retry = 40), item("soon", 20)
        )
        assertEquals(listOf("soon", "late", "retrying"), pendingFor(all, "a").map { it.id })
    }
}
