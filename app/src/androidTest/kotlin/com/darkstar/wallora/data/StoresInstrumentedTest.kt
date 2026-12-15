package com.darkstar.wallora.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.darkstar.wallora.model.AccentGradient
import com.darkstar.wallora.model.AccentStyle
import com.darkstar.wallora.model.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StoresInstrumentedTest {
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("wallora_preferences", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun favoriteStorePersistsTogglesAcrossInstances() {
        val store = FavoriteStore(context)
        assertFalse(store.contains("wall-1"))

        store.toggle("wall-1")
        assertTrue(store.contains("wall-1"))
        assertTrue("wall-1" in FavoriteStore(context).favoriteIds.value)

        store.toggle("wall-1")
        assertFalse(FavoriteStore(context).contains("wall-1"))
    }

    @Test
    fun preferencesStorePersistsThemeDynamicColorsAndDownloadUri() {
        val store = PreferencesStore(context)
        store.updateThemeMode(ThemeMode.DARK)
        store.updatePureBlack(true)
        store.updateDynamicColors(false)
        store.updateCustomColor(0xFF42A5F5.toInt())
        store.updateAccentStyle(AccentStyle.GRADIENT)
        store.updateAccentGradient(AccentGradient.OCEAN)
        store.updateLiquidGlass(false)
        store.updateDownloadLocationUri("content://tree/test")

        val reloaded = PreferencesStore(context)
        assertEquals(ThemeMode.DARK, reloaded.themeMode)
        assertTrue(reloaded.pureBlack)
        assertFalse(reloaded.dynamicColors)
        assertEquals(0xFF42A5F5.toInt(), reloaded.customColor)
        assertEquals(AccentStyle.GRADIENT, reloaded.accentStyle)
        assertEquals(AccentGradient.OCEAN, reloaded.accentGradient)
        assertFalse(reloaded.liquidGlass)
        assertEquals("content://tree/test", reloaded.downloadLocationUri)
    }
}
