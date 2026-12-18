package com.darkstar.wallora.ui.onboarding

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil3.compose.AsyncImage
import com.darkstar.wallora.R
import com.darkstar.wallora.data.WallpaperRepository
import com.darkstar.wallora.model.Wallpaper
import com.darkstar.wallora.ui.components.LocalImageCacheManager
import com.darkstar.wallora.ui.components.PermissionPromptDialog
import com.darkstar.wallora.ui.theme.LocalGlassBackdrop
import com.darkstar.wallora.ui.theme.LocalLiquidGlassEnabled
import com.darkstar.wallora.ui.theme.alphaBorderColor
import com.darkstar.wallora.ui.theme.bouncePress
import com.darkstar.wallora.ui.theme.concentricCornerRadius
import com.darkstar.wallora.ui.theme.walloraGlass
import io.github.itshedimisawi.vitro.Glass
import io.github.itshedimisawi.vitro.glassBackdrop
import io.github.itshedimisawi.vitro.rememberGlassBackdrop
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private val ObsidianBlack = Color(0xFF080808)
private val ObsidianCard = Color(0xFF10131C)
private val ChromeSilver = Color(0xFFCDCBCA)
private val MutedSilver = Color(0xFF8E93A2)

private data class OnboardingAccents(
    val core: Color,
    val glow: Color,
    val bright: Color,
)

private val LocalOnboardingAccents = staticCompositionLocalOf {
    OnboardingAccents(
        core = Color(0xFF1D4ED8),
        glow = Color(0xFF2563EB),
        bright = Color(0xFF3B82F6),
    )
}

private enum class PendingPermissionPrompt { NOTIFICATIONS, INSTALL_PACKAGES }

@Composable
fun OnboardingScreen(
    repository: WallpaperRepository,
    onComplete: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(pageCount = { 4 })
    val glassBackdrop = rememberGlassBackdrop()

    val wallpapers by produceState<List<Wallpaper>>(initialValue = repository.peekSessionWallpapers().orEmpty()) {
        if (value.isEmpty()) {
            value = repository.getSessionWallpapers().getOrElse { emptyList() }
        }
    }

    var notificationsGranted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED,
        )
    }
    var installAllowed by remember {
        mutableStateOf(runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false))
    }
    var activePrompt by remember { mutableStateOf<PendingPermissionPrompt?>(null) }
    var askedNotificationOnContinue by remember { mutableStateOf(false) }

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        notificationsGranted = granted
        if (askedNotificationOnContinue) {
            onComplete()
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notificationsGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                installAllowed = runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "onboardingAmbient")
    val orbitAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
        label = "orbitAngle",
    )
    val floatPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(3800, easing = LinearEasing), RepeatMode.Restart),
        label = "floatPhase",
    )
    val pulseGlow by infiniteTransition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulseGlow",
    )

    val primary = MaterialTheme.colorScheme.primary
    val accents = remember(primary) {
        OnboardingAccents(
            core = lerp(primary, ObsidianBlack, 0.45f),
            glow = lerp(primary, ObsidianBlack, 0.18f),
            bright = primary,
        )
    }

    CompositionLocalProvider(
        LocalGlassBackdrop provides glassBackdrop,
        LocalLiquidGlassEnabled provides (activePrompt == null),
        LocalOnboardingAccents provides accents,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBlack),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .glassBackdrop(glassBackdrop),
            ) {
                OnboardingBackgroundCanvas(pulseGlow = pulseGlow, floatPhase = floatPhase)
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) { page ->
                    when (page) {
                        0 -> WelcomeIntroPage(
                            wallpapers = wallpapers,
                            orbitAngle = orbitAngle,
                            floatPhase = floatPhase,
                            pulseGlow = pulseGlow,
                        )
                        1 -> DiscoverPage(
                            wallpapers = wallpapers,
                            isActive = pagerState.currentPage == 1,
                            floatPhase = floatPhase,
                            pulseGlow = pulseGlow,
                        )
                        2 -> PersonalizePage(
                            wallpapers = wallpapers,
                            orbitAngle = orbitAngle,
                            floatPhase = floatPhase,
                            pulseGlow = pulseGlow,
                        )
                        else -> PermissionsPage(
                            orbitAngle = orbitAngle,
                            pulseGlow = pulseGlow,
                            notificationsGranted = notificationsGranted,
                            installAllowed = installAllowed,
                            onNotificationsClick = {
                                if (!notificationsGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    activePrompt = PendingPermissionPrompt.NOTIFICATIONS
                                }
                            },
                            onInstallClick = {
                                if (!installAllowed) {
                                    activePrompt = PendingPermissionPrompt.INSTALL_PACKAGES
                                }
                            },
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(4) { index ->
                        val active = pagerState.currentPage == index
                        val dotWidth by animateDpAsState(
                            targetValue = if (active) 24.dp else 8.dp,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                            label = "pagerDot",
                        )
                        Box(
                            modifier = Modifier
                                .height(8.dp)
                                .width(dotWidth)
                                .clip(CircleShape)
                                .background(if (active) accents.bright else ChromeSilver.copy(alpha = 0.28f)),
                        )
                    }
                }

                Spacer(Modifier.height(22.dp))

                val ctaInteraction = remember { MutableInteractionSource() }
                val liquidGlass = LocalLiquidGlassEnabled.current
                val pillRadius = 28.dp
                val pillInset = 4.dp
                val outerPillShape = RoundedCornerShape(pillRadius)
                val innerPillShape = RoundedCornerShape(concentricCornerRadius(pillRadius, pillInset, 0.85.dp))
                Surface(
                    onClick = {
                        if (pagerState.currentPage < 3) {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        } else if (!notificationsGranted && !askedNotificationOnContinue && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            askedNotificationOnContinue = true
                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            onComplete()
                        }
                    },
                    interactionSource = ctaInteraction,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .bouncePress(ctaInteraction)
                        .walloraGlass(
                            shape = outerPillShape,
                            glass = Glass.Regular.interactive(),
                            drawBorder = liquidGlass,
                        ),
                    shape = outerPillShape,
                    color = if (liquidGlass) Color.Transparent else ObsidianCard.copy(alpha = 0.94f),
                    border = if (liquidGlass) null else BorderStroke(0.85.dp, alphaBorderColor()),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(pillInset)
                            .background(
                                color = accents.bright.copy(alpha = if (pagerState.currentPage == 3) 0.22f else 0.16f),
                                shape = innerPillShape,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        AnimatedContent(
                            targetState = pagerState.currentPage,
                            transitionSpec = {
                                (fadeIn(tween(220)) + slideInVertically(tween(220)) { it / 3 }) togetherWith
                                    (fadeOut(tween(150)) + slideOutVertically(tween(150)) { -it / 3 })
                            },
                            label = "ctaLabel",
                        ) { page ->
                            val ctaText = when (page) {
                                0 -> stringResource(R.string.onboarding_cta_1)
                                1 -> stringResource(R.string.onboarding_cta_2)
                                2 -> stringResource(R.string.onboarding_cta_3)
                                else -> stringResource(R.string.onboarding_cta_4)
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = ctaText,
                                    color = accents.bright,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    tint = accents.bright,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }

            activePrompt?.let { prompt ->
                when (prompt) {
                    PendingPermissionPrompt.NOTIFICATIONS -> PermissionPromptDialog(
                        icon = Icons.Outlined.Notifications,
                        title = stringResource(R.string.permission_notifications_title),
                        description = stringResource(R.string.permission_notifications_desc),
                        accentColor = accents.bright,
                        onAllow = {
                            activePrompt = null
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                        onDismiss = { activePrompt = null },
                    )

                    PendingPermissionPrompt.INSTALL_PACKAGES -> PermissionPromptDialog(
                        icon = Icons.Outlined.Security,
                        title = stringResource(R.string.permission_install_title),
                        description = stringResource(R.string.permission_install_desc),
                        accentColor = accents.bright,
                        onAllow = {
                            activePrompt = null
                            try {
                                context.startActivity(
                                    Intent(
                                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                        "package:${context.packageName}".toUri(),
                                    ),
                                )
                            } catch (_: Exception) {
                            }
                        },
                        onDismiss = { activePrompt = null },
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingBackgroundCanvas(pulseGlow: Float, floatPhase: Float) {
    val accents = LocalOnboardingAccents.current
    Canvas(modifier = Modifier.fillMaxSize()) {
        // Deep diagonal aurora sweep
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    accents.core.copy(alpha = 0.14f * pulseGlow),
                    accents.glow.copy(alpha = 0.08f * pulseGlow),
                    Color.Transparent,
                ),
                start = Offset(0f, size.height * 0.15f),
                end = Offset(size.width, size.height * 0.72f),
            ),
        )

        // Top-left planetary crescent rim glow
        val planetCenter = Offset(-size.width * 0.08f, size.height * 0.04f)
        val planetRadius = size.width * 0.42f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.Transparent, accents.glow.copy(alpha = 0.12f * pulseGlow), ChromeSilver.copy(alpha = 0.16f), Color.Transparent),
                center = planetCenter,
                radius = planetRadius,
            ),
            center = planetCenter,
            radius = planetRadius,
        )

        // Central nebula halo behind artwork
        val centerGlow = Offset(size.width * 0.5f, size.height * 0.52f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    accents.core.copy(alpha = 0.36f * pulseGlow),
                    accents.glow.copy(alpha = 0.16f * pulseGlow),
                    Color.Transparent,
                ),
                center = centerGlow,
                radius = size.width * 0.9f,
            ),
            center = centerGlow,
            radius = size.width * 0.9f,
        )

        // Drifting starfield
        val starSeeds = listOf(
            0.14f to 0.16f, 0.82f to 0.14f, 0.25f to 0.29f, 0.76f to 0.31f,
            0.10f to 0.48f, 0.90f to 0.44f, 0.18f to 0.68f, 0.85f to 0.65f,
            0.42f to 0.11f, 0.61f to 0.22f, 0.32f to 0.76f, 0.71f to 0.78f,
            0.08f to 0.24f, 0.93f to 0.27f, 0.52f to 0.83f, 0.21f to 0.57f,
        )
        starSeeds.forEachIndexed { index, (xRatio, yRatio) ->
            val drift = sin(floatPhase + index * 0.9f) * 6.dp.toPx()
            val alpha = 0.25f + 0.55f * ((sin(floatPhase + index * 1.4f) + 1f) * 0.5f)
            drawCircle(
                color = if (index % 3 == 0) accents.bright.copy(alpha = alpha) else ChromeSilver.copy(alpha = alpha * 0.8f),
                radius = if (index % 2 == 0) 2.dp.toPx() else 1.2.dp.toPx(),
                center = Offset(size.width * xRatio, size.height * yRatio + drift),
            )
        }

        // Horizon mist glow + layered obsidian ridges
        val horizonCenter = Offset(size.width * 0.5f, size.height * 0.88f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accents.glow.copy(alpha = 0.24f * pulseGlow), Color.Transparent),
                center = horizonCenter,
                radius = size.width * 0.72f,
            ),
            center = horizonCenter,
            radius = size.width * 0.72f,
        )

        val ridgeY = size.height * 0.86f
        val leftRidge = Path().apply {
            moveTo(0f, size.height)
            lineTo(0f, ridgeY + 12.dp.toPx())
            lineTo(size.width * 0.18f, ridgeY - 14.dp.toPx())
            lineTo(size.width * 0.36f, ridgeY + 6.dp.toPx())
            lineTo(size.width * 0.54f, size.height)
            close()
        }
        val rightRidge = Path().apply {
            moveTo(size.width, size.height)
            lineTo(size.width, ridgeY + 6.dp.toPx())
            lineTo(size.width * 0.78f, ridgeY - 18.dp.toPx())
            lineTo(size.width * 0.58f, ridgeY + 10.dp.toPx())
            lineTo(size.width * 0.44f, size.height)
            close()
        }
        drawPath(leftRidge, Color(0xFF0C1120))
        drawPath(rightRidge, Color(0xFF0C1120))
        drawLine(
            brush = Brush.horizontalGradient(listOf(accents.bright.copy(alpha = 0.55f), ChromeSilver.copy(alpha = 0.25f), Color.Transparent)),
            start = Offset(0f, ridgeY + 12.dp.toPx()),
            end = Offset(size.width * 0.18f, ridgeY - 14.dp.toPx()),
            strokeWidth = 1.4.dp.toPx(),
        )
        drawLine(
            brush = Brush.horizontalGradient(listOf(Color.Transparent, ChromeSilver.copy(alpha = 0.25f), accents.bright.copy(alpha = 0.55f))),
            start = Offset(size.width * 0.78f, ridgeY - 18.dp.toPx()),
            end = Offset(size.width, ridgeY + 6.dp.toPx()),
            strokeWidth = 1.4.dp.toPx(),
        )
    }
}

@Composable
private fun AccentHeadline(prefix: String, accent: String) {
    val accents = LocalOnboardingAccents.current
    Text(
        text = buildAnnotatedString {
            append(prefix.trimEnd())
            append(" ")
            withStyle(SpanStyle(color = accents.bright)) { append(accent) }
        },
        color = ChromeSilver,
        style = MaterialTheme.typography.headlineLarge.copy(
            fontWeight = FontWeight.Bold,
            lineHeight = 38.sp,
        ),
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun WelcomeIntroPage(
    wallpapers: List<Wallpaper>,
    orbitAngle: Float,
    floatPhase: Float,
    pulseGlow: Float,
) {
    val context = LocalContext.current
    val appIcon = remember(context) {
        context.packageManager.getApplicationIcon(context.applicationInfo).toBitmap().asImageBitmap()
    }
    Column(
        modifier = Modifier.fillMaxSize().padding(top = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Image(
                bitmap = appIcon,
                contentDescription = stringResource(R.string.app_name),
                modifier = Modifier.size(32.dp).clip(RoundedCornerShape(9.dp)),
            )
            Text(
                text = stringResource(R.string.app_name),
                color = ChromeSilver,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(Modifier.height(18.dp))
        AccentHeadline(
            prefix = stringResource(R.string.onboarding_title_1_prefix),
            accent = stringResource(R.string.onboarding_title_1_accent),
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.onboarding_desc_1),
            color = MutedSilver,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 12.dp),
        )
        Box(
            modifier = Modifier.fillMaxWidth().weight(1f),
            contentAlignment = Alignment.Center,
        ) {
            val accents = LocalOnboardingAccents.current
            OrbitRingCanvas(orbitAngle = orbitAngle, pulseGlow = pulseGlow)
            MiniWallpaperCard(
                wallpaper = wallpapers.pickOrNull(1),
                colors = listOf(accents.core, accents.glow, ObsidianBlack),
                modifier = Modifier
                    .offset { IntOffset(-108.dp.roundToPx(), (-22 + sin(floatPhase) * 8).dp.roundToPx()) }
                    .graphicsLayer { rotationZ = -9f },
                width = 76.dp,
                height = 124.dp,
            )
            MiniWallpaperCard(
                wallpaper = wallpapers.pickOrNull(2),
                colors = listOf(accents.core, accents.bright, ObsidianBlack),
                modifier = Modifier
                    .offset { IntOffset(104.dp.roundToPx(), (-44 + sin(floatPhase + 1.8f) * 9).dp.roundToPx()) }
                    .graphicsLayer { rotationZ = 10f },
                width = 74.dp,
                height = 116.dp,
            )
            MiniWallpaperCard(
                wallpaper = wallpapers.pickOrNull(3),
                colors = listOf(ObsidianCard, accents.glow, ObsidianBlack),
                modifier = Modifier
                    .offset { IntOffset(96.dp.roundToPx(), (68 + sin(floatPhase + 3.4f) * 7).dp.roundToPx()) }
                    .graphicsLayer { rotationZ = 6f },
                width = 82.dp,
                height = 112.dp,
            )
            HeroPhoneMockup(
                wallpaper = wallpapers.pickOrNull(0),
                modifier = Modifier
                    .offset { IntOffset(0, (sin(floatPhase + 0.8f) * 5).dp.roundToPx()) }
                    .graphicsLayer { rotationZ = -4f },
            )
        }
    }
}

@Composable
private fun DiscoverPage(
    wallpapers: List<Wallpaper>,
    isActive: Boolean,
    floatPhase: Float,
    pulseGlow: Float,
) {
    val spread by animateFloatAsState(
        targetValue = if (isActive) 1f else 0.35f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "deckSpread",
    )
    Column(
        modifier = Modifier.fillMaxSize().padding(top = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AccentHeadline(
            prefix = stringResource(R.string.onboarding_title_2_prefix),
            accent = stringResource(R.string.onboarding_title_2_accent),
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.onboarding_desc_2),
            color = MutedSilver,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 12.dp),
        )
        Box(
            modifier = Modifier.fillMaxWidth().weight(1f),
            contentAlignment = Alignment.Center,
        ) {
            val accents = LocalOnboardingAccents.current
            Canvas(modifier = Modifier.fillMaxWidth().height(220.dp)) {
                drawArc(
                    brush = Brush.horizontalGradient(listOf(Color.Transparent, accents.bright.copy(alpha = 0.7f * pulseGlow), Color.Transparent)),
                    startAngle = 15f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(size.width * 0.1f, size.height * 0.62f),
                    size = Size(size.width * 0.8f, 64.dp.toPx()),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
                )
            }
            val cards = listOf(
                Triple(-16f, -88f, listOf(accents.core, accents.glow)),
                Triple(-8f, -44f, listOf(Color(0xFF1A1E28), Color(0xFF474E5E))),
                Triple(8f, 44f, listOf(accents.core, accents.bright)),
                Triple(16f, 88f, listOf(ObsidianCard, accents.glow)),
            )
            cards.forEachIndexed { idx, (rot, xOff, colors) ->
                val bob = sin(floatPhase + idx * 1.1f) * 4f
                MiniWallpaperCard(
                    wallpaper = wallpapers.pickOrNull(idx + 4),
                    colors = colors,
                    modifier = Modifier
                        .offset { IntOffset((xOff * spread).dp.roundToPx(), (16f + abs(rot) * 0.8f + bob).dp.roundToPx()) }
                        .graphicsLayer { rotationZ = rot * spread },
                    width = 96.dp,
                    height = 178.dp,
                )
            }
            MiniWallpaperCard(
                wallpaper = wallpapers.pickOrNull(8),
                colors = listOf(accents.core, accents.bright, ObsidianBlack),
                modifier = Modifier.offset { IntOffset(0, (sin(floatPhase) * 6).dp.roundToPx()) },
                width = 114.dp,
                height = 216.dp,
            )
        }
    }
}

@Composable
private fun PersonalizePage(
    wallpapers: List<Wallpaper>,
    orbitAngle: Float,
    floatPhase: Float,
    pulseGlow: Float,
) {
    val cache = LocalImageCacheManager.current
    Column(
        modifier = Modifier.fillMaxSize().padding(top = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AccentHeadline(
            prefix = stringResource(R.string.onboarding_title_3_prefix),
            accent = stringResource(R.string.onboarding_title_3_accent),
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.onboarding_desc_3),
            color = MutedSilver,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 12.dp),
        )
        Box(
            modifier = Modifier.fillMaxWidth().weight(1f),
            contentAlignment = Alignment.Center,
        ) {
            OrbitRingCanvas(orbitAngle = orbitAngle, pulseGlow = pulseGlow)
            Surface(
                modifier = Modifier
                    .offset { IntOffset(54.dp.roundToPx(), (12 + sin(floatPhase + 1.5f) * 5).dp.roundToPx()) }
                    .size(width = 128.dp, height = 228.dp)
                    .graphicsLayer { rotationZ = 6f },
                shape = RoundedCornerShape(24.dp),
                color = ObsidianCard,
                border = BorderStroke(1.5.dp, ChromeSilver.copy(alpha = 0.45f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(6.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Brush.verticalGradient(listOf(ObsidianCard, LocalOnboardingAccents.current.core.copy(alpha = 0.65f), ObsidianBlack))),
                ) {
                    wallpapers.pickOrNull(10)?.let { backWall ->
                        AsyncImage(
                            model = cache.thumbnailRequest(backWall.thumbUrl ?: backWall.url, 360, 640),
                            imageLoader = cache.imageLoader,
                            contentDescription = backWall.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    Column(
                        modifier = Modifier.align(Alignment.BottomCenter).padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        repeat(2) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                repeat(4) {
                                    Box(Modifier.size(18.dp).clip(RoundedCornerShape(5.dp)).background(ChromeSilver.copy(alpha = 0.35f)))
                                }
                            }
                        }
                    }
                }
            }
            HeroPhoneMockup(
                wallpaper = wallpapers.pickOrNull(9),
                modifier = Modifier.offset { IntOffset(12.dp.roundToPx(), (sin(floatPhase) * 5).dp.roundToPx()) },
                showLockClock = true,
            )
            val actionIcons = listOf(Icons.Outlined.FavoriteBorder, Icons.Outlined.Download, Icons.Outlined.Fullscreen)
            actionIcons.forEachIndexed { index, icon ->
                val yOffset = (-52 + index * 54) + sin(floatPhase + index * 1.2f) * 5f
                Surface(
                    modifier = Modifier
                        .offset { IntOffset((-106).dp.roundToPx(), yOffset.dp.roundToPx()) }
                        .size(44.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = ObsidianCard.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, ChromeSilver.copy(alpha = 0.38f)),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, tint = ChromeSilver, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionsPage(
    orbitAngle: Float,
    pulseGlow: Float,
    notificationsGranted: Boolean,
    installAllowed: Boolean,
    onNotificationsClick: () -> Unit,
    onInstallClick: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(top = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.size(116.dp),
            contentAlignment = Alignment.Center,
        ) {
            val accents = LocalOnboardingAccents.current
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(listOf(accents.bright.copy(alpha = 0.35f * pulseGlow), Color.Transparent)),
                    radius = size.minDimension * 0.5f,
                )
                rotate(orbitAngle) {
                    drawArc(
                        brush = Brush.sweepGradient(listOf(Color.Transparent, accents.bright, ChromeSilver, Color.Transparent)),
                        startAngle = 0f,
                        sweepAngle = 220f,
                        useCenter = false,
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
            }
            Surface(
                shape = CircleShape,
                color = ObsidianCard,
                border = BorderStroke(1.2.dp, ChromeSilver.copy(alpha = 0.45f)),
                modifier = Modifier.size(68.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = ChromeSilver,
                        modifier = Modifier.size(34.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.onboarding_title_4),
            color = ChromeSilver,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.onboarding_desc_4),
            color = MutedSilver,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 12.dp),
        )
        Spacer(Modifier.height(26.dp))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OnboardingPermissionCard(
                icon = Icons.Outlined.Notifications,
                title = stringResource(R.string.permission_notifications_title),
                subtitle = stringResource(R.string.permission_notifications_desc),
                granted = notificationsGranted,
                onClick = onNotificationsClick,
            )
            OnboardingPermissionCard(
                icon = Icons.Outlined.Security,
                title = stringResource(R.string.permission_install_title),
                subtitle = stringResource(R.string.permission_install_desc),
                granted = installAllowed,
                onClick = onInstallClick,
            )
        }
    }
}

@Composable
private fun OnboardingPermissionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val cardShape = RoundedCornerShape(20.dp)
    val accents = LocalOnboardingAccents.current
    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = Modifier
            .fillMaxWidth()
            .bouncePress(interactionSource)
            .walloraGlass(shape = cardShape, glass = Glass.Clear.interactive(), drawBorder = false),
        shape = cardShape,
        color = ObsidianCard.copy(alpha = 0.78f),
        border = BorderStroke(
            width = 1.dp,
            color = if (granted) accents.bright.copy(alpha = 0.65f) else ChromeSilver.copy(alpha = 0.24f),
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(concentricCornerRadius(20.dp, 14.dp)),
                color = if (granted) accents.glow.copy(alpha = 0.22f) else ChromeSilver.copy(alpha = 0.08f),
                modifier = Modifier.size(42.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (granted) accents.bright else ChromeSilver,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    color = ChromeSilver,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = subtitle,
                    color = MutedSilver,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            if (granted) {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = stringResource(R.string.permission_granted),
                    tint = accents.bright,
                    modifier = Modifier.size(22.dp),
                )
            } else {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = stringResource(R.string.permission_allow),
                    tint = MutedSilver,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun OrbitRingCanvas(orbitAngle: Float, pulseGlow: Float) {
    val accents = LocalOnboardingAccents.current
    Canvas(modifier = Modifier.size(260.dp)) {
        val rad = orbitAngle * (PI.toFloat() / 180f)
        val rx = size.width * 0.46f
        val ry = size.height * 0.19f
        val center = Offset(size.width / 2f, size.height * 0.62f)
        rotate(degrees = -14f, pivot = center) {
            drawOval(
                brush = Brush.sweepGradient(
                    listOf(Color.Transparent, accents.bright.copy(alpha = 0.85f * pulseGlow), ChromeSilver.copy(alpha = 0.5f), Color.Transparent),
                    center = center,
                ),
                topLeft = Offset(center.x - rx, center.y - ry),
                size = Size(rx * 2f, ry * 2f),
                style = Stroke(width = 1.6.dp.toPx()),
            )
            val dotX = center.x + cos(rad) * rx
            val dotY = center.y + sin(rad) * ry
            drawCircle(color = accents.bright, radius = 4.dp.toPx(), center = Offset(dotX, dotY))
            drawCircle(color = ChromeSilver, radius = 1.8.dp.toPx(), center = Offset(dotX, dotY))
        }
    }
}

@Composable
private fun HeroPhoneMockup(
    wallpaper: Wallpaper?,
    modifier: Modifier = Modifier,
    showLockClock: Boolean = false,
) {
    val cache = LocalImageCacheManager.current
    Surface(
        modifier = modifier.size(width = 148.dp, height = 256.dp),
        shape = RoundedCornerShape(28.dp),
        color = ObsidianCard,
        border = BorderStroke(1.8.dp, ChromeSilver.copy(alpha = 0.72f)),
        shadowElevation = 14.dp,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(7.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.verticalGradient(listOf(ObsidianCard, LocalOnboardingAccents.current.glow, ObsidianBlack))),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val peak = Path().apply {
                    moveTo(0f, size.height)
                    lineTo(0f, size.height * 0.68f)
                    lineTo(size.width * 0.34f, size.height * 0.46f)
                    lineTo(size.width * 0.64f, size.height * 0.62f)
                    lineTo(size.width, size.height * 0.42f)
                    lineTo(size.width, size.height)
                    close()
                }
                drawPath(peak, ObsidianBlack.copy(alpha = 0.72f))
                if (!showLockClock) {
                    drawCircle(
                        color = ChromeSilver.copy(alpha = 0.8f),
                        radius = 10.dp.toPx(),
                        center = Offset(size.width * 0.72f, size.height * 0.24f),
                    )
                }
            }
            if (wallpaper != null) {
                AsyncImage(
                    model = cache.thumbnailRequest(wallpaper.thumbUrl ?: wallpaper.url, 360, 640),
                    imageLoader = cache.imageLoader,
                    contentDescription = wallpaper.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            if (showLockClock) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp)
                        .background(Brush.verticalGradient(listOf(ObsidianBlack.copy(alpha = 0.65f), Color.Transparent))),
                )
                Column(
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(Icons.Outlined.Lock, contentDescription = null, tint = ChromeSilver.copy(alpha = 0.85f), modifier = Modifier.size(14.dp))
                    Spacer(Modifier.height(4.dp))
                    Text("12:30", color = ChromeSilver, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun MiniWallpaperCard(
    wallpaper: Wallpaper?,
    colors: List<Color>,
    modifier: Modifier = Modifier,
    width: Dp,
    height: Dp,
) {
    val cache = LocalImageCacheManager.current
    Surface(
        modifier = modifier.size(width = width, height = height),
        shape = RoundedCornerShape(18.dp),
        color = ObsidianCard,
        border = BorderStroke(1.2.dp, ChromeSilver.copy(alpha = 0.45f)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.verticalGradient(colors)),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val wave = Path().apply {
                    moveTo(0f, size.height)
                    lineTo(0f, size.height * 0.65f)
                    lineTo(size.width * 0.45f, size.height * 0.50f)
                    lineTo(size.width, size.height * 0.68f)
                    lineTo(size.width, size.height)
                    close()
                }
                drawPath(wave, ObsidianBlack.copy(alpha = 0.55f))
            }
            if (wallpaper != null) {
                AsyncImage(
                    model = cache.thumbnailRequest(wallpaper.thumbUrl ?: wallpaper.url, 360, 640),
                    imageLoader = cache.imageLoader,
                    contentDescription = wallpaper.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

private fun List<Wallpaper>.pickOrNull(index: Int): Wallpaper? =
    if (isEmpty()) null else this[index % size]
