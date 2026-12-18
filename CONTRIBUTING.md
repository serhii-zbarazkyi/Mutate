# Contributing to Mutate

Thank you for your interest in contributing to **Mutate**! Contributions — bug fixes, new features, tests, documentation improvements, and translations — are very welcome.

## Development Setup

1. Fork and clone the repository:
   ```bash
   git clone https://github.com/serhii-zbarazkyi/Mutate.git
   cd Mutate
   ```
2. Make sure **JDK 21** is installed (used by the Gradle JVM toolchain).
3. Open the project in Android Studio or build from the command line using `./gradlew`.

## Running Checks Locally

Before opening a Pull Request, please run the same checks as CI:

```bash
./gradlew testDebugUnitTest lintDebug assembleDebug assembleRelease
```

If you have an Android emulator or device connected and touch database, UI, backup, or network integration code, also run instrumented tests:

```bash
./gradlew connectedDebugAndroidTest
```

## Pull Request Guidelines

- Keep Pull Requests focused on a single fix or feature.
- Follow the official Kotlin code style (`kotlin.code.style=official`) and existing Compose / Material 3 conventions.
- Add or update unit tests (and instrumented tests when applicable) for logic changes.
- Keep user-facing strings localized via `strings.xml` rather than hardcoding text in UI code.
- Never commit `local.properties`, keystores, backups, or personal credentials.
- Make sure your changes align with Mutate's Privacy Policy: no analytics, ads, tracking SDKs, or third-party telemetry servers.

## Translations

Mutate currently supports the languages listed in `app/src/main/res/xml/locales_config.xml`.

- `app/src/main/res/values/strings.xml` (English) is the source of truth.
- To improve an existing translation, edit the corresponding `app/src/main/res/values-<lang>/strings.xml` file.
- To add a new language, create `app/src/main/res/values-<lang>/strings.xml`, register it in `locales_config.xml`, and add it to the language picker in `SettingsScreenContent.kt` and `OnboardingScreen.kt` (plus `LanguageHelper.SUPPORTED_LANGUAGES`).
- Run `./gradlew lintDebug` to verify there are no missing format specifiers or extra/broken translations.
