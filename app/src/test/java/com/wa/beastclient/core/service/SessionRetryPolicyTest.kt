package com.wa.beastclient.core.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SessionRetryPolicyTest {
    @Test
    fun triesTwiceSpacedOutThenAcceptsIt() {
        val p = SessionRetryPolicy()
        assertEquals(30_000L, p.onRejected("401", false, 0))
        assertEquals(180_000L, p.onRejected("401", false, 40_000))
        assertNull(p.onRejected("401", false, 300_000))
    }

    @Test
    fun unlinkingOnThePhoneAndOtherCodesAreFinal() {
        val p = SessionRetryPolicy()
        assertNull(p.onRejected("401", true, 0))
        for (code in listOf("516", "403", "406", "")) assertNull(p.onRejected(code, false, 0))
    }

    /** Connects, gets turned away at once, connects again: that must not go on forever. */
    @Test
    fun shortConnectionsDontStartTheCountOver() {
        val p = SessionRetryPolicy()
        var now = 0L
        var retries = 0
        repeat(10) {
            p.onConnected(now)
            now += 5_000
            if (p.onRejected("401", false, now) != null) retries++
        }
        assertEquals(2, retries)
    }

    @Test
    fun aLongConnectionStartsTheCountOver() {
        val p = SessionRetryPolicy()
        p.onRejected("401", false, 0)
        p.onRejected("401", false, 0)
        p.onConnected(1_000)
        assertEquals(30_000L, p.onRejected("401", false, 1_000 + SessionRetryPolicy.STABLE_MS))
    }
}
