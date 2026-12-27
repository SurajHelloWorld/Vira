package dev.vira.app.ui.glass

import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.vira.app.ui.theme.ViraMotion
import dev.vira.app.ui.theme.ViraThemeTokens
import kotlinx.coroutines.launch

@Immutable
data class LiquidGlassConfig(
    val cornerRadius: Dp = 28.dp,
    val refractStrength: Float = 24f,
    val dispersion: Float = 1.6f,
    val tintAlpha: Float = 0.24f,
    val specularStrength: Float = 0.95f,
    val shadowElevation: Dp = 14.dp,
    val interactive: Boolean = true,
    val pressScale: Float = ViraMotion.PressScalePrimary
)

/**
 * Genuine GPU-accelerated Liquid Glass surface powered by AGSL RuntimeShader (API 33+)
 * with a clean hardware-accelerated convex sheen fallback on Android 10–12.
 *
 * Samples the shared animated metallic silk field in window space using an analytical
 * rounded-box SDF, curved normal displacement, subtle magnification, chromatic edge
 * dispersion, Fresnel rim reflections, and localized elastic touch response.
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    config: LiquidGlassConfig = LiquidGlassConfig(),
    onClick: (() -> Unit)? = null,
    hapticsEnabled: Boolean = false,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = ViraThemeTokens.palette
    val reducedMotion = ViraThemeTokens.reducedMotion
    val silkMetrics = LocalSilkBackgroundMetrics.current
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var originInWindow by remember { mutableStateOf(Offset.Zero) }
    var componentSize by remember { mutableStateOf(Size.Zero) }
    var touchPos by remember { mutableStateOf(Offset.Zero) }

    val pressAnim = remember { Animatable(0f) }
    val rippleAnim = remember { Animatable(0f) }
    val scaleAnim = remember { Animatable(1f) }

    val cornerRadiusPx = with(density) { config.cornerRadius.toPx() }
    val shape = remember(config.cornerRadius) { RoundedCornerShape(config.cornerRadius) }

    val shader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(SilkShaders.LIQUID_GLASS_AGSL) }.getOrNull()
        } else null
    }
    val shaderBrush = remember(shader) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && shader != null) {
            ShaderBrush(shader)
        } else null
    }

    val interactionModifier = if (config.interactive) {
        Modifier.pointerInput(onClick, reducedMotion) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                touchPos = down.position
                if (!reducedMotion) {
                    scope.launch { pressAnim.animateTo(1f, ViraMotion.GlassPressSpring) }
                    scope.launch { scaleAnim.animateTo(config.pressScale, ViraMotion.GlassPressSpring) }
                    scope.launch {
                        rippleAnim.snapTo(0f)
                        rippleAnim.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
                    }
                }
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    touchPos = change.position
                    if (!change.pressed) break
                }
                if (!reducedMotion) {
                    scope.launch { pressAnim.animateTo(0f, ViraMotion.GlassSettleSpring) }
                    scope.launch { scaleAnim.animateTo(1f, ViraMotion.GlassSettleSpring) }
                }
            }
        }
    } else Modifier

    val clickableModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            role = Role.Button,
            onClick = {
                if (hapticsEnabled) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                onClick()
            }
        )
    } else Modifier

    Box(
        modifier = modifier
            .graphicsLayer {
                val s = scaleAnim.value
                scaleX = s
                scaleY = s
                // Subtle tactile tilt toward touch point
                val press = pressAnim.value
                if (!reducedMotion && press > 0.001f && componentSize.width > 0f && componentSize.height > 0f) {
                    val nx = (touchPos.x / componentSize.width - 0.5f) * 2f
                    val ny = (touchPos.y / componentSize.height - 0.5f) * 2f
                    translationX = nx * 2.5f * press
                    translationY = ny * 2.5f * press
                }
            }
            .shadow(
                elevation = if (palette.isDark) config.shadowElevation else config.shadowElevation * 0.55f,
                shape = shape,
                ambientColor = palette.glassShadow,
                spotColor = palette.glassShadow,
                clip = false
            )
            .clip(shape)
            .onGloballyPositioned { coords ->
                originInWindow = coords.positionInWindow()
                componentSize = Size(coords.size.width.toFloat(), coords.size.height.toFloat())
            }
            .drawBehind {
                val t = silkMetrics.timeState.value
                val press = pressAnim.value
                val ripple = rippleAnim.value
                val effectiveCorner = minOf(cornerRadiusPx, minOf(size.width, size.height) / 2f)

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && shader != null && shaderBrush != null) {
                    val screen = silkMetrics.screenSize
                    val safeTouch = if (touchPos == Offset.Zero) Offset(size.width * 0.5f, size.height * 0.5f) else touchPos

                    shader.setFloatUniform("uResolution", size.width.coerceAtLeast(1f), size.height.coerceAtLeast(1f))
                    shader.setFloatUniform("uScreenSize", screen.width.coerceAtLeast(1f), screen.height.coerceAtLeast(1f))
                    shader.setFloatUniform("uOrigin", originInWindow.x, originInWindow.y)
                    shader.setFloatUniform("uCornerRadius", effectiveCorner)
                    shader.setFloatUniform("uTime", t)
                    shader.setFloatUniform("uTouchPos", safeTouch.x, safeTouch.y)
                    shader.setFloatUniform("uPress", press)
                    shader.setFloatUniform("uRipple", ripple)
                    shader.setFloatUniform("uRefractStrength", config.refractStrength)
                    shader.setFloatUniform("uDispersion", config.dispersion)
                    shader.setFloatUniform("uTintAlpha", if (palette.isDark) config.tintAlpha else config.tintAlpha * 1.85f)
                    shader.setFloatUniform("uSpecularStrength", if (palette.isOled) config.specularStrength * 0.85f else config.specularStrength)
                    shader.setFloatUniform("uIsDark", if (palette.isDark) 1f else 0f)
                    shader.setFloatUniform("uIsOled", if (palette.isOled) 1f else 0f)
                    shader.setFloatUniform(
                        "uBaseColor",
                        palette.background.red,
                        palette.background.green,
                        palette.background.blue,
                        1f
                    )
                    shader.setFloatUniform("uSilkIntensity", silkMetrics.silkIntensity)

                    drawRect(brush = shaderBrush)
                } else {
                    // Hardware-accelerated fallback for Android 10–12 (API 29–32)
                    val corner = CornerRadius(effectiveCorner, effectiveCorner)
                    val baseFill = if (palette.isDark) {
                        Color(0xFF1D2028).copy(alpha = (0.48f + config.tintAlpha * 0.45f).coerceIn(0.35f, 0.72f))
                    } else {
                        Color.White.copy(alpha = 0.72f)
                    }
                    drawRoundRect(color = baseFill, cornerRadius = corner)

                    // Curved convex inner luminance
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (palette.isDark) 0.14f else 0.48f),
                                Color.Transparent,
                                Color.Black.copy(alpha = if (palette.isDark) 0.14f else 0.04f)
                            )
                        ),
                        cornerRadius = corner
                    )

                    // Touch illumination pool
                    if (press > 0.01f && touchPos != Offset.Zero) {
                        drawRoundRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.16f * press),
                                    Color.Transparent
                                ),
                                center = touchPos,
                                radius = maxOf(size.width, size.height) * 0.5f
                            ),
                            cornerRadius = corner
                        )
                    }

                    // Thin crisp neutral silver specular edge rim
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                palette.glassEdgeHighlight,
                                palette.glassEdgeHighlight.copy(alpha = 0.16f),
                                palette.glassEdgeHighlight.copy(alpha = 0.10f),
                                palette.glassEdgeHighlight.copy(alpha = 0.42f)
                            )
                        ),
                        cornerRadius = corner,
                        style = Stroke(width = 1.dp.toPx())
                    )
                }
            }
            .then(interactionModifier)
            .then(clickableModifier),
        contentAlignment = contentAlignment,
        content = content
    )
}

@Composable
fun LiquidGlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 999.dp,
    hapticsEnabled: Boolean = true,
    contentAlignment: Alignment = Alignment.CenterStart,
    content: @Composable BoxScope.() -> Unit
) {
    LiquidGlassSurface(
        modifier = modifier,
        config = LiquidGlassConfig(
            cornerRadius = cornerRadius,
            refractStrength = 30f,
            dispersion = 2.0f,
            tintAlpha = 0.20f,
            specularStrength = 1.05f,
            shadowElevation = 18.dp,
            interactive = true,
            pressScale = ViraMotion.PressScalePrimary
        ),
        onClick = onClick,
        hapticsEnabled = hapticsEnabled,
        contentAlignment = contentAlignment,
        content = content
    )
}

@Composable
fun LiquidGlassIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    hapticsEnabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    LiquidGlassSurface(
        modifier = modifier.size(size),
        config = LiquidGlassConfig(
            cornerRadius = size / 2,
            refractStrength = 20f,
            dispersion = 1.4f,
            tintAlpha = 0.22f,
            specularStrength = 0.95f,
            shadowElevation = 10.dp,
            interactive = true,
            pressScale = ViraMotion.PressScaleIcon
        ),
        onClick = onClick,
        hapticsEnabled = hapticsEnabled,
        contentAlignment = Alignment.Center,
        content = content
    )
}

@Composable
fun LiquidGlassSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    val palette = ViraThemeTokens.palette
    LiquidGlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp),
        config = LiquidGlassConfig(
            cornerRadius = 25.dp,
            refractStrength = 16f,
            dispersion = 2.8f,
            tintAlpha = 0.30f,
            specularStrength = 0.8f,
            shadowElevation = 6.dp,
            interactive = false
        ),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                tint = palette.secondaryText,
                modifier = Modifier.size(19.dp)
            )
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.mutedText,
                        maxLines = 1
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = palette.primaryText),
                    cursorBrush = SolidColor(palette.primaryText),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Clear search",
                        tint = palette.secondaryText,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
