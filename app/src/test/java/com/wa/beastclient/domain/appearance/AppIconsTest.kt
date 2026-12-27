package com.wa.beastclient.domain.appearance

import com.wa.beastclient.ui.components.shownReceipt
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Test

class AppIconsTest {
    @Test
    fun everyIconHasOneLauncherEntryAndOnlyTheDefaultStartsOn() {
        val manifest = File("src/main/AndroidManifest.xml").readText()
        val entries = Regex("<activity-alias(.*?)</activity-alias>", RegexOption.DOT_MATCHES_ALL).findAll(manifest)
            .map { it.value }.filter { "category.LAUNCHER" in it }
            .associate { Regex("android:name=\"\\.(\\w+)\"").find(it)!!.groupValues[1] to ("android:enabled=\"true\"" in it) }
        assertEquals(AppIcon.entries.map { it.alias }.toSet(), entries.keys)
        assertEquals(listOf(AppIcon.TEAL.alias), entries.filterValues { it }.keys.toList())
    }

    @Test
    fun readMessagesLookDeliveredOnlyWhenHidden() {
        assertEquals("READ", shownReceipt("READ", hideReads = false))
        assertEquals("DELIVERED", shownReceipt("READ", hideReads = true))
        assertEquals("DELIVERED", shownReceipt("PLAYED", hideReads = true))
        assertEquals("SENT", shownReceipt("SENT", hideReads = true))
        assertEquals("FAILED", shownReceipt("FAILED", hideReads = true))
    }
}
