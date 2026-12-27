package dev.vira.app.utils

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import dev.vira.app.utils.HashUtils.sanitizeFileName
import java.io.FileNotFoundException

data class FileMetadata(
    val uri: Uri,
    val displayName: String,
    val sizeBytes: Long?,
    val mimeType: String?
)

object FileMetadataReader {

    /**
     * Safely reads display name, byte size, and MIME type from an untrusted content URI.
     * Resilient against OEM/third-party FileProviders that reject column projections or
     * return null / throw on openAssetFileDescriptor().
     */
    fun read(contentResolver: ContentResolver, uri: Uri): Result<FileMetadata> {
        return try {
            var rawName: String? = null
            var rawSize: Long? = null

            // Metadata query is best-effort: some ContentProviders throw on OpenableColumns projection.
            runCatching {
                contentResolver.query(
                    uri,
                    arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                    null,
                    null,
                    null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (nameIdx >= 0 && !cursor.isNull(nameIdx)) {
                            rawName = cursor.getString(nameIdx)
                        }
                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                            val size = cursor.getLong(sizeIdx)
                            if (size >= 0L) rawSize = size
                        }
                    }
                }
            }

            if (rawName.isNullOrBlank()) {
                rawName = uri.lastPathSegment
            }

            val mimeType = runCatching { contentResolver.getType(uri) }.getOrNull()

            // Try AssetFileDescriptor first to capture length when SIZE column is absent.
            var streamVerified = false
            val afdResult = runCatching {
                contentResolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                    if (rawSize == null && afd.length >= 0L) {
                        rawSize = afd.length
                    }
                    streamVerified = true
                }
            }

            // Fall back directly to openInputStream if AFD returned null or threw (common on virtual/pipe URIs).
            if (!streamVerified || afdResult.isFailure) {
                contentResolver.openInputStream(uri)?.use {
                    streamVerified = true
                } ?: return Result.failure(
                    afdResult.exceptionOrNull() ?: FileNotFoundException("Unable to open shared file stream")
                )
            }

            Result.success(
                FileMetadata(
                    uri = uri,
                    displayName = sanitizeFileName(rawName),
                    sizeBytes = rawSize,
                    mimeType = mimeType?.takeIf { it.isNotBlank() }
                )
            )
        } catch (e: SecurityException) {
            Result.failure(e)
        } catch (e: FileNotFoundException) {
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
