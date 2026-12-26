package dev.vira.app.ui.results

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import dev.vira.app.ui.components.verdictHeadline
import dev.vira.app.ui.theme.ViraThemeTokens
import dev.vira.app.utils.FormatUtils
import dev.vira.app.utils.HashUtils

private enum class EngineFilter(val label: String) {
    ALL("All"),
    FLAGGED("Flagged"),
    MALICIOUS("Malicious"),
    SUSPICIOUS("Suspicious"),
    UNDETECTED("Undetected"),
    OTHER("Other")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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
    val semantic = ViraThemeTokens.semantic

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

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                title = {
                    Text(
                        text = report.fileName,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                actions = {
                    IconButton(onClick = { shareReport() }) {
                        Icon(Icons.Outlined.Share, contentDescription = "Share report")
                    }
                    IconButton(onClick = { onReanalyse(report) }) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "Reanalyse file")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Summary hero card with circular detection ratio indicator
            item(key = "summary_card") {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(28.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (isFromCache || report.isPartial) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = when {
                                        report.isPartial -> "Partial results"
                                        else -> "Cached · ${FormatUtils.formatRelativeAge(report.cachedAtEpochMs)}"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                        }

                        DetectionRingIndicator(
                            stats = report.stats,
                            animationsEnabled = animationsEnabled
                        )

                        Text(
                            text = verdictHeadline(report.stats),
                            style = MaterialTheme.typography.titleLarge,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        report.popularThreatLabel?.let { label ->
                            Surface(
                                color = semantic.threatContainer,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = semantic.threat,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Text(
                            text = buildString {
                                report.lastAnalysisEpochSec?.let {
                                    append("Last analysed ${FormatUtils.formatEpochSeconds(it)}")
                                }
                                if (report.stats.nonReportingCount > 0) {
                                    if (isNotEmpty()) append("\n")
                                    append("${report.stats.reportingEnginesCount} reporting engines · ${report.stats.nonReportingCount} unsupported, timeout, or failed")
                                }
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )

                        if (pendingQueueCount > 0) {
                            Button(
                                onClick = onScanNextQueued,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Scan next queued file ($pendingQueueCount left)")
                            }
                        }
                    }
                }
            }

            // Action strip
            item(key = "actions_row") {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onReanalyse(report) },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.Refresh, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Reanalyse")
                    }
                    OutlinedButton(
                        onClick = { copyText("SHA-256", report.sha256) },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.ContentCopy, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Copy SHA-256")
                    }
                    OutlinedButton(
                        onClick = { copyText("Report link", report.reportUrl) },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.Link, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Copy link")
                    }
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(report.reportUrl)))
                            }
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.OpenInNew, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Open on VT")
                    }
                    OutlinedButton(
                        onClick = onScanAnother,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.DocumentScanner, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Scan another")
                    }
                }
            }

            // Detection breakdown (all 8 categories)
            item(key = "breakdown") {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Detection breakdown",
                            style = MaterialTheme.typography.titleMedium
                        )
                        val stats = report.stats
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StatTile("Malicious", stats.malicious, semantic.threat, Modifier.weight(1f))
                            StatTile("Suspicious", stats.suspicious, semantic.warning, Modifier.weight(1f))
                            StatTile("Harmless", stats.harmless, semantic.positive, Modifier.weight(1f))
                            StatTile("Undetected", stats.undetected, MaterialTheme.colorScheme.onSurfaceVariant, Modifier.weight(1f))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StatTile("Timeout", stats.timeout, MaterialTheme.colorScheme.onSurfaceVariant, Modifier.weight(1f))
                            StatTile("Confirmed t/o", stats.confirmedTimeout, MaterialTheme.colorScheme.onSurfaceVariant, Modifier.weight(1f))
                            StatTile("Failure", stats.failure, MaterialTheme.colorScheme.onSurfaceVariant, Modifier.weight(1f))
                            StatTile("Unsupported", stats.typeUnsupported, MaterialTheme.colorScheme.onSurfaceVariant, Modifier.weight(1f))
                        }
                        Text(
                            text = "Detection ratio uses only reporting engines (malicious, suspicious, harmless, undetected). Timeouts, failures, and unsupported engines are shown separately.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // File metadata & hashes
            item(key = "file_info") {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "File information",
                            style = MaterialTheme.typography.titleMedium
                        )
                        MetadataRow("File name", report.fileName)
                        report.fileSizeBytes?.let { MetadataRow("Size", HashUtils.formatBytes(it)) }
                        report.fileType?.let { MetadataRow("File type", it) }
                        report.mimeType?.let { MetadataRow("MIME / format", it) }
                        report.firstSubmissionEpochSec?.let { MetadataRow("First submitted", FormatUtils.formatEpochSeconds(it)) }
                        report.lastAnalysisEpochSec?.let { MetadataRow("Last analysed", FormatUtils.formatEpochSeconds(it)) }
                        report.lastSubmissionEpochSec?.let { MetadataRow("Last submitted", FormatUtils.formatEpochSeconds(it)) }
                        report.timesSubmitted?.let { MetadataRow("Submissions", it.toString()) }
                        report.reputation?.let { MetadataRow("Reputation", it.toString()) }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        HashCopyRow("SHA-256", report.sha256) { copyText("SHA-256", report.sha256) }
                        report.sha1?.let { sha1 ->
                            HashCopyRow("SHA-1", sha1) { copyText("SHA-1", sha1) }
                        }
                        report.md5?.let { md5 ->
                            HashCopyRow("MD5", md5) { copyText("MD5", md5) }
                        }
                    }
                }
            }

            // Digital signature info (hidden when unavailable)
            report.signatureInfo?.let { sig ->
                item(key = "signature_info") {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.VerifiedUser,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text("Digital signature", style = MaterialTheme.typography.titleMedium)
                            }
                            sig.verified?.let { MetadataRow("Status", it) }
                            sig.product?.let { MetadataRow("Product", it) }
                            sig.description?.let { MetadataRow("Description", it) }
                            sig.signers?.let { MetadataRow("Signers", it) }
                            sig.copyright?.let { MetadataRow("Copyright", it) }
                            sig.validFrom?.let { MetadataRow("Valid from", it) }
                            sig.validTo?.let { MetadataRow("Valid to", it) }
                        }
                    }
                }
            }

            // APK package info (hidden when unavailable)
            report.apkMetadata?.let { apk ->
                item(key = "apk_info") {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Android,
                                    contentDescription = null,
                                    tint = semantic.positive,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text("APK details", style = MaterialTheme.typography.titleMedium)
                            }
                            apk.packageName?.let { MetadataRow("Package", it) }
                            apk.versionName?.let { MetadataRow("Version", it) }
                            apk.versionCode?.let { MetadataRow("Version code", it) }
                            apk.minSdk?.let { MetadataRow("Min SDK", it) }
                            apk.mainActivity?.let { MetadataRow("Main activity", it) }
                        }
                    }
                }
            }

            // Engine results header, search, and filters
            item(key = "engines_header") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Antivirus engines (${filteredEngines.size})",
                        style = MaterialTheme.typography.titleMedium
                    )
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Search vendor or threat name") },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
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
                                label = { Text(filter.label) }
                            )
                        }
                    }
                }
            }

            if (filteredEngines.isEmpty()) {
                item(key = "no_matching_engines") {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (report.engineResults.isEmpty()) {
                                "No individual engine results are included in this report."
                            } else {
                                "No engines match your current filter or search."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                }
            } else {
                items(
                    items = filteredEngines,
                    key = { it.vendor }
                ) { engine ->
                    EngineResultRow(engine = engine)
                }
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    count: Int,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (count > 0) accent else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MetadataRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(116.dp)
        )
        SelectionContainer(modifier = Modifier.weight(1f)) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun HashCopyRow(label: String, hash: String, onCopy: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            SelectionContainer {
                Text(
                    text = hash,
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
        IconButton(onClick = onCopy) {
            Icon(
                imageVector = Icons.Outlined.ContentCopy,
                contentDescription = "Copy $label",
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun EngineResultRow(engine: EngineResult) {
    val semantic = ViraThemeTokens.semantic
    val (accent, icon, statusLabel) = when (engine.category) {
        DetectionCategory.MALICIOUS -> Triple(semantic.threat, Icons.Outlined.ErrorOutline, engine.result ?: "Malicious")
        DetectionCategory.SUSPICIOUS -> Triple(semantic.warning, Icons.Outlined.WarningAmber, engine.result ?: "Suspicious")
        DetectionCategory.HARMLESS -> Triple(semantic.positive, Icons.Outlined.CheckCircle, "Harmless")
        DetectionCategory.UNDETECTED -> Triple(semantic.positive, Icons.Outlined.CheckCircle, "Undetected")
        DetectionCategory.TIMEOUT -> Triple(MaterialTheme.colorScheme.onSurfaceVariant, Icons.Outlined.HelpOutline, "Timeout")
        DetectionCategory.CONFIRMED_TIMEOUT -> Triple(MaterialTheme.colorScheme.onSurfaceVariant, Icons.Outlined.HelpOutline, "Confirmed timeout")
        DetectionCategory.FAILURE -> Triple(MaterialTheme.colorScheme.onSurfaceVariant, Icons.Outlined.HelpOutline, "Failure")
        DetectionCategory.TYPE_UNSUPPORTED -> Triple(MaterialTheme.colorScheme.onSurfaceVariant, Icons.Outlined.HelpOutline, "Unsupported type")
        DetectionCategory.UNKNOWN -> Triple(MaterialTheme.colorScheme.onSurfaceVariant, Icons.Outlined.HelpOutline, "Unknown")
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = engine.vendor,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val meta = listOfNotNull(
                    engine.engineVersion?.let { "v$it" },
                    engine.engineUpdate
                ).joinToString(" · ")
                if (meta.isNotEmpty()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                text = statusLabel,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (engine.category == DetectionCategory.MALICIOUS || engine.category == DetectionCategory.SUSPICIOUS) {
                    FontWeight.SemiBold
                } else FontWeight.Normal,
                color = accent,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End,
                modifier = Modifier.width(128.dp)
            )
        }
    }
}
