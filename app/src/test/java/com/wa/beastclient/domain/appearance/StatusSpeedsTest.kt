package com.wa.beastclient.domain.appearance

import org.junit.Assert.assertEquals
import org.junit.Test

class StatusSpeedsTest {
    @Test
    fun defaultButtonStepsThroughFourSpeedsAndBack() {
        var speed = StatusSpeeds.start(StatusSpeeds.DEFAULT)
        val seen = List(5) { StatusSpeeds.label(speed).also { speed = StatusSpeeds.next(speed, StatusSpeeds.DEFAULT) } }
        assertEquals(listOf("1x", "1.25x", "1.5x", "2x", "1x"), seen)
    }

    @Test
    fun startsAtTheClosestSpeedWhenNormalIsOff() {
        assertEquals(1.25f, StatusSpeeds.start(listOf(0.5f, 1.25f, 3f)))
        assertEquals(0.5f, StatusSpeeds.next(3f, listOf(0.5f, 1.25f, 3f)))
    }

    @Test
    fun theLastSpeedStaysOn() {
        assertEquals(listOf(2f), StatusSpeeds.toggle(2f, listOf(2f)))
        assertEquals(listOf(1f), StatusSpeeds.toggle(2f, listOf(1f, 2f)))
        assertEquals(listOf(0.25f, 1f), StatusSpeeds.toggle(0.25f, listOf(1f)))
    }

    @Test
    fun savedTextSurvivesAndBadTextFallsBack() {
        assertEquals(StatusSpeeds.ALL, StatusSpeeds.fromText(StatusSpeeds.toText(StatusSpeeds.ALL)))
        assertEquals(StatusSpeeds.DEFAULT, StatusSpeeds.fromText(null))
        assertEquals(StatusSpeeds.DEFAULT, StatusSpeeds.fromText("9,abc"))
    }
}
