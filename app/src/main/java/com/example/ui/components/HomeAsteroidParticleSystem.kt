package com.example.ui.components

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.util.lerp
import com.example.ui.customization.MoonQualityMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Hardware-sensor device tilt observer (`SensorManager`) returning smoothed normalized `(tiltX, tiltY)`
 * offsets in `[-1f, 1f]` without requiring any runtime permissions.
 * Uses hysteresis threshold so idle sensor micro-jitter causes zero Compose/Canvas invalidations.
 */
@Composable
fun rememberDeviceTiltState(): State<Offset> {
    val context = LocalContext.current
    val tiltState = remember { mutableStateOf(Offset.Zero) }

    DisposableEffect(context) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sensorManager?.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        if (sensorManager == null || sensor == null) {
            onDispose {}
        } else {
            var baseX: Float? = null
            var baseY: Float? = null
            var smoothX = 0f
            var smoothY = 0f
            var publishedX = 0f
            var publishedY = 0f

            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val rx: Float
                    val ry: Float
                    if (event.sensor.type == Sensor.TYPE_GAME_ROTATION_VECTOR ||
                        event.sensor.type == Sensor.TYPE_ROTATION_VECTOR
                    ) {
                        rx = event.values.getOrElse(1) { 0f } * 2.2f
                        ry = event.values.getOrElse(0) { 0f } * 2.2f
                    } else {
                        rx = event.values.getOrElse(0) { 0f } / 9.81f
                        ry = (event.values.getOrElse(1) { 0f } - 5.5f) / 9.81f
                    }
                    if (baseX == null) {
                        baseX = rx
                        baseY = ry
                    }
                    val targetX = ((rx - (baseX ?: 0f)) * 2.5f).coerceIn(-1f, 1f)
                    val targetY = ((ry - (baseY ?: 0f)) * 2.5f).coerceIn(-1f, 1f)
                    smoothX = smoothX * 0.78f + targetX * 0.22f
                    smoothY = smoothY * 0.78f + targetY * 0.22f
                    if (abs(smoothX - publishedX) > 0.004f || abs(smoothY - publishedY) > 0.004f) {
                        publishedX = smoothX
                        publishedY = smoothY
                        tiltState.value = Offset(smoothX, smoothY)
                    }
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }

            runCatching {
                sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
            }
            onDispose {
                runCatching { sensorManager.unregisterListener(listener) }
            }
        }
    }
    return tiltState
}

/**
 * 3D asteroid particle descriptor positioned in camera orbital space `(phaseOffset, laneFraction, depthZ)`.
 */
data class Asteroid3DParticle(
    val spriteIndex: Int,
    val laneFraction: Float,
    val phaseOffset: Float,
    val depthZ: Float, // Smaller = closer to viewer (0.48f foreground .. 1.85f deep belt)
    val speed: Float,
    val baseSizeDp: Float,
    val spinOffsetDeg: Float,
    val spinDegPerSec: Float,
    val tumblePhase: Float,
    val tumbleSpeedRad: Float,
    val alpha: Float,
    val tierMinQuality: Int
)

/**
 * Projected 2D screen-space coordinate + depth-scaled metrics computed from 3D particle state and device tilt.
 */
data class ProjectedAsteroid3D(
    val particle: Asteroid3DParticle,
    val screenX: Float,
    val screenY: Float,
    val projectedSizePx: Float,
    val invZ: Float,
    val edgeFade: Float,
    val tumbleForeshortenY: Float
)

internal val HOME_ASTEROID_3D_FIELD: List<Asteroid3DParticle> = listOf(
    // Near foreground hero asteroids (high depth parallax on device tilt)
    Asteroid3DParticle(spriteIndex = 0, laneFraction = -0.34f, phaseOffset = 0.24f, depthZ = 0.56f, speed = 0.0110f, baseSizeDp = 36f, spinOffsetDeg = 12f, spinDegPerSec = 5.4f, tumblePhase = 0.2f, tumbleSpeedRad = 0.45f, alpha = 0.98f, tierMinQuality = 0),
    Asteroid3DParticle(spriteIndex = 1, laneFraction = 0.30f, phaseOffset = 0.68f, depthZ = 0.62f, speed = 0.0095f, baseSizeDp = 29f, spinOffsetDeg = 84f, spinDegPerSec = -4.2f, tumblePhase = 1.4f, tumbleSpeedRad = 0.38f, alpha = 0.96f, tierMinQuality = 0),
    Asteroid3DParticle(spriteIndex = 2, laneFraction = -0.78f, phaseOffset = 0.51f, depthZ = 0.68f, speed = 0.0102f, baseSizeDp = 32f, spinOffsetDeg = 142f, spinDegPerSec = 6.1f, tumblePhase = 2.1f, tumbleSpeedRad = 0.52f, alpha = 0.95f, tierMinQuality = 1),
    // Mid-orbital 3D boulders
    Asteroid3DParticle(spriteIndex = 3, laneFraction = 0.08f, phaseOffset = 0.09f, depthZ = 0.95f, speed = 0.0076f, baseSizeDp = 26f, spinOffsetDeg = 40f, spinDegPerSec = -7.0f, tumblePhase = 0.7f, tumbleSpeedRad = 0.31f, alpha = 0.92f, tierMinQuality = 0),
    Asteroid3DParticle(spriteIndex = 4, laneFraction = 0.62f, phaseOffset = 0.37f, depthZ = 1.02f, speed = 0.0072f, baseSizeDp = 24f, spinOffsetDeg = 205f, spinDegPerSec = 5.2f, tumblePhase = 1.9f, tumbleSpeedRad = 0.44f, alpha = 0.90f, tierMinQuality = 0),
    Asteroid3DParticle(spriteIndex = 5, laneFraction = -0.52f, phaseOffset = 0.84f, depthZ = 1.08f, speed = 0.0080f, baseSizeDp = 27f, spinOffsetDeg = 310f, spinDegPerSec = -6.0f, tumblePhase = 2.8f, tumbleSpeedRad = 0.36f, alpha = 0.92f, tierMinQuality = 0),
    Asteroid3DParticle(spriteIndex = 6, laneFraction = -0.16f, phaseOffset = 0.62f, depthZ = 1.14f, speed = 0.0068f, baseSizeDp = 22f, spinOffsetDeg = 76f, spinDegPerSec = 8.4f, tumblePhase = 0.4f, tumbleSpeedRad = 0.49f, alpha = 0.88f, tierMinQuality = 1),
    Asteroid3DParticle(spriteIndex = 7, laneFraction = 0.88f, phaseOffset = 0.15f, depthZ = 1.20f, speed = 0.0074f, baseSizeDp = 23f, spinOffsetDeg = 124f, spinDegPerSec = -5.8f, tumblePhase = 1.1f, tumbleSpeedRad = 0.41f, alpha = 0.86f, tierMinQuality = 1),
    // Deep belt 3D tumbling debris & rock fragments
    Asteroid3DParticle(spriteIndex = 8, laneFraction = -0.92f, phaseOffset = 0.42f, depthZ = 1.42f, speed = 0.0056f, baseSizeDp = 18f, spinOffsetDeg = 190f, spinDegPerSec = 10.5f, tumblePhase = 2.4f, tumbleSpeedRad = 0.58f, alpha = 0.82f, tierMinQuality = 0),
    Asteroid3DParticle(spriteIndex = 9, laneFraction = 0.42f, phaseOffset = 0.92f, depthZ = 1.48f, speed = 0.0052f, baseSizeDp = 16f, spinOffsetDeg = 55f, spinDegPerSec = -11.4f, tumblePhase = 0.9f, tumbleSpeedRad = 0.64f, alpha = 0.80f, tierMinQuality = 1),
    Asteroid3DParticle(spriteIndex = 10, laneFraction = -0.24f, phaseOffset = 0.34f, depthZ = 1.56f, speed = 0.0060f, baseSizeDp = 19f, spinOffsetDeg = 278f, spinDegPerSec = 9.0f, tumblePhase = 1.7f, tumbleSpeedRad = 0.53f, alpha = 0.78f, tierMinQuality = 1),
    Asteroid3DParticle(spriteIndex = 11, laneFraction = 0.16f, phaseOffset = 0.76f, depthZ = 1.62f, speed = 0.0049f, baseSizeDp = 17f, spinOffsetDeg = 148f, spinDegPerSec = -8.6f, tumblePhase = 2.9f, tumbleSpeedRad = 0.48f, alpha = 0.76f, tierMinQuality = 0),
    Asteroid3DParticle(spriteIndex = 0, laneFraction = 0.74f, phaseOffset = 0.56f, depthZ = 1.68f, speed = 0.0054f, baseSizeDp = 14f, spinOffsetDeg = 33f, spinDegPerSec = 12.2f, tumblePhase = 0.5f, tumbleSpeedRad = 0.62f, alpha = 0.72f, tierMinQuality = 2),
    Asteroid3DParticle(spriteIndex = 4, laneFraction = -0.66f, phaseOffset = 0.18f, depthZ = 1.74f, speed = 0.0046f, baseSizeDp = 13f, spinOffsetDeg = 240f, spinDegPerSec = -9.8f, tumblePhase = 1.3f, tumbleSpeedRad = 0.55f, alpha = 0.70f, tierMinQuality = 2),
    Asteroid3DParticle(spriteIndex = 9, laneFraction = -0.04f, phaseOffset = 0.46f, depthZ = 1.80f, speed = 0.0050f, baseSizeDp = 15f, spinOffsetDeg = 112f, spinDegPerSec = 13.0f, tumblePhase = 2.2f, tumbleSpeedRad = 0.66f, alpha = 0.72f, tierMinQuality = 2),
    Asteroid3DParticle(spriteIndex = 3, laneFraction = 0.52f, phaseOffset = 0.79f, depthZ = 1.85f, speed = 0.0044f, baseSizeDp = 12f, spinOffsetDeg = 68f, spinDegPerSec = -12.6f, tumblePhase = 1.6f, tumbleSpeedRad = 0.70f, alpha = 0.68f, tierMinQuality = 2)
)

private fun smoothStepAsteroid(edge0: Float, edge1: Float, x: Float): Float {
    val t = ((x - edge0) / (edge1 - edge0).coerceAtLeast(0.0001f)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

/**
 * Pure 3D perspective projection math mapping an orbital [Asteroid3DParticle] into screen pixels
 * with depth-scaled device tilt parallax (`1 / z`). Tested directly in Robolectric tests.
 */
fun projectAsteroid3D(
    particle: Asteroid3DParticle,
    canvasWidthPx: Float,
    canvasHeightPx: Float,
    densityPx: Float,
    elapsedSec: Float,
    homePageNorm: Float,
    drawerProgress: Float,
    tiltX: Float,
    tiltY: Float,
    orbitalAngleRad: Float = 0.28f
): ProjectedAsteroid3D {
    val minDim = minOf(canvasWidthPx, canvasHeightPx).coerceAtLeast(1f)
    val focal = 1.08f
    val zCam = (particle.depthZ - sin(elapsedSec * 0.22f + particle.tumblePhase) * 0.06f).coerceIn(0.36f, 2.20f)
    val invZ = (focal / zCam).coerceIn(0.42f, 2.40f)

    val dirX = -sin(orbitalAngleRad)
    val dirY = cos(orbitalAngleRad)
    val perpX = cos(orbitalAngleRad)
    val perpY = sin(orbitalAngleRad)

    val t = ((particle.phaseOffset + elapsedSec * particle.speed + homePageNorm * 0.045f * invZ) % 1f + 1f) % 1f
    val edgeFade = smoothStepAsteroid(0f, 0.09f, t) * smoothStepAsteroid(1f, 0.91f, t)

    val streamLen = sqrt(canvasWidthPx * canvasWidthPx + canvasHeightPx * canvasHeightPx) * 1.15f
    val alongPx = (t - 0.5f) * streamLen
    val laneSpanPx = minDim * 0.27f

    val originX = canvasWidthPx * (0.47f - homePageNorm * 0.045f)
    val originY = canvasHeightPx * (0.50f - drawerProgress * 0.03f)

    // 3D perspective shift: closer particles move strongly with sensor tilt, distant particles subtly
    val tiltParallaxX = tiltX * 28f * densityPx * invZ
    val tiltParallaxY = tiltY * 22f * densityPx * invZ

    val sx = originX + (dirX * alongPx + perpX * (particle.laneFraction * laneSpanPx)) * invZ.coerceAtMost(1.25f) + tiltParallaxX
    val sy = originY + (dirY * alongPx + perpY * (particle.laneFraction * laneSpanPx)) * invZ.coerceAtMost(1.25f) + tiltParallaxY
    val sizePx = (particle.baseSizeDp * densityPx * invZ).coerceAtLeast(4f)
    val tumbleY = 0.78f + 0.22f * cos(particle.tumblePhase + elapsedSec * particle.tumbleSpeedRad)

    return ProjectedAsteroid3D(
        particle = particle,
        screenX = sx,
        screenY = sy,
        projectedSizePx = sizePx,
        invZ = invZ,
        edgeFade = edgeFade,
        tumbleForeshortenY = tumbleY
    )
}

/**
 * Dedicated Home Screen-only Canvas 3D asteroid particle system responding smoothly to device tilt sensors.
 * Reads animation/tilt providers strictly inside DrawScope for zero Compose recomposition overhead.
 */
@Composable
fun HomeAsteroidParticleCanvas(
    visibilityAlpha: Float = 1f,
    qualityMode: MoonQualityMode,
    homePageProgress: Float = 0f,
    drawerProgress: Float = 0f,
    tiltX: Float = 0f,
    tiltY: Float = 0f,
    orbitalAngleRad: Float = 0.28f,
    visibilityAlphaProvider: (() -> Float)? = null,
    homePageProgressProvider: (() -> Float)? = null,
    drawerProgressProvider: (() -> Float)? = null,
    tiltProvider: (() -> Offset)? = null,
    modifier: Modifier = Modifier
) {
    if (visibilityAlphaProvider == null && visibilityAlpha <= 0.01f) return

    val qualityTier = when (qualityMode) {
        MoonQualityMode.LOW -> 0
        MoonQualityMode.MEDIUM -> 1
        MoonQualityMode.HIGH -> 2
    }
    val spriteSizePx = when (qualityMode) {
        MoonQualityMode.LOW -> 52
        MoonQualityMode.MEDIUM -> 72
        MoonQualityMode.HIGH -> 96
    }

    val asteroidSprites by produceState<List<ImageBitmap>>(
        initialValue = emptyList(),
        key1 = spriteSizePx
    ) {
        value = SaturnAsteroidSpriteCache.getOrCreate(sizePx = spriteSizePx)
    }

    val elapsedSecState = remember { mutableFloatStateOf(0f) }
    val targetFps = when (qualityMode) {
        MoonQualityMode.LOW -> 24L
        MoonQualityMode.MEDIUM -> 36L
        MoonQualityMode.HIGH -> 48L
    }
    LaunchedEffect(targetFps) {
        val minInterval = 1_000_000_000L / targetFps
        var lastTick = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastTick == 0L) lastTick = frameNanos
                if (frameNanos - lastTick >= minInterval) {
                    val dt = ((frameNanos - lastTick).toDouble() / 1_000_000_000.0)
                        .toFloat()
                        .coerceIn(0f, 0.08f)
                    elapsedSecState.floatValue += dt
                    lastTick = frameNanos
                }
            }
        }
    }

    val density = LocalDensity.current
    val sortedBuffer = remember { ArrayList<ProjectedAsteroid3D>(HOME_ASTEROID_3D_FIELD.size) }
    val densityPx = density.density
    val drawFilter = if (qualityTier >= 1) FilterQuality.Medium else FilterQuality.Low

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .testTag("home_asteroid_3d_canvas")
    ) {
        val visAlpha = (visibilityAlphaProvider?.invoke() ?: visibilityAlpha).coerceIn(0f, 1f)
        if (visAlpha <= 0.01f || asteroidSprites.isEmpty()) return@Canvas

        val elapsed = elapsedSecState.floatValue
        val pageNorm = ((homePageProgressProvider?.invoke() ?: homePageProgress) - 0.5f).coerceIn(-1.5f, 3.5f)
        val drawerP = (drawerProgressProvider?.invoke() ?: drawerProgress).coerceIn(0f, 1f)
        val tilt = tiltProvider?.invoke()
        val tx = tilt?.x ?: tiltX
        val ty = tilt?.y ?: tiltY

        sortedBuffer.clear()
        for (spec in HOME_ASTEROID_3D_FIELD) {
            if (spec.tierMinQuality > qualityTier) continue
            sortedBuffer.add(
                projectAsteroid3D(
                    particle = spec,
                    canvasWidthPx = size.width,
                    canvasHeightPx = size.height,
                    densityPx = densityPx,
                    elapsedSec = elapsed,
                    homePageNorm = pageNorm,
                    drawerProgress = drawerP,
                    tiltX = tx,
                    tiltY = ty,
                    orbitalAngleRad = orbitalAngleRad
                )
            )
        }
        // Painter's algorithm: far (large depthZ) to near (small depthZ)
        sortedBuffer.sortByDescending { it.particle.depthZ }

        for (proj in sortedBuffer) {
            drawProjectedAsteroid(
                proj = proj,
                sprites = asteroidSprites,
                visibilityAlpha = visAlpha,
                elapsedSec = elapsed,
                qualityTier = qualityTier,
                drawFilter = drawFilter
            )
        }
    }
}

private fun DrawScope.drawProjectedAsteroid(
    proj: ProjectedAsteroid3D,
    sprites: List<ImageBitmap>,
    visibilityAlpha: Float,
    elapsedSec: Float,
    qualityTier: Int,
    drawFilter: FilterQuality
) {
    val px = proj.screenX
    val py = proj.screenY
    if (px < -160f || px > size.width + 160f || py < -160f || py > size.height + 160f) return

    val spec = proj.particle
    val sprite = sprites[spec.spriteIndex % sprites.size]
    val drawW = proj.projectedSizePx.roundToInt().coerceAtLeast(4)
    val drawH = (proj.projectedSizePx * proj.tumbleForeshortenY).roundToInt().coerceAtLeast(4)
    val depthFog = (1.12f - (spec.depthZ - 0.55f) * 0.24f).coerceIn(0.55f, 1f)
    val finalAlpha = (spec.alpha * visibilityAlpha * proj.edgeFade * depthFog).coerceIn(0f, 1f)
    if (finalAlpha <= 0.01f) return

    // Soft cast shadow beneath near/mid asteroids on Medium/High tiers (zero per-frame Brush allocation)
    if (qualityTier >= 1 && spec.depthZ <= 1.25f) {
        val shadowOffset = drawW * (if (spec.depthZ < 0.75f) 0.22f else 0.14f)
        val sc = Offset(px + shadowOffset, py - shadowOffset * 0.65f)
        drawCircle(
            color = Color.Black.copy(alpha = 0.18f * finalAlpha),
            radius = drawW * 0.56f,
            center = sc
        )
        drawCircle(
            color = Color.Black.copy(alpha = 0.20f * finalAlpha),
            radius = drawW * 0.36f,
            center = sc
        )
    }

    val spinDeg = spec.spinOffsetDeg + elapsedSec * spec.spinDegPerSec
    withTransform({
        translate(left = px, top = py)
        rotate(degrees = spinDeg, pivot = Offset.Zero)
    }) {
        drawImage(
            image = sprite,
            srcOffset = IntOffset.Zero,
            srcSize = IntSize(sprite.width, sprite.height),
            dstOffset = IntOffset(-drawW / 2, -drawH / 2),
            dstSize = IntSize(drawW, drawH),
            alpha = finalAlpha,
            filterQuality = drawFilter
        )
    }
}
