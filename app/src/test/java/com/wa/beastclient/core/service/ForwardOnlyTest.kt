package com.wa.beastclient.core.service

import com.wa.beastclient.data.db.MessageEntity
import com.wa.beastclient.data.db.fitForDatabase
import com.wa.beastclient.data.db.keepFurthestStatus
import com.wa.beastclient.ui.components.firstScheduleTime
import com.wa.beastclient.ui.components.readMoreCut
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class ForwardOnlyTest {
    private fun msg(status: String, delivered: Long = 0, read: Long = 0, played: Long = 0) = MessageEntity(
        id = "a", chatJid = "c@s.whatsapp.net", senderJid = "me", senderName = "You", isFromMe = true,
        timestamp = 1L, body = "x", deliveryStatus = status, deliveredAt = delivered, readAt = read, playedAt = played
    )

    @Test
    fun savingAMessageAgainKeepsItsTicksAndTimes() {
        val kept = keepFurthestStatus(msg("PLAYED", 5, 6, 7), msg("SENT", 0, 9, 0))
        assertEquals("PLAYED", kept.deliveryStatus)
        assertEquals(listOf(5L, 6L, 7L), listOf(kept.deliveredAt, kept.readAt, kept.playedAt))
        assertEquals("READ", keepFurthestStatus(msg("SENT"), msg("READ", 0, 3)).deliveryStatus)
    }

    @Test
    fun onePersonStoppingLeavesTheOthersTyping() {
        val people = TypingPeople()
        people.update("g", "ali", "typing", "Ali")
        people.update("g", "nora", "typing", "Nora")
        assertEquals("Ali", people.update("g", "nora", "", "")?.name)
        assertTrue(people.isTyping("g", "ali"))
        assertNull(people.update("g", "ali", "", ""))
    }

    @Test
    fun theFirstScheduleTimeIsNeverSecondsAway() {
        fun at(h: Int, m: Int) = Calendar.getInstance().apply { set(2026, 5, 10, h, m, 40) }.timeInMillis
        assertEquals(15, firstScheduleTime(at(14, 20)).get(Calendar.HOUR_OF_DAY))
        assertEquals(16, firstScheduleTime(at(14, 59)).get(Calendar.HOUR_OF_DAY))
    }

    @Test
    fun eachReadMoreOpensOneMorePart() {
        val text = "word ".repeat(2_000)
        val shown = (1..10).map { readMoreCut(text, it)?.length ?: text.length }
        assertEquals(shown.sorted(), shown)
        assertTrue(shown[0] <= 700 && shown[1] in 2_500..3_200 && shown.last() == text.length)
        val list = "a\n".repeat(200)
        assertTrue(readMoreCut(list, 2)!!.length > readMoreCut(list, 1)!!.length)
    }

    @Test
    fun aHugeMessageIsShortenedAndNormalOnesAreLeftAlone() {
        val normal = msg("SENT").copy(body = "hi".repeat(4_000), quotedBody = "x".repeat(900))
        assertEquals(normal, normal.fitForDatabase())
        val huge = normal.copy(body = "\uD83D\uDE00".repeat(400_000), quotedBody = "q".repeat(900_000), interactiveJson = "{".repeat(900_000))
            .fitForDatabase()
        assertEquals(65_536, huge.body.length)
        assertEquals(1_000, huge.quotedBody?.length)
        assertEquals("", huge.interactiveJson)
    }
}
