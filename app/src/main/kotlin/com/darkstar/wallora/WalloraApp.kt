package com.darkstar.wallora

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.darkstar.wallora.R
import com.darkstar.wallora.data.AppUpdate
import com.darkstar.wallora.data.PreferencesStore
import com.darkstar.wallora.data.UpdateManager
import com.darkstar.wallora.model.Wallpaper
import com.darkstar.wallora.ui.components.LocalImageCacheManager
import com.darkstar.wallora.ui.components.UpdateAvailableDialog
import com.darkstar.wallora.ui.favorites.FavoritesScreen
import com.darkstar.wallora.ui.home.HomeScreen
import com.darkstar.wallora.ui.onboarding.OnboardingScreen
import com.darkstar.wallora.ui.preview.WallpaperPreviewScreen
import com.darkstar.wallora.ui.settings.SettingsScreen
import com.darkstar.wallora.ui.theme.LocalGlassBackdrop
import com.darkstar.wallora.ui.theme.LocalLiquidGlassEnabled
import com.darkstar.wallora.ui.theme.alphaBorderColor
import com.darkstar.wallora.ui.theme.concentricCornerRadius
import com.darkstar.wallora.ui.theme.walloraGlass
import io.github.itshedimisawi.vitro.Glass
import io.github.itshedimisawi.vitro.glassBackdrop
import io.github.itshedimisawi.vitro.rememberGlassBackdrop
import kotlinx.coroutines.delay

private enum class AppTab { HOME, FAVORITES, SETTINGS;
    @Composable fun label(): String = when (this) { HOME -> stringResource(R.string.tab_home); FAVORITES -> stringResource(R.string.tab_favorites); SETTINGS -> stringResource(R.string.tab_settings) }
}

@Composable
fun WalloraApp(preferences: PreferencesStore) {
    val app = LocalContext.current.applicationContext as WalloraApplication
    val repository = app.repository
    val favorites = app.favorites
    val imageCache = app.imageCache
    val stateHolder = rememberSaveableStateHolder()
    var selectedTab by remember { mutableStateOf(AppTab.HOME) }
    var selectedWallpaper by remember { mutableStateOf<Wallpaper?>(null) }
    var supportSheetVisible by remember { mutableStateOf(false) }
    var settingsSubpageVisible by remember { mutableStateOf(false) }
    var launchUpdate by remember { mutableStateOf<AppUpdate?>(null) }
    val favoriteIds by favorites.favoriteIds.collectAsState()
    val glassBackdrop = rememberGlassBackdrop()
    val liquidGlass = LocalLiquidGlassEnabled.current

    if (!preferences.onboardingCompleted) {
        CompositionLocalProvider(LocalImageCacheManager provides imageCache) {
            OnboardingScreen(
                repository = repository,
                onComplete = { preferences.updateOnboardingCompleted(true) },
            )
        }
        return
    }

    LaunchedEffect(Unit) {
        delay(90_000L)
        val pending = UpdateManager.getPendingUpdate(app)
        if (pending != null) {
            launchUpdate = pending
            return@LaunchedEffect
        }
        UpdateManager.checkForUpdate().getOrNull()?.let { latest ->
            UpdateManager.savePendingUpdate(app, latest)
            launchUpdate = latest
        }
    }

    CompositionLocalProvider(
        LocalImageCacheManager provides imageCache,
        LocalGlassBackdrop provides glassBackdrop,
        LocalLiquidGlassEnabled provides (liquidGlass && launchUpdate == null),
    ) {
        Box(Modifier.fillMaxSize()) {
            Scaffold(bottomBar = {
            AnimatedVisibility(
                visible = selectedWallpaper == null && !supportSheetVisible && !(selectedTab == AppTab.SETTINGS && settingsSubpageVisible),
                enter = slideInVertically(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                ) { it } + fadeIn(tween(220)) + scaleIn(
                    initialScale = 0.92f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                ),
                exit = slideOutVertically(
                    animationSpec = spring(stiffness = Spring.StiffnessMedium),
                ) { it } + fadeOut(tween(160)) + scaleOut(
                    targetScale = 0.92f,
                    animationSpec = tween(160),
                ),
            ) {
                val barShape = RoundedCornerShape(dimensionResource(R.dimen.bottom_bar_corner_radius))
                val barRadius = dimensionResource(R.dimen.bottom_bar_corner_radius)
                val barPad = dimensionResource(R.dimen.bottom_bar_content_vertical_padding)
                val itemShape = RoundedCornerShape(concentricCornerRadius(barRadius, barPad, 0.85.dp))
                Surface(
                    Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = dimensionResource(R.dimen.bottom_bar_horizontal_padding), vertical = dimensionResource(R.dimen.bottom_bar_vertical_padding))
                        .walloraGlass(shape = barShape, glass = Glass.Regular.interactive()),
                    shape = barShape,
                    color = if (liquidGlass) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
                    border = if (liquidGlass) null else BorderStroke(0.85.dp, alphaBorderColor()),
                    tonalElevation = if (liquidGlass) 0.dp else dimensionResource(R.dimen.bottom_bar_elevation),
                ) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = dimensionResource(R.dimen.bottom_bar_content_horizontal_padding), vertical = barPad), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                        AppTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            val tint by animateColorAsState(
                                targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                animationSpec = tween(180),
                                label = "tabTint",
                            )
                            Surface(onClick = { selectedTab = tab }, modifier = Modifier.weight(1f), shape = itemShape, color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else Color.Transparent) {
                                Column(Modifier.padding(vertical = dimensionResource(R.dimen.bottom_bar_item_vertical_padding)), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.bottom_bar_item_spacing))) {
                                    AnimatedContent(
                                        targetState = selected,
                                        transitionSpec = { (fadeIn(tween(160)) + scaleIn(initialScale = 0.88f, animationSpec = tween(160))) togetherWith (fadeOut(tween(120)) + scaleOut(targetScale = 0.88f, animationSpec = tween(120))) },
                                        label = "tabIcon",
                                    ) { isSelected ->
                                        Icon(
                                            when (tab) {
                                                AppTab.HOME -> if (isSelected) Icons.Filled.Home else Icons.Outlined.Home
                                                AppTab.FAVORITES -> if (isSelected) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder
                                                AppTab.SETTINGS -> if (isSelected) Icons.Filled.Settings else Icons.Outlined.Settings
                                            },
                                            contentDescription = tab.label(),
                                            tint = tint,
                                            modifier = Modifier.size(dimensionResource(R.dimen.bottom_bar_icon_size)),
                                        )
                                    }
                                    Text(tab.label(), color = tint, style = if (selected) MaterialTheme.typography.labelLarge else MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }) { padding ->
            Box(
                Modifier
                    .fillMaxSize()
                    .glassBackdrop(glassBackdrop)
                    .background(MaterialTheme.colorScheme.background),
            ) {
                if (selectedWallpaper == null) {
                    stateHolder.SaveableStateProvider(selectedTab) {
                        when (selectedTab) {
                            AppTab.HOME -> HomeScreen(repository, favorites, padding) { selectedWallpaper = it }
                            AppTab.FAVORITES -> FavoritesScreen(repository, favorites, padding) { selectedWallpaper = it }
                            AppTab.SETTINGS -> CompositionLocalProvider(LocalLiquidGlassEnabled provides false) {
                                SettingsScreen(
                                    contentPadding = padding,
                                    preferences = preferences,
                                    imageCache = imageCache,
                                    onSubpageVisibilityChanged = { settingsSubpageVisible = it },
                                    onSupportSheetVisibilityChanged = { supportSheetVisible = it },
                                )
                            }
                        }
                    }
                }

                selectedWallpaper?.let { wallpaper ->
                    Box(Modifier.fillMaxSize().zIndex(2f)) {
                        WallpaperPreviewScreen(
                            wallpaper,
                            wallpaper.id in favoriteIds,
                            preferences,
                            repository,
                            { selectedWallpaper = null },
                            { id -> favorites.toggle(id) }
                        )
                    }
                }
            }
        }
            launchUpdate?.let { update ->
                UpdateAvailableDialog(
                    update = update,
                    onDownload = {
                        UpdateManager.savePendingUpdate(app, update)
                        UpdateManager.enqueueDownload(app, update)
                        launchUpdate = null
                    },
                    onDismiss = { launchUpdate = null },
                )
            }
        }
    }
}
