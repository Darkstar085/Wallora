package com.darkstar.wallora.ui

import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.testTag
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.darkstar.wallora.R
import com.darkstar.wallora.data.FavoriteStore
import com.darkstar.wallora.data.PreferencesStore
import com.darkstar.wallora.data.ImageCacheManager
import com.darkstar.wallora.data.WallpaperRepository
import com.darkstar.wallora.model.Wallpaper
import com.darkstar.wallora.ui.components.LocalImageCacheManager
import com.darkstar.wallora.ui.components.WallpaperCard
import com.darkstar.wallora.ui.onboarding.OnboardingScreen
import com.darkstar.wallora.ui.theme.LocalLiquidGlassEnabled
import com.darkstar.wallora.ui.theme.WalloraTheme
import java.io.File
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WalloraUiInstrumentedTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun isolatedContext(): Pair<Context, File> {
        val base = ApplicationProvider.getApplicationContext<Context>()
        val tempDir = File(base.cacheDir, "ui-test-${UUID.randomUUID()}").apply { mkdirs() }
        val context = object : ContextWrapper(base) {
            override fun getFilesDir(): File = tempDir
            override fun getCacheDir(): File = File(tempDir, "cache").apply { mkdirs() }
            override fun getSharedPreferences(name: String?, mode: Int): android.content.SharedPreferences {
                return base.getSharedPreferences("ui-test-${tempDir.name}-$name", mode)
            }
        }
        return context to tempDir
    }

    @Test
    fun wallpaperCardClickAndFavoriteToggleWork() {
        val (context, tempDir) = isolatedContext()
        try {
            val preferences = PreferencesStore(context).apply {
                updateLiquidGlass(false)
            }
            val favoriteStore = FavoriteStore(context)
            val imageCache = ImageCacheManager(context)
            val wallpaper = Wallpaper(
                id = "card-1",
                title = "Blue Peak",
                category = "Nature",
                width = 1080,
                height = 1920,
                format = "jpg",
                path = "Mobile/Nature/blue-peak.jpg",
                url = "https://example.com/blue-peak.jpg",
            )
            var clickedId: String? = null

            composeRule.setContent {
                WalloraTheme(preferences = preferences) {
                    CompositionLocalProvider(
                        LocalImageCacheManager provides imageCache,
                        LocalLiquidGlassEnabled provides false,
                    ) {
                        WallpaperCard(
                            wallpaper = wallpaper,
                            favoriteStore = favoriteStore,
                            modifier = Modifier.testTag("card-1"),
                            onClick = { clickedId = wallpaper.id },
                        )
                    }
                }
            }

            composeRule.onNodeWithTag("card-1").assertIsDisplayed().performClick()
            assertEquals("card-1", clickedId)

            val addLabel = context.getString(R.string.add_to_favorites)
            val removeLabel = context.getString(R.string.remove_from_favorites)
            composeRule.onNodeWithContentDescription(addLabel).performClick()
            composeRule.waitForIdle()
            assertTrue(favoriteStore.contains("card-1"))
            composeRule.onNodeWithContentDescription(removeLabel).assertIsDisplayed()
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun wallpaperGridCardsBecomeDisplayedWhenScrolledIntoViewport() {
        val (context, tempDir) = isolatedContext()
        try {
            val preferences = PreferencesStore(context).apply {
                updateLiquidGlass(false)
            }
            val favoriteStore = FavoriteStore(context)
            val imageCache = ImageCacheManager(context)
            val wallpapers = (1..10).map { i ->
                Wallpaper(
                    id = "scroll-$i",
                    title = "Wall $i",
                    category = "Abstract",
                    width = 1080,
                    height = 1920,
                    format = "jpg",
                    path = "Mobile/Abstract/wall-$i.jpg",
                    url = "https://example.com/wall-$i.jpg",
                )
            }

            composeRule.setContent {
                WalloraTheme(preferences = preferences) {
                    CompositionLocalProvider(
                        LocalImageCacheManager provides imageCache,
                        LocalLiquidGlassEnabled provides false,
                    ) {
                        val gridState = rememberLazyGridState()
                        Box(Modifier.fillMaxSize()) {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(2),
                                state = gridState,
                                modifier = Modifier
                                    .testTag("wallpaper-grid")
                                    .height(420.dp),
                            ) {
                                items(wallpapers, key = { it.id }) { item ->
                                    WallpaperCard(
                                        wallpaper = item,
                                        favoriteStore = favoriteStore,
                                        modifier = Modifier.testTag(item.id),
                                        onClick = {},
                                    )
                                }
                            }
                        }
                    }
                }
            }

            composeRule.onNodeWithTag("wallpaper-grid").performScrollToIndex(9)
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("scroll-10").assertIsDisplayed()
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun onboardingScreenRendersWithAppThemeAccents() {
        val (context, tempDir) = isolatedContext()
        try {
            val preferences = PreferencesStore(context).apply {
                updateLiquidGlass(false)
            }
            val imageCache = ImageCacheManager(context)
            val repository = WallpaperRepository(context)
            composeRule.setContent {
                WalloraTheme(preferences = preferences) {
                    CompositionLocalProvider(
                        LocalImageCacheManager provides imageCache,
                        LocalLiquidGlassEnabled provides false,
                    ) {
                        OnboardingScreen(repository = repository, onComplete = {})
                    }
                }
            }
            composeRule.onNodeWithText(context.getString(R.string.onboarding_cta_1)).assertIsDisplayed()
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
