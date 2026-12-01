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
import com.example.ui.customization.SuperWallpaperPreset
import com.example.ui.customization.SuperWallpaperTimeMood
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private fun scenicSmoothStep(edge0: Float, edge1: Float, x: Float): Float {
    val t = ((x - edge0) / (edge1 - edge0).coerceAtLeast(0.0001f)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

// High-speed unified AGSL 3D shader for Nature Scenery & Crystal Geometry Super Wallpapers:
// sceneId: 0=ArcticAurora, 1=RedCanyon, 2=VolcanicPeak, 3=DeepOcean, 4=CrystalGeometry, 5=LiquidSilk, 6=NeonHorizon
private const val SCENIC_GEOM_AGSL_SRC = """
uniform float2 uRes;
uniform float4 uCamAndPage; // camX, camY, camZ, pageNorm
uniform float4 uAngles;     // yaw, pitch, timeSec, sceneId
uniform float4 uState;      // moodId, visAlpha, wakeEase, flyEase
uniform float2 uQualDrag;   // qual, drag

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

float fbm2(float2 p) {
    return 0.62 * noise2(p) + 0.38 * noise2(p * 2.17 + float2(1.9, 3.4));
}

float ridge2(float2 p) {
    return 1.0 - abs(noise2(p) * 2.0 - 1.0);
}

float3 hslPrism(float t) {
    return 0.55 + 0.45 * cos(6.28318 * (t + float3(0.00, 0.28, 0.58)));
}

// Signed distance to a faceted octahedron prism for Crystal Geometry
float sdOctahedron(float3 p, float s) {
    p = abs(p);
    return (p.x + p.y + p.z - s) * 0.57735;
}

float crystalMap(float3 p, float t, float flyEase) {
    float c = cos(t * 0.25 + p.z * 0.18);
    float s = sin(t * 0.25 + p.z * 0.18);
    float3 q = float3(p.x * c - p.y * s, p.x * s + p.y * c, p.z);
    // Main hero crystal floating at z = 0.0 -> passes camera on flyEase
    float dMain = sdOctahedron(q - float3(0.0, 0.02, 0.0), 0.72);
    // Secondary crystal shards
    float dA = sdOctahedron(p - float3(-1.05, -0.35, 1.25), 0.46);
    float dB = sdOctahedron(p - float3(1.10, 0.38, 1.55), 0.52);
    float dC = sdOctahedron(q - float3(0.18, -0.52, 2.55), 0.64);
    return min(min(dMain, dA), min(dB, dC));
}

half4 main(float2 fragCoord) {
    float minDim = max(min(uRes.x, uRes.y), 1.0);
    float2 uv = float2(
        (fragCoord.x - uRes.x * 0.5) / minDim,
        (uRes.y * 0.5 - fragCoord.y) / minDim
    );

    float sceneId = uAngles.w;
    float timeSec = uAngles.z;
    float yaw = uAngles.x;
    float pitch = uAngles.y;
    float moodId = uState.x;
    float visAlpha = clamp(uState.y, 0.0, 1.0);
    float wakeEase = clamp(uState.z, 0.0, 1.0);
    float flyEase = clamp(uState.w, 0.0, 1.0);
    float fullReveal = max(wakeEase, flyEase);
    float qual = uQualDrag.x;
    float drag = uQualDrag.y;
    float pageNorm = uCamAndPage.w;

    // ------------------------------------------------------------------
    // 4: CRYSTAL GEOMETRY (3D raymarched faceted floating crystals)
    // ------------------------------------------------------------------
    if (sceneId > 3.5 && sceneId < 4.5) {
        if (fullReveal < 0.02 && length(uv) > 0.48) {
            return half4(0.0, 0.0, 0.0, 1.0);
        }
        float3 ro = float3(pageNorm * 0.35, 0.05 - drag * 0.12, lerp(-2.35, 1.15, flyEase));
        float3 rd = normalize(float3(uv.x + yaw * 0.25, uv.y + pitch * 0.25, 1.25));

        float3 bg = mix(float3(0.03, 0.06, 0.16), float3(0.08, 0.22, 0.38), clamp(uv.y + 0.55, 0.0, 1.0));
        if (moodId > 0.5 && moodId < 1.5) {
            bg = mix(float3(0.14, 0.07, 0.20), float3(0.38, 0.18, 0.32), clamp(uv.y + 0.55, 0.0, 1.0));
        } else if (moodId > 1.5) {
            bg = mix(float3(0.01, 0.02, 0.07), float3(0.04, 0.09, 0.20), clamp(uv.y + 0.55, 0.0, 1.0));
        }
        bg *= fullReveal;

        float t = 0.2;
        int steps = (qual > 0.5) ? 28 : 20;
        bool hit = false;
        float3 hitP = float3(0.0);
        for (int i = 0; i < 28; i++) {
            if (i >= steps) break;
            float3 p = ro + rd * t;
            float d = crystalMap(p, timeSec, flyEase);
            if (d < 0.012) {
                hitP = p;
                hit = true;
                break;
            }
            t += d * 0.85;
            if (t > 5.5) break;
        }
        float3 col = bg;
        if (hit) {
            float e = 0.015;
            float dC = crystalMap(hitP, timeSec, flyEase);
            float3 n = normalize(float3(
                crystalMap(hitP + float3(e, 0.0, 0.0), timeSec, flyEase) - dC,
                crystalMap(hitP + float3(0.0, e, 0.0), timeSec, flyEase) - dC,
                crystalMap(hitP + float3(0.0, 0.0, e), timeSec, flyEase) - dC
            ));
            float3 lDir = normalize(float3(-0.6, 0.7, -0.5));
            float diff = max(dot(n, lDir), 0.0);
            float fres = pow(1.0 - max(dot(n, -rd), 0.0), 3.0);
            float spec = pow(max(dot(reflect(rd, n), lDir), 0.0), 28.0);
            float3 prism = hslPrism(dot(n, float3(0.4, 0.7, 0.3)) * 0.6 + timeSec * 0.04);
            float3 crystalCol = prism * (0.22 + 0.75 * diff) + float3(0.82, 0.96, 1.0) * (fres * 0.75 + spec * 0.95);
            col = mix(crystalCol, bg, smoothstep(2.8, 5.5, t) * 0.45);
        }
        return half4(clamp(col * visAlpha, 0.0, 1.0), 1.0);
    }

    // ------------------------------------------------------------------
    // 5: HYPEROS LIQUID SILK (3D iridescent satin ribbons)
    // ------------------------------------------------------------------
    if (sceneId > 4.5 && sceneId < 5.5) {
        float2 p = float2(uv.x + pageNorm * 0.22 + yaw * 0.18, uv.y + pitch * 0.15);
        float aodRibbonMask = (fullReveal < 0.99) ? mix(smoothstep(0.46, 0.12, abs(uv.y) + abs(uv.x) * 0.25), 1.0, fullReveal) : 1.0;

        float w1 = sin(p.x * 2.8 + timeSec * 0.42 + cos(p.y * 3.1 - timeSec * 0.25) * 1.4);
        float w2 = cos(p.y * 3.6 - p.x * 2.1 + timeSec * 0.31 + w1 * 0.9);
        float fold = 0.5 + 0.5 * sin((w1 + w2) * 2.6 + flyEase * 2.2);
        float sheen = pow(clamp(1.0 - abs(w1 - w2 * 0.5), 0.0, 1.0), 4.0);

        float3 silkA = float3(0.14, 0.28, 0.88);
        float3 silkB = float3(0.68, 0.26, 0.92);
        float3 silkGold = float3(1.00, 0.74, 0.58);
        if (moodId > 0.5 && moodId < 1.5) {
            silkA = float3(0.86, 0.28, 0.48);
            silkB = float3(0.32, 0.20, 0.72);
        } else if (moodId > 1.5) {
            silkA = float3(0.05, 0.16, 0.48);
            silkB = float3(0.24, 0.10, 0.52);
        }
        float3 col = mix(silkA, silkB, smoothstep(0.15, 0.85, fold));
        col += silkGold * sheen * 0.72;
        col *= (0.35 + 0.65 * (0.5 + 0.5 * w2)) * aodRibbonMask;
        return half4(clamp(col * visAlpha, 0.0, 1.0), 1.0);
    }

    // ------------------------------------------------------------------
    // 6: NEON HORIZON (Synthwave 3D grid + glowing chrome horizon sun)
    // ------------------------------------------------------------------
    if (sceneId > 5.5) {
        if (fullReveal < 0.02 && (abs(uv.x) > 0.52 || uv.y > 0.38 || uv.y < -0.22)) {
            return half4(0.0, 0.0, 0.0, 1.0);
        }
        float horizonY = lerp(-0.02, -0.08, flyEase) + pitch * 0.12;
        float2 su = float2(uv.x + pageNorm * 0.10, uv.y - horizonY);
        float3 sky = mix(float3(0.28, 0.04, 0.36), float3(0.03, 0.01, 0.12), smoothstep(0.0, 0.55, su.y)) * fullReveal;

        // Neon sunset disk with retro scanline bars
        float sunD = length(su - float2(0.0, 0.14));
        float sunMask = smoothstep(0.24, 0.23, sunD);
        float stripe = step(0.22, fract((su.y - 0.02) * 26.0)) + step(0.10, su.y);
        float3 sunGrad = mix(float3(1.0, 0.18, 0.55), float3(1.0, 0.86, 0.24), clamp((su.y + 0.06) / 0.34, 0.0, 1.0));
        float3 col = sky + sunGrad * sunMask * clamp(stripe, 0.0, 1.0);
        // Distant neon skyline silhouettes
        if (su.y > 0.0 && su.y < 0.12) {
            float bH = 0.02 + 0.08 * hash21(float2(floor((su.x + pageNorm * 0.3) * 18.0), 1.0));
            if (su.y < bH) {
                col = float3(0.03, 0.02, 0.09) + float3(0.0, 0.9, 1.0) * smoothstep(bH - 0.004, bH, su.y) * 0.6;
            }
        }
        // Perspective 3D cyber grid below horizon
        if (su.y < 0.0) {
            float depth = 0.35 / max(-su.y, 0.015);
            float2 gridUv = float2(su.x * depth + pageNorm * 0.8, depth + timeSec * 1.4 + flyEase * 3.5);
            float gx = abs(fract(gridUv.x) - 0.5);
            float gz = abs(fract(gridUv.y) - 0.5);
            float line = smoothstep(0.06, 0.012, min(gx, gz));
            float fade = exp(-depth * 0.08) * mix(0.22, 1.0, fullReveal);
            float3 gridCol = mix(float3(0.95, 0.18, 0.72), float3(0.12, 0.92, 1.0), clamp(depth * 0.06, 0.0, 1.0));
            col = float3(0.02, 0.01, 0.06) * fullReveal + gridCol * line * fade;
        }
        return half4(clamp(col * visAlpha, 0.0, 1.0), 1.0);
    }

    // ------------------------------------------------------------------
    // 3: DEEP OCEAN ABYSS (volumetric light shafts + seabed caustics + bioluminescence)
    // ------------------------------------------------------------------
    if (sceneId > 2.5 && sceneId < 3.5) {
        float2 p = float2(uv.x + pageNorm * 0.25 + yaw * 0.15, uv.y - flyEase * 0.20 + pitch * 0.12);
        float depthGrad = clamp(0.55 - p.y * 0.75, 0.0, 1.0);
        float3 waterTop = float3(0.06, 0.58, 0.78);
        float3 waterDeep = float3(0.01, 0.06, 0.18);
        float3 col = mix(waterTop, waterDeep, depthGrad) * mix(0.18, 1.0, fullReveal);

        // Diagonal underwater volumetric sun rays
        float rayCoord = p.x * 3.2 - p.y * 1.4;
        float rays = pow(0.5 + 0.5 * sin(rayCoord * 2.5 + fbm2(float2(rayCoord, timeSec * 0.22)) * 3.5), 3.0);
        col += float3(0.28, 0.86, 1.00) * rays * smoothstep(-0.35, 0.45, p.y) * 0.48 * mix(0.35, 1.0, fullReveal);

        // Seabed sand & caustic ripples
        if (uv.y < -0.15) {
            float cNoise = ridge2(float2(p.x * 5.5, (uv.y + 0.5) * 9.0 + timeSec * 0.35));
            float caust = pow(clamp(cNoise, 0.0, 1.0), 3.2) * smoothstep(-0.15, -0.45, uv.y);
            col += float3(0.24, 0.92, 0.96) * caust * 0.55 * fullReveal;
        }
        // Bioluminescent plankton glow dots (visible even in AOD!)
        float2 bioUv = uv * 12.0 + float2(sin(timeSec * 0.25) * 0.4, timeSec * 0.12);
        float bioRnd = hash21(floor(bioUv));
        if (bioRnd > 0.92) {
            float d = length(fract(bioUv) - 0.5);
            float pulse = 0.5 + 0.5 * sin(timeSec * 2.2 + bioRnd * 30.0);
            float aodArea = smoothstep(0.62, 0.15, length(uv)) + fullReveal;
            col += float3(0.18, 0.95, 1.0) * smoothstep(0.22, 0.02, d) * pulse * clamp(aodArea, 0.0, 1.0);
        }
        return half4(clamp(col * visAlpha, 0.0, 1.0), 1.0);
    }

    // ------------------------------------------------------------------
    // 0: ARCTIC AURORA FJORD, 1: RED CANYON, 2: OBSIDIAN VOLCANIC CALDERA
    // ------------------------------------------------------------------
    if (fullReveal < 0.02 && (abs(uv.x) > 0.52 || uv.y > 0.36 || uv.y < -0.24)) {
        return half4(0.0, 0.0, 0.0, 1.0);
    }
    float3 skyTopCol = float3(0.02, 0.06, 0.16);
    float3 skyBotCol = float3(0.10, 0.26, 0.42);
    float3 ridgeNear = float3(0.06, 0.12, 0.22);
    float3 ridgeFar = float3(0.18, 0.32, 0.52);
    float3 highlightCol = float3(0.75, 0.92, 1.0);

    if (sceneId > 0.5 && sceneId < 1.5) {
        // RED CANYON
        skyTopCol = float3(0.16, 0.26, 0.52);
        skyBotCol = float3(0.96, 0.62, 0.42);
        ridgeNear = float3(0.56, 0.22, 0.12);
        ridgeFar = float3(0.84, 0.42, 0.24);
        highlightCol = float3(1.00, 0.78, 0.52);
    } else if (sceneId > 1.5) {
        // OBSIDIAN CALDERA VOLCANO
        skyTopCol = float3(0.04, 0.02, 0.06);
        skyBotCol = float3(0.32, 0.08, 0.06);
        ridgeNear = float3(0.07, 0.05, 0.07);
        ridgeFar = float3(0.18, 0.09, 0.10);
        highlightCol = float3(1.00, 0.38, 0.10);
    }

    float3 col = mix(skyBotCol, skyTopCol, clamp(uv.y + 0.45, 0.0, 1.0)) * fullReveal;

    // Aurora curtains for GLACIER_FJORD (visible dimly in AOD center too!)
    if (sceneId < 0.5) {
        float aurX = uv.x * 2.8 + pageNorm * 0.35 + timeSec * 0.08;
        float ribbonY = 0.16 + 0.12 * sin(aurX * 1.9 + fbm2(float2(aurX, timeSec * 0.12)) * 2.4);
        float ribbon = exp(-abs(uv.y - ribbonY) * 11.0) * smoothstep(-0.6, 0.5, uv.y);
        float curtain = 0.55 + 0.45 * sin(uv.x * 14.0 + timeSec * 0.5);
        float3 aurCol = mix(float3(0.10, 0.96, 0.66), float3(0.42, 0.32, 1.0), smoothstep(0.08, 0.35, uv.y));
        float aodAurMask = clamp(smoothstep(0.45, 0.1, abs(uv.x)) + fullReveal, 0.0, 1.0);
        col += aurCol * ribbon * curtain * 0.95 * aodAurMask;
    }

    // Parallax 3D mountain/canyon/volcano silhouette ridges with flyEase forward surge
    float flyZoom = lerp(1.0, 1.38, flyEase);
    float px = (uv.x + pageNorm * 0.14 + yaw * 0.12) / flyZoom;
    float py = (uv.y - flyEase * 0.10 + pitch * 0.08) / flyZoom;

    float farRidge = 0.12 * ridge2(float2(px * 2.4 + 1.2, 0.5)) + 0.06 * exp(-px * px * 3.0) - 0.02;
    float midRidge = 0.18 * ridge2(float2(px * 1.9 - 0.6, 2.1)) + 0.12 * exp(-px * px * 4.5) - 0.10;
    float nearPeak = 0.22 * exp(-abs(px) * 2.4) + 0.07 * ridge2(float2(px * 4.2, 4.7)) - 0.16;

    if (py < farRidge) {
        col = mix(col, ridgeFar, clamp(fullReveal + 0.2, 0.0, 1.0));
    }
    if (py < midRidge) {
        float rim = smoothstep(midRidge - 0.018, midRidge, py);
        col = mix(ridgeNear * 1.3, highlightCol, rim * 0.72) * mix(smoothstep(-0.22, 0.05, uv.y), 1.0, fullReveal);
    }
    if (py < nearPeak) {
        float rimN = smoothstep(nearPeak - 0.016, nearPeak, py);
        col = mix(ridgeNear, highlightCol, rimN * 0.85);
        // Glowing molten lava veins inside Volcanic Peak
        if (sceneId > 1.5) {
            float vein = exp(-abs(px + sin(py * 16.0) * 0.08) * 32.0) * smoothstep(-0.36, 0.06, py);
            float ember = noise2(float2(px * 16.0, py * 14.0 - timeSec * 0.3));
            col += float3(1.0, 0.42, 0.08) * vein * (0.65 + 0.65 * ember) * 1.6;
        }
        // Mirror fjord reflection in Arctic Aurora lower half on Lock/Home
        if (sceneId < 0.5 && uv.y < -0.18) {
            float ripple = 0.5 + 0.5 * sin(uv.y * 55.0 + timeSec * 1.4 + noise2(uv * 10.0) * 3.0);
            col = mix(col, float3(0.08, 0.58, 0.56) * ripple, fullReveal * 0.48);
        }
        if (fullReveal < 0.99) {
            float aodBottomFade = smoothstep(-0.26, -0.02, uv.y);
            col = mix(col * aodBottomFade, col, fullReveal);
        }
    }

    return half4(clamp(col * visAlpha, 0.0, 1.0), 1.0);
}
"""

@Composable
fun ScenicAndGeometrySuperWallpaperLayer(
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

    val sceneId = when (preset) {
        SuperWallpaperPreset.GLACIER_FJORD -> 0f
        SuperWallpaperPreset.RED_CANYON -> 1f
        SuperWallpaperPreset.VOLCANIC_PEAK -> 2f
        SuperWallpaperPreset.OCEAN_ABYSS -> 3f
        SuperWallpaperPreset.GEOMETRY_PRISM -> 4f
        SuperWallpaperPreset.LIQUID_SILK -> 5f
        SuperWallpaperPreset.CYBER_CITY -> 6f
        else -> 4f
    }

    val runtimeShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(SCENIC_GEOM_AGSL_SRC) }.getOrNull()
        } else {
            null
        }
    }
    val shaderBrush = remember(runtimeShader) { runtimeShader?.let { ShaderBrush(it) } }
    val fallbackPath = remember { Path() }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("scenic_super_wallpaper_${preset.name.lowercase()}")
    ) {
        val stageWake = if (isShowingLockOrAod) (wakeProgressProvider?.invoke() ?: wakeProgress).coerceIn(0f, 1f) else 1f
        val stageFly = (unlockFlyProgressProvider?.invoke() ?: unlockFlyProgress).coerceIn(0f, 1f)
        val effectiveAodVis = if (isShowingLockOrAod) (aodVisibilityProvider?.invoke() ?: aodVisibility).coerceIn(0f, 1f) else 1f
        val interactiveDrag = if (isShowingLockOrAod) (lockDragFractionProvider?.invoke() ?: lockDragFraction).coerceIn(0f, 1f) else 0f
        val curPageProg = homePageProgressProvider?.invoke() ?: homePageProgress
        val curDrawerProg = (drawerProgressProvider?.invoke() ?: drawerProgress).coerceIn(0f, 1f)
        val curBurnX = burnShiftXProvider?.invoke() ?: burnShiftX
        val curBurnY = burnShiftYProvider?.invoke() ?: burnShiftY
        val tilt = tiltProvider?.invoke() ?: Offset.Zero

        val wakeEase = scenicSmoothStep(0f, 1f, stageWake)
        val flyEase = scenicSmoothStep(0f, 1f, stageFly)
        val pageNorm = (curPageProg - 0.5f).coerceIn(-1.5f, 3.5f)
        val elapsedSec = elapsedSecState.floatValue

        if (runtimeShader != null && shaderBrush != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val yaw = tilt.x * 0.14f - curBurnX / size.width.coerceAtLeast(1f) * 0.25f
            val pitch = tilt.y * 0.10f - curDrawerProg * 0.08f + curBurnY / size.height.coerceAtLeast(1f) * 0.25f
            runtimeShader.setFloatUniform("uRes", size.width, size.height)
            runtimeShader.setFloatUniform("uCamAndPage", 0f, 0f, 0f, pageNorm)
            runtimeShader.setFloatUniform("uAngles", yaw, pitch, elapsedSec, sceneId)
            runtimeShader.setFloatUniform("uState", moodId, effectiveAodVis, wakeEase, flyEase)
            runtimeShader.setFloatUniform("uQualDrag", qualityMode.shaderLevel, interactiveDrag)
            drawRect(brush = shaderBrush)
        } else {
            val fullReveal = maxOf(wakeEase, flyEase)
            val accent = Color(preset.swatchColorHex)
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(
                        accent.copy(alpha = 0.55f * fullReveal * effectiveAodVis),
                        Color(0xFF0A0F1A).copy(alpha = fullReveal * effectiveAodVis),
                        Color.Black
                    )
                )
            )
            fallbackPath.reset()
            val w = size.width
            val h = size.height
            fallbackPath.moveTo(0f, h)
            fallbackPath.lineTo(w * 0.25f, h * 0.55f)
            fallbackPath.lineTo(w * 0.52f, h * 0.40f)
            fallbackPath.lineTo(w * 0.78f, h * 0.58f)
            fallbackPath.lineTo(w, h)
            fallbackPath.close()
            drawPath(
                fallbackPath,
                brush = Brush.verticalGradient(listOf(accent.copy(alpha = 0.9f), Color.Black)),
                alpha = effectiveAodVis
            )
        }
    }
}
