package dev.vira.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.vira.app.R
import dev.vira.app.data.repository.HistorySummary
import dev.vira.app.domain.model.DetectionStats
import dev.vira.app.domain.model.RateLimitState
import dev.vira.app.domain.model.ScanVerdict
import dev.vira.app.ui.glass.LiquidGlassConfig
import dev.vira.app.ui.glass.LiquidGlassSurface
import dev.vira.app.ui.theme.ViraDimensions
import dev.vira.app.ui.theme.ViraThemeTokens
import dev.vira.app.utils.FormatUtils
import dev.vira.app.utils.HashUtils

/**
 * Renders the supplied original Vira emblem preserving its proportions,
 * folded document corner, mint, and indigo identity.
 */
@Composable
fun ViraLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
    contentDescription: String? = "Vira logo"
) {
    Image(
        painter = painterResource(id = R.drawable.vira_logo),
        contentDescription = contentDescription,
        contentScale = ContentScale.Fit,
        modifier = modifier.size(width = size * 1.15f, height = size)
    )
}

/**
 * Middle-truncates long filenames so version numbers and extensions remain visible.
 */
fun middleEllipsis(text: String, maxChars: Int = 34): String {
    if (text.length <= maxChars) return text
    val dotIndex = text.lastIndexOf('.')
    val hasExtension = dotIndex > 0 && text.length - dotIndex <= 8
    val tailLen = if (hasExtension) {
        (text.length - dotIndex + 5).coerceAtMost(maxChars / 2 - 1)
    } else {
        (maxChars / 3).coerceAtLeast(6)
    }
    val headLen = (maxChars - tailLen - 1).coerceAtLeast(6)
    return "${text.take(headLen)}…${text.takeLast(tailLen)}"
}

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
        else -> Icons.AutoMirrored.Outlined.InsertDriveFile
    }
}

@Composable
fun verdictAccentColor(verdict: ScanVerdict): Color {
    val semantic = ViraThemeTokens.semantic
    return when (verdict) {
        ScanVerdict.CLEAN -> semantic.positive
        ScanVerdict.SUSPICIOUS -> semantic.warning
        ScanVerdict.MALICIOUS -> semantic.threat
        ScanVerdict.INCOMPLETE, ScanVerdict.NOT_FOUND -> semantic.unknown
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
fun ViraSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    val palette = ViraThemeTokens.palette
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = palette.primaryText
        )
        if (actionLabel != null && onActionClick != null) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
                color = palette.secondaryText,
                modifier = Modifier
                    .clickable(onClick = onActionClick)
                    .padding(vertical = 6.dp, horizontal = 4.dp)
            )
        }
    }
}

@Composable
fun ViraFileRow(
    item: HistorySummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showDivider: Boolean = true,
    trailingSlot: (@Composable () -> Unit)? = null
) {
    val palette = ViraThemeTokens.palette
    val verdict = item.stats.verdict
    val accent = verdictAccentColor(verdict)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(ViraDimensions.FileRowHeight)
                .clickable(onClick = onClick)
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                imageVector = fileIconForName(item.fileName),
                contentDescription = null,
                tint = palette.secondaryText,
                modifier = Modifier.size(22.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = middleEllipsis(item.fileName, 34),
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    color = palette.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Clip
                )
                Text(
                    text = buildString {
                        item.fileSizeBytes?.let {
                            append(HashUtils.formatBytes(it))
                            append("  ·  ")
                        }
                        append(FormatUtils.formatRelativeAge(item.scannedAtEpochMs))
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = verdictIcon(verdict),
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = if (item.stats.reportingEnginesCount > 0) item.stats.ratioText else "—",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                    color = accent
                )
            }
            trailingSlot?.invoke()
        }
        if (showDivider) {
            HorizontalDivider(
                thickness = ViraDimensions.HairlineThickness,
                color = palette.hairline,
                modifier = Modifier.padding(start = 36.dp)
            )
        }
    }
}

@Composable
fun DetectionRatioBadge(stats: DetectionStats, modifier: Modifier = Modifier) {
    val verdict = stats.verdict
    val accent = verdictAccentColor(verdict)
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = verdictIcon(verdict),
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = if (stats.reportingEnginesCount > 0) stats.ratioText else "—",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
            color = accent
        )
    }
}

/**
 * Minimalist scanning indicator featuring the original Vira icon surrounded
 * by a thin orbital progress ring with subtle mint and indigo reflections.
 */
@Composable
fun ViraScanIndicator(
    progressFraction: Float?,
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier,
    ringSize: Dp = 172.dp
) {
    val palette = ViraThemeTokens.palette
    val reducedMotion = ViraThemeTokens.reducedMotion
    val animate = animationsEnabled && !reducedMotion

    val orbitAngle by if (animate) {
        rememberInfiniteTransition(label = "scan_orbit").animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "orbit_angle"
        )
    } else {
        androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    }

    val breathe by if (animate) {
        rememberInfiniteTransition(label = "scan_breathe").animateFloat(
            initialValue = 0.96f,
            targetValue = 1.04f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "breathe"
        )
    } else {
        androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(1f) }
    }

    val animatedProgress by animateFloatAsState(
        targetValue = progressFraction ?: 0f,
        animationSpec = tween(durationMillis = if (animate) 220 else 0, easing = FastOutSlowInEasing),
        label = "determinate_progress"
    )

    val trackColor = palette.divider
    val ringColor = if (palette.isDark) Color(0xFFE6E8EC) else Color(0xFF1D2026)
    val ringBrush = Brush.sweepGradient(
        colors = listOf(
            ringColor.copy(alpha = 0.04f),
            ringColor.copy(alpha = 0.28f),
            ringColor.copy(alpha = 0.85f),
            ringColor.copy(alpha = 0.04f)
        )
    )

    Box(
        modifier = modifier.size(ringSize),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 2.6.dp.toPx()
            val inset = strokePx + 6.dp.toPx()
            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
            val topLeft = Offset(inset, inset)

            // Outer subtle halo ring
            drawCircle(
                color = palette.hairline,
                radius = (size.minDimension / 2f) - 1.dp.toPx(),
                style = Stroke(width = 0.75.dp.toPx())
            )

            // Base track
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            if (progressFraction != null) {
                // Real determinate arc (hashing / uploading)
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = 360f * animatedProgress.coerceIn(0f, 1f),
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx + 0.6.dp.toPx(), cap = StrokeCap.Round)
                )
            } else {
                // Smooth orbital indeterminate arc (server analysis / checking)
                rotate(degrees = orbitAngle) {
                    drawArc(
                        brush = ringBrush,
                        startAngle = 0f,
                        sweepAngle = 290f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                }
            }
        }

        ViraLogoMark(
            size = 54.dp,
            modifier = Modifier.graphicsLayer {
                scaleX = breathe
                scaleY = breathe
            }
        )
    }
}

@Composable
fun DetectionRingIndicator(
    stats: DetectionStats,
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier,
    ringSize: Dp = 148.dp,
    strokeWidth: Dp = 5.dp
) {
    val palette = ViraThemeTokens.palette
    val accent = verdictAccentColor(stats.verdict)

    val rawSweep = if (stats.reportingEnginesCount > 0) {
        if (stats.flaggedCount == 0) 1f
        else (stats.flaggedCount.toFloat() / stats.reportingEnginesCount.toFloat()).coerceIn(0.05f, 1f)
    } else 0f

    val sweepFraction by animateFloatAsState(
        targetValue = rawSweep,
        animationSpec = tween(
            durationMillis = if (animationsEnabled) 650 else 0,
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
                color = palette.divider,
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
            modifier = Modifier.padding(horizontal = 12.dp)
        ) {
            Text(
                text = if (stats.reportingEnginesCount > 0) stats.ratioText else "N/A",
                style = MaterialTheme.typography.displaySmall,
                color = palette.primaryText,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = verdictIcon(stats.verdict),
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = when (stats.verdict) {
                        ScanVerdict.CLEAN -> "clean"
                        ScanVerdict.SUSPICIOUS -> "suspicious"
                        ScanVerdict.MALICIOUS -> "flagged"
                        ScanVerdict.INCOMPLETE -> "incomplete"
                        ScanVerdict.NOT_FOUND -> "unknown"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = accent
                )
            }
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
    val palette = ViraThemeTokens.palette
    LiquidGlassSurface(
        modifier = modifier.fillMaxWidth(),
        config = LiquidGlassConfig(
            cornerRadius = 18.dp,
            refractStrength = 14f,
            dispersion = 2.0f,
            tintAlpha = 0.28f,
            specularStrength = 0.7f,
            shadowElevation = 4.dp,
            interactive = false
        ),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.HourglassTop,
                contentDescription = null,
                tint = semantic.warning,
                modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Rate limit active · next request in ${rateLimitState.retryAfterSeconds}s",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.primaryText
            )
        }
    }
}
