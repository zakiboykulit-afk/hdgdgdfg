package com.example.ui.transition

import androidx.compose.runtime.Immutable
import org.json.JSONArray
import kotlin.math.abs

/**
 * Pure-Kotlin 1D/2D cubic-bezier curve solver `(0,0) -> (x1,y1) -> (x2,y2) -> (1,1)`
 * that faithfully preserves overshoot (`y > 1`) and anticipation (`y < 0`) control points
 * used in OS app launch / close curves.
 */
@Immutable
data class CubicBezierCurve(
    val x1: Float,
    val y1: Float,
    val x2: Float,
    val y2: Float
) {
    /**
     * Evaluates curve value `y(u)` where `x(u) == t` for `t in [0f, 1f]`.
     * Output is intentionally NOT clamped to `[0f, 1f]` so overshoot/springback points execute faithfully.
     */
    fun evaluate(t: Float): Float {
        if (t <= 0f) return 0f
        if (t >= 1f) return 1f
        val u = solveForU(t)
        return sampleY(u)
    }

    private fun sampleX(u: Float): Float {
        val inv = 1f - u
        return (3f * inv * inv * u * x1) +
            (3f * inv * u * u * x2) +
            (u * u * u)
    }

    private fun sampleDerivativeX(u: Float): Float {
        val inv = 1f - u
        return (3f * inv * inv * x1) +
            (6f * inv * u * (x2 - x1)) +
            (3f * u * u * (1f - x2))
    }

    private fun sampleY(u: Float): Float {
        val inv = 1f - u
        return (3f * inv * inv * u * y1) +
            (3f * inv * u * u * y2) +
            (u * u * u)
    }

    private fun solveForU(targetX: Float): Float {
        var u = targetX
        for (i in 0 until 6) {
            val err = sampleX(u) - targetX
            if (abs(err) < 1e-5f) return u
            val d = sampleDerivativeX(u)
            if (abs(d) < 1e-5f) break
            u = (u - err / d).coerceIn(0f, 1f)
        }

        // Monotonic bisection fallback (14 iterations -> ~6e-5 accuracy)
        var lo = 0f
        var hi = 1f
        u = targetX
        for (i in 0 until 14) {
            val xVal = sampleX(u)
            if (abs(xVal - targetX) < 1e-5f) return u
            if (targetX > xVal) lo = u else hi = u
            u = (lo + hi) * 0.5f
        }
        return u
    }

    fun toJsonArray(): JSONArray = JSONArray().apply {
        put(x1.toDouble())
        put(y1.toDouble())
        put(x2.toDouble())
        put(y2.toDouble())
    }

    companion object {
        val USER_OPEN_POSITION = CubicBezierCurve(0f, 0.4969952f, 0f, 0.9951267f)
        val USER_OPEN_WIDTH = CubicBezierCurve(0.43404445f, 0.7641226f, 0.32482103f, 1.030806f)
        val USER_OPEN_HEIGHT = CubicBezierCurve(0.3f, 0.1f, 0.10163762f, 1f)
        val USER_OPEN_CORNER = CubicBezierCurve(0.7966496f, 0f, 1f, 0.5021033f)

        val USER_CLOSE_POSITION = CubicBezierCurve(0.35f, -0.0135216415f, 0.33f, 1.2025241f)
        val USER_CLOSE_WIDTH = CubicBezierCurve(0.35f, 1.0970553f, 0.2009385f, 1.0048077f)
        val USER_CLOSE_HEIGHT = CubicBezierCurve(0.35f, 1.1042669f, 0.33f, 1.0030048f)
        val USER_CLOSE_CORNER = CubicBezierCurve(0.35f, 1.102464f, 0.33f, 0.40534854f)

        fun fromJsonArray(array: JSONArray?): CubicBezierCurve? {
            if (array == null || array.length() < 4) return null
            return try {
                CubicBezierCurve(
                    x1 = array.getDouble(0).toFloat().coerceIn(0f, 1f),
                    y1 = array.getDouble(1).toFloat().coerceIn(-0.5f, 1.8f),
                    x2 = array.getDouble(2).toFloat().coerceIn(0f, 1f),
                    y2 = array.getDouble(3).toFloat().coerceIn(-0.5f, 1.8f)
                )
            } catch (_: Throwable) {
                null
            }
        }
    }
}
