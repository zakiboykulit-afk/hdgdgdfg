package com.example.ui.components

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RenderEffect as ComposeRenderEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.example.ui.customization.LiquidGlassConfig
import kotlin.math.abs
import kotlin.math.roundToInt

@Immutable
data class LiquidGlassBackdropState(
    val layer: GraphicsLayer? = null,
    val originInRoot: Offset = Offset.Zero
)

val LocalLiquidGlassBackdrop = compositionLocalOf { LiquidGlassBackdropState() }

@Composable
fun rememberRecordedLiquidGlassBackdrop(enabled: Boolean = true): Pair<LiquidGlassBackdropState, Modifier> {
    if (!enabled) {
        return LiquidGlassBackdropState() to Modifier
    }
    val layer = rememberGraphicsLayer()
    val originState = remember { mutableStateOf(Offset.Zero) }
    val modifier = Modifier
        .onGloballyPositioned { coords ->
            originState.value = coords.positionInRoot()
        }
        .drawWithContent {
            layer.record {
                this@drawWithContent.drawContent()
            }
            drawLayer(layer)
        }
    return LiquidGlassBackdropState(layer = layer, originInRoot = originState.value) to modifier
}

/**
 * Lightweight AGSL Liquid Glass lens refraction + chromatic aberration + vibrancy shader for API 33+.
 * Samples and blurs the real recorded wallpaper/backdrop behind the surface when available.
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

        float edgeDepth = clamp(-dist / max(minDim * (0.08 + uRefractionHeight * 0.34), 2.0), 0.0, 1.0);
        float bevelBand = (1.0 - edgeDepth) * (1.0 - edgeDepth);

        float2 n = normalize(centered + float2(0.0001));
        float bendMag = uRefraction * bevelBand * minDim * 0.16;
        float caShift = uDepth * bevelBand * 3.0;

        float2 refractedUv = clamp(fragCoord - n * bendMag + uTilt * (uDepth * 3.5), float2(0.0), safeRes - 1.0);
        float2 rUv = clamp(refractedUv + n * caShift, float2(0.0), safeRes - 1.0);
        float2 bUv = clamp(refractedUv - n * caShift, float2(0.0), safeRes - 1.0);

        half4 centerSample = composable.eval(refractedUv);
        half rChan = composable.eval(rUv).r;
        half bChan = composable.eval(bUv).b;
        half3 col = half3(mix(centerSample.r, rChan, 0.78), centerSample.g, mix(centerSample.b, bChan, 0.78));

        // Vibrancy / saturation boost inside frosted crystal glass
        half lum = dot(col, half3(0.299, 0.587, 0.114));
        col = clamp(mix(half3(lum), col, 1.0 + uVibrancy * 0.78), half3(0.0), half3(1.0));

        // Specular diagonal gloss + bright rim light (keep innerShadow ultra-subtle so glass stays luminous)
        float diag = dot(fragCoord / safeRes - 0.5, float2(-0.72, -0.69));
        float gloss = smoothstep(0.05, 0.55, diag) * 0.20 * uHighlight;
        float rim = smoothstep(0.55, 1.0, bevelBand) * (0.32 * uHighlight);
        float innerShadow = bevelBand * (0.03 * uDepth) * smoothstep(-0.35, 0.65, -diag);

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
    var blurPxQ: Int = -1
    var tiltXQ: Int = Int.MIN_VALUE
    var tiltYQ: Int = Int.MIN_VALUE
    var cachedEffect: ComposeRenderEffect? = null
}

/**
 * Reusable Liquid Glass container with real backdrop capture, hardware blur (API 31+),
 * and cached AGSL RuntimeShader optics (API 33+).
 *
 * Children in [content] sit ABOVE the glass optics layer so labels & icons remain razor-sharp.
 */
@Composable
fun LiquidGlassSurface(
    liquidGlass: LiquidGlassConfig,
    shape: Shape,
    modifier: Modifier = Modifier,
    baseTintColor: Color = Color(0xFFF6FAFF),
    fallbackAlphaOverride: Float? = null,
    tiltX: Float = 0f,
    tiltY: Float = 0f,
    tiltProvider: (() -> Offset)? = null,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit
) {
    val resolved = remember(liquidGlass) { liquidGlass.resolveEffective() }
    val backdrop = LocalLiquidGlassBackdrop.current
    val hasBackdrop = backdrop.layer != null
    val densityPx = LocalDensity.current.density
    val surfaceOriginState = remember { mutableStateOf(Offset.Zero) }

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

    // Real crystal glass: keep tint light so the blurred + refracted wallpaper shows through vividly
    val rawFillAlpha = when {
        fallbackAlphaOverride != null -> fallbackAlphaOverride
        hasBackdrop -> lerp(0.28f, 0.04f, resolved.transparency)
        else -> lerp(0.36f, 0.09f, resolved.transparency)
    }
    val baseFillAlpha = rawFillAlpha.coerceIn(0.03f, 0.90f)
    val vibrancyOverlayAlpha = if (hasBackdrop) (resolved.vibrancy * 0.08f).coerceIn(0f, 0.12f)
    else (resolved.vibrancy * 0.12f).coerceIn(0f, 0.16f)
    val highlightAlpha = (0.14f + resolved.highlight * 0.44f).coerceIn(0.08f, 0.72f)
    val blurPxTarget = if (hasBackdrop && resolved.blur > 0.01f) {
        (resolved.blur * 20f * densityPx).coerceIn(0f, 34f)
    } else {
        0f
    }

    val glassBackgroundBrush = remember(baseTintColor, baseFillAlpha, vibrancyOverlayAlpha, resolved.highlight) {
        val topAlpha = (baseFillAlpha + resolved.highlight * 0.09f).coerceIn(0.03f, 0.90f)
        val botAlpha = (baseFillAlpha * 0.78f).coerceIn(0.02f, 0.88f)
        Brush.linearGradient(
            colors = listOf(
                baseTintColor.copy(alpha = topAlpha),
                baseTintColor.copy(alpha = (baseFillAlpha + vibrancyOverlayAlpha).coerceIn(0.03f, 0.90f)),
                baseTintColor.copy(alpha = botAlpha)
            ),
            start = Offset.Zero,
            end = Offset(400f, 400f)
        )
    }

    val rimBrush = remember(highlightAlpha, resolved.refractionHeight, resolved.depthEnabled, resolved.depth) {
        val leftColor = if (resolved.depthEnabled && resolved.depth > 0.12f) {
            Color(0xFFA8F4FF).copy(alpha = highlightAlpha * (0.45f + resolved.depth * 0.4f))
        } else {
            Color.White.copy(alpha = highlightAlpha)
        }
        val rightColor = if (resolved.depthEnabled && resolved.depth > 0.12f) {
            Color(0xFFFFB8F2).copy(alpha = highlightAlpha * (0.38f + resolved.depth * 0.35f))
        } else {
            Color.White.copy(alpha = highlightAlpha * 0.42f)
        }
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = highlightAlpha),
                leftColor,
                rightColor,
                Color.White.copy(alpha = highlightAlpha * 0.36f)
            )
        )
    }

    val rimWidthDp = (0.75f + resolved.refractionHeight * 1.25f + resolved.highlight * 0.45f).dp

    Box(
        modifier = modifier
            .onGloballyPositioned { coords ->
                surfaceOriginState.value = coords.positionInRoot()
            }
            .clip(shape),
        contentAlignment = contentAlignment
    ) {
        // 1. Real Sampled & Refracted Backdrop Optical Layer (isolated so child icons/text stay sharp)
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    val liveTilt = tiltProvider?.invoke()
                    val tx = liveTilt?.x ?: tiltX
                    val ty = liveTilt?.y ?: tiltY
                    val blurPx = blurPxTarget
                    val blurPxQ = blurPx.roundToInt()

                    val canShader = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        runtimeShader != null &&
                        needsShader &&
                        size.minDimension >= 20f
                    val canBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                        blurPx >= 0.5f &&
                        size.minDimension >= 12f

                    if (canShader || canBlur) {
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
                            renderEffectCache.blurPxQ != blurPxQ ||
                            renderEffectCache.tiltXQ != txQ ||
                            renderEffectCache.tiltYQ != tyQ
                        ) {
                            renderEffectCache.cachedEffect = try {
                                val blurEffect = if (canBlur) {
                                    RenderEffect.createBlurEffect(
                                        blurPx,
                                        blurPx,
                                        Shader.TileMode.CLAMP
                                    )
                                } else {
                                    null
                                }
                                val finalPlatformEffect = if (canShader && runtimeShader != null) {
                                    runtimeShader.setFloatUniform("uRes", size.width, size.height)
                                    runtimeShader.setFloatUniform("uRefraction", resolved.refraction)
                                    runtimeShader.setFloatUniform("uRefractionHeight", resolved.refractionHeight)
                                    runtimeShader.setFloatUniform("uHighlight", resolved.highlight)
                                    runtimeShader.setFloatUniform("uVibrancy", resolved.vibrancy)
                                    runtimeShader.setFloatUniform("uDepth", resolved.depth)
                                    runtimeShader.setFloatUniform("uTilt", txQ / 50f, tyQ / 50f)
                                    val shaderEffect = RenderEffect.createRuntimeShaderEffect(runtimeShader, "composable")
                                    if (blurEffect != null) {
                                        RenderEffect.createChainEffect(shaderEffect, blurEffect)
                                    } else {
                                        shaderEffect
                                    }
                                } else {
                                    blurEffect
                                }
                                renderEffectCache.widthPx = wPx
                                renderEffectCache.heightPx = hPx
                                renderEffectCache.refractionQ = rQ
                                renderEffectCache.refractionHeightQ = rhQ
                                renderEffectCache.highlightQ = hiQ
                                renderEffectCache.vibrancyQ = vQ
                                renderEffectCache.depthQ = dQ
                                renderEffectCache.blurPxQ = blurPxQ
                                renderEffectCache.tiltXQ = txQ
                                renderEffectCache.tiltYQ = tyQ
                                finalPlatformEffect?.asComposeRenderEffect()
                            } catch (_: Throwable) {
                                null
                            }
                        }
                        renderEffect = renderEffectCache.cachedEffect
                    } else {
                        renderEffect = null
                    }
                }
                .drawBehind {
                    val layer = backdrop.layer
                    if (layer != null && layer.size.width > 0 && layer.size.height > 0) {
                        val rel = surfaceOriginState.value - backdrop.originInRoot
                        clipRect {
                            translate(left = -rel.x, top = -rel.y) {
                                drawLayer(layer)
                            }
                        }
                    }
                }
                .background(glassBackgroundBrush)
        ) {
            // Crisp specular top sheen & luminous crystal edge reflection
            val glossAlpha = (0.06f + resolved.highlight * 0.22f).coerceIn(0f, 0.36f)
            val sheenBrush = remember(glossAlpha) {
                Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = glossAlpha),
                        Color.Transparent,
                        Color.White.copy(alpha = glossAlpha * 0.28f)
                    )
                )
            }
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(brush = sheenBrush)
                if (resolved.refractionHeight > 0.08f && resolved.depthEnabled) {
                    val bevelInset = (2f + resolved.refractionHeight * 5f).dp.toPx()
                    val strokeW = (1.2f + resolved.refractionHeight * 2.4f).dp.toPx()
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
