package com.wa.beastclient.ui.screens

import com.wa.beastclient.data.db.StatusEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StatusListTest {
    private fun status(id: String, revoked: Boolean = false) =
        StatusEntity(id = id, senderJid = "15550001@s.whatsapp.net", timestamp = 1L, isRevoked = revoked)

    @Test
    fun ringShowsNewSeenAndDeletedPieces() {
        val parts = statusRingParts(listOf(status("a"), status("b"), status("c", revoked = true))) { it.id == "a" }
        assertEquals(listOf(RingPart.SEEN, RingPart.NEW, RingPart.DELETED), parts)
    }

    @Test
    fun oneUpdateIsAFullCircle() = assertEquals(listOf(-90f to 360f), ringArcs(1))

    @Test
    fun piecesAndGapsFillTheCircle() {
        for (n in listOf(2, 9, 30, 120)) {
            val arcs = ringArcs(n)
            assertEquals(n, arcs.size)
            val step = 360f / n
            assertTrue(arcs.all { it.second > 0f && it.second >= step * 0.6f - 0.01f || it.second > step - 14.01f })
            assertTrue(arcs.zipWithNext().all { (a, b) -> a.first + a.second < b.first })
        }
        assertTrue(ringArcs(0).isEmpty())
    }
}
