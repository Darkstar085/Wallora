<div align="center">

<p align="center">
  <img src=".github/assets/logo.png" width="180" alt="Wallora logo">
</p>

<p align="center">
  <strong>Beautiful wallpapers. Simple experience.</strong><br>
  An open-source Android wallpaper app built with Kotlin and Jetpack Compose.
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Android-API%2026%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android API 26+">
  <img src="https://img.shields.io/endpoint?url=https://raw.githubusercontent.com/Darkstar085/Wallora/main/.github/badges/kotlin.json&style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin version">
  <img src="https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose">
  <img src="https://img.shields.io/badge/Material%203-Expressive-6750A4?style=for-the-badge&logo=materialdesign&logoColor=white" alt="Material 3 Expressive">
  <img src="https://img.shields.io/github/v/release/Darkstar085/Wallora?style=for-the-badge&label=Latest%20Release&color=FF6F00" alt="Latest Release">
  <img src="https://img.shields.io/endpoint?url=https://raw.githubusercontent.com/Darkstar085/Wallora/main/.github/badges/downloads.json&style=for-the-badge&label=APK%20Downloads" alt="APK Downloads">
  <img src="https://img.shields.io/github/license/Darkstar085/Wallora?style=for-the-badge&color=E91E63" alt="MIT License">
</p>

</div>

---

## Features

- Browse curated wallpapers and filter by collection
- Save wallpapers to Favorites for quick access
- Full-screen swipeable preview with double-tap zoom
- Download wallpapers to `Pictures/Wallora` or a custom folder with notifications
- Apply wallpapers directly to the Home screen, Lock screen, or both
- In-app update checks and SHA-256 verified downloads from GitHub Releases
- Material 3 theming with Pure Black AMOLED, dynamic colors, custom accents, Outfit typography, and Vitro liquid glass

## Screenshots

<p align="center">
  <img width="100%" alt="Wallora app screenshots" src=".github/assets/app.png">
</p>

## Tech Stack

- **Kotlin** & **Jetpack Compose**
- **Material 3** with **Outfit** typography
- **Vitro** for refractive liquid glass surfaces
- **Coil 3** & **OkHttp** for image loading and networking
- **Lottie** for animations
- **WorkManager** for background update checks and downloads
- **Gradle + GitHub Actions**

## Quick Start

### Requirements

- Android Studio
- JDK 17
- Android SDK 37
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
