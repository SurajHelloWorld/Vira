package dev.vira.app.utils

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import dev.vira.app.MainActivity
import dev.vira.app.R
import dev.vira.app.domain.model.FileReport
import dev.vira.app.domain.model.ScanStage
import dev.vira.app.domain.model.ScanVerdict
import dev.vira.app.domain.usecase.ScanSessionState
import dev.vira.app.service.ScanForegroundService

object ScanNotificationHelper {

    const val CHANNEL_ID_SCAN_COMPLETE = "vira_scan_complete"
    const val CHANNEL_ID_SCAN_PROGRESS = "vira_scan_progress"
    const val NOTIFICATION_ID_PROGRESS = 1001
    const val NOTIFICATION_ID_UPLOAD_CONFIRM = 1002
    const val EXTRA_OPEN_REPORT_SHA256 = "dev.vira.app.EXTRA_OPEN_REPORT_SHA256"
    const val EXTRA_OPEN_SCAN_SCREEN = "dev.vira.app.EXTRA_OPEN_SCAN_SCREEN"

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val completeChannel = NotificationChannel(
            CHANNEL_ID_SCAN_COMPLETE,
            context.getString(R.string.notification_channel_scan_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.notification_channel_scan_description)
        }
        manager.createNotificationChannel(completeChannel)

        val progressChannel = NotificationChannel(
            CHANNEL_ID_SCAN_PROGRESS,
            context.getString(R.string.notification_channel_scan_progress_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.notification_channel_scan_progress_description)
            setShowBadge(false)
            enableVibration(false)
            setSound(null, null)
        }
        manager.createNotificationChannel(progressChannel)
    }

    fun canPostNotifications(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun buildProgressNotification(context: Context, state: ScanSessionState): Notification {
        ensureChannel(context)

        val title = when (state.stage) {
            ScanStage.READING_FILE -> "Reading file…"
            ScanStage.CALCULATING_HASH -> "Calculating SHA-256…"
            ScanStage.CHECKING_REPORT -> "Checking VirusTotal…"
            ScanStage.UPLOADING -> "Uploading to VirusTotal…"
            ScanStage.QUEUED -> "Queued on VirusTotal…"
            ScanStage.ANALYSING -> "Analysing file…"
            ScanStage.RETRIEVING_RESULTS -> "Retrieving report…"
            else -> "Scanning file…"
        }

        val detail = buildString {
            append(state.fileName.ifBlank { "Preparing file…" })
            val partialReporting = state.partialStats?.reportingEnginesCount ?: 0
            if (state.stage == ScanStage.ANALYSING && partialReporting > 0) {
                append(" · $partialReporting engines reported")
            } else if (state.statusDetail.isNotBlank() && state.statusDetail.startsWith("Reconnecting")) {
                append(" · Reconnecting…")
            }
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_SCAN_SCREEN, true)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID_PROGRESS,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cancelIntent = Intent(context, ScanForegroundService::class.java).apply {
            action = ScanForegroundService.ACTION_CANCEL
        }
        val cancelPendingIntent = PendingIntent.getService(
            context,
            NOTIFICATION_ID_PROGRESS + 100,
            cancelIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val fraction = state.progressFraction
        val builder = NotificationCompat.Builder(context, CHANNEL_ID_SCAN_PROGRESS)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(title)
            .setContentText(detail)
            .setContentIntent(contentPendingIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .addAction(0, "Cancel", cancelPendingIntent)

        if (fraction != null) {
            builder.setProgress(100, (fraction * 100).toInt().coerceIn(0, 100), false)
        } else {
            builder.setProgress(0, 0, true)
        }

        return builder.build()
    }

    fun updateProgressNotification(context: Context, state: ScanSessionState) {
        if (!canPostNotifications(context)) return
        runCatching {
            NotificationManagerCompat.from(context)
                .notify(NOTIFICATION_ID_PROGRESS, buildProgressNotification(context, state))
        }
    }

    fun notifyUploadConfirmationNeeded(context: Context, fileName: String) {
        if (!canPostNotifications(context)) return
        ensureChannel(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_SCAN_SCREEN, true)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID_UPLOAD_CONFIRM,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID_SCAN_COMPLETE)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle("Confirmation needed to upload")
            .setContentText("No existing report for $fileName")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("VirusTotal has no report for $fileName. Tap to review and confirm upload or cancel.")
            )
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_UPLOAD_CONFIRM, notification)
        }
    }

    fun notifyScanComplete(context: Context, report: FileReport) {
        if (!canPostNotifications(context)) return
        ensureChannel(context)

        val title = when (report.stats.verdict) {
            ScanVerdict.MALICIOUS -> "${report.stats.ratioText} — Malicious detections"
            ScanVerdict.SUSPICIOUS -> "${report.stats.ratioText} — Suspicious detections"
            ScanVerdict.CLEAN -> "${report.stats.ratioText} — No threats detected"
            ScanVerdict.INCOMPLETE -> "Analysis incomplete"
            ScanVerdict.NOT_FOUND -> "No existing report"
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_REPORT_SHA256, report.sha256)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            report.sha256.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID_SCAN_COMPLETE)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(title)
            .setContentText(report.fileName)
            .setStyle(NotificationCompat.BigTextStyle().bigText("${report.fileName}\nTap to view the full VirusTotal report."))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(report.sha256.hashCode(), notification)
        }
    }
}
