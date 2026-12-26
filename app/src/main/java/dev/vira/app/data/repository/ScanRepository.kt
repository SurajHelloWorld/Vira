package dev.vira.app.data.repository

import dev.vira.app.data.api.ApiResult
import dev.vira.app.data.api.RateLimiter
import dev.vira.app.data.api.VirusTotalApiClient
import dev.vira.app.data.database.ScanHistoryDao
import dev.vira.app.data.database.ScanHistoryEntity
import dev.vira.app.data.preferences.UserPreferencesRepository
import dev.vira.app.domain.model.AutoDeleteHistory
import dev.vira.app.domain.model.CacheFreshness
import dev.vira.app.domain.model.DetectionStats
import dev.vira.app.domain.model.FileReport
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

data class HistorySummary(
    val id: Long,
    val sha256: String,
    val fileName: String,
    val fileSizeBytes: Long?,
    val fileType: String?,
    val stats: DetectionStats,
    val scannedAtEpochMs: Long,
    val lastAnalysisEpochSec: Long?
)

class ScanRepository(
    val apiClient: VirusTotalApiClient,
    val rateLimiter: RateLimiter,
    private val historyDao: ScanHistoryDao,
    private val preferences: UserPreferencesRepository
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun observeHistory(): Flow<List<HistorySummary>> =
        historyDao.observeAll().map { list -> list.map { it.toSummary() } }

    fun observeRecentHistory(limit: Int = 5): Flow<List<HistorySummary>> =
        historyDao.observeRecent(limit).map { list -> list.map { it.toSummary() } }

    suspend fun getCachedReportBySha256(sha256: String): FileReport? {
        val entity = historyDao.getBySha256(sha256.lowercase()) ?: return null
        return decodeReport(entity)
    }

    suspend fun getCachedReportById(id: Long): FileReport? {
        val entity = historyDao.getById(id) ?: return null
        return decodeReport(entity)
    }

    /**
     * Checks local cache first using the configured freshness window before hitting VirusTotal.
     */
    suspend fun lookupHash(
        hash: String,
        fallbackFileName: String? = null,
        fallbackMimeType: String? = null,
        forceRefresh: Boolean = false
    ): ApiResult<FileReport> {
        val normalized = hash.trim().lowercase()
        val settings = preferences.current()

        if (!forceRefresh && normalized.length == 64 && settings.cacheFreshness != CacheFreshness.ALWAYS_REFRESH) {
            val cached = getCachedReportBySha256(normalized)
            if (cached != null) {
                val ageMs = System.currentTimeMillis() - cached.cachedAtEpochMs
                if (ageMs <= settings.cacheFreshness.maxAgeMs) {
                    return ApiResult.Success(
                        if (!fallbackFileName.isNullOrBlank() && fallbackFileName != "Unknown file" && cached.fileName != fallbackFileName) {
                            cached.copy(fileName = fallbackFileName)
                        } else cached
                    )
                }
            }
        }

        val result = apiClient.getFileReport(
            hash = normalized,
            fallbackFileName = fallbackFileName,
            fallbackMimeType = fallbackMimeType
        )
        if (result is ApiResult.Success) {
            saveToHistoryIfEnabled(result.data)
        }
        return result
    }

    suspend fun saveToHistoryIfEnabled(report: FileReport) {
        val settings = preferences.current()
        if (!settings.historyEnabled) return

        val existing = historyDao.getBySha256(report.sha256.lowercase())
        val nowMs = System.currentTimeMillis()
        val normalizedReport = report.copy(cachedAtEpochMs = nowMs, isPartial = false)
        val encoded = json.encodeToString(FileReport.serializer(), normalizedReport)

        val entity = ScanHistoryEntity(
            id = existing?.id ?: 0L,
            sha256 = normalizedReport.sha256.lowercase(),
            fileName = normalizedReport.fileName,
            fileSizeBytes = normalizedReport.fileSizeBytes,
            fileType = normalizedReport.fileType,
            malicious = normalizedReport.stats.malicious,
            suspicious = normalizedReport.stats.suspicious,
            harmless = normalizedReport.stats.harmless,
            undetected = normalizedReport.stats.undetected,
            timeout = normalizedReport.stats.timeout,
            confirmedTimeout = normalizedReport.stats.confirmedTimeout,
            failure = normalizedReport.stats.failure,
            typeUnsupported = normalizedReport.stats.typeUnsupported,
            scannedAtEpochMs = nowMs,
            lastAnalysisEpochSec = normalizedReport.lastAnalysisEpochSec,
            reportId = normalizedReport.id,
            cachedReportJson = encoded
        )
        historyDao.upsert(entity)
        pruneExpiredHistory()
    }

    suspend fun pruneExpiredHistory() {
        val policy = preferences.current().autoDeleteHistory
        val retentionMs = when (policy) {
            AutoDeleteHistory.NEVER -> return
            AutoDeleteHistory.SEVEN_DAYS -> 7L * DAY_MS
            AutoDeleteHistory.THIRTY_DAYS -> 30L * DAY_MS
            AutoDeleteHistory.NINETY_DAYS -> 90L * DAY_MS
        }
        historyDao.deleteOlderThan(System.currentTimeMillis() - retentionMs)
    }

    suspend fun deleteHistoryItem(id: Long) {
        historyDao.deleteById(id)
    }

    suspend fun clearAllHistory() {
        historyDao.clearAll()
    }

    private fun decodeReport(entity: ScanHistoryEntity): FileReport? {
        return runCatching {
            json.decodeFromString(FileReport.serializer(), entity.cachedReportJson)
                .copy(cachedAtEpochMs = entity.scannedAtEpochMs)
        }.getOrNull()
    }

    private fun ScanHistoryEntity.toSummary() = HistorySummary(
        id = id,
        sha256 = sha256,
        fileName = fileName,
        fileSizeBytes = fileSizeBytes,
        fileType = fileType,
        stats = DetectionStats(
            malicious = malicious,
            suspicious = suspicious,
            harmless = harmless,
            undetected = undetected,
            timeout = timeout,
            confirmedTimeout = confirmedTimeout,
            failure = failure,
            typeUnsupported = typeUnsupported
        ),
        scannedAtEpochMs = scannedAtEpochMs,
        lastAnalysisEpochSec = lastAnalysisEpochSec
    )

    private companion object {
        const val DAY_MS = 24L * 60L * 60L * 1000L
    }
}
