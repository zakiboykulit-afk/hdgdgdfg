package com.example.ui.components

import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.util.lerp
import com.example.ui.customization.MoonQualityMode
import com.example.ui.customization.SuperWallpaperTimeMood
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

private fun snowSmoothStep(edge0: Float, edge1: Float, x: Float): Float {
    val t = ((x - edge0) / (edge1 - edge0).coerceAtLeast(0.0001f)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

// Real-time 3D raymarched Mount Siguniang Super Wallpaper (Xiaomi style):
// Stage 0 (AOD): Pure #000000 sky & base, floating snow-lit jagged pyramidal peak ridge
// Stage 1 (Lock): Deep alpine twilight/day sky blooms behind towering snow-crevassed spire + valley mist
// Stage 2 (Home): 3D fly-over camera glides over summit onto sunlit alpenglow ridges & cloud sea
private const val SNOW_MOUNTAIN_AGSL_SRC = """
uniform float2 uRes;
uniform float4 uCamPosAndYaw; // x, y, z, yaw
uniform float4 uLookAndTime;  // pitch, timeSec, dragZoom, flyEase
uniform float4 uMoodAndVis;   // moodId, visAlpha, wakeEase, qual

float hash21(float2 p) {
    float3 p3 = fract(float3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

float noise2(float2 p) {
    float2 i = floor(p);
    float2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    float a = hash21(i);
    float b = hash21(i + float2(1.0, 0.0));
    float c = hash21(i + float2(0.0, 1.0));
    float d = hash21(i + float2(1.0, 1.0));
    return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
}

float ridgeOctave(float2 p) {
    float n = noise2(p);
    return 1.0 - abs(n * 2.0 - 1.0);
}

float mountainHeight(float2 p, float qual) {
    // Primary foreground pyramidal spire (Mount Siguniang) at (0.0, 0.25)
    float2 dMain = p - float2(0.0, 0.25);
    float spireDist = length(dMain * float2(1.18, 0.95));
    float heroPyramidal = 1.42 * exp(-spireDist * spireDist * 0.92);
    // Sharp pyramidal ridgeline spine
    float spine = max(0.0, 1.0 - abs(dMain.x + sin(dMain.y * 1.4) * 0.16) * 2.1) * exp(-abs(dMain.y) * 0.85) * 0.44;

    // Secondary distant summit massif along Home fly-through path (z ~ 2.4..4.2)
    float2 dFar = p - float2(0.18, 3.35);
    float farDist = length(dFar * float2(0.85, 0.80));
    float farMassif = 1.32 * exp(-farDist * farDist * 0.46);
    float sideShoulder = 0.72 * exp(-length(p - float2(-1.45, 2.25)) * 1.05);

    // Rotated ridged multifractal strata for craggy gullies & snow ribs
    float2 q = float2(p.x * 0.80 - p.y * 0.60, p.x * 0.60 + p.y * 0.80);
    float r1 = ridgeOctave(q * 1.45 + float2(1.3, 2.1));
    float r2 = ridgeOctave(float2(q.x * 0.7 - q.y * 0.7, q.x * 0.7 + q.y * 0.7) * 3.1 + float2(r1 * 0.45));
    float detail = (qual > 0.5) ? ridgeOctave(q * 6.4 + float2(r2 * 0.35)) : 0.5;

    float strata = r1 * 0.36 + r2 * 0.17 + detail * 0.065;
    float baseMass = heroPyramidal + spine + farMassif + sideShoulder;
    return baseMass + strata * (0.28 + baseMass * 0.44) - 0.14;
}

float3 computeMountainNormal(float2 p, float hC, float qual) {
    float eps = (qual > 1.5) ? 0.016 : 0.024;
    float hX = mountainHeight(p + float2(eps, 0.0), qual);
    float hZ = mountainHeight(p + float2(0.0, eps), qual);
    return normalize(float3(hC - hX, eps, hC - hZ));
}

half4 main(float2 fragCoord) {
    float minDim = max(min(uRes.x, uRes.y), 1.0);
    // Flip Y so +Y is sky up
    float2 uv = float2(
        (fragCoord.x - uRes.x * 0.5) / minDim,
        (uRes.y * 0.5 - fragCoord.y) / minDim
    );

    float wakeEase = clamp(uMoodAndVis.z, 0.0, 1.0);
    float flyEase = clamp(uLookAndTime.w, 0.0, 1.0);
    float visAlpha = clamp(uMoodAndVis.y, 0.0, 1.0);
    float moodId = uMoodAndVis.x;
    float qual = uMoodAndVis.w;
    float timeSec = uLookAndTime.y;

    // OLED AOD early-out outside the central floating mountain crest
    float fullReveal = max(wakeEase, flyEase);
    if (fullReveal < 0.02 && (abs(uv.x) > 0.50 || uv.y > 0.34 || uv.y < -0.26)) {
        return half4(0.0, 0.0, 0.0, 1.0);
    }

    float3 ro = uCamPosAndYaw.xyz;
    float yaw = uCamPosAndYaw.w;
    float pitch = uLookAndTime.x;

    // Construct camera ray
    float3 rd = normalize(float3(uv.x, uv.y, 1.18));
    // Pitch around X
    float cp = cos(pitch);
    float sp = sin(pitch);
    rd = float3(rd.x, rd.y * cp - rd.z * sp, rd.y * sp + rd.z * cp);
    // Yaw around Y
    float cy = cos(yaw);
    float sy = sin(yaw);
    rd = float3(rd.x * cy + rd.z * sy, rd.y, -rd.x * sy + rd.z * cy);

    // Sky palette by TimeMood + unlock alpenglow shift
    float3 skyZenith = float3(0.09, 0.16, 0.36);
    float3 skyMid = float3(0.32, 0.46, 0.72);
    float3 skyHorizon = float3(0.84, 0.74, 0.78);
    float3 sunCol = float3(1.00, 0.84, 0.70);
    float3 shadowCol = float3(0.14, 0.21, 0.40);
    float3 sunDir = normalize(float3(-0.62, 0.42, 0.55));

    if (moodId > 0.5 && moodId < 1.5) {
        // Alpenglow Dawn
        skyZenith = float3(0.14, 0.14, 0.34);
        skyMid = float3(0.56, 0.36, 0.56);
        skyHorizon = float3(0.99, 0.68, 0.52);
        sunCol = float3(1.00, 0.74, 0.50);
        shadowCol = float3(0.18, 0.18, 0.38);
    } else if (moodId > 1.5) {
        // Starlit Night
        skyZenith = float3(0.02, 0.04, 0.12);
        skyMid = float3(0.07, 0.13, 0.28);
        skyHorizon = float3(0.22, 0.34, 0.54);
        sunCol = float3(0.76, 0.86, 1.00);
        shadowCol = float3(0.05, 0.09, 0.20);
        sunDir = normalize(float3(-0.48, 0.52, 0.62));
    }

    // Lock -> Home warms ridges into sunlit golden aerial vista
    skyHorizon = mix(skyHorizon, float3(0.98, 0.79, 0.66), flyEase * 0.42);
    sunCol = mix(sunCol, float3(1.00, 0.80, 0.60), flyEase * 0.45);

    float skyGrad = clamp(rd.y * 1.45 + 0.18, 0.0, 1.0);
    float3 skyColor = mix(skyHorizon, mix(skyMid, skyZenith, smoothstep(0.25, 0.92, skyGrad)), smoothstep(0.0, 0.45, skyGrad));
    // Soft sun halo in upper-left/forward sky
    float sunDot = max(dot(rd, sunDir), 0.0);
    skyColor += sunCol * (pow(sunDot, 10.0) * 0.24 + pow(sunDot, 64.0) * 0.35);

    if (moodId > 1.5) {
        float2 stUv = rd.xy * 18.0;
        float stRnd = hash21(floor(stUv));
        if (stRnd > 0.965) {
            float d = length(fract(stUv) - 0.5);
            skyColor += float3(0.85, 0.92, 1.0) * smoothstep(0.16, 0.02, d) * smoothstep(0.05, 0.45, rd.y);
        }
    }

    // Fast sky early-out when looking above peaks
    if (rd.y > 0.44) {
        float3 outSky = skyColor * fullReveal;
        return half4(clamp(outSky * visAlpha, 0.0, 1.0), 1.0);
    }

    // Raymarch terrain heightfield
    float t = 0.35;
    float maxT = (qual > 0.5) ? 6.8 : 5.6;
    int maxSteps = (qual > 1.5) ? 34 : ((qual > 0.5) ? 26 : 20);
    bool hit = false;
    float3 hitPos = float3(0.0);
    float hitH = 0.0;

    for (int i = 0; i < 34; i++) {
        if (i >= maxSteps) break;
        float3 p = ro + rd * t;
        float h = mountainHeight(p.xz, qual);
        float diff = p.y - h;
        if (diff < 0.015) {
            // One quick bisection refinement step for crisp snow edges
            t -= 0.48 * max(t * 0.06, 0.03);
            p = ro + rd * t;
            h = mountainHeight(p.xz, qual);
            hitPos = float3(p.x, h, p.z);
            hitH = h;
            hit = true;
            break;
        }
        t += max(diff * 0.58, 0.045 + t * 0.025);
        if (t > maxT) break;
    }

    float3 lockAndHomeCol = skyColor;

    if (hit) {
        float3 n = computeMountainNormal(hitPos.xz, hitH, qual);
        float ndl = max(dot(n, sunDir), 0.0);
        float slope = clamp(n.y, 0.0, 1.0);

        // Snow clings to flatter shelves, couloirs, and high altitude crests; steep cliffs stay dark granite
        float highAltSnow = smoothstep(0.32, 0.86, hitH);
        float snowSlope = smoothstep(0.38, 0.72, slope + highAltSnow * 0.28 + 0.08 * ridgeOctave(hitPos.xz * 7.0));
        float snowMask = clamp(snowSlope * smoothstep(0.18, 0.48, hitH), 0.0, 1.0);

        float3 rockDark = float3(0.10, 0.12, 0.19);
        float3 rockSlate = float3(0.24, 0.27, 0.36);
        float3 snowClean = float3(0.95, 0.97, 1.00);
        float3 rockBase = mix(rockDark, rockSlate, clamp(ndl * 0.8 + 0.2, 0.0, 1.0));
        float3 albedo = mix(rockBase, snowClean, snowMask);

        // Dramatic Xiaomi warm alpenglow on sunlit face + deep cobalt ambient in shadows
        float3 diffuseLit = albedo * (shadowCol * 0.85 + sunCol * pow(ndl, 0.90) * 1.12);
        // Specular icy crest rim
        float3 halfV = normalize(sunDir - rd);
        float iceSpec = pow(max(dot(n, halfV), 0.0), 18.0) * snowMask * 0.28;
        float3 surfCol = diffuseLit + sunCol * iceSpec;

        // Valley & flank cloud wisps drifting at low altitude
        float cloudFloor = smoothstep(0.45, -0.05, hitPos.y);
        float cloudNoise = noise2(hitPos.xz * float2(1.4, 2.2) + float2(timeSec * 0.04, -timeSec * 0.02));
        float mist = cloudFloor * smoothstep(0.36, 0.82, cloudNoise) * mix(0.62, 0.82, flyEase);
        float3 mistCol = mix(float3(0.66, 0.76, 0.92), float3(1.0, 0.88, 0.78), 0.35 + flyEase * 0.45);
        surfCol = mix(surfCol, mistCol, mist);

        // Distance aerial perspective into horizon
        float fogAmt = smoothstep(1.8, maxT, t) * 0.65;
        lockAndHomeCol = mix(surfCol, skyHorizon * 0.92, fogAmt);

        // AOD Pure-OLED silhouette crest: pitch black below lower valley & around peak edges!
        if (wakeEase < 0.995 && flyEase < 0.995) {
            float crestAlt = smoothstep(0.34, 0.74, hitH);
            float crestRim = snowMask * (0.28 + 0.72 * ndl) + pow(1.0 - max(dot(n, -rd), 0.0), 2.2) * 0.55;
            float aodScreenMask = smoothstep(-0.24, 0.02, uv.y) * smoothstep(0.32, 0.14, uv.y);
            float3 aodPeakCol = mix(float3(0.10, 0.16, 0.34), float3(0.86, 0.92, 1.0), clamp(snowMask * 0.85 + ndl * 0.4, 0.0, 1.0));
            aodPeakCol *= crestAlt * crestRim * aodScreenMask * 1.35;
            lockAndHomeCol = mix(aodPeakCol, lockAndHomeCol, fullReveal);
        }
    } else if (fullReveal < 0.995) {
        lockAndHomeCol *= fullReveal;
    }

    return half4(clamp(lockAndHomeCol * visAlpha, 0.0, 1.0), 1.0);
}
"""

@Composable
fun SnowMountainSuperWallpaperLayer(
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
    val elapsedSecState = remember { mutableFloatStateOf(0f) }

    val latestLockOrAod by rememberUpdatedState(isShowingLockOrAod)
    val latestQuality by rememberUpdatedState(qualityMode)
    val latestWakeProv by rememberUpdatedState(wakeProgressProvider)
    val latestWakeVal by rememberUpdatedState(wakeProgress)
    val latestAodProv by rememberUpdatedState(aodVisibilityProvider)
    val latestAodVal by rememberUpdatedState(aodVisibility)
    val latestDragProv by rememberUpdatedState(lockDragFractionProvider)
    val latestDragVal by rememberUpdatedState(lockDragFraction)
    val latestFlyProv by rememberUpdatedState(unlockFlyProgressProvider)
    val latestFlyVal by rememberUpdatedState(unlockFlyProgress)
    val latestPageProv by rememberUpdatedState(homePageProgressProvider)
    val latestPageVal by rememberUpdatedState(homePageProgress)
    val latestDrawerProv by rememberUpdatedState(drawerProgressProvider)
    val latestDrawerVal by rememberUpdatedState(drawerProgress)
    val latestLaunchProv by rememberUpdatedState(appLaunchProgressProvider)
    val latestLaunchVal by rememberUpdatedState(appLaunchProgress)

    LaunchedEffect(animateLiveSpin) {
        if (!animateLiveSpin) return@LaunchedEffect
        var lastTickNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                val lockOrAod = latestLockOrAod
                val curWake = if (lockOrAod) (latestWakeProv?.invoke() ?: latestWakeVal).coerceIn(0f, 1f) else 1f
                val curAodVis = if (lockOrAod) (latestAodProv?.invoke() ?: latestAodVal).coerceIn(0f, 1f) else 1f
                val curDrag = if (lockOrAod) (latestDragProv?.invoke() ?: latestDragVal).coerceIn(0f, 1f) else 0f
                val curFly = (latestFlyProv?.invoke() ?: latestFlyVal).coerceIn(0f, 1f)
                val curPage = latestPageProv?.invoke() ?: latestPageVal
                val curDrawer = latestDrawerProv?.invoke() ?: latestDrawerVal
                val curLaunch = latestLaunchProv?.invoke() ?: latestLaunchVal

                if (lockOrAod && curAodVis <= 0.005f) {
                    lastTickNanos = frameNanos
                    return@withFrameNanos
                }
                if (lastTickNanos == 0L) {
                    lastTickNanos = frameNanos
                    return@withFrameNanos
                }
                val transitioning = (lockOrAod && (curWake in 0.001f..0.999f || curDrag > 0.001f)) ||
                    (!lockOrAod && (curFly in 0.001f..0.999f ||
                        curDrawer > 0.001f ||
                        curLaunch > 0.001f ||
                        abs(curPage - curPage.roundToInt()) > 0.005f))

                val minInterval = when {
                    transitioning -> 0L
                    latestQuality == MoonQualityMode.LOW -> 50_000_000L
                    latestQuality == MoonQualityMode.MEDIUM -> 36_000_000L
                    else -> 28_000_000L
                }
                if (frameNanos - lastTickNanos >= minInterval) {
                    val dt = ((frameNanos - lastTickNanos).toDouble() / 1_000_000_000.0)
                        .toFloat()
                        .coerceIn(0f, 0.08f)
                    elapsedSecState.floatValue += dt
                    lastTickNanos = frameNanos
                }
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
            runCatching { RuntimeShader(SNOW_MOUNTAIN_AGSL_SRC) }.getOrNull()
        } else {
            null
        }
    }
    val shaderBrush = remember(runtimeShader) { runtimeShader?.let { ShaderBrush(it) } }
    val peakPath = remember { Path() }
    val subPeakPath = remember { Path() }
    val snowFacetPath = remember { Path() }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("mountain_super_wallpaper_layer")
    ) {
        val stageWake = if (isShowingLockOrAod) (wakeProgressProvider?.invoke() ?: wakeProgress).coerceIn(0f, 1f) else 1f
        val stageFly = (unlockFlyProgressProvider?.invoke() ?: unlockFlyProgress).coerceIn(0f, 1f)
        val effectiveAodVis = if (isShowingLockOrAod) (aodVisibilityProvider?.invoke() ?: aodVisibility).coerceIn(0f, 1f) else 1f
        val interactiveDrag = if (isShowingLockOrAod) (lockDragFractionProvider?.invoke() ?: lockDragFraction).coerceIn(0f, 1f) else 0f
        val curPageProg = homePageProgressProvider?.invoke() ?: homePageProgress
        val curDrawerProg = (drawerProgressProvider?.invoke() ?: drawerProgress).coerceIn(0f, 1f)
        val curLaunchProg = (appLaunchProgressProvider?.invoke() ?: appLaunchProgress).coerceIn(0f, 1f)
        val curBurnX = burnShiftXProvider?.invoke() ?: burnShiftX
        val curBurnY = burnShiftYProvider?.invoke() ?: burnShiftY
        val tilt = tiltProvider?.invoke() ?: Offset.Zero

        val wakeEase = snowSmoothStep(0f, 1f, stageWake)
        val flyEase = snowSmoothStep(0f, 1f, stageFly)
        val pageNorm = (curPageProg - 0.5f).coerceIn(-1.5f, 3.5f)
        val launchAdvance = (wallpaperTargetScale.coerceIn(0.88f, 1.35f) - 1f) * curLaunchProg
        val elapsedSec = elapsedSecState.floatValue

        // 3D Xiaomi Mount Siguniang Camera Trajectory:
        // AOD -> distant frontal framing at y=0.72, z=-2.95 (+ tiny OLED burn shift)
        // Lock -> slightly closer dramatic low-angle spire view + drag-up approach
        // Home Fly-Through -> climbs OVER the pyramidal summit (arc up y -> 1.88) and swoops forward into aerial ridge vista!
        val aodCamX = -curBurnX / size.width.coerceAtLeast(1f) * 0.45f
        val aodCamY = 0.72f + curBurnY / size.height.coerceAtLeast(1f) * 0.45f
        val aodCamZ = -2.95f

        val lockCamX = 0.04f + tilt.x * 0.09f
        val lockCamY = 0.78f + interactiveDrag * 0.22f - tilt.y * 0.06f
        val lockCamZ = -2.42f + interactiveDrag * 0.55f

        // Parabolic climb over the 1.48-height main peak during flyEase 0.35..0.65
        val climbArc = sin(flyEase * Math.PI).toFloat() * 0.78f
        val homeCamX = 0.10f + pageNorm * 0.32f + tilt.x * 0.14f + sin(elapsedSec * 0.15f) * 0.03f
        val homeCamY = 1.44f + curDrawerProg * 0.14f - tilt.y * 0.08f
        val homeCamZ = 0.55f + launchAdvance * 1.15f + curDrawerProg * 0.22f

        val camX = lerp(lerp(aodCamX, lockCamX, wakeEase), homeCamX, flyEase)
        val camY = lerp(lerp(aodCamY, lockCamY, wakeEase), homeCamY, flyEase) + climbArc
        val camZ = lerp(lerp(aodCamZ, lockCamZ, wakeEase), homeCamZ, flyEase)

        val yaw = lerp(lerp(0f, -0.02f, wakeEase), -0.06f + pageNorm * 0.12f, flyEase) + tilt.x * 0.04f
        val pitch = lerp(lerp(0.06f, 0.11f + interactiveDrag * 0.04f, wakeEase), -0.34f - curDrawerProg * 0.05f, flyEase) - climbArc * 0.12f

        if (runtimeShader != null && shaderBrush != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runtimeShader.setFloatUniform("uRes", size.width, size.height)
            runtimeShader.setFloatUniform("uCamPosAndYaw", camX, camY, camZ, yaw)
            runtimeShader.setFloatUniform("uLookAndTime", pitch, elapsedSec, interactiveDrag, flyEase)
            runtimeShader.setFloatUniform("uMoodAndVis", moodId, effectiveAodVis, wakeEase, qualityMode.shaderLevel)
            drawRect(brush = shaderBrush)
        } else {
            // Crisp Vector Mountain Fallback (API < 33)
            val w = size.width
            val h = size.height
            val fullReveal = maxOf(wakeEase, flyEase)
            val skyTop = when (effectiveMood) {
                SuperWallpaperTimeMood.DAWN -> Color(0xFF23224F)
                SuperWallpaperTimeMood.NIGHT -> Color(0xFF060B1E)
                else -> Color(0xFF172756)
            }
            val skyBot = when (effectiveMood) {
                SuperWallpaperTimeMood.DAWN -> Color(0xFFF69E76)
                SuperWallpaperTimeMood.NIGHT -> Color(0xFF2B436E)
                else -> Color(0xFFD9C0C2)
            }
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(
                        skyTop.copy(alpha = fullReveal * effectiveAodVis),
                        skyBot.copy(alpha = fullReveal * effectiveAodVis),
                        Color.Black
                    )
                )
            )
            val peakY = lerp(h * 0.44f, h * 0.24f, flyEase) + interactiveDrag * -h * 0.04f
            val peakX = w * (0.50f - pageNorm * 0.06f) + tilt.x * 16f
            val baseH = lerp(h * 0.68f, h * 1.05f, fullReveal)

            peakPath.reset()
            peakPath.moveTo(0f, baseH)
            peakPath.lineTo(w * 0.18f, h * 0.62f)
            peakPath.lineTo(peakX - w * 0.09f, peakY + h * 0.10f)
            peakPath.lineTo(peakX, peakY)
            peakPath.lineTo(peakX + w * 0.11f, peakY + h * 0.12f)
            peakPath.lineTo(w * 0.84f, h * 0.65f)
            peakPath.lineTo(w, baseH)
            peakPath.close()
            drawPath(
                peakPath,
                brush = Brush.verticalGradient(
                    listOf(Color(0xFF283454), Color(0xFF0E1322), Color.Black),
                    startY = peakY,
                    endY = baseH
                ),
                alpha = effectiveAodVis
            )

            // Sunlit left snow face
            snowFacetPath.reset()
            snowFacetPath.moveTo(peakX, peakY)
            snowFacetPath.lineTo(peakX - w * 0.09f, peakY + h * 0.10f)
            snowFacetPath.lineTo(peakX - w * 0.20f, h * 0.62f)
            snowFacetPath.lineTo(peakX - w * 0.02f, peakY + h * 0.19f)
            snowFacetPath.close()
            drawPath(
                snowFacetPath,
                brush = Brush.verticalGradient(
                    listOf(Color.White, Color(0xFFD8E5FF).copy(alpha = fullReveal))
                ),
                alpha = effectiveAodVis * 0.92f
            )

            // Far aerial ridge on Home
            if (flyEase > 0.2f) {
                subPeakPath.reset()
                subPeakPath.moveTo(0f, h)
                subPeakPath.lineTo(w * 0.35f, h * 0.64f)
                subPeakPath.lineTo(w * 0.68f, h * 0.72f)
                subPeakPath.lineTo(w, h * 0.58f)
                subPeakPath.lineTo(w, h)
                subPeakPath.close()
                drawPath(
                    subPeakPath,
                    color = Color(0xFF42547A).copy(alpha = flyEase * effectiveAodVis * 0.75f)
                )
            }
        }
    }
}
