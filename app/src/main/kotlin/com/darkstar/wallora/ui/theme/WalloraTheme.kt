package com.darkstar.wallora.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.darkstar.wallora.R
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowInsetsControllerCompat
import com.darkstar.wallora.data.PreferencesStore
import com.darkstar.wallora.model.AccentGradient
import com.darkstar.wallora.model.AccentStyle
import com.darkstar.wallora.model.ThemeMode
import io.github.itshedimisawi.vitro.Glass
import io.github.itshedimisawi.vitro.GlassBackdrop
import io.github.itshedimisawi.vitro.LocalGlassDarkTheme
import io.github.itshedimisawi.vitro.glassEffect

val LocalAccentBrush = staticCompositionLocalOf {
    Brush.horizontalGradient(listOf(Color(0xFF1D4ED8), Color(0xFF3B82F6)))
}

val LocalLiquidGlassEnabled = staticCompositionLocalOf { true }
val LocalLiquidGlassPreferred = staticCompositionLocalOf { true }
val LocalGlassBackdrop = staticCompositionLocalOf<GlassBackdrop?> { null }

fun concentricCornerRadius(outer: Dp, padding: Dp, border: Dp = 0.dp, ownRadius: Dp = outer): Dp {
    val gap = (padding + border).coerceAtLeast(0.dp)
    val halfOuter = outer / 2f
    return when {
        gap <= halfOuter -> (outer - gap).coerceAtLeast(halfOuter)
        gap <= outer -> halfOuter
        gap < outer * 2f -> {
            val t = ((gap - outer) / outer).coerceIn(0f, 1f)
            halfOuter + (ownRadius - halfOuter) * t
        }
        else -> ownRadius
    }
}

@Composable
fun alphaBorderColor(isDark: Boolean = LocalGlassDarkTheme.current ?: isSystemInDarkTheme()): Color =
    if (isDark) Color.White.copy(alpha = 0.10f)
    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.32f)

private val WalloraShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

private val OutfitFontFamily = FontFamily(
    Font(R.font.outfit_regular, FontWeight.Normal),
    Font(R.font.outfit_medium, FontWeight.Medium),
    Font(R.font.outfit_semibold, FontWeight.SemiBold),
    Font(R.font.outfit_bold, FontWeight.Bold),
)

private val WalloraTypography = Typography(
    displayLarge = TextStyle(fontFamily = OutfitFontFamily, fontSize = 57.sp, lineHeight = 64.sp, fontWeight = FontWeight.Normal, letterSpacing = (-0.2).sp),
    displayMedium = TextStyle(fontFamily = OutfitFontFamily, fontSize = 45.sp, lineHeight = 52.sp, fontWeight = FontWeight.Normal, letterSpacing = 0.sp),
    displaySmall = TextStyle(fontFamily = OutfitFontFamily, fontSize = 36.sp, lineHeight = 44.sp, fontWeight = FontWeight.Normal, letterSpacing = 0.sp),
    headlineLarge = TextStyle(fontFamily = OutfitFontFamily, fontSize = 32.sp, lineHeight = 40.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.sp),
    headlineMedium = TextStyle(fontFamily = OutfitFontFamily, fontSize = 28.sp, lineHeight = 36.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.sp),
    headlineSmall = TextStyle(fontFamily = OutfitFontFamily, fontSize = 24.sp, lineHeight = 32.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.sp),
    titleLarge = TextStyle(fontFamily = OutfitFontFamily, fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.sp),
    titleMedium = TextStyle(fontFamily = OutfitFontFamily, fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.15.sp),
    titleSmall = TextStyle(fontFamily = OutfitFontFamily, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.1.sp),
    bodyLarge = TextStyle(fontFamily = OutfitFontFamily, fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.Normal, letterSpacing = 0.5.sp),
    bodyMedium = TextStyle(fontFamily = OutfitFontFamily, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Normal, letterSpacing = 0.2.sp),
    bodySmall = TextStyle(fontFamily = OutfitFontFamily, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Normal, letterSpacing = 0.4.sp),
    labelLarge = TextStyle(fontFamily = OutfitFontFamily, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.1.sp),
    labelMedium = TextStyle(fontFamily = OutfitFontFamily, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.5.sp),
    labelSmall = TextStyle(fontFamily = OutfitFontFamily, fontSize = 11.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.5.sp),
)

@Composable
fun glassCardTint(): Color {
    val isDark = LocalGlassDarkTheme.current ?: isSystemInDarkTheme()
    return if (isDark) MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.86f)
}

@Composable
fun glassCardBorderBrush(): Brush {
    val isDark = LocalGlassDarkTheme.current ?: isSystemInDarkTheme()
    val outline = MaterialTheme.colorScheme.outlineVariant
    return remember(isDark, outline) {
        if (isDark) Brush.linearGradient(listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.08f), Color.White.copy(alpha = 0.04f)), Offset.Zero, Offset(600f, 600f))
        else Brush.linearGradient(listOf(Color.White.copy(alpha = 0.96f), outline.copy(alpha = 0.28f), outline.copy(alpha = 0.16f)), Offset.Zero, Offset(600f, 600f))
    }
}

@Composable
fun Modifier.accentGradientTint(): Modifier {
    val brush = LocalAccentBrush.current
    return this
        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithCache {
            onDrawWithContent {
                drawContent()
                drawRect(brush = brush, blendMode = BlendMode.SrcAtop)
            }
        }
}

@Composable
fun Modifier.bouncePress(interactionSource: MutableInteractionSource): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.93f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "bouncePress",
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@Composable
fun Modifier.walloraGlass(
    shape: CornerBasedShape = RoundedCornerShape(50),
    glass: Glass = Glass.Regular,
    drawBorder: Boolean = true,
): Modifier {
    val enabled = LocalLiquidGlassEnabled.current
    val backdrop = LocalGlassBackdrop.current
    return if (enabled && backdrop != null) {
        val dark = LocalGlassDarkTheme.current ?: isSystemInDarkTheme()
        val effect = this
            .clip(shape)
            .glassEffect(backdrop, glass, shape)
        if (drawBorder) effect.border(
                width = 0.85.dp,
                brush = glassCardBorderBrush(),
                shape = shape,
            ) else effect
    } else {
        this
    }
}

fun accentGradientColors(gradient: AccentGradient): List<Color> = when (gradient) {
    AccentGradient.SUNSET -> listOf(Color(0xFF667EEA), Color(0xFF764BA2))
    AccentGradient.OCEAN -> listOf(Color(0xFF00C6FF), Color(0xFF0072FF))
    AccentGradient.AURORA -> listOf(Color(0xFF43E97B), Color(0xFF38F9D7))
    AccentGradient.PURPLE_HAZE -> listOf(Color(0xFF8E44AD), Color(0xFFF8B500))
    AccentGradient.PEACH -> listOf(Color(0xFFFF7E5F), Color(0xFFFEB47B))
    AccentGradient.EMERALD -> listOf(Color(0xFF11998E), Color(0xFF38EF7D))
    AccentGradient.CHERRY -> listOf(Color(0xFFFF2D55), Color(0xFFFFA600))
    AccentGradient.ROYAL -> listOf(Color(0xFF1D4ED8), Color(0xFF3B82F6))
    AccentGradient.AMBER -> listOf(Color(0xFFFF6EC7), Color(0xFFFF9A44))
    AccentGradient.MINT -> listOf(Color(0xFF0F2027), Color(0xFF203A43))
    AccentGradient.ROSE -> listOf(Color(0xFFA18CD1), Color(0xFFFBC2EB))
    AccentGradient.INDIGO -> listOf(Color(0xFFFF9966), Color(0xFFFF5E62))
    AccentGradient.CUSTOM -> listOf(Color(0xFF1D4ED8), Color(0xFF93C5FD))
}

@Composable
fun WalloraTheme(
    preferences: PreferencesStore,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val darkTheme = when (preferences.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    SideEffect {
        (context as? Activity)?.window?.let { window ->
            WindowInsetsControllerCompat(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    val gradientColors = if (preferences.accentGradient == AccentGradient.CUSTOM) {
        listOf(Color(preferences.customGradientStart), Color(preferences.customGradientEnd))
    } else {
        accentGradientColors(preferences.accentGradient)
    }

    val baseScheme = when {
        preferences.dynamicColors && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && darkTheme ->
            dynamicDarkColorScheme(context)
        preferences.dynamicColors && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            dynamicLightColorScheme(context)
        darkTheme -> darkColorScheme(
            background = if (preferences.pureBlack) Color.Black else Color(0xFF141313),
            surface = if (preferences.pureBlack) Color.Black else Color(0xFF1C1B1B),
            surfaceContainerLow = if (preferences.pureBlack) Color(0xFF0E0E0E) else Color(0xFF1C1B1F),
            surfaceContainer = if (preferences.pureBlack) Color(0xFF141414) else Color(0xFF201F23),
            surfaceContainerHigh = if (preferences.pureBlack) Color(0xFF1C1C1C) else Color(0xFF26252A),
            surfaceContainerHighest = if (preferences.pureBlack) Color(0xFF242424) else Color(0xFF2E2D32),
        )
        else -> lightColorScheme(
            background = Color(0xFFF6F7FA),
            surface = Color.White,
            surfaceVariant = Color(0xFFF0F1F5),
            surfaceContainerLow = Color.White,
        )
    }

    val colorScheme = if (preferences.dynamicColors) {
        if (darkTheme && preferences.pureBlack) {
            baseScheme.copy(
                background = Color.Black,
                surface = Color.Black,
                surfaceContainerLow = Color(0xFF0E0E0E),
                surfaceContainer = Color(0xFF141414),
                surfaceContainerHigh = Color(0xFF1C1C1C),
                surfaceContainerHighest = Color(0xFF242424),
            )
        } else {
            baseScheme
        }
    } else {
        val accent = if (preferences.accentStyle == AccentStyle.GRADIENT) {
            gradientColors.first()
        } else {
            Color(preferences.customColor)
        }
        val onPrimary = if (accent.luminance() > 0.5f) Color.Black else Color.White
        baseScheme.copy(
            primary = accent,
            onPrimary = onPrimary,
            primaryContainer = accent.copy(alpha = 0.16f),
            onPrimaryContainer = accent,
        )
    }

    val accentBrush = when {
        preferences.dynamicColors -> Brush.horizontalGradient(listOf(colorScheme.primary, colorScheme.tertiary))
        preferences.accentStyle == AccentStyle.GRADIENT -> Brush.horizontalGradient(gradientColors)
        else -> Brush.horizontalGradient(listOf(Color(preferences.customColor), Color(preferences.customColor)))
    }

    CompositionLocalProvider(
        LocalAccentBrush provides accentBrush,
        LocalLiquidGlassEnabled provides preferences.liquidGlass,
        LocalLiquidGlassPreferred provides preferences.liquidGlass,
        LocalGlassDarkTheme provides darkTheme,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            shapes = WalloraShapes,
            typography = WalloraTypography,
            content = content,
        )
    }
}
