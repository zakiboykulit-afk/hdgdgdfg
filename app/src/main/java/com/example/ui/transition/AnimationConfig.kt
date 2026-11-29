package com.example.ui.transition

import android.graphics.RectF
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.LinearInterpolator
import android.view.animation.OvershootInterpolator
import android.view.animation.PathInterpolator
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Immutable
import org.json.JSONObject
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

enum class AnimationCurve(val displayName: String) {
    SPRING("Spring"),
    OVERSHOOT("Overshoot"),
    FAST_OUT_SLOW_IN("FastOutSlowIn"),
    EMPHASIZED("Emphasized"),
    LINEAR("Linear");

    companion object {
        fun fromName(raw: String?): AnimationCurve {
            return entries.firstOrNull { it.name == raw } ?: SPRING
        }
    }
}

@Immutable
data class AnimationConfig(
    // Editable Open Animation
    val curve: AnimationCurve = AnimationCurve.SPRING,
    val durationMs: Int = 340,
    val stiffness: Float = 420f,
    val dampingRatio: Float = 0.92f,
    val widthPercent: Float = 1.0f,
    val heightPercent: Float = 1.0f,
    val posXOffset: Float = 0.0f,
    val posYOffset: Float = 0.0f,
    val iconCornerDp: Float = 16f,
    val windowCornerDp: Float = 28f,
    val motionBlurStrength: Float = 0.85f,

    // Independent Editable Close Animation (does NOT merely reverse Open)
    val closeCurve: AnimationCurve = AnimationCurve.SPRING,
    val closeDurationMs: Int = 300,
    val closeStiffness: Float = 500f,
    val closeDampingRatio: Float = 0.84f,
    val closeWidthPercent: Float = 1.0f,
    val closeHeightPercent: Float = 1.0f,
    val closePosXOffset: Float = 0.0f,
    val closePosYOffset: Float = 0.0f,
    val closeWindowCornerDp: Float = 36f,
    val closeMotionBlurStrength: Float = 1.05f,
    val closingArcLiftDp: Float = 38f,
    val closeTrackNavSwipeX: Boolean = true,
    val closeSwipeFollowStrength: Float = 1.0f,

    // Shared Workspace & Visual Feel
    val gridZoom: Float = 0.94f,
    val blurRadiusDp: Float = 10f,
    val wallpaperScale: Float = 1.08f,
    val stretchIconWithWindow: Boolean = true,
    val useSystemOverlay: Boolean = false,
    val homeRecoilStrength: Float = 0.65f,

    // JSON Per-Channel Cubic Bezier Engine (version 1)
    val version: Int = 1,
    val appLaunchAnimationEnabled: Boolean = true,
    val useJsonBezierCurves: Boolean = false,
    val advancedTexture: Boolean = true,
    val advancedBlur: Int = 100,
    val advancedScale: Int = 10,
    val advancedSmoothing: Int = 0,
    val openPositionCurve: CubicBezierCurve = CubicBezierCurve.USER_OPEN_POSITION,
    val openWidthCurve: CubicBezierCurve = CubicBezierCurve.USER_OPEN_WIDTH,
    val openHeightCurve: CubicBezierCurve = CubicBezierCurve.USER_OPEN_HEIGHT,
    val openCornerCurve: CubicBezierCurve = CubicBezierCurve.USER_OPEN_CORNER,
    val closePositionCurve: CubicBezierCurve = CubicBezierCurve.USER_CLOSE_POSITION,
    val closeWidthCurve: CubicBezierCurve = CubicBezierCurve.USER_CLOSE_WIDTH,
    val closeHeightCurve: CubicBezierCurve = CubicBezierCurve.USER_CLOSE_HEIGHT,
    val closeCornerCurve: CubicBezierCurve = CubicBezierCurve.USER_CLOSE_CORNER
) {
    fun effectiveBlurRadiusDp(): Float {
        return if (useJsonBezierCurves) {
            (advancedBlur.coerceIn(0, 100) / 100f) * 18f
        } else {
            blurRadiusDp
        }
    }

    fun effectiveWallpaperScale(): Float {
        return if (useJsonBezierCurves) {
            1f + (advancedScale.coerceIn(0, 100) / 100f) * 1.15f
        } else {
            wallpaperScale
        }
    }

    fun effectiveGridZoom(): Float {
        return if (useJsonBezierCurves) {
            (1f - (advancedScale.coerceIn(0, 100) / 100f) * 0.60f).coerceIn(0.78f, 1.05f)
        } else {
            gridZoom
        }
    }

    /**
     * Computes the custom shrunk/positioned mid-flight frame for Opening on a [screenW] x [screenH] canvas.
     */
    fun computeCustomFrameRect(screenW: Float, screenH: Float): RectF {
        val w = screenW * widthPercent.coerceIn(0.30f, 1.0f)
        val h = screenH * heightPercent.coerceIn(0.30f, 1.0f)
        val freeX = (screenW - w).coerceAtLeast(0f)
        val freeY = (screenH - h).coerceAtLeast(0f)
        val travelX = maxOf(freeX * 0.5f, screenW * 0.20f)
        val travelY = maxOf(freeY * 0.5f, screenH * 0.14f)
        val cx = screenW * 0.5f + posXOffset.coerceIn(-1f, 1f) * travelX
        val cy = screenH * 0.5f + posYOffset.coerceIn(-1f, 1f) * travelY
        return RectF(cx - w * 0.5f, cy - h * 0.5f, cx + w * 0.5f, cy + h * 0.5f)
    }

    /**
     * Computes the custom shrunk/positioned mid-flight frame for Closing on a [screenW] x [screenH] canvas,
     * incorporating optional [swipeBiasX] (-1f left .. 0f center .. +1f right) from the navigation bar.
     */
    fun computeCustomCloseFrameRect(
        screenW: Float,
        screenH: Float,
        swipeBiasX: Float = 0f
    ): RectF {
        val w = screenW * closeWidthPercent.coerceIn(0.30f, 1.0f)
        val h = screenH * closeHeightPercent.coerceIn(0.30f, 1.0f)
        val freeX = (screenW - w).coerceAtLeast(0f)
        val freeY = (screenH - h).coerceAtLeast(0f)
        val swipeTerm = if (closeTrackNavSwipeX) {
            swipeBiasX.coerceIn(-1f, 1f) * closeSwipeFollowStrength.coerceIn(0f, 1.5f)
        } else {
            0f
        }
        val effectiveBiasX = (closePosXOffset.coerceIn(-1f, 1f) + swipeTerm).coerceIn(-1.25f, 1.25f)
        val travelX = maxOf(freeX * 0.5f, screenW * 0.19f)
        val travelY = maxOf(freeY * 0.5f, screenH * 0.14f)
        val cx = screenW * 0.5f + effectiveBiasX * travelX
        val cy = screenH * 0.5f + closePosYOffset.coerceIn(-1f, 1f) * travelY
        return RectF(cx - w * 0.5f, cy - h * 0.5f, cx + w * 0.5f, cy + h * 0.5f)
    }

    /**
     * Computes the animated window rect at [progress] (`0f` = [startRect], `1f` = Fullscreen).
     * When [useJsonBezierCurves] is active, drives position, width, height, and corner channels
     * independently via their cubic-bezier splines (preserving overshoot/anticipation!).
     */
    fun computeMorphedRect(
        startRect: RectF,
        screenW: Float,
        screenH: Float,
        progress: Float,
        isClosing: Boolean = false,
        outRect: RectF = RectF(),
        swipeBiasX: Float = 0f
    ): RectF {
        val p = progress.coerceIn(0f, 1f)
        val fullRect = RectF(0f, 0f, screenW, screenH)

        if (useJsonBezierCurves) {
            val smoothBlend = (advancedSmoothing.coerceIn(0, 100) / 100f) * 0.25f
            val startCx = startRect.centerX()
            val startCy = startRect.centerY()
            val endCx = screenW * 0.5f
            val endCy = screenH * 0.5f

            val yPosT: Float
            val widthT: Float
            val heightT: Float

            if (!isClosing) {
                val rawPos = openPositionCurve.evaluate(p)
                val rawW = openWidthCurve.evaluate(p)
                val rawH = openHeightCurve.evaluate(p)
                val linearBlend = smoothStep(p)
                yPosT = rawPos * (1f - smoothBlend) + linearBlend * smoothBlend
                widthT = rawW * (1f - smoothBlend) + linearBlend * smoothBlend
                heightT = rawH * (1f - smoothBlend) + linearBlend * smoothBlend
            } else {
                // Closing animates progress from 1f -> 0f, so elapsed time u goes 0f -> 1f
                val u = (1f - p).coerceIn(0f, 1f)
                val evalPos = closePositionCurve.evaluate(u)
                val evalW = closeWidthCurve.evaluate(u)
                val evalH = closeHeightCurve.evaluate(u)
                val rawPos = 1f - evalPos
                val rawW = 1f - evalW
                val rawH = 1f - evalH
                val linearBlend = p
                yPosT = rawPos * (1f - smoothBlend) + linearBlend * smoothBlend
                widthT = rawW * (1f - smoothBlend) + linearBlend * smoothBlend
                heightT = rawH * (1f - smoothBlend) + linearBlend * smoothBlend
            }

            // Couple horizontal center X with horizontal width expansion/contraction so
            // edge icons expand outward cleanly on Open and glide back onto their X column on Close.
            val xPosT = if (!isClosing) {
                (widthT * 0.88f + yPosT * 0.12f).coerceIn(0f, 1.04f)
            } else {
                widthT.coerceIn(0f, 1.02f) * 0.72f + yPosT.coerceIn(-0.015f, 1.02f) * 0.28f
            }

            var cx = startCx + (endCx - startCx) * xPosT
            var cy = startCy + (endCy - startCy) * yPosT
            val w = (startRect.width() + (screenW - startRect.width()) * widthT).coerceAtLeast(16f)
            val h = (startRect.height() + (screenH - startRect.height()) * heightT).coerceAtLeast(16f)

            val pullEnv = sin(p.toDouble().pow(0.85) * PI).toFloat()
            val midXBias = if (!isClosing) {
                posXOffset.coerceIn(-1f, 1f)
            } else {
                val swipeTerm = if (closeTrackNavSwipeX) {
                    swipeBiasX.coerceIn(-1f, 1f) * closeSwipeFollowStrength.coerceIn(0f, 1.5f)
                } else {
                    0f
                }
                (closePosXOffset.coerceIn(-1f, 1f) + swipeTerm).coerceIn(-1.25f, 1.25f)
            }
            val midYBias = if (!isClosing) posYOffset.coerceIn(-1f, 1f) else closePosYOffset.coerceIn(-1f, 1f)
            cx += midXBias * screenW * 0.19f * pullEnv
            cy += midYBias * screenH * 0.14f * pullEnv

            outRect.set(cx - w * 0.5f, cy - h * 0.5f, cx + w * 0.5f, cy + h * 0.5f)
            return outRect
        }

        if (!isClosing) {
            val hasCustomOpenFrame = widthPercent < 0.995f ||
                heightPercent < 0.995f ||
                abs(posXOffset) > 0.01f ||
                abs(posYOffset) > 0.01f

            if (!hasCustomOpenFrame) {
                // Decoupled flagship open kinematics: center Y lifts early while X expands in sync with width
                val yPosT = (1f - (1f - p) * (1f - p)).coerceIn(0f, 1f)
                val widthT = smoothStep((p * 1.08f).coerceIn(0f, 1f)) * 0.35f + p * 0.65f
                val heightT = p

                val startCx = startRect.centerX()
                val startCy = startRect.centerY()
                val endCx = screenW * 0.5f
                val endCy = screenH * 0.5f
                val cx = startCx + (endCx - startCx) * widthT
                val cy = startCy + (endCy - startCy) * yPosT
                val w = startRect.width() + (screenW - startRect.width()) * widthT
                val h = startRect.height() + (screenH - startRect.height()) * heightT
                outRect.set(cx - w * 0.5f, cy - h * 0.5f, cx + w * 0.5f, cy + h * 0.5f)
            } else {
                val customMidRect = computeCustomFrameRect(screenW, screenH)
                val s1 = smoothStep((p / 0.56f).coerceIn(0f, 1f))
                val s2 = smoothStep(((p - 0.32f) / 0.68f).coerceIn(0f, 1f))
                val left1 = startRect.left + (customMidRect.left - startRect.left) * s1
                val top1 = startRect.top + (customMidRect.top - startRect.top) * s1
                val right1 = startRect.right + (customMidRect.right - startRect.right) * s1
                val bottom1 = startRect.bottom + (customMidRect.bottom - startRect.bottom) * s1
                outRect.set(
                    left1 + (fullRect.left - left1) * s2,
                    top1 + (fullRect.top - top1) * s2,
                    right1 + (fullRect.right - right1) * s2,
                    bottom1 + (fullRect.bottom - bottom1) * s2
                )
            }
        } else {
            val hasCustomCloseFrame = closeWidthPercent < 0.995f ||
                closeHeightPercent < 0.995f ||
                abs(closePosXOffset) > 0.01f ||
                abs(closePosYOffset) > 0.01f

            if (!hasCustomCloseFrame) {
                // Independent close kinematics: X tracks width contraction monotonically onto the icon slot
                val yPosT = smoothStep(p)
                val sizeT = (p * p * 0.35f + p * 0.65f).coerceIn(0f, 1f)

                val startCx = startRect.centerX()
                val startCy = startRect.centerY()
                val endCx = screenW * 0.5f
                val endCy = screenH * 0.5f
                val cx = startCx + (endCx - startCx) * sizeT
                val cy = startCy + (endCy - startCy) * yPosT
                val w = startRect.width() + (screenW - startRect.width()) * sizeT
                val h = startRect.height() + (screenH - startRect.height()) * sizeT
                outRect.set(cx - w * 0.5f, cy - h * 0.5f, cx + w * 0.5f, cy + h * 0.5f)

                if (closeTrackNavSwipeX) {
                    val activeSwipeX = swipeBiasX.coerceIn(-1f, 1f) * closeSwipeFollowStrength.coerceIn(0f, 1.5f)
                    if (abs(activeSwipeX) > 0.005f) {
                        val swipeEnv = sin(p.toDouble().pow(0.82) * PI).toFloat()
                        outRect.offset(activeSwipeX * screenW * 0.19f * swipeEnv, 0f)
                    }
                }
            } else {
                val customCloseRect = computeCustomCloseFrameRect(screenW, screenH, swipeBiasX)
                val s1 = smoothStep((p / 0.54f).coerceIn(0f, 1f))
                val s2 = smoothStep(((p - 0.30f) / 0.70f).coerceIn(0f, 1f))
                val left1 = startRect.left + (customCloseRect.left - startRect.left) * s1
                val top1 = startRect.top + (customCloseRect.top - startRect.top) * s1
                val right1 = startRect.right + (customCloseRect.right - startRect.right) * s1
                val bottom1 = startRect.bottom + (customCloseRect.bottom - startRect.bottom) * s1
                outRect.set(
                    left1 + (fullRect.left - left1) * s2,
                    top1 + (fullRect.top - top1) * s2,
                    right1 + (fullRect.right - right1) * s2,
                    bottom1 + (fullRect.bottom - bottom1) * s2
                )
            }
        }

        // Preserve subtle overshoot feel cleanly if spring/overshoot pushes progress > 1f
        val overshoot = (progress - 1f).coerceIn(-0.05f, 0.08f)
        if (overshoot > 0.001f) {
            val padX = screenW * overshoot * 0.15f
            val padY = screenH * overshoot * 0.15f
            outRect.set(
                (outRect.left - padX).coerceAtLeast(0f),
                (outRect.top - padY).coerceAtLeast(0f),
                (outRect.right + padX).coerceAtMost(screenW),
                (outRect.bottom + padY).coerceAtMost(screenH)
            )
        }

        // Parabolic mid-flight arc lift (independent closingArcLiftDp on Close vs delicate 8dp lift on Open)
        val arcEnv = sin(p * PI).toFloat()
        val liftDpFactor = if (isClosing) -closingArcLiftDp.coerceIn(0f, 84f) else -8f
        outRect.offset(0f, liftDpFactor * arcEnv)
        return outRect
    }

    fun effectiveCornerDp(progress: Float, isClosing: Boolean): Float {
        val pClamped = progress.coerceIn(0f, 1f)
        if (useJsonBezierCurves) {
            return if (!isClosing) {
                val cT = openCornerCurve.evaluate(pClamped)
                val targetCorner = windowCornerDp.coerceAtLeast(16f)
                (iconCornerDp + (targetCorner - iconCornerDp) * cT * (1f - pClamped * 0.7f)).coerceAtLeast(0f)
            } else {
                val u = (1f - pClamped).coerceIn(0f, 1f)
                val cT = closeCornerCurve.evaluate(u)
                val startCorner = closeWindowCornerDp.coerceAtLeast(24f)
                (startCorner * (1f - cT) + iconCornerDp * cT).coerceAtLeast(0f)
            }
        }
        val midCorner = if (isClosing) closeWindowCornerDp else windowCornerDp
        return if (pClamped <= 0.65f) {
            iconCornerDp + (midCorner - iconCornerDp) * (pClamped / 0.65f)
        } else {
            midCorner + (0f - midCorner) * ((pClamped - 0.65f) / 0.35f)
        }.coerceAtLeast(0f)
    }

    fun effectiveMotionBlur(isClosing: Boolean): Float {
        val base = if (isClosing) closeMotionBlurStrength else motionBlurStrength
        return if (useJsonBezierCurves) {
            (base * (advancedBlur.coerceIn(0, 100) / 100f)).coerceIn(0f, 1.5f)
        } else {
            base.coerceIn(0f, 1.5f)
        }
    }

    fun toOpenAnimationSpec(): AnimationSpec<Float> {
        if (useJsonBezierCurves) {
            return tween(
                durationMillis = durationMs.coerceIn(120, 1500),
                easing = LinearEasing
            )
        }
        return buildSpec(
            targetCurve = curve,
            targetDurationMs = durationMs,
            targetStiffness = stiffness,
            targetDamping = dampingRatio
        )
    }

    fun toCloseAnimationSpec(): AnimationSpec<Float> {
        if (useJsonBezierCurves) {
            return tween(
                durationMillis = closeDurationMs.coerceIn(120, 1500),
                easing = LinearEasing
            )
        }
        return buildSpec(
            targetCurve = closeCurve,
            targetDurationMs = closeDurationMs,
            targetStiffness = closeStiffness,
            targetDamping = closeDampingRatio
        )
    }

    fun toFastCloseAnimationSpec(): AnimationSpec<Float> {
        if (useJsonBezierCurves) {
            val fastDuration = (closeDurationMs * 0.45f).roundToInt().coerceIn(140, 220)
            return tween(
                durationMillis = fastDuration,
                easing = LinearEasing
            )
        }
        return spring(
            stiffness = 1450f,
            dampingRatio = 0.76f
        )
    }

    fun toComposeAnimationSpec(isClosing: Boolean = false): AnimationSpec<Float> {
        return if (isClosing) toCloseAnimationSpec() else toOpenAnimationSpec()
    }

    fun interpolateProgress(linearT: Float, isClosing: Boolean = false): Float {
        val t = linearT.coerceIn(0f, 1f)
        if (useJsonBezierCurves) {
            return if (isClosing) {
                (1f - closePositionCurve.evaluate(1f - t)).coerceIn(0f, 1.25f)
            } else {
                openPositionCurve.evaluate(t)
            }
        }
        val targetCurve = if (isClosing) closeCurve else curve
        return when (targetCurve) {
            AnimationCurve.SPRING -> AccelerateDecelerateInterpolator().getInterpolation(t)
            AnimationCurve.OVERSHOOT -> OvershootInterpolator(1.35f).getInterpolation(t)
            AnimationCurve.FAST_OUT_SLOW_IN -> PathInterpolator(0.4f, 0f, 0.2f, 1f).getInterpolation(t)
            AnimationCurve.EMPHASIZED -> PathInterpolator(0.2f, 0f, 0f, 1f).getInterpolation(t)
            AnimationCurve.LINEAR -> t
        }
    }

    fun toJsonString(): String {
        val openObj = JSONObject().apply {
            put("duration", durationMs)
            put("advancedTexture", advancedTexture)
            put("advancedBlur", advancedBlur)
            put("advancedScale", advancedScale)
            put("advancedSmoothing", advancedSmoothing)
            put("position", openPositionCurve.toJsonArray())
            put("width", openWidthCurve.toJsonArray())
            put("height", openHeightCurve.toJsonArray())
            put("corner", openCornerCurve.toJsonArray())
        }
        val closeObj = JSONObject().apply {
            put("duration", closeDurationMs)
            put("position", closePositionCurve.toJsonArray())
            put("width", closeWidthCurve.toJsonArray())
            put("height", closeHeightCurve.toJsonArray())
            put("corner", closeCornerCurve.toJsonArray())
        }
        return JSONObject().apply {
            put("version", version)
            put("appLaunchAnimationEnabled", appLaunchAnimationEnabled)
            put("open", openObj)
            put("close", closeObj)
        }.toString(4)
    }

    private fun buildSpec(
        targetCurve: AnimationCurve,
        targetDurationMs: Int,
        targetStiffness: Float,
        targetDamping: Float
    ): AnimationSpec<Float> {
        return when (targetCurve) {
            AnimationCurve.SPRING -> spring(
                stiffness = targetStiffness.coerceIn(120f, 950f),
                dampingRatio = targetDamping.coerceIn(0.50f, 1.05f)
            )
            AnimationCurve.OVERSHOOT -> {
                val interpolator = OvershootInterpolator(1.35f)
                tween(
                    durationMillis = targetDurationMs.coerceIn(150, 1000),
                    easing = Easing { x -> interpolator.getInterpolation(x) }
                )
            }
            AnimationCurve.FAST_OUT_SLOW_IN -> {
                val interpolator = PathInterpolator(0.4f, 0f, 0.2f, 1f)
                tween(
                    durationMillis = targetDurationMs.coerceIn(150, 1000),
                    easing = Easing { x -> interpolator.getInterpolation(x) }
                )
            }
            AnimationCurve.EMPHASIZED -> {
                val interpolator = PathInterpolator(0.2f, 0f, 0f, 1f)
                tween(
                    durationMillis = targetDurationMs.coerceIn(150, 1000),
                    easing = Easing { x -> interpolator.getInterpolation(x) }
                )
            }
            AnimationCurve.LINEAR -> {
                val interpolator = LinearInterpolator()
                tween(
                    durationMillis = targetDurationMs.coerceIn(150, 1000),
                    easing = Easing { x -> interpolator.getInterpolation(x) }
                )
            }
        }
    }

    companion object {
        val DEFAULT = AnimationConfig()

        val ORIGIN_SILK = AnimationConfig(
            curve = AnimationCurve.SPRING,
            durationMs = 330,
            stiffness = 460f,
            dampingRatio = 0.89f,
            widthPercent = 0.96f,
            heightPercent = 0.94f,
            posXOffset = 0f,
            posYOffset = 0.02f,
            iconCornerDp = 18f,
            windowCornerDp = 36f,
            motionBlurStrength = 0.92f,
            closeCurve = AnimationCurve.SPRING,
            closeDurationMs = 320,
            closeStiffness = 440f,
            closeDampingRatio = 0.88f,
            closeWidthPercent = 0.82f,
            closeHeightPercent = 0.78f,
            closePosXOffset = 0f,
            closePosYOffset = -0.10f,
            closeWindowCornerDp = 40f,
            closeMotionBlurStrength = 1.08f,
            closingArcLiftDp = 48f,
            closeTrackNavSwipeX = true,
            closeSwipeFollowStrength = 1.15f,
            gridZoom = 0.89f,
            blurRadiusDp = 18f,
            wallpaperScale = 1.12f,
            homeRecoilStrength = 0.82f
        )

        val FLOATING_WINDOW = AnimationConfig(
            curve = AnimationCurve.SPRING,
            durationMs = 380,
            stiffness = 380f,
            dampingRatio = 0.88f,
            widthPercent = 0.65f,
            heightPercent = 0.56f,
            posXOffset = 0f,
            posYOffset = -0.14f,
            iconCornerDp = 18f,
            windowCornerDp = 32f,
            motionBlurStrength = 0.95f,
            closeCurve = AnimationCurve.SPRING,
            closeDurationMs = 320,
            closeStiffness = 460f,
            closeDampingRatio = 0.82f,
            closeWidthPercent = 0.58f,
            closeHeightPercent = 0.52f,
            closePosXOffset = 0f,
            closePosYOffset = -0.22f,
            closeWindowCornerDp = 38f,
            closeMotionBlurStrength = 1.05f,
            closingArcLiftDp = 42f,
            gridZoom = 0.90f,
            blurRadiusDp = 16f,
            wallpaperScale = 1.14f,
            stretchIconWithWindow = true,
            useSystemOverlay = false,
            homeRecoilStrength = 0.72f
        )

        val OVERSHOOT_POP = AnimationConfig(
            curve = AnimationCurve.OVERSHOOT,
            durationMs = 360,
            widthPercent = 0.85f,
            heightPercent = 0.80f,
            posXOffset = 0f,
            posYOffset = 0f,
            iconCornerDp = 16f,
            windowCornerDp = 28f,
            motionBlurStrength = 1.05f,
            closeCurve = AnimationCurve.SPRING,
            closeDurationMs = 280,
            closeStiffness = 580f,
            closeDampingRatio = 0.78f,
            closeWidthPercent = 0.74f,
            closeHeightPercent = 0.70f,
            closePosYOffset = -0.14f,
            closeWindowCornerDp = 36f,
            closeMotionBlurStrength = 1.15f,
            closingArcLiftDp = 44f,
            gridZoom = 0.92f,
            blurRadiusDp = 12f,
            wallpaperScale = 1.10f,
            stretchIconWithWindow = true,
            useSystemOverlay = false,
            homeRecoilStrength = 0.80f
        )

        val SLOW_MO_DEBUG = AnimationConfig(
            curve = AnimationCurve.FAST_OUT_SLOW_IN,
            durationMs = 850,
            widthPercent = 0.58f,
            heightPercent = 0.50f,
            posXOffset = 0f,
            posYOffset = 0f,
            iconCornerDp = 16f,
            windowCornerDp = 30f,
            motionBlurStrength = 1.10f,
            closeCurve = AnimationCurve.EMPHASIZED,
            closeDurationMs = 820,
            closeWidthPercent = 0.52f,
            closeHeightPercent = 0.46f,
            closePosYOffset = -0.20f,
            closeWindowCornerDp = 38f,
            closeMotionBlurStrength = 1.20f,
            closingArcLiftDp = 46f,
            gridZoom = 0.86f,
            blurRadiusDp = 22f,
            wallpaperScale = 1.18f,
            stretchIconWithWindow = true,
            useSystemOverlay = false,
            homeRecoilStrength = 0.85f
        )

        val IOS_SILK = AnimationConfig(
            curve = AnimationCurve.SPRING,
            durationMs = 390,
            stiffness = 340f,
            dampingRatio = 0.96f,
            widthPercent = 1.0f,
            heightPercent = 1.0f,
            posXOffset = 0f,
            posYOffset = 0f,
            iconCornerDp = 18f,
            windowCornerDp = 38f,
            motionBlurStrength = 0.65f,
            closeCurve = AnimationCurve.SPRING,
            closeDurationMs = 340,
            closeStiffness = 430f,
            closeDampingRatio = 0.92f,
            closeWidthPercent = 0.84f,
            closeHeightPercent = 0.80f,
            closePosYOffset = -0.10f,
            closeWindowCornerDp = 42f,
            closeMotionBlurStrength = 0.78f,
            closingArcLiftDp = 28f,
            gridZoom = 0.92f,
            blurRadiusDp = 18f,
            wallpaperScale = 1.10f,
            stretchIconWithWindow = true,
            useSystemOverlay = false,
            homeRecoilStrength = 0.50f
        )

        val HYPEROS_SPRING = AnimationConfig(
            curve = AnimationCurve.SPRING,
            durationMs = 310,
            stiffness = 560f,
            dampingRatio = 0.82f,
            widthPercent = 0.82f,
            heightPercent = 0.78f,
            posXOffset = 0f,
            posYOffset = -0.06f,
            iconCornerDp = 18f,
            windowCornerDp = 30f,
            motionBlurStrength = 1.15f,
            closeCurve = AnimationCurve.SPRING,
            closeDurationMs = 260,
            closeStiffness = 640f,
            closeDampingRatio = 0.76f,
            closeWidthPercent = 0.68f,
            closeHeightPercent = 0.64f,
            closePosYOffset = -0.22f,
            closeWindowCornerDp = 38f,
            closeMotionBlurStrength = 1.25f,
            closingArcLiftDp = 52f,
            gridZoom = 0.88f,
            blurRadiusDp = 14f,
            wallpaperScale = 1.15f,
            stretchIconWithWindow = true,
            useSystemOverlay = false,
            homeRecoilStrength = 0.90f
        )

        val USER_BEZIER_PRESET = AnimationConfig(
            version = 1,
            appLaunchAnimationEnabled = true,
            useJsonBezierCurves = true,
            durationMs = 400,
            closeDurationMs = 450,
            advancedTexture = true,
            advancedBlur = 100,
            advancedScale = 10,
            advancedSmoothing = 0,
            gridZoom = 0.94f,
            blurRadiusDp = 18f,
            wallpaperScale = 1.12f,
            iconCornerDp = 16f,
            windowCornerDp = 32f,
            closeWindowCornerDp = 36f,
            openPositionCurve = CubicBezierCurve.USER_OPEN_POSITION,
            openWidthCurve = CubicBezierCurve.USER_OPEN_WIDTH,
            openHeightCurve = CubicBezierCurve.USER_OPEN_HEIGHT,
            openCornerCurve = CubicBezierCurve.USER_OPEN_CORNER,
            closePositionCurve = CubicBezierCurve.USER_CLOSE_POSITION,
            closeWidthCurve = CubicBezierCurve.USER_CLOSE_WIDTH,
            closeHeightCurve = CubicBezierCurve.USER_CLOSE_HEIGHT,
            closeCornerCurve = CubicBezierCurve.USER_CLOSE_CORNER
        )

        fun fromJsonString(raw: String, base: AnimationConfig = DEFAULT): AnimationConfig? {
            return try {
                val obj = JSONObject(raw.trim())
                val version = obj.optInt("version", base.version)
                val enabled = obj.optBoolean("appLaunchAnimationEnabled", base.appLaunchAnimationEnabled)
                val openObj = obj.optJSONObject("open")
                val closeObj = obj.optJSONObject("close")

                val openDur = openObj?.optInt("duration", base.durationMs)?.coerceIn(100, 1500) ?: base.durationMs
                val advTex = openObj?.optBoolean("advancedTexture", base.advancedTexture) ?: base.advancedTexture
                val advBlur = openObj?.optInt("advancedBlur", base.advancedBlur)?.coerceIn(0, 100) ?: base.advancedBlur
                val advScale = openObj?.optInt("advancedScale", base.advancedScale)?.coerceIn(0, 100) ?: base.advancedScale
                val advSmooth = openObj?.optInt("advancedSmoothing", base.advancedSmoothing)?.coerceIn(0, 100) ?: base.advancedSmoothing

                val openPos = CubicBezierCurve.fromJsonArray(openObj?.optJSONArray("position")) ?: base.openPositionCurve
                val openW = CubicBezierCurve.fromJsonArray(openObj?.optJSONArray("width")) ?: base.openWidthCurve
                val openH = CubicBezierCurve.fromJsonArray(openObj?.optJSONArray("height")) ?: base.openHeightCurve
                val openC = CubicBezierCurve.fromJsonArray(openObj?.optJSONArray("corner")) ?: base.openCornerCurve

                val closeDur = closeObj?.optInt("duration", base.closeDurationMs)?.coerceIn(100, 1500) ?: base.closeDurationMs
                val closePos = CubicBezierCurve.fromJsonArray(closeObj?.optJSONArray("position")) ?: base.closePositionCurve
                val closeW = CubicBezierCurve.fromJsonArray(closeObj?.optJSONArray("width")) ?: base.closeWidthCurve
                val closeH = CubicBezierCurve.fromJsonArray(closeObj?.optJSONArray("height")) ?: base.closeHeightCurve
                val closeC = CubicBezierCurve.fromJsonArray(closeObj?.optJSONArray("corner")) ?: base.closeCornerCurve

                base.copy(
                    version = version,
                    appLaunchAnimationEnabled = enabled,
                    useJsonBezierCurves = openObj != null || closeObj != null,
                    durationMs = openDur,
                    closeDurationMs = closeDur,
                    advancedTexture = advTex,
                    advancedBlur = advBlur,
                    advancedScale = advScale,
                    advancedSmoothing = advSmooth,
                    openPositionCurve = openPos,
                    openWidthCurve = openW,
                    openHeightCurve = openH,
                    openCornerCurve = openC,
                    closePositionCurve = closePos,
                    closeWidthCurve = closeW,
                    closeHeightCurve = closeH,
                    closeCornerCurve = closeC
                )
            } catch (_: Throwable) {
                null
            }
        }

        private fun smoothStep(x: Float): Float {
            val t = x.coerceIn(0f, 1f)
            return t * t * (3f - 2f * t)
        }
    }
}
