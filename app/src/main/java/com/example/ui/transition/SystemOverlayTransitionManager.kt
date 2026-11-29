package com.example.ui.transition

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.os.Build
import android.provider.Settings
import android.view.Choreographer
import android.view.View
import android.view.WindowManager
import androidx.core.graphics.ColorUtils
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sqrt

/**
 * Hardware-accelerated SYSTEM_ALERT_WINDOW overlay supporting full AnimationConfig
 * (Width/Height/X/Y target bounds, Spring & Interpolator curves, icon stretch, corners,
 * adaptive icon accent glow, and real directional velocity motion blur).
 */
class SystemOverlayTransitionManager(context: Context) {
    private val appContext = context.applicationContext
    private val windowManager = appContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager

    private var overlayView: OverlayMorphView? = null
    private var isAttached = false

    fun canDrawOverlays(): Boolean = Settings.canDrawOverlays(appContext)

    fun startOpen(
        originRect: Rect?,
        iconBitmap: Bitmap?,
        screenshotBitmap: Bitmap? = null,
        surfaceColor: Int,
        accentColor: Int = surfaceColor,
        config: AnimationConfig,
        onReadyToLaunchApp: () -> Unit
    ): Boolean {
        if (!canDrawOverlays()) return false
        ensureAttached()
        overlayView?.startOpen(
            originRect = originRect,
            iconBitmap = iconBitmap,
            screenshotBitmap = screenshotBitmap,
            surfaceColor = surfaceColor,
            accentColor = accentColor,
            config = config,
            onReadyToLaunch = onReadyToLaunchApp
        )
        return true
    }

    fun startClose(
        originRect: Rect?,
        iconBitmap: Bitmap?,
        screenshotBitmap: Bitmap? = null,
        surfaceColor: Int,
        accentColor: Int = surfaceColor,
        config: AnimationConfig,
        swipeBiasX: Float = 0f,
        fastClose: Boolean = false
    ): Boolean {
        if (!canDrawOverlays()) return false
        ensureAttached()
        overlayView?.startClose(
            originRect = originRect,
            iconBitmap = iconBitmap,
            screenshotBitmap = screenshotBitmap,
            surfaceColor = surfaceColor,
            accentColor = accentColor,
            config = config,
            swipeBiasX = swipeBiasX,
            fastClose = fastClose
        )
        return true
    }

    fun dismiss() {
        val view = overlayView ?: return
        view.stop()
        if (isAttached) {
            try {
                windowManager.removeViewImmediate(view)
            } catch (_: Throwable) {
                try {
                    windowManager.removeView(view)
                } catch (_: Throwable) {
                }
            }
            isAttached = false
        }
    }

    private fun ensureAttached() {
        if (isAttached && overlayView != null) return
        val view = overlayView ?: OverlayMorphView(appContext) {
            dismiss()
        }.also { overlayView = it }

        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        try {
            windowManager.addView(view, params)
            isAttached = true
        } catch (_: Throwable) {
            isAttached = false
        }
    }
}

private class OverlayMorphView(
    context: Context,
    private val onFinished: () -> Unit
) : View(context), Choreographer.FrameCallback {

    private enum class Mode { IDLE, OPENING, DISSOLVING_OPEN, CLOSING }

    private val density = context.resources.displayMetrics.density
    private val runtimeShader = MotionBlurHelper.createDirectionalRuntimeShaderOrNull()

    private val surfacePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val trailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1f.dpToPx()
    }
    private val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val screenshotPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    // Pre-allocated geometry so onDraw creates zero objects
    private val startRectF = RectF()
    private val morphRect = RectF()
    private val trailRect = RectF()
    private val iconDestRect = RectF()
    private val clipPath = Path()

    private var originRect: Rect? = null
    private var iconBitmap: Bitmap? = null
    private var screenshotBitmap: Bitmap? = null
    private var surfaceColor: Int = Color.rgb(246, 246, 243)
    private var accentColor: Int = Color.rgb(246, 246, 243)
    private var config: AnimationConfig = AnimationConfig.DEFAULT

    private var mode = Mode.IDLE
    private var position = 0f
    private var velocity = 0f
    private var target = 0f
    private var elapsedSec = 0f
    private var dissolveElapsed = 0f
    private var launchTriggered = false
    private var isFastClosing = false
    private var swipeBiasX = 0f
    private var onReadyToLaunch: (() -> Unit)? = null
    private var lastFrameNanos = 0L

    private fun Float.dpToPx(): Float = this * density

    fun startOpen(
        originRect: Rect?,
        iconBitmap: Bitmap?,
        screenshotBitmap: Bitmap?,
        surfaceColor: Int,
        accentColor: Int,
        config: AnimationConfig,
        onReadyToLaunch: () -> Unit
    ) {
        this.originRect = originRect
        this.iconBitmap = iconBitmap
        this.screenshotBitmap = screenshotBitmap
        this.surfaceColor = surfaceColor
        this.accentColor = accentColor
        this.config = config
        this.swipeBiasX = 0f
        this.onReadyToLaunch = onReadyToLaunch
        this.launchTriggered = false
        this.isFastClosing = false
        this.dissolveElapsed = 0f
        this.elapsedSec = 0f

        if (mode == Mode.IDLE || mode == Mode.DISSOLVING_OPEN) {
            position = 0f
            velocity = 0f
        }
        mode = Mode.OPENING
        target = 1f
        lastFrameNanos = 0L

        Choreographer.getInstance().removeFrameCallback(this)
        Choreographer.getInstance().postFrameCallback(this)
        invalidate()
    }

    fun startClose(
        originRect: Rect?,
        iconBitmap: Bitmap?,
        screenshotBitmap: Bitmap?,
        surfaceColor: Int,
        accentColor: Int,
        config: AnimationConfig,
        swipeBiasX: Float = 0f,
        fastClose: Boolean = false
    ) {
        this.originRect = originRect
        this.iconBitmap = iconBitmap
        this.screenshotBitmap = screenshotBitmap
        this.surfaceColor = surfaceColor
        this.accentColor = accentColor
        this.config = config
        this.swipeBiasX = swipeBiasX.coerceIn(-1f, 1f)
        this.onReadyToLaunch = null
        this.launchTriggered = true
        this.isFastClosing = fastClose
        this.dissolveElapsed = 0f
        this.elapsedSec = 0f

        if (mode == Mode.IDLE || mode == Mode.DISSOLVING_OPEN) {
            position = 1f
            velocity = 0f
        }
        mode = Mode.CLOSING
        target = 0f
        lastFrameNanos = 0L

        Choreographer.getInstance().removeFrameCallback(this)
        Choreographer.getInstance().postFrameCallback(this)
        invalidate()
    }

    fun stop() {
        mode = Mode.IDLE
        isFastClosing = false
        onReadyToLaunch = null
        clearRenderEffectCompat()
        Choreographer.getInstance().removeFrameCallback(this)
    }

    private fun clearRenderEffectCompat() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                setRenderEffect(null)
            } catch (_: Throwable) {
            }
        }
    }

    override fun doFrame(frameTimeNanos: Long) {
        if (mode == Mode.IDLE) return
        val dt = if (lastFrameNanos == 0L) {
            1f / 60f
        } else {
            ((frameTimeNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0.001f, 0.032f)
        }
        lastFrameNanos = frameTimeNanos

        if (mode == Mode.DISSOLVING_OPEN) {
            clearRenderEffectCompat()
            dissolveElapsed += dt
            if (dissolveElapsed >= 0.16f) {
                mode = Mode.IDLE
                invalidate()
                onFinished()
                return
            }
            invalidate()
            Choreographer.getInstance().postFrameCallback(this)
            return
        }

        val isClosingMode = (mode == Mode.CLOSING)
        val activeCurve = if (isClosingMode) config.closeCurve else config.curve
        val baseStiffness = if (isClosingMode) config.closeStiffness else config.stiffness
        val baseDamping = if (isClosingMode) config.closeDampingRatio else config.dampingRatio
        val baseDuration = if (isClosingMode) config.closeDurationMs else config.durationMs
        val activeStiffness = if (isClosingMode && isFastClosing) maxOf(baseStiffness, 1450f) else baseStiffness
        val activeDamping = if (isClosingMode && isFastClosing) 0.76f else baseDamping
        val activeDuration = if (isClosingMode && isFastClosing) (baseDuration * 0.45f).toInt().coerceIn(140, 220) else baseDuration

        val settled: Boolean
        if (activeCurve == AnimationCurve.SPRING) {
            val displacement = position - target
            val dampingCoeff = 2f * activeDamping * sqrt(activeStiffness)
            val acceleration = -activeStiffness * displacement - dampingCoeff * velocity
            velocity += acceleration * dt
            position += velocity * dt
            settled = abs(position - target) < 0.004f && abs(velocity) < 0.03f
        } else {
            val prevPos = position
            elapsedSec += dt
            val durationSec = (activeDuration / 1000f).coerceAtLeast(0.15f)
            val linearT = (elapsedSec / durationSec).coerceIn(0f, 1f)
            val curved = config.interpolateProgress(linearT, isClosing = isClosingMode)
            position = if (mode == Mode.OPENING) curved else (1f - curved)
            velocity = (position - prevPos) / dt
            settled = linearT >= 1f
        }

        updateViewMotionBlur()

        if (mode == Mode.OPENING && !launchTriggered && position >= 0.84f) {
            launchTriggered = true
            onReadyToLaunch?.invoke()
            onReadyToLaunch = null
        }

        if (settled) {
            position = target
            velocity = 0f
            clearRenderEffectCompat()
            if (mode == Mode.OPENING) {
                if (!launchTriggered) {
                    launchTriggered = true
                    onReadyToLaunch?.invoke()
                    onReadyToLaunch = null
                }
                mode = Mode.DISSOLVING_OPEN
                dissolveElapsed = 0f
                invalidate()
                Choreographer.getInstance().postFrameCallback(this)
                return
            } else {
                mode = Mode.IDLE
                invalidate()
                onFinished()
                return
            }
        }

        invalidate()
        Choreographer.getInstance().postFrameCallback(this)
    }

    private fun updateViewMotionBlur() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val isClosingMode = (mode == Mode.CLOSING)
        val blurScale = config.effectiveMotionBlur(isClosingMode)
        val speedNorm = (abs(velocity) / 4.2f).coerceIn(0f, 1f)
        val streakPx = speedNorm * blurScale * 20f
        if (streakPx < 1.25f) {
            clearRenderEffectCompat()
            return
        }
        val fullW = width.toFloat().coerceAtLeast(1f)
        val fullH = height.toFloat().coerceAtLeast(1f)
        val rect = originRect
        val fallbackSize = 56f * density
        val iconCx = rect?.exactCenterX() ?: (fullW * 0.5f)
        val iconCy = rect?.exactCenterY() ?: (fullH * 0.82f + fallbackSize * 0.5f)
        val dCx = fullW * 0.5f - iconCx
        val dCy = fullH * 0.5f - iconCy
        val dist = hypot(dCx, dCy).coerceAtLeast(1f)
        val sign = if (velocity < 0f) -1f else 1f
        val fx = (dCx / dist) * streakPx * sign
        val fy = (dCy / dist) * streakPx * sign
        val effect = MotionBlurHelper.buildNativeMotionBlurEffect(runtimeShader, fx, fy)
        try {
            setRenderEffect(effect)
        } catch (_: Throwable) {
        }
    }

    override fun onDraw(canvas: Canvas) {
        if (mode == Mode.IDLE) return
        val fullW = width.toFloat().coerceAtLeast(1f)
        val fullH = height.toFloat().coerceAtLeast(1f)
        val p = position

        val fallbackSize = 56f * density
        val rect = originRect
        val startX = rect?.left?.toFloat() ?: ((fullW - fallbackSize) / 2f)
        val startY = rect?.top?.toFloat() ?: (fullH * 0.82f)
        val startW = rect?.width()?.toFloat()?.coerceAtLeast(24f) ?: fallbackSize
        val startH = rect?.height()?.toFloat()?.coerceAtLeast(24f) ?: fallbackSize

        startRectF.set(startX, startY, startX + startW, startY + startH)
        val isClosing = (mode == Mode.CLOSING)
        config.computeMorphedRect(
            startRect = startRectF,
            screenW = fullW,
            screenH = fullH,
            progress = p,
            isClosing = isClosing,
            outRect = morphRect,
            swipeBiasX = swipeBiasX
        )

        val currentW = morphRect.width().coerceAtLeast(16f)
        val currentH = morphRect.height().coerceAtLeast(16f)
        val minEdgeX = minOf(16f, currentW * 0.25f)
        val minEdgeY = minOf(16f, currentH * 0.25f)
        val currentX = morphRect.left.coerceIn(-(currentW - minEdgeX), (fullW - minEdgeX).coerceAtLeast(0f))
        val currentY = morphRect.top.coerceIn(-(currentH - minEdgeY), (fullH - minEdgeY).coerceAtLeast(0f))
        morphRect.set(currentX, currentY, currentX + currentW, currentY + currentH)

        val pClamped = p.coerceIn(0f, 1f)
        val cornerPx = config.effectiveCornerDp(pClamped, isClosing) * density

        val cardAlpha = when (mode) {
            Mode.OPENING -> (pClamped / 0.14f).coerceIn(0f, 1f)
            Mode.DISSOLVING_OPEN -> {
                if (dissolveElapsed < 0.06f) 1f
                else (1f - ((dissolveElapsed - 0.06f) / 0.10f)).coerceIn(0f, 1f)
            }
            Mode.CLOSING -> (pClamped / 0.18f).coerceIn(0f, 1f)
            Mode.IDLE -> 0f
        }

        // Pre-API 31 motion trail echo when moving at high velocity
        val activeBlurStrength = config.effectiveMotionBlur(isClosing)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S &&
            mode != Mode.DISSOLVING_OPEN &&
            activeBlurStrength > 0.15f
        ) {
            val speedNorm = (abs(velocity) / 4.2f).coerceIn(0f, 1f)
            if (speedNorm > 0.12f) {
                val echoAlpha = (cardAlpha * 0.24f * speedNorm * activeBlurStrength).coerceIn(0f, 0.32f)
                val shiftY = (if (velocity >= 0f) 10f else -10f) * density * speedNorm
                trailRect.set(
                    morphRect.left,
                    morphRect.top + shiftY,
                    morphRect.right,
                    morphRect.bottom + shiftY
                )
                trailPaint.color = ColorUtils.setAlphaComponent(accentColor, (echoAlpha * 255f).toInt())
                canvas.drawRoundRect(trailRect, cornerPx, cornerPx, trailPaint)
            }
        }

        if (cardAlpha > 0.01f) {
            val adaptiveTint = ((1f - pClamped * 0.85f).coerceIn(0.06f, 0.36f))
            val blendedColor = ColorUtils.blendARGB(surfaceColor, accentColor, adaptiveTint)
            surfacePaint.color = ColorUtils.setAlphaComponent(blendedColor, (cardAlpha * 255f).toInt().coerceIn(0, 255))
            canvas.drawRoundRect(morphRect, cornerPx, cornerPx, surfacePaint)

            if (pClamped < 0.96f) {
                borderPaint.color = Color.argb((cardAlpha * 0.28f * (1f - pClamped * 0.7f) * 255f).toInt().coerceIn(0, 255), 255, 255, 255)
                canvas.drawRoundRect(morphRect, cornerPx, cornerPx, borderPaint)
            }
        }

        val bmp = iconBitmap
        val ssBmp = screenshotBitmap?.takeIf { !it.isRecycled }
        val hasScreenshot = ssBmp != null

        val iconAlpha = when (mode) {
            Mode.OPENING -> {
                if (hasScreenshot) (1f - ((pClamped - 0.22f) / 0.36f)).coerceIn(0f, 1f)
                else (1f - ((pClamped - 0.24f) / 0.46f)).coerceIn(0f, 1f)
            }
            Mode.DISSOLVING_OPEN -> 0f
            Mode.CLOSING -> {
                if (hasScreenshot) (1f - ((pClamped - 0.22f) / 0.36f)).coerceIn(0f, 1f)
                else (1f - ((pClamped - 0.16f) / 0.48f)).coerceIn(0f, 1f)
            }
            Mode.IDLE -> 0f
        }

        val screenshotAlpha = if (!hasScreenshot) {
            0f
        } else {
            when (mode) {
                Mode.OPENING -> ((pClamped - 0.06f) / 0.46f).coerceIn(0f, 1f)
                Mode.DISSOLVING_OPEN -> cardAlpha
                Mode.CLOSING -> ((pClamped - 0.06f) / 0.46f).coerceIn(0f, 1f)
                Mode.IDLE -> 0f
            }
        }

        val needClip = (bmp != null && !bmp.isRecycled && iconAlpha > 0.01f) ||
            (ssBmp != null && screenshotAlpha > 0.01f)
        if (needClip) {
            val saveCount = canvas.save()
            clipPath.rewind()
            clipPath.addRoundRect(morphRect, cornerPx, cornerPx, Path.Direction.CW)
            canvas.clipPath(clipPath)

            if (bmp != null && !bmp.isRecycled && iconAlpha > 0.01f) {
                iconPaint.alpha = (iconAlpha * 255f).toInt().coerceIn(0, 255)
                if (config.stretchIconWithWindow) {
                    iconDestRect.set(morphRect)
                } else {
                    val baseIconSize = minOf(startW, startH)
                    val iconDrawSize = lerp(baseIconSize, 76f * density, pClamped)
                    val cx = morphRect.centerX()
                    val cy = morphRect.centerY()
                    iconDestRect.set(
                        cx - iconDrawSize / 2f,
                        cy - iconDrawSize / 2f,
                        cx + iconDrawSize / 2f,
                        cy + iconDrawSize / 2f
                    )
                }
                canvas.drawBitmap(bmp, null, iconDestRect, iconPaint)
            }

            if (ssBmp != null && screenshotAlpha > 0.01f) {
                screenshotPaint.alpha = (screenshotAlpha * 255f).toInt().coerceIn(0, 255)
                canvas.drawBitmap(ssBmp, null, morphRect, screenshotPaint)
            }

            canvas.restoreToCount(saveCount)
        }
    }

    private fun lerp(start: Float, end: Float, fraction: Float): Float {
        return start + (end - start) * fraction
    }
}
