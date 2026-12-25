package com.wa.beastclient.domain.appearance

import android.app.Application
import com.wa.beastclient.domain.stealth.StealthMatrixManager
import com.wa.beastclient.ui.theme.WuppThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class SavedLooksTest {
    @Test
    fun bringsTheLookBackAndLeavesPrivacyAlone() {
        val context = RuntimeEnvironment.getApplication()
        StealthMatrixManager.init(context)
        HomeAppearanceManager.init(context)
        ModsOptions.init(context)
        SavedLooks.init(context)
        StealthMatrixManager.updateConfig {
            it.copy(themeMode = WuppThemeMode.TEAL, glassBlurPercent = 150, chatWallpaperUri = "file:/w/a.jpg", chatWallpaperDim = 0.5f, hideReadReceipts = true)
        }
        ModsOptions.update { it.copy(photoCorners = 20) }
        SavedLooks.saveCurrent(" Mine ")

        StealthMatrixManager.updateConfig {
            it.copy(themeMode = WuppThemeMode.STANDARD, glassBlurPercent = 100, chatWallpaperUri = "", chatWallpaperDim = 0f, hideReadReceipts = false)
        }
        ModsOptions.update { ModsConfig(titleOpensLocked = false) }
        assertTrue("/w/a.jpg" in StealthMatrixManager.referencedWallpaperFilePaths())

        // As after a restart.
        SavedLooks.init(context)
        val look = SavedLooks.looks.value.single()
        assertEquals("Mine", look.name)
        SavedLooks.use(look)
        val now = StealthMatrixManager.config.value
        assertEquals(WuppThemeMode.TEAL, now.themeMode)
        assertEquals(150, now.glassBlurPercent)
        assertEquals("file:/w/a.jpg", now.chatWallpaperUri)
        assertEquals(0.5f, now.chatWallpaperDim)
        assertFalse(now.hideReadReceipts)
        assertEquals(20, ModsOptions.config.value.photoCorners)
        assertFalse(ModsOptions.config.value.titleOpensLocked)

        SavedLooks.saveCurrent("mine")
        assertEquals(1, SavedLooks.looks.value.size)
        SavedLooks.delete(SavedLooks.looks.value.single())
        assertTrue(SavedLooks.looks.value.isEmpty())
    }
}
