package dev.vira.app.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import dev.vira.app.ViraApp
import dev.vira.app.domain.model.ScanStage
import dev.vira.app.utils.ScanNotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Lightweight, on-demand dataSync foreground service that keeps hashing, uploads,
 * and VirusTotal analysis polling alive when the user leaves Vira or turns off
 * the screen. Starts only during active scans and stops immediately when idle.
 */
class ScanForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var observerJob: Job? = null
    private var lastUpdateMs = 0L
    private var lastStage: ScanStage? = null
    private var lastStatusDetail: String = ""

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val app = application as ViraApp

        if (intent?.action == ACTION_CANCEL) {
            app.scanManager.cancelScan()
            stopCleanly()
            return START_NOT_STICKY
        }

        // Always promote immediately to satisfy Android 12+/14+ startForeground timing guarantees.
        val currentState = app.scanManager.state.value
        val promoted = runCatching {
            val notification = ScanNotificationHelper.buildProgressNotification(this, currentState)
            val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            } else {
                0
            }
            ServiceCompat.startForeground(
                this,
                ScanNotificationHelper.NOTIFICATION_ID_PROGRESS,
                notification,
                fgsType
            )
            true
        }.getOrDefault(false)

        if (!promoted || !currentState.isActive) {
            stopCleanly()
            return START_NOT_STICKY
        }

        isRunning = true
        lastStage = currentState.stage
        lastStatusDetail = currentState.statusDetail
        lastUpdateMs = System.currentTimeMillis()

        if (observerJob?.isActive != true) {
            observerJob = serviceScope.launch {
                app.scanManager.state.collectLatest { state ->
                    if (!state.isActive) {
                        stopCleanly()
                        return@collectLatest
                    }
                    val now = System.currentTimeMillis()
                    val stageChanged = state.stage != lastStage
                    val detailChanged = state.statusDetail != lastStatusDetail
                    if (stageChanged || detailChanged || now - lastUpdateMs >= PROGRESS_THROTTLE_MS) {
                        lastStage = state.stage
                        lastStatusDetail = state.statusDetail
                        lastUpdateMs = now
                        ScanNotificationHelper.updateProgressNotification(this@ScanForegroundService, state)
                    }
                }
            }
        }

        return START_NOT_STICKY
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        // Android 15+ dataSync runtime limit safety: stop cleanly before the OS kills the process.
        stopCleanly()
    }

    override fun onDestroy() {
        isRunning = false
        observerJob?.cancel()
        observerJob = null
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun stopCleanly() {
        isRunning = false
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    companion object {
        const val ACTION_START = "dev.vira.app.action.SCAN_FGS_START"
        const val ACTION_CANCEL = "dev.vira.app.action.SCAN_FGS_CANCEL"
        private const val PROGRESS_THROTTLE_MS = 500L

        @Volatile
        var isRunning: Boolean = false
            private set

        /**
         * Safely requests foreground promotion for an active scan.
         * Returns false if the platform disallowed starting a foreground service right now
         * (e.g., ForegroundServiceStartNotAllowedException).
         */
        fun start(context: Context): Boolean {
            return runCatching {
                val intent = Intent(context, ScanForegroundService::class.java).apply {
                    action = ACTION_START
                }
                ContextCompat.startForegroundService(context, intent)
                true
            }.getOrDefault(false)
        }
    }
}
