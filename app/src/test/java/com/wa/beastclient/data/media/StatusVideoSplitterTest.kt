package com.wa.beastclient.data.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StatusVideoSplitterTest {
    @Test
    fun shortVideosStayWhole() {
        assertEquals(1, StatusVideoSplitter.parts(12_000L).size)
        assertEquals(1, StatusVideoSplitter.parts(90_000L).size)
        assertEquals(1, StatusVideoSplitter.parts(90_400L).size)
        assertTrue(StatusVideoSplitter.parts(0L).isEmpty())
    }

    @Test
    fun longVideosBecomeEqualPartsWithoutHoles() {
        val parts = StatusVideoSplitter.parts(200_000L)
        assertEquals(3, parts.size)
        assertEquals(0L, parts.first().first)
        assertEquals(200_000L, parts.last().last)
        assertTrue(parts.zipWithNext().all { (a, b) -> a.last == b.first })
        assertTrue(parts.all { it.last - it.first <= 90_000L })
        assertEquals(2, StatusVideoSplitter.parts(91_000L).size)
    }
}
