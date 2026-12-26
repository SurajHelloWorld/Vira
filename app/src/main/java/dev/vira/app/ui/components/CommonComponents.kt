package dev.vira.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.vira.app.domain.model.DetectionStats
import dev.vira.app.domain.model.RateLimitState
import dev.vira.app.domain.model.ScanVerdict
import dev.vira.app.ui.theme.ViraThemeTokens

fun fileIconForName(fileName: String): ImageVector {
    val ext = fileName.substringAfterLast('.', "").lowercase()
    return when (ext) {
        "apk", "xapk", "apkm", "aab", "dex" -> Icons.Outlined.Android
        "zip", "rar", "7z", "tar", "gz", "xz" -> Icons.Outlined.Archive
        "pdf" -> Icons.Outlined.PictureAsPdf
        "doc", "docx", "txt", "md", "rtf", "odt" -> Icons.Outlined.Description
        "jpg", "jpeg", "png", "webp", "gif", "svg", "bmp" -> Icons.Outlined.Image
        "mp3", "wav", "flac", "ogg", "m4a" -> Icons.Outlined.AudioFile
        "sh", "py", "js", "ts", "kt", "java", "xml", "json", "ps1", "bat", "cmd" -> Icons.Outlined.Code
        else -> Icons.Outlined.InsertDriveFile
    }
}

@Composable
fun verdictAccentColor(verdict: ScanVerdict): Color {
    val semantic = ViraThemeTokens.semantic
    return when (verdict) {
        ScanVerdict.CLEAN -> semantic.positive
        ScanVerdict.SUSPICIOUS -> semantic.warning
        ScanVerdict.MALICIOUS -> semantic.threat
        ScanVerdict.INCOMPLETE, ScanVerdict.NOT_FOUND -> MaterialTheme.colorScheme.onSurfaceVariant
    }
}

@Composable
fun verdictContainerColor(verdict: ScanVerdict): Color {
    val semantic = ViraThemeTokens.semantic
    return when (verdict) {
        ScanVerdict.CLEAN -> semantic.positiveContainer
        ScanVerdict.SUSPICIOUS -> semantic.warningContainer
        ScanVerdict.MALICIOUS -> semantic.threatContainer
        ScanVerdict.INCOMPLETE, ScanVerdict.NOT_FOUND -> semantic.neutralContainer
    }
}

fun verdictIcon(verdict: ScanVerdict): ImageVector = when (verdict) {
    ScanVerdict.CLEAN -> Icons.Outlined.CheckCircle
    ScanVerdict.SUSPICIOUS -> Icons.Outlined.WarningAmber
    ScanVerdict.MALICIOUS -> Icons.Outlined.ErrorOutline
    ScanVerdict.INCOMPLETE, ScanVerdict.NOT_FOUND -> Icons.Outlined.HourglassTop
}

fun verdictHeadline(stats: DetectionStats): String = when (stats.verdict) {
    ScanVerdict.CLEAN -> "No threats detected by reporting engines"
    ScanVerdict.SUSPICIOUS -> if (stats.suspicious == 1) {
        "1 engine flagged this file as suspicious"
    } else {
        "${stats.suspicious} engines flagged this file as suspicious"
    }
    ScanVerdict.MALICIOUS -> if (stats.malicious == 1) {
        "1 engine flagged this file as malicious"
    } else {
        "${stats.malicious} engines flagged this file as malicious"
    }
    ScanVerdict.INCOMPLETE -> "Analysis incomplete"
    ScanVerdict.NOT_FOUND -> "No existing report"
}

@Composable
fun DetectionRatioBadge(stats: DetectionStats, modifier: Modifier = Modifier) {
    val verdict = stats.verdict
    val accent = verdictAccentColor(verdict)
    val bg = verdictContainerColor(verdict)
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(10.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = verdictIcon(verdict),
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = if (stats.reportingEnginesCount > 0) stats.ratioText else "—",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = accent
            )
        }
    }
}

@Composable
fun DetectionRingIndicator(
    stats: DetectionStats,
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier,
    ringSize: Dp = 176.dp,
    strokeWidth: Dp = 12.dp
) {
    val verdict = stats.verdict
    val accent = verdictAccentColor(verdict)
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest

    val rawSweep = if (stats.reportingEnginesCount > 0) {
        if (stats.flaggedCount == 0) 1f
        else (stats.flaggedCount.toFloat() / stats.reportingEnginesCount.toFloat()).coerceIn(0.05f, 1f)
    } else 0f

    val sweepFraction by animateFloatAsState(
        targetValue = rawSweep,
        animationSpec = tween(
            durationMillis = if (animationsEnabled) 700 else 0,
            easing = FastOutSlowInEasing
        ),
        label = "detection_ring"
    )

    Box(
        modifier = modifier.size(ringSize),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(size.width - strokePx, size.height - strokePx)
            val topLeft = Offset(inset, inset)

            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            if (sweepFraction > 0f) {
                drawArc(
                    color = accent,
                    startAngle = -90f,
                    sweepAngle = 360f * sweepFraction,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            Icon(
                imageVector = verdictIcon(verdict),
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.size(4.dp))
            Text(
                text = if (stats.reportingEnginesCount > 0) stats.ratioText else "N/A",
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = when (verdict) {
                    ScanVerdict.CLEAN -> "clean"
                    ScanVerdict.SUSPICIOUS -> "suspicious"
                    ScanVerdict.MALICIOUS -> "flagged"
                    ScanVerdict.INCOMPLETE -> "incomplete"
                    ScanVerdict.NOT_FOUND -> "unknown"
                },
                style = MaterialTheme.typography.labelMedium,
                color = accent
            )
        }
    }
}

@Composable
fun RateLimitBanner(
    rateLimitState: RateLimitState,
    modifier: Modifier = Modifier
) {
    if (!rateLimitState.isRateLimited) return
    val semantic = ViraThemeTokens.semantic
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(semantic.warningContainer, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Outlined.HourglassTop,
            contentDescription = null,
            tint = semantic.warning,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = "Rate limit active — next VirusTotal request in ${rateLimitState.retryAfterSeconds}s",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
