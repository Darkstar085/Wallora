package com.darkstar.wallora

import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainActivityTest {
    @Test
    fun mainActivityLaunchesAndInitializesApplicationStores() {
        val prefs = ApplicationProvider.getApplicationContext<WalloraApplication>().preferences
        val previousGlass = prefs.liquidGlass
        // Vitro ToneCapture ImageReader throws DirectByteBuffer inaccessible on API 37 emulator
        prefs.updateLiquidGlass(false)
        try {
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                assertEquals(Lifecycle.State.RESUMED, scenario.state)
                scenario.onActivity { activity ->
                    val app = activity.application as WalloraApplication
                    assertNotNull(app.repository)
                    assertNotNull(app.favorites)
                    assertNotNull(app.imageCache)
                    assertNotNull(app.preferences)
                }
            }
        } finally {
            prefs.updateLiquidGlass(previousGlass)
        }
    }
}
