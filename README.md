<div align="center">

<p align="center">
  <img src=".github/assets/logo.png" width="180" alt="Wallora logo">
</p>

<p align="center">
  <strong>Minimal wallpapers for Android.</strong><br>
  An open-source Android wallpaper app built with Kotlin and Jetpack Compose.
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Android-API%2026%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android API 26+">
  <img src="https://img.shields.io/endpoint?url=https://raw.githubusercontent.com/Darkstar085/Wallora/main/.github/badges/kotlin.json&style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin version">
  <img src="https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose">
  <img src="https://img.shields.io/badge/Material%203-Expressive-6750A4?style=for-the-badge&logo=materialdesign&logoColor=white" alt="Material 3 Expressive">
  <img src="https://img.shields.io/github/v/release/Darkstar085/Wallora?style=for-the-badge&label=Latest%20Release&color=FF6F00" alt="Latest Release">
  <img src="https://img.shields.io/endpoint?url=https://raw.githubusercontent.com/Darkstar085/Wallora/main/.github/badges/downloads.json&style=for-the-badge&label=APK%20Downloads" alt="APK Downloads">
  <img src="https://img.shields.io/badge/License-MIT-E91E63?style=for-the-badge" alt="MIT License">
</p>

</div>

---

## Features

- Browse wallpapers, filter by collection, and preview featured picks in a depth carousel
- Save wallpapers to Favorites for quick access
- Full-screen swipeable preview with double-tap zoom
- Thumbnail-first grid loading with particle skeleton placeholders and full-resolution preview on open
- Cancellable and resumable wallpaper downloads to `Pictures/Wallora` or a custom folder
- Apply wallpapers directly to the Home screen, Lock screen, or both
- Guided welcome flow for onboarding and required permissions
- In-app update checks via `app-release.json` and SHA-256 verified downloads from GitHub Releases
- Material 3 theming with Pure Black AMOLED, dynamic colors, blue default accent, custom presets, Outfit typography, and Vitro liquid glass

## Screenshots

<p align="center">
  <img src=".github/assets/onboard_1.png" width="31%" alt="Wallora Onboarding welcome">
  <img src=".github/assets/onboard_2.png" width="31%" alt="Wallora Onboarding setup">
  <img src=".github/assets/onboard_3.png" width="31%" alt="Wallora Onboarding preview">
</p>

<p align="center">
  <img src=".github/assets/home.png" width="31%" alt="Wallora Home screen">
  <img src=".github/assets/preview.png" width="31%" alt="Wallora full-screen preview">
  <img src=".github/assets/fav.png" width="31%" alt="Wallora Favorites screen">
</p>

<p align="center">
  <img src=".github/assets/settings.png" width="31%" alt="Wallora Settings hub">
  <img src=".github/assets/appearance.png" width="31%" alt="Wallora Appearance settings">
  <img src=".github/assets/about.png" width="31%" alt="Wallora About screen">
</p>

## Tech Stack

| Layer | Choice |
|---|---|
| Language | Kotlin `2.5.0` |
| UI | Jetpack Compose (`BOM 2026.12.00`), Material 3, `Outfit` typography |
| Glass | Vitro (`0.1.0`) refractive liquid glass |
| Images & Network | Coil `3.7.0` (`coil-compose`, `coil-network-okhttp`), OkHttp |
| Animations | Lottie Compose (`6.7.1`) |
| Background Work | AndroidX WorkManager (`2.12.0`) |
| Build & CI | Gradle `9.9.4`, AGP `9.5.3`, GitHub Actions |

## Project Structure

```text
Wallora/
├── .github/
│   ├── assets/             # App logo and README screenshots
│   ├── badges/             # Dynamic Kotlin and APK download badge JSONs
│   ├── scripts/            # Release, Telegram, badge, and cleanup scripts
│   └── workflows/          # Debug, release, badge, and cleanup workflows
└── app/src/main/kotlin/com/darkstar/wallora/
    ├── MainActivity.kt
    ├── WalloraApp.kt
    ├── WalloraApplication.kt
    ├── data/               # Catalog, cache, favorites, preferences, downloader, applier, updater
    ├── model/              # Wallpaper and settings models
    └── ui/
        ├── components/     # Shared cards and glass dialogs/sheets
        ├── favorites/      # Saved wallpapers screen
        ├── home/           # Featured carousel, collection chips, and grid
        ├── onboarding/     # Welcome flow and permission prompts
        ├── preview/        # Full-screen pager, zoom, apply, and download actions
        ├── settings/       # Hub, appearance, storage, system, and about screens
        └── theme/          # Colors, Outfit typography, shapes, and glass helpers
```

## Quick Start

### Requirements

- Android Studio
- JDK 17
- Android SDK 37.1
- Android 8.0 (API 26) or newer

### Clone

```bash
git clone https://github.com/Darkstar085/Wallora.git
cd Wallora
```

### Build

The repository includes the Gradle wrapper:

```bash
./gradlew assembleDebug
```

The generated debug APK is placed under `app/build/outputs/apk/debug/`.

For a release build:

```bash
./gradlew assembleRelease
```

Release signing uses:

```text
ANDROID_KEYSTORE_PATH
ANDROID_KEYSTORE_PASSWORD
ANDROID_KEY_ALIAS
ANDROID_KEY_PASSWORD
```

## Releases

Download the latest signed APK from [Releases](https://github.com/Darkstar085/Wallora/releases).

## Wallpaper Catalog

Wallora reads `api/wallpapers.json` from [Darkstar085/Wallpapers](https://github.com/Darkstar085/Wallpapers).

Wallpaper images are maintained separately and may have their own licensing and attribution requirements.

## Contributing

Contributions, bug reports, and improvements are welcome. Keep changes focused and follow the existing Kotlin, Jetpack Compose, and Conventional Commit conventions.

## License

Wallora is licensed under the [MIT License](LICENSE).

---

<p align="center">
  <strong>Wallora</strong> · Wallpapers for a brighter you.
</p>
