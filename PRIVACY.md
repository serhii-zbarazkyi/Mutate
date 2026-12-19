# Privacy Policy for Mutate

**Last updated:** December 2026

Mutate is a free, open-source Android application designed for local-first web page monitoring. Your privacy is a core design principle of the app.

> **In short:** Mutate runs entirely on your device with **no ads, no analytics, no telemetry, and no developer servers**. Your monitored pages, history, and settings stay local (with sensitive credentials encrypted via Android Keystore). Network requests go directly from your device only to the websites you track (including their favicons), while Telegram, Webhooks, and Wayback Machine archiving remain disabled unless you turn them on.

## 1. Telemetry and Developer Data Collection
- Mutate does **not** collect, store, or sell any telemetry or personal data to the developer or any analytics provider.
- Mutate contains **no** advertisements, **no** tracking SDKs, **no** usage analytics, and **no** crash-reporting libraries.

## 2. Local Processing and Storage
- All page fetching, content diffing, filtering, scheduling, and trigger evaluation are performed **locally on your device**.
- Monitored URLs, change snapshots, filters, schedules, settings, and credentials are stored **locally on your device** (using Room SQLite and Jetpack DataStore).
- Sensitive credentials (backup passwords, Telegram bot tokens, webhook URLs, proxy usernames/passwords, and custom HTTP headers) are encrypted at rest using **Android Keystore (AES-256-GCM)**.
- Automatic Android cloud backup and device-to-device data transfer are explicitly disabled (`android:allowBackup="false"`).
- Optional biometric lock and screen capture protection (`FLAG_SECURE`) further restrict access on your device.
- Automatic backups are **disabled by default**. Manual and automatic backups saved to `Documents/Mutate/` remain solely on your device and can be encrypted with **AES-256-GCM** using a password of your choice. If you choose to create an unencrypted backup without a password, sensitive credentials (proxy passwords, proxy usernames, and custom HTTP headers) are omitted from the file, while monitored URLs, filters, and saved page history remain readable in shared storage.

## 3. Direct Network Requests and Optional User-Configured Integrations
Because Mutate runs directly on your device without a proprietary backend server, certain network communications are initiated directly from your device to third-party endpoints:
- **Monitored Websites:** Requests are sent directly from your device (or through an HTTP/SOCKS5 proxy configured by you) to the URLs you choose to monitor.
- **Website Favicons:** To display site icons in your list, Mutate fetches favicons directly from the monitored website (using the icon URL declared in its HTML or `/favicon.ico`, without cookies). Icons are cached locally on your device. Local network favicon lookups respect the Android `ACCESS_LOCAL_NETWORK` permission, and direct favicon network fetches are skipped for sites configured with a proxy.
- **Telegram Alerts (Optional):** Only if you explicitly enable Telegram notifications and provide your own Bot Token and Chat ID, Mutate transmits the site name, monitored URL, and extracted change summary directly to `https://api.telegram.org`.
- **Webhooks (Optional):** Only if you explicitly enable and configure a Webhook URL, Mutate posts the site name, monitored URL, and extracted change summary directly to that endpoint.
- **Internet Archive / Wayback Machine (Optional):** Only if you explicitly enable auto-archiving for a site or tap an archive link, Mutate interacts with `https://web.archive.org`. Local network, credentialed, and tokenized URLs are automatically excluded from auto-archiving.

Please note that extracted change summaries sent through optional Telegram or Webhook integrations reflect whatever content you choose to monitor on third-party websites, which may include personal or sensitive information depending on the pages you track.

## 4. Permissions
- `INTERNET` / `ACCESS_NETWORK_STATE`: Required to check monitored websites and detect connectivity conditions (e.g., Wi-Fi-only checks).
- `POST_NOTIFICATIONS`: Used only to display local alerts when a tracked page changes or becomes unreachable.
- `ACCESS_LOCAL_NETWORK` *(Android 17+)*: Optional permission requested only if you choose to monitor or route through a local network address (such as `192.168.x.x` or `.local`).
- `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`: Optional permission used only if you choose to exempt Mutate from Android battery sleep restrictions so scheduled background checks run reliably.
- `USE_BIOMETRIC`: Optional permission used only to authenticate locally on your device when biometric app lock or credential protection is enabled. Biometric data is processed exclusively by the Android system and is never accessed or stored by Mutate.

## 5. Support & Contact
If you send an email or support message voluntarily, your message and any diagnostic details you choose to include are used solely to assist you.

- **Email:** mutate.app.support@gmail.com
- **Telegram:** [@mutate_app_support_bot](https://t.me/mutate_app_support_bot)
- **Source Code:** [github.com/serhii-zbarazkyi/Mutate](https://github.com/serhii-zbarazkyi/Mutate)