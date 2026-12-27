package dev.vira.app.ui.glass

import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.toSize
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import dev.vira.app.ui.theme.ViraMotion
import dev.vira.app.ui.theme.ViraThemeTokens
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Shared live silk animation clock and window metrics so every Liquid Glass surface
 * stays optically phase-locked with the animated background below it.
 */
data class SilkBackgroundMetrics(
    val timeState: State<Float>,
    val screenSize: Size,
    val silkIntensity: Float
)

private val DefaultTimeState: State<Float> = mutableFloatStateOf(0f)

val LocalSilkBackgroundMetrics = compositionLocalOf {
    SilkBackgroundMetrics(
        timeState = DefaultTimeState,
        screenSize = Size(1080f, 2400f),
        silkIntensity = 1f
    )
}

@Composable
fun AnimatedSilkBackground(
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier,
    intensity: Float = 1f,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = ViraThemeTokens.palette
    val reducedMotion = ViraThemeTokens.reducedMotion
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val shouldAnimate = animationsEnabled && !reducedMotion && lifecycleState.isAtLeast(Lifecycle.State.STARTED)

    val timeState: State<Float> = if (shouldAnimate) {
        val infiniteTransition = rememberInfiniteTransition(label = "silk_bg_clock")
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = (ViraMotion.BackgroundCycleSeconds * 1000f).toInt(),
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "silk_time"
        )
    } else {
        remember { mutableFloatStateOf(0.85f) }
    }

    var screenSize by remember { mutableStateOf(Size(1080f, 2400f)) }

    val shader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(SilkShaders.SILK_BACKGROUND_AGSL) }.getOrNull()
        } else null
    }
    val shaderBrush = remember(shader) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && shader != null) {
            ShaderBrush(shader)
        } else null
    }

    val metrics = remember(timeState, screenSize, intensity) {
        SilkBackgroundMetrics(
            timeState = timeState,
            screenSize = screenSize,
            silkIntensity = intensity
        )
    }

    CompositionLocalProvider(LocalSilkBackgroundMetrics provides metrics) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(palette.background)
                .onSizeChanged { screenSize = it.toSize() }
                .drawBehind {
                    val t = timeState.value
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && shader != null && shaderBrush != null) {
                        shader.setFloatUniform("uResolution", size.width.coerceAtLeast(1f), size.height.coerceAtLeast(1f))
                        shader.setFloatUniform("uTime", t)
                        shader.setFloatUniform(
                            "uBaseColor",
                            palette.background.red,
                            palette.background.green,
                            palette.background.blue,
                            1f
                        )
                        shader.setFloatUniform("uIsDark", if (palette.isDark) 1f else 0f)
                        shader.setFloatUniform("uIsOled", if (palette.isOled) 1f else 0f)
                        shader.setFloatUniform("uIntensity", intensity)
                        drawRect(brush = shaderBrush)
                    } else {
                        // Hardware-accelerated monochrome satin fallback for Android 10–12 (API 29–32)
                        val cx = size.width * (0.5f + 0.14f * sin(t))
                        val cy = size.height * (0.34f + 0.06f * cos(t))
                        val radius = maxOf(size.width, size.height) * 0.72f
                        val satinColor = if (palette.isDark) {
                            Color(0xFF282A2F).copy(alpha = (if (palette.isOled) 0.28f else 0.56f) * intensity)
                        } else {
                            Color(0xFFD9DCE1).copy(alpha = 0.58f * intensity)
                        }
                        val silverHighlight = if (palette.isDark) {
                            Color(0xFF4A4D55).copy(alpha = (if (palette.isOled) 0.10f else 0.18f) * intensity)
                        } else {
                            Color.White.copy(alpha = 0.45f * intensity)
                        }

                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(satinColor, Color.Transparent),
                                center = Offset(cx, cy),
                                radius = radius
                            )
                        )
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(silverHighlight, Color.Transparent),
                                center = Offset(
                                    size.width * (0.66f - 0.14f * cos(t)),
                                    size.height * (0.38f + 0.05f * sin(t))
                                ),
                                radius = radius * 0.62f
                            )
                        )
                    }
                },
            content = content
        )
    }
}
