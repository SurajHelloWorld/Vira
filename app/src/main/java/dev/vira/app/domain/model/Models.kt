package dev.vira.app.domain.model

import kotlinx.serialization.Serializable

enum class HashType(val displayName: String, val length: Int) {
    SHA256("SHA-256", 64),
    SHA1("SHA-1", 40),
    MD5("MD5", 32)
}

@Serializable
enum class DetectionCategory {
    MALICIOUS,
    SUSPICIOUS,
    HARMLESS,
    UNDETECTED,
    TIMEOUT,
    CONFIRMED_TIMEOUT,
    FAILURE,
    TYPE_UNSUPPORTED,
    UNKNOWN
}

enum class ScanVerdict {
    CLEAN,
    SUSPICIOUS,
    MALICIOUS,
    INCOMPLETE,
    NOT_FOUND
}

@Serializable
data class DetectionStats(
    val malicious: Int = 0,
    val suspicious: Int = 0,
    val harmless: Int = 0,
    val undetected: Int = 0,
    val timeout: Int = 0,
    val confirmedTimeout: Int = 0,
    val failure: Int = 0,
    val typeUnsupported: Int = 0
) {
    /**
     * Denominator used for the detection ratio: engines that actually returned
     * a verdict (malicious, suspicious, harmless, or undetected).
     * Timeouts, failures, and unsupported engines are tracked separately.
     */
    val reportingEnginesCount: Int
        get() = malicious + suspicious + harmless + undetected

    val flaggedCount: Int
        get() = malicious + suspicious

    val nonReportingCount: Int
        get() = timeout + confirmedTimeout + failure + typeUnsupported

    val totalEnginesCount: Int
        get() = reportingEnginesCount + nonReportingCount

    val hasIncompleteResults: Boolean
        get() = reportingEnginesCount == 0 && nonReportingCount > 0 || (reportingEnginesCount == 0 && nonReportingCount == 0)

    val verdict: ScanVerdict
        get() = when {
            malicious > 0 -> ScanVerdict.MALICIOUS
            suspicious > 0 -> ScanVerdict.SUSPICIOUS
            reportingEnginesCount == 0 -> ScanVerdict.INCOMPLETE
            else -> ScanVerdict.CLEAN
        }

    val ratioText: String
        get() = "$flaggedCount / $reportingEnginesCount"
}

@Serializable
data class EngineResult(
    val vendor: String,
    val category: DetectionCategory,
    val result: String? = null,
    val method: String? = null,
    val engineVersion: String? = null,
    val engineUpdate: String? = null
) {
    val sortPriority: Int
        get() = when (category) {
            DetectionCategory.MALICIOUS -> 0
            DetectionCategory.SUSPICIOUS -> 1
            DetectionCategory.UNDETECTED -> 2
            DetectionCategory.HARMLESS -> 3
            DetectionCategory.TIMEOUT,
            DetectionCategory.CONFIRMED_TIMEOUT -> 4
            DetectionCategory.FAILURE -> 5
            DetectionCategory.TYPE_UNSUPPORTED -> 6
            DetectionCategory.UNKNOWN -> 7
        }
}

@Serializable
data class ApkMetadata(
    val packageName: String? = null,
    val versionName: String? = null,
    val versionCode: String? = null,
    val minSdk: String? = null,
    val mainActivity: String? = null
)

@Serializable
data class SignatureInfo(
    val product: String? = null,
    val description: String? = null,
    val copyright: String? = null,
    val signers: String? = null,
    val verified: String? = null,
    val validFrom: String? = null,
    val validTo: String? = null
)

@Serializable
data class FileReport(
    val id: String,
    val sha256: String,
    val sha1: String? = null,
    val md5: String? = null,
    val fileName: String,
    val fileSizeBytes: Long? = null,
    val fileType: String? = null,
    val mimeType: String? = null,
    val firstSubmissionEpochSec: Long? = null,
    val lastAnalysisEpochSec: Long? = null,
    val lastSubmissionEpochSec: Long? = null,
    val timesSubmitted: Int? = null,
    val reputation: Int? = null,
    val popularThreatLabel: String? = null,
    val stats: DetectionStats,
    val engineResults: List<EngineResult>,
    val signatureInfo: SignatureInfo? = null,
    val apkMetadata: ApkMetadata? = null,
    val cachedAtEpochMs: Long = System.currentTimeMillis(),
    val isPartial: Boolean = false
) {
    val reportUrl: String
        get() = "https://www.virustotal.com/gui/file/$sha256"
}

enum class AnalysisStatus {
    QUEUED,
    IN_PROGRESS,
    COMPLETED,
    UNKNOWN
}

data class AnalysisResult(
    val analysisId: String,
    val status: AnalysisStatus,
    val stats: DetectionStats,
    val engineResults: List<EngineResult>,
    val dateEpochSec: Long? = null
)

enum class ScanStage {
    IDLE,
    READING_FILE,
    CALCULATING_HASH,
    CHECKING_REPORT,
    AWAITING_UPLOAD_CONFIRMATION,
    UPLOADING,
    QUEUED,
    ANALYSING,
    RETRIEVING_RESULTS,
    COMPLETED,
    ERROR
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

enum class AutoDeleteHistory {
    NEVER,
    SEVEN_DAYS,
    THIRTY_DAYS,
    NINETY_DAYS
}

enum class CacheFreshness(val maxAgeMs: Long, val label: String) {
    ONE_HOUR(60L * 60L * 1000L, "1 hour"),
    ONE_DAY(24L * 60L * 60L * 1000L, "24 hours"),
    SEVEN_DAYS(7L * 24L * 60L * 60L * 1000L, "7 days"),
    ALWAYS_REFRESH(0L, "Always check online")
}

data class RateLimitState(
    val requestsInLastMinute: Int = 0,
    val requestsToday: Int = 0,
    val maxPerMinute: Int = 4,
    val maxPerDay: Int = 500,
    val retryAfterSeconds: Int = 0
) {
    val isRateLimited: Boolean
        get() = retryAfterSeconds > 0
}

sealed interface AppError {
    val title: String
    val message: String
    val canRetry: Boolean
    val openSettings: Boolean

    data object MissingApiKey : AppError {
        override val title = "API key required"
        override val message = "Add your VirusTotal API key in Settings before checking files or hashes."
        override val canRetry = false
        override val openSettings = true
    }

    data object InvalidApiKey : AppError {
        override val title = "Invalid API key"
        override val message = "VirusTotal rejected your API key. It may be incorrect, expired, or revoked."
        override val canRetry = false
        override val openSettings = true
    }

    data object Forbidden : AppError {
        override val title = "Access denied"
        override val message = "Your API key does not have permission for this VirusTotal feature."
        override val canRetry = false
        override val openSettings = true
    }

    data object NoInternet : AppError {
        override val title = "No internet connection"
        override val message = "Connect to Wi-Fi or mobile data and try again."
        override val canRetry = true
        override val openSettings = false
    }

    data object Timeout : AppError {
        override val title = "Request timed out"
        override val message = "VirusTotal took too long to respond. Your connection may be slow."
        override val canRetry = true
        override val openSettings = false
    }

    data class RateLimited(val waitSeconds: Int) : AppError {
        override val title = "Rate limit reached"
        override val message = if (waitSeconds > 0) {
            "VirusTotal public API allows 4 requests per minute. Please wait ${waitSeconds}s before trying again."
        } else {
            "VirusTotal public API rate limit reached. Please wait a moment and try again."
        }
        override val canRetry = true
        override val openSettings = false
    }

    data object QuotaExhausted : AppError {
        override val title = "Daily quota exhausted"
        override val message = "You have reached the VirusTotal public API daily request limit (500/day). Try again tomorrow."
        override val canRetry = false
        override val openSettings = false
    }

    data class ServerError(val code: Int) : AppError {
        override val title = "VirusTotal unavailable"
        override val message = "VirusTotal returned a temporary server error (HTTP $code). Please try again shortly."
        override val canRetry = true
        override val openSettings = false
    }

    data object MalformedResponse : AppError {
        override val title = "Unexpected response"
        override val message = "The response from VirusTotal could not be read properly."
        override val canRetry = true
        override val openSettings = false
    }

    data object FileMissing : AppError {
        override val title = "File not found"
        override val message = "The selected file could not be accessed. It may have been moved or deleted."
        override val canRetry = false
        override val openSettings = false
    }

    data object PermissionRevoked : AppError {
        override val title = "File permission expired"
        override val message = "The app lost temporary access to this file. Please select or share it again."
        override val canRetry = false
        override val openSettings = false
    }

    data object FileUnreadable : AppError {
        override val title = "Cannot read file"
        override val message = "This file is unreadable or corrupted and could not be hashed."
        override val canRetry = false
        override val openSettings = false
    }

    data object ZeroByteFile : AppError {
        override val title = "Empty file"
        override val message = "Zero-byte files contain no data to scan or upload."
        override val canRetry = false
        override val openSettings = false
    }

    data class OversizedFile(val sizeFormatted: String) : AppError {
        override val title = "File exceeds upload limit"
        override val message = "This file ($sizeFormatted) is larger than VirusTotal's 650 MB upload limit. No existing report was found by hash."
        override val canRetry = false
        override val openSettings = false
    }

    data object WifiRequired : AppError {
        override val title = "Wi-Fi required"
        override val message = "Uploads on mobile data are disabled in Settings. Connect to Wi-Fi or adjust your upload preference."
        override val canRetry = true
        override val openSettings = true
    }

    data object InsufficientStorage : AppError {
        override val title = "Low storage space"
        override val message = "Free up some storage space on your device and try again."
        override val canRetry = true
        override val openSettings = false
    }

    data object UploadInterrupted : AppError {
        override val title = "Upload interrupted"
        override val message = "The upload did not finish cleanly. To avoid duplicate submissions, Vira will not retry automatically."
        override val canRetry = true
        override val openSettings = false
    }

    data object AnalysisTimeout : AppError {
        override val title = "Analysis is taking longer"
        override val message = "VirusTotal is still processing this file. Try checking the report again in a few minutes."
        override val canRetry = true
        override val openSettings = false
    }

    data class InvalidHash(val hint: String = "Enter a valid MD5 (32 hex), SHA-1 (40 hex), or SHA-256 (64 hex) hash.") : AppError {
        override val title = "Invalid hash"
        override val message = hint
        override val canRetry = false
        override val openSettings = false
    }

    data object HashOnlyMode : AppError {
        override val title = "Uploads disabled"
        override val message = "Hash-only mode is enabled in Settings. No existing report was found, and Vira will not upload this file."
        override val canRetry = false
        override val openSettings = true
    }

    data class Generic(override val title: String, override val message: String, override val canRetry: Boolean = true) : AppError {
        override val openSettings = false
    }
}
