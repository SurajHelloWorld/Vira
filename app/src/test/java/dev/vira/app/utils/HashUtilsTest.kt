package dev.vira.app.utils

import dev.vira.app.domain.model.HashType
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream

class HashUtilsTest {

    @Test
    fun sha256_matchesKnownVector() = runTest {
        val input = "hello world".toByteArray(Charsets.UTF_8)
        val hash = HashUtils.sha256(ByteArrayInputStream(input), input.size.toLong())
        assertEquals(
            "b94d27b9934d3e08a52e52d7da7dabfac484efe37a5380ee9088f7ace2efcde9",
            hash
        )
    }

    @Test
    fun sha256_emptyInputMatchesKnownVector() = runTest {
        val hash = HashUtils.sha256(ByteArrayInputStream(ByteArray(0)), 0L)
        assertEquals(
            "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
            hash
        )
    }

    @Test
    fun sha256_reportsProgressForLargeStream() = runTest {
        val data = ByteArray(600 * 1024) { 0x42 }
        val progressUpdates = mutableListOf<Long>()
        val hash = HashUtils.sha256(
            inputStream = ByteArrayInputStream(data),
            totalBytes = data.size.toLong(),
            onProgress = { bytesRead, _ -> progressUpdates.add(bytesRead) }
        )
        assertEquals(64, hash.length)
        assertTrue(progressUpdates.isNotEmpty())
        assertEquals(data.size.toLong(), progressUpdates.last())
    }

    @Test
    fun detectHashType_identifiesSha256Sha1Md5AndRejectsInvalid() {
        assertEquals(HashType.SHA256, HashUtils.detectHashType("a".repeat(64)))
        assertEquals(HashType.SHA256, HashUtils.detectHashType("  ${"A".repeat(64)}\n"))
        assertEquals(HashType.SHA1, HashUtils.detectHashType("b".repeat(40)))
        assertEquals(HashType.MD5, HashUtils.detectHashType("c".repeat(32)))
        assertNull(HashUtils.detectHashType("g".repeat(64)))
        assertNull(HashUtils.detectHashType("12345"))
        assertNull(HashUtils.detectHashType(""))
    }

    @Test
    fun sanitizeFileName_stripsTraversalAndControlCharacters() {
        assertEquals("payload.apk", HashUtils.sanitizeFileName("../../download/payload.apk"))
        assertEquals("doc.pdf", HashUtils.sanitizeFileName("C:\\Temp\\doc.pdf"))
        assertEquals("testfile.txt", HashUtils.sanitizeFileName("test\u0000file.txt"))
        assertEquals("Unknown file", HashUtils.sanitizeFileName("   "))
        assertEquals("Unknown file", HashUtils.sanitizeFileName(".."))
        assertEquals(180, HashUtils.sanitizeFileName("x".repeat(250)).length)
    }

    @Test
    fun formatBytes_formatsSensibly() {
        assertEquals("Unknown size", HashUtils.formatBytes(null))
        assertEquals("512 B", HashUtils.formatBytes(512L))
        assertEquals("1.5 KB", HashUtils.formatBytes(1536L))
        assertEquals("2 MB", HashUtils.formatBytes(2L * 1024L * 1024L))
    }
}
