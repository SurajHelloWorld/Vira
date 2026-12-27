package dev.vira.app.ui.onboarding

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import dev.vira.app.ui.components.ViraLogoMark
import dev.vira.app.ui.glass.AnimatedSilkBackground
import dev.vira.app.ui.glass.LiquidGlassButton
import dev.vira.app.ui.glass.LiquidGlassConfig
import dev.vira.app.ui.glass.LiquidGlassSurface
import dev.vira.app.ui.theme.ViraDimensions
import dev.vira.app.ui.theme.ViraThemeTokens
import kotlinx.coroutines.launch

private const val VIRUSTOTAL_API_KEY_URL = "https://www.virustotal.com/gui/my-apikey"
private val API_KEY_FORMAT_REGEX = Regex("^[0-9a-fA-F]{64}$")

@Composable
fun OnboardingScreen(
    onValidateAndSaveKey: suspend (String) -> String?,
    onCompleted: () -> Unit,
    onSkipForNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = ViraThemeTokens.palette
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var apiKeyInput by remember { mutableStateOf("") }
    var showKey by remember { mutableStateOf(false) }
    var isValidating by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AnimatedSilkBackground(
        animationsEnabled = true,
        intensity = 0.95f,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ViraDimensions.ScreenHorizontalPadding, vertical = 32.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            Spacer(modifier = Modifier.height(12.dp))
            ViraLogoMark(size = 44.dp)

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Welcome to Vira",
                    style = MaterialTheme.typography.displaySmall,
                    color = palette.primaryText
                )
                Text(
                    text = "Independent, privacy-first VirusTotal client. Files are hashed locally and never uploaded without your confirmation.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = palette.secondaryText
                )
            }

            LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                config = LiquidGlassConfig(
                    cornerRadius = 22.dp,
                    refractStrength = 18f,
                    dispersion = 3.0f,
                    tintAlpha = 0.25f,
                    specularStrength = 0.85f,
                    shadowElevation = 8.dp,
                    interactive = false
                ),
                contentAlignment = Alignment.CenterStart
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Get a free API key",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.primaryText
                    )
                    Text(
                        text = "1. Sign in to a free VirusTotal account.\n2. Open your profile → API key.\n3. Copy your 64-character key and paste it below.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.secondaryText
                    )
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(VIRUSTOTAL_API_KEY_URL)))
                            }
                        },
                        shape = CircleShape
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                            contentDescription = null,
                            tint = palette.primaryText,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Open VirusTotal API key page", color = palette.primaryText)
                    }
                }
            }

            OutlinedTextField(
                value = apiKeyInput,
                onValueChange = {
                    apiKeyInput = it.trim()
                    errorMessage = null
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("VirusTotal API key") },
                placeholder = { Text("64-character hexadecimal key") },
                leadingIcon = {
                    Icon(Icons.Outlined.Key, contentDescription = null, tint = palette.secondaryText)
                },
                trailingIcon = {
                    Row {
                        IconButton(onClick = {
                            val pasted = clipboard.getText()?.text?.trim().orEmpty()
                            if (pasted.isNotEmpty()) {
                                apiKeyInput = pasted
                                errorMessage = null
                            }
                        }) {
                            Icon(Icons.Outlined.ContentPaste, contentDescription = "Paste API key", tint = palette.secondaryText)
                        }
                        IconButton(onClick = { showKey = !showKey }) {
                            Icon(
                                imageVector = if (showKey) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (showKey) "Hide API key" else "Show API key",
                                tint = palette.secondaryText
                            )
                        }
                    }
                },
                visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = FontFamily.Monospace,
                    color = palette.primaryText
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.primaryText.copy(alpha = 0.55f),
                    unfocusedBorderColor = palette.divider,
                    focusedLabelColor = palette.primaryText,
                    unfocusedLabelColor = palette.mutedText,
                    cursorColor = palette.primaryText
                ),
                singleLine = true,
                isError = errorMessage != null,
                supportingText = {
                    Text(
                        text = errorMessage ?: "Encrypted on-device with Android Keystore. Never backed up or logged.",
                        color = if (errorMessage != null) ViraThemeTokens.semantic.threat else palette.mutedText
                    )
                },
                shape = RoundedCornerShape(16.dp)
            )

            LiquidGlassButton(
                onClick = {
                    if (apiKeyInput.isBlank() || isValidating) return@LiquidGlassButton
                    val candidate = apiKeyInput.trim()
                    if (!API_KEY_FORMAT_REGEX.matches(candidate)) {
                        errorMessage = "Please enter a valid 64-character hexadecimal VirusTotal API key."
                        return@LiquidGlassButton
                    }
                    isValidating = true
                    errorMessage = null
                    scope.launch {
                        val validationError = onValidateAndSaveKey(candidate)
                        isValidating = false
                        if (validationError == null) {
                            onCompleted()
                        } else {
                            errorMessage = validationError
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                contentAlignment = Alignment.Center
            ) {
                if (isValidating) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = palette.primaryText
                        )
                        Text(
                            "Validating…",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.primaryText
                        )
                    }
                } else {
                    Text(
                        "Validate and save",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (apiKeyInput.isNotBlank()) palette.primaryText else palette.mutedText
                    )
                }
            }

            TextButton(
                onClick = onSkipForNow,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text("Set up later", color = palette.secondaryText)
            }
        }
    }
}
