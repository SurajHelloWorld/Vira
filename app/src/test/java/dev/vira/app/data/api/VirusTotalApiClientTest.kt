package dev.vira.app.data.api

import dev.vira.app.domain.model.AppError
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class VirusTotalApiClientTest {

    private lateinit var server: MockWebServer
    private lateinit var client: VirusTotalApiClient
    private lateinit var rateLimiter: RateLimiter

    @Before
    fun setup() {
        server = MockWebServer()
        server.start()
        rateLimiter = RateLimiter(maxPerMinute = 20, maxPerDay = 500)
        client = VirusTotalApiClient(
            baseUrl = server.url("/api/v3/").toString(),
            rateLimiter = rateLimiter,
            apiKeyProvider = { "test-api-key-value" },
            allowCustomUploadHostForTesting = true
        )
    }

    @After
    fun teardown() {
        server.shutdown()
    }

    @Test
    fun getFileReport_sendsApiKeyHeaderAndMaps404ToNotFound() = runTest {
        server.enqueue(MockResponse().setResponseCode(404).setBody("""{"error":{"code":"NotFoundError"}}"""))

        val result = client.getFileReport("a".repeat(64))
        assertEquals(ApiResult.NotFound, result)

        val request = server.takeRequest()
        assertEquals("test-api-key-value", request.getHeader("x-apikey"))
        assertEquals("/api/v3/files/${"a".repeat(64)}", request.path)
    }

    @Test
    fun getFileReport_maps401ToInvalidApiKeyNotNotFound() = runTest {
        server.enqueue(MockResponse().setResponseCode(401).setBody("""{"error":{"code":"WrongCredentialsError"}}"""))
        val result = client.getFileReport("b".repeat(64))
        assertEquals(ApiResult.Failure(AppError.InvalidApiKey), result)
    }

    @Test
    fun getFileReport_maps429WithRetryAfter() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(429)
                .setHeader("Retry-After", "45")
                .setBody("""{"error":{"code":"TooManyRequestsError"}}""")
        )
        val result = client.getFileReport("c".repeat(64))
        assertTrue(result is ApiResult.Failure)
        val err = (result as ApiResult.Failure).error
        assertTrue(err is AppError.RateLimited)
        assertEquals(45, (err as AppError.RateLimited).waitSeconds)
    }

    @Test
    fun getFileReport_maps500ToServerError() = runTest {
        server.enqueue(MockResponse().setResponseCode(503).setBody("unavailable"))
        val result = client.getFileReport("d".repeat(64))
        assertEquals(ApiResult.Failure(AppError.ServerError(503)), result)
    }

    @Test
    fun getFileReport_mapsMalformedJson() = runTest {
        server.enqueue(MockResponse().setResponseCode(200).setBody("{not valid json"))
        val result = client.getFileReport("e".repeat(64))
        assertEquals(ApiResult.Failure(AppError.MalformedResponse), result)
    }

    @Test
    fun isTrustedUploadUrl_acceptsOnlyHttpsVirusTotalHosts() {
        assertTrue(client.isTrustedUploadUrl("https://www.virustotal.com/_ah/upload/abc123"))
        assertTrue(client.isTrustedUploadUrl("https://upload.virustotal.com/api/v3/files"))
        assertFalse(client.isTrustedUploadUrl("http://www.virustotal.com/_ah/upload/abc123"))
        assertFalse(client.isTrustedUploadUrl("https://evil.example.com/upload"))
    }
}
