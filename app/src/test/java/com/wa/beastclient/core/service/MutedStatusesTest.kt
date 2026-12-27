package com.wa.beastclient.core.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MutedStatusesTest {
    private val lid = "998877@lid"
    private val phone = "15550001111@s.whatsapp.net"

    @Test
    fun aMuteCoversBothAddressesOfAPerson() {
        val people = MutedStatuses.withChange(emptyMap(), listOf(lid, phone), true)
        assertTrue(MutedStatuses.isMuted(people, "15550001111:3@s.whatsapp.net"))
        assertTrue(MutedStatuses.isMuted(people, lid))
        assertEquals(lid, people["15550001111"])
        assertFalse(MutedStatuses.isMuted(people, "15550002222@s.whatsapp.net"))
    }

    @Test
    fun unmutingOneAddressUnmutesThePerson() {
        val people = MutedStatuses.withChange(emptyMap(), listOf(lid, phone), true) + ("1" to "1@lid")
        assertEquals(mapOf("1" to "1@lid"), MutedStatuses.withChange(people, listOf(phone), false))
    }

    @Test
    fun savedListSurvives() {
        val people = MutedStatuses.withChange(emptyMap(), listOf(lid, phone), true)
        assertEquals(people, MutedStatuses.decode(MutedStatuses.encode(people)))
        assertEquals(emptyMap<String, String>(), MutedStatuses.decode("broken"))
    }
}
