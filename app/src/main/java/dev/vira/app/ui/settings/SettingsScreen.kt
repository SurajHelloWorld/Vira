package dev.vira.app.ui.settings

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Animation
import androidx.compose.material.icons.outlined.AutoDelete
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.NetworkCheck
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import dev.vira.app.BuildConfig
import dev.vira.app.data.preferences.UserSettings
import dev.vira.app.domain.model.AutoDeleteHistory
import dev.vira.app.domain.model.CacheFreshness
import dev.vira.app.domain.model.RateLimitState
import dev.vira.app.domain.model.ThemeMode
import dev.vira.app.ui.components.ViraLogoMark
import dev.vira.app.ui.glass.AnimatedSilkBackground
import dev.vira.app.ui.glass.LiquidGlassIconButton
import dev.vira.app.ui.theme.ViraDimensions
import dev.vira.app.ui.theme.ViraThemeTokens
import dev.vira.app.utils.HashUtils
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    settings: UserSettings,
    maskedApiKey: String?,
    rateLimitState: RateLimitState,
    onBack: () -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onOledModeChange: (Boolean) -> Unit,
    onDynamicColorsChange: (Boolean) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onAnimationsChange: (Boolean) -> Unit,
    onHashOnlyChange: (Boolean) -> Unit,
    onWifiOnlyChange: (Boolean) -> Unit,
    onNotificationsChange: (Boolean) -> Unit,
    onCacheFreshnessChange: (CacheFreshness) -> Unit,
    onHistoryEnabledChange: (Boolean) -> Unit,
    onAutoDeleteChange: (AutoDeleteHistory) -> Unit,
    onClearHistory: () -> Unit,
    onClearTempFiles: () -> Long,
    onSaveApiKey: (String) -> Boolean,
    onRemoveApiKey: () -> Unit,
    onTestConnection: suspend () -> String,
    modifier: Modifier = Modifier
) {
    val palette = ViraThemeTokens.palette
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showThemeDialog by remember { mutableStateOf(false) }
    var showFreshnessDialog by remember { mutableStateOf(false) }
    var showAutoDeleteDialog by remember { mutableStateOf(false) }
    var showApiKeyDialog by remember { mutableStateOf(false) }
    var showClearHistoryDialog by remember { mutableStateOf(false) }
    var isTestingConnection by remember { mutableStateOf(false) }

    AnimatedSilkBackground(
        animationsEnabled = settings.animationsEnabled,
        intensity = 0.62f,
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
            item(key = "header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 20.dp),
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
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.primaryText
                    )
                }
            }

            item(key = "general") {
                SettingsSectionHeader("General")
                SettingsActionRow(
                    icon = Icons.Outlined.Palette,
                    title = "Theme",
                    subtitle = when (settings.themeMode) {
                        ThemeMode.SYSTEM -> "System default"
                        ThemeMode.LIGHT -> "Light"
                        ThemeMode.DARK -> "Dark"
                    },
                    onClick = { showThemeDialog = true }
                )
                SettingsToggleRow(
                    icon = Icons.Outlined.Contrast,
                    title = "Pure black OLED mode",
                    subtitle = "True black base in dark theme",
                    checked = settings.oledMode,
                    onCheckedChange = onOledModeChange
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    SettingsToggleRow(
                        icon = Icons.Outlined.Palette,
                        title = "Dynamic colours",
                        subtitle = "Match Material You wallpaper palette",
                        checked = settings.dynamicColors,
                        onCheckedChange = onDynamicColorsChange
                    )
                }
                SettingsToggleRow(
                    icon = Icons.Outlined.Vibration,
                    title = "Haptic feedback",
                    subtitle = "Subtle tactile response on actions",
                    checked = settings.hapticFeedback,
                    onCheckedChange = onHapticsChange
                )
                SettingsToggleRow(
                    icon = Icons.Outlined.Animation,
                    title = "Animations",
                    subtitle = "Silk background, glass ripples, and transitions",
                    checked = settings.animationsEnabled,
                    onCheckedChange = onAnimationsChange,
                    showDivider = false
                )
            }

            item(key = "scanning") {
                Spacer(Modifier.height(24.dp))
                SettingsSectionHeader("Scanning")
                SettingsToggleRow(
                    icon = Icons.Outlined.Fingerprint,
                    title = "Hash lookup only",
                    subtitle = "Never allow file uploads — SHA-256 only",
                    checked = settings.hashLookupOnly,
                    onCheckedChange = onHashOnlyChange
                )
                SettingsToggleRow(
                    icon = Icons.Outlined.Wifi,
                    title = "Wi-Fi only uploads",
                    subtitle = "Block uploads on mobile data",
                    checked = settings.wifiOnlyUploads,
                    onCheckedChange = onWifiOnlyChange
                )
                SettingsToggleRow(
                    icon = Icons.Outlined.Notifications,
                    title = "Completion notifications",
                    subtitle = "Notify when background analysis finishes",
                    checked = settings.completionNotifications,
                    onCheckedChange = onNotificationsChange
                )
                SettingsActionRow(
                    icon = Icons.Outlined.Schedule,
                    title = "Cached report freshness",
                    subtitle = settings.cacheFreshness.label,
                    onClick = { showFreshnessDialog = true },
                    showDivider = false
                )
            }

            item(key = "privacy") {
                Spacer(Modifier.height(24.dp))
                SettingsSectionHeader("Privacy")
                SettingsToggleRow(
                    icon = Icons.Outlined.History,
                    title = "Save scan history",
                    subtitle = "Store report summaries locally",
                    checked = settings.historyEnabled,
                    onCheckedChange = onHistoryEnabledChange
                )
                SettingsActionRow(
                    icon = Icons.Outlined.AutoDelete,
                    title = "Auto-delete history",
                    subtitle = when (settings.autoDeleteHistory) {
                        AutoDeleteHistory.NEVER -> "Never"
                        AutoDeleteHistory.SEVEN_DAYS -> "After 7 days"
                        AutoDeleteHistory.THIRTY_DAYS -> "After 30 days"
                        AutoDeleteHistory.NINETY_DAYS -> "After 90 days"
                    },
                    onClick = { showAutoDeleteDialog = true }
                )
                SettingsActionRow(
                    icon = Icons.Outlined.DeleteSweep,
                    title = "Clear scan history",
                    subtitle = "Delete all locally cached reports",
                    onClick = { showClearHistoryDialog = true }
                )
                SettingsActionRow(
                    icon = Icons.Outlined.CleaningServices,
                    title = "Clear temporary files",
                    subtitle = "Remove temporary app cache files",
                    onClick = {
                        val cleared = onClearTempFiles()
                        Toast.makeText(
                            context,
                            "Cleared ${HashUtils.formatBytes(cleared)}",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    showDivider = false
                )
            }

            item(key = "api") {
                Spacer(Modifier.height(24.dp))
                SettingsSectionHeader("API")
                SettingsActionRow(
                    icon = Icons.Outlined.Key,
                    title = "VirusTotal API key",
                    subtitle = maskedApiKey ?: "Not configured",
                    onClick = { showApiKeyDialog = true }
                )
                SettingsActionRow(
                    icon = Icons.Outlined.Speed,
                    title = "Estimated daily usage",
                    subtitle = "${rateLimitState.requestsToday} / ${rateLimitState.maxPerDay} today  ·  ${rateLimitState.requestsInLastMinute} / ${rateLimitState.maxPerMinute} this minute",
                    onClick = {}
                )
                SettingsActionRow(
                    icon = Icons.Outlined.NetworkCheck,
                    title = if (isTestingConnection) "Testing connection…" else "Test API connection",
                    subtitle = "Uses 1 request (EICAR SHA-256 lookup)",
                    onClick = {
                        if (isTestingConnection) return@SettingsActionRow
                        isTestingConnection = true
                        scope.launch {
                            val message = onTestConnection()
                            isTestingConnection = false
                            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                        }
                    },
                    showDivider = false
                )
            }

            item(key = "about") {
                Spacer(Modifier.height(24.dp))
                SettingsSectionHeader("About")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    ViraLogoMark(size = 30.dp)
                    Column {
                        Text(
                            text = "Vira",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.primaryText
                        )
                        Text(
                            text = "Version ${BuildConfig.VERSION_NAME}  ·  Independent VirusTotal client",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.mutedText
                        )
                    }
                }
                HorizontalDivider(thickness = ViraDimensions.HairlineThickness, color = palette.hairline)
                SettingsActionRow(
                    icon = Icons.Outlined.Description,
                    title = "VirusTotal documentation",
                    subtitle = "docs.virustotal.com",
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse("https://docs.virustotal.com/reference/overview"))
                            )
                        }
                    }
                )
                SettingsActionRow(
                    icon = Icons.Outlined.PrivacyTip,
                    title = "Privacy notice",
                    subtitle = "No ads, trackers, or third-party servers. Files are sent to VirusTotal only after explicit confirmation.",
                    onClick = {},
                    showDivider = false
                )
            }

            item(key = "bottom_spacer") {
                Spacer(Modifier.height(28.dp))
            }
        }
    }

    if (showThemeDialog) {
        SingleChoiceDialog(
            title = "Theme",
            options = listOf(
                ThemeMode.SYSTEM to "System default",
                ThemeMode.LIGHT to "Light",
                ThemeMode.DARK to "Dark"
            ),
            selected = settings.themeMode,
            onSelect = {
                onThemeModeChange(it)
                showThemeDialog = false
            },
            onDismiss = { showThemeDialog = false }
        )
    }

    if (showFreshnessDialog) {
        SingleChoiceDialog(
            title = "Cached report freshness",
            options = CacheFreshness.entries.map { it to it.label },
            selected = settings.cacheFreshness,
            onSelect = {
                onCacheFreshnessChange(it)
                showFreshnessDialog = false
            },
            onDismiss = { showFreshnessDialog = false }
        )
    }

    if (showAutoDeleteDialog) {
        SingleChoiceDialog(
            title = "Auto-delete history",
            options = listOf(
                AutoDeleteHistory.NEVER to "Never",
                AutoDeleteHistory.SEVEN_DAYS to "After 7 days",
                AutoDeleteHistory.THIRTY_DAYS to "After 30 days",
                AutoDeleteHistory.NINETY_DAYS to "After 90 days"
            ),
            selected = settings.autoDeleteHistory,
            onSelect = {
                onAutoDeleteChange(it)
                showAutoDeleteDialog = false
            },
            onDismiss = { showAutoDeleteDialog = false }
        )
    }

    if (showApiKeyDialog) {
        ApiKeyDialog(
            hasExistingKey = maskedApiKey != null,
            onDismiss = { showApiKeyDialog = false },
            onSave = { key ->
                val ok = onSaveApiKey(key)
                Toast.makeText(
                    context,
                    if (ok) "API key encrypted and saved" else "Failed to store API key",
                    Toast.LENGTH_SHORT
                ).show()
                if (ok) showApiKeyDialog = false
            },
            onRemove = {
                onRemoveApiKey()
                Toast.makeText(context, "API key removed", Toast.LENGTH_SHORT).show()
                showApiKeyDialog = false
            }
        )
    }

    if (showClearHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showClearHistoryDialog = false },
            containerColor = if (palette.isDark) Color(0xFF16181E) else Color(0xFFF8F9FB),
            title = { Text("Clear scan history?", color = palette.primaryText) },
            text = { Text("All locally cached reports will be permanently deleted.", color = palette.secondaryText) },
            confirmButton = {
                TextButton(onClick = {
                    showClearHistoryDialog = false
                    onClearHistory()
                    Toast.makeText(context, "Scan history cleared", Toast.LENGTH_SHORT).show()
                }) { Text("Clear", color = ViraThemeTokens.semantic.threat) }
            },
            dismissButton = {
                TextButton(onClick = { showClearHistoryDialog = false }) { Text("Cancel", color = palette.primaryText) }
            }
        )
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    val palette = ViraThemeTokens.palette
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = palette.mutedText,
        modifier = Modifier.padding(bottom = 6.dp)
    )
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    showDivider: Boolean = true
) {
    val palette = ViraThemeTokens.palette
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onCheckedChange(!checked) }
                .padding(vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.secondaryText,
                modifier = Modifier.size(21.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(text = title, style = MaterialTheme.typography.bodyLarge, color = palette.primaryText)
                Text(text = subtitle, style = MaterialTheme.typography.labelMedium, color = palette.mutedText)
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = palette.contrastingActionFg,
                    checkedTrackColor = palette.contrastingActionBg,
                    uncheckedThumbColor = palette.secondaryText,
                    uncheckedTrackColor = palette.elevatedSurface,
                    uncheckedBorderColor = palette.divider
                )
            )
        }
        if (showDivider) {
            HorizontalDivider(
                thickness = ViraDimensions.HairlineThickness,
                color = palette.hairline,
                modifier = Modifier.padding(start = 35.dp)
            )
        }
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    showDivider: Boolean = true
) {
    val palette = ViraThemeTokens.palette
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.secondaryText,
                modifier = Modifier.size(21.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(text = title, style = MaterialTheme.typography.bodyLarge, color = palette.primaryText)
                Text(text = subtitle, style = MaterialTheme.typography.labelMedium, color = palette.mutedText)
            }
        }
        if (showDivider) {
            HorizontalDivider(
                thickness = ViraDimensions.HairlineThickness,
                color = palette.hairline,
                modifier = Modifier.padding(start = 35.dp)
            )
        }
    }
}

@Composable
private fun <T> SingleChoiceDialog(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = ViraThemeTokens.palette
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (palette.isDark) Color(0xFF16181E) else Color(0xFFF8F9FB),
        title = { Text(title, color = palette.primaryText) },
        text = {
            Column {
                options.forEach { (value, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(value) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = value == selected, onClick = { onSelect(value) })
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(label, style = MaterialTheme.typography.bodyLarge, color = palette.primaryText)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = palette.primaryText) }
        }
    )
}

@Composable
private fun ApiKeyDialog(
    hasExistingKey: Boolean,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
    onRemove: () -> Unit
) {
    val palette = ViraThemeTokens.palette
    val clipboard = LocalClipboardManager.current
    var input by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (palette.isDark) Color(0xFF16181E) else Color(0xFFF8F9FB),
        title = { Text(if (hasExistingKey) "Manage API key" else "Add API key", color = palette.primaryText) },
        text = {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it.trim() },
                label = { Text("VirusTotal API key") },
                leadingIcon = { Icon(Icons.Outlined.Key, null, modifier = Modifier.size(18.dp), tint = palette.secondaryText) },
                trailingIcon = {
                    Row {
                        IconButton(onClick = {
                            clipboard.getText()?.text?.trim()?.takeIf { it.isNotEmpty() }?.let { input = it }
                        }) { Icon(Icons.Outlined.ContentPaste, "Paste", tint = palette.secondaryText) }
                        IconButton(onClick = { visible = !visible }) {
                            Icon(
                                if (visible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                if (visible) "Hide" else "Show",
                                tint = palette.secondaryText
                            )
                        }
                    }
                },
                visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace, color = palette.primaryText),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.primaryText.copy(alpha = 0.55f),
                    unfocusedBorderColor = palette.divider,
                    focusedLabelColor = palette.primaryText,
                    unfocusedLabelColor = palette.mutedText,
                    cursorColor = palette.primaryText
                ),
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )
        },
        dismissButton = {
            Row {
                if (hasExistingKey) {
                    TextButton(onClick = onRemove) {
                        Text("Remove", color = ViraThemeTokens.semantic.threat)
                    }
                }
                TextButton(onClick = onDismiss) { Text("Cancel", color = palette.secondaryText) }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(input) },
                enabled = input.length >= 32
            ) { Text("Save", color = palette.primaryText) }
        }
    )
}
