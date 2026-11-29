package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.util.lerp
import com.example.ui.customization.MoonQualityMode
import com.example.ui.customization.SuperWallpaperTimeMood
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

private fun saturnSmoothStep(edge0: Float, edge1: Float, x: Float): Float {
    val t = ((x - edge0) / (edge1 - edge0).coerceAtLeast(0.0001f)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

private data class AsteroidParticleSpec(
    val laneFraction: Float,   // perpendicular spread across the diagonal ring corridor (-1f..1f)
    val phaseOffset: Float,    // initial progress along visible stream (0f..1f)
    val speed: Float,          // orbital cycles per second along stream
    val sizeDp: Float,         // physical diameter in dp
    val spinDegPerSec: Float,  // slow 3D tumbling speed
    val spinOffsetDeg: Float,
    val spriteIndex: Int,
    val alpha: Float,
    val depthLayer: Int,       // 0 = fine background ring pebble, 1 = mid cluster rock, 2 = hero 3D boulder
    val tierMinQuality: Int    // 0 = Low+, 1 = Med+, 2 = High only
)

// 58 asteroids in 3 parallax depth layers, carefully distributed along the visible diagonal ring belt
private val SATURN_ASTEROID_BELT: List<AsteroidParticleSpec> = buildList {
    fun pseudoRand(seed: Int): Float {
        val v = sin(seed * 12.9898 + 78.233) * 43758.5453
        return (v - floor(v)).toFloat()
    }

    // 4 Hero foreground sculpted 3D boulders (matching the dramatic foreground rocks on Home Screen)
    add(AsteroidParticleSpec(laneFraction = 0.08f, phaseOffset = 0.68f, speed = 0.017f, sizeDp = 56f, spinDegPerSec = 4.2f, spinOffsetDeg = 18f, spriteIndex = 0, alpha = 1.0f, depthLayer = 2, tierMinQuality = 0))
    add(AsteroidParticleSpec(laneFraction = -0.14f, phaseOffset = 0.44f, speed = 0.015f, sizeDp = 38f, spinDegPerSec = -5.1f, spinOffsetDeg = 128f, spriteIndex = 1, alpha = 0.98f, depthLayer = 2, tierMinQuality = 0))
    add(AsteroidParticleSpec(laneFraction = -0.34f, phaseOffset = 0.27f, speed = 0.016f, sizeDp = 32f, spinDegPerSec = 6.0f, spinOffsetDeg = 240f, spriteIndex = 2, alpha = 0.97f, depthLayer = 2, tierMinQuality = 0))
    add(AsteroidParticleSpec(laneFraction = 0.24f, phaseOffset = 0.56f, speed = 0.018f, sizeDp = 28f, spinDegPerSec = -4.6f, spinOffsetDeg = 74f, spriteIndex = 3, alpha = 0.97f, depthLayer = 2, tierMinQuality = 1))

    // 18 Midground fractured boulders clustered across the center and flanks of the ring plane
    for (i in 0 until 18) {
        val r0 = pseudoRand(i * 13 + 3)
        val r1 = pseudoRand(i * 29 + 7)
        val r2 = pseudoRand(i * 47 + 11)
        val r3 = pseudoRand(i * 61 + 19)
        add(
            AsteroidParticleSpec(
                laneFraction = (r0 * 2f - 1f) * 0.78f,
                phaseOffset = 0.16f + r1 * 0.68f, // concentrated through visible screen area
                speed = 0.012f + r2 * 0.013f,
                sizeDp = 13f + r3 * 13f,
                spinDegPerSec = (r0 - 0.5f) * 14f,
                spinOffsetDeg = r2 * 360f,
                spriteIndex = (i + 4) % 12,
                alpha = 0.90f + r1 * 0.10f,
                depthLayer = 1,
                tierMinQuality = if (i < 10) 0 else if (i < 15) 1 else 2
            )
        )
    }

    // 36 Fine & sub-chunk ring debris stones adding physical depth across the diagonal belt
    for (i in 0 until 36) {
        val r0 = pseudoRand(i * 17 + 5)
        val r1 = pseudoRand(i * 31 + 13)
        val r2 = pseudoRand(i * 53 + 23)
        val r3 = pseudoRand(i * 71 + 29)
        add(
            AsteroidParticleSpec(
                laneFraction = (r0 * 2f - 1f) * 1.05f,
                phaseOffset = 0.08f + r1 * 0.84f,
                speed = 0.009f + r2 * 0.016f,
                sizeDp = 4.5f + r3 * 7.5f,
                spinDegPerSec = (r0 - 0.5f) * 18f,
                spinOffsetDeg = r3 * 360f,
                spriteIndex = i % 12,
                alpha = 0.72f + r2 * 0.25f,
                depthLayer = 0,
                tierMinQuality = if (i < 10) 0 else if (i < 22) 1 else 2
            )
        )
    }
}

internal object SaturnAsteroidSpriteCache {
    private val cachedBySize = java.util.concurrent.ConcurrentHashMap<Int, List<ImageBitmap>>()

    suspend fun getOrCreate(sizePx: Int = 144): List<ImageBitmap> {
        cachedBySize[sizePx]?.let { return it }
        val generated = withContext(Dispatchers.Default) {
            generateSaturnAsteroidBitmaps(count = 12, sizePx = sizePx).map { it.asImageBitmap() }
        }
        cachedBySize[sizePx] = generated
        return generated
    }
}

private fun smax(a: Float, b: Float, k: Float): Float {
    val h = max(k - abs(a - b), 0f) / k
    return max(a, b) + h * h * k * 0.25f
}

/**
 * Generates true 3D ray-traced polyhedral rocky asteroid Bitmaps on a background thread.
 * Uses 3D triaxial ellipsoids carved by angular cleavage planes, concave impact craters,
 * 3D surface normals, ray-marched self-shadowing, crevice AO, and emerald planetshine bounce.
 */
internal fun generateSaturnAsteroidBitmaps(count: Int = 12, sizePx: Int = 144): List<Bitmap> {
    val result = ArrayList<Bitmap>(count)
    // Sunlight matching Saturn's sunlit left-lower-front horizon
    val lxRaw = -0.58f
    val lyRaw = 0.42f
    val lzRaw = 0.69f
    val lNorm = sqrt(lxRaw * lxRaw + lyRaw * lyRaw + lzRaw * lzRaw)
    val lx = lxRaw / lNorm
    val ly = lyRaw / lNorm
    val lz = lzRaw / lNorm

    // Bounce planetshine from Saturn's emerald globe (upper-right / behind-right)
    val bx = 0.52f
    val by = -0.45f
    val bz = 0.72f

    val half = sizePx * 0.5f
    val invScale = 1f / (half * 0.80f)

    // Precompute cleavage plane normals & crater centers for each asteroid
    val planeCount = 6
    val craterCount = 5

    for (idx in 0 until count) {
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(sizePx * sizePx)
        val seed = (idx + 1) * 41.37f

        val sx = 0.78f + 0.34f * ((sin(seed * 1.9).toFloat() + 1f) * 0.5f)
        val sy = 0.64f + 0.36f * ((cos(seed * 2.3).toFloat() + 1f) * 0.5f)
        val sz = 0.72f + 0.32f * ((sin(seed * 3.1 + 1.2).toFloat() + 1f) * 0.5f)

        val rotA = seed * 0.53f
        val rotB = seed * 0.87f
        val ca = cos(rotA)
        val sa = sin(rotA)
        val cb = cos(rotB)
        val sb = sin(rotB)

        val pnx = FloatArray(planeCount)
        val pny = FloatArray(planeCount)
        val pnz = FloatArray(planeCount)
        val pd = FloatArray(planeCount)
        for (p in 0 until planeCount) {
            val a1 = seed * 0.7f + p * 1.93f
            val a2 = seed * 1.1f + p * 2.41f
            val vx = cos(a1) * cos(a2)
            val vy = sin(a1) * cos(a2)
            val vz = sin(a2)
            val len = sqrt(vx * vx + vy * vy + vz * vz).coerceAtLeast(0.001f)
            pnx[p] = vx / len
            pny[p] = vy / len
            pnz[p] = vz / len
            pd[p] = 0.52f + 0.20f * ((sin((seed + p * 17).toDouble()).toFloat() + 1f) * 0.5f)
        }

        val cxArr = FloatArray(craterCount)
        val cyArr = FloatArray(craterCount)
        val czArr = FloatArray(craterCount)
        val crArr = FloatArray(craterCount)
        for (c in 0 until craterCount) {
            val a1 = seed * 1.3f + c * 2.17f + 0.8f
            val a2 = seed * 0.9f + c * 1.47f - 0.5f
            val vx = cos(a1) * cos(a2)
            val vy = sin(a1) * cos(a2)
            val vz = abs(sin(a2)) * 0.85f + 0.12f
            val len = sqrt(vx * vx + vy * vy + vz * vz).coerceAtLeast(0.001f)
            cxArr[c] = (vx / len) * sx * 0.92f
            cyArr[c] = (vy / len) * sy * 0.92f
            czArr[c] = (vz / len) * sz * 0.92f
            crArr[c] = 0.16f + 0.12f * ((cos((seed + c * 29).toDouble()).toFloat() + 1f) * 0.5f)
        }

        val phaseX = seed * 0.43f
        val phaseY = seed * 0.71f

        fun rockSdf(wx: Float, wy: Float, wz: Float): Float {
            // Rotate into asteroid local space
            val rx = wx * ca + wz * sa
            val rz0 = -wx * sa + wz * ca
            val ry = wy * cb - rz0 * sb
            val rz = wy * sb + rz0 * cb

            // Triaxial ellipsoid core
            val ex = rx / sx
            val ey = ry / sy
            val ez = rz / sz
            var d = (sqrt(ex * ex + ey * ey + ez * ez) - 0.90f) * min(sx, min(sy, sz))

            // Sharp angular mineral cleavage planes (gives jagged 3D rock facets)
            for (p in 0 until planeCount) {
                val planeD = (rx * pnx[p] + ry * pny[p] + rz * pnz[p]) - pd[p]
                d = smax(d, planeD, 0.055f)
            }

            // Jagged rocky ridge displacement
            val ridge = abs(sin(rx * 5.2f + phaseX) * cos(ry * 4.9f - phaseY) * sin(rz * 5.5f + phaseX))
            val fineCrag = sin(rx * 13.5f + ry * 9.0f) * cos(rz * 12.0f - phaseY)
            d += (ridge - 0.35f) * 0.075f + fineCrag * 0.018f

            // True 3D carved impact craters
            for (c in 0 until craterCount) {
                val dx = rx - cxArr[c]
                val dy = ry - cyArr[c]
                val dz = rz - czArr[c]
                val cd = sqrt(dx * dx + dy * dy + dz * dz)
                val craterSphere = crArr[c] - cd
                d = smax(d, craterSphere, 0.032f)
            }
            return d
        }

        for (y in 0 until sizePx) {
            val ny = (y - half) * invScale
            for (x in 0 until sizePx) {
                val nx = (x - half) * invScale
                val r2 = nx * nx + ny * ny
                if (r2 > 0.96f) continue

                // Sphere-trace along -Z from front bounding shell
                var t = 1.05f - sqrt(max(0.98f - r2, 0f))
                val maxT = 2.05f
                var hit = false
                var minD = 999f
                var dist = 0f

                for (step in 0 until 12) {
                    val pz = 1.05f - t
                    dist = rockSdf(nx, ny, pz)
                    if (dist < minD) minD = dist
                    if (dist < 0.0055f) {
                        hit = true
                        break
                    }
                    t += max(dist * 0.94f, 0.015f)
                    if (t > maxT) break
                }

                if (!hit && minD > 0.028f) continue

                val hitZ = 1.05f - t
                val alphaCov = if (hit) 1f else ((0.028f - minD) / 0.028f).coerceIn(0f, 1f)

                // Tetrahedron central-difference 3D surface normal
                val eps = 0.012f
                val d1 = rockSdf(nx + eps, ny - eps, hitZ - eps)
                val d2 = rockSdf(nx - eps, ny - eps, hitZ + eps)
                val d3 = rockSdf(nx - eps, ny + eps, hitZ - eps)
                val d4 = rockSdf(nx + eps, ny + eps, hitZ + eps)
                val gx = d1 - d2 - d3 + d4
                val gy = -d1 - d2 + d3 + d4
                val gz = -d1 + d2 - d3 + d4
                val gLen = sqrt(gx * gx + gy * gy + gz * gz).coerceAtLeast(0.0001f)
                val normX = gx / gLen
                val normY = gy / gLen
                val normZ = gz / gLen

                // Real 3D self-shadowing along ray toward Sun (crisp ridge shadows inside craters!)
                var shadow = 1.0f
                val ndlRaw = normX * lx + normY * ly + normZ * lz
                if (ndlRaw > 0.02f) {
                    var st = 0.048f
                    for (sStep in 0 until 4) {
                        val sd = rockSdf(nx + lx * st, ny + ly * st, hitZ + lz * st)
                        if (sd < 0f) {
                            shadow = 0.14f
                            break
                        }
                        shadow = min(shadow, (8.5f * sd / st).coerceIn(0.18f, 1.0f))
                        st += 0.105f
                    }
                } else {
                    shadow = 0.12f
                }

                // Local crevice Ambient Occlusion (darkens crater bottoms & fractured grooves)
                val aoSample = rockSdf(nx + normX * 0.11f, ny + normY * 0.11f, hitZ + normZ * 0.11f)
                val ao = (0.36f + 0.64f * (aoSample / 0.11f).coerceIn(0f, 1f)).coerceIn(0.28f, 1.0f)

                // Micro-grain mineral regolith texture
                val grain = 0.86f + 0.28f * ((sin(nx * 39f + hitZ * 29f + seed) * cos(ny * 43f - hitZ * 31f) + 1f) * 0.5f)
                val ndl = ndlRaw.coerceIn(0f, 1f) * shadow
                val bounce = (normX * bx + normY * by + normZ * bz).coerceIn(0f, 1f)
                val rim = (1f - normZ.coerceIn(0f, 1f)).pow(2.4f) * ndlRaw.coerceIn(0f, 1f)
                val spec = ndl.pow(8f) * 0.26f

                // Photorealistic chondrite/silicate asteroid palette:
                // Deep obsidian basalt shadows + dusty olive-limestone sunlit faces + cyan-emerald Saturn bounce
                val albedoR = 0.58f * grain
                val albedoG = 0.66f * grain
                val albedoB = 0.59f * grain

                val rCol = (albedoR * (0.045f + ndl * 1.18f) * ao + spec + bounce * 0.06f + rim * 0.26f).coerceIn(0f, 1f)
                val gCol = (albedoG * (0.060f + ndl * 1.24f) * ao + spec * 1.05f + bounce * 0.18f + rim * 0.34f).coerceIn(0f, 1f)
                val bCol = (albedoB * (0.055f + ndl * 1.12f) * ao + spec * 0.96f + bounce * 0.16f + rim * 0.30f).coerceIn(0f, 1f)

                pixels[y * sizePx + x] = AndroidColor.argb(
                    (alphaCov * 255f).roundToInt().coerceIn(0, 255),
                    (rCol * 255f).roundToInt().coerceIn(0, 255),
                    (gCol * 255f).roundToInt().coerceIn(0, 255),
                    (bCol * 255f).roundToInt().coerceIn(0, 255)
                )
            }
        }
        bmp.setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
        result.add(bmp)
    }
    return result
}

private const val SATURN_EMERALD_AGSL_SRC = """
uniform float2 uRes;
uniform float3 uGeom;
uniform float3 uAngles;
uniform float3 uLightDir;
uniform float3 uRingNormal;
uniform float4 uMoodAndVis;
uniform float uQuality;

float hash31(float3 p) {
    p = fract(p * 0.1031);
    p += dot(p, p.yzx + 33.33);
    return fract((p.x + p.y) * p.z);
}

float noise3(float3 x) {
    float3 i = floor(x);
    float3 f = fract(x);
    f = f * f * (3.0 - 2.0 * f);
    float n000 = hash31(i + float3(0.0, 0.0, 0.0));
    float n100 = hash31(i + float3(1.0, 0.0, 0.0));
    float n010 = hash31(i + float3(0.0, 1.0, 0.0));
    float n110 = hash31(i + float3(1.0, 1.0, 0.0));
    float n001 = hash31(i + float3(0.0, 0.0, 1.0));
    float n101 = hash31(i + float3(1.0, 0.0, 1.0));
    float n011 = hash31(i + float3(0.0, 1.0, 1.0));
    float n111 = hash31(i + float3(1.0, 1.0, 1.0));
    return mix(
        mix(mix(n000, n100, f.x), mix(n010, n110, f.x), f.y),
        mix(mix(n001, n101, f.x), mix(n011, n111, f.x), f.y),
        f.z
    );
}

float fbm2(float3 p) {
    return (0.58 * noise3(p) + 0.34 * noise3(p * 2.31 + float3(1.7, 2.3, 1.1))) * 1.087;
}

float fbm3(float3 p) {
    float v = 0.50 * noise3(p);
    p = p * 2.22 + float3(1.7, 2.3, 1.1);
    v += 0.31 * noise3(p);
    p = p * 2.27 + float3(3.1, 1.4, 2.7);
    v += 0.19 * noise3(p);
    return v;
}

float hash21(float2 p) {
    float3 p3 = fract(float3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

float starLayer(float2 uv, float scale, float timeSec, float seedOffset, float densityThreshold) {
    float2 gv = uv * scale;
    float2 id = floor(gv);
    float2 f = fract(gv) - 0.5;
    float rnd = hash21(id + seedOffset);
    if (rnd < densityThreshold) return 0.0;
    float2 jitter = float2(hash21(id + 11.3 + seedOffset), hash21(id + 27.9 + seedOffset)) - 0.5;
    float d = length(f - jitter * 0.56);
    float twinkle = 0.62 + 0.38 * sin(timeSec * (1.1 + rnd * 1.6) + rnd * 62.8);
    return smoothstep(0.052, 0.008, d) * twinkle;
}

float3 rotateSphere(float3 v, float yaw, float pitch) {
    float cy = cos(yaw);
    float sy = sin(yaw);
    float3 ry = float3(v.x * cy + v.z * sy, v.y, -v.x * sy + v.z * cy);
    float cp = cos(pitch);
    float sp = sin(pitch);
    return float3(ry.x, ry.y * cp - ry.z * sp, ry.y * sp + ry.z * cp);
}

// Unified Emerald / Jade / Pistachio-Gold Saturn Ring Sampler across AOD, Lock Screen, and Home Screen
float4 saturnRingSample(float rr, float swirl, float radialClump, float flyEase, float quality) {
    if (rr < 1.24 || rr > 2.52) return float4(0.0);

    float fine = 0.5 + 0.5 * sin(rr * 118.0 + sin(rr * 39.0) * 1.6 + swirl * 0.6);
    float ultraFine = (quality > 1.5) ? (0.5 + 0.5 * sin(rr * 265.0 + cos(rr * 73.0) * 1.9 + radialClump * 0.5)) : fine;
    float macro = 0.5 + 0.5 * sin(rr * 26.0 + sin(rr * 11.0) * 0.9);
    float med = 0.5 + 0.5 * cos(rr * 59.0);

    float3 mintIvory = float3(0.84, 0.91, 0.72);
    float3 jadeGreen = float3(0.39, 0.64, 0.52);
    float3 oliveGold = float3(0.68, 0.76, 0.49);
    float3 deepSage = float3(0.16, 0.34, 0.30);
    float3 cyanMist = float3(0.42, 0.78, 0.76);

    float alpha = 0.0;
    float3 col = jadeGreen;
    float glint = 0.0;

    if (rr < 1.50) {
        // C-Ring (smoky inner emerald-cyan haze)
        alpha = smoothstep(1.24, 1.33, rr) * (0.20 + 0.22 * fine);
        col = mix(deepSage, cyanMist * 0.72, macro * 0.55);
    } else if (rr < 1.94) {
        // Dense B-Ring (vivid emerald, olive-gold, and mint-cream ringlets)
        alpha = 0.82 + 0.16 * mix(fine, ultraFine, 0.5);
        col = mix(jadeGreen, mintIvory, smoothstep(0.20, 0.85, macro * 0.62 + ultraFine * 0.38));
        col = mix(col, oliveGold, smoothstep(0.42, 0.92, med) * 0.48);
        col = mix(col, deepSage, smoothstep(0.70, 0.98, 1.0 - fine) * 0.44);
        if (quality > 1.5) {
            glint = pow(ultraFine * (0.5 + 0.5 * radialClump), 6.0) * 0.14;
        }
    } else if (rr < 2.02) {
        // Crisp Cassini Division gap
        alpha = 0.04;
        col = float3(0.04, 0.09, 0.08);
    } else if (rr < 2.41) {
        // A-Ring with Encke & Keeler gaps
        float outerEdge = smoothstep(2.41, 2.36, rr);
        float encke = 1.0 - smoothstep(0.015, 0.0, abs(rr - 2.24)) * 0.90;
        float keeler = 1.0 - smoothstep(0.008, 0.0, abs(rr - 2.36)) * 0.82;
        alpha = (0.62 + 0.24 * mix(fine, ultraFine, 0.45)) * outerEdge * encke * keeler;
        col = mix(deepSage, jadeGreen, 0.42 + 0.48 * macro);
        col = mix(col, mintIvory, smoothstep(0.56, 0.94, ultraFine) * 0.52);
        col = mix(col, oliveGold, smoothstep(0.65, 0.96, med) * 0.24);
        if (quality > 1.5) {
            glint = pow(ultraFine * (0.5 + 0.5 * radialClump), 7.0) * 0.11;
        }
    } else {
        // Outer wispy F-Ring
        float fBand = smoothstep(0.032, 0.0, abs(rr - 2.48));
        alpha = fBand * mix(0.28, 0.48, flyEase);
        col = mix(mintIvory, cyanMist, 0.45);
    }

    return float4(col + glint, clamp(alpha, 0.0, 0.96));
}

half4 main(float2 fragCoord) {
    float2 center = uGeom.xy;
    float rad = max(uGeom.z, 1.0);
    float yaw = uAngles.x;
    float pitch = uAngles.y;
    float timeSec = uAngles.z;
    float moodId = uMoodAndVis.x;
    float visAlpha = uMoodAndVis.y;
    float wakeEase = clamp(uMoodAndVis.z, 0.0, 1.0);
    float flyEase = clamp(uMoodAndVis.w, 0.0, 1.0);

    float2 rel = (fragCoord - center) / rad;
    float r2 = dot(rel, rel);
    float rDist = sqrt(r2);

    // Stars: strictly hidden on AOD (wakeEase == 0), crisp sparse starfield on Lock Screen & soft backdrop on Home
    float starVis = smoothstep(0.06, 0.78, wakeEase) * mix(1.0, 0.48, flyEase);
    float stars = 0.0;
    if (starVis > 0.005) {
        float toAod = 1.0 - wakeEase;
        float2 starShift = float2(0.24 * toAod, 0.34 * toAod) - float2(yaw * 0.018, pitch * 0.012);
        float2 starUv = (fragCoord / max(uRes.x, 1.0)) - starShift;
        stars = (starLayer(starUv, 14.0, timeSec, 1.0, 0.962) * 0.95
               + starLayer(starUv + float2(0.37, 0.19), 26.0, timeSec * 1.15, 7.0, 0.968) * 0.65) * starVis;
    }
    float3 spaceCol = float3(stars * 0.86, stars * 0.96, stars * 0.93);

    float3 rN = normalize(uRingNormal);
    float rNz = (abs(rN.z) > 0.08) ? rN.z : 0.08;
    float zRing = -(rel.x * rN.x + rel.y * rN.y) / rNz;
    float3 ringPos = float3(rel.x, rel.y, zRing);
    float ringR2 = dot(ringPos, ringPos);

    float3 outCol = spaceCol;
    bool hitSphere = r2 < 1.0;
    float zSph = hitSphere ? sqrt(max(1.0 - r2, 0.0)) : -10.0;

    // External cyan-emerald Rayleigh atmospheric shell halo hugging the sunlit limb
    if (!hitSphere && rDist < 1.085) {
        float2 limbDir = normalize(rel + float2(1e-4, 1e-4));
        float limbDot = dot(float3(limbDir.x, limbDir.y, 0.08), uLightDir);
        float sunGate = smoothstep(-0.32, 0.35, limbDot);
        float halo = exp(-(rDist - 1.0) * 42.0) * smoothstep(1.085, 1.0, rDist) * sunGate;
        float3 haloCol = mix(float3(0.22, 0.78, 0.88), float3(0.40, 0.88, 0.72), clamp(limbDot, 0.0, 1.0));
        outCol += haloCol * halo * (0.42 + 0.16 * flyEase);
    }

    if (hitSphere) {
        float3 viewNorm = float3(rel.x, rel.y, zSph);
        float3 sp = normalize(rotateSphere(viewNorm, yaw, pitch));
        float macroNdl = dot(viewNorm, uLightDir);
        float terminatorMask = smoothstep(-0.22, 0.38, macroNdl);

        // Cloud bands seamlessly aligned with Saturn's equatorial plane at every stage (AOD, Lock, Home)
        float lat = dot(viewNorm, rN);
        float turb = (uQuality > 1.5)
            ? fbm3(sp * float3(3.2, 16.0, 3.2) + float3(0.0, timeSec * 0.008, 0.0))
            : ((uQuality > 0.5)
                ? fbm2(sp * float3(2.9, 14.0, 2.9))
                : noise3(sp * float3(2.8, 11.0, 2.8)));

        float shear = (uQuality > 1.5 && terminatorMask > 0.01)
            ? fbm2(sp * float3(7.5, 22.0, 7.5) + float3(turb * 1.9, lat * 4.0, -turb * 1.4))
            : noise3(sp * float3(7.5, 22.0, 7.5) + float3(turb * 1.4));

        float bandCoord = lat * 16.5 + (turb - 0.5) * 1.35 + (shear - 0.5) * 0.55;
        float macroZone = 0.5 + 0.5 * sin(bandCoord + cos(bandCoord * 0.42) * 0.70);
        float fineStreaks = 0.5 + 0.5 * sin(lat * 44.0 + (shear - 0.5) * 3.1);
        float stormOval = (uQuality > 1.5)
            ? smoothstep(0.66, 0.90, shear) * smoothstep(0.15, 0.75, abs(lat))
            : smoothstep(0.68, 0.90, shear) * 0.5;

        // Unified Emerald / Jade / Olive / Pistachio-Cream Palette across AOD, Lock Screen, and Home Screen
        float3 emeraldBelt = float3(0.15, 0.42, 0.34);
        float3 jadeMid = float3(0.32, 0.62, 0.46);
        float3 oliveStreak = float3(0.56, 0.69, 0.42);
        float3 pistachioCream = float3(0.85, 0.93, 0.75);
        float3 polarTeal = float3(0.08, 0.27, 0.27);

        if (moodId > 0.5 && moodId < 1.5) {
            oliveStreak = float3(0.74, 0.72, 0.44);
            pistachioCream = float3(0.92, 0.91, 0.72);
        } else if (moodId > 1.5) {
            emeraldBelt = float3(0.13, 0.38, 0.33);
            polarTeal = float3(0.06, 0.22, 0.24);
        }

        float3 alb = mix(emeraldBelt, jadeMid, smoothstep(0.12, 0.88, macroZone));
        alb = mix(alb, oliveStreak, smoothstep(0.45, 0.88, sin(lat * 9.5 + turb) * 0.5 + 0.5) * 0.48);
        alb = mix(alb, pistachioCream, smoothstep(0.52, 0.94, macroZone * 0.72 + fineStreaks * 0.28) * 0.74);
        alb = mix(alb, pistachioCream * 1.06, stormOval * 0.28);
        alb = mix(alb, polarTeal, smoothstep(0.66, 0.94, abs(lat)) * 0.88);

        // True 3D cloud-deck normal relief on sunlit High / Ultra 3D pixels only
        float3 shadingNorm = viewNorm;
        if (uQuality > 1.5 && terminatorMask > 0.01) {
            float3 tangentU = normalize(cross(float3(0.0, 1.0, 0.0), rN) + float3(0.001, 0.0, 0.0));
            float h0 = macroZone * 0.55 + shear * 0.45;
            float hV = 0.5 + 0.5 * sin((lat + 0.025) * 16.5 + (turb - 0.5) * 1.35);
            float bumpLat = (hV - h0) * 0.32;
            float bumpLon = (noise3((sp + float3(0.02, 0.0, 0.0)) * 11.0) - noise3(sp * 11.0)) * 0.26;
            shadingNorm = normalize(viewNorm - rN * bumpLat - tangentU * bumpLon);
        }

        // Cast ring shadow onto Saturn's lit globe only (skip shadow trace on deep night pixels)
        float ringCastShadow = 1.0;
        if (terminatorMask > 0.005) {
            float lDotN = dot(uLightDir, rN);
            if (abs(lDotN) > 0.04) {
                float tHit = -dot(viewNorm, rN) / lDotN;
                if (tHit > 0.0) {
                    float3 hitP = viewNorm + uLightDir * tHit;
                    float4 castSample = saturnRingSample(length(hitP), 0.0, 0.0, flyEase, uQuality);
                    ringCastShadow = 1.0 - castSample.a * 0.64;
                }
            }
        }

        float ndl = dot(shadingNorm, uLightDir);
        float litVal = terminatorMask * (0.14 + 0.94 * pow(clamp(ndl * 0.55 + 0.45, 0.0, 1.0), 1.35)) * ringCastShadow;

        float limbDark = pow(max(viewNorm.z, 0.05), mix(0.32, 0.26, flyEase));
        float fresnel = 1.0 - max(viewNorm.z, 0.0);
        float horizonCyan = pow(fresnel, 4.4) * smoothstep(-0.26, 0.42, macroNdl) * mix(0.56, 0.68, flyEase);
        float twilightRim = pow(fresnel, 2.8) * smoothstep(-0.30, 0.08, macroNdl) * smoothstep(0.45, -0.05, macroNdl) * 0.22;
        float3 atmoCol = mix(float3(0.24, 0.80, 0.90), float3(0.46, 0.91, 0.74), clamp(macroNdl, 0.0, 1.0));

        float3 sphCol = alb * (0.015 + litVal * limbDark * 1.08) + atmoCol * (horizonCyan + twilightRim);
        float edgeAA = smoothstep(1.0, 0.992, rDist);
        outCol = mix(outCol, sphCol, edgeAA);
    }

    // Evaluate rings ONLY inside radial ring band [1.24, 2.52] and unoccluded by the sphere
    if ((!hitSphere || zRing > zSph) && ringR2 >= 1.5376 && ringR2 <= 6.3504) {
        float ringR = sqrt(ringR2);
        float azAngle = atan(ringPos.y, ringPos.x) + timeSec * 0.014;
        float ringSwirl = (uQuality > 0.5) ? sin(azAngle * 3.0 + ringR * 12.0) * 0.5 : 0.0;
        float ringClump = (uQuality > 1.5) ? sin(azAngle * 24.0 + ringR * 48.0) * cos(azAngle * 13.0 - ringR * 22.0) : 0.0;
        float4 ringTex = saturnRingSample(ringR, ringSwirl, ringClump, flyEase, uQuality);

        if (ringTex.a > 0.004) {
            float dotL = dot(ringPos, uLightDir);
            float perp2 = max(ringR2 - dotL * dotL, 0.0);
            float planetShadow = (dotL < 0.0) ? smoothstep(0.92, 1.06, sqrt(perp2)) : 1.0;

            float phaseBoost = (uQuality > 1.5)
                ? (1.0 + 0.16 * pow(clamp(dot(normalize(float3(-ringPos.x, -ringPos.y, 1.0)), uLightDir), 0.0, 1.0), 3.0))
                : 1.0;
            float ringBright = mix(0.05, 1.08 * phaseBoost, planetShadow);
            float3 rCol = ringTex.rgb * ringBright;
            outCol = mix(outCol, rCol, ringTex.a);
        }
    }

    return half4(clamp(outCol * visAlpha, 0.0, 1.0), 1.0);
}
"""

@Composable
fun SaturnSuperWallpaperLayer(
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
    tiltX: Float = 0f,
    tiltY: Float = 0f,
    qualityMode: MoonQualityMode = MoonQualityMode.MEDIUM,
    animateLiveSpin: Boolean = true,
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
    val density = LocalDensity.current
    val elapsedSecState = remember { mutableFloatStateOf(0f) }

    val latestShowingLock by rememberUpdatedState(isShowingLockOrAod)
    val latestQuality by rememberUpdatedState(qualityMode)
    val latestWakeProv by rememberUpdatedState(wakeProgressProvider)
    val latestAodVisProv by rememberUpdatedState(aodVisibilityProvider)
    val latestDragProv by rememberUpdatedState(lockDragFractionProvider)
    val latestFlyProv by rememberUpdatedState(unlockFlyProgressProvider)
    val latestPageProv by rememberUpdatedState(homePageProgressProvider)
    val latestDrawerProv by rememberUpdatedState(drawerProgressProvider)
    val latestLaunchProv by rememberUpdatedState(appLaunchProgressProvider)

    LaunchedEffect(animateLiveSpin) {
        if (!animateLiveSpin) return@LaunchedEffect
        var lastFrameNanos = 0L
        var lastTickNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                val curLock = latestShowingLock
                val curAodVis = if (curLock) (latestAodVisProv?.invoke() ?: aodVisibility).coerceIn(0f, 1f) else 1f
                if (curLock && curAodVis <= 0.005f) {
                    lastFrameNanos = frameNanos
                    lastTickNanos = frameNanos
                    return@withFrameNanos
                }
                if (lastFrameNanos == 0L) {
                    lastFrameNanos = frameNanos
                    lastTickNanos = frameNanos
                    return@withFrameNanos
                }
                val curWake = if (curLock) (latestWakeProv?.invoke() ?: wakeProgress).coerceIn(0f, 1f) else 1f
                val curDrag = if (curLock) (latestDragProv?.invoke() ?: lockDragFraction).coerceIn(0f, 1f) else 0f
                val curFly = (latestFlyProv?.invoke() ?: unlockFlyProgress).coerceIn(0f, 1f)
                val curDrawer = latestDrawerProv?.invoke() ?: drawerProgress
                val curLaunch = latestLaunchProv?.invoke() ?: appLaunchProgress
                val curPage = latestPageProv?.invoke() ?: homePageProgress

                val isTransitioning =
                    (curLock && (curWake in 0.001f..0.999f || curDrag > 0.001f)) ||
                        (!curLock && (curFly in 0.001f..0.999f ||
                            curDrawer > 0.001f ||
                            curLaunch > 0.001f ||
                            abs(curPage - curPage.roundToInt()) > 0.005f))

                val minInterval = when {
                    isTransitioning -> 0L // Full native 60-120fps during swipes & transitions
                    latestQuality == MoonQualityMode.LOW -> 45_000_000L
                    latestQuality == MoonQualityMode.MEDIUM -> 33_000_000L
                    else -> 25_000_000L
                }
                if (frameNanos - lastTickNanos >= minInterval) {
                    val dt = ((frameNanos - lastTickNanos).toDouble() / 1_000_000_000.0)
                        .toFloat()
                        .coerceIn(0f, 0.08f)
                    elapsedSecState.floatValue += dt
                    lastTickNanos = frameNanos
                }
                lastFrameNanos = frameNanos
            }
        }
    }

    val effectiveMood = remember(timeMood) { resolveEffectiveSuperMood(timeMood) }
    val moodId = when (effectiveMood) {
        SuperWallpaperTimeMood.CRISP_DAY, SuperWallpaperTimeMood.AUTO -> 0f
        SuperWallpaperTimeMood.DAWN -> 1f
        SuperWallpaperTimeMood.NIGHT -> 2f
    }

    val runtimeShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(SATURN_EMERALD_AGSL_SRC) }.getOrNull()
        } else {
            null
        }
    }
    val shaderBrush = remember(runtimeShader) {
        runtimeShader?.let { ShaderBrush(it) }
    }
    val fallbackPath = remember { Path() }
    val densityPx = density.density
    val qualityLevel = qualityMode.shaderLevel

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("planetary_super_wallpaper_saturn")
            .graphicsLayer {
                val flyEase = saturnSmoothStep(0f, 1f, (unlockFlyProgressProvider?.invoke() ?: unlockFlyProgress).coerceIn(0f, 1f))
                val elapsed = elapsedSecState.floatValue
                val subtleOrbitalRoll = lerp(0f, -1.8f, flyEase) +
                    sin(elapsed * 0.16f) * lerp(0.25f, 0.90f, flyEase)
                rotationZ = subtleOrbitalRoll
                val overScale = lerp(1.0f, 1.055f, flyEase)
                scaleX = overScale
                scaleY = overScale
            }
    ) {
        val fullW = size.width.coerceAtLeast(1f)
        val fullH = size.height.coerceAtLeast(1f)
        val minDim = minOf(fullW, fullH)

        val stageWake = if (isShowingLockOrAod) (wakeProgressProvider?.invoke() ?: wakeProgress).coerceIn(0f, 1f) else 1f
        val stageFly = (unlockFlyProgressProvider?.invoke() ?: unlockFlyProgress).coerceIn(0f, 1f)
        val effectiveAodVis = if (isShowingLockOrAod) (aodVisibilityProvider?.invoke() ?: aodVisibility).coerceIn(0f, 1f) else 1f
        val interactiveDrag = if (isShowingLockOrAod) (lockDragFractionProvider?.invoke() ?: lockDragFraction).coerceIn(0f, 1f) else 0f
        val pageProgress = homePageProgressProvider?.invoke() ?: homePageProgress
        val drawerP = drawerProgressProvider?.invoke() ?: drawerProgress
        val launchP = appLaunchProgressProvider?.invoke() ?: appLaunchProgress
        val bx = burnShiftXProvider?.invoke() ?: burnShiftX
        val by = burnShiftYProvider?.invoke() ?: burnShiftY
        val liveTilt = tiltProvider?.invoke()
        val tx = liveTilt?.x ?: tiltX
        val ty = liveTilt?.y ?: tiltY

        val wakeEase = saturnSmoothStep(0f, 1f, stageWake)
        val flyEase = saturnSmoothStep(0f, 1f, stageFly)

        // STAGE 0 (AOD): Centered emerald-green Saturn & diagonal teal/pistachio rings in pitch black space
        val aodCx = fullW * 0.50f + (bx * (1f - wakeEase))
        val aodCy = fullH * 0.44f + (by * (1f - wakeEase))
        val aodRadius = minDim * 0.175f

        // STAGE 1 (Lock Screen): Dramatic emerald-green Saturn upper-right, glowing cyan limb, sweeping lower-left rings
        val lockCx = fullW * 0.88f - interactiveDrag * fullW * 0.04f
        val lockCy = fullH * 0.25f - interactiveDrag * fullH * 0.03f
        val lockRadius = minDim * (0.54f + interactiveDrag * 0.04f)

        // STAGE 2 (Home Screen): Subtle orbital rotation & zoom onto the sunlit green horizon + diagonal ring stream
        val pageNorm = (pageProgress - 0.5f).coerceIn(-1.5f, 3.5f)
        val launchZoomMult = lerp(1f, wallpaperTargetScale.coerceIn(0.88f, 1.35f), launchP)
        val drawerZoomMult = 1f - (drawerP * 0.06f)
        val homeCx = fullW * (0.90f - pageNorm * 0.045f)
        val homeCy = fullH * (0.24f - drawerP * 0.025f)
        val homeRadius = minDim * 0.85f * launchZoomMult * drawerZoomMult

        val baseCx = lerp(aodCx, lockCx, wakeEase)
        val baseCy = lerp(aodCy, lockCy, wakeEase)
        val baseR = lerp(aodRadius, lockRadius, wakeEase).coerceAtLeast(1f)
        val zoomRatio = (homeRadius / baseR).coerceAtLeast(1f)
        val curRadius = baseR * zoomRatio.pow(flyEase)
        val camCenterT = if (zoomRatio > 1.05f) {
            ((1f - zoomRatio.pow(-flyEase)) / (1f - 1f / zoomRatio)).coerceIn(0f, 1f)
        } else {
            flyEase
        }
        val curCx = lerp(baseCx, homeCx, camCenterT) + tx * 14f * densityPx
        val curCy = lerp(baseCy, homeCy, camCenterT) + ty * 10f * densityPx

        val startRingAzimuth = lerp(-2.22f, -2.58f, wakeEase)
        val homeRingAzimuth = 0.28f
        val ringAzimuth = lerp(startRingAzimuth, homeRingAzimuth, flyEase)
        val midArc = sin(flyEase * Math.PI.toFloat())
        val ringTiltXY = lerp(lerp(0.938f, 0.942f, wakeEase), 0.966f, flyEase) - midArc * 0.14f
        val rnZRaw = sqrt((1f - ringTiltXY * ringTiltXY).coerceAtLeast(0.03f))

        val lx = lerp(lerp(-0.82f, -0.76f, wakeEase), -0.58f, flyEase)
        val ly = lerp(lerp(-0.30f, 0.42f, wakeEase), 0.58f, flyEase)
        val lz = lerp(lerp(0.49f, 0.50f, wakeEase), 0.57f, flyEase)
        val lLen = sqrt(lx * lx + ly * ly + lz * lz).coerceAtLeast(0.001f)
        val normLx = lx / lLen
        val normLy = ly / lLen
        val normLz = lz / lLen

        val baseYaw = lerp(lerp(0.18f, 0.56f + interactiveDrag * 0.18f, wakeEase), 0.98f + pageNorm * 0.12f, flyEase) + tx * 0.05f
        val rotPitch = lerp(lerp(0.06f, 0.10f, wakeEase), 0.14f + drawerP * 0.03f, flyEase) + ty * 0.05f
        val spinRate = lerp(0.026f, 0.012f, flyEase)

        val elapsedSec = elapsedSecState.floatValue
        val rotYaw = baseYaw + elapsedSec * spinRate
        val liveRnAngle = ringAzimuth + sin(elapsedSec * 0.18f) * 0.025f
        val rnX = cos(liveRnAngle) * ringTiltXY
        val rnY = sin(liveRnAngle) * ringTiltXY

        if (runtimeShader != null && shaderBrush != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runtimeShader.setFloatUniform("uRes", fullW, fullH)
            runtimeShader.setFloatUniform("uGeom", curCx, curCy, curRadius)
            runtimeShader.setFloatUniform("uAngles", rotYaw, rotPitch, elapsedSec)
            runtimeShader.setFloatUniform("uLightDir", normLx, normLy, normLz)
            runtimeShader.setFloatUniform("uRingNormal", rnX, rnY, rnZRaw)
            runtimeShader.setFloatUniform("uMoodAndVis", moodId, effectiveAodVis, wakeEase, flyEase)
            runtimeShader.setFloatUniform("uQuality", qualityLevel)
            drawRect(brush = shaderBrush)
        } else {
            drawRect(Color.Black)
            fallbackPath.reset()
            fallbackPath.addOval(Rect(curCx - curRadius, curCy - curRadius, curCx + curRadius, curCy + curRadius))
            clipPath(fallbackPath) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFD6E8BE),
                            Color(0xFF428264),
                            Color(0xFF0A1D1B)
                        ).map { it.copy(alpha = effectiveAodVis) },
                        center = Offset(curCx + normLx * curRadius * 0.35f, curCy + normLy * curRadius * 0.35f),
                        radius = curRadius * 1.35f
                    ),
                    radius = curRadius,
                    center = Offset(curCx, curCy)
                )
            }
            rotate(degrees = lerp(lerp(-38f, -58f, wakeEase), -72f, flyEase), pivot = Offset(curCx, curCy)) {
                drawOval(
                    color = Color(0xFF8FB89B).copy(alpha = 0.68f * effectiveAodVis),
                    topLeft = Offset(curCx - curRadius * 2.15f, curCy - curRadius * 0.42f),
                    size = androidx.compose.ui.geometry.Size(curRadius * 4.30f, curRadius * 0.84f),
                    style = Stroke(width = (curRadius * 0.24f).coerceAtLeast(4f))
                )
            }
        }
    }
}
