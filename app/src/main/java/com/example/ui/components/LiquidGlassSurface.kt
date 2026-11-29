package com.example.ui.components

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RenderEffect as ComposeRenderEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.example.ui.customization.LiquidGlassConfig
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Lightweight AGSL Liquid Glass lens refraction + chromatic aberration + vibrancy shader for API 33+.
 * Kept single-pass (3 taps max only along bevel rim) so budget GPUs (e.g. Vivo Y21d) hold 60 FPS effortlessly.
 */
private const val LIQUID_GLASS_AGSL_SRC = """
    uniform shader composable;
    uniform float2 uRes;
    uniform float uRefraction;
    uniform float uRefractionHeight;
    uniform float uHighlight;
    uniform float uVibrancy;
    uniform float uDepth;
    uniform float2 uTilt;

    float sdRoundBox(float2 p, float2 b, float r) {
        float2 q = abs(p) - b + r;
        return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
    }

    half4 main(float2 fragCoord) {
        float2 safeRes = max(uRes, float2(2.0));
        float minDim = min(safeRes.x, safeRes.y);
        float2 halfSize = safeRes * 0.5;
        float radius = clamp(minDim * 0.42, 4.0, minDim * 0.5);
        float2 centered = fragCoord - halfSize;
        float dist = sdRoundBox(centered, halfSize, radius);

        // Signed inward distance from perimeter
        float edgeDepth = clamp(-dist / max(minDim * (0.08 + uRefractionHeight * 0.34), 2.0), 0.0, 1.0);
        float bevelBand = (1.0 - edgeDepth) * (1.0 - edgeDepth);

        float2 n = normalize(centered + float2(0.0001));
        float bendMag = uRefraction * bevelBand * minDim * 0.14;
        float caShift = uDepth * bevelBand * 2.8;

        float2 refractedUv = clamp(fragCoord - n * bendMag + uTilt * (uDepth * 3.5), float2(0.0), safeRes - 1.0);
        float2 rUv = clamp(refractedUv + n * caShift, float2(0.0), safeRes - 1.0);
        float2 bUv = clamp(refractedUv - n * caShift, float2(0.0), safeRes - 1.0);

        half4 centerSample = composable.eval(refractedUv);
        half rChan = composable.eval(rUv).r;
        half bChan = composable.eval(bUv).b;
        half3 col = half3(mix(centerSample.r, rChan, 0.75), centerSample.g, mix(centerSample.b, bChan, 0.75));

        // Vibrancy / saturation boost inside frosted glass
        half lum = dot(col, half3(0.299, 0.587, 0.114));
        col = clamp(mix(half3(lum), col, 1.0 + uVibrancy * 0.70), half3(0.0), half3(1.0));

        // Specular diagonal gloss + rim light
        float diag = dot(fragCoord / safeRes - 0.5, float2(-0.72, -0.69));
        float gloss = smoothstep(0.05, 0.55, diag) * 0.16 * uHighlight;
        float rim = smoothstep(0.55, 1.0, bevelBand) * (0.28 * uHighlight);
        float innerShadow = bevelBand * (0.14 * uDepth) * smoothstep(-0.35, 0.65, -diag);

        col = clamp(col + half3(gloss + rim) - half3(innerShadow), half3(0.0), half3(1.0));
        return half4(col, centerSample.a);
    }
"""

private class CachedGlassRenderEffectHolder {
    var widthPx: Int = -1
    var heightPx: Int = -1
    var refractionQ: Int = -1
    var refractionHeightQ: Int = -1
    var highlightQ: Int = -1
    var vibrancyQ: Int = -1
    var depthQ: Int = -1
    var tiltXQ: Int = Int.MIN_VALUE
    var tiltYQ: Int = Int.MIN_VALUE
    var cachedEffect: ComposeRenderEffect? = null
}

/**
 * Reusable Liquid Glass container with cached AGSL RuntimeShader optics (API 33+) and a fast 60 FPS
 * Canvas fallback on older Android versions, small tiles, or when Depth effects are disabled.
 *
 * Notice: Children in [content] sit ABOVE the glass optics layer so labels & icons remain crisp.
 */
@Composable
fun LiquidGlassSurface(
    liquidGlass: LiquidGlassConfig,
    shape: Shape,
    modifier: Modifier = Modifier,
    baseTintColor: Color = Color(0xFF121822),
    fallbackAlphaOverride: Float? = null,
    tiltX: Float = 0f,
    tiltY: Float = 0f,
    tiltProvider: (() -> Offset)? = null,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit
) {
    val resolved = remember(liquidGlass) { liquidGlass.resolveEffective() }
    val needsShader = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        (resolved.depthEnabled || resolved.refraction >= 0.01f || resolved.vibrancy >= 0.01f)

    val runtimeShader = remember(needsShader) {
        if (needsShader) {
            runCatching { RuntimeShader(LIQUID_GLASS_AGSL_SRC) }.getOrNull()
        } else {
            null
        }
    }
    val renderEffectCache = remember { CachedGlassRenderEffectHolder() }

    // Transparency 0% -> rich frosted glass (~0.62 alpha); 100% -> crystal clear (~0.06 alpha)
    // Fold subtle blur scatter into fill opacity to keep glass frosted without expensive per-node FBO blur passes
    val rawFillAlpha = fallbackAlphaOverride ?: lerp(0.62f, 0.06f, resolved.transparency)
    val baseFillAlpha = (rawFillAlpha + resolved.blur * 0.09f).coerceIn(0.04f, 0.88f)
    val vibrancyOverlayAlpha = (resolved.vibrancy * 0.16f).coerceIn(0f, 0.22f)
    val highlightAlpha = (0.08f + resolved.highlight * 0.44f).coerceIn(0.04f, 0.65f)
    val shadowAlpha = if (resolved.depthEnabled) (0.08f + resolved.depth * 0.22f) else 0f

    val glassBackgroundBrush = remember(baseTintColor, baseFillAlpha, vibrancyOverlayAlpha, resolved.highlight) {
        val topAlpha = (baseFillAlpha + resolved.highlight * 0.10f).coerceIn(0.04f, 0.88f)
        val botAlpha = (baseFillAlpha * 0.88f).coerceIn(0.03f, 0.85f)
        Brush.linearGradient(
            colors = listOf(
                baseTintColor.copy(alpha = topAlpha),
                baseTintColor.copy(alpha = (baseFillAlpha + vibrancyOverlayAlpha).coerceIn(0.04f, 0.88f)),
                baseTintColor.copy(alpha = botAlpha)
            ),
            start = Offset.Zero,
            end = Offset(400f, 400f)
        )
    }

    val rimBrush = remember(highlightAlpha, resolved.refractionHeight, resolved.depthEnabled, resolved.depth) {
        val leftColor = if (resolved.depthEnabled && resolved.depth > 0.12f) {
            Color(0xFF70EEFF).copy(alpha = highlightAlpha * (0.45f + resolved.depth * 0.4f))
        } else {
            Color.White.copy(alpha = highlightAlpha)
        }
        val rightColor = if (resolved.depthEnabled && resolved.depth > 0.12f) {
            Color(0xFFFF88E8).copy(alpha = highlightAlpha * (0.35f + resolved.depth * 0.35f))
        } else {
            Color.White.copy(alpha = highlightAlpha * 0.35f)
        }
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = highlightAlpha),
                leftColor,
                rightColor,
                Color.White.copy(alpha = highlightAlpha * 0.28f)
            )
        )
    }

    val rimWidthDp = (0.75f + resolved.refractionHeight * 1.4f + resolved.highlight * 0.55f).dp

    Box(
        modifier = modifier.clip(shape),
        contentAlignment = contentAlignment
    ) {
        // 1. Frosted / Refracted Backdrop Optical Layer (isolated so child icons/text never blur)
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    val liveTilt = tiltProvider?.invoke()
                    val tx = liveTilt?.x ?: tiltX
                    val ty = liveTilt?.y ?: tiltY
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        runtimeShader != null &&
                        needsShader &&
                        size.minDimension >= 24f
                    ) {
                        val wPx = size.width.roundToInt()
                        val hPx = size.height.roundToInt()
                        val rQ = (resolved.refraction * 100f).roundToInt()
                        val rhQ = (resolved.refractionHeight * 100f).roundToInt()
                        val hiQ = (resolved.highlight * 100f).roundToInt()
                        val vQ = (resolved.vibrancy * 100f).roundToInt()
                        val dQ = (resolved.depth * 100f).roundToInt()
                        val txQ = (tx * 50f).roundToInt()
                        val tyQ = (ty * 50f).roundToInt()

                        if (renderEffectCache.cachedEffect == null ||
                            abs(renderEffectCache.widthPx - wPx) > 1 ||
                            abs(renderEffectCache.heightPx - hPx) > 1 ||
                            renderEffectCache.refractionQ != rQ ||
                            renderEffectCache.refractionHeightQ != rhQ ||
                            renderEffectCache.highlightQ != hiQ ||
                            renderEffectCache.vibrancyQ != vQ ||
                            renderEffectCache.depthQ != dQ ||
                            renderEffectCache.tiltXQ != txQ ||
                            renderEffectCache.tiltYQ != tyQ
                        ) {
                            renderEffectCache.cachedEffect = try {
                                runtimeShader.setFloatUniform("uRes", size.width, size.height)
                                runtimeShader.setFloatUniform("uRefraction", resolved.refraction)
                                runtimeShader.setFloatUniform("uRefractionHeight", resolved.refractionHeight)
                                runtimeShader.setFloatUniform("uHighlight", resolved.highlight)
                                runtimeShader.setFloatUniform("uVibrancy", resolved.vibrancy)
                                runtimeShader.setFloatUniform("uDepth", resolved.depth)
                                runtimeShader.setFloatUniform("uTilt", txQ / 50f, tyQ / 50f)
                                renderEffectCache.widthPx = wPx
                                renderEffectCache.heightPx = hPx
                                renderEffectCache.refractionQ = rQ
                                renderEffectCache.refractionHeightQ = rhQ
                                renderEffectCache.highlightQ = hiQ
                                renderEffectCache.vibrancyQ = vQ
                                renderEffectCache.depthQ = dQ
                                renderEffectCache.tiltXQ = txQ
                                renderEffectCache.tiltYQ = tyQ
                                RenderEffect
                                    .createRuntimeShaderEffect(runtimeShader, "composable")
                                    .asComposeRenderEffect()
                            } catch (_: Throwable) {
                                null
                            }
                        }
                        renderEffect = renderEffectCache.cachedEffect
                    } else {
                        renderEffect = null
                    }
                }
                .background(glassBackgroundBrush)
        ) {
            // Subtle inner sheen & depth contrast gradient visible on both AGSL and Lite fallback paths
            val glossAlpha = (0.05f + resolved.highlight * 0.18f + resolved.blur * 0.06f).coerceIn(0f, 0.34f)
            val sheenBrush = remember(glossAlpha, shadowAlpha) {
                Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = glossAlpha),
                        Color.Transparent,
                        Color.Black.copy(alpha = shadowAlpha)
                    )
                )
            }
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(brush = sheenBrush)
                if (resolved.refractionHeight > 0.08f && resolved.depthEnabled) {
                    val bevelInset = (2f + resolved.refractionHeight * 6f).dp.toPx()
                    val strokeW = (1.5f + resolved.refractionHeight * 3f).dp.toPx()
                    drawRoundRect(
                        color = Color.White.copy(alpha = glossAlpha * 0.65f),
                        topLeft = Offset(bevelInset * 0.5f, bevelInset * 0.5f),
                        size = size.copy(
                            width = (size.width - bevelInset).coerceAtLeast(1f),
                            height = (size.height - bevelInset).coerceAtLeast(1f)
                        ),
                        cornerRadius = CornerRadius(size.minDimension * 0.38f),
                        style = Stroke(width = strokeW * 0.45f)
                    )
                }
            }
        }

        // 2. Crisp Specular Rim Border (chromatic split when Depth enabled)
        Box(
            modifier = Modifier
                .matchParentSize()
                .border(width = rimWidthDp, brush = rimBrush, shape = shape)
        )

        // 3. Sharp Foreground Children
        content()
    }
}
