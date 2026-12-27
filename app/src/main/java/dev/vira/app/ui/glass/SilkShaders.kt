package dev.vira.app.ui.glass

/**
 * Shared AGSL (Android Graphics Shading Language, API 33+) mathematical field
 * for Vira's animated metallic silk background and real-time Liquid Glass refraction.
 *
 * By evaluating the exact same continuous window-space field inside both the
 * background shader and each glass shader, glass surfaces visibly bend, magnify,
 * and chromatically disperse the live animated silk without CPU readbacks.
 */
internal object SilkShaders {

    private const val SHARED_SILK_FUNCTIONS = """
        // All time multipliers are exact integers so t in [0, 2*PI] loops with ZERO seam or jump.
        float2 warpFold(float2 p, float t) {
            float a = sin(p.y * 1.40 + t * 1.0) * 0.36 + cos(p.x * 1.10 - t * 1.0) * 0.22;
            float b = cos(p.x * 1.30 + t * 1.0) * 0.32 - sin(p.y * 1.55 - t * 1.0) * 0.20;
            return p + float2(a, b);
        }

        half3 sampleSilkField(
            float2 screenPos,
            float2 screenSize,
            float t,
            half3 baseColor,
            float isDark,
            float isOled,
            float intensity
        ) {
            float minDim = max(1.0, min(screenSize.x, screenSize.y));
            float2 uv = (screenPos - 0.5 * screenSize) / minDim;

            // Concentrate soft satin illumination around the hero & primary glass region
            float2 focus = uv - float2(0.0, -0.14);
            float radial = length(focus * float2(0.90, 1.18));
            float envelope = smoothstep(1.16, 0.06, radial) * intensity;

            // Smooth domain-warped folds resembling brushed titanium / matte smoked silk
            float2 drift = float2(0.16 * sin(t * 1.0), 0.11 * cos(t * 1.0));
            float2 p1 = warpFold(uv * 1.55 + drift, t);
            float2 p2 = warpFold(p1 * 1.12 + float2(-0.12, 0.20), -t + 1.35);

            float wave1 = sin(p1.x * 2.05 + p1.y * 1.25 + t * 1.0);
            float wave2 = cos(p2.x * 1.65 - p2.y * 1.95 - t * 1.0);
            float wave3 = sin((p1.y + p2.x) * 2.35 + t * 2.0);

            float ridge = 0.5 + 0.5 * (wave1 * 0.52 + wave2 * 0.34 + wave3 * 0.14);
            float sheen = pow(clamp(ridge, 0.0, 1.0), 2.5);
            float satin = pow(clamp(0.5 + 0.5 * wave2, 0.0, 1.0), 1.8);

            // Restrained, timeless monochrome palette: charcoal, brushed titanium, smoked silver
            half3 darkCharcoal = half3(0.085, 0.088, 0.096);
            half3 darkTitanium = half3(0.195, 0.200, 0.214);
            half3 smokedSilver = half3(0.305, 0.312, 0.330);

            half3 lightPorcelain = half3(0.91, 0.915, 0.925);
            half3 lightSilver = half3(0.80, 0.808, 0.822);
            half3 lightPearl = half3(0.86, 0.866, 0.878);

            if (isDark > 0.5) {
                half3 silk = mix(darkCharcoal, darkTitanium, satin * 0.65);
                silk = mix(silk, smokedSilver, sheen * 0.72);

                float oledScale = mix(1.0, 0.46, isOled);
                half3 lifted = baseColor + (silk - baseColor * 0.28) * (envelope * oledScale * 0.76);
                return clamp(lifted, half3(0.0), half3(1.0));
            } else {
                half3 silk = mix(lightPorcelain, lightSilver, sheen * 0.58);
                silk = mix(silk, lightPearl, satin * 0.35);

                half3 blended = mix(baseColor, silk, envelope * 0.56);
                return clamp(blended, half3(0.0), half3(1.0));
            }
        }
    """

    const val SILK_BACKGROUND_AGSL = """
        uniform float2 uResolution;
        uniform float uTime;
        uniform float4 uBaseColor;
        uniform float uIsDark;
        uniform float uIsOled;
        uniform float uIntensity;

        $SHARED_SILK_FUNCTIONS

        half4 main(float2 fragCoord) {
            half3 col = sampleSilkField(
                fragCoord,
                uResolution,
                uTime,
                uBaseColor.rgb,
                uIsDark,
                uIsOled,
                uIntensity
            );
            // Subtle micro-dither to prevent 8-bit gradient banding on OLED screens
            float dither = fract(sin(dot(fragCoord, float2(12.9898, 78.233))) * 43758.5453) - 0.5;
            col += half3(dither / 255.0);
            return half4(col, 1.0);
        }
    """

    const val LIQUID_GLASS_AGSL = """
        uniform float2 uResolution;
        uniform float2 uScreenSize;
        uniform float2 uOrigin;
        uniform float uCornerRadius;
        uniform float uTime;
        uniform float2 uTouchPos;
        uniform float uPress;
        uniform float uRipple;
        uniform float uRefractStrength;
        uniform float uDispersion;
        uniform float uTintAlpha;
        uniform float uSpecularStrength;
        uniform float uIsDark;
        uniform float uIsOled;
        uniform float4 uBaseColor;
        uniform float uSilkIntensity;

        $SHARED_SILK_FUNCTIONS

        float sdRoundedBox(float2 p, float2 b, float r) {
            float2 q = abs(p) - b + float2(r);
            return length(max(q, float2(0.0))) + min(max(q.x, q.y), 0.0) - r;
        }

        float2 gradRoundedBox(float2 p, float2 b, float r) {
            float e = 1.5;
            float dx = sdRoundedBox(p + float2(e, 0.0), b, r) - sdRoundedBox(p - float2(e, 0.0), b, r);
            float dy = sdRoundedBox(p + float2(0.0, e), b, r) - sdRoundedBox(p - float2(0.0, e), b, r);
            float2 g = float2(dx, dy);
            float len = length(g);
            return len > 0.0001 ? g / len : float2(0.0, -1.0);
        }

        half4 main(float2 fragCoord) {
            float2 halfSize = 0.5 * uResolution;
            float r = min(uCornerRadius, min(halfSize.x, halfSize.y));
            float2 p = fragCoord - halfSize;

            float sd = sdRoundedBox(p, halfSize, r);
            // Smooth antialiasing at outer capsule boundary
            float shapeAlpha = 1.0 - smoothstep(-1.0, 1.0, sd);
            if (shapeAlpha <= 0.001) {
                return half4(0.0);
            }

            float minHalf = max(1.0, min(halfSize.x, halfSize.y));
            // Distance inward from edge: 0 at rim, 1 in deep interior
            float edgeDist = clamp(-sd / (minHalf * 0.62), 0.0, 1.0);
            float rimMask = pow(1.0 - edgeDist, 2.15);
            float outerRim = 1.0 - smoothstep(0.0, 3.2, -sd);
            float bevel = 1.0 - smoothstep(0.0, minHalf * 0.42, -sd);

            float2 normal = gradRoundedBox(p, halfSize, r);

            // Localized touch lens deformation & elastic travelling ripple
            float2 toTouch = fragCoord - uTouchPos;
            float touchDist = length(toTouch);
            float touchDirLen = max(1.0, touchDist);
            float2 touchDir = toTouch / touchDirLen;
            float touchRadius = max(uResolution.x, uResolution.y) * 0.58;
            float touchInfluence = exp(-touchDist * touchDist / (touchRadius * touchRadius * 0.24)) * uPress;

            float rippleWave = 0.0;
            if (uRipple > 0.001 && uRipple < 0.999) {
                float rippleR = uRipple * max(uResolution.x, uResolution.y) * 0.85;
                float ringBand = exp(-pow((touchDist - rippleR) / 28.0, 2.0));
                rippleWave = sin((touchDist - rippleR) * 0.14) * ringBand * (1.0 - uRipple);
            }

            // World-space coordinate under the glass pixel
            float2 worldPos = uOrigin + fragCoord;

            // Subtle convex magnification near center + stronger refraction along curved rim
            float2 lensMagnify = -p * (0.045 + 0.03 * uPress) * (1.0 - rimMask * 0.5);
            float2 rimBend = -normal * uRefractStrength * (rimMask * 0.92 + bevel * 0.22);
            float2 touchWarp = -touchDir * (touchInfluence * 18.0 + rippleWave * 10.0);
            float2 refractedPos = worldPos + lensMagnify + rimBend + touchWarp;

            // Subtle RGB chromatic dispersion restricted tightly to curved edges
            float disp = uDispersion * (rimMask * 1.1 + outerRim * 0.85 + touchInfluence * 0.35);
            float2 dispVec = normal * disp;

            half3 bgR = sampleSilkField(
                refractedPos + dispVec * 1.0,
                uScreenSize, uTime, uBaseColor.rgb, uIsDark, uIsOled, uSilkIntensity * 1.10
            );
            half3 bgG = sampleSilkField(
                refractedPos,
                uScreenSize, uTime, uBaseColor.rgb, uIsDark, uIsOled, uSilkIntensity * 1.10
            );
            half3 bgB = sampleSilkField(
                refractedPos - dispVec * 1.0,
                uScreenSize, uTime, uBaseColor.rgb, uIsDark, uIsOled, uSilkIntensity * 1.10
            );
            half3 refracted = half3(bgR.r, bgG.g, bgB.b);

            // Restrained neutral glass body tint preserving transparency and text legibility
            if (uIsDark > 0.5) {
                half3 bodyTint = half3(0.115, 0.118, 0.128);
                refracted = mix(refracted, bodyTint, uTintAlpha * (0.65 + 0.35 * (1.0 - rimMask)));
                refracted += half3(0.026, 0.027, 0.030) * (1.0 - rimMask * 0.35);
            } else {
                half3 bodyTint = half3(0.985, 0.986, 0.99);
                refracted = mix(refracted, bodyTint, uTintAlpha * 0.92);
            }

            // Fresnel-inspired curved edge reflection
            float lightAngleTop = clamp(dot(normal, normalize(float2(-0.42, -0.90))), 0.0, 1.0);
            float lightAngleBot = clamp(dot(normal, normalize(float2(0.42, 0.90))), 0.0, 1.0);
            float movingSpec = pow(clamp(dot(normal, normalize(touchDir)), 0.0, 1.0), 4.0) * touchInfluence;

            float rimFresnel = outerRim * (0.45 + 0.55 * lightAngleTop + 0.26 * lightAngleBot);
            float innerGlow = pow(bevel, 2.4) * (0.12 + 0.24 * lightAngleTop);

            // Clean neutral silver/white reflections (no green/indigo glow)
            half3 edgeSilver = uIsDark > 0.5 ? half3(0.94, 0.95, 0.97) : half3(1.0, 1.0, 1.0);
            half3 edgeCool = uIsDark > 0.5 ? half3(0.84, 0.86, 0.90) : half3(0.95, 0.96, 0.98);
            float sideTint = smoothstep(-0.8, 0.8, normal.x);
            half3 edgeColor = mix(edgeCool, edgeSilver, sideTint);

            // Thin crisp specular reflection band along the upper-left curve
            float topHighlightBand = (1.0 - smoothstep(0.0, 2.0, -sd)) * pow(lightAngleTop, 1.7);
            float bottomCaustic = (1.0 - smoothstep(0.0, 2.4, -sd)) * pow(lightAngleBot, 2.2) * 0.50;

            refracted += edgeColor * ((rimFresnel * 0.34 + innerGlow * 0.24 + movingSpec * 0.36) * uSpecularStrength);
            refracted += edgeSilver * ((topHighlightBand * 0.48 + bottomCaustic * 0.28) * uSpecularStrength);

            // Soft neutral touch illumination pool
            float touchSheen = exp(-touchDist * touchDist / (touchRadius * touchRadius * 0.16)) * uPress;
            refracted += edgeSilver * (touchSheen * (uIsDark > 0.5 ? 0.09 : 0.14));

            // Subtle elastic ripple glint
            refracted += edgeSilver * (max(0.0, rippleWave) * 0.16 * uSpecularStrength);

            return half4(clamp(refracted, half3(0.0), half3(1.0)) * shapeAlpha, shapeAlpha);
        }
    """
}
