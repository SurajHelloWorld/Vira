package dev.vira.app.data.api

import dev.vira.app.data.api.dto.VtAnalysisObject
import dev.vira.app.data.api.dto.VtAnalysisStats
import dev.vira.app.data.api.dto.VtAndroguardDto
import dev.vira.app.data.api.dto.VtEngineResultDto
import dev.vira.app.data.api.dto.VtFileObject
import dev.vira.app.data.api.dto.VtSignatureInfoDto
import dev.vira.app.domain.model.AnalysisResult
import dev.vira.app.domain.model.AnalysisStatus
import dev.vira.app.domain.model.ApkMetadata
import dev.vira.app.domain.model.DetectionCategory
import dev.vira.app.domain.model.DetectionStats
import dev.vira.app.domain.model.EngineResult
import dev.vira.app.domain.model.FileReport
import dev.vira.app.domain.model.SignatureInfo
import dev.vira.app.utils.HashUtils
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

object VirusTotalMapper {

    fun mapFileObject(
        dto: VtFileObject,
        fallbackFileName: String? = null,
        fallbackMimeType: String? = null,
        cachedAtEpochMs: Long = System.currentTimeMillis()
    ): FileReport {
        val attr = dto.attributes
        val sha256 = attr.sha256?.takeIf { it.isNotBlank() } ?: dto.id
        val resolvedName = HashUtils.sanitizeFileName(
            fallbackFileName?.takeIf { it.isNotBlank() && it != "Unknown file" }
                ?: attr.meaningfulName
                ?: attr.names.firstOrNull()
                ?: sha256.take(16)
        )

        val engineResults = mapEngineResults(attr.lastAnalysisResults)
        val stats = mapStats(attr.lastAnalysisStats, engineResults)

        return FileReport(
            id = dto.id,
            sha256 = sha256.lowercase(),
            sha1 = attr.sha1?.lowercase()?.takeIf { it.isNotBlank() },
            md5 = attr.md5?.lowercase()?.takeIf { it.isNotBlank() },
            fileName = resolvedName,
            fileSizeBytes = attr.size,
            fileType = attr.typeDescription?.takeIf { it.isNotBlank() }
                ?: attr.typeTag?.takeIf { it.isNotBlank() },
            mimeType = fallbackMimeType?.takeIf { it.isNotBlank() }
                ?: attr.magic?.takeIf { it.isNotBlank() && it.length <= 64 },
            firstSubmissionEpochSec = attr.firstSubmissionDate,
            lastAnalysisEpochSec = attr.lastAnalysisDate,
            lastSubmissionEpochSec = attr.lastSubmissionDate,
            timesSubmitted = attr.timesSubmitted,
            reputation = attr.reputation,
            popularThreatLabel = attr.popularThreatClassification?.suggestedThreatLabel?.takeIf { it.isNotBlank() },
            stats = stats,
            engineResults = engineResults,
            signatureInfo = mapSignatureInfo(attr.signatureInfo),
            apkMetadata = mapApkMetadata(attr.androguard),
            cachedAtEpochMs = cachedAtEpochMs,
            isPartial = false
        )
    }

    fun mapAnalysisObject(dto: VtAnalysisObject): AnalysisResult {
        val attr = dto.attributes
        val status = when (attr.status.lowercase()) {
            "queued" -> AnalysisStatus.QUEUED
            "in-progress" -> AnalysisStatus.IN_PROGRESS
            "completed" -> AnalysisStatus.COMPLETED
            else -> AnalysisStatus.UNKNOWN
        }
        val results = mapEngineResults(attr.results)
        val stats = mapStats(attr.stats, results)
        return AnalysisResult(
            analysisId = dto.id,
            status = status,
            stats = stats,
            engineResults = results,
            dateEpochSec = attr.date
        )
    }

    private fun mapEngineResults(raw: Map<String, VtEngineResultDto>): List<EngineResult> {
        return raw.entries.map { (key, value) ->
            EngineResult(
                vendor = value.engineName?.takeIf { it.isNotBlank() } ?: key,
                category = mapCategory(value.category),
                result = value.result?.takeIf { it.isNotBlank() },
                method = value.method?.takeIf { it.isNotBlank() },
                engineVersion = value.engineVersion?.takeIf { it.isNotBlank() },
                engineUpdate = value.engineUpdate?.takeIf { it.isNotBlank() }
            )
        }.sortedWith(compareBy<EngineResult> { it.sortPriority }.thenBy { it.vendor.lowercase() })
    }

    /**
     * Prefers explicit stats from VirusTotal, falling back to counting engineResults
     * if stats are completely empty while results exist.
     */
    private fun mapStats(raw: VtAnalysisStats, results: List<EngineResult>): DetectionStats {
        val explicit = DetectionStats(
            malicious = raw.malicious.coerceAtLeast(0),
            suspicious = raw.suspicious.coerceAtLeast(0),
            harmless = raw.harmless.coerceAtLeast(0),
            undetected = raw.undetected.coerceAtLeast(0),
            timeout = raw.timeout.coerceAtLeast(0),
            confirmedTimeout = raw.confirmedTimeout.coerceAtLeast(0),
            failure = raw.failure.coerceAtLeast(0),
            typeUnsupported = raw.typeUnsupported.coerceAtLeast(0)
        )
        if (explicit.totalEnginesCount > 0 || results.isEmpty()) {
            return explicit
        }
        return DetectionStats(
            malicious = results.count { it.category == DetectionCategory.MALICIOUS },
            suspicious = results.count { it.category == DetectionCategory.SUSPICIOUS },
            harmless = results.count { it.category == DetectionCategory.HARMLESS },
            undetected = results.count { it.category == DetectionCategory.UNDETECTED },
            timeout = results.count { it.category == DetectionCategory.TIMEOUT },
            confirmedTimeout = results.count { it.category == DetectionCategory.CONFIRMED_TIMEOUT },
            failure = results.count { it.category == DetectionCategory.FAILURE },
            typeUnsupported = results.count { it.category == DetectionCategory.TYPE_UNSUPPORTED }
        )
    }

    private fun mapCategory(raw: String): DetectionCategory = when (raw.lowercase()) {
        "malicious" -> DetectionCategory.MALICIOUS
        "suspicious" -> DetectionCategory.SUSPICIOUS
        "harmless" -> DetectionCategory.HARMLESS
        "undetected" -> DetectionCategory.UNDETECTED
        "timeout" -> DetectionCategory.TIMEOUT
        "confirmed-timeout" -> DetectionCategory.CONFIRMED_TIMEOUT
        "failure" -> DetectionCategory.FAILURE
        "type-unsupported" -> DetectionCategory.TYPE_UNSUPPORTED
        else -> DetectionCategory.UNKNOWN
    }

    private fun mapSignatureInfo(dto: VtSignatureInfoDto?): SignatureInfo? {
        if (dto == null) return null
        val info = SignatureInfo(
            product = dto.product?.takeIf { it.isNotBlank() },
            description = dto.description?.takeIf { it.isNotBlank() },
            copyright = dto.copyright?.takeIf { it.isNotBlank() },
            signers = dto.signers?.takeIf { it.isNotBlank() },
            verified = dto.verified?.takeIf { it.isNotBlank() },
            validFrom = dto.validFrom?.takeIf { it.isNotBlank() },
            validTo = dto.validTo?.takeIf { it.isNotBlank() }
        )
        return if (
            info.product == null && info.description == null && info.signers == null &&
            info.verified == null && info.copyright == null
        ) null else info
    }

    private fun mapApkMetadata(dto: VtAndroguardDto?): ApkMetadata? {
        if (dto == null) return null
        val apk = ApkMetadata(
            packageName = dto.packageName?.takeIf { it.isNotBlank() },
            versionName = dto.versionName.asCleanString(),
            versionCode = dto.versionCode.asCleanString(),
            minSdk = dto.minSdk.asCleanString(),
            mainActivity = dto.mainActivity?.takeIf { it.isNotBlank() }
        )
        return if (apk.packageName == null && apk.versionName == null && apk.mainActivity == null) {
            null
        } else apk
    }

    private fun JsonElement?.asCleanString(): String? {
        val primitive = this as? JsonPrimitive ?: return null
        return primitive.contentOrNull?.takeIf { it.isNotBlank() }
    }
}
