package com.wa.beastclient.domain.contacts

import androidx.compose.runtime.mutableStateMapOf

/**
 * Counts how often each person's or group's photo was replaced. A new photo is saved over the old
 * file, so the path alone never tells the screen that the picture is a different one.
 */
object AvatarRevisions {
    private val counts = mutableStateMapOf<String, Int>()

    private fun key(jid: String): String = jid.substringBefore("@").substringBefore(":")

    fun of(jid: String): Int = counts[key(jid)] ?: 0

    fun bump(vararg jids: String) {
        jids.map(::key).filter { it.isNotBlank() }.distinct().forEach { counts[it] = (counts[it] ?: 0) + 1 }
    }
}
