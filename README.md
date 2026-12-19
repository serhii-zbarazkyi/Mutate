# Mutate

<p align="center">
  <img src="fastlane/metadata/android/en-US/images/icon.png" width="96" alt="Mutate app icon" />
</p>

<h1 align="center">Mutate</h1>

<p align="center">
  <strong>Free, open-source, privacy-first website change, price drop, and stock tracker for Android.</strong>
</p>

<p align="center">
  <a href="https://github.com/serhii-zbarazkyi/Mutate/releases">Releases</a> •
  <a href="PRIVACY.md">Privacy Policy</a> •
  <a href="CONTRIBUTING.md">Contributing</a>
</p>

**Mutate** runs directly on your device without subscriptions, ads, tracking, or proprietary developer servers.

## Screenshots

<p align="center">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/01.png" width="215" alt="Sites overview" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/02.png" width="215" alt="Visual selector picker" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/03.png" width="215" alt="Page diff inspector" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/04.png" width="215" alt="Price history chart" />
</p>

<p align="center">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/05.png" width="215" alt="Site filters and conditions" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/06.png" width="215" alt="OLED theme check statistics" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/07.png" width="215" alt="Home screen widget" />
</p>

## Features

- **Flexible Monitoring Modes**
  - Track full pages, specific CSS selectors, or ignore noisy blocks/phrases.
  - Extract exact values using Regular Expressions (Regex).
  - Interactive **Visual Selector Picker** directly inside an embedded browser (with Select & Browse modes).
  - **Browser Mode (JS Rendering)** fallback for dynamic SPAs and bot-protected pages.
- **Smart Triggers (Single or Combined)**
  - Text changes (with configurable word-count sensitivity), title changes, site recovery (`Page available`).
  - **Price & Stock:** price drops, increases, any price change, interactive sparkline price history chart, and multi-language stock status detection.
  - **Keywords & Numbers:** keyword appeared/disappeared, numeric thresholds (`<`, `>`, increased).
  - **Lists & Files:** list item count changes and new downloadable files/firmware.
- **Power-Aware Scheduling**
  - Configurable intervals (15 min to custom), **Smart Check** (adaptive polling for idle sites), **Custom Schedules** (specific days and hours), and **Sleep Mode** (quiet hours).
  - Wi-Fi-only and battery-not-low constraints via WorkManager.
- **Networking & Integrations**
  - Bandwidth-saving `ETag` / `Last-Modified` (`HTTP 304`) caching.
  - Per-site Desktop User-Agent, custom HTTP headers/cookies, and HTTP/SOCKS5 proxy support.
  - Local notifications, **Telegram Bot** alerts, **Webhooks** (Discord/Slack/custom), **Wayback Machine** auto-archiving, and CSV export.
- **Security & Backups**
  - Biometric / device PIN lock with `FLAG_SECURE` screen protection.
  - Sensitive local secrets encrypted via **Android Keystore (AES-256-GCM)**.
  - Streaming manual and automatic JSON backups to `Documents/Mutate/` with optional **AES-256-GCM** password encryption.
- **Modern Adaptive UI**
  - Built with **Jetpack Compose** & **Material 3 Expressive** (dynamic colors, Light/Dark/OLED themes, two-pane layout for tablets/foldables, Glance home screen widget).

## Tech Stack

- **Language:** Kotlin 2.5
- **UI:** Jetpack Compose, Material 3 Expressive (`1.5.0`), Material 3 Adaptive, Jetpack Glance (`1.2.0`)
- **Persistence:** Room (`2.8.5`) with isolated content table & full migrations, Jetpack DataStore
- **Background & Network:** WorkManager, OkHttp, Jsoup, AndroidX WebKit
- **Minimum SDK:** Android 8.0 (API 26) | **Target SDK:** Android 17 (API 37)

## Building from Source

1. Clone the repository:
   ```bash
   git clone https://github.com/serhii-zbarazkyi/Mutate.git
   cd Mutate
   ```
2. Ensure JDK 21 is installed (configured via Gradle toolchain).
3. Run unit tests and build a debug APK:
   ```bash
   ./gradlew testDebugUnitTest lintDebug assembleDebug
   ```
   Or open the `Mutate/` folder in Android Studio and run the `app` configuration.

## Privacy

Mutate runs directly on your device with zero analytics, tracking, or proprietary backend servers (optional user-configured integrations and direct favicon loading are documented in [PRIVACY.md](PRIVACY.md)). See [PRIVACY.md](PRIVACY.md) for full details.

## Support

- **Email:** mutate.app.support@gmail.com
- **Telegram:** [@mutate_app_support_bot](https://t.me/mutate_app_support_bot)
- **Issues:** [GitHub Issues](https://github.com/serhii-zbarazkyi/Mutate/issues)

## Disclaimer

- **User responsibility:** Mutate is a local client tool that only checks URLs configured by the user. You are solely responsible for ensuring your monitoring frequency, custom headers, and proxy usage comply with applicable laws and the Terms of Service of the websites you monitor.
- **Best-effort monitoring:** Background checks depend on network availability, target site structure, anti-bot protections, and Android OS battery/scheduling constraints. Timely delivery or 100% accuracy of alerts cannot be guaranteed — do not rely on Mutate for life-safety, emergency, or mission-critical monitoring.
- **No affiliation:** Mutate is an independent open-source project and is not affiliated with or endorsed by Telegram, Discord, the Internet Archive (Wayback Machine), or any monitored websites.
- **As-is software:** This software is provided as is, without warranty of any kind, as stated in the GPL-3.0 license.

## License

Mutate is free software licensed under the **GNU General Public License v3.0 (GPL-3.0)**. See [LICENSE](LICENSE) for full details.
