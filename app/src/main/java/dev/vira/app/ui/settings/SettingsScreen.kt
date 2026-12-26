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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import dev.vira.app.utils.HashUtils
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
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
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showThemeDialog by remember { mutableStateOf(false) }
    var showFreshnessDialog by remember { mutableStateOf(false) }
    var showAutoDeleteDialog by remember { mutableStateOf(false) }
    var showApiKeyDialog by remember { mutableStateOf(false) }
    var showClearHistoryDialog by remember { mutableStateOf(false) }
    var isTestingConnection by remember { mutableStateOf(false) }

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
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
                title = { Text("Settings", style = MaterialTheme.typography.titleLarge) }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "general") {
                SettingsSection("General") {
                    SettingsActionRow(
                        title = "Theme",
                        subtitle = when (settings.themeMode) {
                            ThemeMode.SYSTEM -> "System default"
                            ThemeMode.LIGHT -> "Light"
                            ThemeMode.DARK -> "Dark"
                        },
                        onClick = { showThemeDialog = true }
                    )
                    SettingsToggleRow(
                        title = "Pure black OLED mode",
                        subtitle = "Uses true black background in dark theme",
                        checked = settings.oledMode,
                        onCheckedChange = onOledModeChange
                    )
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        SettingsToggleRow(
                            title = "Dynamic colours",
                            subtitle = "Match Material You wallpaper palette",
                            checked = settings.dynamicColors,
                            onCheckedChange = onDynamicColorsChange
                        )
                    }
                    SettingsToggleRow(
                        title = "Haptic feedback",
                        subtitle = "Subtle vibration on primary actions",
                        checked = settings.hapticFeedback,
                        onCheckedChange = onHapticsChange
                    )
                    SettingsToggleRow(
                        title = "Animations",
                        subtitle = "Smooth transitions and detection ring animation",
                        checked = settings.animationsEnabled,
                        onCheckedChange = onAnimationsChange
                    )
                }
            }

            item(key = "scanning") {
                SettingsSection("Scanning") {
                    SettingsToggleRow(
                        title = "Hash lookup only",
                        subtitle = "Never allow file uploads — check SHA-256 hashes only",
                        checked = settings.hashLookupOnly,
                        onCheckedChange = onHashOnlyChange
                    )
                    SettingsToggleRow(
                        title = "Wi-Fi only uploads",
                        subtitle = "Block manual file uploads on mobile data",
                        checked = settings.wifiOnlyUploads,
                        onCheckedChange = onWifiOnlyChange
                    )
                    SettingsToggleRow(
                        title = "Completion notifications",
                        subtitle = "Notify when background analysis finishes",
                        checked = settings.completionNotifications,
                        onCheckedChange = onNotificationsChange
                    )
                    SettingsActionRow(
                        title = "Cached report freshness",
                        subtitle = settings.cacheFreshness.label,
                        onClick = { showFreshnessDialog = true }
                    )
                }
            }

            item(key = "privacy") {
                SettingsSection("Privacy") {
                    SettingsToggleRow(
                        title = "Save scan history",
                        subtitle = "Store report summaries locally on device",
                        checked = settings.historyEnabled,
                        onCheckedChange = onHistoryEnabledChange
                    )
                    SettingsActionRow(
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
                        title = "Clear scan history",
                        subtitle = "Delete all locally cached reports",
                        onClick = { showClearHistoryDialog = true }
                    )
                    SettingsActionRow(
                        title = "Clear temporary files",
                        subtitle = "Remove temporary app cache files",
                        onClick = {
                            val cleared = onClearTempFiles()
                            Toast.makeText(
                                context,
                                "Cleared ${HashUtils.formatBytes(cleared)}",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    )
                }
            }

            item(key = "api") {
                SettingsSection("API") {
                    SettingsActionRow(
                        title = "VirusTotal API key",
                        subtitle = maskedApiKey ?: "Not configured",
                        onClick = { showApiKeyDialog = true }
                    )
                    SettingsActionRow(
                        title = "Estimated daily usage",
                        subtitle = "${rateLimitState.requestsToday} / ${rateLimitState.maxPerDay} requests today · ${rateLimitState.requestsInLastMinute} / ${rateLimitState.maxPerMinute} this minute",
                        onClick = {}
                    )
                    SettingsActionRow(
                        title = if (isTestingConnection) "Testing connection…" else "Test API connection",
                        subtitle = "Uses 1 API request (public EICAR SHA-256 lookup)",
                        onClick = {
                            if (isTestingConnection) return@SettingsActionRow
                            isTestingConnection = true
                            scope.launch {
                                val message = onTestConnection()
                                isTestingConnection = false
                                Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                            }
                        }
                    )
                }
            }

            item(key = "about") {
                SettingsSection("About") {
                    SettingsActionRow(
                        title = "Vira",
                        subtitle = "Version ${BuildConfig.VERSION_NAME} — Independent third-party VirusTotal API v3 client",
                        onClick = {}
                    )
                    SettingsActionRow(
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
                        title = "Privacy notice",
                        subtitle = "No ads, trackers, analytics, or third-party servers. Files are only sent to VirusTotal after your explicit confirmation.",
                        onClick = {}
                    )
                }
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(16.dp))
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
            title = { Text("Clear scan history?") },
            text = { Text("All locally cached reports will be permanently deleted.") },
            confirmButton = {
                TextButton(onClick = {
                    showClearHistoryDialog = false
                    onClearHistory()
                    Toast.makeText(context, "Scan history cleared", Toast.LENGTH_SHORT).show()
                }) { Text("Clear") }
            },
            dismissButton = {
                TextButton(onClick = { showClearHistoryDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 6.dp)
        )
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                content()
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsActionRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        Text(text = title, style = MaterialTheme.typography.bodyLarge)
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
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
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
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
                        Text(label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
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
    val clipboard = LocalClipboardManager.current
    var input by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (hasExistingKey) "Manage API key" else "Add API key") },
        text = {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it.trim() },
                label = { Text("VirusTotal API key") },
                leadingIcon = { Icon(Icons.Outlined.Key, null, modifier = Modifier.size(18.dp)) },
                trailingIcon = {
                    Row {
                        IconButton(onClick = {
                            clipboard.getText()?.text?.trim()?.takeIf { it.isNotEmpty() }?.let { input = it }
                        }) { Icon(Icons.Outlined.ContentPaste, "Paste") }
                        IconButton(onClick = { visible = !visible }) {
                            Icon(
                                if (visible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                if (visible) "Hide" else "Show"
                            )
                        }
                    }
                },
                visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )
        },
        dismissButton = {
            Row {
                if (hasExistingKey) {
                    TextButton(onClick = onRemove) {
                        Text("Remove", color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(input) },
                enabled = input.length >= 32
            ) { Text("Save") }
        }
    )
}
