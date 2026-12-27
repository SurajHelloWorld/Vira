package dev.vira.app.data.api

import dev.vira.app.domain.model.AppError
import dev.vira.app.domain.model.RateLimitState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate
import java.time.ZoneOffset

/**
 * Centralized scheduler for the VirusTotal Public API limits:
 * - 4 requests per minute
 * - 500 requests per day
 *
 * All lookups, uploads, polling requests, and rescans share this single instance.
 * Also supports HTTP 429 cooldowns (with Retry-After) and request deduplication.
 */
class RateLimiter(
    private val maxPerMinute: Int = 4,
    private val maxPerDay: Int = 500,
    private val clockMs: () -> Long = System::currentTimeMillis,
    private val todayKey: () -> String = { LocalDate.now(ZoneOffset.UTC).toString() },
    private val tickerScope: CoroutineScope? = null,
    private val onUsageUpdated: ((dateKey: String, dailyCount: Int) -> Unit)? = null
) {
    private val mutex = Mutex()
    private val recentMinuteTimestamps = ArrayDeque<Long>()
    private var currentDayKey: String = todayKey()
    private var dailyRequestCount: Int = 0
    private var serverCooldownUntilMs: Long = 0L
    private var countdownJob: Job? = null

    private val inFlightMutex = Mutex()
    private val inFlightRequests = mutableMapOf<String, CompletableDeferred<Any?>>()

    private val _state = MutableStateFlow(
        RateLimitState(maxPerMinute = maxPerMinute, maxPerDay = maxPerDay)
    )
    val state: StateFlow<RateLimitState> = _state.asStateFlow()

    suspend fun restoreDailyUsage(savedDateKey: String, savedCount: Int) {
        mutex.withLock {
            val today = todayKey()
            if (savedDateKey == today) {
                currentDayKey = today
                dailyRequestCount = savedCount.coerceAtLeast(0)
            } else {
                currentDayKey = today
                dailyRequestCount = 0
            }
            updateStateLocked(clockMs())
        }
    }

    /**
     * Checks whether a request can proceed right now or waits if only the per-minute
     * window is full. Throws [RateLimitException] if daily quota is exhausted or if
     * the server explicitly asked us to wait longer than [maxWaitMs].
     */
    suspend fun acquirePermit(maxWaitMs: Long = 65_000L) {
        while (true) {
            val waitMs: Long = mutex.withLock {
                val now = clockMs()
                rollDayIfNeededLocked()
                pruneMinuteWindowLocked(now)

                if (dailyRequestCount >= maxPerDay) {
                    updateStateLocked(now)
                    throw RateLimitException(AppError.QuotaExhausted)
                }

                val serverWait = (serverCooldownUntilMs - now).coerceAtLeast(0L)
                if (serverWait > 0L) {
                    updateStateLocked(now)
                    if (serverWait > maxWaitMs) {
                        val secs = ((serverWait + 999) / 1000).toInt()
                        throw RateLimitException(AppError.RateLimited(secs))
                    }
                    serverWait
                } else if (recentMinuteTimestamps.size >= maxPerMinute) {
                    val oldest = recentMinuteTimestamps.first()
                    val windowWait = (oldest + MINUTE_MS - now).coerceAtLeast(250L)
                    updateStateLocked(now)
                    if (windowWait > maxWaitMs) {
                        val secs = ((windowWait + 999) / 1000).toInt()
                        throw RateLimitException(AppError.RateLimited(secs))
                    }
                    windowWait
                } else {
                    recentMinuteTimestamps.addLast(now)
                    dailyRequestCount++
                    onUsageUpdated?.invoke(currentDayKey, dailyRequestCount)
                    updateStateLocked(now)
                    0L
                }
            }

            if (waitMs <= 0L) return

            // Tick down the visible countdown smoothly while waiting
            var remaining = waitMs
            while (remaining > 0L) {
                val chunk = minOf(remaining, 1_000L)
                delay(chunk)
                remaining -= chunk
                mutex.withLock {
                    updateStateLocked(clockMs())
                }
            }
        }
    }

    /**
     * Records a server-issued HTTP 429 cooldown with optional Retry-After seconds.
     */
    suspend fun recordRateLimited(retryAfterSeconds: Int?) {
        val waitSec = (retryAfterSeconds ?: DEFAULT_RETRY_AFTER_SEC).coerceIn(5, 300)
        mutex.withLock {
            val now = clockMs()
            serverCooldownUntilMs = maxOf(serverCooldownUntilMs, now + waitSec * 1_000L)
            updateStateLocked(now)
        }
    }

    /**
     * Deduplicates concurrent identical requests (e.g., rapid double taps or
     * configuration changes) so only one API request is sent over the network.
     */
    @Suppress("UNCHECKED_CAST")
    suspend fun <T> deduplicate(key: String, block: suspend () -> T): T {
        val (deferred, isOwner) = inFlightMutex.withLock {
            val existing = inFlightRequests[key]
            if (existing != null) {
                existing to false
            } else {
                val created = CompletableDeferred<Any?>()
                inFlightRequests[key] = created
                created to true
            }
        }

        if (!isOwner) {
            return deferred.await() as T
        }

        return try {
            val result = block()
            deferred.complete(result)
            result
        } catch (t: Throwable) {
            deferred.completeExceptionally(t)
            throw t
        } finally {
            inFlightMutex.withLock {
                if (inFlightRequests[key] === deferred) {
                    inFlightRequests.remove(key)
                }
            }
        }
    }

    suspend fun refreshState() {
        mutex.withLock {
            val now = clockMs()
            rollDayIfNeededLocked()
            pruneMinuteWindowLocked(now)
            updateStateLocked(now)
        }
    }

    suspend fun currentWaitSeconds(): Int = mutex.withLock {
        val now = clockMs()
        pruneMinuteWindowLocked(now)
        computeWaitSecondsLocked(now)
    }

    private fun rollDayIfNeededLocked() {
        val today = todayKey()
        if (currentDayKey != today) {
            currentDayKey = today
            dailyRequestCount = 0
        }
    }

    private fun pruneMinuteWindowLocked(now: Long) {
        val cutoff = now - MINUTE_MS
        while (recentMinuteTimestamps.isNotEmpty() && recentMinuteTimestamps.first() <= cutoff) {
            recentMinuteTimestamps.removeFirst()
        }
    }

    private fun computeWaitSecondsLocked(now: Long): Int {
        val serverWaitMs = (serverCooldownUntilMs - now).coerceAtLeast(0L)
        val minuteWaitMs = if (recentMinuteTimestamps.size >= maxPerMinute) {
            (recentMinuteTimestamps.first() + MINUTE_MS - now).coerceAtLeast(0L)
        } else 0L
        val maxWait = maxOf(serverWaitMs, minuteWaitMs)
        return if (maxWait <= 0L) 0 else ((maxWait + 999L) / 1000L).toInt()
    }

    private fun updateStateLocked(now: Long) {
        val waitSecs = computeWaitSecondsLocked(now)
        _state.value = RateLimitState(
            requestsInLastMinute = recentMinuteTimestamps.size,
            requestsToday = dailyRequestCount,
            maxPerMinute = maxPerMinute,
            maxPerDay = maxPerDay,
            retryAfterSeconds = waitSecs
        )
        if (waitSecs > 0) {
            ensureCountdownTickerLocked()
        }
    }

    private fun ensureCountdownTickerLocked() {
        val scope = tickerScope ?: return
        if (countdownJob?.isActive == true) return
        countdownJob = scope.launch {
            while (true) {
                delay(1_000L)
                val keepGoing = mutex.withLock {
                    val now = clockMs()
                    rollDayIfNeededLocked()
                    pruneMinuteWindowLocked(now)
                    val waitSecs = computeWaitSecondsLocked(now)
                    _state.value = RateLimitState(
                        requestsInLastMinute = recentMinuteTimestamps.size,
                        requestsToday = dailyRequestCount,
                        maxPerMinute = maxPerMinute,
                        maxPerDay = maxPerDay,
                        retryAfterSeconds = waitSecs
                    )
                    if (waitSecs <= 0) {
                        countdownJob = null
                        false
                    } else true
                }
                if (!keepGoing) break
            }
        }
    }

    companion object {
        const val MINUTE_MS = 60_000L
        const val DEFAULT_RETRY_AFTER_SEC = 60
    }
}

class RateLimitException(val error: AppError) : Exception(error.message)
