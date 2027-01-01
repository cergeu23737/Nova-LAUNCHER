# Nova Launcher

Nova Launcher is an Android home-screen launcher project focused on customizable platform-inspired designs and a unified setup experience.

## Project vision

- Replace the Android home screen with a customizable Nova workspace.
- Provide a first-run design selection flow.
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

Local theme imports must also be validated before installation. Virus scanning is a useful signal, not a guarantee that a file is safe.

## Planned companion tools

- **Nova Theme Store** — theme catalogue shared with the future Nova OS ecosystem.
- **Nova Creator** — future editor for creating themes, with a longer-term goal of authoring Nova OS apps and components.

## Development status

**Early planning / repository bootstrap.** No Android application implementation has been added yet. Platform, language, minimum Android version, theme package specification, and UI architecture are still to be decided.

## Important Android limitation

A regular third-party launcher can replace the home screen, but it cannot fully replace protected system UI such as the OEM notification shade/control center on every Android device. Nova Launcher will need a supported in-app/overlay approach for its own control panel, while respecting Android permissions and device restrictions.
