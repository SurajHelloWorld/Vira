package dev.vira.app.data.api

import dev.vira.app.domain.model.AppError
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

class RateLimiterTest {

    @Test
    fun acquirePermit_throwsQuotaExhaustedWhenDailyLimitReached() = runTest {
        val limiter = RateLimiter(maxPerMinute = 4, maxPerDay = 2, clockMs = { 100_000L })
        limiter.acquirePermit(maxWaitMs = 0L)
        limiter.acquirePermit(maxWaitMs = 0L)

        var caught: RateLimitException? = null
        try {
            limiter.acquirePermit(maxWaitMs = 0L)
        } catch (e: RateLimitException) {
            caught = e
        }
        assertEquals(AppError.QuotaExhausted, caught?.error)
    }

    @Test
    fun acquirePermit_throwsRateLimitedWhenMinuteWindowFull() = runTest {
        val limiter = RateLimiter(maxPerMinute = 2, maxPerDay = 500, clockMs = { 100_000L })
        limiter.acquirePermit(maxWaitMs = 0L)
        limiter.acquirePermit(maxWaitMs = 0L)

        var caught: RateLimitException? = null
        try {
            limiter.acquirePermit(maxWaitMs = 0L)
        } catch (e: RateLimitException) {
            caught = e
        }
        assertTrue(caught?.error is AppError.RateLimited)
    }

    @Test
    fun recordRateLimited_updatesWaitSeconds() = runTest {
        val limiter = RateLimiter(maxPerMinute = 4, maxPerDay = 500, clockMs = { 50_000L })
        limiter.recordRateLimited(30)
        assertEquals(30, limiter.currentWaitSeconds())
        assertTrue(limiter.state.value.isRateLimited)
    }

    @Test
    fun refreshState_clearsCooldownWhenTimeAdvances() = runTest {
        var now = 50_000L
        val limiter = RateLimiter(maxPerMinute = 4, maxPerDay = 500, clockMs = { now })
        limiter.recordRateLimited(30)
        assertEquals(30, limiter.state.value.retryAfterSeconds)

        now += 15_000L
        limiter.refreshState()
        assertEquals(15, limiter.state.value.retryAfterSeconds)

        now += 16_000L
        limiter.refreshState()
        assertEquals(0, limiter.state.value.retryAfterSeconds)
        assertEquals(false, limiter.state.value.isRateLimited)
    }

    @Test
    fun deduplicate_runsSingleRequestForConcurrentIdenticalKeys() = runTest {
        val limiter = RateLimiter()
        val calls = AtomicInteger(0)

        val results = listOf(
            async {
                limiter.deduplicate("file:abc") {
                    delay(50)
                    calls.incrementAndGet()
                    "report-data"
                }
            },
            async {
                limiter.deduplicate("file:abc") {
                    delay(50)
                    calls.incrementAndGet()
                    "report-data"
                }
            }
        ).awaitAll()

        assertEquals(1, calls.get())
        assertEquals(listOf("report-data", "report-data"), results)
    }
}
