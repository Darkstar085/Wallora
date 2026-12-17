package com.darkstar.wallora.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import com.darkstar.wallora.model.AccentGradient
import com.darkstar.wallora.model.AccentStyle
import com.darkstar.wallora.model.ThemeMode

class PreferencesStore(context: Context) {
    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    var themeMode by mutableStateOf(readThemeMode())
        private set

    var pureBlack by mutableStateOf(preferences.getBoolean(KEY_PURE_BLACK, false))
        private set

    var dynamicColors by mutableStateOf(preferences.getBoolean(KEY_DYNAMIC_COLORS, false))
        private set

    var customColor by mutableIntStateOf(preferences.getInt(KEY_CUSTOM_COLOR, DEFAULT_ACCENT_COLOR))
        private set

    var accentStyle by mutableStateOf(readEnum(KEY_ACCENT_STYLE, AccentStyle.SOLID))
        private set

    var accentGradient by mutableStateOf(readEnum(KEY_ACCENT_GRADIENT, AccentGradient.SUNSET))
        private set

    var customGradientStart by mutableIntStateOf(preferences.getInt(KEY_CUSTOM_GRADIENT_START, DEFAULT_GRADIENT_START))
        private set

    var customGradientEnd by mutableIntStateOf(preferences.getInt(KEY_CUSTOM_GRADIENT_END, DEFAULT_GRADIENT_END))
        private set

    var liquidGlass by mutableStateOf(preferences.getBoolean(KEY_LIQUID_GLASS, true))
        private set

    var downloadLocationUri by mutableStateOf(preferences.getString(KEY_DOWNLOAD_LOCATION, null))
        private set

    var onboardingCompleted by mutableStateOf(preferences.getBoolean(KEY_ONBOARDING_COMPLETED, false))
        private set

    fun updateThemeMode(value: ThemeMode) {
        themeMode = value
        preferences.edit { putString(KEY_THEME, value.name) }
    }

    fun updatePureBlack(value: Boolean) {
        pureBlack = value
        preferences.edit { putBoolean(KEY_PURE_BLACK, value) }
    }

    fun updateDynamicColors(value: Boolean) {
        dynamicColors = value
        preferences.edit { putBoolean(KEY_DYNAMIC_COLORS, value) }
    }

    fun updateCustomColor(value: Int) {
        customColor = value
        preferences.edit { putInt(KEY_CUSTOM_COLOR, value) }
    }

    fun updateAccentStyle(value: AccentStyle) {
        accentStyle = value
        preferences.edit { putString(KEY_ACCENT_STYLE, value.name) }
    }

    fun updateAccentGradient(value: AccentGradient) {
        accentGradient = value
        preferences.edit { putString(KEY_ACCENT_GRADIENT, value.name) }
    }

    fun updateCustomGradientColors(start: Int, end: Int) {
        customGradientStart = start
        customGradientEnd = end
        preferences.edit {
            putInt(KEY_CUSTOM_GRADIENT_START, start)
            putInt(KEY_CUSTOM_GRADIENT_END, end)
        }
    }

    fun updateLiquidGlass(value: Boolean) {
        liquidGlass = value
        preferences.edit { putBoolean(KEY_LIQUID_GLASS, value) }
    }

    fun updateDownloadLocationUri(value: String?) {
        downloadLocationUri = value
        preferences.edit { putString(KEY_DOWNLOAD_LOCATION, value) }
    }

    fun updateOnboardingCompleted(value: Boolean) {
        onboardingCompleted = value
        preferences.edit { putBoolean(KEY_ONBOARDING_COMPLETED, value) }
    }

    private fun readThemeMode(): ThemeMode = readEnum(KEY_THEME, ThemeMode.SYSTEM)

    private inline fun <reified T : Enum<T>> readEnum(key: String, fallback: T): T = runCatching {
        enumValueOf<T>(preferences.getString(key, fallback.name) ?: fallback.name)
    }.getOrDefault(fallback)

    companion object {
        private const val PREFERENCES_NAME = "wallora_preferences"
        private const val KEY_THEME = "theme_mode"
        private const val KEY_PURE_BLACK = "pure_black"
        private const val KEY_DYNAMIC_COLORS = "dynamic_colors"
        private const val KEY_CUSTOM_COLOR = "custom_color"
        private const val KEY_ACCENT_STYLE = "accent_style"
        private const val KEY_ACCENT_GRADIENT = "accent_gradient"
        private const val KEY_CUSTOM_GRADIENT_START = "custom_gradient_start"
        private const val KEY_CUSTOM_GRADIENT_END = "custom_gradient_end"
        private const val KEY_LIQUID_GLASS = "liquid_glass"
        private const val KEY_DOWNLOAD_LOCATION = "download_location_uri"
        private const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"
        const val DEFAULT_ACCENT_COLOR = 0xFF7E57C2.toInt()
        const val DEFAULT_GRADIENT_START = 0xFF667EEA.toInt()
        const val DEFAULT_GRADIENT_END = 0xFF764BA2.toInt()
    }
}
