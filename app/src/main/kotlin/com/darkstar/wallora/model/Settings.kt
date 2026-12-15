package com.darkstar.wallora.model

enum class ThemeMode(val label: String) {
    SYSTEM("System default"),
    LIGHT("Light"),
    DARK("Dark"),
}

enum class WallpaperTarget(val label: String) {
    HOME("Home screen"),
    LOCK("Lock screen"),
    BOTH("Home & lock screen"),
}

enum class AccentStyle {
    SOLID,
    GRADIENT,
}

enum class AccentGradient {
    SUNSET,
    OCEAN,
    AURORA,
    PURPLE_HAZE,
    PEACH,
    EMERALD,
    CHERRY,
    ROYAL,
    AMBER,
    MINT,
    ROSE,
    INDIGO,
    CUSTOM,
}
