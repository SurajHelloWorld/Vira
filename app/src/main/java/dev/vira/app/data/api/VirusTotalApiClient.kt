package dev.vira.app.data.api

import dev.vira.app.data.api.dto.VtAnalysisObject
import dev.vira.app.data.api.dto.VtDataResponse
import dev.vira.app.data.api.dto.VtErrorResponse
import dev.vira.app.data.api.dto.VtFileObject
import dev.vira.app.data.api.dto.VtStringDataResponse
import dev.vira.app.domain.model.AnalysisResult
import dev.vira.app.domain.model.AppError
import dev.vira.app.domain.model.FileReport
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.Response
import okio.BufferedSink
import okio.source
import java.io.IOException
import java.io.InputStream
import java.io.InterruptedIOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

sealed interface ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>
    data object NotFound : ApiResult<Nothing>
    data class Failure(val error: AppError) : ApiResult<Nothing>
}

class VirusTotalApiClient(
    private val baseUrl: String = DEFAULT_BASE_URL,
    private val rateLimiter: RateLimiter,
    private val apiKeyProvider: () -> String?,
    okHttpClient: OkHttpClient? = null,
    private val allowCustomUploadHostForTesting: Boolean = false
) {
    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        explicitNulls = false
    }

    private val client: OkHttpClient = okHttpClient ?: OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(120, TimeUnit.SECONDS)
        .callTimeout(180, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .followRedirects(true)
        .build()

    /**
     * GET /files/{hash}
     * Returns [ApiResult.NotFound] ONLY for a genuine HTTP 404 from VirusTotal.
     */
    suspend fun getFileReport(
        hash: String,
        fallbackFileName: String? = null,
        fallbackMimeType: String? = null
    ): ApiResult<FileReport> {
        val normalized = hash.trim().lowercase()
        val apiKey = requireApiKey() ?: return ApiResult.Failure(AppError.MissingApiKey)

        return rateLimiter.deduplicate("file:$normalized") {
            val request = Request.Builder()
                .url("${baseUrl.trimEnd('/')}/files/$normalized")
                .header("Accept", "application/json")
                .header("x-apikey", apiKey)
                .get()
                .build()

            executeParsed(request) { body ->
                val dto = json.decodeFromString(VtDataResponse.serializer(VtFileObject.serializer()), body)
                VirusTotalMapper.mapFileObject(
                    dto = dto.data,
                    fallbackFileName = fallbackFileName,
                    fallbackMimeType = fallbackMimeType
                )
            }
        }
    }

    /**
     * GET /files/upload_url for files larger than 32 MB (up to 650 MB).
     */
    suspend fun getLargeFileUploadUrl(): ApiResult<String> {
        val apiKey = requireApiKey() ?: return ApiResult.Failure(AppError.MissingApiKey)

        val request = Request.Builder()
            .url("${baseUrl.trimEnd('/')}/files/upload_url")
            .header("Accept", "application/json")
            .header("x-apikey", apiKey)
            .get()
            .build()

        return executeParsed(request) { body ->
            val dto = json.decodeFromString(VtStringDataResponse.serializer(), body)
            val url = dto.data.trim()
            if (!isTrustedUploadUrl(url)) {
                throw SecurityException("Untrusted upload destination")
            }
            url
        }
    }

    /**
     * POST /files (or validated large-file upload URL) with streaming multipart body
     * and real progress updates. Returns the VirusTotal analysis ID.
     */
    suspend fun uploadFile(
        uploadUrl: String?,
        fileName: String,
        contentType: String?,
        fileSizeBytes: Long?,
        inputStreamProvider: () -> InputStream,
        onProgress: (bytesUploaded: Long, totalBytes: Long?) -> Unit
    ): ApiResult<String> {
        val apiKey = requireApiKey() ?: return ApiResult.Failure(AppError.MissingApiKey)
        val targetUrl = uploadUrl ?: "${baseUrl.trimEnd('/')}/files"

        if (uploadUrl != null && !isTrustedUploadUrl(uploadUrl)) {
            return ApiResult.Failure(
                AppError.Generic(
                    title = "Invalid upload destination",
                    message = "VirusTotal returned an untrusted upload URL. Upload cancelled for your safety.",
                    canRetry = false
                )
            )
        }

        val mediaType = runCatching { (contentType ?: "application/octet-stream").toMediaType() }
            .getOrDefault("application/octet-stream".toMediaType())

        val streamingBody = StreamingFileRequestBody(
            mediaType = mediaType,
            contentLengthBytes = fileSizeBytes ?: -1L,
            inputStreamProvider = inputStreamProvider,
            onProgress = onProgress
        )

        val multipartBody = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("file", fileName, streamingBody)
            .build()

        val request = Request.Builder()
            .url(targetUrl)
            .header("Accept", "application/json")
            .header("x-apikey", apiKey)
            .post(multipartBody)
            .build()

        return executeParsed(request, isUpload = true) { body ->
            val dto = json.decodeFromString(VtDataResponse.serializer(VtAnalysisObject.serializer()), body)
            dto.data.id
        }
    }

    /**
     * GET /analyses/{id}
     */
    suspend fun getAnalysis(analysisId: String): ApiResult<AnalysisResult> {
        val apiKey = requireApiKey() ?: return ApiResult.Failure(AppError.MissingApiKey)

        return rateLimiter.deduplicate("analysis:$analysisId") {
            val request = Request.Builder()
                .url("${baseUrl.trimEnd('/')}/analyses/${analysisId.trim()}")
                .header("Accept", "application/json")
                .header("x-apikey", apiKey)
                .get()
                .build()

            executeParsed(request) { body ->
                val dto = json.decodeFromString(VtDataResponse.serializer(VtAnalysisObject.serializer()), body)
                VirusTotalMapper.mapAnalysisObject(dto.data)
            }
        }
    }

    /**
     * POST /files/{id}/analyse — requests a rescan of an already-known file.
     * Returns the new analysis ID.
     */
    suspend fun reanalyseFile(sha256: String): ApiResult<String> {
        val apiKey = requireApiKey() ?: return ApiResult.Failure(AppError.MissingApiKey)
        val normalized = sha256.trim().lowercase()

        val request = Request.Builder()
            .url("${baseUrl.trimEnd('/')}/files/$normalized/analyse")
            .header("Accept", "application/json")
            .header("x-apikey", apiKey)
            .post(MultipartBody.Builder().setType(MultipartBody.FORM).build())
            .build()

        return executeParsed(request) { body ->
            val dto = json.decodeFromString(VtDataResponse.serializer(VtAnalysisObject.serializer()), body)
            dto.data.id
        }
    }

    /**
     * Validates an arbitrary VirusTotal upload URL before sending credentials.
     * Must use HTTPS and belong to a VirusTotal domain.
     */
    fun isTrustedUploadUrl(rawUrl: String): Boolean {
        val parsed = rawUrl.toHttpUrlOrNull() ?: return false
        if (allowCustomUploadHostForTesting && (parsed.host == "localhost" || parsed.host == "127.0.0.1")) {
            return true
        }
        if (parsed.scheme != "https") return false
        val host = parsed.host.lowercase()
        return host == "www.virustotal.com" ||
            host == "virustotal.com" ||
            host.endsWith(".virustotal.com")
    }

    private fun requireApiKey(): String? = apiKeyProvider()?.trim()?.takeIf { it.isNotEmpty() }

    private suspend fun <T> executeParsed(
        request: Request,
        isUpload: Boolean = false,
        parser: (String) -> T
    ): ApiResult<T> {
        try {
            rateLimiter.acquirePermit()
        } catch (e: RateLimitException) {
            return ApiResult.Failure(e.error)
        }

        val isIdempotentGet = request.method.equals("GET", ignoreCase = true)
        var attempt = 0
        val maxAttempts = if (isIdempotentGet) 2 else 1

        val response = run {
            var lastError: ApiResult.Failure? = null
            var result: Response? = null
            while (attempt < maxAttempts) {
                attempt++
                try {
                    result = client.newCall(request).awaitCancellable()
                    break
                } catch (_: UnknownHostException) {
                    lastError = ApiResult.Failure(AppError.NoInternet)
                } catch (_: SocketTimeoutException) {
                    lastError = ApiResult.Failure(if (isUpload) AppError.UploadInterrupted else AppError.Timeout)
                } catch (_: InterruptedIOException) {
                    lastError = ApiResult.Failure(if (isUpload) AppError.UploadInterrupted else AppError.Timeout)
                } catch (_: IOException) {
                    lastError = ApiResult.Failure(if (isUpload) AppError.UploadInterrupted else AppError.NoInternet)
                }
                if (attempt < maxAttempts) {
                    kotlinx.coroutines.delay(900L)
                }
            }
            result ?: return lastError ?: ApiResult.Failure(AppError.NoInternet)
        }

        return response.use { res ->
            val bodyString = try {
                res.body?.string().orEmpty()
            } catch (_: IOException) {
                return@use ApiResult.Failure(if (isUpload) AppError.UploadInterrupted else AppError.MalformedResponse)
            }

            when (res.code) {
                in 200..299 -> try {
                    ApiResult.Success(parser(bodyString))
                } catch (_: SecurityException) {
                    ApiResult.Failure(
                        AppError.Generic(
                            title = "Untrusted upload URL",
                            message = "Upload destination could not be verified as VirusTotal.",
                            canRetry = false
                        )
                    )
                } catch (_: SerializationException) {
                    ApiResult.Failure(AppError.MalformedResponse)
                } catch (_: Exception) {
                    ApiResult.Failure(AppError.MalformedResponse)
                }

                404 -> ApiResult.NotFound

                401 -> ApiResult.Failure(AppError.InvalidApiKey)

                403 -> ApiResult.Failure(AppError.Forbidden)

                429 -> {
                    val errorCode = parseErrorCode(bodyString)
                    if (errorCode.equals("QuotaExceededError", ignoreCase = true)) {
                        ApiResult.Failure(AppError.QuotaExhausted)
                    } else {
                        val retryAfter = res.header("Retry-After")?.toIntOrNull()
                        rateLimiter.recordRateLimited(retryAfter)
                        ApiResult.Failure(AppError.RateLimited(retryAfter ?: RateLimiter.DEFAULT_RETRY_AFTER_SEC))
                    }
                }

                413 -> ApiResult.Failure(
                    AppError.Generic(
                        title = "File too large",
                        message = "VirusTotal rejected the upload because it exceeded the size limit.",
                        canRetry = false
                    )
                )

                in 500..599 -> ApiResult.Failure(AppError.ServerError(res.code))

                else -> {
                    val msg = parseErrorMessage(bodyString)
                    ApiResult.Failure(
                        AppError.Generic(
                            title = "Request failed (HTTP ${res.code})",
                            message = msg ?: "VirusTotal could not complete this request.",
                            canRetry = res.code >= 500
                        )
                    )
                }
            }
        }
    }

    private fun parseErrorCode(body: String): String? = runCatching {
        json.decodeFromString(VtErrorResponse.serializer(), body).error?.code
    }.getOrNull()

    private fun parseErrorMessage(body: String): String? = runCatching {
        json.decodeFromString(VtErrorResponse.serializer(), body).error?.message
    }.getOrNull()?.take(200)

    private suspend fun Call.awaitCancellable(): Response = suspendCancellableCoroutine { cont ->
        cont.invokeOnCancellation {
            runCatching { cancel() }
        }
        enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (cont.isCancelled) return
                cont.resumeWithException(e)
            }

            override fun onResponse(call: Call, response: Response) {
                cont.resume(response)
            }
        })
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://www.virustotal.com/api/v3/"
        const val STANDARD_UPLOAD_LIMIT_BYTES = 32L * 1024L * 1024L // 32 MB
        const val MAX_UPLOAD_LIMIT_BYTES = 650L * 1024L * 1024L // 650 MB
    }
}

private class StreamingFileRequestBody(
    private val mediaType: MediaType,
    private val contentLengthBytes: Long,
    private val inputStreamProvider: () -> InputStream,
    private val onProgress: (bytesUploaded: Long, totalBytes: Long?) -> Unit
) : RequestBody() {

    override fun contentType(): MediaType = mediaType

    override fun contentLength(): Long = contentLengthBytes

    override fun isOneShot(): Boolean = true

    override fun writeTo(sink: BufferedSink) {
        val total = contentLengthBytes.takeIf { it > 0L }
        var uploaded = 0L
        var lastReported = 0L
        val buffer = ByteArray(DEFAULT_CHUNK_SIZE)

        inputStreamProvider().use { input ->
            val source = input.source()
            val okioBuffer = okio.Buffer()
            while (true) {
                val read = source.read(okioBuffer, buffer.size.toLong())
                if (read == -1L) break
                sink.write(okioBuffer, read)
                uploaded += read
                if (uploaded - lastReported >= PROGRESS_INTERVAL_BYTES) {
                    lastReported = uploaded
                    onProgress(uploaded, total)
                }
            }
            sink.flush()
        }
        onProgress(uploaded, total)
    }

    private companion object {
        const val DEFAULT_CHUNK_SIZE = 32 * 1024
        const val PROGRESS_INTERVAL_BYTES = 64 * 1024L
    }
}
