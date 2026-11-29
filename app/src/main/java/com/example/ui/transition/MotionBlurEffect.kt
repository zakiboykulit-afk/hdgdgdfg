package com.example.ui.transition

import android.graphics.Bitmap
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.Color
import androidx.core.graphics.ColorUtils
import kotlin.math.abs
import kotlin.math.hypot
import androidx.compose.ui.graphics.RenderEffect as ComposeRenderEffect

/**
 * Energy-conserving directional motion blur AGSL shader (weights sum cleanly to 1.00).
 * Produces crisp velocity streaks aligned with the actual 2D motion vector `(iVelocity.x, iVelocity.y)`
 * and automatically drops to zero blur when velocity approaches 0.
 */
private const val DIRECTIONAL_MOTION_BLUR_AGSL = """
    uniform shader composable;
    uniform float2 iVelocity;
    half4 main(float2 coord) {
        half4 sum = composable.eval(coord) * 0.22;
        sum += composable.eval(coord - iVelocity * 0.24) * 0.16;
        sum += composable.eval(coord + iVelocity * 0.24) * 0.16;
        sum += composable.eval(coord - iVelocity * 0.48) * 0.12;
        sum += composable.eval(coord + iVelocity * 0.48) * 0.12;
        sum += composable.eval(coord - iVelocity * 0.74) * 0.07;
        sum += composable.eval(coord + iVelocity * 0.74) * 0.07;
        sum += composable.eval(coord - iVelocity * 1.00) * 0.04;
        sum += composable.eval(coord + iVelocity * 1.00) * 0.04;
        return sum;
    }
"""

object MotionBlurHelper {

    fun createDirectionalRuntimeShaderOrNull(): RuntimeShader? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            try {
                RuntimeShader(DIRECTIONAL_MOTION_BLUR_AGSL)
            } catch (_: Throwable) {
                null
            }
        } else {
            null
        }
    }

    /**
     * Builds an Android [RenderEffect] for Views (e.g., [OverlayMorphView]) or Compose RenderEffect wrapping.
     * Returns null when blur vector magnitude is imperceptible (< 1.25px), ensuring zero GPU overhead at rest.
     */
    fun buildNativeMotionBlurEffect(
        cachedShader: RuntimeShader?,
        blurDxPx: Float,
        blurDyPx: Float,
        maxStreakPx: Float = 26f
    ): RenderEffect? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
        val mag = hypot(blurDxPx, blurDyPx)
        if (mag < 1.25f) return null

        val clampedScale = (mag.coerceAtMost(maxStreakPx)) / mag
        val vx = blurDxPx * clampedScale
        val vy = blurDyPx * clampedScale

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && cachedShader != null) {
            return try {
                cachedShader.setFloatUniform("iVelocity", vx, vy)
                RenderEffect.createRuntimeShaderEffect(cachedShader, "composable")
            } catch (_: Throwable) {
                buildAnisotropicBlurFallback(vx, vy)
            }
        }
        return buildAnisotropicBlurFallback(vx, vy)
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private fun buildAnisotropicBlurFallback(vx: Float, vy: Float): RenderEffect? {
        val rx = (abs(vx) * 0.42f).coerceIn(0f, 18f)
        val ry = (abs(vy) * 0.42f).coerceIn(0f, 18f)
        if (rx < 0.6f && ry < 0.6f) return null
        return try {
            RenderEffect.createBlurEffect(
                rx.coerceAtLeast(0.5f),
                ry.coerceAtLeast(0.5f),
                Shader.TileMode.CLAMP
            )
        } catch (_: Throwable) {
            null
        }
    }

    fun buildComposeMotionBlur(
        cachedShader: RuntimeShader?,
        blurDxPx: Float,
        blurDyPx: Float,
        maxStreakPx: Float = 26f
    ): ComposeRenderEffect? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
        return buildNativeMotionBlurEffect(cachedShader, blurDxPx, blurDyPx, maxStreakPx)
            ?.asComposeRenderEffect()
    }

    /**
     * Fast sampled dominant accent extractor for app icons (no Palette dependency needed, runs in microseconds).
     */
    fun extractAdaptiveAccentArgb(bitmap: Bitmap?, fallbackArgb: Int): Int {
        if (bitmap == null || bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) {
            return fallbackArgb
        }
        val stepX = (bitmap.width / 8).coerceAtLeast(1)
        val stepY = (bitmap.height / 8).coerceAtLeast(1)

        var bestColor = fallbackArgb
        var bestScore = -1f
        var sumR = 0L
        var sumG = 0L
        var sumB = 0L
        var count = 0
        val hsl = FloatArray(3)

        var y = stepY / 2
        while (y < bitmap.height) {
            var x = stepX / 2
            while (x < bitmap.width) {
                val px = bitmap.getPixel(x, y)
                val a = android.graphics.Color.alpha(px)
                if (a > 160) {
                    val r = android.graphics.Color.red(px)
                    val g = android.graphics.Color.green(px)
                    val b = android.graphics.Color.blue(px)
                    sumR += r
                    sumG += g
                    sumB += b
                    count++

                    ColorUtils.RGBToHSL(r, g, b, hsl)
                    val sat = hsl[1]
                    val lum = hsl[2]
                    val score = sat * 2.4f + (1f - abs(lum - 0.52f)) * 0.8f
                    if (score > bestScore && sat > 0.14f) {
                        bestScore = score
                        bestColor = android.graphics.Color.argb(255, r, g, b)
                    }
                }
                x += stepX
            }
            y += stepY
        }

        return when {
            bestScore > 0f -> ColorUtils.blendARGB(bestColor, fallbackArgb, 0.22f)
            count > 0 -> {
                val avg = android.graphics.Color.rgb(
                    (sumR / count).toInt(),
                    (sumG / count).toInt(),
                    (sumB / count).toInt()
                )
                ColorUtils.blendARGB(avg, fallbackArgb, 0.35f)
            }
            else -> fallbackArgb
        }
    }

    fun blendSurfaceWithAccent(surfaceArgb: Int, accentArgb: Int, accentWeight: Float): Color {
        val blended = ColorUtils.blendARGB(surfaceArgb, accentArgb, accentWeight.coerceIn(0f, 1f))
        return Color(blended)
    }
}

@Composable
fun rememberMotionBlurShader(): RuntimeShader? {
    return remember { MotionBlurHelper.createDirectionalRuntimeShaderOrNull() }
}
