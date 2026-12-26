package dev.vira.app.utils

import android.Manifest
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
import dev.vira.app.domain.model.ScanVerdict

object ScanNotificationHelper {

    const val CHANNEL_ID_SCAN_COMPLETE = "vira_scan_complete"
    const val EXTRA_OPEN_REPORT_SHA256 = "dev.vira.app.EXTRA_OPEN_REPORT_SHA256"

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID_SCAN_COMPLETE,
            context.getString(R.string.notification_channel_scan_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.notification_channel_scan_description)
        }
        manager.createNotificationChannel(channel)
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
