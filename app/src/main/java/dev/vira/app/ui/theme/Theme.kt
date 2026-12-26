package dev.vira.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import dev.vira.app.domain.model.ThemeMode

@Immutable
data class SemanticColors(
    val positive: Color,
    val positiveContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val threat: Color,
    val threatContainer: Color,
    val neutralContainer: Color
)

private val DarkSemanticColors = SemanticColors(
    positive = Color(0xFF62D995),
    positiveContainer = Color(0xFF143324),
    warning = Color(0xFFF5BD5B),
    warningContainer = Color(0xFF3A2D12),
    threat = Color(0xFFFF7070),
    threatContainer = Color(0xFF3D1A1C),
    neutralContainer = Color(0xFF22252B)
)

private val LightSemanticColors = SemanticColors(
    positive = Color(0xFF0E7A45),
    positiveContainer = Color(0xFFDDF5E7),
    warning = Color(0xFF9C6500),
    warningContainer = Color(0xFFFFF0CE),
    threat = Color(0xFFC5221F),
    threatContainer = Color(0xFFFCE8E6),
    neutralContainer = Color(0xFFEEF1F6)
)

val LocalSemanticColors = staticCompositionLocalOf { DarkSemanticColors }

private val ViraDarkColorScheme: ColorScheme = darkColorScheme(
    primary = Color(0xFFA8C7FA),
    onPrimary = Color(0xFF062E6F),
    primaryContainer = Color(0xFF1F365C),
    onPrimaryContainer = Color(0xFFD2E3FC),
    secondary = Color(0xFFA8ADB7),
    onSecondary = Color(0xFF191B20),
    secondaryContainer = Color(0xFF22252B),
    onSecondaryContainer = Color(0xFFF1F3F4),
    background = Color(0xFF101114),
    onBackground = Color(0xFFF1F3F4),
    surface = Color(0xFF191B20),
    onSurface = Color(0xFFF1F3F4),
    surfaceVariant = Color(0xFF22252B),
    onSurfaceVariant = Color(0xFFA8ADB7),
    surfaceContainerLowest = Color(0xFF0B0C0E),
    surfaceContainerLow = Color(0xFF14161A),
    surfaceContainer = Color(0xFF191B20),
    surfaceContainerHigh = Color(0xFF22252B),
    surfaceContainerHighest = Color(0xFF2C3038),
    outline = Color(0xFF3B4049),
    outlineVariant = Color(0xFF282C34),
    error = Color(0xFFFF7070),
    onError = Color(0xFF3B0909),
    errorContainer = Color(0xFF3D1A1C),
    onErrorContainer = Color(0xFFFFB4AB)
)

private val ViraOledColorScheme: ColorScheme = ViraDarkColorScheme.copy(
    background = Color(0xFF000000),
    surface = Color(0xFF0A0B0E),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF08090B),
    surfaceContainer = Color(0xFF0F1115),
    surfaceContainerHigh = Color(0xFF16181D),
    surfaceContainerHighest = Color(0xFF1E2128),
    outlineVariant = Color(0xFF1D2026)
)

private val ViraLightColorScheme: ColorScheme = lightColorScheme(
    primary = Color(0xFF1B6EF3),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDCE8FF),
    onPrimaryContainer = Color(0xFF062E6F),
    secondary = Color(0xFF5F6368),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFEEF1F6),
    onSecondaryContainer = Color(0xFF1B1E24),
    background = Color(0xFFF7F9FC),
    onBackground = Color(0xFF14171D),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF14171D),
    surfaceVariant = Color(0xFFEEF1F6),
    onSurfaceVariant = Color(0xFF5A616E),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF4F6FA),
    surfaceContainer = Color(0xFFEEF1F6),
    surfaceContainerHigh = Color(0xFFE7EBF2),
    surfaceContainerHighest = Color(0xFFDFE4EC),
    outline = Color(0xFFC5CCD8),
    outlineVariant = Color(0xFFE0E5EE),
    error = Color(0xFFC5221F),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFCE8E6),
    onErrorContainer = Color(0xFF410E0B)
)

private val ViraTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.25).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)

@Composable
fun ViraTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    oledMode: Boolean = false,
    dynamicColors: Boolean = false,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val context = LocalContext.current
    val colorScheme = when {
        dynamicColors && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val dynamic = if (useDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            if (useDark && oledMode) {
                dynamic.copy(
                    background = Color.Black,
                    surface = Color(0xFF0A0B0E),
                    surfaceContainerLowest = Color.Black
                )
            } else dynamic
        }
        useDark && oledMode -> ViraOledColorScheme
        useDark -> ViraDarkColorScheme
        else -> ViraLightColorScheme
    }

    val semanticColors = if (useDark) DarkSemanticColors else LightSemanticColors

    CompositionLocalProvider(LocalSemanticColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ViraTypography,
            content = content
        )
    }
}

object ViraThemeTokens {
    val semantic: SemanticColors
        @Composable
        get() = LocalSemanticColors.current
}
