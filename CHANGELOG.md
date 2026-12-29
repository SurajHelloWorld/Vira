# Changelog

All notable changes to **Vira** are documented in this file.

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project uses [Semantic Versioning](https://semver.org/).

## [1.1.2] — 2026-12-29 *(Stable)*

Promotes `1.1.2-beta.1` to the stable channel.

### Highlights
- **Uninterrupted background scanning (`ScanForegroundService`):** On-demand `dataSync` foreground service keeps hashing, uploads, and VirusTotal analysis polling alive when switching apps or locking the screen, then stops automatically once idle, completed, errored, cancelled, or awaiting upload confirmation.
- **Live progress & upload-confirmation notifications:** Silent low-importance `Active scans` channel with stage, filename, real progress (throttled at 500 ms), partial engine count, tap-to-open-scan, and a **Cancel** action button. Sends a tap-to-review notification if a hash-first check returns `404` while backgrounded (still never auto-uploading).
- **Resilient background polling:** Removed the unconditional pause-until-foreground freeze before polls. Transient `NoInternet` errors retry with bounded backoff (up to 6 attempts: 4 s → 15 s) while the foreground service runs, falling back to wait-for-resume only if connectivity stays down or the OS blocked foreground promotion.
- **Android 14–16 compliant:** Declares `FOREGROUND_SERVICE` and `FOREGROUND_SERVICE_DATA_SYNC` with Android 15+ `onTimeout()` safety and `START_NOT_STICKY`.
- **In-place upgrade numbering:** `versionCode = 15` (`1.1.2`) upgrades cleanly over `1.1.2-beta.1` (`14`) and `1.1.1` (`13`).

## [1.1.2-beta.1] — 2026-12-29 *(Test Beta)*

### Added
- **Uninterrupted background scanning (`ScanForegroundService`):** Added a lightweight, on-demand `dataSync` foreground service that runs **only while a scan, upload, or analysis poll is active** and stops immediately when idle, completed, errored, cancelled, or awaiting upload confirmation.
  - Declares `FOREGROUND_SERVICE` and `FOREGROUND_SERVICE_DATA_SYNC` permissions (Android 14–16 compliant) with Android 15+ `onTimeout()` safety and `START_NOT_STICKY` lifecycle.
  - Displays a silent low-importance ongoing notification showing live stage, filename, real hashing/uploading progress (throttled at 500 ms), partial engine count, tap-to-open-scan, and a **Cancel** action button.
  - Sends a tap-to-review notification if a hash-first check returns no existing report while backgrounded so you can confirm or cancel upload.

### Fixed
- **Background scan pausing/stalling:** Removed the unconditional pause-until-foreground behavior during polling so VirusTotal analysis continues in the background even when switching apps or locking the screen. Transient `NoInternet` errors now retry cleanly with bounded backoff (up to 6 attempts: 4 s → 15 s) while the foreground service is active, falling back to wait-for-resume only if connectivity stays down or the OS blocked foreground promotion.

## [1.1.1] — 2026-12-27 *(Stable)*

Promotes `1.1.1-beta.1` to the stable channel.

### Highlights
- **New native `Vira-Stream` scanning animation:** Replaced the orbital ring scanner on `ScanScreen` with a pure Jetpack Compose `Canvas` implementation (`ViraStreamIndicator`) — 24 horizontal silk wave chords parting around 16 file/tech/security icons gliding right-to-left under a sweeping mint → pearl → indigo sheen. Zero WebView, zero embedded SVG bloat (~22 KB Kotlin source vs. 660 KB SVG), pre-parsed reusable paths, Light/Dark theme contrast adaptation, and full reduced-motion support.
- **Scrapped the experimental `1.2.0-beta.x` Liquid Glass (`Kyant0/Backdrop`) branch:** Cleanly restored the proven `v1.1.0` presentation layer, eliminating the circular lens/bevel artifact on the Results summary card and keeping Kotlin `2.1.20` and Compose BOM `2025.05.00` (clean R8 build, **3.6 MB** signed release APK).
- **In-place upgrade numbering:** `versionCode = 13` (`1.1.1`) upgrades cleanly over `1.1.1-beta.1` (`12`), `1.2.0-beta.4` (`11`), and `1.1.0` (`7`) without uninstalling.

## [1.1.1-beta.1] — 2026-12-27 *(Test Beta)*

### Reverted
- **Scrapped the `1.2.0-beta.1`–`beta.4` Liquid Glass (`Kyant0/Backdrop`) experiment:** Returned cleanly to the stable `v1.1.0` presentation layer, removing the extra backdrop dependency, experimental glass sliders/toggles, and the circular lens/bevel artifact on the Results summary card. Restored Kotlin `2.1.20` and Compose BOM `2025.05.00`.

### Changed
- **New native `Vira-Stream` scanning animation:** Replaced the orbital ring scanner on `ScanScreen` with a pure Jetpack Compose `Canvas` implementation of the custom `Vira-Stream` artwork — 24 horizontal silk wave chords parting around 16 file/tech/security icons gliding right-to-left under a sweeping mint → pearl → indigo sheen. Zero WebView, zero embedded SVG bloat (~22 KB source vs 660 KB SVG), pre-parsed reusable paths, Light/Dark theme contrast adaptation, and respects reduced-motion settings.
- **Version numbering:** Set `versionCode = 12` (`1.1.1-beta.1`) so Android installs it cleanly as an in-place upgrade over both `v1.2.0-beta.4` (`versionCode = 11`) and `v1.1.0` (`versionCode = 7`).

## [1.1.0] — 2026-12-27 *(Stable)*

Promotes all changes tested across `1.1.0-beta.1` through `1.1.0-beta.5` to the stable channel.

### Highlights
- **Liquid Glass UI (AGSL RuntimeShader, API 33+) with API 29–32 fallback:** Curved optical refraction, subtle convex magnification, neutral silver Fresnel edge highlights, localized touch distortion, elastic ripple, and spring press physics.
- **Seamless monochrome metallic silk background:** Exact integer time harmonics over a 38-second cycle with zero loop jump or jitter across Dark graphite, pure-black OLED, and porcelain Light themes.
- **Original Vira branding:** Transparent `vira_logo.png` integrated on Home, Scanning (orbital monochrome ring), Onboarding, and Settings → About. Brand mint/indigo colors live strictly on the logo mark.
- **Redesigned screens:** Capsule Liquid Glass `Select file` button, higher-contrast `Check hash` button, balanced `3 + 2` Results action grid with dark/OLED borders, segmented `Engines / Breakdown / Details` view, flat hairline scan history with middle-ellipsis filenames, and clean monochrome Settings.
- **Live-polled engine results:** Displays actual engines returned in each ~16s VirusTotal poll snapshot during uploads/rescans (`+X new` highlights, flagged first, expandable).
- **Rate-limit countdown & auto-hide:** Live 1-second ticker inside `RateLimiter` that stops at `0`, hides the banner cleanly, and refreshes on app resume.
- **Dynamic system bar icons:** Automatically switches status & navigation bar icons to dark in Light mode and light in Dark/OLED mode.
- **Reliable Android share-sheet ("Scan with Vira"):** `singleTask` launch mode, resilient `ShareIntentParser` (`EXTRA_STREAM` as Uri/ArrayList/String, `ClipData`, `intent.data`), single-pass stream hashing, untrusted `SIZE = 0` handling, safe `Intent` extra reads, and race-free navigation.
- **Background network resilience:** Polling pauses cleanly when the OS throttles background networking (App Freezer / Doze) and resumes automatically on return to foreground; single stale-socket retry for idempotent `GET` requests; relaxed transient `NET_CAPABILITY_VALIDATED` check.

## [1.1.0-beta.5] — 2026-12-27

### Fixed
- **Share-sheet handling for Chrome Downloads, ZArchiver, and virtual/single-use URIs:**
  - `FileMetadataReader` no longer pre-opens and closes the shared stream via `openAssetFileDescriptor()` before hashing; `ScanManager` now opens `openInputStream()` **once** in a single pass and computes actual byte size from the stream itself.
  - Stopped trusting providers that report `SIZE = 0` before reading the stream — `ZeroByteFile` is now only raised if the stream actually yields `0` bytes, and upload size limits use `resolvedSize`.
  - Wrapped `Intent` extra reads/writes in `MainActivity.handleIncomingIntent()` with `runCatching` and added an in-memory handled fingerprint set so unknown Parcelable extras from third-party apps (e.g. ZArchiver / Chrome) never trigger `BadParcelableException`.
  - Caught `IllegalArgumentException` from misbehaving `ContentProvider`s during stream opening cleanly.

### Changed
- **Home screen "Check hash" button contrast:** Upgraded from faint muted text to a refined secondary button with lifted translucent fill (`8%` dark / `9%` OLED / `88%` light), crisp `0.75dp` hairline border, primary text/icon color, and trailing arrow indicator.

## [1.1.0-beta.4] — 2026-12-27

### Fixed
- **Background network loss during analysis polling:** Android/OxygenOS background network throttling (App Freezer / Doze) could cause a single `GET /analyses/{id}` poll to fail with `NoInternet` after switching away for ~15 seconds and abort the scan.
  - `ScanManager` now pauses polling cleanly while backgrounded upon a `NoInternet` error and automatically resumes as soon as Vira returns to the foreground (`ViraApp.isForeground`).
  - Allows up to 4 consecutive transient reconnect attempts while in the foreground before showing an offline error.
  - Added `resumeIfPausedByNetwork()` called on `MainActivity.onStart()` so paused analyses recover automatically on app switch. (File uploads are never auto-retried.)
- **Stale pooled sockets:** Explicitly enabled `retryOnConnectionFailure(true)` on OkHttp and added one silent retry for safe idempotent `GET` requests that fail with `IOException`.
- **Transient unvalidated network checks:** Relaxed `NetworkMonitor.isConnected()` so momentary drops of `NET_CAPABILITY_VALIDATED` during app/network handoffs or VPNs do not falsely report offline.

### Added
- Added this `CHANGELOG.md` and linked it from `README.md`.

## [1.1.0-beta.3] — 2026-12-27

### Fixed
- **Android share-sheet ("Scan with Vira") handling:**
  - `ShareIntentParser` now extracts `content://` and `file://` URIs from `EXTRA_STREAM` (`Uri`, `ArrayList<Uri>`, or `String`), `ClipData`, and `intent.data`, even when senders mismatch `ACTION_SEND` vs `ACTION_SEND_MULTIPLE`.
  - `FileMetadataReader` makes `OpenableColumns` queries best-effort and falls back directly to `openInputStream()` if `openAssetFileDescriptor()` returns `null` or throws (common with OxygenOS / third-party FileProviders, Telegram, and Chrome).
  - Switched `MainActivity` `launchMode` from `singleTop` to `singleTask` to avoid duplicate instances stacked inside sender apps.
  - Replaced `intent.action = Intent.ACTION_MAIN` mutation with an explicit `EXTRA_SHARE_INTENT_HANDLED` deduplication flag.
  - Replaced pending route string with monotonic `RouteRequest(route, id)`, guarded `LaunchedEffect` until `currentRoute != null`, and included `currentRoute` in the `COMPLETED → RESULTS` transition effect so fast cached hits never stall on `ScanScreen`.

## [1.1.0-beta.2] — 2026-12-27

### Changed
- **Results screen action buttons:** Replaced the jagged 3-row `FlowRow` with a balanced full-width 2-row grid (`Copy hash` · `Copy link` · `Open VT` / `Reanalyse` · `Scan another`), eliminating wasted space.
- **Dark & OLED button contrast:** Added a lifted translucent fill (`8.5%` dark / `9.5%` OLED white, `88%` light) and a crisp `0.75dp` hairline border on action buttons.
- Removed unused `FlowRow` imports in `ResultsScreen.kt`.

## [1.1.0-beta.1] — 2026-12-27

### Added
- **Liquid Glass UI (AGSL RuntimeShader, API 33+) with API 29–32 fallback:** Analytical rounded-box SDF normals, curved rim refraction, subtle convex magnification, neutral silver Fresnel specular highlights, localized touch distortion, elastic ripple, and spring press physics (`ui/glass/`).
- **Seamless metallic silk background:** Exact integer time harmonics over a 38-second cycle (zero loop seam or jitter) in an understated dark graphite, brushed titanium, and smoked silver palette (plus porcelain Light and pure-black OLED themes).
- **Original Vira branding:** Integrated transparent `vira_logo.png` across Home, Scanning (orbital monochrome progress ring), Onboarding, and Settings → About.
- **Live-polled partial engine results:** During uploads and rescans, `ScanScreen` displays actual engines returned in each ~16s VirusTotal poll snapshot (newly arrived engines marked with a dot and `+X new`, flagged first, expandable list).
- **Segmented Results view:** `Engines / Breakdown / Details` switcher, `LiquidGlassSearchBar`, flat hairline history rows with middle-ellipsis filenames, and smooth navigation transitions respecting reduced motion.

### Fixed
- **Rate-limit banner countdown & auto-hide:** Added a lightweight 1-second ticker inside `RateLimiter` (stops automatically at `0`), foreground refresh on `MainActivity.onStart()`, and a unit test for `refreshState()`.
- **Light theme status bar icons:** `ViraTheme` now dynamically toggles `isAppearanceLightStatusBars` and `isAppearanceLightNavigationBars` to match Light vs Dark/OLED theme.

## [1.0.0] — 2026-12-26

### Added
- Initial native Android VirusTotal API v3 client using Kotlin, Jetpack Compose, Material 3, OkHttp, Kotlinx Serialization, Room, DataStore, and Android Keystore (AES-256-GCM) credential encryption.
- Android share-sheet integration (`ACTION_SEND`, `ACTION_SEND_MULTIPLE`), SAF multi-file picker, and MD5/SHA-1/SHA-256 hash lookup.
- Intelligent hash-first scanning via 64 KB buffered streaming SHA-256 off the main thread, explicit upload confirmation on HTTP 404, standard (`POST /files`) and large-file (`GET /files/upload_url`, up to 650 MB) uploads, and analysis polling.
- Centralized rate limiter (4 requests/min, 500 requests/day) with `Retry-After` handling and request deduplication.
- Local Room scan history with offline cached reports, search, flagged filter, sorting, auto-delete policy, and privacy settings.
- Unit tests (`HashUtilsTest`, `VirusTotalMapperTest`, `RateLimiterTest`, `VirusTotalApiClientTest`), `README.md`, `PRIVACY.md`, `TERMS.md`, MIT `LICENSE`, and GitHub Actions CI workflow.
- Custom adaptive & monochrome launcher icon and signed R8-minified release APK.
