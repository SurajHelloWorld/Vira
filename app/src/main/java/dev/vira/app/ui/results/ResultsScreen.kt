package dev.vira.app.ui.results

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.vira.app.domain.model.DetectionCategory
import dev.vira.app.domain.model.EngineResult
import dev.vira.app.domain.model.FileReport
import dev.vira.app.ui.components.DetectionRingIndicator
import dev.vira.app.ui.components.middleEllipsis
import dev.vira.app.ui.components.verdictHeadline
import dev.vira.app.ui.glass.AnimatedSilkBackground
import dev.vira.app.ui.glass.LiquidGlassConfig
import dev.vira.app.ui.glass.LiquidGlassIconButton
import dev.vira.app.ui.glass.LiquidGlassSearchBar
import dev.vira.app.ui.glass.LiquidGlassSurface
import dev.vira.app.ui.theme.ViraDimensions
import dev.vira.app.ui.theme.ViraThemeTokens
import dev.vira.app.utils.FormatUtils
import dev.vira.app.utils.HashUtils

private enum class ResultsSection(val label: String) {
    ENGINES("Engines"),
    BREAKDOWN("Breakdown"),
    DETAILS("Details")
}

private enum class EngineFilter(val label: String) {
    ALL("All"),
    FLAGGED("Flagged"),
    MALICIOUS("Malicious"),
    SUSPICIOUS("Suspicious"),
    UNDETECTED("Undetected"),
    OTHER("Other")
}

@Composable
fun ResultsScreen(
    report: FileReport,
    isFromCache: Boolean,
    pendingQueueCount: Int,
    animationsEnabled: Boolean,
    onBack: () -> Unit,
    onReanalyse: (FileReport) -> Unit,
    onScanAnother: () -> Unit,
    onScanNextQueued: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val palette = ViraThemeTokens.palette
    val semantic = ViraThemeTokens.semantic

    var activeSection by remember { mutableStateOf(ResultsSection.ENGINES) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(EngineFilter.ALL) }

    val filteredEngines = remember(report.engineResults, searchQuery, selectedFilter) {
        val q = searchQuery.trim().lowercase()
        report.engineResults.filter { engine ->
            val matchesFilter = when (selectedFilter) {
                EngineFilter.ALL -> true
                EngineFilter.FLAGGED -> engine.category == DetectionCategory.MALICIOUS || engine.category == DetectionCategory.SUSPICIOUS
                EngineFilter.MALICIOUS -> engine.category == DetectionCategory.MALICIOUS
                EngineFilter.SUSPICIOUS -> engine.category == DetectionCategory.SUSPICIOUS
                EngineFilter.UNDETECTED -> engine.category == DetectionCategory.UNDETECTED || engine.category == DetectionCategory.HARMLESS
                EngineFilter.OTHER -> engine.category in setOf(
                    DetectionCategory.TIMEOUT,
                    DetectionCategory.CONFIRMED_TIMEOUT,
                    DetectionCategory.FAILURE,
                    DetectionCategory.TYPE_UNSUPPORTED,
                    DetectionCategory.UNKNOWN
                )
            }
            val matchesQuery = q.isEmpty() ||
                engine.vendor.lowercase().contains(q) ||
                engine.result?.lowercase()?.contains(q) == true
            matchesFilter && matchesQuery
        }
    }

    fun copyText(label: String, value: String) {
        clipboard.setText(AnnotatedString(value))
        Toast.makeText(context, "$label copied", Toast.LENGTH_SHORT).show()
    }

    fun shareReport() {
        val shareBody = buildString {
            appendLine("Vira — VirusTotal report summary")
            appendLine("File: ${report.fileName}")
            report.fileSizeBytes?.let { appendLine("Size: ${HashUtils.formatBytes(it)}") }
            appendLine("Detection ratio: ${report.stats.ratioText} (${verdictHeadline(report.stats)})")
            appendLine("SHA-256: ${report.sha256}")
            report.lastAnalysisEpochSec?.let { appendLine("Last analysed: ${FormatUtils.formatEpochSeconds(it)}") }
            append("Report: ${report.reportUrl}")
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Scan report: ${report.fileName}")
            putExtra(Intent.EXTRA_TEXT, shareBody)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, "Share report"))
        }
    }

    AnimatedSilkBackground(
        animationsEnabled = animationsEnabled,
        intensity = 0.72f,
        modifier = modifier
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(
                horizontal = ViraDimensions.ScreenHorizontalPadding,
                vertical = 12.dp
            )
        ) {
            // Minimalist top bar
            item(key = "header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LiquidGlassIconButton(
                        onClick = onBack,
                        size = ViraDimensions.HeaderIconButtonSize
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back",
                            tint = palette.primaryText,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        text = middleEllipsis(report.fileName, 26),
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 4.dp)
                    )
                    LiquidGlassIconButton(
                        onClick = { shareReport() },
                        size = ViraDimensions.HeaderIconButtonSize
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = "Share report",
                            tint = palette.primaryText,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    LiquidGlassIconButton(
                        onClick = { onReanalyse(report) },
                        size = ViraDimensions.HeaderIconButtonSize
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "Reanalyse file",
                            tint = palette.primaryText,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            // Liquid Glass summary hero
            item(key = "summary_glass") {
                LiquidGlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    config = LiquidGlassConfig(
                        cornerRadius = 28.dp,
                        refractStrength = 22f,
                        dispersion = 3.5f,
                        tintAlpha = 0.24f,
                        specularStrength = 0.95f,
                        shadowElevation = 14.dp,
                        interactive = false
                    ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 22.dp, vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (isFromCache || report.isPartial) {
                            Text(
                                text = when {
                                    report.isPartial -> "Partial results"
                                    else -> "Cached  ·  ${FormatUtils.formatRelativeAge(report.cachedAtEpochMs)}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.mutedText
                            )
                        }

                        DetectionRingIndicator(
                            stats = report.stats,
                            animationsEnabled = animationsEnabled
                        )

                        Text(
                            text = verdictHeadline(report.stats),
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.primaryText,
                            textAlign = TextAlign.Center
                        )

                        report.popularThreatLabel?.let { label ->
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = semantic.threat,
                                modifier = Modifier
                                    .background(semantic.threatContainer, RoundedCornerShape(999.dp))
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }

                        Text(
                            text = buildString {
                                report.lastAnalysisEpochSec?.let {
                                    append("Last analysed ${FormatUtils.formatEpochSeconds(it)}")
                                }
                                if (report.stats.nonReportingCount > 0) {
                                    if (isNotEmpty()) append("\n")
                                    append("${report.stats.reportingEnginesCount} reporting  ·  ${report.stats.nonReportingCount} unsupported, timeout, or failed")
                                }
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.secondaryText,
                            textAlign = TextAlign.Center
                        )

                        if (pendingQueueCount > 0) {
                            Spacer(Modifier.height(4.dp))
                            Button(
                                onClick = onScanNextQueued,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.contrastingActionBg,
                                    contentColor = palette.contrastingActionFg
                                ),
                                shape = CircleShape,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Scan next queued file ($pendingQueueCount left)")
                            }
                        }
                    }
                }
            }

            // Balanced full-width 2-row action grid (3 + 2)
            item(key = "actions_row") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ActionPill(
                            icon = Icons.Outlined.ContentCopy,
                            label = "Copy hash",
                            modifier = Modifier.weight(1f),
                            onClick = { copyText("SHA-256", report.sha256) }
                        )
                        ActionPill(
                            icon = Icons.Outlined.Link,
                            label = "Copy link",
                            modifier = Modifier.weight(1f),
                            onClick = { copyText("Report link", report.reportUrl) }
                        )
                        ActionPill(
                            icon = Icons.AutoMirrored.Outlined.OpenInNew,
                            label = "Open VT",
                            modifier = Modifier.weight(1f),
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(report.reportUrl)))
                                }
                            }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ActionPill(
                            icon = Icons.Outlined.Refresh,
                            label = "Reanalyse",
                            modifier = Modifier.weight(1f),
                            onClick = { onReanalyse(report) }
                        )
                        ActionPill(
                            icon = Icons.Outlined.DocumentScanner,
                            label = "Scan another",
                            modifier = Modifier.weight(1f),
                            onClick = onScanAnother
                        )
                    }
                }
            }

            // Minimalist segmented control
            item(key = "segmented_control") {
                LiquidGlassSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                    config = LiquidGlassConfig(
                        cornerRadius = 23.dp,
                        refractStrength = 14f,
                        dispersion = 2.0f,
                        tintAlpha = 0.28f,
                        specularStrength = 0.7f,
                        shadowElevation = 4.dp,
                        interactive = false
                    ),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(4.dp)
                    ) {
                        ResultsSection.entries.forEach { section ->
                            val selected = activeSection == section
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .background(
                                        if (selected) palette.contrastingActionBg else Color.Transparent
                                    )
                                    .clickable { activeSection = section },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = section.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) palette.contrastingActionFg else palette.secondaryText
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }

            when (activeSection) {
                ResultsSection.ENGINES -> {
                    item(key = "engine_controls") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            LiquidGlassSearchBar(
                                query = searchQuery,
                                onQueryChange = { searchQuery = it },
                                placeholder = "Search ${report.engineResults.size} engines or threat names"
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                EngineFilter.entries.forEach { filter ->
                                    FilterChip(
                                        selected = selectedFilter == filter,
                                        onClick = { selectedFilter = filter },
                                        label = { Text(filter.label) },
                                        shape = RoundedCornerShape(999.dp),
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = palette.contrastingActionBg,
                                            selectedLabelColor = palette.contrastingActionFg,
                                            labelColor = palette.secondaryText
                                        )
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                    }

                    if (filteredEngines.isEmpty()) {
                        item(key = "no_engines") {
                            Text(
                                text = if (report.engineResults.isEmpty()) {
                                    "No individual engine results are included in this report."
                                } else {
                                    "No engines match your current filter or search."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.mutedText,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp)
                            )
                        }
                    } else {
                        itemsIndexed(
                            items = filteredEngines,
                            key = { _, engine -> engine.vendor }
                        ) { index, engine ->
                            EngineResultRow(
                                engine = engine,
                                showDivider = index < filteredEngines.lastIndex
                            )
                        }
                    }
                }

                ResultsSection.BREAKDOWN -> {
                    item(key = "breakdown_list") {
                        val s = report.stats
                        Column(modifier = Modifier.fillMaxWidth()) {
                            BreakdownRow("Malicious", s.malicious, semantic.threat)
                            BreakdownRow("Suspicious", s.suspicious, semantic.warning)
                            BreakdownRow("Harmless", s.harmless, semantic.positive)
                            BreakdownRow("Undetected", s.undetected, palette.secondaryText)
                            BreakdownRow("Timeout", s.timeout, palette.mutedText)
                            BreakdownRow("Confirmed timeout", s.confirmedTimeout, palette.mutedText)
                            BreakdownRow("Failure", s.failure, palette.mutedText)
                            BreakdownRow("Unsupported file type", s.typeUnsupported, palette.mutedText, showDivider = false)

                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = "The detection ratio denominator includes only reporting engines (malicious, suspicious, harmless, and undetected). Timeouts, failures, and unsupported file types are tracked separately.",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.mutedText
                            )
                        }
                    }
                }

                ResultsSection.DETAILS -> {
                    item(key = "details_list") {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            DetailRow("File name", report.fileName)
                            report.fileSizeBytes?.let { DetailRow("Size", HashUtils.formatBytes(it)) }
                            report.fileType?.let { DetailRow("Type", it) }
                            report.mimeType?.let { DetailRow("MIME / format", it) }
                            report.firstSubmissionEpochSec?.let { DetailRow("First submitted", FormatUtils.formatEpochSeconds(it)) }
                            report.lastAnalysisEpochSec?.let { DetailRow("Last analysed", FormatUtils.formatEpochSeconds(it)) }
                            report.lastSubmissionEpochSec?.let { DetailRow("Last submitted", FormatUtils.formatEpochSeconds(it)) }
                            report.timesSubmitted?.let { DetailRow("Submissions", it.toString()) }
                            report.reputation?.let { DetailRow("Reputation", it.toString()) }

                            Spacer(Modifier.height(16.dp))
                            Text(
                                text = "Hashes",
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.secondaryText,
                                modifier = Modifier.padding(bottom = 6.dp)
                            )
                            HashDetailRow("SHA-256", report.sha256) { copyText("SHA-256", report.sha256) }
                            report.sha1?.let { sha1 ->
                                HashDetailRow("SHA-1", sha1) { copyText("SHA-1", sha1) }
                            }
                            report.md5?.let { md5 ->
                                HashDetailRow("MD5", md5) { copyText("MD5", md5) }
                            }

                            report.signatureInfo?.let { sig ->
                                Spacer(Modifier.height(20.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(bottom = 6.dp)
                                ) {
                                    Icon(Icons.Outlined.VerifiedUser, null, tint = palette.secondaryText, modifier = Modifier.size(16.dp))
                                    Text("Digital signature", style = MaterialTheme.typography.labelLarge, color = palette.secondaryText)
                                }
                                sig.verified?.let { DetailRow("Status", it) }
                                sig.product?.let { DetailRow("Product", it) }
                                sig.description?.let { DetailRow("Description", it) }
                                sig.signers?.let { DetailRow("Signers", it) }
                                sig.copyright?.let { DetailRow("Copyright", it) }
                                sig.validFrom?.let { DetailRow("Valid from", it) }
                                sig.validTo?.let { DetailRow("Valid to", it) }
                            }

                            report.apkMetadata?.let { apk ->
                                Spacer(Modifier.height(20.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(bottom = 6.dp)
                                ) {
                                    Icon(Icons.Outlined.Android, null, tint = semantic.positive, modifier = Modifier.size(16.dp))
                                    Text("APK details", style = MaterialTheme.typography.labelLarge, color = palette.secondaryText)
                                }
                                apk.packageName?.let { DetailRow("Package", it) }
                                apk.versionName?.let { DetailRow("Version", it) }
                                apk.versionCode?.let { DetailRow("Version code", it) }
                                apk.minSdk?.let { DetailRow("Min SDK", it) }
                                apk.mainActivity?.let { DetailRow("Main activity", it) }
                            }
                        }
                    }
                }
            }

            item(key = "bottom_spacer") {
                Spacer(Modifier.height(28.dp))
            }
        }
    }
}

@Composable
private fun ActionPill(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val palette = ViraThemeTokens.palette
    val shape = RoundedCornerShape(14.dp)
    val bgColor = when {
        palette.isOled -> Color.White.copy(alpha = 0.095f)
        palette.isDark -> Color.White.copy(alpha = 0.085f)
        else -> Color.White.copy(alpha = 0.88f)
    }
    val borderColor = if (palette.isDark) {
        Color.White.copy(alpha = 0.16f)
    } else {
        Color.Black.copy(alpha = 0.12f)
    }

    Row(
        modifier = modifier
            .height(42.dp)
            .clip(shape)
            .background(bgColor)
            .border(width = ViraDimensions.HairlineThickness, color = borderColor, shape = shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = palette.primaryText,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
            color = palette.primaryText,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun BreakdownRow(label: String, count: Int, accent: Color, showDivider: Boolean = true) {
    val palette = ViraThemeTokens.palette
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyLarge, color = palette.primaryText)
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                color = if (count > 0) accent else palette.mutedText
            )
        }
        if (showDivider) {
            HorizontalDivider(thickness = ViraDimensions.HairlineThickness, color = palette.hairline)
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    val palette = ViraThemeTokens.palette
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 11.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.mutedText,
                modifier = Modifier.width(114.dp)
            )
            SelectionContainer(modifier = Modifier.weight(1f)) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.primaryText
                )
            }
        }
        HorizontalDivider(thickness = ViraDimensions.HairlineThickness, color = palette.hairline)
    }
}

@Composable
private fun HashDetailRow(label: String, hash: String, onCopy: () -> Unit) {
    val palette = ViraThemeTokens.palette
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(text = label, style = MaterialTheme.typography.labelSmall, color = palette.mutedText)
                SelectionContainer {
                    Text(
                        text = hash,
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                        color = palette.primaryText
                    )
                }
            }
            IconButton(onClick = onCopy) {
                Icon(
                    imageVector = Icons.Outlined.ContentCopy,
                    contentDescription = "Copy $label",
                    tint = palette.secondaryText,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        HorizontalDivider(thickness = ViraDimensions.HairlineThickness, color = palette.hairline)
    }
}

@Composable
private fun EngineResultRow(engine: EngineResult, showDivider: Boolean) {
    val palette = ViraThemeTokens.palette
    val semantic = ViraThemeTokens.semantic
    val (accent, icon, statusLabel) = when (engine.category) {
        DetectionCategory.MALICIOUS -> Triple(semantic.threat, Icons.Outlined.ErrorOutline, engine.result ?: "Malicious")
        DetectionCategory.SUSPICIOUS -> Triple(semantic.warning, Icons.Outlined.WarningAmber, engine.result ?: "Suspicious")
        DetectionCategory.HARMLESS -> Triple(semantic.positive, Icons.Outlined.CheckCircle, "Harmless")
        DetectionCategory.UNDETECTED -> Triple(semantic.positive, Icons.Outlined.CheckCircle, "Undetected")
        DetectionCategory.TIMEOUT -> Triple(palette.mutedText, Icons.AutoMirrored.Outlined.HelpOutline, "Timeout")
        DetectionCategory.CONFIRMED_TIMEOUT -> Triple(palette.mutedText, Icons.AutoMirrored.Outlined.HelpOutline, "Confirmed timeout")
        DetectionCategory.FAILURE -> Triple(palette.mutedText, Icons.AutoMirrored.Outlined.HelpOutline, "Failure")
        DetectionCategory.TYPE_UNSUPPORTED -> Triple(palette.mutedText, Icons.AutoMirrored.Outlined.HelpOutline, "Unsupported")
        DetectionCategory.UNKNOWN -> Triple(palette.mutedText, Icons.AutoMirrored.Outlined.HelpOutline, "Unknown")
    }

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = engine.vendor,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    color = palette.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val meta = listOfNotNull(
                    engine.engineVersion?.let { "v$it" },
                    engine.engineUpdate
                ).joinToString("  ·  ")
                if (meta.isNotEmpty()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.mutedText
                    )
                }
            }
            Text(
                text = statusLabel,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (engine.category == DetectionCategory.MALICIOUS || engine.category == DetectionCategory.SUSPICIOUS) {
                        FontWeight.Medium
                    } else FontWeight.Normal
                ),
                color = accent,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End,
                modifier = Modifier.width(126.dp)
            )
        }
        if (showDivider) {
            HorizontalDivider(
                thickness = ViraDimensions.HairlineThickness,
                color = palette.hairline,
                modifier = Modifier.padding(start = 30.dp)
            )
        }
    }
}
