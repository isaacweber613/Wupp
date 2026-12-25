package com.wa.beastclient.core.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MuteEndTest {
    private val now = 1_800_000_000_000L

    @Test
    fun readsSecondsMillisecondsAndOldOversizedValues() {
        assertEquals(now, MuteEnd.toMillis(now / 1_000L))
        assertEquals(now, MuteEnd.toMillis(now))
        assertEquals(now, MuteEnd.toMillis(now * 1_000L))
    }

    @Test
    fun timedMutesEndAndOpenEndedOnesDoNot() {
        assertTrue(MuteEnd.isOver(now - 1_000L, now))
        assertFalse(MuteEnd.isOver(now + 1_000L, now))
        assertFalse(MuteEnd.isOver(0L, now))
        assertFalse(MuteEnd.isOver(-1L, now))
        assertFalse(MuteEnd.isOver(Long.MAX_VALUE, now))
    }
}
