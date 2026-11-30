package com.example.ui.transition

import android.app.ActivityOptions
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Rect
import android.graphics.RectF
import android.os.Bundle
import android.view.View
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.example.data.system.InstalledApp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

enum class TransitionPhase {
    IDLE,
    OPENING,
    DISSOLVING,
    OPENED_EXTERNAL,
    CLOSING,
    SCRUBBING,
    SUPERSEDED
}

@Stable
class ActiveWindowTransition(
    val id: Long,
    val app: InstalledApp,
    val icon: ImageBitmap?,
    val androidIconBitmap: Bitmap?,
    val screenshot: ImageBitmap? = null,
    val androidScreenshotBitmap: Bitmap? = null,
    val surfaceColorArgb: Int,
    val accentColorArgb: Int,
    initialOriginRect: Rect?,
    initialConfig: AnimationConfig,
    initialProgress: Float = 0f
) {
    val progress = Animatable(initialProgress)
    val progressVelocity = mutableFloatStateOf(0f)
    val dissolveAlpha = Animatable(1f)

    var originRect by mutableStateOf(initialOriginRect)
    var config by mutableStateOf(initialConfig)
    var phase by mutableStateOf(TransitionPhase.OPENING)
    var isClosingParabolic by mutableStateOf(false)
    var closeSwipeBiasX by mutableFloatStateOf(0f)
    var isRenderedViaSystemOverlay by mutableStateOf(false)
    var hasLaunchedExternal by mutableStateOf(false)
    var job: Job? = null
}

@Stable
class AppTransitionController(
    private val scope: CoroutineScope,
    private val systemOverlayManager: SystemOverlayTransitionManager? = null
) {
    private var nextWindowId = 1L

    /**
     * Z-ordered list of concurrent flying / opening / closing app windows.
     * Supports true OriginOS-style parallel interruptible launches: tapping another icon
     * sends any active windows gliding home to their own icons while the newly tapped icon
     * opens smoothly on top simultaneously.
     */
    val activeWindows = mutableStateListOf<ActiveWindowTransition>()

    val activeWindow: ActiveWindowTransition?
        get() = activeWindows.lastOrNull()

    val phase: TransitionPhase
        get() = activeWindow?.phase ?: TransitionPhase.IDLE

    val originRect: Rect?
        get() = activeWindow?.originRect

    val isRenderedViaSystemOverlay: Boolean
        get() = activeWindow?.isRenderedViaSystemOverlay == true

    val progress: State<Float> = derivedStateOf {
        var maxP = 0f
        for (i in 0 until activeWindows.size) {
            val w = activeWindows[i]
            val p = when (w.phase) {
                TransitionPhase.OPENED_EXTERNAL -> 1f
                TransitionPhase.SUPERSEDED -> w.progress.value.coerceIn(0f, 1f) * w.dissolveAlpha.value.coerceIn(0f, 1f)
                else -> w.progress.value.coerceIn(0f, 1f)
            }
            if (p > maxP) maxP = p
        }
        maxP
    }

    val hiddenComponentKeys: Set<String>
        get() {
            if (activeWindows.isEmpty()) return emptySet()
            val hidden = LinkedHashSet<String>(activeWindows.size)
            for (i in 0 until activeWindows.size) {
                val w = activeWindows[i]
                if (w.phase == TransitionPhase.OPENING ||
                    w.phase == TransitionPhase.DISSOLVING ||
                    w.phase == TransitionPhase.CLOSING ||
                    w.phase == TransitionPhase.SCRUBBING
                ) {
                    hidden.add(w.app.componentKey)
                }
            }
            return hidden
        }

    val hiddenComponentKey: String?
        get() = hiddenComponentKeys.lastOrNull()

    private data class RegisteredIconBounds(val rect: Rect, val page: Int?)

    private val visibleIconRegistry = mutableStateMapOf<String, RegisteredIconBounds>()

    fun registerIconBounds(componentKey: String, bounds: Rect?, page: Int? = null) {
        if (bounds != null && bounds.width() > 0 && bounds.height() > 0) {
            visibleIconRegistry[componentKey] = RegisteredIconBounds(bounds, page)
        }
    }

    private fun resolveReturnBounds(componentKey: String, currentHomePage: Int?, fallback: Rect?): Rect? {
        val entry = visibleIconRegistry[componentKey] ?: return fallback
        val pageMatches = currentHomePage == null ||
            entry.page == null ||
            entry.page < 0 ||
            entry.page == currentHomePage
        return if (pageMatches) entry.rect else fallback
    }

    fun buildLaunchOptions(
        context: Context,
        rootView: View,
        sourceBounds: Rect?
    ): Bundle? {
        return try {
            ActivityOptions.makeCustomAnimation(context, 0, 0).toBundle()
        } catch (_: Throwable) {
            if (sourceBounds != null && sourceBounds.width() > 0 && sourceBounds.height() > 0) {
                try {
                    val location = IntArray(2)
                    rootView.getLocationOnScreen(location)
                    ActivityOptions.makeClipRevealAnimation(
                        rootView,
                        (sourceBounds.left - location[0]).coerceAtLeast(0),
                        (sourceBounds.top - location[1]).coerceAtLeast(0),
                        sourceBounds.width(),
                        sourceBounds.height()
                    ).toBundle()
                } catch (_: Throwable) {
                    null
                }
            } else {
                null
            }
        }
    }

    fun startOpen(
        app: InstalledApp,
        icon: ImageBitmap?,
        androidIconBitmap: Bitmap?,
        screenshot: ImageBitmap? = null,
        androidScreenshotBitmap: Bitmap? = null,
        surfaceColorArgb: Int,
        accentColorArgb: Int = surfaceColorArgb,
        sourceBounds: Rect?,
        config: AnimationConfig,
        onReadyToLaunchApp: () -> Boolean
    ) {
        if (!config.appLaunchAnimationEnabled) {
            resetToIdle()
            onReadyToLaunchApp()
            return
        }

        val resolvedBounds = sourceBounds ?: visibleIconRegistry[app.componentKey]?.rect

        // 1. Handle tapping the SAME app cleanly:
        //    - If currently OPENING, launch cleanly without closing.
        //    - If OPENED_EXTERNAL or DISSOLVING, reset and open normally (no fast-close).
        //    - If CLOSING or SCRUBBING, reclaim progress & velocity smoothly to reverse mid-air.
        var reclaimedStartProgress = 0f
        var reclaimedVelocity = 0f
        val snapshot = activeWindows.toList()
        for (existing in snapshot) {
            if (existing.app.componentKey == app.componentKey) {
                when (existing.phase) {
                    TransitionPhase.OPENING -> {
                        if (!existing.hasLaunchedExternal) {
                            existing.hasLaunchedExternal = true
                            onReadyToLaunchApp()
                        }
                        return
                    }
                    TransitionPhase.CLOSING,
                    TransitionPhase.SCRUBBING -> {
                        reclaimedStartProgress = existing.progress.value.coerceIn(0f, 1f)
                        reclaimedVelocity = existing.progressVelocity.floatValue
                        existing.job?.cancel()
                        activeWindows.remove(existing)
                    }
                    else -> {
                        existing.job?.cancel()
                        activeWindows.remove(existing)
                    }
                }
            } else if (existing.phase != TransitionPhase.CLOSING && existing.phase != TransitionPhase.SUPERSEDED) {
                closeInterruptedWindow(existing, config)
            }
        }

        // Keep at most 6 concurrent airborne windows so even frantic tapping stays silky 120fps
        while (activeWindows.size >= 6) {
            val oldestClosing = activeWindows.firstOrNull { it.phase == TransitionPhase.CLOSING }
                ?: activeWindows.firstOrNull()
                ?: break
            oldestClosing.job?.cancel()
            activeWindows.remove(oldestClosing)
        }

        // 2. Spawn the new window at the top of the Z-stack
        val newWindow = ActiveWindowTransition(
            id = nextWindowId++,
            app = app,
            icon = icon,
            androidIconBitmap = androidIconBitmap,
            screenshot = screenshot,
            androidScreenshotBitmap = androidScreenshotBitmap,
            surfaceColorArgb = surfaceColorArgb,
            accentColorArgb = accentColorArgb,
            initialOriginRect = resolvedBounds,
            initialConfig = config,
            initialProgress = reclaimedStartProgress
        )
        newWindow.phase = TransitionPhase.OPENING
        newWindow.isClosingParabolic = false
        newWindow.closeSwipeBiasX = 0f
        activeWindows.add(newWindow)

        fun triggerExternalLaunchOnce() {
            val stillTopOpening = activeWindows.lastOrNull() === newWindow &&
                newWindow.phase == TransitionPhase.OPENING
            if (!newWindow.hasLaunchedExternal && stillTopOpening) {
                newWindow.hasLaunchedExternal = true
                val ok = onReadyToLaunchApp()
                if (!ok) {
                    newWindow.job?.cancel()
                    activeWindows.remove(newWindow)
                }
            }
        }

        val overlayActive = config.useSystemOverlay &&
            systemOverlayManager?.startOpen(
                originRect = resolvedBounds,
                iconBitmap = androidIconBitmap,
                screenshotBitmap = androidScreenshotBitmap,
                surfaceColor = surfaceColorArgb,
                accentColor = accentColorArgb,
                config = config,
                onReadyToLaunchApp = { triggerExternalLaunchOnce() }
            ) == true
        newWindow.isRenderedViaSystemOverlay = overlayActive

        val animSpec = config.toOpenAnimationSpec()
        newWindow.job = scope.launch {
            newWindow.dissolveAlpha.snapTo(1f)
            if (reclaimedStartProgress <= 0.001f) {
                newWindow.progress.snapTo(0f)
                newWindow.progressVelocity.floatValue = 0f
            }

            if (overlayActive) {
                newWindow.progress.animateTo(
                    targetValue = 1f,
                    initialVelocity = reclaimedVelocity,
                    animationSpec = animSpec
                ) {
                    newWindow.progressVelocity.floatValue = velocity
                }
                newWindow.progressVelocity.floatValue = 0f
                if (newWindow.phase == TransitionPhase.OPENING) {
                    newWindow.phase = TransitionPhase.OPENED_EXTERNAL
                }
            } else {
                newWindow.progress.animateTo(
                    targetValue = 1f,
                    initialVelocity = reclaimedVelocity,
                    animationSpec = animSpec
                ) {
                    newWindow.progressVelocity.floatValue = velocity
                    if (!newWindow.hasLaunchedExternal && value >= 0.92f) {
                        triggerExternalLaunchOnce()
                    }
                }
                newWindow.progressVelocity.floatValue = 0f
                if (!newWindow.hasLaunchedExternal) {
                    triggerExternalLaunchOnce()
                }
                if (newWindow.phase == TransitionPhase.OPENING) {
                    newWindow.phase = TransitionPhase.DISSOLVING
                    newWindow.dissolveAlpha.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 180)
                    )
                    if (newWindow.phase == TransitionPhase.DISSOLVING) {
                        newWindow.phase = TransitionPhase.OPENED_EXTERNAL
                    }
                }
            }
        }
    }

    private fun closeInterruptedWindow(
        win: ActiveWindowTransition,
        config: AnimationConfig,
        currentHomePage: Int? = null
    ) {
        val wasOpenedExternal = win.phase == TransitionPhase.OPENED_EXTERNAL
        val wasDissolving = win.phase == TransitionPhase.DISSOLVING
        val returnSlot = resolveReturnBounds(win.app.componentKey, currentHomePage, win.originRect)
        win.job?.cancel()
        win.originRect = returnSlot
        win.config = config
        win.isClosingParabolic = true
        win.closeSwipeBiasX = 0f
        win.isRenderedViaSystemOverlay = false
        win.phase = TransitionPhase.CLOSING

        val animSpec = config.toCloseAnimationSpec()
        win.job = scope.launch {
            win.dissolveAlpha.snapTo(1f)
            if (wasOpenedExternal || (wasDissolving && win.progress.value < 0.05f) || win.progress.value < 0.04f) {
                win.progress.snapTo(1f)
            }
            try {
                win.progress.animateTo(
                    targetValue = 0f,
                    initialVelocity = win.progressVelocity.floatValue.coerceAtMost(0f),
                    animationSpec = animSpec
                ) {
                    win.progressVelocity.floatValue = velocity
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                win.progress.snapTo(0f)
            }
            win.progressVelocity.floatValue = 0f
            activeWindows.remove(win)
        }
    }

    fun startCloseIfReturning(
        config: AnimationConfig,
        swipeBiasX: Float? = null,
        currentHomePage: Int? = null
    ) {
        val topWin = activeWindows.lastOrNull {
            it.phase == TransitionPhase.OPENED_EXTERNAL ||
                it.phase == TransitionPhase.DISSOLVING ||
                it.phase == TransitionPhase.OPENING ||
                it.phase == TransitionPhase.SCRUBBING
        } ?: return

        val returnSlot = resolveReturnBounds(topWin.app.componentKey, currentHomePage, topWin.originRect)
        topWin.originRect = returnSlot
        topWin.config = config
        topWin.isClosingParabolic = true
        if (swipeBiasX != null) {
            topWin.closeSwipeBiasX = swipeBiasX.coerceIn(-1f, 1f)
        }
        topWin.phase = TransitionPhase.CLOSING

        val overlayActive = config.useSystemOverlay &&
            systemOverlayManager?.startClose(
                originRect = returnSlot,
                iconBitmap = topWin.androidIconBitmap,
                screenshotBitmap = topWin.androidScreenshotBitmap,
                surfaceColor = topWin.surfaceColorArgb,
                accentColor = topWin.accentColorArgb,
                config = config,
                swipeBiasX = topWin.closeSwipeBiasX
            ) == true
        topWin.isRenderedViaSystemOverlay = overlayActive

        val animSpec = config.toCloseAnimationSpec()
        topWin.job?.cancel()
        topWin.job = scope.launch {
            topWin.dissolveAlpha.snapTo(1f)
            if (topWin.progress.value < 0.05f) {
                topWin.progress.snapTo(1f)
            }
            topWin.progress.animateTo(targetValue = 0f, animationSpec = animSpec) {
                topWin.progressVelocity.floatValue = velocity
            }
            topWin.progressVelocity.floatValue = 0f
            if (overlayActive) {
                systemOverlayManager?.dismiss()
            }
            activeWindows.remove(topWin)
        }
    }

    fun startFastClose(
        win: ActiveWindowTransition,
        config: AnimationConfig,
        currentHomePage: Int? = null
    ) {
        val wasFullyOpened = (win.phase == TransitionPhase.OPENED_EXTERNAL || win.phase == TransitionPhase.DISSOLVING)
        val wasLaunchedBeforeClose = win.hasLaunchedExternal
        val returnSlot = resolveReturnBounds(win.app.componentKey, currentHomePage, win.originRect)
        win.originRect = returnSlot
        win.config = config
        win.hasLaunchedExternal = true
        win.isClosingParabolic = true
        win.closeSwipeBiasX = 0f
        win.phase = TransitionPhase.CLOSING

        val overlayActive = config.useSystemOverlay &&
            systemOverlayManager?.startClose(
                originRect = returnSlot,
                iconBitmap = win.androidIconBitmap,
                screenshotBitmap = win.androidScreenshotBitmap,
                surfaceColor = win.surfaceColorArgb,
                accentColor = win.accentColorArgb,
                config = config,
                swipeBiasX = 0f,
                fastClose = true
            ) == true
        win.isRenderedViaSystemOverlay = overlayActive

        val animSpec = config.toFastCloseAnimationSpec()
        win.job?.cancel()
        win.job = scope.launch {
            win.dissolveAlpha.snapTo(1f)
            if (wasFullyOpened || (win.progress.value < 0.04f && wasLaunchedBeforeClose)) {
                win.progress.snapTo(1f)
            }
            try {
                win.progress.animateTo(
                    targetValue = 0f,
                    initialVelocity = win.progressVelocity.floatValue.coerceAtMost(0f),
                    animationSpec = animSpec
                ) {
                    win.progressVelocity.floatValue = velocity
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                win.progress.snapTo(0f)
            }
            win.progressVelocity.floatValue = 0f
            if (overlayActive) {
                systemOverlayManager?.dismiss()
            }
            activeWindows.remove(win)
        }
    }

    fun updatePredictiveScrub(backProgress: Float, swipeBiasX: Float = 0f) {
        val topWin = activeWindows.lastOrNull {
            it.phase != TransitionPhase.CLOSING && it.phase != TransitionPhase.SUPERSEDED
        } ?: activeWindows.lastOrNull { it.phase != TransitionPhase.SUPERSEDED } ?: return
        topWin.job?.cancel()
        topWin.phase = TransitionPhase.SCRUBBING
        topWin.isClosingParabolic = true
        topWin.closeSwipeBiasX = swipeBiasX.coerceIn(-1f, 1f)
        topWin.isRenderedViaSystemOverlay = false
        val target = (1f - backProgress * 0.55f).coerceIn(0.32f, 1f)
        scope.launch {
            topWin.dissolveAlpha.snapTo(1f)
            topWin.progressVelocity.floatValue = 0f
            topWin.progress.snapTo(target)
        }
    }

    fun finishPredictiveScrub(
        config: AnimationConfig,
        velocity: Float = 0f,
        swipeBiasX: Float? = null,
        currentHomePage: Int? = null
    ) {
        val topWin = activeWindows.lastOrNull { it.phase == TransitionPhase.SCRUBBING }
            ?: activeWindows.lastOrNull()
            ?: return
        topWin.job?.cancel()
        topWin.config = config
        topWin.originRect = resolveReturnBounds(topWin.app.componentKey, currentHomePage, topWin.originRect)
        topWin.phase = TransitionPhase.CLOSING
        topWin.isClosingParabolic = true
        if (swipeBiasX != null) {
            topWin.closeSwipeBiasX = swipeBiasX.coerceIn(-1f, 1f)
        }
        val animSpec = config.toCloseAnimationSpec()
        topWin.job = scope.launch {
            topWin.dissolveAlpha.snapTo(1f)
            topWin.progress.animateTo(
                targetValue = 0f,
                initialVelocity = velocity,
                animationSpec = animSpec
            ) {
                topWin.progressVelocity.floatValue = this.velocity
            }
            topWin.progressVelocity.floatValue = 0f
            activeWindows.remove(topWin)
        }
    }

    fun cancelScrub(config: AnimationConfig) {
        val topWin = activeWindows.lastOrNull { it.phase == TransitionPhase.SCRUBBING } ?: return
        topWin.job?.cancel()
        topWin.config = config
        topWin.closeSwipeBiasX = 0f
        topWin.isClosingParabolic = false
        topWin.phase = TransitionPhase.OPENED_EXTERNAL
        scope.launch {
            topWin.progress.animateTo(targetValue = 1f, animationSpec = config.toOpenAnimationSpec()) {
                topWin.progressVelocity.floatValue = velocity
            }
            topWin.progressVelocity.floatValue = 0f
        }
    }

    fun resetToIdle() {
        for (win in activeWindows.toList()) {
            win.job?.cancel()
        }
        activeWindows.clear()
        systemOverlayManager?.dismiss()
    }
}

@Composable
fun AppTransitionOverlay(
    controller: AppTransitionController,
    modifier: Modifier = Modifier
) {
    val windows = controller.activeWindows
    if (windows.isEmpty()) return

    val hasAnyComposeWindow = windows.any {
        !it.isRenderedViaSystemOverlay &&
            it.phase != TransitionPhase.IDLE &&
            it.phase != TransitionPhase.OPENED_EXTERNAL
    }
    if (!hasAnyComposeWindow) return

    val density = LocalDensity.current
    val motionBlurShader = rememberMotionBlurShader()

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val fullW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val fullH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val fallbackSizePx = with(density) { 56.dp.toPx() }

        for (index in 0 until windows.size) {
            val win = windows[index]
            if (win.isRenderedViaSystemOverlay ||
                win.phase == TransitionPhase.IDLE ||
                win.phase == TransitionPhase.OPENED_EXTERNAL
            ) {
                continue
            }

            key(win.id) {
                val reusableStartRect = remember { RectF() }
                val reusableMorphedRect = remember { RectF() }
                val config = win.config
                val surfaceColor = remember(win.surfaceColorArgb) { Color(win.surfaceColorArgb) }
                val accentColor = remember(win.accentColorArgb) { Color(win.accentColorArgb) }

                val rect = win.originRect
                val startX = rect?.left?.toFloat() ?: ((fullW - fallbackSizePx) / 2f)
                val startY = rect?.top?.toFloat() ?: (fullH * 0.82f)
                val startW = rect?.width()?.toFloat()?.coerceAtLeast(24f) ?: fallbackSizePx
                val startH = rect?.height()?.toFloat()?.coerceAtLeast(24f) ?: fallbackSizePx
                reusableStartRect.set(startX, startY, startX + startW, startY + startH)

                val iconCx = reusableStartRect.centerX()
                val iconCy = reusableStartRect.centerY()
                val deltaCx = fullW * 0.5f - iconCx
                val deltaCy = fullH * 0.5f - iconCy
                val distCenter = hypot(deltaCx, deltaCy).coerceAtLeast(1f)

                val p = win.progress.value
                val vel = win.progressVelocity.floatValue
                val dAlpha = win.dissolveAlpha.value
                val isClosing = win.isClosingParabolic

                config.computeMorphedRect(
                    startRect = reusableStartRect,
                    screenW = fullW,
                    screenH = fullH,
                    progress = p,
                    isClosing = isClosing,
                    outRect = reusableMorphedRect,
                    swipeBiasX = win.closeSwipeBiasX
                )

                val currentW = reusableMorphedRect.width().roundToInt().coerceAtLeast(16)
                val currentH = reusableMorphedRect.height().roundToInt().coerceAtLeast(16)
                val minEdgeX = minOf(16f, currentW * 0.25f)
                val minEdgeY = minOf(16f, currentH * 0.25f)
                val currentX = reusableMorphedRect.left.coerceIn(-(currentW - minEdgeX), (fullW - minEdgeX).coerceAtLeast(0f))
                val currentY = reusableMorphedRect.top.coerceIn(-(currentH - minEdgeY), (fullH - minEdgeY).coerceAtLeast(0f))

                val pClamped = p.coerceIn(0f, 1f)
                val cornerPx = with(density) {
                    config.effectiveCornerDp(pClamped, isClosing).dp.toPx()
                }

                // Elastic squash & stretch along flight direction proportional to velocity impulse
                val speedNorm = (abs(vel) / 4.2f).coerceIn(0f, 1f)
                val stretchEnv = sin(pClamped * PI).toFloat() * (0.055f * speedNorm)
                val dirXWeight = abs(deltaCx) / distCenter
                val dirYWeight = abs(deltaCy) / distCenter
                val cardScaleX = 1f + stretchEnv * (dirXWeight - dirYWeight * 0.45f)
                val cardScaleY = 1f + stretchEnv * (dirYWeight - dirXWeight * 0.45f)

                // Directional motion blur vector aligned with window travel velocity
                val activeBlurStrength = config.effectiveMotionBlur(isClosing)
                val blurPxScalar = speedNorm * activeBlurStrength * 20f * dAlpha
                val blurDx = if (blurPxScalar > 1.2f) (deltaCx / distCenter) * blurPxScalar * (if (vel < 0f) -1f else 1f) else 0f
                val blurDy = if (blurPxScalar > 1.2f) (deltaCy / distCenter) * blurPxScalar * (if (vel < 0f) -1f else 1f) else 0f
                val motionRenderEffect = if (win.phase != TransitionPhase.DISSOLVING && blurPxScalar > 1.2f) {
                    MotionBlurHelper.buildComposeMotionBlur(
                        cachedShader = motionBlurShader,
                        blurDxPx = blurDx,
                        blurDyPx = blurDy
                    )
                } else {
                    null
                }

                val screenshot = win.screenshot
                val hasScreenshot = screenshot != null

                val surfaceAlpha = if (isClosing) {
                    (pClamped / 0.22f).coerceIn(0f, 1f)
                } else {
                    ((pClamped - 0.05f) / 0.30f).coerceIn(0f, 1f)
                }

                val iconAlpha = when {
                    win.phase == TransitionPhase.DISSOLVING -> 0f
                    hasScreenshot -> (1f - ((pClamped - 0.22f) / 0.36f)).coerceIn(0f, 1f)
                    isClosing -> (1f - ((pClamped - 0.14f) / 0.44f)).coerceIn(0f, 1f)
                    else -> (1f - ((pClamped - 0.24f) / 0.46f)).coerceIn(0f, 1f)
                }

                val screenshotAlpha = if (!hasScreenshot) {
                    0f
                } else if (win.phase == TransitionPhase.DISSOLVING) {
                    1f
                } else {
                    ((pClamped - 0.06f) / 0.46f).coerceIn(0f, 1f)
                }

                val iconLiftScale = if (config.stretchIconWithWindow) {
                    1f
                } else {
                    1f + 0.16f * sin(pClamped * PI).toFloat()
                }

                val adaptiveTintAlpha = (1f - pClamped * 0.85f).coerceIn(0.06f, 0.36f)
                val backdropBrush = remember(accentColor, surfaceColor) {
                    Brush.verticalGradient(listOf(accentColor, surfaceColor))
                }

                Box(
                    modifier = Modifier
                        .layout { measurable, _ ->
                            val placeable = measurable.measure(Constraints.fixed(currentW, currentH))
                            layout(placeable.width, placeable.height) {
                                placeable.place(0, 0)
                            }
                        }
                        .graphicsLayer {
                            translationX = currentX
                            translationY = currentY
                            scaleX = cardScaleX
                            scaleY = cardScaleY
                            alpha = dAlpha
                            shadowElevation = (18f * density.density * (1f - pClamped * 0.48f) * dAlpha).coerceAtLeast(0f)
                            shape = RoundedCornerShape(cornerPx)
                            clip = true
                            renderEffect = motionRenderEffect
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { alpha = surfaceAlpha }
                            .background(surfaceColor)
                    )

                    if (config.advancedTexture) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { alpha = surfaceAlpha * adaptiveTintAlpha }
                                .background(backdropBrush)
                        )
                    }

                    val uiChromeAlpha = ((pClamped - 0.26f) / 0.42f).coerceIn(0f, 1f) * surfaceAlpha
                    if (!hasScreenshot && config.advancedTexture && uiChromeAlpha > 0.02f && win.phase != TransitionPhase.DISSOLVING) {
                        val contentParallax = lerp(0.88f, 1f, pClamped)
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 20.dp, vertical = 28.dp)
                                .graphicsLayer {
                                    alpha = uiChromeAlpha * 0.85f
                                    scaleX = contentParallax
                                    scaleY = contentParallax
                                },
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 76.dp, height = 16.dp)
                                        .clip(CircleShape)
                                        .background(accentColor.copy(alpha = 0.26f))
                                )
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(accentColor.copy(alpha = 0.18f))
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(84.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(accentColor.copy(alpha = 0.22f), accentColor.copy(alpha = 0.08f))
                                        )
                                    )
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            repeat(2) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(if (it == 0) 0.82f else 0.64f)
                                        .height(14.dp)
                                        .clip(CircleShape)
                                        .background(Color.Gray.copy(alpha = 0.14f))
                                )
                            }
                        }
                    }

                    val icon = win.icon
                    if (icon != null && iconAlpha > 0.01f && win.phase != TransitionPhase.DISSOLVING) {
                        if (config.stretchIconWithWindow) {
                            Image(
                                bitmap = icon,
                                contentDescription = null,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        alpha = iconAlpha
                                        scaleX = iconLiftScale
                                        scaleY = iconLiftScale
                                    },
                                contentScale = ContentScale.FillBounds
                            )
                        } else {
                            val startMinDp = with(density) { minOf(startW, startH).toDp() }
                            val iconSizeDp = lerp(startMinDp.value, 76f, pClamped).dp
                            Image(
                                bitmap = icon,
                                contentDescription = null,
                                modifier = Modifier
                                    .size(iconSizeDp)
                                    .graphicsLayer {
                                        alpha = iconAlpha
                                        scaleX = iconLiftScale
                                        scaleY = iconLiftScale
                                    },
                                contentScale = ContentScale.Fit
                            )
                        }
                    }

                    if (screenshot != null && screenshotAlpha > 0.01f) {
                        Image(
                            bitmap = screenshot,
                            contentDescription = null,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { alpha = screenshotAlpha },
                            contentScale = ContentScale.FillBounds
                        )
                    }

                    if (pClamped < 0.96f) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .border(
                                    width = 1.2.dp,
                                    brush = Brush.verticalGradient(
                                        listOf(
                                            Color.White.copy(alpha = 0.45f * surfaceAlpha * (1f - pClamped * 0.65f)),
                                            Color.White.copy(alpha = 0.14f * surfaceAlpha * (1f - pClamped * 0.7f))
                                        )
                                    ),
                                    shape = RoundedCornerShape(cornerPx)
                                )
                        )
                    }
                }
            }
        }
    }
}
