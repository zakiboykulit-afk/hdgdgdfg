package com.example.data.system

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.compose.runtime.Immutable
import androidx.core.content.res.ResourcesCompat
import com.example.ui.customization.IconShapeMask
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

enum class DetectedShapeCategory(val displayName: String) {
    SQUARE("Square"),
    CIRCLE("Circle"),
    TEARDROP("Teardrop"),
    SQUIRCLE("Squircle"),
    ROUNDED_SQUARE("Rounded"),
    MIXED("Mixed");

    fun toIconShapeMask(): IconShapeMask = when (this) {
        SQUARE -> IconShapeMask.SQUARE
        CIRCLE -> IconShapeMask.CIRCLE
        TEARDROP -> IconShapeMask.TEARDROP
        SQUIRCLE -> IconShapeMask.SQUIRCLE
        ROUNDED_SQUARE -> IconShapeMask.ROUNDED_SQUARE
        MIXED -> IconShapeMask.ROUNDED_SQUARE
    }
}

enum class TeardropCorner(val displayName: String) {
    BOTTOM_END("Bottom-Right"),
    BOTTOM_START("Bottom-Left"),
    TOP_END("Top-Right"),
    TOP_START("Top-Left")
}

@Immutable
data class IconPackShapeResult(
    val category: DetectedShapeCategory,
    val teardropCorner: TeardropCorner = TeardropCorner.BOTTOM_END,
    val estimatedCornerPercent: Int = 24,
    val confidence: Float = 0f,
    val source: String = "System icons",
    val sampleCount: Int = 0
)

@Immutable
data class IconContentGeometry(
    val fillFraction: Float = 1.0f,
    val hasOpaqueFrame: Boolean = true,
    val cornerPercent: Int = 28
)

data class IconSampleAnalysis(
    val category: DetectedShapeCategory,
    val teardropCorner: TeardropCorner,
    val estimatedCornerPercent: Int,
    val geometry: IconContentGeometry,
    val confidence: Float
)

/**
 * Geometric classifier that inspects icon pack masks, frames, sample mapped drawables,
 * or Android AdaptiveIconDrawable silhouettes to accurately distinguish Square, Circle,
 * Teardrop (any corner orientation), Squircle, and Rounded Square shapes.
 */
object IconPackShapeDetector {
    private const val ANALYSIS_SIZE = 64
    private const val ALPHA_SOLID_CUTOFF = 175
    private const val MIN_FILL_FOR_SHAPE = 0.48f

    fun measureContentGeometry(bitmap: Bitmap?): IconContentGeometry {
        if (bitmap == null || bitmap.isRecycled || bitmap.width < 12 || bitmap.height < 12) {
            return IconContentGeometry()
        }
        val sample = analyzeBitmapShape(bitmap, isAdwMask = false)
        if (sample != null) {
            return sample.geometry
        }
        val grid = extractNormalizedGrid(bitmap, invertMask = false) ?: return IconContentGeometry()
        return computeGeometryOnly(grid)
    }

    fun analyzeBitmapShape(
        bitmap: Bitmap?,
        isAdwMask: Boolean = false
    ): IconSampleAnalysis? {
        if (bitmap == null || bitmap.isRecycled || bitmap.width < 16 || bitmap.height < 16) {
            return null
        }

        val initialGrid = extractNormalizedGrid(bitmap, invertMask = false) ?: return null
        val shouldInvert = isAdwMask && isInvertedAdwMask(initialGrid)
        val grid = if (shouldInvert) extractNormalizedGrid(bitmap, invertMask = true) ?: return null else initialGrid

        val bounds = findTightBounds(grid) ?: return null
        val boxW = bounds.maxX - bounds.minX + 1
        val boxH = bounds.maxY - bounds.minY + 1
        if (boxW < 18 || boxH < 18) return null

        val aspect = boxW.toFloat() / boxH.toFloat()
        if (aspect < 0.72f || aspect > 1.38f) return null

        val boxArea = (boxW * boxH).toFloat()
        val opaqueCount = countOpaqueInBox(grid, bounds)
        val interiorFillRatio = opaqueCount / boxArea
        val fillFraction = (max(boxW, boxH).toFloat() / ANALYSIS_SIZE.toFloat()).coerceIn(0.45f, 1.0f)

        // Check cardinal edges (midpoints) & center so unframed hollow glyphs (e.g. tools, gears)
        // don't falsely vote for Square or Teardrop.
        val centerSolid = isNeighborhoodOpaque(grid, bounds, 0.50f, 0.50f)
        val cardinals = listOf(
            isNeighborhoodOpaque(grid, bounds, 0.50f, 0.08f),
            isNeighborhoodOpaque(grid, bounds, 0.50f, 0.92f),
            isNeighborhoodOpaque(grid, bounds, 0.08f, 0.50f),
            isNeighborhoodOpaque(grid, bounds, 0.92f, 0.50f)
        ).count { it }

        if (interiorFillRatio < MIN_FILL_FOR_SHAPE || cardinals < 3 || !centerSolid) {
            return null
        }

        // Trace diagonal reach from bounding-box center toward each of the 4 corners:
        //  1.00 = reaches corner vertex (sharp 90° square corner)
        //  0.707 = inscribed circular arc (50% radius)
        val tl = traceDiagonalReach(grid, bounds, -1f, -1f)
        val tr = traceDiagonalReach(grid, bounds, +1f, -1f)
        val br = traceDiagonalReach(grid, bounds, +1f, +1f)
        val bl = traceDiagonalReach(grid, bounds, -1f, +1f)

        val diagValues = listOf(
            TeardropCorner.TOP_START to tl,
            TeardropCorner.TOP_END to tr,
            TeardropCorner.BOTTOM_END to br,
            TeardropCorner.BOTTOM_START to bl
        )
        val maxEntry = diagValues.maxBy { it.second }
        val maxC = maxEntry.second
        val minC = diagValues.minOf { it.second }
        val sumC = diagValues.sumOf { it.second.toDouble() }.toFloat()
        val other3Avg = (sumC - maxC) / 3f
        val meanC = sumC * 0.25f

        val isTeardrop = (maxC - other3Avg) >= 0.085f &&
            other3Avg <= 0.805f &&
            maxC >= 0.85f &&
            (other3Avg - minC).let { spread -> spread <= 0.10f }

        val category: DetectedShapeCategory
        val cornerPct: Int
        val confidence: Float

        if (isTeardrop) {
            category = DetectedShapeCategory.TEARDROP
            cornerPct = 34
            confidence = ((maxC - other3Avg) / 0.22f).coerceIn(0.65f, 0.99f)
        } else {
            val spread = maxC - minC
            when {
                meanC >= 0.925f -> {
                    category = DetectedShapeCategory.SQUARE
                    cornerPct = 6
                    confidence = (1f - spread * 2f).coerceIn(0.65f, 0.99f)
                }
                meanC >= 0.865f -> {
                    category = DetectedShapeCategory.ROUNDED_SQUARE
                    cornerPct = 18
                    confidence = (1f - spread * 2f).coerceIn(0.60f, 0.96f)
                }
                meanC >= 0.795f -> {
                    category = DetectedShapeCategory.SQUIRCLE
                    cornerPct = 30
                    confidence = (1f - spread * 2f).coerceIn(0.60f, 0.96f)
                }
                else -> {
                    category = DetectedShapeCategory.CIRCLE
                    cornerPct = 50
                    confidence = (1f - spread * 2f).coerceIn(0.65f, 0.99f)
                }
            }
        }

        return IconSampleAnalysis(
            category = category,
            teardropCorner = maxEntry.first,
            estimatedCornerPercent = cornerPct,
            geometry = IconContentGeometry(
                fillFraction = fillFraction,
                hasOpaqueFrame = true,
                cornerPercent = cornerPct
            ),
            confidence = confidence
        )
    }

    fun detectFromBitmaps(
        bitmaps: List<Bitmap>,
        sourceLabel: String = "Pack icons",
        isAdwMask: Boolean = false
    ): IconPackShapeResult {
        if (bitmaps.isEmpty()) {
            return IconPackShapeResult(
                category = DetectedShapeCategory.ROUNDED_SQUARE,
                estimatedCornerPercent = 24,
                confidence = 0f,
                source = "Default",
                sampleCount = 0
            )
        }

        val samples = bitmaps.mapNotNull { analyzeBitmapShape(it, isAdwMask = isAdwMask) }
        if (samples.isEmpty()) {
            return IconPackShapeResult(
                category = DetectedShapeCategory.MIXED,
                estimatedCornerPercent = 24,
                confidence = 0.2f,
                source = "Unframed glyphs",
                sampleCount = bitmaps.size
            )
        }

        val weightByCategory = HashMap<DetectedShapeCategory, Float>()
        val teardropVotes = HashMap<TeardropCorner, Float>()
        samples.forEach { sample ->
            weightByCategory[sample.category] =
                (weightByCategory[sample.category] ?: 0f) + sample.confidence
            if (sample.category == DetectedShapeCategory.TEARDROP) {
                teardropVotes[sample.teardropCorner] =
                    (teardropVotes[sample.teardropCorner] ?: 0f) + sample.confidence
            }
        }

        val winner = weightByCategory.maxBy { it.value }
        val totalWeight = weightByCategory.values.sum().coerceAtLeast(0.01f)
        val consensus = (winner.value / totalWeight).coerceIn(0f, 1f)

        val winningCategory = if (samples.size >= 3 && consensus < 0.42f) {
            DetectedShapeCategory.MIXED
        } else {
            winner.key
        }

        val winningTeardrop = teardropVotes.maxByOrNull { it.value }?.key ?: TeardropCorner.BOTTOM_END
        val avgCornerPct = samples
            .filter { it.category == winningCategory }
            .map { it.estimatedCornerPercent }
            .takeIf { it.isNotEmpty() }
            ?.average()
            ?.roundToInt()
            ?: winningCategory.toIconShapeMask().let {
                when (it) {
                    IconShapeMask.SQUARE -> 6
                    IconShapeMask.CIRCLE -> 50
                    IconShapeMask.SQUIRCLE -> 30
                    IconShapeMask.TEARDROP -> 34
                    else -> 24
                }
            }

        return IconPackShapeResult(
            category = winningCategory,
            teardropCorner = winningTeardrop,
            estimatedCornerPercent = avgCornerPct,
            confidence = consensus,
            source = sourceLabel,
            sampleCount = samples.size
        )
    }

    fun detectFromIconPack(
        packResources: Resources,
        packageName: String,
        filter: ParsedAppFilter,
        maxSamples: Int = 12
    ): IconPackShapeResult {
        // 1. Check explicit iconmask entries first (strongest shape signal in icon packs)
        if (filter.iconMasks.isNotEmpty()) {
            val maskBitmaps = filter.iconMasks.take(4).mapNotNull { name ->
                loadPackDrawableBitmap(packResources, packageName, name)
            }
            val maskResult = detectFromBitmaps(
                bitmaps = maskBitmaps,
                sourceLabel = "Pack icon mask",
                isAdwMask = true
            )
            maskBitmaps.forEach { if (!it.isRecycled) it.recycle() }
            if (maskResult.sampleCount > 0 && maskResult.category != DetectedShapeCategory.MIXED) {
                return maskResult
            }
        }

        // 2. Check explicit iconback frame entries
        if (filter.iconBacks.isNotEmpty()) {
            val backBitmaps = filter.iconBacks.take(4).mapNotNull { name ->
                loadPackDrawableBitmap(packResources, packageName, name)
            }
            val backResult = detectFromBitmaps(
                bitmaps = backBitmaps,
                sourceLabel = "Pack icon frame",
                isAdwMask = false
            )
            backBitmaps.forEach { if (!it.isRecycled) it.recycle() }
            if (backResult.sampleCount > 0 && backResult.category != DetectedShapeCategory.MIXED) {
                return backResult
            }
        }

        // 3. Sample mapped icon drawables evenly across appfilter entries
        val uniqueDrawables = filter.componentToDrawable.values.distinct().toList()
        if (uniqueDrawables.isEmpty()) {
            return IconPackShapeResult(
                category = DetectedShapeCategory.ROUNDED_SQUARE,
                estimatedCornerPercent = 24,
                confidence = 0f,
                source = "No mapped drawables",
                sampleCount = 0
            )
        }

        val step = max(1, uniqueDrawables.size / maxSamples.coerceAtLeast(1))
        val sampledNames = buildList {
            var idx = 0
            while (idx < uniqueDrawables.size && size < maxSamples * 2) {
                add(uniqueDrawables[idx])
                idx += step
            }
        }

        val loadedBitmaps = mutableListOf<Bitmap>()
        for (name in sampledNames) {
            if (loadedBitmaps.size >= maxSamples) break
            loadPackDrawableBitmap(packResources, packageName, name)?.let { bmp ->
                loadedBitmaps.add(bmp)
            }
        }

        return try {
            val result = detectFromBitmaps(
                bitmaps = loadedBitmaps,
                sourceLabel = "${loadedBitmaps.size} pack icons",
                isAdwMask = false
            )
            result
        } finally {
            loadedBitmaps.forEach { if (!it.isRecycled) it.recycle() }
        }
    }

    fun detectFromDrawables(
        drawables: List<Drawable>,
        sourceLabel: String = "System icons"
    ): IconPackShapeResult {
        if (drawables.isEmpty()) {
            return IconPackShapeResult(
                category = DetectedShapeCategory.ROUNDED_SQUARE,
                estimatedCornerPercent = 24,
                confidence = 0f,
                source = sourceLabel,
                sampleCount = 0
            )
        }

        // On Android O+, try inspecting AdaptiveIconDrawable.iconMask directly first
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val adaptive = drawables.firstNotNullOfOrNull { it as? AdaptiveIconDrawable }
            if (adaptive != null) {
                val maskBmp = rasterizeAdaptiveMask(adaptive)
                if (maskBmp != null) {
                    val sample = analyzeBitmapShape(maskBmp, isAdwMask = false)
                    maskBmp.recycle()
                    if (sample != null) {
                        return IconPackShapeResult(
                            category = sample.category,
                            teardropCorner = sample.teardropCorner,
                            estimatedCornerPercent = sample.estimatedCornerPercent,
                            confidence = 0.96f,
                            source = "System Adaptive Mask",
                            sampleCount = 1
                        )
                    }
                }
            }
        }

        val bitmaps = drawables.take(10).mapNotNull { d ->
            try {
                rasterizeDrawable(d)
            } catch (_: Throwable) {
                null
            }
        }
        return try {
            detectFromBitmaps(bitmaps, sourceLabel = sourceLabel, isAdwMask = false)
        } finally {
            bitmaps.forEach { if (!it.isRecycled) it.recycle() }
        }
    }

    private fun rasterizeAdaptiveMask(adaptive: AdaptiveIconDrawable): Bitmap? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return null
        return try {
            val maskPath = adaptive.iconMask
            val bmp = Bitmap.createBitmap(ANALYSIS_SIZE, ANALYSIS_SIZE, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            val bounds = adaptive.bounds
            val srcW = bounds.width().takeIf { it > 0 }?.toFloat() ?: 108f
            val srcH = bounds.height().takeIf { it > 0 }?.toFloat() ?: 108f
            val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = AndroidColor.WHITE
                style = android.graphics.Paint.Style.FILL
            }
            canvas.scale(ANALYSIS_SIZE / srcW, ANALYSIS_SIZE / srcH)
            canvas.translate(-bounds.left.toFloat(), -bounds.top.toFloat())
            canvas.drawPath(maskPath, paint)
            bmp
        } catch (_: Throwable) {
            null
        }
    }

    private fun loadPackDrawableBitmap(
        packResources: Resources,
        packageName: String,
        drawableName: String
    ): Bitmap? {
        val clean = drawableName.substringBeforeLast('.')
        val resId = packResources.getIdentifier(clean, "drawable", packageName)
            .takeIf { it != 0 }
            ?: packResources.getIdentifier(clean, "mipmap", packageName)
        if (resId == 0) return null
        val drawable = try {
            ResourcesCompat.getDrawable(packResources, resId, null)
        } catch (_: Throwable) {
            null
        } ?: return null
        return rasterizeDrawable(drawable)
    }

    private fun rasterizeDrawable(drawable: Drawable): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null && !drawable.bitmap.isRecycled) {
            val src = drawable.bitmap
            if (src.width == ANALYSIS_SIZE && src.height == ANALYSIS_SIZE) {
                return src.copy(Bitmap.Config.ARGB_8888, false)
            }
            return Bitmap.createScaledBitmap(src, ANALYSIS_SIZE, ANALYSIS_SIZE, true)
        }
        val bmp = Bitmap.createBitmap(ANALYSIS_SIZE, ANALYSIS_SIZE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawable.setBounds(0, 0, ANALYSIS_SIZE, ANALYSIS_SIZE)
        drawable.draw(canvas)
        return bmp
    }

    private data class TightBounds(
        val minX: Int,
        val minY: Int,
        val maxX: Int,
        val maxY: Int
    )

    private fun extractNormalizedGrid(bitmap: Bitmap, invertMask: Boolean): BooleanArray? {
        val scaled = if (bitmap.width == ANALYSIS_SIZE && bitmap.height == ANALYSIS_SIZE) {
            bitmap
        } else {
            Bitmap.createScaledBitmap(bitmap, ANALYSIS_SIZE, ANALYSIS_SIZE, true)
        }
        val pixels = IntArray(ANALYSIS_SIZE * ANALYSIS_SIZE)
        scaled.getPixels(pixels, 0, ANALYSIS_SIZE, 0, 0, ANALYSIS_SIZE, ANALYSIS_SIZE)
        if (scaled !== bitmap && !scaled.isRecycled) {
            scaled.recycle()
        }
        val grid = BooleanArray(ANALYSIS_SIZE * ANALYSIS_SIZE)
        for (i in pixels.indices) {
            val alpha = (pixels[i] ushr 24) and 0xFF
            grid[i] = if (invertMask) alpha < 128 else alpha >= ALPHA_SOLID_CUTOFF
        }
        return grid
    }

    private fun isInvertedAdwMask(grid: BooleanArray): Boolean {
        val corners = listOf(
            grid[1 * ANALYSIS_SIZE + 1],
            grid[1 * ANALYSIS_SIZE + (ANALYSIS_SIZE - 2)],
            grid[(ANALYSIS_SIZE - 2) * ANALYSIS_SIZE + 1],
            grid[(ANALYSIS_SIZE - 2) * ANALYSIS_SIZE + (ANALYSIS_SIZE - 2)]
        ).count { it }
        val center = grid[(ANALYSIS_SIZE / 2) * ANALYSIS_SIZE + (ANALYSIS_SIZE / 2)]
        return corners >= 3 && !center
    }

    private fun findTightBounds(grid: BooleanArray): TightBounds? {
        var minX = ANALYSIS_SIZE
        var minY = ANALYSIS_SIZE
        var maxX = -1
        var maxY = -1
        for (y in 0 until ANALYSIS_SIZE) {
            val rowOff = y * ANALYSIS_SIZE
            for (x in 0 until ANALYSIS_SIZE) {
                if (grid[rowOff + x]) {
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
            }
        }
        return if (maxX >= minX && maxY >= minY) {
            TightBounds(minX, minY, maxX, maxY)
        } else {
            null
        }
    }

    private fun computeGeometryOnly(grid: BooleanArray): IconContentGeometry {
        val bounds = findTightBounds(grid) ?: return IconContentGeometry(1.0f, false, 28)
        val boxW = bounds.maxX - bounds.minX + 1
        val boxH = bounds.maxY - bounds.minY + 1
        val fillFrac = (max(boxW, boxH).toFloat() / ANALYSIS_SIZE.toFloat()).coerceIn(0.45f, 1.0f)
        val area = (boxW * boxH).coerceAtLeast(1).toFloat()
        val solidRatio = countOpaqueInBox(grid, bounds) / area
        return IconContentGeometry(
            fillFraction = fillFrac,
            hasOpaqueFrame = solidRatio >= MIN_FILL_FOR_SHAPE && boxW >= 18 && boxH >= 18,
            cornerPercent = 28
        )
    }

    private fun countOpaqueInBox(grid: BooleanArray, bounds: TightBounds): Int {
        var count = 0
        for (y in bounds.minY..bounds.maxY) {
            val rowOff = y * ANALYSIS_SIZE
            for (x in bounds.minX..bounds.maxX) {
                if (grid[rowOff + x]) count++
            }
        }
        return count
    }

    private fun isNeighborhoodOpaque(
        grid: BooleanArray,
        bounds: TightBounds,
        nx: Float,
        ny: Float
    ): Boolean {
        val cx = (bounds.minX + (bounds.maxX - bounds.minX) * nx).roundToInt()
        val cy = (bounds.minY + (bounds.maxY - bounds.minY) * ny).roundToInt()
        for (dy in -1..1) {
            val py = (cy + dy).coerceIn(0, ANALYSIS_SIZE - 1)
            for (dx in -1..1) {
                val px = (cx + dx).coerceIn(0, ANALYSIS_SIZE - 1)
                if (grid[py * ANALYSIS_SIZE + px]) return true
            }
        }
        return false
    }

    /**
     * Walks radially from the bounding-box center toward a target corner `(dirX, dirY)`
     * and returns the furthest normalized Chebyshev reach `t in [0f, 1f]` that stays inside the shape.
     *  - `t ≈ 1.0` -> sharp square corner `(±1, ±1)`
     *  - `t ≈ 0.707` -> inscribed circle arc `(±0.707, ±0.707)`
     */
    private fun traceDiagonalReach(
        grid: BooleanArray,
        bounds: TightBounds,
        dirX: Float,
        dirY: Float
    ): Float {
        val cx = (bounds.minX + bounds.maxX) * 0.5f
        val cy = (bounds.minY + bounds.maxY) * 0.5f
        val halfW = (bounds.maxX - bounds.minX) * 0.5f
        val halfH = (bounds.maxY - bounds.minY) * 0.5f
        val steps = 36
        var furthest = 0f
        for (i in 10..steps) {
            val t = i / steps.toFloat()
            val px = (cx + dirX * halfW * t).roundToInt().coerceIn(0, ANALYSIS_SIZE - 1)
            val py = (cy + dirY * halfH * t).roundToInt().coerceIn(0, ANALYSIS_SIZE - 1)
            if (grid[py * ANALYSIS_SIZE + px]) {
                furthest = t
            }
        }
        return min(1f, furthest)
    }
}
