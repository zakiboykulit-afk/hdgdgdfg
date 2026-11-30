package com.example.ui.components

import android.graphics.RectF
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.BurstMode
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Loop
import androidx.compose.material.icons.outlined.Mail
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.SlowMotionVideo
import androidx.compose.material.icons.outlined.SwipeUp
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.example.ui.transition.AnimationConfig
import com.example.ui.transition.MotionBlurHelper
import com.example.ui.transition.rememberMotionBlurShader
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

internal data class DemoAppSlotSpec(
    val title: String,
    val accentColor: Color,
    val icon: ImageVector
)

private val DEMO_APP_SLOTS = listOf(
    DemoAppSlotSpec("Notes", Color(0xFFF59E0B), Icons.Outlined.Description),
    DemoAppSlotSpec("Photos", Color(0xFFEC4899), Icons.Outlined.PhotoLibrary),
    DemoAppSlotSpec("Camera", Color(0xFF475569), Icons.Outlined.CameraAlt),
    DemoAppSlotSpec("Calc", Color(0xFFEA580C), Icons.Outlined.Calculate),
    DemoAppSlotSpec("Music", Color(0xFFE11D48), Icons.Outlined.MusicNote),
    DemoAppSlotSpec("Calendar", Color(0xFF2563EB), Icons.Outlined.CalendarToday),
    DemoAppSlotSpec("Clock", Color(0xFF0F766E), Icons.Outlined.Alarm),
    DemoAppSlotSpec("Weather", Color(0xFF0284C7), Icons.Outlined.WbSunny),
    DemoAppSlotSpec("Maps", Color(0xFF16A34A), Icons.Outlined.Map),
    DemoAppSlotSpec("Mail", Color(0xFF4F46E5), Icons.Outlined.Mail),
    DemoAppSlotSpec("Files", Color(0xFFD97706), Icons.Outlined.Folder),
    DemoAppSlotSpec("Store", Color(0xFF9333EA), Icons.Outlined.ShoppingBag),
    DemoAppSlotSpec("Phone", Color(0xFF15803D), Icons.Outlined.Call),
    DemoAppSlotSpec("Messages", Color(0xFF0EA5E9), Icons.Outlined.ChatBubbleOutline),
    DemoAppSlotSpec("Browser", Color(0xFF6366F1), Icons.Outlined.Public),
    DemoAppSlotSpec("Gallery", Color(0xFFDB2777), Icons.Outlined.BurstMode)
)

internal fun demoSlotSpec(slot: Int): DemoAppSlotSpec {
    return DEMO_APP_SLOTS[slot.coerceIn(0, DEMO_APP_SLOTS.lastIndex)]
}

@Stable
internal class DemoFlyingWindow(
    val id: Long,
    val slot: Int,
    initialProgress: Float = 0f
) {
    val progress = Animatable(initialProgress)
    val alpha = Animatable(1f)
    val velocity = mutableFloatStateOf(0f)
    var isClosing by mutableStateOf(false)
    var isSuperseded by mutableStateOf(false)
    var swipeBiasX by mutableFloatStateOf(0f)
    var job: Job? = null
}

@Stable
internal class DemoParallelController(
    private val scope: CoroutineScope
) {
    private var nextId = 1L
    val windows = mutableStateListOf<DemoFlyingWindow>()

    val hiddenSlots: Set<Int>
        get() = windows.filter { !it.isSuperseded }.mapTo(HashSet()) { it.slot }

    val topWindow: DemoFlyingWindow?
        get() = windows.lastOrNull { !it.isSuperseded } ?: windows.lastOrNull()

    val maxProgress: Float
        get() = windows.maxOfOrNull { w ->
            val p = w.progress.value.coerceIn(0f, 1f)
            if (w.isSuperseded) p * w.alpha.value.coerceIn(0f, 1f) else p
        } ?: 0f

    fun openSlot(
        slot: Int,
        openSpec: AnimationSpec<Float>,
        closeSpec: AnimationSpec<Float>
    ) {
        var initialP = 0f
        var initialVel = 0f
        for (existing in windows.toList()) {
            if (existing.slot == slot) {
                if (!existing.isClosing && !existing.isSuperseded) {
                    return
                }
                initialP = existing.progress.value.coerceIn(0f, 1f)
                initialVel = existing.velocity.floatValue
                existing.job?.cancel()
                windows.remove(existing)
            } else if (!existing.isClosing && !existing.isSuperseded) {
                closeInterruptedSlot(existing, closeSpec)
            }
        }

        while (windows.size >= 6) {
            val oldest = windows.firstOrNull { it.isSuperseded || it.isClosing } ?: windows.firstOrNull() ?: break
            oldest.job?.cancel()
            windows.remove(oldest)
        }

        val win = DemoFlyingWindow(id = nextId++, slot = slot, initialProgress = initialP)
        win.isClosing = false
        win.isSuperseded = false
        win.swipeBiasX = 0f
        windows.add(win)

        win.job = scope.launch {
            win.alpha.snapTo(1f)
            win.progress.animateTo(
                targetValue = 1f,
                initialVelocity = initialVel,
                animationSpec = openSpec
            ) {
                win.velocity.floatValue = this.velocity
            }
            win.velocity.floatValue = 0f
        }
    }

    private fun closeInterruptedSlot(
        win: DemoFlyingWindow,
        closeSpec: AnimationSpec<Float>
    ) {
        win.job?.cancel()
        win.isClosing = true
        win.isSuperseded = false
        win.swipeBiasX = 0f
        win.job = scope.launch {
            win.alpha.snapTo(1f)
            if (win.progress.value < 0.04f) {
                win.progress.snapTo(1f)
            }
            win.progress.animateTo(
                targetValue = 0f,
                initialVelocity = win.velocity.floatValue.coerceAtMost(0f),
                animationSpec = closeSpec
            ) {
                win.velocity.floatValue = this.velocity
            }
            win.velocity.floatValue = 0f
            windows.remove(win)
        }
    }

    fun closeTop(
        biasX: Float,
        closeSpec: AnimationSpec<Float>,
        spawnFallbackSlot: Int? = null
    ) {
        val targetWin = windows.lastOrNull { !it.isClosing && !it.isSuperseded }
        if (targetWin == null && spawnFallbackSlot != null) {
            val spawned = DemoFlyingWindow(id = nextId++, slot = spawnFallbackSlot, initialProgress = 1f)
            spawned.isClosing = true
            spawned.swipeBiasX = biasX.coerceIn(-1f, 1f)
            windows.add(spawned)
            spawned.job = scope.launch {
                spawned.progress.animateTo(0f, animationSpec = closeSpec) {
                    spawned.velocity.floatValue = this.velocity
                }
                spawned.velocity.floatValue = 0f
                windows.remove(spawned)
            }
            return
        }
        val win = targetWin ?: return
        win.job?.cancel()
        win.isClosing = true
        win.swipeBiasX = biasX.coerceIn(-1f, 1f)
        win.job = scope.launch {
            if (win.progress.value < 0.04f) {
                win.progress.snapTo(1f)
            }
            win.progress.animateTo(0f, animationSpec = closeSpec) {
                win.velocity.floatValue = this.velocity
            }
            win.velocity.floatValue = 0f
            windows.remove(win)
        }
    }

    fun fastCloseSlot(win: DemoFlyingWindow) {
        win.job?.cancel()
        win.isClosing = true
        win.isSuperseded = false
        win.swipeBiasX = 0f
        val fastSpec = tween<Float>(durationMillis = 180, easing = FastOutSlowInEasing)
        win.job = scope.launch {
            win.alpha.snapTo(1f)
            if (win.progress.value < 0.04f) {
                win.progress.snapTo(1f)
            }
            win.progress.animateTo(0f, animationSpec = fastSpec) {
                win.velocity.floatValue = this.velocity
            }
            win.velocity.floatValue = 0f
            windows.remove(win)
        }
    }

    fun scrubTop(backFraction: Float, biasX: Float, fallbackSlot: Int) {
        val win = windows.lastOrNull { !it.isClosing && !it.isSuperseded }
            ?: windows.lastOrNull { !it.isSuperseded }
            ?: run {
                DemoFlyingWindow(id = nextId++, slot = fallbackSlot, initialProgress = 1f).also {
                    windows.add(it)
                }
            }
        win.job?.cancel()
        win.isClosing = true
        win.isSuperseded = false
        win.swipeBiasX = biasX.coerceIn(-1f, 1f)
        val target = (1f - backFraction * 0.56f).coerceIn(0.32f, 1f)
        scope.launch {
            win.alpha.snapTo(1f)
            win.velocity.floatValue = 0f
            win.progress.snapTo(target)
        }
    }

    fun cancelTopScrub(openSpec: AnimationSpec<Float>) {
        val win = windows.lastOrNull { !it.isSuperseded } ?: return
        win.job?.cancel()
        win.isClosing = false
        win.isSuperseded = false
        win.swipeBiasX = 0f
        win.job = scope.launch {
            win.alpha.snapTo(1f)
            win.progress.animateTo(1f, animationSpec = openSpec) {
                win.velocity.floatValue = this.velocity
            }
            win.velocity.floatValue = 0f
        }
    }

    fun snapManual(slot: Int, targetProgress: Float, isClosing: Boolean, biasX: Float) {
        for (w in windows.toList()) {
            w.job?.cancel()
        }
        windows.clear()
        if (targetProgress > 0.005f) {
            val w = DemoFlyingWindow(id = nextId++, slot = slot, initialProgress = targetProgress)
            w.isClosing = isClosing
            w.swipeBiasX = biasX.coerceIn(-1f, 1f)
            windows.add(w)
        }
    }

    fun runParallelCascade(
        slots: List<Int>,
        openSpec: AnimationSpec<Float>,
        closeSpec: AnimationSpec<Float>,
        onSlotFocused: (Int) -> Unit,
        slowMo: Boolean = false
    ) {
        scope.launch {
            val scale = if (slowMo) 1.75f else 1.0f
            val cascadeOpenSpec: AnimationSpec<Float> = tween(
                durationMillis = (680 * scale).roundToInt(),
                easing = FastOutSlowInEasing
            )
            val cascadeCloseSpec: AnimationSpec<Float> = tween(
                durationMillis = (760 * scale).roundToInt(),
                easing = FastOutSlowInEasing
            )
            val tapDelayMs = (280L * scale).toLong()
            val finalHoldMs = (480L * scale).toLong()

            slots.forEachIndexed { idx, s ->
                onSlotFocused(s)
                openSlot(s, cascadeOpenSpec, cascadeCloseSpec)
                delay(if (idx == slots.lastIndex) finalHoldMs else tapDelayMs)
            }
            closeTop(0f, cascadeCloseSpec)
        }
    }
}

@Composable
internal fun PortraitAnimationPreviewCard(
    config: AnimationConfig,
    parallelController: DemoParallelController,
    isPreviewOpened: Boolean,
    isClosingMotion: Boolean,
    trackedSwipeBiasX: Float,
    isNavGestureActive: Boolean,
    selectedOriginSlot: Int,
    autoLoop: Boolean,
    slowMoPreview: Boolean,
    onSelectOriginSlot: (Int) -> Unit,
    onTestOpen: () -> Unit,
    onTestClose: () -> Unit,
    onRunCascade: () -> Unit,
    onToggleAutoLoop: () -> Unit,
    onToggleSlowMo: () -> Unit,
    onScrubProgress: (Float) -> Unit,
    onNavBarScrub: (backFraction: Float, swipeBiasX: Float) -> Unit,
    onNavBarRelease: (swipeBiasX: Float, upwardFling: Boolean) -> Unit,
    onQuickSwipeDirection: (Float) -> Unit,
    onOpenFullscreenDemo: () -> Unit
) {
    val density = LocalDensity.current
    val motionBlurShader = rememberMotionBlurShader()
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.tertiary
    val surfaceColor = MaterialTheme.colorScheme.surface
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val outlineColor = MaterialTheme.colorScheme.outline

    val activeTop = parallelController.topWindow
    val displayProgress = activeTop?.progress?.value ?: 0f
    val displayClosing = activeTop?.isClosing ?: isClosingMotion
    val hiddenSlots = parallelController.hiddenSlots
    val maxEnvProgress = parallelController.maxProgress

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Portrait Smartphone Mockup (9:18.5 aspect ratio) with Parallel Multi-Window Morphing
                Box(
                    modifier = Modifier
                        .width(142.dp)
                        .aspectRatio(9f / 18.5f)
                        .clip(RoundedCornerShape(24.dp))
                        .background(surfaceColor)
                        .border(2.dp, outlineColor.copy(alpha = 0.45f), RoundedCornerShape(24.dp))
                        .testTag("anim_lab_preview_stage")
                ) {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val stageW = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
                        val stageH = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

                        val iconSizeDp = 16.dp
                        val iconSizePx = with(density) { iconSizeDp.toPx() }
                        val padH = with(density) { 10.dp.toPx() }
                        val padTop = with(density) { 18.dp.toPx() }
                        val padBottom = with(density) { 26.dp.toPx() }
                        val innerW = (stageW - padH * 2f).coerceAtLeast(iconSizePx * 4f)
                        val colStep = (innerW - iconSizePx) / 3f
                        val gridRowStep = with(density) { 26.dp.toPx() }

                        fun slotCenter(slot: Int): Offset {
                            return if (slot < 12) {
                                val r = slot / 4
                                val c = slot % 4
                                Offset(padH + c * colStep + iconSizePx / 2f, padTop + r * gridRowStep + iconSizePx / 2f)
                            } else {
                                val c = (slot - 12).coerceIn(0, 3)
                                val dockInnerPad = with(density) { 6.dp.toPx() }
                                val dockColStep = ((innerW - dockInnerPad * 2f) - iconSizePx) / 3f
                                val cy = stageH - padBottom - with(density) { 5.dp.toPx() } - iconSizePx / 2f
                                Offset(padH + dockInnerPad + c * dockColStep + iconSizePx / 2f, cy)
                            }
                        }

                        val focusCenter = slotCenter(activeTop?.slot ?: selectedOriginSlot)
                        val wallpaperZoom = lerp(1f, config.effectiveWallpaperScale(), maxEnvProgress)
                        val gridScale = lerp(1f, config.effectiveGridZoom().coerceIn(0.78f, 1.05f), maxEnvProgress)
                        val previewBlurDp = (config.effectiveBlurRadiusDp() * 0.45f * maxEnvProgress).coerceAtLeast(0f)
                        val recoilBell = sin(maxEnvProgress * PI).toFloat() * config.homeRecoilStrength

                        // Wallpaper + Home Grid Layer
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .then(
                                    if (previewBlurDp > 0.5f) {
                                        Modifier.blur(
                                            radius = previewBlurDp.dp,
                                            edgeTreatment = BlurredEdgeTreatment.Unbounded
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = wallpaperZoom
                                        scaleY = wallpaperZoom
                                    }
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                primaryColor.copy(alpha = 0.36f),
                                                secondaryColor.copy(alpha = 0.25f),
                                                surfaceColor
                                            )
                                        )
                                    )
                            )

                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(start = 10.dp, end = 10.dp, top = 18.dp, bottom = 26.dp)
                                    .graphicsLayer {
                                        scaleX = gridScale
                                        scaleY = gridScale
                                        alpha = lerp(1f, 0.72f, maxEnvProgress)
                                    },
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    repeat(3) { rowIdx ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            repeat(4) { colIdx ->
                                                val slotIdx = rowIdx * 4 + colIdx
                                                val spec = demoSlotSpec(slotIdx)
                                                val myCenter = slotCenter(slotIdx)
                                                val dx = myCenter.x - focusCenter.x
                                                val dy = myCenter.y - focusCenter.y
                                                val dist = hypot(dx, dy).coerceAtLeast(1f)
                                                val isSlotHidden = slotIdx in hiddenSlots
                                                val recoilPx = if (isSlotHidden) 0f
                                                else (recoilBell * 12f * (1f - (dist / stageW).coerceIn(0f, 0.85f)))

                                                Box(
                                                    modifier = Modifier
                                                        .size(iconSizeDp)
                                                        .graphicsLayer {
                                                            if (!isSlotHidden && recoilPx > 0.1f) {
                                                                translationX = (dx / dist) * recoilPx
                                                                translationY = (dy / dist) * recoilPx
                                                            }
                                                        }
                                                        .clip(RoundedCornerShape((config.iconCornerDp * 0.28f).dp.coerceIn(2.dp, 8.dp)))
                                                        .background(
                                                            when {
                                                                isSlotHidden -> Color.Transparent
                                                                slotIdx == selectedOriginSlot -> spec.accentColor
                                                                else -> spec.accentColor.copy(alpha = 0.45f)
                                                            }
                                                        )
                                                        .clickable { onSelectOriginSlot(slotIdx) }
                                                )
                                            }
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(surfaceColor.copy(alpha = 0.45f))
                                        .padding(horizontal = 6.dp, vertical = 5.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    repeat(4) { idx ->
                                        val slotIdx = 12 + idx
                                        val spec = demoSlotSpec(slotIdx)
                                        val myCenter = slotCenter(slotIdx)
                                        val dx = myCenter.x - focusCenter.x
                                        val dy = myCenter.y - focusCenter.y
                                        val dist = hypot(dx, dy).coerceAtLeast(1f)
                                        val isSlotHidden = slotIdx in hiddenSlots
                                        val recoilPx = if (isSlotHidden) 0f
                                        else (recoilBell * 10f * (1f - (dist / stageW).coerceIn(0f, 0.85f)))

                                        Box(
                                            modifier = Modifier
                                                .size(iconSizeDp)
                                                .graphicsLayer {
                                                    if (!isSlotHidden && recoilPx > 0.1f) {
                                                        translationX = (dx / dist) * recoilPx
                                                        translationY = (dy / dist) * recoilPx
                                                    }
                                                }
                                                .clip(RoundedCornerShape((config.iconCornerDp * 0.28f).dp.coerceIn(2.dp, 8.dp)))
                                                .background(
                                                    when {
                                                        isSlotHidden -> Color.Transparent
                                                        slotIdx == selectedOriginSlot -> spec.accentColor
                                                        else -> spec.accentColor.copy(alpha = 0.55f)
                                                    }
                                                )
                                                .clickable { onSelectOriginSlot(slotIdx) }
                                        )
                                    }
                                }
                            }
                        }

                        // Dashed Guide showing Open frame (primary) & Close frame (tertiary)
                        val customOpenRect = config.computeCustomFrameRect(stageW, stageH)
                        val customCloseRect = config.computeCustomCloseFrameRect(stageW, stageH, trackedSwipeBiasX)
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            if (!displayClosing && (config.widthPercent < 0.99f || config.heightPercent < 0.99f ||
                                    abs(config.posXOffset) > 0.02f || abs(config.posYOffset) > 0.02f)
                            ) {
                                drawRoundRect(
                                    color = primaryColor.copy(alpha = 0.55f),
                                    topLeft = Offset(customOpenRect.left, customOpenRect.top),
                                    size = Size(customOpenRect.width(), customOpenRect.height()),
                                    cornerRadius = CornerRadius((config.windowCornerDp * 0.35f).dp.toPx()),
                                    style = Stroke(
                                        width = 1.2.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                                    )
                                )
                            } else if (displayClosing && (config.closeWidthPercent < 0.99f || config.closeHeightPercent < 0.99f ||
                                    abs(config.closePosXOffset) > 0.02f || abs(config.closePosYOffset) > 0.02f ||
                                    (config.closeTrackNavSwipeX && abs(trackedSwipeBiasX) > 0.05f))
                            ) {
                                drawRoundRect(
                                    color = secondaryColor.copy(alpha = 0.65f),
                                    topLeft = Offset(customCloseRect.left, customCloseRect.top),
                                    size = Size(customCloseRect.width(), customCloseRect.height()),
                                    cornerRadius = CornerRadius((config.closeWindowCornerDp * 0.35f).dp.toPx()),
                                    style = Stroke(
                                        width = 1.4.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                                    )
                                )
                            }
                        }

                        // Render ALL parallel airborne windows in Z-order!
                        for (win in parallelController.windows) {
                            key(win.id) {
                                val spec = demoSlotSpec(win.slot)
                                val originCenter = slotCenter(win.slot)
                                val originRectF = RectF(
                                    originCenter.x - iconSizePx / 2f,
                                    originCenter.y - iconSizePx / 2f,
                                    originCenter.x + iconSizePx / 2f,
                                    originCenter.y + iconSizePx / 2f
                                )
                                val p = win.progress.value
                                val pClamped = p.coerceIn(0f, 1f)
                                val vel = win.velocity.floatValue
                                val morphedRect = config.computeMorphedRect(
                                    startRect = originRectF,
                                    screenW = stageW,
                                    screenH = stageH,
                                    progress = p,
                                    isClosing = win.isClosing,
                                    swipeBiasX = if (win.isClosing) win.swipeBiasX else 0f
                                )
                                val curW = morphedRect.width().coerceAtLeast(8f)
                                val curH = morphedRect.height().coerceAtLeast(8f)
                                val minEdgeX = minOf(8f, curW * 0.25f)
                                val minEdgeY = minOf(8f, curH * 0.25f)
                                val curX = morphedRect.left.coerceIn(-(curW - minEdgeX), (stageW - minEdgeX).coerceAtLeast(0f))
                                val curY = morphedRect.top.coerceIn(-(curH - minEdgeY), (stageH - minEdgeY).coerceAtLeast(0f))
                                val pCorner = (config.effectiveCornerDp(pClamped, win.isClosing) * 0.36f).coerceAtLeast(0f).dp
                                val morphShape = RoundedCornerShape(pCorner)

                                val surfaceAlpha = if (win.isClosing) {
                                    (pClamped / 0.22f).coerceIn(0f, 1f)
                                } else {
                                    ((pClamped - 0.06f) / 0.30f).coerceIn(0f, 1f)
                                }
                                val iconAlpha = (1f - ((pClamped - 0.22f) / 0.42f)).coerceIn(0f, 1f)

                                val previewSpeedNorm = (abs(vel) / 4.5f).coerceIn(0f, 1f)
                                val previewBlurMag = previewSpeedNorm * config.effectiveMotionBlur(win.isClosing) * 11f * sin(pClamped * PI).toFloat()
                                val dCx = stageW * 0.5f - originRectF.centerX()
                                val dCy = stageH * 0.5f - originRectF.centerY()
                                val dDist = hypot(dCx, dCy).coerceAtLeast(1f)
                                val previewBlurFx = if (previewBlurMag > 0.9f) {
                                    MotionBlurHelper.buildComposeMotionBlur(
                                        motionBlurShader,
                                        (dCx / dDist) * previewBlurMag,
                                        (dCy / dDist) * previewBlurMag,
                                        14f
                                    )
                                } else {
                                    null
                                }

                                val wAlpha = win.alpha.value.coerceIn(0f, 1f)
                                if (pClamped > 0.01f && wAlpha > 0.01f) {
                                    Box(
                                        modifier = Modifier
                                            .offset { IntOffset(curX.roundToInt(), curY.roundToInt()) }
                                            .size(
                                                width = with(density) { curW.toDp() },
                                                height = with(density) { curH.toDp() }
                                            )
                                            .graphicsLayer {
                                                shape = morphShape
                                                clip = true
                                                alpha = wAlpha
                                                shadowElevation = (12f * density.density * (1f - pClamped * 0.4f) * wAlpha).coerceAtLeast(0f)
                                                renderEffect = previewBlurFx
                                            }
                                            .border(
                                                width = 1.dp,
                                                brush = Brush.verticalGradient(
                                                    listOf(
                                                        Color.White.copy(alpha = 0.48f * (1f - pClamped * 0.55f)),
                                                        outlineColor.copy(alpha = 0.25f)
                                                    )
                                                ),
                                                shape = morphShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .graphicsLayer { alpha = surfaceAlpha }
                                                .background(surfaceColor)
                                        )

                                        if (pClamped > 0.42f) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(11.dp)
                                                    .graphicsLayer { alpha = ((pClamped - 0.42f) / 0.45f).coerceIn(0f, 1f) },
                                                verticalArrangement = Arrangement.spacedBy(7.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth(0.48f)
                                                            .height(8.dp)
                                                            .clip(CircleShape)
                                                            .background(spec.accentColor.copy(alpha = 0.42f))
                                                    )
                                                    Box(
                                                        modifier = Modifier
                                                            .size(12.dp)
                                                            .clip(CircleShape)
                                                            .background(spec.accentColor.copy(alpha = 0.28f))
                                                    )
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(44.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(
                                                            Brush.linearGradient(
                                                                listOf(
                                                                    spec.accentColor.copy(alpha = 0.28f),
                                                                    spec.accentColor.copy(alpha = 0.10f)
                                                                )
                                                            )
                                                        )
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth(0.82f)
                                                        .height(8.dp)
                                                        .clip(CircleShape)
                                                        .background(onSurfaceColor.copy(alpha = 0.14f))
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth(0.58f)
                                                        .height(8.dp)
                                                        .clip(CircleShape)
                                                        .background(onSurfaceColor.copy(alpha = 0.10f))
                                                )
                                            }
                                        }

                                        if (iconAlpha > 0.01f) {
                                            Box(
                                                modifier = Modifier
                                                    .then(
                                                        if (config.stretchIconWithWindow) Modifier.fillMaxSize()
                                                        else Modifier.size(20.dp)
                                                    )
                                                    .graphicsLayer { alpha = iconAlpha }
                                                    .clip(morphShape)
                                                    .background(spec.accentColor),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = spec.icon,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = if (config.stretchIconWithWindow) {
                                                        Modifier.fillMaxSize(0.52f)
                                                    } else {
                                                        Modifier.size(12.dp)
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Top punch-hole
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 6.dp)
                                .size(width = 24.dp, height = 5.dp)
                                .clip(CircleShape)
                                .background(onSurfaceColor.copy(alpha = 0.25f))
                        )

                        // Bottom live indicator inside phone frame synced with tracked nav swipe X
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 5.dp)
                                .fillMaxWidth()
                                .height(6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .offset {
                                        val maxTravel = stageW * 0.28f
                                        IntOffset((trackedSwipeBiasX * maxTravel).roundToInt(), 0)
                                    }
                                    .size(width = 36.dp, height = 3.5.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isNavGestureActive || displayClosing) secondaryColor
                                        else onSurfaceColor.copy(alpha = 0.42f)
                                    )
                            )
                        }
                    }
                }

                // Right Column: Dual Physics Graph + Quick Play Buttons + Cascade
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (displayClosing) "Close Physics" else "Open Physics",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (displayClosing) secondaryColor else primaryColor
                        )
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = if (parallelController.windows.size > 1) {
                                    "${parallelController.windows.size} flying"
                                } else {
                                    formatSwipeLabel(trackedSwipeBiasX)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }

                    PhysicsCurveGraph(
                        config = config,
                        activeProgress = displayProgress,
                        isClosingMode = displayClosing,
                        showDualCurves = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilledTonalButton(
                            onClick = onTestOpen,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("anim_lab_play_open_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Open", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        FilledTonalButton(
                            onClick = onTestClose,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("anim_lab_play_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Replay,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Close", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = autoLoop,
                            onClick = onToggleAutoLoop,
                            leadingIcon = {
                                Icon(
                                    imageVector = if (autoLoop) Icons.Outlined.Pause else Icons.Outlined.Loop,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                            },
                            label = { Text("Loop") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("anim_lab_loop_chip")
                        )
                        FilterChip(
                            selected = slowMoPreview,
                            onClick = onToggleSlowMo,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.SlowMotionVideo,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                            },
                            label = { Text("0.35x") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("anim_lab_slowmo_chip")
                        )
                    }

                    AssistChip(
                        onClick = onRunCascade,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.BurstMode,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text("Tap-Tap Parallel Cascade") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("anim_lab_cascade_btn")
                    )

                    AssistChip(
                        onClick = onOpenFullscreenDemo,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.SwipeUp,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text("Fullscreen Multi-Tap & Nav Swipe") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("anim_lab_stage_fullscreen_cta")
                    )
                }
            }

            // Interactive Fake Navigation Bar for tracked Left / Middle / Right close gestures
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Fake Navigation Bar (Swipe Up Left / Center / Right)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = formatSwipeLabel(trackedSwipeBiasX),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = secondaryColor
                    )
                }

                FakeGestureNavBar(
                    trackedSwipeBiasX = trackedSwipeBiasX,
                    isActive = isNavGestureActive,
                    testTag = "anim_lab_fake_nav_bar",
                    onScrub = onNavBarScrub,
                    onRelease = onNavBarRelease
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "Swipe Left" to -0.88f,
                        "Swipe Center" to 0f,
                        "Swipe Right" to 0.88f
                    ).forEach { (label, bias) ->
                        FilterChip(
                            selected = abs(trackedSwipeBiasX - bias) < 0.22f,
                            onClick = { onQuickSwipeDirection(bias) },
                            label = { Text(label) },
                            modifier = Modifier.testTag("anim_lab_quick_dir_${label.lowercase().replace(" ", "_")}")
                        )
                    }
                }
            }

            // Manual Frame-by-Frame Morph Progress Scrubber
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Manual Frame Scrubber",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${(displayProgress * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = primaryColor,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Slider(
                    value = displayProgress.coerceIn(0f, 1f),
                    onValueChange = onScrubProgress,
                    valueRange = 0f..1f,
                    modifier = Modifier.testTag("anim_lab_scrubber")
                )
            }
        }
    }
}

@Composable
internal fun FakeGestureNavBar(
    trackedSwipeBiasX: Float,
    isActive: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onScrub: (backFraction: Float, swipeBiasX: Float) -> Unit,
    onRelease: (swipeBiasX: Float, upwardFling: Boolean) -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.tertiary
    val surfaceColor = MaterialTheme.colorScheme.surface
    val onSurface = MaterialTheme.colorScheme.onSurface
    val outline = MaterialTheme.colorScheme.outlineVariant
    val density = LocalDensity.current
    var barWidthPx by remember { mutableFloatStateOf(1f) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(
                if (isActive) secondary.copy(alpha = 0.16f)
                else surfaceColor.copy(alpha = 0.88f)
            )
            .border(
                width = if (isActive) 1.5.dp else 1.dp,
                color = if (isActive) secondary.copy(alpha = 0.7f) else outline,
                shape = RoundedCornerShape(18.dp)
            )
            .onSizeChanged { barWidthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val tracker = VelocityTracker()
                    tracker.addPosition(down.uptimeMillis, down.position)
                    var totalUpPx = 0f
                    var currentX = down.position.x
                    var currentBias = (((currentX / barWidthPx) * 2f) - 1f).coerceIn(-1f, 1f)
                    onScrub(0.02f, currentBias)

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull() ?: break
                        if (!change.pressed) {
                            change.consume()
                            val vel = tracker.calculateVelocity()
                            val flingUp = totalUpPx > 28f || vel.y < -320f
                            onRelease(currentBias, flingUp)
                            break
                        }
                        val delta = change.positionChange()
                        change.consume()
                        tracker.addPosition(change.uptimeMillis, change.position)
                        currentX = change.position.x
                        totalUpPx = (totalUpPx - delta.y).coerceAtLeast(0f)
                        currentBias = (((currentX / barWidthPx) * 2f) - 1f).coerceIn(-1f, 1f)
                        val dragFrac = (totalUpPx / with(density) { 120.dp.toPx() }).coerceIn(0f, 1f)
                        onScrub(dragFrac, currentBias)
                    }
                }
            }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "L",
                style = MaterialTheme.typography.labelSmall,
                color = if (trackedSwipeBiasX < -0.25f) secondary else onSurface.copy(alpha = 0.42f),
                fontWeight = if (trackedSwipeBiasX < -0.25f) FontWeight.Bold else FontWeight.Medium
            )
            Box(
                modifier = Modifier
                    .size(4.dp)
                    .clip(CircleShape)
                    .background(onSurface.copy(alpha = 0.25f))
            )
            Text(
                text = "M",
                style = MaterialTheme.typography.labelSmall,
                color = if (abs(trackedSwipeBiasX) <= 0.25f) primary else onSurface.copy(alpha = 0.42f),
                fontWeight = if (abs(trackedSwipeBiasX) <= 0.25f) FontWeight.Bold else FontWeight.Medium
            )
            Box(
                modifier = Modifier
                    .size(4.dp)
                    .clip(CircleShape)
                    .background(onSurface.copy(alpha = 0.25f))
            )
            Text(
                text = "R",
                style = MaterialTheme.typography.labelSmall,
                color = if (trackedSwipeBiasX > 0.25f) secondary else onSurface.copy(alpha = 0.42f),
                fontWeight = if (trackedSwipeBiasX > 0.25f) FontWeight.Bold else FontWeight.Medium
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 10.dp)
                .offset {
                    val halfSpan = (barWidthPx * 0.5f - with(density) { 56.dp.toPx() }).coerceAtLeast(0f)
                    IntOffset((trackedSwipeBiasX * halfSpan).roundToInt(), 0)
                }
                .size(width = 84.dp, height = 5.dp)
                .clip(CircleShape)
                .background(if (isActive) secondary else primary.copy(alpha = 0.78f))
        )
    }
}

@Composable
internal fun FullscreenLiveSwipeDemoOverlay(
    config: AnimationConfig,
    selectedSlot: Int,
    onSelectSlot: (Int) -> Unit,
    onExit: () -> Unit
) {
    BackHandler { onExit() }

    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val motionBlurShader = rememberMotionBlurShader()
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val surface = MaterialTheme.colorScheme.surface
    val onSurface = MaterialTheme.colorScheme.onSurface

    val demoController = remember(scope) { DemoParallelController(scope) }
    var trackedSwipeX by remember { mutableFloatStateOf(0f) }
    var isNavScrubbing by remember { mutableStateOf(false) }

    val openSpec = remember(config) { config.toOpenAnimationSpec() }
    val closeSpec = remember(config) { config.toCloseAnimationSpec() }

    fun launchSlot(slot: Int) {
        onSelectSlot(slot)
        isNavScrubbing = false
        demoController.openSlot(slot, openSpec, closeSpec)
    }

    val maxProgress = demoController.maxProgress
    val hiddenSlots = demoController.hiddenSlots

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = surface
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .testTag("anim_lab_fullscreen_demo_root")
        ) {
            val fullW = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
            val fullH = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

            val iconSizeDp = 56.dp
            val iconSizePx = with(density) { iconSizeDp.toPx() }
            val padH = with(density) { 24.dp.toPx() }
            val padTop = with(density) { 112.dp.toPx() }
            val padBottom = with(density) { 104.dp.toPx() }
            val innerW = (fullW - padH * 2f).coerceAtLeast(iconSizePx * 4f)
            val colStep = (innerW - iconSizePx) / 3f
            val rowStep = with(density) { 92.dp.toPx() }

            fun slotCenter(slot: Int): Offset {
                return if (slot < 12) {
                    val r = slot / 4
                    val c = slot % 4
                    Offset(padH + c * colStep + iconSizePx / 2f, padTop + r * rowStep + iconSizePx / 2f)
                } else {
                    val c = (slot - 12).coerceIn(0, 3)
                    val dockInner = with(density) { 16.dp.toPx() }
                    val dockStep = ((innerW - dockInner * 2f) - iconSizePx) / 3f
                    Offset(
                        padH + dockInner + c * dockStep + iconSizePx / 2f,
                        fullH - padBottom - with(density) { 16.dp.toPx() } - iconSizePx / 2f
                    )
                }
            }

            val focusCenter = slotCenter(demoController.topWindow?.slot ?: selectedSlot)
            val wallpaperZoom = lerp(1f, config.effectiveWallpaperScale(), maxProgress)
            val gridScale = lerp(1f, config.effectiveGridZoom().coerceIn(0.78f, 1.05f), maxProgress)
            val blurDp = (config.effectiveBlurRadiusDp() * maxProgress).coerceAtLeast(0f)
            val recoilBell = sin(maxProgress * PI).toFloat() * config.homeRecoilStrength

            // Wallpaper + Simulated Fullscreen Home Grid (always tappable!)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (blurDp > 0.5f) {
                            Modifier.blur(blurDp.dp, BlurredEdgeTreatment.Unbounded)
                        } else {
                            Modifier
                        }
                    )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = wallpaperZoom
                            scaleY = wallpaperZoom
                        }
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    primary.copy(alpha = 0.42f),
                                    tertiary.copy(alpha = 0.30f),
                                    surface
                                )
                            )
                        )
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 24.dp, end = 24.dp, top = 112.dp, bottom = 104.dp)
                        .graphicsLayer {
                            scaleX = gridScale
                            scaleY = gridScale
                        },
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(36.dp)) {
                        repeat(3) { r ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                repeat(4) { c ->
                                    val idx = r * 4 + c
                                    val spec = demoSlotSpec(idx)
                                    val myCenter = slotCenter(idx)
                                    val dx = myCenter.x - focusCenter.x
                                    val dy = myCenter.y - focusCenter.y
                                    val dist = hypot(dx, dy).coerceAtLeast(1f)
                                    val isHidden = idx in hiddenSlots
                                    val recoilPx = if (isHidden) 0f
                                    else recoilBell * 42f * (1f - (dist / fullW).coerceIn(0f, 0.85f))

                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(iconSizeDp)
                                                .graphicsLayer {
                                                    if (!isHidden && recoilPx > 0.1f) {
                                                        translationX = (dx / dist) * recoilPx
                                                        translationY = (dy / dist) * recoilPx
                                                    }
                                                }
                                                .clip(RoundedCornerShape(config.iconCornerDp.dp))
                                                .background(if (isHidden) Color.Transparent else spec.accentColor)
                                                .clickable { launchSlot(idx) },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (!isHidden) {
                                                Icon(
                                                    imageVector = spec.icon,
                                                    contentDescription = spec.title,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(28.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = if (isHidden) "" else spec.title,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = onSurface.copy(alpha = 0.85f),
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(26.dp))
                            .background(surface.copy(alpha = 0.55f))
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        repeat(4) { c ->
                            val idx = 12 + c
                            val spec = demoSlotSpec(idx)
                            val myCenter = slotCenter(idx)
                            val dx = myCenter.x - focusCenter.x
                            val dy = myCenter.y - focusCenter.y
                            val dist = hypot(dx, dy).coerceAtLeast(1f)
                            val isHidden = idx in hiddenSlots
                            val recoilPx = if (isHidden) 0f
                            else recoilBell * 36f * (1f - (dist / fullW).coerceIn(0f, 0.85f))

                            Box(
                                modifier = Modifier
                                    .size(iconSizeDp)
                                    .graphicsLayer {
                                        if (!isHidden && recoilPx > 0.1f) {
                                            translationX = (dx / dist) * recoilPx
                                            translationY = (dy / dist) * recoilPx
                                        }
                                    }
                                    .clip(RoundedCornerShape(config.iconCornerDp.dp))
                                    .background(if (isHidden) Color.Transparent else spec.accentColor)
                                    .clickable { launchSlot(idx) },
                                contentAlignment = Alignment.Center
                            ) {
                                if (!isHidden) {
                                    Icon(
                                        imageVector = spec.icon,
                                        contentDescription = spec.title,
                                        tint = Color.White,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Parallel Airborne App Windows (Z-ordered: previous closing windows fly back simultaneously!)
            for (win in demoController.windows) {
                key(win.id) {
                    val spec = demoSlotSpec(win.slot)
                    val originCenter = slotCenter(win.slot)
                    val originRectF = RectF(
                        originCenter.x - iconSizePx / 2f,
                        originCenter.y - iconSizePx / 2f,
                        originCenter.x + iconSizePx / 2f,
                        originCenter.y + iconSizePx / 2f
                    )
                    val p = win.progress.value
                    val pClamped = p.coerceIn(0f, 1f)
                    val vel = win.velocity.floatValue
                    val morphed = config.computeMorphedRect(
                        startRect = originRectF,
                        screenW = fullW,
                        screenH = fullH,
                        progress = p,
                        isClosing = win.isClosing,
                        swipeBiasX = if (win.isClosing) win.swipeBiasX else 0f
                    )
                    val curW = morphed.width().coerceAtLeast(16f)
                    val curH = morphed.height().coerceAtLeast(16f)
                    val cornerDp = config.effectiveCornerDp(pClamped, win.isClosing).dp
                    val morphShape = RoundedCornerShape(cornerDp)
                    val speedNorm = (abs(vel) / 4.2f).coerceIn(0f, 1f)
                    val blurMag = speedNorm * config.effectiveMotionBlur(win.isClosing) * 18f * sin(pClamped * PI).toFloat()
                    val dCx = fullW * 0.5f - originRectF.centerX()
                    val dCy = fullH * 0.5f - originRectF.centerY()
                    val dDist = hypot(dCx, dCy).coerceAtLeast(1f)
                    val blurFx = if (blurMag > 1.2f) {
                        MotionBlurHelper.buildComposeMotionBlur(
                            motionBlurShader,
                            (dCx / dDist) * blurMag,
                            (dCy / dDist) * blurMag
                        )
                    } else {
                        null
                    }
                    val iconAlpha = (1f - ((pClamped - 0.16f) / 0.36f)).coerceIn(0f, 1f)

                    val wAlpha = win.alpha.value.coerceIn(0f, 1f)
                    if (pClamped > 0.01f && wAlpha > 0.01f) {
                        Box(
                            modifier = Modifier
                                .offset { IntOffset(morphed.left.roundToInt(), morphed.top.roundToInt()) }
                                .size(
                                    width = with(density) { curW.toDp() },
                                    height = with(density) { curH.toDp() }
                                )
                                .graphicsLayer {
                                    shape = morphShape
                                    clip = true
                                    alpha = wAlpha
                                    shadowElevation = (24f * density.density * (1f - pClamped * 0.45f) * wAlpha).coerceAtLeast(0f)
                                    renderEffect = blurFx
                                }
                                .border(
                                    width = 1.2.dp,
                                    brush = Brush.verticalGradient(
                                        listOf(
                                            Color.White.copy(alpha = 0.46f * (1f - pClamped * 0.6f)),
                                            Color.White.copy(alpha = 0.14f * (1f - pClamped * 0.65f))
                                        )
                                    ),
                                    shape = morphShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(surface)
                                    .then(
                                        if (!win.isClosing && pClamped > 0.95f) {
                                            Modifier.clickable(
                                                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                                indication = null,
                                                onClick = {}
                                            )
                                        } else {
                                            Modifier
                                        }
                                    )
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .statusBarsPadding()
                                        .padding(horizontal = 22.dp, vertical = 64.dp),
                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(spec.accentColor),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = spec.icon,
                                                contentDescription = null,
                                                tint = Color.White
                                            )
                                        }
                                        Column {
                                            Text(
                                                text = spec.title,
                                                style = MaterialTheme.typography.headlineSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "Swipe up nav bar & tap another icon mid-flight",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(140.dp)
                                            .clip(RoundedCornerShape(22.dp))
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(
                                                        spec.accentColor.copy(alpha = 0.28f),
                                                        spec.accentColor.copy(alpha = 0.08f)
                                                    )
                                                )
                                            )
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(92.dp)
                                                .clip(RoundedCornerShape(18.dp))
                                                .background(spec.accentColor.copy(alpha = 0.14f))
                                        )
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(92.dp)
                                                .clip(RoundedCornerShape(18.dp))
                                                .background(onSurface.copy(alpha = 0.08f))
                                        )
                                    }
                                }
                            }

                            if (iconAlpha > 0.01f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer { alpha = iconAlpha }
                                        .background(spec.accentColor),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = spec.icon,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.fillMaxSize(0.50f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Floating Top Exit, Cascade Trigger & Live Status HUD
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = onExit,
                    modifier = Modifier.testTag("anim_lab_fullscreen_exit")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Back")
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        onClick = {
                            demoController.runParallelCascade(
                                slots = listOf(0, 5, 10, 14, 2),
                                openSpec = openSpec,
                                closeSpec = closeSpec,
                                onSlotFocused = { onSelectSlot(it) }
                            )
                        },
                        modifier = Modifier.testTag("anim_lab_fullscreen_cascade_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.BurstMode,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Cascade")
                    }

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.92f)
                    ) {
                        Text(
                            text = when {
                                demoController.windows.size > 1 -> "${demoController.windows.size} airborne"
                                demoController.windows.isEmpty() -> "Tap icons"
                                else -> formatSwipeLabel(trackedSwipeX)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            // Full-Width Bottom Fake Navigation Bar
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                FakeGestureNavBar(
                    trackedSwipeBiasX = trackedSwipeX,
                    isActive = isNavScrubbing,
                    testTag = "anim_lab_fullscreen_nav_bar",
                    onScrub = { backFrac, biasX ->
                        isNavScrubbing = true
                        trackedSwipeX = biasX
                        demoController.scrubTop(backFrac, biasX, selectedSlot)
                    },
                    onRelease = { biasX, flingUp ->
                        isNavScrubbing = false
                        trackedSwipeX = biasX
                        if (flingUp) {
                            demoController.closeTop(biasX, closeSpec, spawnFallbackSlot = selectedSlot)
                        } else {
                            demoController.cancelTopScrub(openSpec)
                        }
                    }
                )
            }
        }
    }
}

internal fun formatSwipeLabel(biasX: Float): String {
    val pct = (biasX * 100f).roundToInt()
    return when {
        pct < -15 -> "Left ${pct}%"
        pct > 15 -> "Right +${pct}%"
        else -> "Middle 0%"
    }
}
