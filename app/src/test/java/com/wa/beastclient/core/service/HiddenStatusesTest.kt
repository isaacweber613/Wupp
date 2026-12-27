package com.wa.beastclient.core.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HiddenStatusesTest {
    @Test
    fun keepsNamesWithSpacesAndEmptyNames() {
        val people = mapOf("123" to "Anna Maria", "456" to "")
        assertEquals(people, HiddenStatuses.decode(HiddenStatuses.encode(people)))
        assertEquals(emptyMap<String, String>(), HiddenStatuses.decode(""))
    }

    @Test
    fun matchesAnyDeviceOfThePerson() {
        val people = mapOf("123" to "Anna")
        assertTrue(HiddenStatuses.isHidden(people, "123:7@s.whatsapp.net"))
        assertFalse(HiddenStatuses.isHidden(people, "1234@s.whatsapp.net"))
    }
}
