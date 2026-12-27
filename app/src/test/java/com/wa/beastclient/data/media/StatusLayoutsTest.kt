package com.wa.beastclient.data.media

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StatusLayoutsTest {
    @Test
    fun everyLayoutHoldsAllPhotosAndFillsThePicture() {
        for (count in StatusLayouts.MIN_PHOTOS..StatusLayouts.MAX_PHOTOS) {
            val layouts = StatusLayouts.forCount(count)
            assertTrue(layouts.size >= 2)
            layouts.forEach { cells ->
                assertEquals(count, cells.size)
                assertEquals(1f, cells.map { it.w * it.h }.sum(), 0.001f)
                cells.forEach {
                    assertTrue(it.x >= 0f && it.y >= 0f && it.x + it.w <= 1.001f && it.y + it.h <= 1.001f)
                }
            }
        }
    }

    @Test
    fun otherCountsHaveNoLayout() {
        assertTrue(StatusLayouts.forCount(1).isEmpty())
        assertTrue(StatusLayouts.forCount(7).isEmpty())
    }

    @Test
    fun cropKeepsTheMiddle() {
        assertArrayEquals(intArrayOf(100, 0, 300, 200), StatusLayouts.centerCrop(400, 200, 50f, 50f))
        assertArrayEquals(intArrayOf(0, 100, 200, 300), StatusLayouts.centerCrop(200, 400, 50f, 50f))
    }
}
