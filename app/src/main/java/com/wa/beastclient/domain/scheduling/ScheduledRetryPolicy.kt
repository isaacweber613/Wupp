package com.wa.beastclient.domain.scheduling

/** How one try of a scheduled message ended. */
internal sealed interface ScheduledOutcome {
    data object Sent : ScheduledOutcome

    /** In the chat, waiting for a connection. Not a failed try. */
    data class Waiting(val messageId: String) : ScheduledOutcome
    data class Failed(val reason: String, val messageId: String = "") : ScheduledOutcome
}

/** What happens to a scheduled message after a try. Up to five tries, further apart each time. */
internal object ScheduledRetryPolicy {
    const val MAX_TRIES = 5

    /** Waits after the first, second, third and fourth failed try. */
    private val WAITS_MS = longArrayOf(30_000L, 2 * 60_000L, 10 * 60_000L, 30 * 60_000L)
    private const val CHECK_AGAIN_MS = 15 * 60_000L

    fun after(item: ScheduledMessage, outcome: ScheduledOutcome, nowMs: Long): ScheduledMessage = when (outcome) {
        ScheduledOutcome.Sent -> nextRound(item, nowMs, reason = null)
        is ScheduledOutcome.Waiting -> item.copy(
            messageId = outcome.messageId,
            retryAtMs = nowMs + CHECK_AGAIN_MS,
            lastTriggeredAtMs = nowMs
        )
        is ScheduledOutcome.Failed -> {
            val tries = item.attempts + 1
            if (tries < MAX_TRIES) {
                item.copy(
                    attempts = tries,
                    retryAtMs = nowMs + WAITS_MS[tries - 1],
                    messageId = outcome.messageId.ifBlank { item.messageId },
                    failureReason = outcome.reason,
                    lastTriggeredAtMs = nowMs
                )
            } else {
                nextRound(item.copy(messageId = outcome.messageId.ifBlank { item.messageId }), nowMs, outcome.reason)
            }
        }
    }

    /**
     * Done with this time, sent ([reason] null) or given up. A repeating message moves on to its
     * next time, counted from the time that was chosen, so a late try never shifts it.
     */
    private fun nextRound(item: ScheduledMessage, nowMs: Long, reason: String?): ScheduledMessage {
        val next = computeNextTriggerEpoch(item.scheduledEpochMs, item.repeatType, item.customDaysOfWeek, nowMs)
            ?: return item.copy(
                status = if (reason == null) ScheduledStatus.SENT else ScheduledStatus.FAILED,
                attempts = 0,
                retryAtMs = 0L,
                failureReason = reason,
                lastTriggeredAtMs = nowMs
            )
        return item.copy(
            scheduledEpochMs = next,
            attempts = 0,
            retryAtMs = 0L,
            messageId = "",
            failureReason = reason,
            lastTriggeredAtMs = nowMs
        )
    }
}
