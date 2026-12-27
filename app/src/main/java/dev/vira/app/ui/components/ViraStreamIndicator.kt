package dev.vira.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.vira.app.ui.theme.ViraThemeTokens
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

private enum class StreamIconTone { MINT, LIGHT, INDIGO }

@Immutable
private data class StreamIconSpec(
    val tone: StreamIconTone,
    val isStroked: Boolean,
    val strokeWidth: Float,
    val innerScale: Float,
    val translateX: Float,
    val translateY: Float,
    val pathData: String
)

private class ParsedStreamIcon(
    val spec: StreamIconSpec,
    val path: Path
)

private object ViraStreamData {
    // Coordinate space mirrors viewBox="80 0 320 320" -> center (240, 160), radius 110
    const val VIEW_OFFSET_X = 80f
    const val VIEW_SIZE = 320f
    const val CENTER_X = 240f
    const val CENTER_Y = 160f
    const val RADIUS = 110f
    const val LINE_COUNT_HALF = 12
    const val LINE_SPACING = 9.2f
    const val LINE_FIRST_DY = 4.6f
    const val MAX_BULGE = 38f
    const val STROKE_WIDTH = 2.35f
    const val SAMPLE_SEGMENTS = 32
    const val ICON_CYCLE_SPAN = 0.21f
    const val ICON_COUNT = 16
    const val WAVE_DURATION_MS = 4000
    const val STREAM_DURATION_MS = 16000

    val CURVE_DX = floatArrayOf(
        85.7f, 80.6f, 74.9f, 69.2f, 63.8f, 59.1f, 55.3f, 52.3f, 50.0f, 48.0f, 45.7f, 42.7f, 38.9f, 34.2f, 28.8f, 23.1f, 17.4f, 12.3f, 8.0f, 4.7f, 2.1f, 0.0f, -2.1f, -4.7f, -8.0f, -12.3f, -17.4f, -23.1f, -28.8f, -34.2f, -38.9f, -42.7f, -45.7f, -48.0f, -50.0f, -52.3f, -55.3f, -59.1f, -63.8f, -69.2f, -74.9f, -80.6f, -85.7f
    )
    val CURVE_OPACITY = floatArrayOf(
        0.0f, 0.019f, 0.078f, 0.165f, 0.254f, 0.324f, 0.367f, 0.391f, 0.405f, 0.42f, 0.438f, 0.466f, 0.508f, 0.57f, 0.654f, 0.751f, 0.844f, 0.917f, 0.963f, 0.987f, 0.997f, 1.0f, 0.997f, 0.987f, 0.963f, 0.917f, 0.844f, 0.751f, 0.654f, 0.57f, 0.508f, 0.466f, 0.438f, 0.42f, 0.405f, 0.391f, 0.367f, 0.324f, 0.254f, 0.165f, 0.078f, 0.019f, 0.0f
    )
    val CURVE_SCALE = floatArrayOf(
        0.331f, 0.332f, 0.335f, 0.34f, 0.349f, 0.362f, 0.376f, 0.391f, 0.405f, 0.42f, 0.438f, 0.466f, 0.508f, 0.57f, 0.654f, 0.751f, 0.844f, 0.917f, 0.963f, 0.987f, 0.997f, 1.0f, 0.997f, 0.987f, 0.963f, 0.917f, 0.844f, 0.751f, 0.654f, 0.57f, 0.508f, 0.466f, 0.438f, 0.42f, 0.405f, 0.391f, 0.376f, 0.362f, 0.349f, 0.34f, 0.335f, 0.332f, 0.331f
    )

    val ICONS: List<StreamIconSpec> = listOf(
        StreamIconSpec(
            tone = StreamIconTone.MINT,
            isStroked = false,
            strokeWidth = 0.0f,
            innerScale = 1.750000f,
            translateX = -12.0f,
            translateY = -12.0f,
            pathData = "M18.4395 5.5586c-.675 1.1664-1.352 2.3318-2.0274 3.498-.0366-.0155-.0742-.0286-.1113-.043-1.8249-.6957-3.484-.8-4.42-.787-1.8551.0185-3.3544.4643-4.2597.8203-.084-.1494-1.7526-3.021-2.0215-3.4864a1.1451 1.1451 0 0 0-.1406-.1914c-.3312-.364-.9054-.4859-1.379-.203-.475.282-.7136.9361-.3886 1.5019 1.9466 3.3696-.0966-.2158 1.9473 3.3593.0172.031-.4946.2642-1.3926 1.0177C2.8987 12.176.452 14.772 0 18.9902h24c-.119-1.1108-.3686-2.099-.7461-3.0683-.7438-1.9118-1.8435-3.2928-2.7402-4.1836a12.1048 12.1048 0 0 0-2.1309-1.6875c.6594-1.122 1.312-2.2559 1.9649-3.3848.2077-.3615.1886-.7956-.0079-1.1191a1.1001 1.1001 0 0 0-.8515-.5332c-.5225-.0536-.9392.3128-1.0488.5449zm-.0391 8.461c.3944.5926.324 1.3306-.1563 1.6503-.4799.3197-1.188.0985-1.582-.4941-.3944-.5927-.324-1.3307.1563-1.6504.4727-.315 1.1812-.1086 1.582.4941zM7.207 13.5273c.4803.3197.5506 1.0577.1563 1.6504-.394.5926-1.1038.8138-1.584.4941-.48-.3197-.5503-1.0577-.1563-1.6504.4008-.6021 1.1087-.8106 1.584-.4941z"
        ),
        StreamIconSpec(
            tone = StreamIconTone.LIGHT,
            isStroked = false,
            strokeWidth = 0.0f,
            innerScale = 1.375000f,
            translateX = -12.0f,
            translateY = -12.0f,
            pathData = "M1.685 0v.357l1.232 1.046c1.477 1.204 1.67 1.439 1.67 2.526V24h8.646c4.537 0 9.083-1.629 9.083-6.849 0-3.082-2.174-5.458-5.186-5.797v-.067c2.475-.745 4.169-2.54 4.169-5.253 0-4.372-3.73-6.032-7.349-6.032L1.686 0zm7.176 3.664h3.524c2.383 0 3.121.327 3.844 1.013.548.521.799 1.237.801 2.07 0 .775-.267 1.466-.831 2.004-.705.676-1.674 1.011-3.443 1.011H8.862V3.664zm0 9.758h4.099c3.456 0 5.085.881 5.085 3.39 0 3.153-3.055 3.526-5.256 3.526H8.86v-6.916z"
        ),
        StreamIconSpec(
            tone = StreamIconTone.INDIGO,
            isStroked = true,
            strokeWidth = 3.0f,
            innerScale = 1.000000f,
            translateX = 0.0f,
            translateY = 0.0f,
            pathData = "M-4-17L-11 17M11-17L4 17M-15-6H18M-18 6H15"
        ),
        StreamIconSpec(
            tone = StreamIconTone.LIGHT,
            isStroked = true,
            strokeWidth = 3.0f,
            innerScale = 1.000000f,
            translateX = 0.0f,
            translateY = 0.0f,
            pathData = "M-10-19H4L15-8V15Q15 19 11 19H-11Q-15 19-15 15V-14Q-15-19-10-19ZM4-19V-10Q4-8 6-8H15M-3-17h2m-1 4h2m-3 4h2m-1 4h2m-3 4h2M-4 4h5v8h-5Z"
        ),
        StreamIconSpec(
            tone = StreamIconTone.MINT,
            isStroked = false,
            strokeWidth = 0.0f,
            innerScale = 1.583333f,
            translateX = -12.0f,
            translateY = -12.0f,
            pathData = "M10.87 22.9027c.1571 0 .2796-.1236.2796-.2824 0-.124-.0874-.2828-.2445-.2828h-.088l-.1926-.0352c-3.2382-.636-5.6358-3.5505-5.6358-6.96 0-1.4478.4376-2.8256 1.19-3.938.1229-.1593.315-.2828.5254-.0884l5.1113 5.2277c.0342.0352.122.0883.1921.0883.0875 0 .1576-.0353.1927-.0883l5.1458-5.1924c.1927-.1944.368-.1588.473.0352a7.1 7.1 0 0 1 1.19 3.9385c0 1.819-.6826 3.4622-1.8032 4.7164-.0347.0353-.087.0883-.1222.1236 0 .0353-.035.0883-.035.1235 0 .1593.1225.2828.28.2828h.0351c.035 0 .0875-.0352.1225-.0352 6.8262-2.897 6.5116-9.75 6.5116-9.75 0-3.9036-1.8384-7.4184-4.6737-9.6263-.1224-.0883-.3151-.0883-.403.0352l-6.7033 6.8534c-.1228.1235-.3154.1235-.4376 0L5.0234 1.1949c-.1225-.1235-.2797-.1235-.4022-.0352C1.8379 3.3676 0 6.8293 0 10.786c0 6.2875 4.7086 11.4806 10.7825 12.1167Z"
        ),
        StreamIconSpec(
            tone = StreamIconTone.LIGHT,
            isStroked = true,
            strokeWidth = 3.0f,
            innerScale = 1.000000f,
            translateX = 0.0f,
            translateY = 0.0f,
            pathData = "M-3-5l7-7a9 9 0 0 1 13 13l-7 7M3 5l-7 7A9 9 0 0 1-17-1l7-7M-7 5L7-5"
        ),
        StreamIconSpec(
            tone = StreamIconTone.INDIGO,
            isStroked = true,
            strokeWidth = 3.0f,
            innerScale = 1.000000f,
            translateX = 0.0f,
            translateY = 0.0f,
            pathData = "M-18-11q0-4 4-4h28q4 0 4 4v22q0 4-4 4h-28q-4 0-4-4ZM-17 9l11-11 8 8 5-5 11 10M9-7a2 2 0 1 1-4 0 2 2 0 1 1 4 0"
        ),
        StreamIconSpec(
            tone = StreamIconTone.LIGHT,
            isStroked = false,
            strokeWidth = 0.0f,
            innerScale = 1.375000f,
            translateX = -12.0f,
            translateY = -12.0f,
            pathData = "M24 23.414a.586.586 0 0 1-.586.587H.585A.586.586 0 0 1 0 23.414V.586c0-.324.262-.587.585-.587h22.829c.325 0 .586.263.586.587v22.828Zm-4.971-9.675-.04-.044-1.323 1.256a.925.925 0 0 1-1.342 1.272 1.234 1.234 0 0 1-.118-.122l-3.56-3.753 4.857-4.609c-3.034-2.858-7.795-2.984-10.765-.111-2.969 2.874-3.337 7.527-.539 10.838l5.106-4.845 3.748 3.952a2.777 2.777 0 0 0 1.995.74 2.681 2.681 0 0 0 1.772-.742c.559-.526.894-1.272.887-2.022a2.702 2.702 0 0 0-.678-1.81Zm-4.573-5.55-7.65 7.259c-2.576-4.553 2.815-10.009 7.65-7.259Z"
        ),
        StreamIconSpec(
            tone = StreamIconTone.MINT,
            isStroked = true,
            strokeWidth = 3.0f,
            innerScale = 1.000000f,
            translateX = 0.0f,
            translateY = 0.0f,
            pathData = "M-18-9L0-18L18-9L0 0ZM-18 0L0 9L18 0M-18 9L0 18L18 9"
        ),
        StreamIconSpec(
            tone = StreamIconTone.LIGHT,
            isStroked = true,
            strokeWidth = 3.0f,
            innerScale = 1.000000f,
            translateX = 0.0f,
            translateY = 0.0f,
            pathData = "M-9-10L-19 0L-9 10M9-10L19 0L9 10M5-16L-5 16"
        ),
        StreamIconSpec(
            tone = StreamIconTone.INDIGO,
            isStroked = false,
            strokeWidth = 0.0f,
            innerScale = 1.666667f,
            translateX = -12.0f,
            translateY = -12.0f,
            pathData = "M0 9.785h6.788v4.454H0zm8.666-6.33h6.668v4.453H8.666zm0 12.637h6.668v4.454H8.666zm8.522-6.307H24v4.454h-6.812zM2.792 3.455C1.372 3.814.265 5.404 0 7.425v.506h6.788V3.454zM0 16.091v.554c.24 1.926 1.276 3.466 2.624 3.9h4.188v-4.454zm24-8.184v-.506c-.265-1.998-1.372-3.587-2.792-3.972h-4.02v4.454H24zM21.376 20.57c1.324-.458 2.36-1.974 2.624-3.9v-.554h-6.812v4.454Z"
        ),
        StreamIconSpec(
            tone = StreamIconTone.LIGHT,
            isStroked = true,
            strokeWidth = 3.0f,
            innerScale = 1.000000f,
            translateX = 0.0f,
            translateY = 0.0f,
            pathData = "M18 0A18 18 0 1 1-18 0A18 18 0 1 1 18 0M-18 0H18M0-18C-11-9-11 9 0 18C11 9 11-9 0-18"
        ),
        StreamIconSpec(
            tone = StreamIconTone.MINT,
            isStroked = true,
            strokeWidth = 3.0f,
            innerScale = 1.000000f,
            translateX = 0.0f,
            translateY = 0.0f,
            pathData = "M-10-19H4L15-8V15Q15 19 11 19H-11Q-15 19-15 15V-14Q-15-19-10-19ZM4-19V-10Q4-8 6-8H15M-8 2H8M-8 10H3"
        ),
        StreamIconSpec(
            tone = StreamIconTone.LIGHT,
            isStroked = false,
            strokeWidth = 0.0f,
            innerScale = 1.458333f,
            translateX = -12.0f,
            translateY = -12.0f,
            pathData = "M10.2941 2.991a3.0286 3.0286 0 0 1 4.4499 1.2039l7.0018 14.8042a11.937 11.937 0 0 0 2.2539-6.9131C24.0464 5.4569 18.7112.047 12.0834.0004 5.4556-.0463.047 5.2889.0004 11.9167a11.9356 11.9356 0 0 0 2.2213 7.0344l.2813-.0613 4.5692-1.008c.1287-.0286.1967.1454.084.2127L3.3736 20.337a11.9563 11.9563 0 0 0 8.5431 3.6625c3.76.0267 7.1258-1.68 9.3444-4.3705L9.8095 7.5735a3.0272 3.0272 0 0 1 .4846-4.5826zm2.1493 13.6089-7.3731.64a1.302 1.302 0 1 1 .1866-2.5666l7.2031 1.6972c.1287.0314.114.2174-.0166.2294zM9.03 10.116l8.9404 7.2324c.102.0827.01.2447-.1133.198L7.1035 13.4713a1.9593 1.9593 0 1 1 1.9266-3.3552z"
        ),
        StreamIconSpec(
            tone = StreamIconTone.INDIGO,
            isStroked = true,
            strokeWidth = 3.0f,
            innerScale = 1.000000f,
            translateX = 0.0f,
            translateY = 0.0f,
            pathData = "M-18-12q0-4 4-4h28q4 0 4 4v24q0 4-4 4h-28q-4 0-4-4ZM-18-6H18M-9 9V4M0 9V0M9 9V6"
        ),
        StreamIconSpec(
            tone = StreamIconTone.LIGHT,
            isStroked = false,
            strokeWidth = 0.0f,
            innerScale = 1.000000f,
            translateX = 0.0f,
            translateY = 0.0f,
            pathData = "M-15-15H-1V-1H-15ZM1-15H15V-1H1ZM-15 1H-1V15H-15ZM1 1H15V15H1Z"
        )
    )
}

private fun sampleCurve(table: FloatArray, u: Float): Float {
    val clamped = u.coerceIn(0f, 1f)
    val scaled = clamped * (table.size - 1)
    val i0 = scaled.toInt().coerceIn(0, table.size - 2)
    val frac = scaled - i0
    return table[i0] + (table[i0 + 1] - table[i0]) * frac
}

/**
 * Native Jetpack Compose Canvas implementation of the Vira-Stream scanning animation:
 * 24 silk-textured horizontal chords parting around a central stream of 16 file/tech/security
 * icons gliding right-to-left under a sweeping mint -> pearl -> indigo sheen.
 *
 * Uses zero WebView and zero SVG runtime overhead; all vector paths are parsed once and reused.
 */
@Composable
fun ViraStreamIndicator(
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 224.dp
) {
    val palette = ViraThemeTokens.palette
    val reducedMotion = ViraThemeTokens.reducedMotion
    val animate = animationsEnabled && !reducedMotion
    val isDark = palette.isDark

    // Pre-parse all 16 icon paths once and reuse reusable Path/Stroke instances across frames.
    val parsedIcons = remember {
        ViraStreamData.ICONS.map { spec ->
            ParsedStreamIcon(
                spec = spec,
                path = PathParser().parsePathString(spec.pathData).toPath()
            )
        }
    }
    val linePath = remember { Path() }
    val lineStroke = remember { Stroke(width = ViraStreamData.STROKE_WIDTH, cap = StrokeCap.Round, join = StrokeJoin.Round) }
    val iconStrokes = remember {
        parsedIcons.map { icon ->
            if (icon.spec.isStroked) {
                Stroke(width = icon.spec.strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
            } else {
                null
            }
        }
    }

    // Smooth single-transition clocks: 4s silk wave/gradient loop, 16s icon stream loop.
    val streamPhase by if (animate) {
        rememberInfiniteTransition(label = "vira_stream").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = ViraStreamData.STREAM_DURATION_MS, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "stream_phase"
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }

    val silkColors = remember(isDark) {
        if (isDark) {
            arrayOf(
                0.00f to Color(0xFFA2B3AD),
                0.31f to Color(0xFF87CABD),
                0.50f to Color(0xFFF7FAF3),
                0.70f to Color(0xFF9EAEEB),
                1.00f to Color(0xFFA2AEC0)
            )
        } else {
            arrayOf(
                0.00f to Color(0xFF6B857D),
                0.31f to Color(0xFF3A9483),
                0.50f to Color(0xFF2B3240),
                0.70f to Color(0xFF566AC9),
                1.00f to Color(0xFF68758A)
            )
        }
    }

    val iconColors = remember(isDark) {
        if (isDark) {
            mapOf(
                StreamIconTone.MINT to Color(0xFF9BE2CD),
                StreamIconTone.LIGHT to Color(0xFFE0E4EB),
                StreamIconTone.INDIGO to Color(0xFFAEBFF2)
            )
        } else {
            mapOf(
                StreamIconTone.MINT to Color(0xFF2A8A76),
                StreamIconTone.LIGHT to Color(0xFF2B3240),
                StreamIconTone.INDIGO to Color(0xFF4B60C2)
            )
        }
    }

    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "Scanning animation" }
    ) {
        val scale = this.size.minDimension / ViraStreamData.VIEW_SIZE
        val offsetX = (this.size.width - ViraStreamData.VIEW_SIZE * scale) / 2f - ViraStreamData.VIEW_OFFSET_X * scale
        val offsetY = (this.size.height - ViraStreamData.VIEW_SIZE * scale) / 2f

        // Exact 4s harmonic tied seamlessly to the 16s stream phase (4 full wave loops per stream loop).
        val wavePhase = (streamPhase * 4f) % 1f
        val twoPi = (2.0 * PI).toFloat()
        val omegaT = wavePhase * twoPi

        // Sweeping horizontal linear gradient matching x1: -178 <-> 240, x2 = x1 + 418
        val gradX1 = 31f - 209f * cos(omegaT)
        val gradX2 = gradX1 + 418f
        val silkBrush = Brush.linearGradient(
            colorStops = silkColors,
            start = Offset(gradX1, 0f),
            end = Offset(gradX2, 0f)
        )

        withTransform({
            translate(left = offsetX, top = offsetY)
            scale(scaleX = scale, scaleY = scale, pivot = Offset.Zero)
        }) {
            // 1. Draw the 24 silk chord lines (12 top hemisphere + 12 bottom hemisphere)
            val segs = ViraStreamData.SAMPLE_SEGMENTS
            for (i in 0 until ViraStreamData.LINE_COUNT_HALF * 2) {
                val isBottom = i >= ViraStreamData.LINE_COUNT_HALF
                val idxFromEquator = if (isBottom) {
                    i - ViraStreamData.LINE_COUNT_HALF
                } else {
                    ViraStreamData.LINE_COUNT_HALF - 1 - i
                }
                val sign = if (isBottom) 1f else -1f
                val yEnd = ViraStreamData.CENTER_Y + sign * (ViraStreamData.LINE_FIRST_DY + ViraStreamData.LINE_SPACING * idxFromEquator)
                val dy = yEnd - ViraStreamData.CENTER_Y
                val halfWidth = sqrt((ViraStreamData.RADIUS * ViraStreamData.RADIUS - dy * dy).coerceAtLeast(1f))
                val xStart = ViraStreamData.CENTER_X - halfWidth
                val width = halfWidth * 2f

                // Opacity tapers from 0.414 at poles up to 0.931 nearest the center icon gap
                val equatorFactor = 1f - (idxFromEquator / (ViraStreamData.LINE_COUNT_HALF - 1f))
                val lineAlpha = 0.4145f + 0.517f * equatorFactor
                val bulgeAmp = sign * ViraStreamData.MAX_BULGE * equatorFactor
                val waveAmp = (if (isBottom) 7.4f else 5.4f) * equatorFactor

                linePath.reset()
                val phaseOffset = idxFromEquator * 0.16f + (if (isBottom) 1.35f else 0f)
                for (s in 0..segs) {
                    val u = s.toFloat() / segs
                    val x = xStart + width * u
                    val dx = x - ViraStreamData.CENTER_X
                    val normEdge = (abs(dx) / halfWidth).coerceIn(0f, 1f)

                    // Fixed-width central lens parting with smooth chord edge closure
                    val edgeWindow = 1f - normEdge.pow(6)
                    val bulge = bulgeAmp * exp(-(abs(dx) / 74f).pow(3.2f)) * edgeWindow

                    // Organic dual-harmonic silk ripple anchored at chord endpoints
                    val waveEnv = sin(PI.toFloat() * u) * edgeWindow
                    val k1 = sin(dx * 0.041f - omegaT + phaseOffset) * 0.34f
                    val k2 = sin(dx * 0.056f + omegaT * 2f - phaseOffset * 0.8f) * 0.46f +
                        sin(dx * 0.029f - omegaT * 2f + phaseOffset) * 0.24f
                    val wave = waveAmp * waveEnv * (k1 + k2)

                    val y = yEnd + bulge + wave
                    if (s == 0) {
                        linePath.moveTo(x, y)
                    } else {
                        linePath.lineTo(x, y)
                    }
                }

                drawPath(
                    path = linePath,
                    brush = silkBrush,
                    alpha = lineAlpha,
                    style = lineStroke
                )
            }

            // 2. Draw the 16 streaming icons gliding horizontally right-to-left through the gap
            val halfSpan = ViraStreamData.ICON_CYCLE_SPAN / 2f
            for (idx in 0 until ViraStreamData.ICON_COUNT) {
                // Icon 0 peaks at t=0.0, Icon k peaks at t=k/16, matching the SVG seamlessly
                val peakT = idx.toFloat() / ViraStreamData.ICON_COUNT
                var deltaT = streamPhase - peakT
                if (deltaT > 0.5f) deltaT -= 1f
                if (deltaT < -0.5f) deltaT += 1f

                if (abs(deltaT) > halfSpan) continue

                val u = (deltaT + halfSpan) / ViraStreamData.ICON_CYCLE_SPAN
                val iconAlpha = sampleCurve(ViraStreamData.CURVE_OPACITY, u)
                if (iconAlpha <= 0.005f) continue

                val dx = sampleCurve(ViraStreamData.CURVE_DX, u)
                val iconScale = sampleCurve(ViraStreamData.CURVE_SCALE, u)
                val icon = parsedIcons[idx]
                val spec = icon.spec
                val color = iconColors[spec.tone] ?: Color.White
                val stroke = iconStrokes[idx]

                withTransform({
                    translate(left = ViraStreamData.CENTER_X + dx, top = ViraStreamData.CENTER_Y)
                    scale(scaleX = iconScale, scaleY = iconScale, pivot = Offset.Zero)
                    scale(scaleX = spec.innerScale, scaleY = spec.innerScale, pivot = Offset.Zero)
                    translate(left = spec.translateX, top = spec.translateY)
                }) {
                    if (stroke != null) {
                        drawPath(
                            path = icon.path,
                            color = color,
                            alpha = iconAlpha,
                            style = stroke
                        )
                    } else {
                        drawPath(
                            path = icon.path,
                            color = color,
                            alpha = iconAlpha
                        )
                    }
                }
            }
        }
    }
}
