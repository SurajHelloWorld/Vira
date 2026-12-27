package dev.vira.app.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.vira.app.data.repository.HistorySummary
import dev.vira.app.domain.model.RateLimitState
import dev.vira.app.domain.usecase.ScanSessionState
import dev.vira.app.ui.components.RateLimitBanner
import dev.vira.app.ui.components.ViraFileRow
import dev.vira.app.ui.components.ViraLogoMark
import dev.vira.app.ui.components.ViraSectionHeader
import dev.vira.app.ui.glass.AnimatedSilkBackground
import dev.vira.app.ui.glass.LiquidGlassButton
import dev.vira.app.ui.glass.LiquidGlassConfig
import dev.vira.app.ui.glass.LiquidGlassIconButton
import dev.vira.app.ui.glass.LiquidGlassSurface
import dev.vira.app.ui.theme.ViraDimensions
import dev.vira.app.ui.theme.ViraMotion
import dev.vira.app.ui.theme.ViraThemeTokens
import dev.vira.app.utils.HashUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    hasApiKey: Boolean,
    recentHistory: List<HistorySummary>,
    activeScanState: ScanSessionState,
    rateLimitState: RateLimitState,
    hapticsEnabled: Boolean,
    onSelectFileClick: () -> Unit,
    onCheckHashSubmit: (String) -> Unit,
    onOpenActiveScan: () -> Unit,
    onHistoryItemClick: (HistorySummary) -> Unit,
    onViewAllHistoryClick: () -> Unit,
    onOpenSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
    animationsEnabled: Boolean = true
) {
    val palette = ViraThemeTokens.palette
    val reducedMotion = ViraThemeTokens.reducedMotion
    var showHashSheet by remember { mutableStateOf(false) }
    var visible by remember { mutableStateOf(reducedMotion) }

    LaunchedEffect(Unit) {
        visible = true
    }

    AnimatedSilkBackground(
        animationsEnabled = animationsEnabled,
        intensity = 1.0f,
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
            // Minimalist header: original Vira logo + wordmark + Liquid Glass settings button
            item(key = "header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 28.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ViraLogoMark(size = 26.dp)
                        Text(
                            text = "Vira",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = (-0.5).sp
                            ),
                            color = palette.primaryText
                        )
                    }
                    LiquidGlassIconButton(
                        onClick = onOpenSettingsClick,
                        size = ViraDimensions.HeaderIconButtonSize,
                        hapticsEnabled = hapticsEnabled
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = "Settings",
                            tint = palette.primaryText,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Minimal left-aligned heading
            item(key = "heading") {
                AnimatedVisibility(
                    visible = visible,
                    enter = fadeIn(tween(ViraMotion.ScreenTransitionDurationMs)) +
                        slideInVertically(tween(ViraMotion.ScreenTransitionDurationMs)) { it / 6 }
                ) {
                    Text(
                        text = "Scan",
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = 38.sp,
                            lineHeight = 44.sp,
                            fontWeight = FontWeight.Normal,
                            letterSpacing = (-1.1).sp
                        ),
                        color = palette.primaryText,
                        modifier = Modifier.padding(bottom = 22.dp)
                    )
                }
            }

            // Subtle missing API key prompt
            if (!hasApiKey) {
                item(key = "missing_api_key") {
                    LiquidGlassSurface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp),
                        config = LiquidGlassConfig(
                            cornerRadius = 20.dp,
                            refractStrength = 16f,
                            dispersion = 2.6f,
                            tintAlpha = 0.28f,
                            specularStrength = 0.75f,
                            shadowElevation = 6.dp
                        ),
                        onClick = onOpenSettingsClick,
                        hapticsEnabled = hapticsEnabled,
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Key,
                                contentDescription = null,
                                tint = palette.primaryText,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Add VirusTotal API key",
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                    color = palette.primaryText
                                )
                                Text(
                                    text = "Configure your free key in Settings",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.secondaryText
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                contentDescription = null,
                                tint = palette.secondaryText,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Active background scan indicator
            if (activeScanState.isActive) {
                item(key = "active_scan_banner") {
                    LiquidGlassSurface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp),
                        config = LiquidGlassConfig(
                            cornerRadius = 22.dp,
                            refractStrength = 18f,
                            dispersion = 3.0f,
                            tintAlpha = 0.26f,
                            specularStrength = 0.85f,
                            shadowElevation = 8.dp
                        ),
                        onClick = onOpenActiveScan,
                        hapticsEnabled = hapticsEnabled,
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = activeScanState.fileName,
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                    color = palette.primaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "View",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.primaryText
                                )
                            }
                            Text(
                                text = activeScanState.statusDetail,
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.secondaryText
                            )
                            val fraction = activeScanState.progressFraction
                            if (fraction != null) {
                                LinearProgressIndicator(
                                    progress = { fraction },
                                    color = palette.primaryText,
                                    trackColor = palette.divider,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(2.dp)
                                )
                            } else {
                                LinearProgressIndicator(
                                    color = palette.primaryText,
                                    trackColor = palette.divider,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(2.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (rateLimitState.isRateLimited) {
                item(key = "rate_limit_banner") {
                    RateLimitBanner(
                        rateLimitState = rateLimitState,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )
                }
            }

            // SIGNATURE ELEMENT: Horizontal capsule Liquid Glass "Select file" control
            item(key = "select_file_glass") {
                LiquidGlassButton(
                    onClick = onSelectFileClick,
                    cornerRadius = 999.dp,
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(ViraDimensions.PrimaryControlHeight)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 24.dp, end = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FolderOpen,
                            contentDescription = null,
                            tint = palette.primaryText,
                            modifier = Modifier.size(26.dp)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Select file",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.Medium,
                                    letterSpacing = (-0.25).sp
                                ),
                                color = palette.primaryText
                            )
                            Text(
                                text = "Check with VirusTotal",
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                                color = palette.secondaryText
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .background(palette.contrastingActionBg, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                contentDescription = null,
                                tint = palette.contrastingActionFg,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Refined "Check hash" secondary button with clear contrast
            item(key = "check_hash_action") {
                val shape = RoundedCornerShape(16.dp)
                val bgColor = when {
                    palette.isOled -> Color.White.copy(alpha = 0.09f)
                    palette.isDark -> Color.White.copy(alpha = 0.08f)
                    else -> Color.White.copy(alpha = 0.88f)
                }
                val borderColor = if (palette.isDark) {
                    Color.White.copy(alpha = 0.16f)
                } else {
                    Color.Black.copy(alpha = 0.12f)
                }

                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clip(shape)
                        .background(bgColor)
                        .border(width = ViraDimensions.HairlineThickness, color = borderColor, shape = shape)
                        .clickable { showHashSheet = true }
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Tag,
                        contentDescription = null,
                        tint = palette.primaryText,
                        modifier = Modifier.size(19.dp)
                    )
                    Text(
                        text = "Check hash",
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                        color = palette.primaryText,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                        contentDescription = null,
                        tint = palette.secondaryText,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Spacer(modifier = Modifier.height(30.dp))
            }

            // Flat Recent Scans section
            item(key = "recent_header") {
                ViraSectionHeader(
                    title = "Recent scans",
                    actionLabel = if (recentHistory.isNotEmpty()) "History" else null,
                    onActionClick = onViewAllHistoryClick,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            if (recentHistory.isEmpty()) {
                item(key = "empty_recent") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        HorizontalDivider(
                            thickness = ViraDimensions.HairlineThickness,
                            color = palette.hairline
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "No recent scans",
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.secondaryText
                        )
                        Text(
                            text = "Select a file above or share one from any app to Scan with Vira.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.mutedText
                        )
                    }
                }
            } else {
                itemsIndexed(
                    items = recentHistory,
                    key = { _, item -> item.id }
                ) { index, item ->
                    ViraFileRow(
                        item = item,
                        onClick = { onHistoryItemClick(item) },
                        showDivider = index < recentHistory.lastIndex
                    )
                }
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(28.dp))
            }
        }
    }

    if (showHashSheet) {
        HashLookupBottomSheet(
            onDismiss = { showHashSheet = false },
            onSubmit = { hash ->
                showHashSheet = false
                onCheckHashSubmit(hash)
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HashLookupBottomSheet(
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit
) {
    val palette = ViraThemeTokens.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val clipboard = LocalClipboardManager.current
    var input by remember { mutableStateOf("") }
    val detectedType = remember(input) { HashUtils.detectHashType(input) }
    val showValidationError = input.isNotBlank() && detectedType == null

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (palette.isDark) Color(0xFF14161B) else Color(0xFFF8F9FB),
        contentColor = palette.primaryText,
        scrimColor = Color.Black.copy(alpha = if (palette.isDark) 0.62f else 0.35f),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Check hash",
                style = MaterialTheme.typography.headlineSmall,
                color = palette.primaryText
            )
            Text(
                text = "Paste an MD5, SHA-1, or SHA-256 hash to check its existing VirusTotal report without uploading a file.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.secondaryText
            )

            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("File hash") },
                placeholder = { Text("SHA-256, SHA-1, or MD5") },
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = FontFamily.Monospace,
                    color = palette.primaryText
                ),
                trailingIcon = {
                    IconButton(onClick = {
                        val pasted = clipboard.getText()?.text?.trim().orEmpty()
                        if (pasted.isNotEmpty()) input = pasted
                    }) {
                        Icon(
                            imageVector = Icons.Outlined.ContentPaste,
                            contentDescription = "Paste hash",
                            tint = palette.secondaryText
                        )
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.primaryText.copy(alpha = 0.55f),
                    unfocusedBorderColor = palette.divider,
                    focusedLabelColor = palette.primaryText,
                    unfocusedLabelColor = palette.mutedText,
                    cursorColor = palette.primaryText
                ),
                isError = showValidationError,
                supportingText = {
                    Text(
                        text = when {
                            detectedType != null -> "Detected ${detectedType.displayName} hash"
                            showValidationError -> "Enter 32 (MD5), 40 (SHA-1), or 64 (SHA-256) hex characters"
                            else -> "Vira does not monitor your clipboard automatically"
                        },
                        color = if (detectedType != null) ViraThemeTokens.semantic.positive else palette.mutedText
                    )
                },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(16.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = CircleShape
                ) {
                    Text("Cancel", color = palette.primaryText)
                }
                Button(
                    onClick = { onSubmit(input) },
                    enabled = detectedType != null,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.contrastingActionBg,
                        contentColor = palette.contrastingActionFg
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = CircleShape
                ) {
                    Text("Check report")
                }
            }
        }
    }
}
