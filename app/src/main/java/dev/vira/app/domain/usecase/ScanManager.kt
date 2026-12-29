package dev.vira.app.domain.usecase

import android.net.Uri
import dev.vira.app.ViraApp
import dev.vira.app.data.api.ApiResult
import dev.vira.app.data.api.VirusTotalApiClient
import dev.vira.app.domain.model.AnalysisResult
import dev.vira.app.domain.model.AnalysisStatus
import dev.vira.app.domain.model.AppError
import dev.vira.app.domain.model.DetectionStats
import dev.vira.app.domain.model.FileReport
import dev.vira.app.domain.model.ScanStage
import dev.vira.app.service.ScanForegroundService
import dev.vira.app.utils.FileMetadataReader
import dev.vira.app.utils.HashUtils
import dev.vira.app.utils.ScanNotificationHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.FileNotFoundException
import java.io.IOException

data class ScanSessionState(
    val stage: ScanStage = ScanStage.IDLE,
    val fileUri: Uri? = null,
    val fileName: String = "",
    val fileSizeBytes: Long? = null,
    val mimeType: String? = null,
    val sha256: String? = null,
    val progressBytes: Long = 0L,
    val progressTotalBytes: Long? = null,
    val isIndeterminate: Boolean = true,
    val statusDetail: String = "",
    val partialStats: DetectionStats? = null,
    val partialReport: FileReport? = null,
    val completedReport: FileReport? = null,
    val error: AppError? = null,
    val pendingQueueCount: Int = 0,
    val queuedUris: List<Uri> = emptyList(),
    val activeAnalysisId: String? = null,
    val lastHashInput: String? = null,
    val isFromCache: Boolean = false
) {
    val progressFraction: Float?
        get() {
            val total = progressTotalBytes
            return if (!isIndeterminate && total != null && total > 0L) {
                (progressBytes.toFloat() / total.toFloat()).coerceIn(0f, 1f)
            } else null
        }

    val isActive: Boolean
        get() = stage in setOf(
            ScanStage.READING_FILE,
            ScanStage.CALCULATING_HASH,
            ScanStage.CHECKING_REPORT,
            ScanStage.UPLOADING,
            ScanStage.QUEUED,
            ScanStage.ANALYSING,
            ScanStage.RETRIEVING_RESULTS
        )
}

/**
 * Application-scoped scan orchestrator so scans survive screen navigation and
 * configuration changes without triggering duplicate API requests.
 */
class ScanManager(private val app: ViraApp) {

    private val scope = app.applicationScope
    private val contentResolver = app.contentResolver
    private val repository = app.scanRepository
    private val apiClient = app.apiClient
    private val preferences = app.preferences
    private val networkMonitor = app.networkMonitor

    private val _state = MutableStateFlow(ScanSessionState())
    val state: StateFlow<ScanSessionState> = _state.asStateFlow()

    private var activeJob: Job? = null

    fun startFilesScan(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val first = uris.first()
        val remaining = uris.drop(1)
        startFileScan(first, remaining)
    }

    fun startFileScan(uri: Uri, queuedAfter: List<Uri> = emptyList()) {
        cancelActiveWork()
        _state.value = ScanSessionState(
            stage = ScanStage.READING_FILE,
            fileUri = uri,
            fileName = "Reading file…",
            isIndeterminate = true,
            statusDetail = "Reading file metadata",
            queuedUris = queuedAfter,
            pendingQueueCount = queuedAfter.size
        )
        ScanForegroundService.start(app)

        activeJob = scope.launch {
            runHashFirstPipeline(uri)
        }
    }

    fun startHashLookup(rawHash: String, forceRefresh: Boolean = false) {
        val hashType = HashUtils.detectHashType(rawHash)
        if (hashType == null) {
            _state.value = ScanSessionState(
                stage = ScanStage.ERROR,
                fileName = rawHash.trim(),
                lastHashInput = rawHash,
                error = AppError.InvalidHash()
            )
            return
        }

        val normalized = HashUtils.normalizeHash(rawHash)
        cancelActiveWork()
        _state.value = ScanSessionState(
            stage = ScanStage.CHECKING_REPORT,
            fileName = normalized.take(16) + "…",
            sha256 = if (normalized.length == 64) normalized else null,
            lastHashInput = normalized,
            isIndeterminate = true,
            statusDetail = "Looking up ${hashType.displayName} report on VirusTotal"
        )
        ScanForegroundService.start(app)

        activeJob = scope.launch {
            val result = repository.lookupHash(
                hash = normalized,
                fallbackFileName = null,
                forceRefresh = forceRefresh
            )
            when (result) {
                is ApiResult.Success -> {
                    _state.update {
                        it.copy(
                            stage = ScanStage.COMPLETED,
                            fileName = result.data.fileName,
                            fileSizeBytes = result.data.fileSizeBytes,
                            sha256 = result.data.sha256,
                            completedReport = result.data,
                            statusDetail = "Report retrieved",
                            isIndeterminate = false,
                            error = null
                        )
                    }
                    notifyIfBackgrounded(result.data)
                }

                ApiResult.NotFound -> {
                    _state.update {
                        it.copy(
                            stage = ScanStage.ERROR,
                            error = AppError.Generic(
                                title = "No existing report",
                                message = "VirusTotal has no analysis on record for this ${hashType.displayName} hash.",
                                canRetry = false
                            )
                        )
                    }
                }

                is ApiResult.Failure -> {
                    _state.update {
                        it.copy(
                            stage = ScanStage.ERROR,
                            error = result.error
                        )
                    }
                }
            }
        }
    }

    fun openCachedReport(report: FileReport) {
        _state.value = ScanSessionState(
            stage = ScanStage.COMPLETED,
            fileName = report.fileName,
            fileSizeBytes = report.fileSizeBytes,
            mimeType = report.mimeType,
            sha256 = report.sha256,
            completedReport = report,
            isFromCache = true,
            isIndeterminate = false,
            statusDetail = "Loaded from local cache"
        )
    }

    /**
     * Triggered ONLY after explicit user confirmation on the upload prompt.
     */
    fun confirmUpload() {
        val current = _state.value
        val uri = current.fileUri ?: return
        if (current.stage != ScanStage.AWAITING_UPLOAD_CONFIRMATION) return

        cancelActiveWork()
        _state.update {
            it.copy(
                stage = ScanStage.UPLOADING,
                isIndeterminate = true,
                progressBytes = 0L,
                progressTotalBytes = current.fileSizeBytes,
                statusDetail = "Preparing upload to VirusTotal"
            )
        }
        ScanForegroundService.start(app)

        activeJob = scope.launch {
            val settings = preferences.current()
            if (settings.hashLookupOnly) {
                _state.update { it.copy(stage = ScanStage.ERROR, error = AppError.HashOnlyMode) }
                return@launch
            }
            if (settings.wifiOnlyUploads && !networkMonitor.isUnmeteredOrWifi()) {
                _state.update { it.copy(stage = ScanStage.ERROR, error = AppError.WifiRequired) }
                return@launch
            }
            val size = current.fileSizeBytes
            if (size != null && size > VirusTotalApiClient.MAX_UPLOAD_LIMIT_BYTES) {
                _state.update {
                    it.copy(
                        stage = ScanStage.ERROR,
                        error = AppError.OversizedFile(HashUtils.formatBytes(size))
                    )
                }
                return@launch
            }

            if (!networkMonitor.isConnected()) {
                _state.update { it.copy(stage = ScanStage.ERROR, error = AppError.NoInternet) }
                return@launch
            }

            // Large files (> 32 MB) require a one-time upload URL from GET /files/upload_url
            var uploadUrl: String? = null
            if (size != null && size > VirusTotalApiClient.STANDARD_UPLOAD_LIMIT_BYTES) {
                _state.update {
                    it.copy(
                        stage = ScanStage.UPLOADING,
                        isIndeterminate = true,
                        progressBytes = 0L,
                        progressTotalBytes = size,
                        statusDetail = "Requesting large-file upload URL"
                    )
                }
                when (val urlResult = apiClient.getLargeFileUploadUrl()) {
                    is ApiResult.Success -> uploadUrl = urlResult.data
                    is ApiResult.Failure -> {
                        _state.update { it.copy(stage = ScanStage.ERROR, error = urlResult.error) }
                        return@launch
                    }
                    ApiResult.NotFound -> {
                        _state.update { it.copy(stage = ScanStage.ERROR, error = AppError.ServerError(404)) }
                        return@launch
                    }
                }
            }

            _state.update {
                it.copy(
                    stage = ScanStage.UPLOADING,
                    isIndeterminate = size == null || size <= 0L,
                    progressBytes = 0L,
                    progressTotalBytes = size,
                    statusDetail = "Uploading file to VirusTotal"
                )
            }

            val uploadResult = try {
                apiClient.uploadFile(
                    uploadUrl = uploadUrl,
                    fileName = current.fileName,
                    contentType = current.mimeType,
                    fileSizeBytes = size,
                    inputStreamProvider = {
                        contentResolver.openInputStream(uri)
                            ?: throw FileNotFoundException("Unable to open file stream")
                    },
                    onProgress = { uploaded, total ->
                        _state.update {
                            if (it.stage == ScanStage.UPLOADING) {
                                it.copy(
                                    progressBytes = uploaded,
                                    progressTotalBytes = total,
                                    isIndeterminate = total == null || total <= 0L
                                )
                            } else it
                        }
                    }
                )
            } catch (_: CancellationException) {
                return@launch
            } catch (_: SecurityException) {
                _state.update { it.copy(stage = ScanStage.ERROR, error = AppError.PermissionRevoked) }
                return@launch
            } catch (_: FileNotFoundException) {
                _state.update { it.copy(stage = ScanStage.ERROR, error = AppError.FileMissing) }
                return@launch
            } catch (_: IOException) {
                _state.update { it.copy(stage = ScanStage.ERROR, error = AppError.UploadInterrupted) }
                return@launch
            }

            when (uploadResult) {
                is ApiResult.Success -> {
                    pollAnalysisAndFetchReport(
                        analysisId = uploadResult.data,
                        sha256 = current.sha256,
                        fileName = current.fileName,
                        mimeType = current.mimeType
                    )
                }
                is ApiResult.Failure -> {
                    _state.update { it.copy(stage = ScanStage.ERROR, error = uploadResult.error) }
                }
                ApiResult.NotFound -> {
                    _state.update { it.copy(stage = ScanStage.ERROR, error = AppError.UploadInterrupted) }
                }
            }
        }
    }

    fun requestReanalysis(report: FileReport) {
        cancelActiveWork()
        _state.value = ScanSessionState(
            stage = ScanStage.CHECKING_REPORT,
            fileName = report.fileName,
            fileSizeBytes = report.fileSizeBytes,
            mimeType = report.mimeType,
            sha256 = report.sha256,
            isIndeterminate = true,
            statusDetail = "Requesting fresh analysis on VirusTotal"
        )
        ScanForegroundService.start(app)

        activeJob = scope.launch {
            when (val res = apiClient.reanalyseFile(report.sha256)) {
                is ApiResult.Success -> {
                    pollAnalysisAndFetchReport(
                        analysisId = res.data,
                        sha256 = report.sha256,
                        fileName = report.fileName,
                        mimeType = report.mimeType
                    )
                }
                is ApiResult.Failure -> {
                    _state.update { it.copy(stage = ScanStage.ERROR, error = res.error) }
                }
                ApiResult.NotFound -> {
                    _state.update {
                        it.copy(
                            stage = ScanStage.ERROR,
                            error = AppError.Generic(
                                title = "File not found on VirusTotal",
                                message = "This file is no longer available for reanalysis by hash.",
                                canRetry = false
                            )
                        )
                    }
                }
            }
        }
    }

    fun retry() {
        val current = _state.value
        when {
            current.activeAnalysisId != null -> {
                val id = current.activeAnalysisId
                cancelActiveWork()
                _state.update {
                    it.copy(
                        stage = ScanStage.QUEUED,
                        error = null,
                        isIndeterminate = true,
                        statusDetail = "Resuming VirusTotal analysis check"
                    )
                }
                ScanForegroundService.start(app)
                activeJob = scope.launch {
                    pollAnalysisAndFetchReport(
                        analysisId = id,
                        sha256 = current.sha256,
                        fileName = current.fileName,
                        mimeType = current.mimeType
                    )
                }
            }
            current.fileUri != null -> startFileScan(current.fileUri, current.queuedUris)
            !current.lastHashInput.isNullOrBlank() -> startHashLookup(current.lastHashInput, forceRefresh = true)
        }
    }

    fun resumeIfPausedByNetwork() {
        val current = _state.value
        val isPausedAnalysis = current.stage == ScanStage.ERROR &&
            current.activeAnalysisId != null &&
            (current.error is AppError.NoInternet || current.error is AppError.Timeout)
        if (isPausedAnalysis) {
            retry()
        }
    }

    fun advanceQueueIfAny(): Boolean {
        val nextList = _state.value.queuedUris
        if (nextList.isEmpty()) return false
        startFileScan(nextList.first(), nextList.drop(1))
        return true
    }

    fun cancelScan() {
        cancelActiveWork()
        _state.value = ScanSessionState(stage = ScanStage.IDLE)
    }

    private fun cancelActiveWork() {
        activeJob?.cancel()
        activeJob = null
    }

    private suspend fun runHashFirstPipeline(uri: Uri) {
        // Stage 1: Safely read metadata off main thread
        val metaResult = withContext(Dispatchers.IO) {
            FileMetadataReader.read(contentResolver, uri)
        }
        val metadata = metaResult.getOrElse { ex ->
            val err = when (ex) {
                is SecurityException -> AppError.PermissionRevoked
                is FileNotFoundException -> AppError.FileMissing
                else -> AppError.FileUnreadable
            }
            _state.update { it.copy(stage = ScanStage.ERROR, error = err) }
            return
        }

        // Stage 2: Streaming SHA-256 hash calculation (single stream open)
        _state.update {
            it.copy(
                stage = ScanStage.CALCULATING_HASH,
                fileName = metadata.displayName,
                fileSizeBytes = metadata.sizeBytes,
                mimeType = metadata.mimeType,
                progressBytes = 0L,
                progressTotalBytes = metadata.sizeBytes,
                isIndeterminate = metadata.sizeBytes == null,
                statusDetail = "Calculating SHA-256 fingerprint locally"
            )
        }

        val (sha256, actualBytesRead) = try {
            withContext(Dispatchers.IO) {
                contentResolver.openInputStream(uri)?.use { stream ->
                    var countedBytes = 0L
                    val hash = HashUtils.sha256(
                        inputStream = stream,
                        totalBytes = metadata.sizeBytes,
                        onProgress = { bytesRead, total ->
                            countedBytes = bytesRead
                            _state.update {
                                if (it.stage == ScanStage.CALCULATING_HASH) {
                                    it.copy(
                                        progressBytes = bytesRead,
                                        progressTotalBytes = total,
                                        isIndeterminate = total == null || total <= 0L
                                    )
                                } else it
                            }
                        }
                    )
                    hash to countedBytes
                } ?: throw FileNotFoundException("Content resolver returned null stream")
            }
        } catch (_: CancellationException) {
            return
        } catch (_: SecurityException) {
            _state.update { it.copy(stage = ScanStage.ERROR, error = AppError.PermissionRevoked) }
            return
        } catch (_: FileNotFoundException) {
            _state.update { it.copy(stage = ScanStage.ERROR, error = AppError.FileMissing) }
            return
        } catch (_: IllegalArgumentException) {
            _state.update { it.copy(stage = ScanStage.ERROR, error = AppError.FileUnreadable) }
            return
        } catch (_: IOException) {
            _state.update { it.copy(stage = ScanStage.ERROR, error = AppError.FileUnreadable) }
            return
        }

        if (actualBytesRead == 0L) {
            _state.update {
                it.copy(
                    stage = ScanStage.ERROR,
                    fileName = metadata.displayName,
                    fileSizeBytes = 0L,
                    error = AppError.ZeroByteFile
                )
            }
            return
        }

        val resolvedSize = metadata.sizeBytes ?: actualBytesRead

        // Stage 3: Hash-first lookup (local cache -> VirusTotal GET /files/{sha256})
        _state.update {
            it.copy(
                stage = ScanStage.CHECKING_REPORT,
                fileSizeBytes = resolvedSize,
                sha256 = sha256,
                isIndeterminate = true,
                statusDetail = "Checking VirusTotal for an existing report"
            )
        }

        val lookupResult = repository.lookupHash(
            hash = sha256,
            fallbackFileName = metadata.displayName,
            fallbackMimeType = metadata.mimeType
        )

        when (lookupResult) {
            is ApiResult.Success -> {
                _state.update {
                    it.copy(
                        stage = ScanStage.COMPLETED,
                        completedReport = lookupResult.data,
                        isIndeterminate = false,
                        statusDetail = "Existing report found"
                    )
                }
                notifyIfBackgrounded(lookupResult.data)
            }

            ApiResult.NotFound -> {
                val settings = preferences.current()
                val size = resolvedSize
                when {
                    settings.hashLookupOnly -> {
                        _state.update {
                            it.copy(
                                stage = ScanStage.ERROR,
                                error = AppError.HashOnlyMode
                            )
                        }
                    }
                    size > VirusTotalApiClient.MAX_UPLOAD_LIMIT_BYTES -> {
                        _state.update {
                            it.copy(
                                stage = ScanStage.ERROR,
                                error = AppError.OversizedFile(HashUtils.formatBytes(size))
                            )
                        }
                    }
                    else -> {
                        // Stage 4: Explicit upload confirmation required
                        _state.update {
                            it.copy(
                                stage = ScanStage.AWAITING_UPLOAD_CONFIRMATION,
                                isIndeterminate = false,
                                statusDetail = "No existing report found"
                            )
                        }
                        notifyUploadConfirmationIfBackgrounded(metadata.displayName)
                    }
                }
            }

            is ApiResult.Failure -> {
                _state.update {
                    it.copy(
                        stage = ScanStage.ERROR,
                        error = lookupResult.error
                    )
                }
            }
        }
    }

    private suspend fun pollAnalysisAndFetchReport(
        analysisId: String,
        sha256: String?,
        fileName: String,
        mimeType: String?
    ) {
        _state.update {
            it.copy(
                stage = ScanStage.QUEUED,
                activeAnalysisId = analysisId,
                isIndeterminate = true,
                statusDetail = "Queued on VirusTotal servers"
            )
        }

        // Respect free API limit (4 req/min): poll every ~16-24s up to 12 successful/server attempts
        val maxAttempts = 12
        var delayMs = 16_000L
        var attemptsDone = 0
        var consecutiveNetworkErrors = 0

        while (attemptsDone < maxAttempts) {
            delay(delayMs)

            when (val analysisRes = apiClient.getAnalysis(analysisId)) {
                is ApiResult.Success -> {
                    consecutiveNetworkErrors = 0
                    attemptsDone++
                    val analysis = analysisRes.data
                    when (analysis.status) {
                        AnalysisStatus.QUEUED -> {
                            _state.update {
                                it.copy(
                                    stage = ScanStage.QUEUED,
                                    isIndeterminate = true,
                                    statusDetail = "Waiting in VirusTotal analysis queue"
                                )
                            }
                        }

                        AnalysisStatus.IN_PROGRESS, AnalysisStatus.UNKNOWN -> {
                            _state.update {
                                it.copy(
                                    stage = ScanStage.ANALYSING,
                                    isIndeterminate = true,
                                    partialStats = analysis.stats.takeIf { s -> s.totalEnginesCount > 0 },
                                    partialReport = analysis.toPartialReport(sha256, fileName, mimeType),
                                    statusDetail = if (analysis.stats.reportingEnginesCount > 0) {
                                        "Analysing… ${analysis.stats.reportingEnginesCount} engines reported so far (partial)"
                                    } else {
                                        "Analysing file across antivirus engines"
                                    }
                                )
                            }
                        }

                        AnalysisStatus.COMPLETED -> {
                            _state.update {
                                it.copy(
                                    stage = ScanStage.RETRIEVING_RESULTS,
                                    isIndeterminate = true,
                                    partialStats = analysis.stats,
                                    statusDetail = "Retrieving complete VirusTotal report"
                                )
                            }
                            if (!sha256.isNullOrBlank()) {
                                val reportRes = repository.lookupHash(
                                    hash = sha256,
                                    fallbackFileName = fileName,
                                    fallbackMimeType = mimeType,
                                    forceRefresh = true
                                )
                                if (reportRes is ApiResult.Success) {
                                    _state.update {
                                        it.copy(
                                            stage = ScanStage.COMPLETED,
                                            completedReport = reportRes.data,
                                            isIndeterminate = false,
                                            activeAnalysisId = null,
                                            statusDetail = "Analysis complete"
                                        )
                                    }
                                    notifyIfBackgrounded(reportRes.data)
                                    return
                                }
                            }

                            // Fallback to analysis object if full file object isn't indexed yet
                            val fallback = analysis.toPartialReport(sha256, fileName, mimeType)
                                .copy(isPartial = false)
                            repository.saveToHistoryIfEnabled(fallback)
                            _state.update {
                                it.copy(
                                    stage = ScanStage.COMPLETED,
                                    completedReport = fallback,
                                    isIndeterminate = false,
                                    activeAnalysisId = null,
                                    statusDetail = "Analysis complete"
                                )
                            }
                            notifyIfBackgrounded(fallback)
                            return
                        }
                    }
                }

                is ApiResult.Failure -> {
                    val err = analysisRes.error
                    when {
                        err is AppError.NoInternet -> {
                            val canRetryInPlace = app.isAppInForeground || ScanForegroundService.isRunning
                            if (canRetryInPlace && consecutiveNetworkErrors < 6) {
                                consecutiveNetworkErrors++
                                val backoffMs = minOf(4_000L + (consecutiveNetworkErrors - 1) * 2_000L, 15_000L)
                                _state.update {
                                    it.copy(statusDetail = "Reconnecting to VirusTotal… ($consecutiveNetworkErrors/6)")
                                }
                                delayMs = backoffMs
                                continue
                            }
                            if (!app.isAppInForeground) {
                                _state.update {
                                    it.copy(statusDetail = "Waiting for connection to resume…")
                                }
                                app.isForeground.first { it }
                                consecutiveNetworkErrors = 0
                                delayMs = 1_000L
                                continue
                            }
                            _state.update { it.copy(stage = ScanStage.ERROR, error = err) }
                            return
                        }

                        err is AppError.RateLimited || err is AppError.Timeout || err is AppError.ServerError -> {
                            attemptsDone++
                            delayMs = minOf(delayMs + 6_000L, 30_000L)
                            _state.update { it.copy(statusDetail = err.message) }
                        }

                        else -> {
                            _state.update { it.copy(stage = ScanStage.ERROR, error = err) }
                            return
                        }
                    }
                }

                ApiResult.NotFound -> {
                    attemptsDone++
                    delayMs = minOf(delayMs + 4_000L, 25_000L)
                }
            }
            delayMs = minOf(delayMs + 2_000L, 24_000L)
        }

        _state.update {
            it.copy(
                stage = ScanStage.ERROR,
                error = AppError.AnalysisTimeout
            )
        }
    }

    private fun AnalysisResult.toPartialReport(
        sha256: String?,
        fileName: String,
        mimeType: String?
    ): FileReport = FileReport(
        id = sha256 ?: analysisId,
        sha256 = sha256 ?: analysisId,
        fileName = fileName,
        mimeType = mimeType,
        lastAnalysisEpochSec = dateEpochSec,
        stats = stats,
        engineResults = engineResults,
        isPartial = true
    )

    private suspend fun notifyIfBackgrounded(report: FileReport) {
        if (!app.isAppInForeground && preferences.current().completionNotifications) {
            ScanNotificationHelper.notifyScanComplete(app, report)
        }
    }

    private suspend fun notifyUploadConfirmationIfBackgrounded(fileName: String) {
        if (!app.isAppInForeground && preferences.current().completionNotifications) {
            ScanNotificationHelper.notifyUploadConfirmationNeeded(app, fileName)
        }
    }
}
