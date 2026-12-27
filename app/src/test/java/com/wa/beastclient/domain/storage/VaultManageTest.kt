package com.wa.beastclient.domain.storage

import org.junit.Assert.assertEquals
import org.junit.Test

class VaultManageTest {
    private val day = 24L * 60L * 60L * 1000L
    private val now = 1000 * day
    private val a = VaultEntry("/a", now - 2 * day, 10)
    private val b = VaultEntry("/b", now - 40 * day, 30)
    private val c = VaultEntry("/c", now - 40 * day, 10)
    private val noDate = VaultEntry("/n", 0, 5)

    @Test
    fun sorts() {
        val all = listOf(c, a, b)
        assertEquals(listOf(a, b, c), sortVault(all, VaultSort.NEWEST))
        assertEquals(listOf(b, c, a), sortVault(all, VaultSort.OLDEST))
        assertEquals(listOf(b, a, c), sortVault(all, VaultSort.LARGEST))
    }

    @Test
    fun olderThanLeavesNewerAndUndatedItems() {
        val all = listOf(a, b, c, noDate)
        assertEquals(listOf(a, b, c), vaultOlderThan(all, 1, now))
        assertEquals(listOf(b, c), vaultOlderThan(all, 7, now))
        assertEquals(emptyList<VaultEntry>(), vaultOlderThan(all, 90, now))
        // Exactly as old as the limit is not older.
        assertEquals(emptyList<VaultEntry>(), vaultOlderThan(listOf(a), 2, now))
    }

    @Test
    fun onlyPicksFromTheOpenFolderAreDeleted() {
        assertEquals(listOf(a), pickedInFolder(listOf(a, b), setOf("/a", "/elsewhere")))
    }
}
