package com.darkstar.wallora.ui.home

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items as lazyItems
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.integerResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.zIndex
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.darkstar.wallora.R
import com.darkstar.wallora.data.FavoriteStore
import com.darkstar.wallora.data.WallpaperRepository
import com.darkstar.wallora.model.Wallpaper
import com.darkstar.wallora.ui.components.LocalImageCacheManager
import com.darkstar.wallora.ui.components.SkeletonBox
import com.darkstar.wallora.ui.components.WallpaperCard
import com.darkstar.wallora.ui.components.WallpaperImage
import com.darkstar.wallora.ui.components.springOverscroll
import com.darkstar.wallora.ui.theme.LocalLiquidGlassEnabled
import com.darkstar.wallora.ui.theme.alphaBorderColor
import com.darkstar.wallora.ui.theme.concentricCornerRadius
import com.darkstar.wallora.ui.theme.walloraGlass
import io.github.itshedimisawi.vitro.Glass
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

@Composable
fun HomeScreen(repository: WallpaperRepository, favoriteStore: FavoriteStore, contentPadding: PaddingValues, onWallpaperClick: (Wallpaper) -> Unit) {
    val scope = rememberCoroutineScope()
    val initialWallpapers = remember { repository.peekSessionWallpapers() }
    var wallpapers by remember { mutableStateOf(initialWallpapers.orEmpty()) }
    var loading by remember { mutableStateOf(initialWallpapers == null) }
    var refreshing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var selectedCategory by rememberSaveable { mutableStateOf("All") }
    val loadErrorFallback = stringResource(R.string.unable_to_load_wallpapers)
    val loadingPlaceholderCount = integerResource(R.integer.loading_placeholder_count)

    fun load() { loading = true; error = null }
    fun refresh() {
        if (refreshing) return
        refreshing = true
        scope.launch {
            repository.getSessionWallpapers(forceRefresh = true)
                .onSuccess { wallpapers = it; error = null }
                .onFailure { if (wallpapers.isEmpty()) error = it.message ?: loadErrorFallback }
            refreshing = false
        }
    }
    LaunchedEffect(loading) {
        if (!loading) return@LaunchedEffect
        repository.getSessionWallpapers().onSuccess { wallpapers = it; loading = false }.onFailure { error = it.message ?: loadErrorFallback; loading = false }
    }

    val categories = remember(wallpapers) { listOf("All") + wallpapers.map { it.category }.distinct().sorted() }
    val displayedWallpapers = remember(wallpapers, selectedCategory) {
        if (selectedCategory == "All") wallpapers else wallpapers.filter { it.category == selectedCategory }
    }

    val pullToRefreshState = rememberPullToRefreshState()
    val density = LocalDensity.current
    val gridState = rememberLazyGridState()
    val imageCache = LocalImageCacheManager.current
    val gridThumbPx = with(density) {
        190.dp.roundToPx().coerceAtLeast(320) to dimensionResource(R.dimen.card_height).roundToPx().coerceAtLeast(420)
    }
    LaunchedEffect(displayedWallpapers, gridThumbPx) {
        if (displayedWallpapers.isEmpty()) return@LaunchedEffect
        snapshotFlow { gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0 }
            .collect { lastIndex ->
                val start = (lastIndex - 1).coerceAtLeast(0)
                val end = (lastIndex + 6).coerceAtMost(displayedWallpapers.lastIndex)
                for (i in start..end) {
                    val item = displayedWallpapers[i]
                    imageCache.preloadThumbnail(item.thumbUrl ?: item.url, gridThumbPx.first, gridThumbPx.second)
                }
            }
    }
    val pullOffsetPx by animateFloatAsState(
        targetValue = when {
            refreshing -> with(density) { 52.dp.toPx() }
            else -> with(density) { (pullToRefreshState.distanceFraction.coerceIn(0f, 1.3f) * 44f).dp.toPx() }
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "pullRefreshOffset",
    )
    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = ::refresh,
        state = pullToRefreshState,
        modifier = Modifier.fillMaxSize().clipToBounds(),
        indicator = {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = contentPadding.calculateTopPadding())
                    .graphicsLayer {
                        alpha = if (refreshing || pullToRefreshState.distanceFraction > 0.02f) 1f else 0f
                    },
            ) {
                PullToRefreshDefaults.Indicator(
                    state = pullToRefreshState,
                    isRefreshing = refreshing,
                )
            }
        },
    ) {
    CompositionLocalProvider(LocalOverscrollFactory provides null) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        state = gridState,
        modifier = Modifier
            .fillMaxSize()
            .springOverscroll(allowTop = false, allowBottom = true)
            .graphicsLayer { translationY = pullOffsetPx },
        contentPadding = PaddingValues(start = dimensionResource(R.dimen.screen_horizontal_padding), top = contentPadding.calculateTopPadding() + dimensionResource(R.dimen.home_top_spacing), end = dimensionResource(R.dimen.screen_horizontal_padding), bottom = contentPadding.calculateBottomPadding() + dimensionResource(R.dimen.screen_vertical_padding)),
        horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.grid_horizontal_spacing)), verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.grid_vertical_spacing)),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                Text(stringResource(R.string.app_name), color = MaterialTheme.colorScheme.onBackground, style = MaterialTheme.typography.headlineLarge)
                Text(stringResource(R.string.brand_tagline), color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(dimensionResource(R.dimen.section_spacing)))
                when {
                    loading -> LoadingPanel()
                    error != null -> ErrorPanel(error!!, ::load)
                    displayedWallpapers.isNotEmpty() -> FeaturedCarousel(displayedWallpapers, favoriteStore, onWallpaperClick)
                    else -> EmptyPanel(stringResource(R.string.no_wallpapers_found))
                }
                Spacer(Modifier.height(dimensionResource(R.dimen.section_spacing)))
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.collections), color = MaterialTheme.colorScheme.onBackground, style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.weight(1f))
                    Text("${categories.size - 1}", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(dimensionResource(R.dimen.tiny_spacing)))
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithContent {
                            drawContent()
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    0.0f to Color.Transparent,
                                    0.02f to Color.Black,
                                    0.92f to Color.Black,
                                    1.0f to Color.Transparent,
                                ),
                                blendMode = BlendMode.DstIn,
                            )
                        },
                    contentPadding = PaddingValues(start = 4.dp, end = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.tiny_spacing)),
                ) {
                    lazyItems(categories) { category ->
                        val chipOuterRadius = 20.dp
                        val chipShape = RoundedCornerShape(chipOuterRadius)
                        val chipInset = 4.dp
                        val innerChipShape = RoundedCornerShape(concentricCornerRadius(chipOuterRadius, chipInset, 0.85.dp))
                        val isSelected = selectedCategory == category
                        val liquidGlass = LocalLiquidGlassEnabled.current
                        Surface(
                            onClick = { selectedCategory = category },
                            modifier = Modifier.walloraGlass(
                                shape = chipShape,
                                glass = if (isSelected) Glass.Regular.interactive() else Glass.Clear.interactive(),
                                drawBorder = liquidGlass,
                            ),
                            shape = chipShape,
                            color = when {
                                liquidGlass -> Color.Transparent
                                isSelected -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            },
                            contentColor = when {
                                liquidGlass && isSelected -> MaterialTheme.colorScheme.primary
                                liquidGlass -> MaterialTheme.colorScheme.onSurface
                                isSelected -> MaterialTheme.colorScheme.onPrimary
                                else -> MaterialTheme.colorScheme.onSurface
                            },
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(if (liquidGlass && isSelected) chipInset else 0.dp)
                                    .then(
                                        if (liquidGlass && isSelected) {
                                            Modifier.background(
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                                innerChipShape,
                                            )
                                        } else {
                                            Modifier
                                        },
                                    )
                                    .padding(
                                        horizontal = if (liquidGlass && isSelected) {
                                            dimensionResource(R.dimen.chip_horizontal_padding) - chipInset
                                        } else {
                                            dimensionResource(R.dimen.chip_horizontal_padding)
                                        },
                                        vertical = if (liquidGlass && isSelected) {
                                            dimensionResource(R.dimen.chip_vertical_padding) - chipInset
                                        } else {
                                            dimensionResource(R.dimen.chip_vertical_padding)
                                        },
                                    ),
                            ) {
                                Text(
                                    category,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(dimensionResource(R.dimen.section_spacing)))
                Text(stringResource(R.string.wallpapers), color = MaterialTheme.colorScheme.onBackground, style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(dimensionResource(R.dimen.small_spacing)))
            }
        }
        if (loading) items(loadingPlaceholderCount) { LoadingGridItem() } else items(displayedWallpapers, key = { it.id }) { wallpaper -> WallpaperCard(wallpaper, favoriteStore, Modifier.animateItem()) { onWallpaperClick(wallpaper) } }
    }
    }
    }
}

@Composable
private fun FeaturedCarousel(wallpapers: List<Wallpaper>, favoriteStore: FavoriteStore, onWallpaperClick: (Wallpaper) -> Unit) {
    val favoriteIds by favoriteStore.favoriteIds.collectAsState()
    val pagerState = rememberPagerState(pageCount = { wallpapers.size })
    val autoScrollDelay = integerResource(R.integer.featured_auto_scroll_delay_ms).toLong()
    LaunchedEffect(pagerState, wallpapers.size, autoScrollDelay) {
        while (wallpapers.size > 1) {
            delay(autoScrollDelay)
            if (!pagerState.isScrollInProgress) pagerState.animateScrollToPage((pagerState.currentPage + 1) % wallpapers.size)
        }
    }
    HorizontalPager(
        state = pagerState,
        modifier = Modifier.fillMaxWidth().height(dimensionResource(R.dimen.featured_height)),
        contentPadding = PaddingValues(horizontal = 64.dp),
        pageSpacing = (-14).dp,
        beyondViewportPageCount = 2,
    ) { page ->
        val wallpaper = wallpapers[page]
        val featuredRadius = dimensionResource(R.dimen.featured_corner_radius)
        val favPad = dimensionResource(R.dimen.favorite_button_padding)
        val favShape = RoundedCornerShape(concentricCornerRadius(featuredRadius, favPad))
        val isFav = wallpaper.id in favoriteIds
        val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
            .absoluteValue
            .coerceIn(0f, 1f)
        val scale = lerp(1f, 0.84f, pageOffset)
        val cardAlpha = lerp(1f, 0.72f, pageOffset)
        val blurRadius = lerp(0f, 8f, pageOffset).dp
        val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurRadius > 0.2.dp) {
            Modifier.blur(blurRadius)
        } else {
            Modifier
        }

        Surface(
            onClick = { onWallpaperClick(wallpaper) },
            modifier = Modifier
                .fillMaxSize()
                .zIndex(1f - pageOffset)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    alpha = cardAlpha
                },
            shape = RoundedCornerShape(featuredRadius),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(0.75.dp, alphaBorderColor()),
        ) {
            Box(modifier = Modifier.fillMaxSize().then(blurModifier)) {
                val featuredThumbPx = with(LocalDensity.current) {
                    240.dp.roundToPx().coerceAtLeast(480) to dimensionResource(R.dimen.featured_height).roundToPx().coerceAtLeast(500)
                }
                WallpaperImage(wallpaper, Modifier.fillMaxSize(), ContentScale.Crop, targetSizePx = featuredThumbPx)
                if (pageOffset > 0.02f) {
                    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = pageOffset * 0.28f)))
                }
                val favBg = colorResource(R.color.favorite_scrim)
                val favAlpha = (1f - pageOffset * 2.2f).coerceIn(0f, 1f)
                if (favAlpha > 0.02f) {
                    IconButton(
                        onClick = { favoriteStore.toggle(wallpaper.id) },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(favPad)
                            .graphicsLayer { alpha = favAlpha }
                            .background(favBg, favShape)
                            .border(0.75.dp, Color.White.copy(alpha = 0.18f), favShape),
                    ) {
                        AnimatedContent(
                            targetState = isFav,
                            transitionSpec = { (fadeIn(tween(180)) + scaleIn(initialScale = 0.82f, animationSpec = tween(180))) togetherWith (fadeOut(tween(120)) + scaleOut(targetScale = 0.82f, animationSpec = tween(120))) },
                            label = "featuredFavIcon",
                        ) { fav ->
                            Icon(if (fav) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder, contentDescription = stringResource(if (fav) R.string.remove_from_favorites else R.string.add_to_favorites), tint = colorResource(R.color.preview_text))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LoadingPanel() {
    SkeletonBox(
        modifier = Modifier.fillMaxWidth().height(dimensionResource(R.dimen.featured_height)),
        shape = RoundedCornerShape(dimensionResource(R.dimen.featured_corner_radius)),
        showBorder = true,
    )
}

@Composable
private fun LoadingGridItem() {
    SkeletonBox(
        modifier = Modifier.fillMaxWidth().height(dimensionResource(R.dimen.card_height)),
        shape = RoundedCornerShape(dimensionResource(R.dimen.card_corner_radius)),
        showBorder = true,
    )
}

@Composable
private fun ErrorPanel(message: String, retry: () -> Unit) {
    Surface(Modifier.fillMaxWidth().height(dimensionResource(R.dimen.panel_height)), shape = RoundedCornerShape(dimensionResource(R.dimen.panel_corner_radius)), color = MaterialTheme.colorScheme.surfaceVariant) {
        Column(Modifier.fillMaxSize().padding(dimensionResource(R.dimen.preview_content_padding)), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(stringResource(R.string.couldnt_load_wallpapers), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
            Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(dimensionResource(R.dimen.tiny_spacing)))
            Button(onClick = retry) { Icon(Icons.Outlined.Refresh, contentDescription = null); Spacer(Modifier.size(dimensionResource(R.dimen.tiny_spacing))); Text(stringResource(R.string.retry)) }
        }
    }
}

@Composable
private fun EmptyPanel(message: String) {
    Surface(Modifier.fillMaxWidth().height(dimensionResource(R.dimen.panel_height)), shape = RoundedCornerShape(dimensionResource(R.dimen.panel_corner_radius)), color = MaterialTheme.colorScheme.surfaceVariant) { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant) } }
}
