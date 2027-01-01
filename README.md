# Nova ecosystem

This repository currently contains **Nova Launcher for Android™**, an Android home-screen launcher used to develop and test Nova interface ideas. It is separate from the future standalone **Nova Launcher for Nova OS**.

## Current implementation

The first Android project skeleton is in place:

- Kotlin + Jetpack Compose.
- Android launcher entry point (HOME intent).
- First-run theme selection: platform collection, then visual style.
- A `+ Add` action on the first screen to import a local `.theme-nova` file.
- Nova Octavia Power engine parses `.theme-nova` packages and applies color, surface, and corner-radius tokens to the launcher.
- Built-in Octavia palettes cover the starter Apple, Microsoft, Xbox, PlayStation, Nintendo, and desktop style collections.
- The Android APK produced by this repository is the Android launcher build. It is not the standalone Nova OS launcher.
- Nova Creator is a broader creation tool for the Nova ecosystem. Its future Nova OS toolset is intended to support both applications and themes; it should not be described as only an Android theme exporter.
- Saved design selection using Android app preferences.
- Installed-app discovery, search, and launch.
- Minimum Android version: Android 8.0 (API 26).
- Initial app version: 0.1.0-alpha01.

This is an early development project. Debug APKs are produced by the GitHub Actions workflow; device testing and feature completeness may vary by build.

## Project vision

- Replace the Android home screen with a customizable Nova workspace.
- Organize design collections by platform/brand (for example Microsoft, Apple, Xbox, PlayStation and Nintendo).
- Let users choose a specific visual era or system design inside each collection.
- Provide a built-in control/notification experience where Android permits it; full replacement of system UI may require capabilities unavailable to ordinary apps.
- Support importing local `.theme-nova` theme files.
- Include Nova Theme Store for discovering and installing community themes.

## Theme publishing

Proposed publishing flow:

1. Creator submits a theme through the project's Telegram channel.
2. The submitted package is scanned with VirusTotal. A detected threat stops the review.
3. A human review checks for prohibited 18+ content and performs an additional safety/content review.
4. Approved releases are published to the project's GitHub-hosted catalogue.

Local theme imports are currently JSON-based `.theme-nova` files. Nova Octavia Power validates the format, version, size, name, and color values, then applies the supported palette. Icon packs, wallpapers, typography, widget presets, asset bundles, and deeper security validation remain future work. Theme files are data-only and must never contain executable code. Virus scanning is a useful signal, not a guarantee that a file is safe.

## Android modules

- `:app` — Nova Launcher for Android™.
- `:octavia` — Nova Octavia Power, the shared theme engine that helps power theme creation and application.
- `:creator` — Nova Creator companion application/tooling module for the Nova ecosystem. The Nova OS direction covers both applications and themes; it is distinct from the Android launcher APK.
- `.github/workflows/android-build.yml` — builds both debug APKs on pushes, pull requests, and manual workflow dispatch.
- `docs/THEME_FORMAT.md` — documents the version 1 theme package format.

## Planned companion tools

- **Nova Theme Store** — theme catalogue shared with the future Nova OS ecosystem.

## Android limitation

A regular third-party launcher can replace the home screen, but it cannot fully replace protected system UI such as the OEM notification shade/control center on every Android device. Nova Launcher will need a supported in-app/overlay approach for its own control panel, while respecting Android permissions and device restrictions.

## Build requirements

- Android Studio with JDK 17.
- Android Gradle Plugin 8.7.3.
- Kotlin 2.0.21.
- Android SDK Platform 35.

Open the repository in Android Studio and sync the Gradle project to build the debug APK.
