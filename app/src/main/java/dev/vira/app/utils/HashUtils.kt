package dev.vira.app.utils

import dev.vira.app.domain.model.HashType
import kotlinx.coroutines.ensureActive
import java.io.InputStream
import java.security.MessageDigest
import java.text.DecimalFormat
import kotlin.coroutines.coroutineContext

object HashUtils {

    private const val STREAM_BUFFER_SIZE = 64 * 1024 // 64 KB buffered streaming
    private val HEX_CHARS = "0123456789abcdef".toCharArray()
    private val HEX_REGEX = Regex("^[0-9a-fA-F]+$")

    /**
     * Identifies the hash type if [input] is a valid hex-encoded MD5, SHA-1, or SHA-256 hash.
     */
    fun detectHashType(input: String): HashType? {
        val normalized = normalizeHash(input)
        if (!HEX_REGEX.matches(normalized)) return null
        return when (normalized.length) {
            64 -> HashType.SHA256
            40 -> HashType.SHA1
            32 -> HashType.MD5
            else -> null
        }
    }

    fun normalizeHash(input: String): String =
        input.trim().replace(" ", "").replace("\n", "").replace("\r", "").lowercase()

    /**
     * Calculates SHA-256 of [inputStream] using a fixed-size buffer off the main thread.
     * Supports cooperative coroutine cancellation and reports real bytes read.
     */
    suspend fun sha256(
        inputStream: InputStream,
        totalBytes: Long? = null,
        onProgress: ((bytesRead: Long, totalBytes: Long?) -> Unit)? = null
    ): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(STREAM_BUFFER_SIZE)
        var bytesReadTotal = 0L
        var lastReportedBytes = 0L

        while (true) {
            coroutineContext.ensureActive()
            val read = inputStream.read(buffer)
            if (read <= 0) break
            digest.update(buffer, 0, read)
            bytesReadTotal += read

            // Throttle progress callbacks to ~256 KB increments for smooth UI
            if (onProgress != null && bytesReadTotal - lastReportedBytes >= 256 * 1024) {
                lastReportedBytes = bytesReadTotal
                onProgress(bytesReadTotal, totalBytes)
            }
        }

        onProgress?.invoke(bytesReadTotal, totalBytes)
        return digest.digest().toHexString()
    }

    fun sha256(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256")
        return digest.digest(bytes).toHexString()
    }

    fun ByteArray.toHexString(): String {
        val chars = CharArray(size * 2)
        for (i in indices) {
            val v = this[i].toInt() and 0xFF
            chars[i * 2] = HEX_CHARS[v ushr 4]
            chars[i * 2 + 1] = HEX_CHARS[v and 0x0F]
        }
        return String(chars)
    }

    /**
     * Sanitizes untrusted display names from content providers or share intents.
     * Strips path separators and control characters and caps length.
     */
    fun sanitizeFileName(raw: String?): String {
        if (raw.isNullOrBlank()) return "Unknown file"
        val base = raw
            .replace('\\', '/')
            .substringAfterLast('/')
            .replace(Regex("[\\p{Cntrl}]"), "")
            .trim()
        return when {
            base.isEmpty() || base == "." || base == ".." -> "Unknown file"
            base.length > 180 -> base.take(180)
            else -> base
        }
    }

    fun formatBytes(bytes: Long?): String {
        if (bytes == null || bytes < 0L) return "Unknown size"
        if (bytes < 1024L) return "$bytes B"
        val units = arrayOf("KB", "MB", "GB", "TB")
        var value = bytes.toDouble()
        var unitIdx = -1
        while (value >= 1024.0 && unitIdx < units.lastIndex) {
            value /= 1024.0
            unitIdx++
        }
        val df = if (value >= 100.0) DecimalFormat("#,##0") else DecimalFormat("#,##0.#")
        return "${df.format(value)} ${units[unitIdx]}"
    }
}
