package com.example.data.system

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.DrawableWrapper
import android.graphics.drawable.GradientDrawable
import android.os.Build
import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.LinearGradientShader
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TileMode
import androidx.core.graphics.ColorUtils
import androidx.palette.graphics.Palette
import com.example.ui.transition.MotionBlurHelper
import kotlin.math.sqrt

enum class GradientDirection {
    SOLID,
    VERTICAL,
    HORIZONTAL,
    DIAGONAL_TL_BR,
    DIAGONAL_TR_BL
}

@Immutable
data class IconBackgroundStyle(
    val startArgb: Int,
    val midArgb: Int,
    val endArgb: Int,
    val direction: GradientDirection,
    val isGradient: Boolean,
    val isLightSurface: Boolean,
    val suggestedCornerPercent: Int = 28,
    val contentFillFraction: Float = 1.0f,
    val hasOpaqueFrame: Boolean = true,
    val dominantArgb: Int = midArgb,
    val vibrantArgb: Int = dominantArgb
) {
    fun toBrush(alpha: Float = 1f): Brush {
        val clampedAlpha = alpha.coerceIn(0f, 1f)
        val start = Color(startArgb).copy(alpha = clampedAlpha)
        val mid = Color(midArgb).copy(alpha = clampedAlpha)
        val end = Color(endArgb).copy(alpha = clampedAlpha)
        if (!isGradient || direction == GradientDirection.SOLID) {
            return SolidColor(start)
        }
        val stops = listOf(start, mid, end)
        return when (direction) {
            GradientDirection.VERTICAL -> Brush.verticalGradient(colors = stops)
            GradientDirection.HORIZONTAL -> Brush.horizontalGradient(colors = stops)
            GradientDirection.DIAGONAL_TL_BR -> Brush.linearGradient(colors = stops)
            GradientDirection.DIAGONAL_TR_BL -> object : ShaderBrush() {
                override fun createShader(size: Size): Shader {
                    return LinearGradientShader(
                        from = Offset(size.width, 0f),
                        to = Offset(0f, size.height),
                        colors = stops,
                        tileMode = TileMode.Clamp
                    )
                }
            }
            GradientDirection.SOLID -> SolidColor(start)
        }
    }

    companion object {
        val DEFAULT = IconBackgroundStyle(
            startArgb = 0xFF283244.toInt(),
            midArgb = 0xFF1F2736.toInt(),
            endArgb = 0xFF181F2C.toInt(),
            direction = GradientDirection.DIAGONAL_TL_BR,
            isGradient = true,
            isLightSurface = false
        )
    }
}

/**
 * Extracts each app icon's actual background color or multi-stop gradient cleanly:
 * - On Android 8+ [AdaptiveIconDrawable]s, inspects the dedicated background layer directly
 *   (ColorDrawable, GradientDrawable, or rasterized background layer without foreground icon noise).
 * - On non-adaptive icons and icon packs, probes the opaque perimeter ring to distinguish solid
 *   backdrops from linear/diagonal gradients, falling back to vibrant foreground tinting only for
 *   transparent-background glyph icons.
 */
object IconBackgroundExtractor {
    const val DEFAULT_FALLBACK_ARGB: Int = 0xFF283244.toInt()
    private const val SOLID_SPREAD_THRESHOLD = 20f
    private const val ALPHA_OPAQUE_CUTOFF = 180
    private const val BG_SAMPLE_SIZE = 32

    fun extractFromDrawableAndBitmap(
        drawable: Drawable?,
        renderedBitmap: Bitmap?,
        fallbackArgb: Int = DEFAULT_FALLBACK_ARGB
    ): IconBackgroundStyle {
        val geom = IconPackShapeDetector.measureContentGeometry(renderedBitmap)
        val cornerPct = if (renderedBitmap != null) geom.cornerPercent else detectMaskCornerPercent(renderedBitmap)
        val (paletteDominant, paletteVibrant) = extractPaletteColors(renderedBitmap, fallbackArgb)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && drawable != null) {
            val adaptive = unwrapAdaptiveIcon(drawable)
            if (adaptive != null) {
                extractFromAdaptiveBackground(adaptive.background, fallbackArgb)?.let {
                    return it.copy(
                        suggestedCornerPercent = cornerPct,
                        contentFillFraction = geom.fillFraction,
                        hasOpaqueFrame = geom.hasOpaqueFrame,
                        dominantArgb = if (renderedBitmap != null) paletteDominant else it.midArgb,
                        vibrantArgb = if (renderedBitmap != null) paletteVibrant else it.midArgb
                    )
                }
            }
        }
        return extractFromBitmap(renderedBitmap, fallbackArgb).copy(
            suggestedCornerPercent = cornerPct,
            contentFillFraction = geom.fillFraction,
            hasOpaqueFrame = geom.hasOpaqueFrame,
            dominantArgb = paletteDominant,
            vibrantArgb = paletteVibrant
        )
    }

    private fun detectMaskCornerPercent(bitmap: Bitmap?): Int {
        if (bitmap == null || bitmap.isRecycled || bitmap.width < 16 || bitmap.height < 16) return 28
        val w = bitmap.width
        val h = bitmap.height
        fun isOpaqueAt(nx: Float, ny: Float): Boolean {
            val px = (nx * (w - 1)).toInt().coerceIn(0, w - 1)
            val py = (ny * (h - 1)).toInt().coerceIn(0, h - 1)
            return AndroidColor.alpha(bitmap.getPixel(px, py)) >= 140
        }
        val extremeCornerOpaque = isOpaqueAt(0.03f, 0.03f) && isOpaqueAt(0.97f, 0.03f)
        val innerCornerOpaque = isOpaqueAt(0.12f, 0.12f) && isOpaqueAt(0.88f, 0.88f)
        val edgeMidOpaque = isOpaqueAt(0.50f, 0.08f) && isOpaqueAt(0.08f, 0.50f)
        return when {
            extremeCornerOpaque -> 8
            !edgeMidOpaque -> 50
            !innerCornerOpaque -> 50
            else -> 28
        }
    }

    private fun unwrapAdaptiveIcon(drawable: Drawable): AdaptiveIconDrawable? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return null
        var current: Drawable? = drawable
        repeat(4) {
            when {
                current is AdaptiveIconDrawable -> return current
                current is DrawableWrapper -> current = current.drawable
                else -> return null
            }
        }
        return current as? AdaptiveIconDrawable
    }

    private fun extractFromAdaptiveBackground(
        bgDrawable: Drawable?,
        fallbackArgb: Int
    ): IconBackgroundStyle? {
        if (bgDrawable == null) return null

        if (bgDrawable is ColorDrawable) {
            val c = bgDrawable.color
            if (AndroidColor.alpha(c) < 160) return null
            return solidStyle(opaqueArgb(c))
        }

        if (bgDrawable is GradientDrawable) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                val colors = bgDrawable.colors
                if (colors != null && colors.size >= 2) {
                    return styleFromGradientDrawable(colors, bgDrawable.orientation)
                }
                val singleColor = bgDrawable.color?.defaultColor
                if (singleColor != null && AndroidColor.alpha(singleColor) >= 160) {
                    return solidStyle(opaqueArgb(singleColor))
                }
            }
        }

        // Rasterize ONLY the background drawable layer (without foreground emblem interference)
        val scratch = try {
            val bmp = Bitmap.createBitmap(BG_SAMPLE_SIZE, BG_SAMPLE_SIZE, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            val prevBounds = android.graphics.Rect(bgDrawable.bounds)
            bgDrawable.setBounds(0, 0, BG_SAMPLE_SIZE, BG_SAMPLE_SIZE)
            bgDrawable.draw(canvas)
            bgDrawable.bounds = prevBounds
            bmp
        } catch (_: Throwable) {
            null
        } ?: return null

        return try {
            extractFromBackgroundLayerBitmap(scratch, fallbackArgb)
        } finally {
            if (!scratch.isRecycled) scratch.recycle()
        }
    }

    private fun styleFromGradientDrawable(
        colors: IntArray,
        orientation: GradientDrawable.Orientation
    ): IconBackgroundStyle? {
        val opaque = colors.map { opaqueArgb(it) }
        val rawFirst = opaque.first()
        val rawMid = opaque[opaque.size / 2]
        val rawLast = opaque.last()
        val allSame = opaque.all { colorDistance(it, rawFirst) < 8f }
        if (allSame) return solidStyle(rawFirst)

        val (dir, s, m, e) = when (orientation) {
            GradientDrawable.Orientation.TOP_BOTTOM ->
                Quad(GradientDirection.VERTICAL, rawFirst, rawMid, rawLast)
            GradientDrawable.Orientation.BOTTOM_TOP ->
                Quad(GradientDirection.VERTICAL, rawLast, rawMid, rawFirst)
            GradientDrawable.Orientation.LEFT_RIGHT ->
                Quad(GradientDirection.HORIZONTAL, rawFirst, rawMid, rawLast)
            GradientDrawable.Orientation.RIGHT_LEFT ->
                Quad(GradientDirection.HORIZONTAL, rawLast, rawMid, rawFirst)
            GradientDrawable.Orientation.TL_BR ->
                Quad(GradientDirection.DIAGONAL_TL_BR, rawFirst, rawMid, rawLast)
            GradientDrawable.Orientation.BR_TL ->
                Quad(GradientDirection.DIAGONAL_TL_BR, rawLast, rawMid, rawFirst)
            GradientDrawable.Orientation.TR_BL ->
                Quad(GradientDirection.DIAGONAL_TR_BL, rawFirst, rawMid, rawLast)
            GradientDrawable.Orientation.BL_TR ->
                Quad(GradientDirection.DIAGONAL_TR_BL, rawLast, rawMid, rawFirst)
        }
        return gradientStyle(s, m, e, dir)
    }

    /**
     * Samples the clean background-only bitmap across all 9 grid anchors (edges + center).
     */
    private fun extractFromBackgroundLayerBitmap(
        bmp: Bitmap,
        fallbackArgb: Int
    ): IconBackgroundStyle? {
        val tl = samplePointAvg(bmp, 0.14f, 0.14f)
        val tc = samplePointAvg(bmp, 0.50f, 0.14f)
        val tr = samplePointAvg(bmp, 0.86f, 0.14f)
        val ml = samplePointAvg(bmp, 0.14f, 0.50f)
        val mc = samplePointAvg(bmp, 0.50f, 0.50f)
        val mr = samplePointAvg(bmp, 0.86f, 0.50f)
        val bl = samplePointAvg(bmp, 0.14f, 0.86f)
        val bc = samplePointAvg(bmp, 0.50f, 0.86f)
        val br = samplePointAvg(bmp, 0.86f, 0.86f)

        val all = listOfNotNull(tl, tc, tr, ml, mc, mr, bl, bc, br)
        if (all.isEmpty()) return null

        return analyzeDirectionalStops(
            tl = tl, tc = tc, tr = tr,
            ml = ml, mc = mc, mr = mr,
            bl = bl, bc = bc, br = br,
            allOpaque = all,
            fallbackArgb = fallbackArgb
        )
    }

    /**
     * Extracts background color or multi-stop gradient from a final rendered icon [Bitmap]
     * (legacy bitmap, vector drawable, or third-party icon pack bitmap).
     */
    fun extractFromBitmap(
        bitmap: Bitmap?,
        fallbackArgb: Int = DEFAULT_FALLBACK_ARGB
    ): IconBackgroundStyle {
        if (bitmap == null || bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) {
            return tintedFallbackStyle(fallbackArgb)
        }

        // Probe inward from 8 perimeter anchors to skip rounded/squircle transparent corners cleanly
        val tl = probeInward(bitmap, 0.14f, 0.14f, 0.34f, 0.34f)
        val tc = probeInward(bitmap, 0.50f, 0.10f, 0.50f, 0.28f)
        val tr = probeInward(bitmap, 0.86f, 0.14f, 0.66f, 0.34f)
        val ml = probeInward(bitmap, 0.10f, 0.50f, 0.28f, 0.50f)
        val mr = probeInward(bitmap, 0.90f, 0.50f, 0.72f, 0.50f)
        val bl = probeInward(bitmap, 0.14f, 0.86f, 0.34f, 0.66f)
        val bc = probeInward(bitmap, 0.50f, 0.90f, 0.50f, 0.72f)
        val br = probeInward(bitmap, 0.86f, 0.86f, 0.66f, 0.66f)

        val geom = IconPackShapeDetector.measureContentGeometry(bitmap)
        val (paletteDominant, paletteVibrant) = extractPaletteColors(bitmap, fallbackArgb)
        val perimeter = listOfNotNull(tl, tc, tr, ml, mr, bl, bc, br)
        if (perimeter.size >= 3) {
            return analyzeDirectionalStops(
                tl = tl, tc = tc, tr = tr,
                ml = ml, mc = averageColors(perimeter), mr = mr,
                bl = bl, bc = bc, br = br,
                allOpaque = perimeter,
                fallbackArgb = fallbackArgb
            ).copy(
                suggestedCornerPercent = geom.cornerPercent,
                contentFillFraction = geom.fillFraction,
                hasOpaqueFrame = geom.hasOpaqueFrame,
                dominantArgb = paletteDominant,
                vibrantArgb = paletteVibrant
            )
        }

        // Perimeter is transparent (e.g. unframed floating glyph icon): derive rich gradient from icon's dominant accent
        val accent = MotionBlurHelper.extractAdaptiveAccentArgb(bitmap, paletteVibrant)
        return tintedFallbackStyle(accent).copy(
            suggestedCornerPercent = geom.cornerPercent,
            contentFillFraction = geom.fillFraction,
            hasOpaqueFrame = false,
            dominantArgb = paletteDominant,
            vibrantArgb = accent
        )
    }

    private fun extractPaletteColors(bitmap: Bitmap?, fallbackArgb: Int): Pair<Int, Int> {
        if (bitmap == null || bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) {
            val opaque = opaqueArgb(fallbackArgb)
            return opaque to opaque
        }
        return try {
            val palette = Palette.from(bitmap)
                .maximumColorCount(16)
                .clearFilters()
                .generate()
            val dominant = palette.getDominantColor(fallbackArgb)
            val vibrant = palette.vibrantSwatch?.rgb
                ?: palette.lightVibrantSwatch?.rgb
                ?: palette.darkVibrantSwatch?.rgb
                ?: palette.dominantSwatch?.rgb
                ?: dominant
            opaqueArgb(dominant) to opaqueArgb(vibrant)
        } catch (_: Throwable) {
            val opaque = opaqueArgb(fallbackArgb)
            opaque to opaque
        }
    }

    private fun analyzeDirectionalStops(
        tl: Int?,
        tc: Int?,
        tr: Int?,
        ml: Int?,
        mc: Int?,
        mr: Int?,
        bl: Int?,
        bc: Int?,
        br: Int?,
        allOpaque: List<Int>,
        fallbackArgb: Int
    ): IconBackgroundStyle {
        val top = averageColors(listOfNotNull(tl, tc, tr)) ?: allOpaque.first()
        val bottom = averageColors(listOfNotNull(bl, bc, br)) ?: allOpaque.last()
        val left = averageColors(listOfNotNull(tl, ml, bl)) ?: allOpaque.first()
        val right = averageColors(listOfNotNull(tr, mr, br)) ?: allOpaque.last()
        val center = mc ?: averageColors(allOpaque) ?: fallbackArgb

        val vertDist = colorDistance(top, bottom)
        val horizDist = colorDistance(left, right)
        val diagTlBrDist = if (tl != null && br != null) colorDistance(tl, br) else 0f
        val diagTrBlDist = if (tr != null && bl != null) colorDistance(tr, bl) else 0f

        val maxDist = maxOf(vertDist, horizDist, diagTlBrDist, diagTrBlDist)
        if (maxDist < SOLID_SPREAD_THRESHOLD) {
            // Check edge vs center subtle radial/solid consistency; prefer perimeter consensus
            val uniform = medianClusterColor(allOpaque)
            return solidStyle(uniform)
        }

        return when {
            diagTlBrDist >= vertDist * 1.12f && diagTlBrDist >= horizDist * 1.12f && diagTlBrDist >= diagTrBlDist ->
                gradientStyle(tl!!, center, br!!, GradientDirection.DIAGONAL_TL_BR)
            diagTrBlDist >= vertDist * 1.12f && diagTrBlDist >= horizDist * 1.12f ->
                gradientStyle(tr!!, center, bl!!, GradientDirection.DIAGONAL_TR_BL)
            vertDist >= horizDist ->
                gradientStyle(top, averageColors(listOfNotNull(ml, center, mr)) ?: center, bottom, GradientDirection.VERTICAL)
            else ->
                gradientStyle(left, averageColors(listOfNotNull(tc, center, bc)) ?: center, right, GradientDirection.HORIZONTAL)
        }
    }

    private fun probeInward(
        bitmap: Bitmap,
        startXNorm: Float,
        startYNorm: Float,
        endXNorm: Float,
        endYNorm: Float
    ): Int? {
        val steps = 5
        for (i in 0..steps) {
            val t = i / steps.toFloat()
            val nx = startXNorm + (endXNorm - startXNorm) * t
            val ny = startYNorm + (endYNorm - startYNorm) * t
            samplePointAvg(bitmap, nx, ny)?.let { return it }
        }
        return null
    }

    private fun samplePointAvg(bitmap: Bitmap, nx: Float, ny: Float): Int? {
        val w = bitmap.width
        val h = bitmap.height
        val cx = (nx * (w - 1)).toInt().coerceIn(0, w - 1)
        val cy = (ny * (h - 1)).toInt().coerceIn(0, h - 1)
        var rSum = 0L
        var gSum = 0L
        var bSum = 0L
        var count = 0
        for (dy in -1..1) {
            val py = (cy + dy).coerceIn(0, h - 1)
            for (dx in -1..1) {
                val px = (cx + dx).coerceIn(0, w - 1)
                val pixel = bitmap.getPixel(px, py)
                if (AndroidColor.alpha(pixel) >= ALPHA_OPAQUE_CUTOFF) {
                    rSum += AndroidColor.red(pixel)
                    gSum += AndroidColor.green(pixel)
                    bSum += AndroidColor.blue(pixel)
                    count++
                }
            }
        }
        if (count == 0) return null
        return AndroidColor.rgb(
            (rSum / count).toInt(),
            (gSum / count).toInt(),
            (bSum / count).toInt()
        )
    }

    private fun averageColors(colors: List<Int>): Int? {
        if (colors.isEmpty()) return null
        var r = 0L
        var g = 0L
        var b = 0L
        for (c in colors) {
            r += AndroidColor.red(c)
            g += AndroidColor.green(c)
            b += AndroidColor.blue(c)
        }
        val n = colors.size
        return AndroidColor.rgb((r / n).toInt(), (g / n).toInt(), (b / n).toInt())
    }

    private fun medianClusterColor(colors: List<Int>): Int {
        val avg = averageColors(colors) ?: return DEFAULT_FALLBACK_ARGB
        // Exclude up to a couple outliers (e.g. an icon glyph overlapping one edge)
        val filtered = colors.filter { colorDistance(it, avg) < 42f }
        return averageColors(if (filtered.size >= colors.size / 2) filtered else colors) ?: avg
    }

    private fun colorDistance(a: Int, b: Int): Float {
        val dr = (AndroidColor.red(a) - AndroidColor.red(b)).toFloat()
        val dg = (AndroidColor.green(a) - AndroidColor.green(b)).toFloat()
        val db = (AndroidColor.blue(a) - AndroidColor.blue(b)).toFloat()
        return sqrt(dr * dr + dg * dg + db * db)
    }

    private fun solidStyle(argb: Int): IconBackgroundStyle {
        val opaque = opaqueArgb(argb)
        return IconBackgroundStyle(
            startArgb = opaque,
            midArgb = opaque,
            endArgb = opaque,
            direction = GradientDirection.SOLID,
            isGradient = false,
            isLightSurface = isLightPalette(opaque, opaque, opaque)
        )
    }

    private fun gradientStyle(
        startArgb: Int,
        midArgb: Int,
        endArgb: Int,
        direction: GradientDirection
    ): IconBackgroundStyle {
        val s = opaqueArgb(startArgb)
        val m = opaqueArgb(midArgb)
        val e = opaqueArgb(endArgb)
        return IconBackgroundStyle(
            startArgb = s,
            midArgb = m,
            endArgb = e,
            direction = direction,
            isGradient = true,
            isLightSurface = isLightPalette(s, m, e)
        )
    }

    private fun tintedFallbackStyle(accentArgb: Int): IconBackgroundStyle {
        val base = opaqueArgb(accentArgb)
        val start = ColorUtils.blendARGB(base, AndroidColor.WHITE, 0.14f)
        val end = ColorUtils.blendARGB(base, 0xFF0D1118.toInt(), 0.34f)
        return gradientStyle(start, base, end, GradientDirection.DIAGONAL_TL_BR)
    }

    private fun opaqueArgb(argb: Int): Int = ColorUtils.setAlphaComponent(argb, 255)

    private fun isLightPalette(startArgb: Int, midArgb: Int, endArgb: Int): Boolean {
        val lum = (ColorUtils.calculateLuminance(startArgb) +
            ColorUtils.calculateLuminance(midArgb) +
            ColorUtils.calculateLuminance(endArgb)) / 3.0
        return lum > 0.50
    }

    private data class Quad(
        val dir: GradientDirection,
        val s: Int,
        val m: Int,
        val e: Int
    )
}
