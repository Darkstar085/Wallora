package com.darkstar.wallora.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.SubcomposeAsyncImage
import com.darkstar.wallora.R
import com.darkstar.wallora.data.FavoriteStore
import com.darkstar.wallora.data.ImageCacheManager
import com.darkstar.wallora.data.WallpaperRepository
import com.darkstar.wallora.model.Wallpaper
import com.darkstar.wallora.ui.theme.LocalLiquidGlassEnabled
import com.darkstar.wallora.ui.theme.alphaBorderColor
import com.darkstar.wallora.ui.theme.bouncePress
import com.darkstar.wallora.ui.theme.concentricCornerRadius
import com.darkstar.wallora.ui.theme.walloraGlass
import io.github.itshedimisawi.vitro.Glass

val LocalImageCacheManager = staticCompositionLocalOf<ImageCacheManager> { error("ImageCacheManager is not provided") }

@Composable
fun WallpaperCard(
    wallpaper: Wallpaper,
    favoriteStore: FavoriteStore,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val favoriteIds by favoriteStore.favoriteIds.collectAsState()
    val favorite = wallpaper.id in favoriteIds
    val cardRadius = dimensionResource(R.dimen.card_corner_radius)
    val cardHeight = dimensionResource(R.dimen.card_height)
    val favPad = dimensionResource(R.dimen.favorite_button_padding)
    val favShape = RoundedCornerShape(concentricCornerRadius(cardRadius, favPad))
    val thumbSizePx = with(LocalDensity.current) {
        (190.dp.roundToPx()).coerceAtLeast(320) to cardHeight.roundToPx().coerceAtLeast(420)
    }
    val cardInteraction = remember { MutableInteractionSource() }
    val view = LocalView.current
    var hasEntered by remember(wallpaper.id) { mutableStateOf(false) }
    val enterProgress = remember(wallpaper.id) { Animatable(0f) }
    LaunchedEffect(hasEntered) {
        if (hasEntered) {
            enterProgress.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.75f,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
        }
    }
    Surface(
        onClick = onClick,
        interactionSource = cardInteraction,
        modifier = modifier
            .fillMaxWidth()
            .height(cardHeight)
            .bouncePress(cardInteraction)
            .onGloballyPositioned { coords ->
                if (!hasEntered && coords.isAttached) {
                    val windowHeight = view.height.toFloat()
                    if (windowHeight <= 0f) {
                        hasEntered = true
                    } else {
                        val pos = coords.positionInWindow()
                        if (pos.y < windowHeight && pos.y + coords.size.height > 0f) {
                            hasEntered = true
                        }
                    }
                }
            }
            .graphicsLayer {
                val p = enterProgress.value
                val s = 0.90f + 0.10f * p
                scaleX = s
                scaleY = s
                translationY = (1f - p) * 28.dp.toPx()
            },
        shape = RoundedCornerShape(cardRadius),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(0.75.dp, alphaBorderColor()),
    ) {
        Box {
            WallpaperImage(wallpaper, Modifier.fillMaxSize(), ContentScale.Crop, targetSizePx = thumbSizePx)
            val favBg = colorResource(R.color.favorite_scrim)
            IconButton(
                onClick = { favoriteStore.toggle(wallpaper.id) },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(favPad)
                    .background(favBg, favShape)
                    .border(0.75.dp, Color.White.copy(alpha = 0.18f), favShape),
            ) {
                AnimatedContent(
                    targetState = favorite,
                    transitionSpec = { (fadeIn(tween(180)) + scaleIn(initialScale = 0.82f, animationSpec = tween(180))) togetherWith (fadeOut(tween(120)) + scaleOut(targetScale = 0.82f, animationSpec = tween(120))) },
                    label = "cardFavIcon",
                ) { isFav ->
                    Icon(if (isFav) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder, contentDescription = stringResource(if (isFav) R.string.remove_from_favorites else R.string.add_to_favorites), tint = colorResource(R.color.preview_text))
                }
            }
        }
    }
}

@Composable
fun WallpaperImage(
    wallpaper: Wallpaper,
    modifier: Modifier,
    contentScale: ContentScale,
    targetSizePx: Pair<Int, Int>? = null,
) {
    val cache = LocalImageCacheManager.current
    val request = remember(wallpaper.url, wallpaper.thumbUrl, targetSizePx) {
        targetSizePx?.let { (w, h) -> cache.thumbnailRequest(wallpaper.thumbUrl ?: wallpaper.url, w, h) }
            ?: cache.imageRequest(wallpaper.url)
    }
    SubcomposeAsyncImage(
        model = request, imageLoader = cache.imageLoader, contentDescription = wallpaper.title,
        modifier = modifier, contentScale = contentScale,
        loading = { SkeletonBox(Modifier.fillMaxSize(), shape = RectangleShape) },
        error = { Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) { Text(stringResource(R.string.image_unavailable), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium) } },
    )
}
