package dev.vira.app.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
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
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import dev.vira.app.domain.model.ThemeMode

@Immutable
data class SemanticColors(
    val positive: Color,
    val positiveContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val threat: Color,
    val threatContainer: Color,
    val unknown: Color,
    val processing: Color,
    val neutralContainer: Color
)

@Immutable
data class ViraPalette(
    val isDark: Boolean,
    val isOled: Boolean,
    val background: Color,
    val secondaryBackground: Color,
    val elevatedSurface: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val mutedText: Color,
    val divider: Color,
    val hairline: Color,
    val brandMint: Color,
    val brandIndigo: Color,
    val glassTint: Color,
    val glassEdgeHighlight: Color,
    val glassShadow: Color,
    val contrastingActionBg: Color,
    val contrastingActionFg: Color
)

object ViraDimensions {
    val ScreenHorizontalPadding = 22.dp
    val SectionSpacing = 28.dp
    val ComponentSpacing = 14.dp
    val InternalPadding = 18.dp
    val MinTouchTarget = 48.dp
    val FileRowHeight = 68.dp
    val PrimaryControlHeight = 80.dp
    val HeaderIconButtonSize = 44.dp
    val HairlineThickness = 0.75.dp
}

object ViraMotion {
    const val PressScalePrimary = 0.968f
    const val PressScaleIcon = 0.93f
    const val PressDurationMs = 110
    const val SmallStateDurationMs = 180
    const val ScreenTransitionDurationMs = 280
    const val SheetTransitionDurationMs = 340
    const val BackgroundCycleSeconds = 38f
    const val ListStaggerDelayMs = 38

    val GlassPressSpring = spring<Float>(
        dampingRatio = 0.62f,
        stiffness = 520f
    )

    val GlassSettleSpring = spring<Float>(
        dampingRatio = 0.72f,
        stiffness = 380f
    )

    val ContentRevealSpring = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 360f
    )
}

private val DarkSemanticColors = SemanticColors(
    positive = Color(0xFFA8D5B5),
    positiveContainer = Color(0x1FA8D5B5),
    warning = Color(0xFFE8BE79),
    warningContainer = Color(0x1FE8BE79),
    threat = Color(0xFFF28B82),
    threatContainer = Color(0x1FF28B82),
    unknown = Color(0xFFA2A4AC),
    processing = Color(0xFF9DB9E8),
    neutralContainer = Color(0x14FFFFFF)
)

private val LightSemanticColors = SemanticColors(
    positive = Color(0xFF2B7A4B),
    positiveContainer = Color(0x1A2B7A4B),
    warning = Color(0xFF9A6612),
    warningContainer = Color(0x1A9A6612),
    threat = Color(0xFFB83227),
    threatContainer = Color(0x1AB83227),
    unknown = Color(0xFF626770),
    processing = Color(0xFF2F5DA8),
    neutralContainer = Color(0x0D000000)
)

private val DarkViraPalette = ViraPalette(
    isDark = true,
    isOled = false,
    background = Color(0xFF0C0D10),
    secondaryBackground = Color(0xFF111216),
    elevatedSurface = Color(0xFF1A1C21),
    primaryText = Color(0xFFF5F5F7),
    secondaryText = Color(0xFFA2A4AC),
    mutedText = Color(0xFF898D96),
    divider = Color(0x1CFFFFFF),
    hairline = Color(0x14FFFFFF),
    brandMint = Color(0xFF39E3AE),
    brandIndigo = Color(0xFF607DFF),
    glassTint = Color(0x14FFFFFF),
    glassEdgeHighlight = Color(0x4DFFFFFF),
    glassShadow = Color(0x66000000),
    contrastingActionBg = Color(0xFFF5F5F7),
    contrastingActionFg = Color(0xFF0C0D10)
)

private val OledViraPalette = DarkViraPalette.copy(
    isOled = true,
    background = Color(0xFF000000),
    secondaryBackground = Color(0xFF060709),
    elevatedSurface = Color(0xFF111317),
    divider = Color(0x1AFFFFFF),
    hairline = Color(0x12FFFFFF),
    glassTint = Color(0x10FFFFFF),
    glassEdgeHighlight = Color(0x3DFFFFFF)
)

private val LightViraPalette = ViraPalette(
    isDark = false,
    isOled = false,
    background = Color(0xFFF4F5F7),
    secondaryBackground = Color(0xFFECEEF2),
    elevatedSurface = Color(0xFFFFFFFF),
    primaryText = Color(0xFF121418),
    secondaryText = Color(0xFF565B64),
    mutedText = Color(0xFF707682),
    divider = Color(0x14000000),
    hairline = Color(0x10000000),
    brandMint = Color(0xFF12B986),
    brandIndigo = Color(0xFF4262EA),
    glassTint = Color(0x52FFFFFF),
    glassEdgeHighlight = Color(0x99FFFFFF),
    glassShadow = Color(0x20000000),
    contrastingActionBg = Color(0xFF121418),
    contrastingActionFg = Color(0xFFF5F5F7)
)

val LocalSemanticColors = staticCompositionLocalOf { DarkSemanticColors }
val LocalViraPalette = staticCompositionLocalOf { DarkViraPalette }
val LocalReducedMotion = staticCompositionLocalOf { false }

private val ViraDarkColorScheme: ColorScheme = darkColorScheme(
    primary = Color(0xFFF5F5F7),
    onPrimary = Color(0xFF0C0D10),
    primaryContainer = Color(0xFF1A1C21),
    onPrimaryContainer = Color(0xFFF5F5F7),
    secondary = Color(0xFFA2A4AC),
    onSecondary = Color(0xFF0C0D10),
    secondaryContainer = Color(0xFF1A1C21),
    onSecondaryContainer = Color(0xFFF5F5F7),
    background = Color(0xFF0C0D10),
    onBackground = Color(0xFFF5F5F7),
    surface = Color(0xFF111216),
    onSurface = Color(0xFFF5F5F7),
    surfaceVariant = Color(0xFF1A1C21),
    onSurfaceVariant = Color(0xFFA2A4AC),
    surfaceContainerLowest = Color(0xFF08090B),
    surfaceContainerLow = Color(0xFF111216),
    surfaceContainer = Color(0xFF15171C),
    surfaceContainerHigh = Color(0xFF1A1C21),
    surfaceContainerHighest = Color(0xFF23262D),
    outline = Color(0x2EFFFFFF),
    outlineVariant = Color(0x1CFFFFFF),
    error = Color(0xFFF28B82),
    onError = Color(0xFF2B0B09),
    errorContainer = Color(0x1FF28B82),
    onErrorContainer = Color(0xFFF28B82)
)

private val ViraOledColorScheme: ColorScheme = ViraDarkColorScheme.copy(
    background = Color(0xFF000000),
    surface = Color(0xFF060709),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF07080B),
    surfaceContainer = Color(0xFF0C0E12),
    surfaceContainerHigh = Color(0xFF111317),
    surfaceContainerHighest = Color(0xFF181B21),
    outlineVariant = Color(0x1AFFFFFF)
)

private val ViraLightColorScheme: ColorScheme = lightColorScheme(
    primary = Color(0xFF121418),
    onPrimary = Color(0xFFF5F5F7),
    primaryContainer = Color(0xFFE5E8EE),
    onPrimaryContainer = Color(0xFF121418),
    secondary = Color(0xFF565B64),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFECEEF2),
    onSecondaryContainer = Color(0xFF121418),
    background = Color(0xFFF4F5F7),
    onBackground = Color(0xFF121418),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF121418),
    surfaceVariant = Color(0xFFECEEF2),
    onSurfaceVariant = Color(0xFF565B64),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF7F8FA),
    surfaceContainer = Color(0xFFECEEF2),
    surfaceContainerHigh = Color(0xFFE5E8EE),
    surfaceContainerHighest = Color(0xFFDCE0E8),
    outline = Color(0x28000000),
    outlineVariant = Color(0x14000000),
    error = Color(0xFFB83227),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0x1AB83227),
    onErrorContainer = Color(0xFFB83227)
)

private val ViraTypography = Typography(
    displayMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 44.sp,
        lineHeight = 48.sp,
        letterSpacing = (-1.2).sp,
        fontFeatureSettings = "tnum"
    ),
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 36.sp,
        lineHeight = 42.sp,
        letterSpacing = (-0.8).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.4).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 21.sp,
        lineHeight = 27.sp,
        letterSpacing = (-0.25).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 19.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.1).sp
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
        lineHeight = 18.sp,
        letterSpacing = 0.05.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.5.sp,
        lineHeight = 16.sp,
        fontFeatureSettings = "tnum"
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 11.5.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.1.sp,
        fontFeatureSettings = "tnum"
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
    val reducedMotion = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }

    val palette = when {
        useDark && oledMode -> OledViraPalette
        useDark -> DarkViraPalette
        else -> LightViraPalette
    }

    val colorScheme = when {
        dynamicColors && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val dynamic = if (useDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            if (useDark && oledMode) {
                dynamic.copy(
                    background = Color.Black,
                    surface = Color(0xFF060709),
                    surfaceContainerLowest = Color.Black
                )
            } else dynamic
        }
        useDark && oledMode -> ViraOledColorScheme
        useDark -> ViraDarkColorScheme
        else -> ViraLightColorScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = context.findActivity()?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !useDark
            controller.isAppearanceLightNavigationBars = !useDark
        }
    }

    val semanticColors = if (useDark) DarkSemanticColors else LightSemanticColors

    CompositionLocalProvider(
        LocalSemanticColors provides semanticColors,
        LocalViraPalette provides palette,
        LocalReducedMotion provides reducedMotion
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ViraTypography,
            content = content
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

object ViraThemeTokens {
    val semantic: SemanticColors
        @Composable
        get() = LocalSemanticColors.current

    val palette: ViraPalette
        @Composable
        get() = LocalViraPalette.current

    val reducedMotion: Boolean
        @Composable
        get() = LocalReducedMotion.current
}
