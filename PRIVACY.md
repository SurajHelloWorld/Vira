# Privacy Policy — Vira

Vira is designed around privacy and minimal data exposure.

## Data Collection

Vira **does not** collect, sell, or transmit analytics, crash reports, usage telemetry, advertising identifiers, or personal information to any developer-controlled server. There are no ads, trackers, or third-party SDKs.

## VirusTotal API Communication

Vira communicates directly from your device to the official VirusTotal API (`https://www.virustotal.com/api/v3/`) over HTTPS using the API key you provide.

- **Hash lookups:** When you scan a file or check a hash, Vira calculates the file's SHA-256 hash locally on your device and sends only that hash to VirusTotal. Hash lookups disclose the file hash to VirusTotal.
- **File uploads:** Files are **never** uploaded automatically. If VirusTotal has no existing report, Vira displays the file name, size, and a warning before asking for explicit confirmation. Uploading sends the file to VirusTotal, where submitted samples may be shared with security partners and researchers per VirusTotal's terms and privacy policy.
- **Hash-only mode:** You can enable **Settings → Scanning → Hash lookup only** to completely prevent file uploads.

## Local Storage & Security

- Your VirusTotal API key is encrypted on-device using the **Android Keystore (AES-256-GCM)** and excluded from Android cloud backups and device transfers.
- Scan history stores only report metadata and cached VirusTotal JSON responses locally in a private Room database. Copies of scanned files are never stored permanently.
- You can disable history, configure automatic deletion, or clear all cached history and temporary files at any time in **Settings → Privacy**.

## Permissions

Vira requests only minimal permissions:

- `INTERNET` — Communicate with VirusTotal API v3 over HTTPS.
- `ACCESS_NETWORK_STATE` — Detect offline state and enforce optional Wi-Fi-only uploads.
- `POST_NOTIFICATIONS` (optional, Android 13+) — Notify you when a background analysis completes.

Vira does not request broad storage access, location, contacts, accessibility services, or call logs.
