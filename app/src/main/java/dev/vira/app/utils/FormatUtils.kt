package dev.vira.app.utils

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object FormatUtils {

    private val dateTimeFormatter = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.getDefault())
    private val dateFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault())

    fun formatEpochSeconds(epochSec: Long?): String {
        if (epochSec == null || epochSec <= 0L) return "Unknown"
        val instant = Instant.ofEpochSecond(epochSec)
        return dateTimeFormatter.format(instant.atZone(ZoneId.systemDefault()))
    }

    fun formatEpochMillis(epochMs: Long): String {
        val instant = Instant.ofEpochMilli(epochMs)
        return dateTimeFormatter.format(instant.atZone(ZoneId.systemDefault()))
    }

    fun formatDateOnly(epochSec: Long?): String {
        if (epochSec == null || epochSec <= 0L) return "Unknown"
        val instant = Instant.ofEpochSecond(epochSec)
        return dateFormatter.format(instant.atZone(ZoneId.systemDefault()))
    }

    fun formatRelativeAge(epochMs: Long, nowMs: Long = System.currentTimeMillis()): String {
        val deltaSec = ((nowMs - epochMs) / 1000L).coerceAtLeast(0L)
        return when {
            deltaSec < 60L -> "Just now"
            deltaSec < 3600L -> "${deltaSec / 60L}m ago"
            deltaSec < 86_400L -> "${deltaSec / 3600L}h ago"
            deltaSec < 7L * 86_400L -> "${deltaSec / 86_400L}d ago"
            else -> formatEpochMillis(epochMs)
        }
    }
}
