# Vira — Native Android VirusTotal Client

Vira is a lightweight, privacy-first, native Android frontend for the **VirusTotal API v3**, built with Kotlin, Jetpack Compose, and Material 3.

> **Disclaimer:** Vira is an independent third-party client and is not affiliated with, endorsed by, or an official product of VirusTotal.

## Key Features

- **Android share-sheet integration** (`ACTION_SEND` & `ACTION_SEND_MULTIPLE`): Share files from file managers, browsers, Telegram, WhatsApp, email, or download managers directly to **Scan with Vira**.
- **Hash-first scanning**: Files are hashed locally via buffered streaming SHA-256 off the main thread. Existing reports are returned immediately without uploading your file.
- **Explicit upload consent**: Only a genuine HTTP 404 prompts you to upload — never authentication, network, rate-limit, or server errors. Files are never uploaded automatically.
- **Large-file upload support**: Uses `POST /files` for files up to 32 MB and `GET /files/upload_url` for files up to 650 MB, with streaming progress and cancellation.
- **Hash lookup**: Paste MD5, SHA-1, or SHA-256 hashes directly with automatic format detection and validation.
- **Centralized rate limiter**: Shares VirusTotal Public API limits (4 requests/min, 500 requests/day) across all endpoints with `Retry-After` handling, HTTP 429 cooldowns, countdown display, and request deduplication.
- **Rich native results screen**: Animated circular detection ratio, clear denominator definition, 8-category breakdown, searchable/filterable antivirus engine list, copyable hashes, digital signature info, APK metadata, and share/reanalyse actions.
- **Local scan history**: Cached offline reports stored via Room with search, flagged filtering, sorting, auto-delete policy, and a toggle to disable history entirely.
- **Security by default**: API key encrypted with Android Keystore (AES-256-GCM), HTTPS exclusively, backups excluded, zero ads/analytics/trackers/Firebase, minimal permissions.
- **Material 3 UI**: Edge-to-edge layout, dark/light/pure-black OLED themes, optional Material You dynamic colors, predictive back support, and native splash screen.

## Project Structure

```text
app/src/main/java/dev/vira/app/
  ViraApp.kt                  # Lightweight manual DI container
  MainActivity.kt             # Edge-to-edge entry point, share intents, NavHost
  data/
    api/                      # OkHttp client, DTOs, mapper, centralized RateLimiter
    database/                 # Room entity, DAO, ViraDatabase
    preferences/              # DataStore Preferences
    repository/               # ScanRepository (cache freshness + history)
    security/                 # Android Keystore AES-256-GCM ApiKeyStore
  domain/
    model/                    # Immutable domain models & AppError
    usecase/                  # Application-scoped ScanManager
  service/                    # On-demand dataSync foreground service for background scans
  ui/
    components/               # ViraLogoMark, Vira-Stream scan animation, file rows, rate-limit banner
    glass/                    # AGSL metallic silk shader & Liquid Glass components
    history/                  # Local scan history screen
    home/                     # Home screen, capsule Select file & Check Hash sheet
    onboarding/               # First-launch API key onboarding
    results/                  # Detailed report with segmented Engines/Breakdown/Details
    scan/                     # Active scanning, live-polled engines & upload confirmation
    settings/                 # Theme, privacy, scanning, API, About settings
    theme/                    # Dark graphite, OLED, Light porcelain & motion tokens
  utils/                      # HashUtils, FileMetadataReader, ShareIntentParser, NetworkMonitor, FormatUtils
```

## API Key Setup

1. Create a free account at [virustotal.com](https://www.virustotal.com/).
2. Open your profile → **API key** (`https://www.virustotal.com/gui/my-apikey`).
3. Launch Vira and paste your 64-character hexadecimal key during onboarding (or later in **Settings → API → VirusTotal API key**).

Your API key is encrypted on-device with the Android Keystore and is never logged, hardcoded, or backed up.

## Building from Source

### Requirements

- Android Studio (latest stable) or command-line Android SDK with **API 36**
- JDK 17 or JDK 21

### Commands

```bash
# Run unit tests
./gradlew testDebugUnitTest

# Build debug APK
./gradlew assembleDebug

# Build minified release APK (unsigned unless signing env vars are set)
./gradlew assembleRelease

# Run Android lint
./gradlew lintDebug
```

### Optional Release Signing

Set these environment variables (or properties in an untracked `gradle.properties`) before running `./gradlew assembleRelease`:

- `VIRA_KEYSTORE_PATH`
- `VIRA_KEYSTORE_PASSWORD`
- `VIRA_KEY_ALIAS`
- `VIRA_KEY_PASSWORD`

Never commit keystores or API credentials to Git.

## License & Legal

Licensed under the [MIT License](LICENSE). See [Changelog](CHANGELOG.md), [Terms and Conditions](TERMS.md), and [Privacy Policy](PRIVACY.md).
