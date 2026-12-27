package dev.vira.app.ui.scan

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.vira.app.domain.model.DetectionCategory
import dev.vira.app.domain.model.DetectionStats
import dev.vira.app.domain.model.EngineResult
import dev.vira.app.domain.model.RateLimitState
import dev.vira.app.domain.model.ScanStage
import dev.vira.app.domain.usecase.ScanSessionState
import dev.vira.app.ui.components.DetectionRatioBadge
import dev.vira.app.ui.components.RateLimitBanner
import dev.vira.app.ui.components.ViraScanIndicator
import dev.vira.app.ui.components.middleEllipsis
import dev.vira.app.ui.glass.AnimatedSilkBackground
import dev.vira.app.ui.glass.LiquidGlassConfig
import dev.vira.app.ui.glass.LiquidGlassIconButton
import dev.vira.app.ui.glass.LiquidGlassSurface
import dev.vira.app.ui.theme.ViraDimensions
import dev.vira.app.ui.theme.ViraMotion
import dev.vira.app.ui.theme.ViraThemeTokens
import dev.vira.app.utils.HashUtils

@Composable
fun ScanScreen(
    state: ScanSessionState,
    rateLimitState: RateLimitState,
    animationsEnabled: Boolean,
    onBack: () -> Unit,
    onConfirmUpload: () -> Unit,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = ViraThemeTokens.palette
    val semantic = ViraThemeTokens.semantic

    AnimatedSilkBackground(
        animationsEnabled = animationsEnabled,
        intensity = 1.05f,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ViraDimensions.ScreenHorizontalPadding, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Minimal header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stageTitle(state.stage),
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.primaryText
                    )
                    if (state.pendingQueueCount > 0) {
                        Text(
                            text = "${state.pendingQueueCount} more queued",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.secondaryText
                        )
                    }
                }
            }

            if (rateLimitState.isRateLimited) {
                RateLimitBanner(rateLimitState = rateLimitState)
            }

            // Centered Vira orbital scanning indicator
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 20.dp, bottom = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                if (state.stage != ScanStage.ERROR && state.stage != ScanStage.AWAITING_UPLOAD_CONFIRMATION) {
                    ViraScanIndicator(
                        progressFraction = state.progressFraction,
                        animationsEnabled = animationsEnabled
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = middleEllipsis(state.fileName.ifBlank { "Preparing file…" }, 36),
                        style = MaterialTheme.typography.headlineSmall,
                        color = palette.primaryText,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            append(HashUtils.formatBytes(state.fileSizeBytes))
                            state.mimeType?.let {
                                append("  ·  ")
                                append(it)
                            }
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.secondaryText
                    )
                }
            }

            AnimatedContent(
                targetState = state.stage,
                transitionSpec = {
                    if (animationsEnabled) {
                        fadeIn(tween(ViraMotion.SmallStateDurationMs)) togetherWith
                            fadeOut(tween(ViraMotion.SmallStateDurationMs))
                    } else {
                        fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                    }
                },
                label = "scan_stage_content"
            ) { stage ->
                when (stage) {
                    ScanStage.AWAITING_UPLOAD_CONFIRMATION -> {
                        LiquidGlassSurface(
                            modifier = Modifier.fillMaxWidth(),
                            config = LiquidGlassConfig(
                                cornerRadius = 26.dp,
                                refractStrength = 20f,
                                dispersion = 3.2f,
                                tintAlpha = 0.28f,
                                specularStrength = 0.9f,
                                shadowElevation = 12.dp,
                                interactive = false
                            ),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Column(
                                modifier = Modifier.padding(22.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.PrivacyTip,
                                        contentDescription = null,
                                        tint = semantic.warning,
                                        modifier = Modifier.size(21.dp)
                                    )
                                    Text(
                                        text = "No existing report found",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = palette.primaryText
                                    )
                                }

                                Text(
                                    text = "VirusTotal has not analysed this file before. Uploading sends a copy of this file to VirusTotal, where submitted samples may be shared with security partners and researchers.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.secondaryText
                                )

                                state.sha256?.let { hash ->
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        HorizontalDivider(
                                            thickness = ViraDimensions.HairlineThickness,
                                            color = palette.hairline
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = "SHA-256",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.mutedText
                                        )
                                        Text(
                                            text = hash,
                                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                                            color = palette.primaryText
                                        )
                                    }
                                }

                                Text(
                                    text = "Do not upload confidential, private, or personally identifiable documents.",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = semantic.warning
                                )

                                Spacer(Modifier.height(4.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = onCancel,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp),
                                        shape = CircleShape
                                    ) {
                                        Text("Cancel", color = palette.primaryText)
                                    }
                                    Button(
                                        onClick = onConfirmUpload,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = palette.contrastingActionBg,
                                            contentColor = palette.contrastingActionFg
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp),
                                        shape = CircleShape
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.CloudUpload,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Upload")
                                    }
                                }
                            }
                        }
                    }

                    ScanStage.ERROR -> {
                        val error = state.error
                        LiquidGlassSurface(
                            modifier = Modifier.fillMaxWidth(),
                            config = LiquidGlassConfig(
                                cornerRadius = 26.dp,
                                refractStrength = 18f,
                                dispersion = 2.8f,
                                tintAlpha = 0.28f,
                                specularStrength = 0.85f,
                                shadowElevation = 10.dp,
                                interactive = false
                            ),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ErrorOutline,
                                    contentDescription = null,
                                    tint = semantic.threat,
                                    modifier = Modifier.size(32.dp)
                                )
                                Text(
                                    text = error?.title ?: "Something went wrong",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = palette.primaryText,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = error?.message ?: "The scan could not be completed.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.secondaryText,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = onCancel,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp),
                                        shape = CircleShape
                                    ) {
                                        Text("Close", color = palette.primaryText)
                                    }
                                    if (error?.openSettings == true) {
                                        Button(
                                            onClick = onOpenSettings,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = palette.contrastingActionBg,
                                                contentColor = palette.contrastingActionFg
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp),
                                            shape = CircleShape
                                        ) {
                                            Icon(Icons.Outlined.Settings, null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Settings")
                                        }
                                    } else if (error?.canRetry == true) {
                                        Button(
                                            onClick = onRetry,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = palette.contrastingActionBg,
                                                contentColor = palette.contrastingActionFg
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp),
                                            shape = CircleShape
                                        ) {
                                            Icon(Icons.Outlined.Refresh, null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Retry")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(
                                text = state.statusDetail,
                                style = MaterialTheme.typography.bodyLarge,
                                color = palette.secondaryText,
                                textAlign = TextAlign.Center
                            )

                            val fraction = state.progressFraction
                            if (fraction != null) {
                                LinearProgressIndicator(
                                    progress = { fraction },
                                    color = palette.primaryText,
                                    trackColor = palette.divider,
                                    modifier = Modifier
                                        .fillMaxWidth(0.86f)
                                        .height(2.5.dp)
                                )
                                Text(
                                    text = "${HashUtils.formatBytes(state.progressBytes)} / ${HashUtils.formatBytes(state.progressTotalBytes)}  ·  ${(fraction * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.mutedText
                                )
                            } else if (state.progressBytes > 0L && (stage == ScanStage.CALCULATING_HASH || stage == ScanStage.UPLOADING)) {
                                Text(
                                    text = "${HashUtils.formatBytes(state.progressBytes)} processed",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.mutedText
                                )
                            }

                            val partialStats = state.partialStats
                            if (partialStats != null) {
                                Spacer(Modifier.height(4.dp))
                                LivePolledEnginesCard(
                                    analysisKey = state.activeAnalysisId ?: state.sha256,
                                    stats = partialStats,
                                    engines = state.partialReport?.engineResults.orEmpty()
                                )
                            }

                            Spacer(Modifier.height(10.dp))

                            Text(
                                text = "You can navigate back — Vira keeps checking and notifies you when complete.",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.mutedText,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )

                            Spacer(Modifier.height(8.dp))

                            OutlinedButton(
                                onClick = onCancel,
                                shape = CircleShape,
                                modifier = Modifier
                                    .fillMaxWidth(0.6f)
                                    .height(48.dp)
                            ) {
                                Text("Cancel", color = palette.primaryText)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun stageTitle(stage: ScanStage): String = when (stage) {
    ScanStage.IDLE -> "Ready"
    ScanStage.READING_FILE -> "Reading file"
    ScanStage.CALCULATING_HASH -> "Calculating SHA-256"
    ScanStage.CHECKING_REPORT -> "Checking report"
    ScanStage.AWAITING_UPLOAD_CONFIRMATION -> "Confirm upload"
    ScanStage.UPLOADING -> "Uploading"
    ScanStage.QUEUED -> "In queue"
    ScanStage.ANALYSING -> "Analysing"
    ScanStage.RETRIEVING_RESULTS -> "Retrieving results"
    ScanStage.COMPLETED -> "Completed"
    ScanStage.ERROR -> "Scan interrupted"
}

@Composable
private fun LivePolledEnginesCard(
    analysisKey: String?,
    stats: DetectionStats,
    engines: List<EngineResult>
) {
    val palette = ViraThemeTokens.palette
    val semantic = ViraThemeTokens.semantic

    // Track vendors seen in the previous poll snapshot so newly arrived engines stand out.
    var previousVendors by remember(analysisKey) { mutableStateOf<Set<String>>(emptySet()) }
    var newlyArrived by remember(analysisKey) { mutableStateOf<Set<String>>(emptySet()) }
    var expanded by remember(analysisKey) { mutableStateOf(false) }

    val reportedVendors = remember(engines) {
        engines.filter { it.category != DetectionCategory.UNKNOWN }.map { it.vendor }.toSet()
    }

    LaunchedEffect(reportedVendors) {
        if (previousVendors.isNotEmpty()) {
            val diff = reportedVendors - previousVendors
            if (diff.isNotEmpty()) {
                newlyArrived = diff
            }
        }
        previousVendors = reportedVendors
    }

    val orderedEngines = remember(engines, newlyArrived) {
        engines.sortedWith(
            compareBy<EngineResult> { it.sortPriority }
                .thenBy { if (it.vendor in newlyArrived) 0 else 1 }
                .thenBy { it.vendor.lowercase() }
        )
    }

    val maxCollapsed = 10
    val visibleEngines = if (expanded) orderedEngines else orderedEngines.take(maxCollapsed)

    LiquidGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        config = LiquidGlassConfig(
            cornerRadius = 22.dp,
            refractStrength = 16f,
            dispersion = 1.4f,
            tintAlpha = 0.25f,
            specularStrength = 0.78f,
            shadowElevation = 6.dp,
            interactive = false
        ),
        contentAlignment = Alignment.CenterStart
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Partial results",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.primaryText
                    )
                    Text(
                        text = buildString {
                            append("${stats.reportingEnginesCount} engines reported")
                            if (newlyArrived.isNotEmpty()) {
                                append(" · +${newlyArrived.size} new")
                            }
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.secondaryText
                    )
                }
                DetectionRatioBadge(stats = stats)
            }

            if (orderedEngines.isNotEmpty()) {
                HorizontalDivider(thickness = ViraDimensions.HairlineThickness, color = palette.hairline)

                Column(modifier = Modifier.fillMaxWidth()) {
                    visibleEngines.forEachIndexed { index, engine ->
                        val isNew = engine.vendor in newlyArrived
                        val (accent, icon, statusLabel) = when (engine.category) {
                            DetectionCategory.MALICIOUS -> Triple(semantic.threat, Icons.Outlined.ErrorOutline, engine.result ?: "Malicious")
                            DetectionCategory.SUSPICIOUS -> Triple(semantic.warning, Icons.Outlined.WarningAmber, engine.result ?: "Suspicious")
                            DetectionCategory.HARMLESS -> Triple(semantic.positive, Icons.Outlined.CheckCircle, "Harmless")
                            DetectionCategory.UNDETECTED -> Triple(semantic.positive, Icons.Outlined.CheckCircle, "Undetected")
                            DetectionCategory.TIMEOUT,
                            DetectionCategory.CONFIRMED_TIMEOUT -> Triple(palette.mutedText, Icons.AutoMirrored.Outlined.HelpOutline, "Timeout")
                            DetectionCategory.FAILURE -> Triple(palette.mutedText, Icons.AutoMirrored.Outlined.HelpOutline, "Failure")
                            DetectionCategory.TYPE_UNSUPPORTED -> Triple(palette.mutedText, Icons.AutoMirrored.Outlined.HelpOutline, "Unsupported")
                            DetectionCategory.UNKNOWN -> Triple(palette.mutedText, Icons.AutoMirrored.Outlined.HelpOutline, "Pending")
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = engine.vendor,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (isNew) FontWeight.Medium else FontWeight.Normal
                                ),
                                color = palette.primaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (isNew) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .background(palette.primaryText.copy(alpha = 0.72f), CircleShape)
                                )
                            }
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.End
                            )
                        }

                        if (index < visibleEngines.lastIndex) {
                            HorizontalDivider(thickness = ViraDimensions.HairlineThickness, color = palette.hairline)
                        }
                    }
                }

                if (orderedEngines.size > maxCollapsed) {
                    Text(
                        text = if (expanded) "Show fewer" else "Show all ${orderedEngines.size} reported engines",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                        color = palette.primaryText,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expanded = !expanded }
                            .padding(vertical = 6.dp),
                        textAlign = TextAlign.Center
                    )
                }

                Text(
                    text = "Snapshot updated every ~16s (VirusTotal free API limit)",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.mutedText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
