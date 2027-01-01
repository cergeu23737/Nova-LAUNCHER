# Nova Launcher

Nova Launcher is an Android home-screen launcher focused on customizable platform-inspired designs and a unified setup experience.

## Current implementation

The first Android project skeleton is in place:

- Kotlin + Jetpack Compose.
- Android launcher entry point (HOME intent).
- First-run theme selection: platform collection, then visual style.
- A `+ Add` action on the first screen to import a local `.theme-nova` file.
- Basic import validation (file size, JSON syntax, format identifier, version, and theme name); the imported theme is saved as the selected theme.
- Saved design selection using Android app preferences.
- Installed-app discovery, search, and launch.
- Minimum Android version: Android 8.0 (API 26).
- Initial app version: 0.1.0-alpha01.

This is an early development build, not a release APK. The project has not yet been built or device-tested.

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

Local theme imports are currently JSON-based `.theme-nova` files. The first importer validates the file structure and stores the selected theme metadata; full visual token application, asset packaging, and deeper security validation are still planned. Virus scanning is a useful signal, not a guarantee that a file is safe.

## Planned companion tools

- **Nova Theme Store** — theme catalogue shared with the future Nova OS ecosystem.
- **Nova Creator** — future editor for creating themes, with a longer-term goal of authoring Nova OS apps and components.

## Android limitation

A regular third-party launcher can replace the home screen, but it cannot fully replace protected system UI such as the OEM notification shade/control center on every Android device. Nova Launcher will need a supported in-app/overlay approach for its own control panel, while respecting Android permissions and device restrictions.

## Build requirements

- Android Studio with JDK 17.
- Android Gradle Plugin 8.7.3.
- Kotlin 2.0.21.
- Android SDK Platform 35.

Open the repository in Android Studio and sync the Gradle project to build the debug APK.
