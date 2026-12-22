# NJ Sky AI

A free-first Android AI assistant MVP built with Kotlin and Jetpack Compose.

## Current release: 0.1.0
- Native Android chat interface.
- Configurable OpenAI-compatible chat completions endpoint, model ID, and API key.
- API key is session-only and is not persisted.
- No bundled paid provider or automatic paid fallback.
- Dark, glass-inspired interface.

## Important scope note
This first build is a chat foundation, **not yet a computer-use agent**. Accessibility interaction, screen capture, browser automation, task planning, and background execution are planned for later releases and are not claimed as implemented.

## Build
Use Android Studio or GitHub Actions. The workflow builds a debug APK and uploads it as an artifact.

Requirements: JDK 17, Android SDK 35, Gradle 8.9+.

## Configure AI
Open Settings and enter:
1. An OpenAI-compatible chat completions endpoint.
2. A model ID supported by that provider.
3. Your provider API key.

Check the provider's current pricing and free-tier limits before use. The app does not provide API credits.

## Privacy
The API key is held in memory only and is cleared when the app process ends. Chat messages are sent to the provider configured by the user. Do not send sensitive information to providers you do not trust.

## License
MIT

## Continuous integration
Pushes to `main` run the Android debug APK workflow. Download the APK from the workflow run's Artifacts section after a successful build.
