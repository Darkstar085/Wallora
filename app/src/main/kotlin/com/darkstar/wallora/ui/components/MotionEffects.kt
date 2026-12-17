package com.darkstar.wallora.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.darkstar.wallora.ui.theme.alphaBorderColor
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun SkeletonBox(
    modifier: Modifier = Modifier,
    shape: Shape = RectangleShape,
    showBorder: Boolean = false,
) {
    val transition = rememberInfiniteTransition(label = "skeletonParticles")
    val phase = transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "particlePhase",
    )
    val baseColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val particleSilver = MaterialTheme.colorScheme.onSurface
    val particleAccent = MaterialTheme.colorScheme.primary
    val border = if (showBorder) BorderStroke(0.75.dp, alphaBorderColor()) else null

    Surface(
        modifier = modifier,
        shape = shape,
        color = baseColor,
        border = border,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds()
                .drawWithCache {
                    val w = size.width.coerceAtLeast(1f)
                    val h = size.height.coerceAtLeast(1f)
                    val seeds = listOf(
                        floatArrayOf(0.16f, 0.22f, 2.2f, 1.0f, 0.0f),
                        floatArrayOf(0.38f, 0.14f, 1.5f, 1.4f, 0.9f),
                        floatArrayOf(0.64f, 0.28f, 2.6f, 0.8f, 1.7f),
                        floatArrayOf(0.84f, 0.19f, 1.7f, 1.3f, 2.4f),
                        floatArrayOf(0.24f, 0.48f, 1.8f, 1.2f, 3.1f),
                        floatArrayOf(0.51f, 0.42f, 2.8f, 0.9f, 3.8f),
                        floatArrayOf(0.78f, 0.52f, 1.6f, 1.5f, 4.5f),
                        floatArrayOf(0.14f, 0.72f, 2.4f, 1.1f, 5.2f),
                        floatArrayOf(0.42f, 0.68f, 1.5f, 1.6f, 0.6f),
                        floatArrayOf(0.68f, 0.76f, 2.3f, 1.0f, 1.9f),
                        floatArrayOf(0.88f, 0.82f, 1.8f, 1.2f, 2.9f),
                        floatArrayOf(0.32f, 0.88f, 2.1f, 0.9f, 4.1f),
                    )
                    val driftSpan = 10.dp.toPx()
                    onDrawBehind {
                        val t = phase.value
                        for (index in seeds.indices) {
                            val s = seeds[index]
                            val pOffset = s[4]
                            val twinkle = ((sin(t + pOffset) + 1f) * 0.5f)
                            val cx = s[0] * w + sin(t + pOffset * 0.7f) * (driftSpan * 0.45f)
                            val cy = s[1] * h - twinkle * driftSpan
                            val radius = s[2].dp.toPx() * (0.75f + 0.45f * twinkle)
                            val color = if (index % 3 == 0) particleAccent else particleSilver
                            drawCircle(
                                color = color.copy(alpha = 0.08f + 0.30f * twinkle),
                                radius = radius,
                                center = Offset(cx, cy),
                            )
                        }
                    }
                },
        )
    }
}

@Composable
fun Modifier.springOverscroll(
    allowTop: Boolean = true,
    allowBottom: Boolean = true,
): Modifier {
    val scope = rememberCoroutineScope()
    val overscrollOffset = remember { Animatable(0f) }
    val maxOffsetPx = with(LocalDensity.current) { 72.dp.toPx() }
    val springSpec = remember {
        spring<Float>(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        )
    }

    val connection = remember(allowTop, allowBottom, maxOffsetPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput || available.y == 0f) return Offset.Zero
                val current = overscrollOffset.value
                if ((current > 0.5f && available.y < 0f) || (current < -0.5f && available.y > 0f)) {
                    val next = if (current > 0f) (current + available.y * 0.55f).coerceAtLeast(0f)
                    else (current + available.y * 0.55f).coerceAtMost(0f)
                    scope.launch { overscrollOffset.snapTo(next) }
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput || available.y == 0f) return Offset.Zero
                val allowed = (available.y > 0f && allowTop) || (available.y < 0f && allowBottom)
                if (!allowed) return Offset.Zero
                val current = overscrollOffset.value
                val damping = 1f - (abs(current) / maxOffsetPx).coerceIn(0f, 0.85f)
                val next = (current + available.y * 0.45f * damping).coerceIn(-maxOffsetPx, maxOffsetPx)
                scope.launch { overscrollOffset.snapTo(next) }
                return Offset(0f, available.y)
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                val allowed = (available.y > 0f && allowTop) || (available.y < 0f && allowBottom)
                if (allowed && abs(available.y) > 80f) {
                    val impulse = (available.y * 0.3f).coerceIn(-2200f, 2200f)
                    overscrollOffset.animateTo(
                        targetValue = 0f,
                        initialVelocity = impulse,
                        animationSpec = springSpec,
                    )
                    return Velocity(0f, available.y)
                }
                if (abs(overscrollOffset.value) > 0.5f) {
                    overscrollOffset.animateTo(targetValue = 0f, animationSpec = springSpec)
                }
                return Velocity.Zero
            }
        }
    }

    return this
        .nestedScroll(connection)
        .graphicsLayer { translationY = overscrollOffset.value }
}
