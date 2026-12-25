package com.wa.beastclient.data.media

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StatusMemoryGuardTest {
    private val mb = 1L shl 20

    @Test
    fun leavesRoomForItsCopiesAndForAndroid() {
        assertTrue(StatusMemoryGuard.fits(100 * mb, 600 * mb, 200 * mb))
        assertFalse(StatusMemoryGuard.fits(200 * mb, 600 * mb, 200 * mb))
        assertFalse(StatusMemoryGuard.fits(1, 100 * mb, 200 * mb))
    }
}
