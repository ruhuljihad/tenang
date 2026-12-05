package com.example.ui.components

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.intellij.lang.annotations.Language

@Language("AGSL")
private const val LIQUID_LENS_SHADER_SRC = """
    uniform shader content;
    uniform float2 uCenter;
    uniform float2 uHalfSize;
    uniform float uRadius;
    uniform float uPopOut;
    uniform float uZoomStrength;
    uniform float uLensStrength;
    uniform float uDispersion;
    uniform float uShadowOffset;
    uniform float uShadowAlpha;

    float sdRoundedBox(float2 p, float2 b, float r) {
        float2 q = abs(p) - b + float2(r);
        return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
    }

    float2 safeNorm(float2 v) {
        float len = length(v);
        return len > 0.0001 ? (v / len) : float2(0.0, 1.0);
    }

    float2 sdRoundedBoxGrad(float2 p, float2 b, float r) {
        float2 s = float2(p.x >= 0.0 ? 1.0 : -1.0, p.y >= 0.0 ? 1.0 : -1.0);
        float2 q = abs(p) - b + float2(r);
        if (q.x > 0.0 || q.y > 0.0) {
            return s * safeNorm(max(q, float2(0.0)));
        }
        return (q.x > q.y) ? float2(s.x, 0.0) : float2(0.0, s.y);
    }

    half4 main(float2 fragCoord) {
        float pop = clamp(uPopOut, 0.0, 1.0);
        if (pop <= 0.005) {
            return content.eval(fragCoord);
        }

        // Fast early-out outside the bubble + gravitational halo + drop shadow bounds
        float boundPad = 24.0;
        float2 p = fragCoord - uCenter;
        if (abs(p.x) > uHalfSize.x + boundPad || abs(p.y) > uHalfSize.y + boundPad) {
            return content.eval(fragCoord);
        }

        float rSafe = min(uRadius, min(uHalfSize.x, uHalfSize.y));
        float d = sdRoundedBox(p, uHalfSize, rSafe);
        float maxDepth = max(min(uHalfSize.x, uHalfSize.y), 1.0);
        float2 grad = sdRoundedBoxGrad(p, uHalfSize, rSafe);
        float2 radialDir = safeNorm(p);
        float2 bendDir = safeNorm(mix(grad, radialDir, 0.35));

        // Ambient 3D drop shadow under the protruding bubble
        float2 sp = p - float2(0.0, uShadowOffset);
        float shadowD = sdRoundedBox(sp, uHalfSize + float2(3.0 * pop), rSafe + 3.0 * pop);
        float shadowMask = (1.0 - smoothstep(-2.0, 14.0 * pop + 2.0, shadowD)) * uShadowAlpha * pop;
        half4 shadowColor = half4(0.02 * shadowMask, 0.04 * shadowMask, 0.14 * shadowMask, shadowMask);

        if (d > 1.5) {
            // Subtle gravitational lensing pull right outside the bubble's meniscus rim
            float haloPull = exp(-d * 0.24) * (uLensStrength * 0.22) * pop;
            half4 outsideBase = content.eval(fragCoord - bendDir * haloPull);
            return outsideBase + shadowColor * (1.0 - outsideBase.a);
        }

        // Inside the 3D liquid crystal dome (d <= 1.5)
        float insideMask = 1.0 - smoothstep(-1.5, 1.5, d);
        float t = clamp(-d / maxDepth, 0.0, 1.0); // 0 at rim, 1 at center spine

        // 1. Convex water-droplet magnification (clear ~1.3x zoom in center, curving tighter near rim)
        float rimCurve = pow(1.0 - t, 1.85);
        float zoomScale = 1.0 - (uZoomStrength * pop);
        float domeScale = mix(zoomScale, max(zoomScale - 0.26 * pop, 0.42), rimCurve);

        // 2. Bounded SDF-normal curvature for gravitational meniscus bending (never flips/crosses zero)
        float centerFade = smoothstep(0.0, 0.35, length(p) / maxDepth);
        float normalBend = min(uLensStrength, maxDepth * 0.24) * rimCurve * pop * centerFade;
        float2 refractedP = p * domeScale - grad * normalBend;
        float2 sampleCoord = uCenter + refractedP;

        // 3. Subtle chromatic dispersion near the curved glass edge
        float disp = uDispersion * rimCurve * pop;
        half4 cR = content.eval(sampleCoord - bendDir * disp);
        half4 cG = content.eval(sampleCoord);
        half4 cB = content.eval(sampleCoord + bendDir * disp);
        half maxA = clamp(max(cG.a, max(cR.a, cB.a)), 0.0, 1.0);
        half4 refracted = half4(min(cR.r, maxA), min(cG.g, maxA), min(cB.b, maxA), maxA);

        // 4. Translucent icy-crystal body tint (clear center, slightly frosted near rim)
        float glassAlpha = (0.09 + 0.18 * rimCurve) * pop * insideMask;
        half4 glassTint = half4(0.86 * glassAlpha, 0.91 * glassAlpha, 1.0 * glassAlpha, glassAlpha);
        half4 litBubble = glassTint + refracted * (1.0 - glassTint.a);

        // 5. Glossy curved TOP & BOTTOM meniscus specular highlights
        float2 normP = p / max(uHalfSize, float2(1.0));
        float bandV = smoothstep(0.05, 0.18, t) * (1.0 - smoothstep(0.30, 0.54, t));
        float endFade = 1.0 - smoothstep(0.48, 0.92, abs(normP.x));
        float topMeniscus = bandV * smoothstep(-0.12, -0.44, normP.y) * endFade;
        float botMeniscus = bandV * smoothstep(0.12, 0.44, normP.y) * endFade;
        float specA = clamp((topMeniscus * 0.78 + botMeniscus * 0.72) * pop * insideMask, 0.0, 0.92);
        half4 specColor = half4(specA, specA, specA, specA);
        litBubble = specColor + litBubble * (1.0 - specColor.a);

        // 6. Raised 3D crystal rim highlight around the outer perimeter
        float rimLine = (1.0 - smoothstep(0.0, 3.2 + 1.2 * pop, abs(d))) * insideMask;
        float rimA = clamp(rimLine * (0.48 + 0.44 * abs(normP.y)) * (0.35 + 0.65 * pop), 0.0, 0.95);
        half4 rimColor = half4(rimA, rimA, rimA, rimA);
        litBubble = rimColor + litBubble * (1.0 - rimColor.a);

        // Blend smoothly across the anti-aliased edge
        half4 outsideEdge = content.eval(fragCoord);
        half4 blended = mix(outsideEdge, litBubble, half(insideMask));
        return blended + shadowColor * (1.0 - blended.a);
    }
"""

data class LiquidLensState(
    var centerX: Float = 0f,
    var centerY: Float = 0f,
    var halfWidth: Float = 1f,
    var halfHeight: Float = 1f,
    var cornerRadius: Float = 1f,
    var popOut: Float = 0f,
    var zoomStrength: Float = 0.22f,
    var lensStrength: Float = 16f,
    var dispersion: Float = 2.4f,
    var shadowOffset: Float = 6f,
    var shadowAlpha: Float = 0.34f
)

/**
 * Expands the measured/drawn RenderNode bounds around this composable without altering
 * the outer layout footprint consumed by parent containers.
 * This ensures RenderEffect shaders can render outward-popping shadows, rims, and
 * refracted overhang without clipping.
 */
fun Modifier.expandedRenderBounds(
    extraStart: Dp = 0.dp,
    extraTop: Dp = 0.dp,
    extraEnd: Dp = 0.dp,
    extraBottom: Dp = 0.dp
): Modifier = this.layout { measurable, constraints ->
    val startPx = extraStart.roundToPx()
    val topPx = extraTop.roundToPx()
    val endPx = extraEnd.roundToPx()
    val bottomPx = extraBottom.roundToPx()
    val extraW = startPx + endPx
    val extraH = topPx + bottomPx

    val childConstraints = constraints.copy(
        minWidth = (constraints.minWidth + extraW).coerceAtLeast(0),
        maxWidth = if (constraints.hasBoundedWidth) constraints.maxWidth + extraW else Constraints.Infinity,
        minHeight = (constraints.minHeight + extraH).coerceAtLeast(0),
        maxHeight = if (constraints.hasBoundedHeight) constraints.maxHeight + extraH else Constraints.Infinity
    )
    val placeable = measurable.measure(childConstraints)
    layout(
        width = (placeable.width - extraW).coerceAtLeast(0),
        height = (placeable.height - extraH).coerceAtLeast(0)
    ) {
        placeable.placeRelative(x = -startPx, y = -topPx)
    }
}

@Composable
fun rememberLiquidLensShader(): Any? {
    return remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            RuntimeShader(LIQUID_LENS_SHADER_SRC)
        } else {
            null
        }
    }
}

/**
 * Applies GPU-accelerated AGSL lens distortion and gravitational lensing on API 33+
 * inside the draw/graphicsLayer phase (no recompositions). When [popOut] is ~0,
 * detaches the RenderEffect so idle performance stays completely native.
 */
fun Modifier.liquidLensRenderEffect(
    shaderHolder: Any?,
    updateState: GraphicsLayerScope.(LiquidLensState) -> Unit
): Modifier {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || shaderHolder == null) {
        return this
    }
    val state = LiquidLensState()
    return this.graphicsLayer {
        this.updateState(state)
        if (state.popOut <= 0.008f || state.halfWidth <= 1f || state.halfHeight <= 1f) {
            renderEffect = null
        } else {
            renderEffect = buildComposeLiquidLensEffect(
                shader = shaderHolder as RuntimeShader,
                state = state
            )
        }
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun buildComposeLiquidLensEffect(
    shader: RuntimeShader,
    state: LiquidLensState
): androidx.compose.ui.graphics.RenderEffect {
    shader.setFloatUniform("uCenter", state.centerX, state.centerY)
    shader.setFloatUniform("uHalfSize", state.halfWidth, state.halfHeight)
    shader.setFloatUniform("uRadius", state.cornerRadius)
    shader.setFloatUniform("uPopOut", state.popOut.coerceIn(0f, 1f))
    shader.setFloatUniform("uZoomStrength", state.zoomStrength)
    shader.setFloatUniform("uLensStrength", state.lensStrength)
    shader.setFloatUniform("uDispersion", state.dispersion)
    shader.setFloatUniform("uShadowOffset", state.shadowOffset)
    shader.setFloatUniform("uShadowAlpha", state.shadowAlpha)
    return RenderEffect.createRuntimeShaderEffect(shader, "content").asComposeRenderEffect()
}
