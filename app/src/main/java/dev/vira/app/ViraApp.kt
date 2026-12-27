package dev.vira.app

import android.app.Application
import dev.vira.app.data.api.RateLimiter
import dev.vira.app.data.api.VirusTotalApiClient
import dev.vira.app.data.database.ViraDatabase
import dev.vira.app.data.preferences.UserPreferencesRepository
import dev.vira.app.data.repository.ScanRepository
import dev.vira.app.data.security.ApiKeyStore
import dev.vira.app.utils.NetworkMonitor
import dev.vira.app.utils.ScanNotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Lightweight manual dependency container for Vira.
 * Avoids heavy DI code generation for faster cold launch and smaller APK size.
 */
class ViraApp : Application() {

    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var apiKeyStore: ApiKeyStore
        private set

    lateinit var preferences: UserPreferencesRepository
        private set

    lateinit var rateLimiter: RateLimiter
        private set

    lateinit var apiClient: VirusTotalApiClient
        private set

    lateinit var database: ViraDatabase
        private set

    lateinit var scanRepository: ScanRepository
        private set

    lateinit var scanManager: dev.vira.app.domain.usecase.ScanManager
        private set

    lateinit var networkMonitor: NetworkMonitor
        private set

    val isForeground = kotlinx.coroutines.flow.MutableStateFlow(false)

    var isAppInForeground: Boolean
        get() = isForeground.value
        set(value) {
            isForeground.value = value
        }

    override fun onCreate() {
        super.onCreate()
        apiKeyStore = ApiKeyStore(this)
        preferences = UserPreferencesRepository(this)
        networkMonitor = NetworkMonitor(this)
        database = ViraDatabase.getInstance(this)

        rateLimiter = RateLimiter(
            tickerScope = applicationScope,
            onUsageUpdated = { dateKey, count ->
                applicationScope.launch {
                    preferences.saveApiUsage(dateKey, count)
                }
            }
        )

        apiClient = VirusTotalApiClient(
            rateLimiter = rateLimiter,
            apiKeyProvider = { apiKeyStore.getApiKey() }
        )

        scanRepository = ScanRepository(
            apiClient = apiClient,
            rateLimiter = rateLimiter,
            historyDao = database.scanHistoryDao(),
            preferences = preferences
        )

        scanManager = dev.vira.app.domain.usecase.ScanManager(this)

        ScanNotificationHelper.ensureChannel(this)

        applicationScope.launch {
            val saved = preferences.current()
            rateLimiter.restoreDailyUsage(saved.apiUsageDateKey, saved.apiUsageDailyCount)
            scanRepository.pruneExpiredHistory()
        }
    }

    fun clearTemporaryFiles(): Long {
        var bytesCleared = 0L
        cacheDir.walkBottomUp().forEach { file ->
            if (file != cacheDir && file.isFile) {
                bytesCleared += file.length()
                runCatching { file.delete() }
            }
        }
        return bytesCleared
    }
}
