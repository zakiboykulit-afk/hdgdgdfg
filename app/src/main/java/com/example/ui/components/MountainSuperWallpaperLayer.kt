package com.example.ui.components

import android.graphics.BitmapFactory
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.example.R
import com.example.ui.customization.AodWallpaperShape
import com.example.ui.customization.MoonQualityMode
import com.example.ui.customization.SuperWallpaperPreset
import com.example.ui.customization.SuperWallpaperTimeMood
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private data class MountainBitmapSet(
    val aod: ImageBitmap? = null,
    val lock: ImageBitmap? = null,
    val home: ImageBitmap? = null
)

private fun smoothStep(edge0: Float, edge1: Float, x: Float): Float {
    val t = ((x - edge0) / (edge1 - edge0).coerceAtLeast(0.0001f)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

internal fun resolveEffectiveSuperMood(timeMood: SuperWallpaperTimeMood): SuperWallpaperTimeMood {
    return if (timeMood == SuperWallpaperTimeMood.AUTO) {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when (hour) {
            in 5..7 -> SuperWallpaperTimeMood.DAWN
            in 8..18 -> SuperWallpaperTimeMood.CRISP_DAY
            else -> SuperWallpaperTimeMood.NIGHT
        }
    } else {
        timeMood
    }
}

/**
 * Full-resolution, ZERO-BLUR Xiaomi-style Super Wallpaper engine (Moon & Snow Mountain) spanning
 * Always-On Display -> Lock Screen -> 3D Fly-Through -> Home Screen & Page Swipes.
 */
@Composable
fun MountainSuperWallpaperLayer(
    preset: SuperWallpaperPreset,
    timeMood: SuperWallpaperTimeMood,
    isShowingLockOrAod: Boolean,
    wakeProgress: Float = 1f,
    aodVisibility: Float = 1f,
    lockDragFraction: Float = 0f,
    unlockFlyProgress: Float = 1f,
    homePageProgress: Float = 0f,
    drawerProgress: Float = 0f,
    appLaunchProgress: Float = 0f,
    wallpaperTargetScale: Float = 1.08f,
    burnShiftX: Int = 0,
    burnShiftY: Int = 0,
    aodWallpaperShrink: Boolean = true,
    aodWallpaperShape: AodWallpaperShape = AodWallpaperShape.CIRCLE,
    aodPortalSizeFraction: Float = 0.39f,
    screenCornerDp: Float = 28f,
    moonQualityMode: MoonQualityMode = MoonQualityMode.MEDIUM,
    wakeProgressProvider: (() -> Float)? = null,
    aodVisibilityProvider: (() -> Float)? = null,
    lockDragFractionProvider: (() -> Float)? = null,
    unlockFlyProgressProvider: (() -> Float)? = null,
    homePageProgressProvider: (() -> Float)? = null,
    drawerProgressProvider: (() -> Float)? = null,
    appLaunchProgressProvider: (() -> Float)? = null,
    burnShiftXProvider: (() -> Int)? = null,
    burnShiftYProvider: (() -> Int)? = null,
    tiltProvider: (() -> Offset)? = null,
    modifier: Modifier = Modifier
) {
    if (preset == SuperWallpaperPreset.NONE) return

    val context = LocalContext.current
    val density = LocalDensity.current

    if (preset == SuperWallpaperPreset.MOON) {
        MoonSuperWallpaperLayer(
            timeMood = timeMood,
            isShowingLockOrAod = isShowingLockOrAod,
            wakeProgress = wakeProgress,
            aodVisibility = aodVisibility,
            lockDragFraction = lockDragFraction,
            unlockFlyProgress = unlockFlyProgress,
            homePageProgress = homePageProgress,
            drawerProgress = drawerProgress,
            appLaunchProgress = appLaunchProgress,
            wallpaperTargetScale = wallpaperTargetScale,
            burnShiftX = burnShiftX,
            burnShiftY = burnShiftY,
            qualityMode = moonQualityMode,
            wakeProgressProvider = wakeProgressProvider,
            aodVisibilityProvider = aodVisibilityProvider,
            lockDragFractionProvider = lockDragFractionProvider,
            unlockFlyProgressProvider = unlockFlyProgressProvider,
            homePageProgressProvider = homePageProgressProvider,
            drawerProgressProvider = drawerProgressProvider,
            appLaunchProgressProvider = appLaunchProgressProvider,
            burnShiftXProvider = burnShiftXProvider,
            burnShiftYProvider = burnShiftYProvider,
            tiltProvider = tiltProvider,
            modifier = modifier
        )
        return
    }

    if (preset.isProceduralPlanet) {
        PlanetarySuperWallpaperLayer(
            preset = preset,
            timeMood = timeMood,
            isShowingLockOrAod = isShowingLockOrAod,
            wakeProgress = wakeProgress,
            aodVisibility = aodVisibility,
            lockDragFraction = lockDragFraction,
            unlockFlyProgress = unlockFlyProgress,
            homePageProgress = homePageProgress,
            drawerProgress = drawerProgress,
            appLaunchProgress = appLaunchProgress,
            wallpaperTargetScale = wallpaperTargetScale,
            burnShiftX = burnShiftX,
            burnShiftY = burnShiftY,
            qualityMode = moonQualityMode,
            wakeProgressProvider = wakeProgressProvider,
            aodVisibilityProvider = aodVisibilityProvider,
            lockDragFractionProvider = lockDragFractionProvider,
            unlockFlyProgressProvider = unlockFlyProgressProvider,
            homePageProgressProvider = homePageProgressProvider,
            drawerProgressProvider = drawerProgressProvider,
            appLaunchProgressProvider = appLaunchProgressProvider,
            burnShiftXProvider = burnShiftXProvider,
            burnShiftYProvider = burnShiftYProvider,
            tiltProvider = tiltProvider,
            modifier = modifier
        )
        return
    }

    val bitmaps by produceState(initialValue = MountainBitmapSet(), context) {
        value = withContext(Dispatchers.IO) {
            val opts = BitmapFactory.Options().apply {
                inPreferredConfig = android.graphics.Bitmap.Config.ARGB_8888
                inScaled = false
            }
            MountainBitmapSet(
                aod = runCatching {
                    BitmapFactory.decodeResource(context.resources, R.drawable.img_mountain_aod, opts)?.asImageBitmap()
                }.getOrNull(),
                lock = runCatching {
                    BitmapFactory.decodeResource(context.resources, R.drawable.img_mountain_lock, opts)?.asImageBitmap()
                }.getOrNull(),
                home = runCatching {
                    BitmapFactory.decodeResource(context.resources, R.drawable.img_mountain_home, opts)?.asImageBitmap()
                }.getOrNull()
            )
        }
    }

    val resolvedWake = wakeProgressProvider?.invoke() ?: wakeProgress
    val resolvedAodVis = aodVisibilityProvider?.invoke() ?: aodVisibility
    val resolvedDrag = lockDragFractionProvider?.invoke() ?: lockDragFraction
    val resolvedFly = unlockFlyProgressProvider?.invoke() ?: unlockFlyProgress
    val resolvedBurnX = burnShiftXProvider?.invoke() ?: burnShiftX
    val resolvedBurnY = burnShiftYProvider?.invoke() ?: burnShiftY

    val infiniteTransition = rememberInfiniteTransition(label = "mountainSuperAlive")
    val driftPhaseState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 22_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "mountainDrift"
    )
    val shimmerPhaseState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "mountainShimmer"
    )

    val effectiveMood = remember(timeMood) {
        resolveEffectiveSuperMood(timeMood)
    }

    val atmosphericColorFilter = remember(effectiveMood) {
        when (effectiveMood) {
            SuperWallpaperTimeMood.CRISP_DAY -> null
            SuperWallpaperTimeMood.DAWN -> ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        1.08f, 0.02f, 0.0f, 0f, 8f,
                        0.02f, 0.99f, 0.0f, 0f, 2f,
                        0.0f, 0.02f, 0.92f, 0f, -4f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
            SuperWallpaperTimeMood.NIGHT -> ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        0.70f, 0.03f, 0.02f, 0f, -12f,
                        0.02f, 0.78f, 0.04f, 0f, -8f,
                        0.04f, 0.06f, 1.06f, 0f, 6f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
            SuperWallpaperTimeMood.AUTO -> null
        }
    }

    val dawnSkyBrush = remember {
        Brush.verticalGradient(
            listOf(
                Color(0xFF1D2746).copy(alpha = 0.25f),
                Color(0xFFFF8E53).copy(alpha = 0.22f),
                Color.Transparent
            )
        )
    }

    val stageWake = if (isShowingLockOrAod) resolvedWake.coerceIn(0f, 1f) else 1f
    val stageFly = resolvedFly.coerceIn(0f, 1f)
    val effectiveAodVis = if (isShowingLockOrAod) resolvedAodVis.coerceIn(0f, 1f) else 1f
    val interactiveDrag = if (isShowingLockOrAod) resolvedDrag.coerceIn(0f, 1f) else 0f

    val densityPx = density.density
    val shrinkingActive = isShowingLockOrAod && aodWallpaperShrink
    val aodAlpha = if (shrinkingActive) {
        (1f - smoothStep(0.06f, 0.65f, stageWake)) * (1f - stageFly) * effectiveAodVis
    } else {
        (1f - smoothStep(0.06f, 0.72f, stageWake)) * (1f - stageFly) * effectiveAodVis
    }
    val lockAlpha = if (shrinkingActive) {
        lerp(0.88f, 1.0f, stageWake) * (1f - smoothStep(0.28f, 0.90f, stageFly)) * effectiveAodVis
    } else {
        smoothStep(0.08f, 0.85f, stageWake) * (1f - smoothStep(0.28f, 0.90f, stageFly)) * effectiveAodVis
    }
    val homeAlpha = smoothStep(0.18f, 0.86f, stageFly)

    val starSpecs = remember {
        listOf(
            Triple(0.14f, 0.08f, 1.4f),
            Triple(0.28f, 0.14f, 1.1f),
            Triple(0.41f, 0.06f, 1.8f),
            Triple(0.56f, 0.11f, 1.2f),
            Triple(0.73f, 0.07f, 1.6f),
            Triple(0.86f, 0.15f, 1.3f),
            Triple(0.21f, 0.22f, 1.0f),
            Triple(0.64f, 0.20f, 1.5f),
            Triple(0.89f, 0.24f, 1.1f),
            Triple(0.08f, 0.18f, 1.2f),
            Triple(0.49f, 0.17f, 1.0f),
            Triple(0.79f, 0.12f, 1.3f)
        )
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("mountain_super_wallpaper_layer")
    ) {
        val fullWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val fullHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
        val screenCornerPx = with(density) { screenCornerDp.dp.toPx() }

        val portalSizePx = (minOf(fullWidthPx, fullHeightPx) * aodPortalSizeFraction.coerceIn(0.26f, 0.54f))
            .coerceIn(with(density) { 126.dp.toPx() }, with(density) { 198.dp.toPx() })
        val portalTopPx = fullHeightPx * 0.17f
        val portalCenterX = (fullWidthPx / 2f) + (resolvedBurnX * (1f - stageWake))
        val portalCenterY = portalTopPx + (portalSizePx / 2f) + (resolvedBurnY * (1f - stageWake))

        val portalTopCornerPx = when (aodWallpaperShape) {
            AodWallpaperShape.CIRCLE -> portalSizePx / 2f
            AodWallpaperShape.SQUIRCLE -> portalSizePx * 0.30f
            AodWallpaperShape.ROUNDED_SQUARE -> with(density) { 26.dp.toPx() }
            AodWallpaperShape.ARCH -> portalSizePx / 2f
        }
        val portalBottomCornerPx = when (aodWallpaperShape) {
            AodWallpaperShape.CIRCLE -> portalSizePx / 2f
            AodWallpaperShape.SQUIRCLE -> portalSizePx * 0.30f
            AodWallpaperShape.ROUNDED_SQUARE -> with(density) { 26.dp.toPx() }
            AodWallpaperShape.ARCH -> with(density) { 20.dp.toPx() }
        }

        val curWallW = lerp(portalSizePx, fullWidthPx, stageWake)
        val curWallH = lerp(portalSizePx, fullHeightPx, stageWake)
        val curWallCx = lerp(portalCenterX, fullWidthPx / 2f, stageWake)
        val curWallCy = lerp(portalCenterY, fullHeightPx / 2f, stageWake)
        val curWallLeft = curWallCx - curWallW / 2f
        val curWallTop = curWallCy - curWallH / 2f
        val curTopCornerPx = lerp(portalTopCornerPx, screenCornerPx, stageWake)
        val curBottomCornerPx = lerp(portalBottomCornerPx, screenCornerPx, stageWake)
        val morphingShape = RoundedCornerShape(
            topStart = with(density) { curTopCornerPx.toDp() },
            topEnd = with(density) { curTopCornerPx.toDp() },
            bottomStart = with(density) { curBottomCornerPx.toDp() },
            bottomEnd = with(density) { curBottomCornerPx.toDp() }
        )

        // STAGE 2: Home Screen close-up summit ridge
        val homeBmp = bitmaps.home
        if (homeBmp != null && homeAlpha > 0.005f) {
            val launchZoomDelta = (wallpaperTargetScale.coerceIn(0.88f, 1.35f) - 1f)
            Image(
                bitmap = homeBmp,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                filterQuality = FilterQuality.Medium,
                colorFilter = atmosphericColorFilter,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val flyP = unlockFlyProgressProvider?.invoke()?.coerceIn(0f, 1f) ?: stageFly
                        val curHomeAlpha = smoothStep(0.18f, 0.86f, flyP)
                        val curDrawerP = (drawerProgressProvider?.invoke() ?: drawerProgress).coerceIn(0f, 1f)
                        val curLaunchP = (appLaunchProgressProvider?.invoke() ?: appLaunchProgress).coerceIn(0f, 1f)
                        val curPageP = homePageProgressProvider?.invoke() ?: homePageProgress
                        val homeZoom = lerp(0.84f, 1.10f, flyP) +
                            (curDrawerP * 0.07f) +
                            (curLaunchP * launchZoomDelta)
                        val pagePanPx = ((curPageP - 0.5f).coerceIn(-1.5f, 3.5f) * -28f) * densityPx
                        val driftPhase = driftPhaseState.value
                        val t = tiltProvider?.invoke() ?: Offset.Zero
                        val tiltXPx = t.x * 11f * densityPx
                        val tiltYPx = t.y * 8f * densityPx
                        val driftXPx = cos(driftPhase) * 3.5f * densityPx
                        val driftYPx = sin(driftPhase) * 2.5f * densityPx
                        alpha = curHomeAlpha
                        scaleX = homeZoom
                        scaleY = homeZoom
                        translationX = pagePanPx + tiltXPx + driftXPx
                        translationY = tiltYPx + driftYPx - (curDrawerP * 18f)
                    }
            )
        }

        // STAGE 1 & Shrinking AOD Portal: Lock Screen wide aerial alpine peak
        val lockBmp = bitmaps.lock
        if (lockBmp != null && lockAlpha > 0.005f) {
            val flyZoom = smoothStep(0f, 1f, stageFly) * 1.18f
            val lockScale = 1.05f + (interactiveDrag * 0.28f) + flyZoom + ((1f - stageWake) * 0.06f)
            val lockOffsetY = (lerp(0f, 0f, stageWake) + (stageFly * 95f) + (interactiveDrag * 24f)) * densityPx

            val containerModifier = if (shrinkingActive) {
                Modifier
                    .offset { IntOffset(curWallLeft.roundToInt(), curWallTop.roundToInt()) }
                    .size(
                        width = with(density) { curWallW.toDp() },
                        height = with(density) { curWallH.toDp() }
                    )
                    .clip(morphingShape)
            } else {
                Modifier.fillMaxSize()
            }

            Box(modifier = containerModifier) {
                Image(
                    bitmap = lockBmp,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    filterQuality = FilterQuality.Medium,
                    colorFilter = atmosphericColorFilter,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val driftPhase = driftPhaseState.value
                            val t = tiltProvider?.invoke() ?: Offset.Zero
                            val tiltXPx = t.x * 11f * densityPx
                            val tiltYPx = t.y * 8f * densityPx
                            val driftXPx = cos(driftPhase) * 3.5f * densityPx
                            val driftYPx = sin(driftPhase) * 2.5f * densityPx
                            alpha = lockAlpha
                            scaleX = lockScale
                            scaleY = lockScale
                            translationX = tiltXPx * 0.85f + driftXPx
                            translationY = lockOffsetY + tiltYPx * 0.85f + driftYPx
                        }
                )

                // Blend subtle icy AOD ridge shimmer inside the shrinking portal when in AOD
                val aodBmp = bitmaps.aod
                if (shrinkingActive && aodBmp != null && aodAlpha > 0.005f) {
                    Image(
                        bitmap = aodBmp,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        filterQuality = FilterQuality.Medium,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { alpha = aodAlpha * 0.48f }
                    )
                }
            }

            // Crisp luminous icy portal rim during shrink & AOD
            if (shrinkingActive && stageWake < 0.99f && effectiveAodVis > 0.01f) {
                val rimAlpha = ((1f - stageWake) * effectiveAodVis).coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .offset { IntOffset(curWallLeft.roundToInt(), curWallTop.roundToInt()) }
                        .size(
                            width = with(density) { curWallW.toDp() },
                            height = with(density) { curWallH.toDp() }
                        )
                        .graphicsLayer { alpha = rimAlpha }
                        .border(
                            width = 1.4.dp,
                            brush = Brush.verticalGradient(
                                listOf(
                                    Color(0xFF9BE7FF).copy(alpha = 0.65f),
                                    Color.White.copy(alpha = 0.22f),
                                    Color.Transparent
                                )
                            ),
                            shape = morphingShape
                        )
                )
            }
        }

        // Subtle Alpenglow / Starlit crisp upper-sky details (NO BLUR)
        if (!shrinkingActive && (lockAlpha > 0.05f || homeAlpha > 0.05f) && effectiveMood != SuperWallpaperTimeMood.CRISP_DAY) {
            val skyOverlayAlpha = (lockAlpha + homeAlpha).coerceIn(0f, 1f)
            if (effectiveMood == SuperWallpaperTimeMood.DAWN) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = skyOverlayAlpha * 0.34f }
                        .background(dawnSkyBrush)
                )
            } else if (effectiveMood == SuperWallpaperTimeMood.NIGHT) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = skyOverlayAlpha }
                ) {
                    val shimmerPhase = shimmerPhaseState.value
                    val t = tiltProvider?.invoke() ?: Offset.Zero
                    val tiltXPx = t.x * 11f * densityPx
                    val tiltYPx = t.y * 8f * densityPx
                    starSpecs.forEachIndexed { idx, (nx, ny, radiusDp) ->
                        val twinkle = 0.55f + 0.45f * sin((shimmerPhase * 2f * PI + idx * 1.1).toDouble()).toFloat()
                        drawCircle(
                            color = Color(0xFFE8F1FF).copy(alpha = 0.65f * twinkle),
                            radius = radiusDp.dp.toPx() * 0.55f,
                            center = Offset(
                                x = size.width * nx + tiltXPx * 0.25f,
                                y = size.height * ny + tiltYPx * 0.25f
                            )
                        )
                    }
                }
            }
        }

        // STAGE 0 fallback: Full-screen Always-On Display icy crest when AOD shrink is disabled
        val aodBmp = bitmaps.aod
        if (!shrinkingActive && aodBmp != null && aodAlpha > 0.005f) {
            val aodScale = lerp(0.96f, 1.24f, stageWake)
            val aodMoveY = lerp(0f, -34f, stageWake) * densityPx
            Image(
                bitmap = aodBmp,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                filterQuality = FilterQuality.Medium,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = aodAlpha
                        scaleX = aodScale
                        scaleY = aodScale
                        translationX = resolvedBurnX.toFloat()
                        translationY = aodMoveY + resolvedBurnY.toFloat()
                    }
            )
        }
    }
}
