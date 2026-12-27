package com.wa.beastclient.domain.storage

/** One saved file in a Media Vault folder, reduced to what sorting and picking need. */
data class VaultEntry(val path: String, val timeMs: Long, val bytes: Long)

enum class VaultSort { NEWEST, OLDEST, LARGEST }

/** The ages "delete older than" offers, in days. The person picks one; nothing is deleted by age on its own. */
internal val VAULT_AGE_DAYS = listOf(1, 7, 30, 90, 365)

private const val DAY_MS = 24L * 60L * 60L * 1000L

/** Items that tie go newest first, then by path, so the grid never reshuffles by itself. */
internal fun sortVault(items: List<VaultEntry>, sort: VaultSort): List<VaultEntry> {
    val newest = compareByDescending<VaultEntry> { it.timeMs }.thenBy { it.path }
    return items.sortedWith(
        when (sort) {
            VaultSort.NEWEST -> newest
            VaultSort.OLDEST -> compareBy<VaultEntry> { it.timeMs }.thenBy { it.path }
            VaultSort.LARGEST -> compareByDescending<VaultEntry> { it.bytes }.then(newest)
        }
    )
}

/** Items older than [days]. One without a known date is never counted as old. */
internal fun vaultOlderThan(items: List<VaultEntry>, days: Int, nowMs: Long): List<VaultEntry> =
    items.filter { it.timeMs > 0L && it.timeMs < nowMs - days * DAY_MS }

/** The picked items that are still in the open folder. */
internal fun pickedInFolder(items: List<VaultEntry>, picked: Set<String>): List<VaultEntry> =
    items.filter { it.path in picked }
