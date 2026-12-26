# Privacy Policy — Vira

**Last updated:** December 26, 2026

**Vira** is an independent, open-source Android client for the VirusTotal API v3 built around privacy and minimal data exposure. This policy explains what data Vira accesses, how it is stored, and what leaves your device.

---

## 1. No Developer Data Collection

Vira **does not** collect, store, sell, rent, or transmit any personal information, analytics, crash reports, diagnostics, advertising IDs, or usage telemetry to any developer-controlled server.

- No user account required for Vira.
- No advertisements.
- No analytics or tracking SDKs.
- No Firebase or third-party backend servers.

---

## 2. Communication with VirusTotal

All network traffic goes directly from your device over **HTTPS** to the official VirusTotal API (`https://www.virustotal.com/api/v3/`), using the API key you provide.

- **API key:** Sent only in the `x-apikey` header to `virustotal.com` (and verified `https://` `*.virustotal.com` upload URLs for files larger than 32 MB).
- **Hash lookups:** When you select or share a file, Vira computes its **SHA-256 hash locally on your device** and sends only that hash to VirusTotal. Note that hash lookups disclose the file hash to VirusTotal.
- **Manual hash checks:** When you paste an MD5, SHA-1, or SHA-256 hash, only that hash is sent to VirusTotal.
- **File uploads:** Vira **never** uploads a file automatically. Only after VirusTotal returns a genuine HTTP 404 (no existing report) does Vira ask for your explicit confirmation with a privacy warning. If you choose **Upload**, the file is transmitted directly to VirusTotal and may be shared with security partners and researchers under VirusTotal's own privacy policy and terms.
- **Hash-only mode:** Enable **Settings → Scanning → Hash lookup only** to block all file uploads completely.
- **Rescans:** Tapping **Reanalyse** asks VirusTotal to rescan a file already on their servers by hash (no file is re-uploaded).

For how VirusTotal handles submitted data, review VirusTotal's own Privacy Policy at [virustotal.com](https://docs.virustotal.com/).

---

## 3. Clipboard Access

Vira **never** monitors your clipboard in the background. It reads clipboard contents only when you explicitly tap a **Paste** button (such as when entering your API key or a file hash).

---

## 4. Local Storage & Security

- **API key storage:** Encrypted on-device using the **Android Keystore (AES-256-GCM)**. Only ciphertext and the GCM initialization vector (IV) are stored in app-private preferences. The key is never logged or hardcoded.
- **Scan history:** Stores only file names, sizes, hashes, detection statistics, timestamps, and cached VirusTotal JSON report responses in an app-private **Room** database. Copies of scanned files are **never** saved permanently.
- **No cloud backups:** Android cloud backup and device-to-device transfer are explicitly disabled (`allowBackup="false"`, `data_extraction_rules.xml`, and `backup_rules.xml`) so your encrypted key and scan history are not copied off-device.
- **Preferences & API usage counter:** Theme, scanning options, and a local daily request counter (used only to help respect VirusTotal's 500/day rate limit) are stored locally via **DataStore**.
- **Note on local database encryption:** Cached scan reports in Room are protected by Android's app sandbox on standard devices, but are not separately encrypted with SQLCipher. If you do not want scan history stored locally, you can turn it off in **Settings → Privacy**.

---

## 5. Your Controls & Data Deletion

You stay in control of all local data inside **Settings → Privacy**:

- **Disable scan history** entirely.
- **Auto-delete history** after 7, 30, or 90 days.
- **Clear scan history** immediately.
- **Clear temporary files** in Vira's cache directory.
- **Remove your API key** at any time in **Settings → API**.
- Uninstalling Vira deletes all locally stored data, preferences, and encrypted credentials from your device.

---

## 6. Android Permissions

Vira requests only minimal permissions:

| Permission | Purpose |
|---|---|
| `INTERNET` | Communicate directly with the VirusTotal API v3 over HTTPS. |
| `ACCESS_NETWORK_STATE` | Detect offline status and enforce optional Wi-Fi-only uploads. |
| `POST_NOTIFICATIONS` *(optional, Android 13+)* | Notify you when a background analysis finishes. |

Vira uses Android's native **Storage Access Framework** and share-sheet intents with temporary read-only URI grants. It **does not** request broad storage access (`MANAGE_EXTERNAL_STORAGE`), location, contacts, camera, microphone, call logs, or accessibility permissions.

---

## 7. Children's Privacy

Vira does not knowingly collect personal information from anyone, including children.

---

## 8. Changes to This Policy

This Privacy Policy may be updated as the App evolves. Updates will be posted in this repository with a revised "Last updated" date.

---

## 9. Contact

If you have questions about this Privacy Policy, please open an issue in the GitHub repository:  
https://github.com/SurajHelloWorld/Vira/issues

---

*See also: [Terms and Conditions](TERMS.md) · [MIT License](LICENSE)*
