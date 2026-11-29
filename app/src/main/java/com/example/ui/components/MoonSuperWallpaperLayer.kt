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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.example.ui.customization.MoonQualityMode
import com.example.ui.customization.SuperWallpaperTimeMood
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

private fun moonSmoothStep(edge0: Float, edge1: Float, x: Float): Float {
    val t = ((x - edge0) / (edge1 - edge0).coerceAtLeast(0.0001f)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

// High-efficiency crisp monochrome 3D lunar shader (zero blur, single-pass Voronoi crater relief + zoom-adaptive quality tiers)
private const val MOON_LAYER_AGSL_SRC = """
uniform float2 uRes;
uniform float3 uMoonGeom;
uniform float3 uAngles;
uniform float3 uLightDir;
uniform float4 uMoodAndVis;
uniform float uQuality;

float hash31(float3 p) {
    p = fract(p * 0.1031);
    p += dot(p, p.yzx + 33.33);
    return fract((p.x + p.y) * p.z);
}

float3 hash33(float3 p) {
    p = fract(p * float3(0.1031, 0.1030, 0.0973));
    p += dot(p, p.yxz + 33.33);
    return fract((p.xxy + p.yxx) * p.zyx);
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
    float nx00 = mix(n000, n100, f.x);
    float nx10 = mix(n010, n110, f.x);
    float nx01 = mix(n001, n101, f.x);
    float nx11 = mix(n011, n111, f.x);
    return mix(mix(nx00, nx10, f.y), mix(nx01, nx11, f.y), f.z);
}

float fbm2(float3 p) {
    float v = 0.56 * noise3(p);
    v += 0.34 * noise3(p * 2.31 + float3(1.7, 2.3, 1.1));
    return v * 1.111;
}

float fbm3(float3 p) {
    float v = 0.52 * noise3(p);
    p = p * 2.27 + float3(1.7, 2.3, 1.1);
    v += 0.31 * noise3(p);
    p = p * 2.29 + float3(1.7, 2.3, 1.1);
    v += 0.17 * noise3(p);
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

float3 rotMed(float3 v) {
    return float3(
        dot(v, float3(0.866025, 0.500000, 0.000000)),
        dot(v, float3(-0.353553, 0.612372, 0.707107)),
        dot(v, float3(0.353553, -0.612372, 0.707107))
    );
}

float3 rotMedT(float3 v) {
    return float3(
        dot(v, float3(0.866025, -0.353553, 0.353553)),
        dot(v, float3(0.500000, 0.612372, -0.612372)),
        dot(v, float3(0.000000, 0.707107, 0.707107))
    );
}

float3 rotSmall(float3 v) {
    return float3(
        dot(v, float3(0.60, -0.80, 0.00)),
        dot(v, float3(0.48, 0.36, 0.80)),
        dot(v, float3(-0.64, -0.48, 0.60))
    );
}

float3 rotSmallT(float3 v) {
    return float3(
        dot(v, float3(0.60, 0.48, -0.64)),
        dot(v, float3(-0.80, 0.36, -0.48)),
        dot(v, float3(0.00, 0.80, 0.60))
    );
}

float computeMariaMask(float3 sp, float warp) {
    float3 nsp = normalize(sp + float3(warp - 0.5) * 0.15);
    float imbrium = smoothstep(0.56, 0.18, length(nsp - normalize(float3(-0.36, -0.32, 0.87))));
    float procellarum = smoothstep(0.68, 0.20, length(nsp - normalize(float3(-0.64, 0.02, 0.77))));
    float nubium = smoothstep(0.48, 0.16, length(nsp - normalize(float3(-0.34, 0.36, 0.87))));
    float serenitatis = smoothstep(0.34, 0.12, length(nsp - normalize(float3(0.42, -0.30, 0.86))));
    float tranquillitatis = smoothstep(0.38, 0.12, length(nsp - normalize(float3(0.54, -0.02, 0.84))));
    float crisium = smoothstep(0.22, 0.08, length(nsp - normalize(float3(0.76, -0.24, 0.60))));
    float fecunditatis = smoothstep(0.34, 0.12, length(nsp - normalize(float3(0.64, 0.18, 0.75))));
    float basins = max(
        max(max(imbrium, serenitatis), max(tranquillitatis, crisium)),
        max(max(fecunditatis, procellarum), nubium)
    );
    float globalSea = smoothstep(0.52, 0.78, warp - (nsp.x * 0.12));
    return clamp(max(basins * 0.96, globalSea * 0.62), 0.0, 1.0);
}

// Single-pass 8-cell 3D Voronoi craters (fast algebraic angular wobble, early-out before secondary hash & sqrt)
float4 craterFieldLayer(
    float3 p,
    float scale,
    float slopeAmp,
    float mariaMask,
    float mariaSupp,
    float peakChance
) {
    float3 base = floor(p - 0.5);
    float3 gradSum = float3(0.0);
    float hSum = 0.0;
    float keepProb = mix(0.88, 0.88 * (1.0 - mariaSupp), mariaMask);

    for (int ix = 0; ix <= 1; ix++) {
        for (int iy = 0; iy <= 1; iy++) {
            for (int iz = 0; iz <= 1; iz++) {
                float3 cell = base + float3(float(ix), float(iy), float(iz));
                float3 rnd = hash33(cell);
                float3 center = cell + 0.5 + (rnd - 0.5) * 0.36;
                float3 diff = p - center;
                float d2 = dot(diff, diff);
                if (d2 >= 0.36) continue;

                float rnd2 = hash31(cell * 1.73 + 19.3);
                if (rnd2 > keepProb) continue;

                float rad = mix(0.18, 0.45, fract(rnd.x * 7.31 + rnd.y * 13.17));
                float maxR = rad * 1.32;
                if (d2 >= maxR * maxR) continue;

                float d = sqrt(max(d2, 1e-6));
                float3 dir = diff / d;
                float wobble = 1.0 + 0.042 * (dir.x * dir.y - dir.z * 0.5);
                float u = (d / rad) * wobble;
                if (u >= 1.30) continue;

                float tRim = clamp(1.0 - abs(u - 0.94) / 0.36, 0.0, 1.0);
                float rimShape = tRim * tRim * (3.0 - 2.0 * tRim);
                float rimSign = (u < 0.94) ? 1.0 : -1.0;
                float drim_du = (tRim > 0.0 && tRim < 1.0)
                    ? (6.0 * tRim * (1.0 - tRim) * rimSign / 0.36)
                    : 0.0;

                float bowl = 0.0;
                float dbowl_du = 0.0;
                if (u < 0.94) {
                    float un = u / 0.94;
                    float q = clamp(1.0 - un * un, 0.0, 1.0);
                    bowl = -q * (0.58 + 0.42 * q);
                    dbowl_du = (0.58 + 0.84 * q) * (2.0 * un / 0.94);
                }

                float peak = 0.0;
                float dpeak_du = 0.0;
                if (rnd.z < peakChance && u < 0.25) {
                    float up = u / 0.25;
                    float qp = 1.0 - up * up;
                    peak = 0.34 * qp * qp;
                    dpeak_du = -0.34 * 4.0 * qp * up / 0.25;
                }

                float crisp = mix(0.55, 1.18, rnd2);
                float rimH = 0.24 * crisp;
                float bowlD = 0.86 * crisp;

                float hCell = rimH * rimShape + bowlD * bowl + peak;
                float dh_du = rimH * drim_du + bowlD * dbowl_du + dpeak_du;

                hSum += (hCell * 0.075) / scale;
                gradSum += dir * (dh_du / rad) * slopeAmp;
            }
        }
    }
    return float4(gradSum, hSum);
}

half4 main(float2 fragCoord) {
    float2 moonCenter = uMoonGeom.xy;
    float moonRad = max(uMoonGeom.z, 1.0);
    float yaw = uAngles.x;
    float pitch = uAngles.y;
    float timeSec = uAngles.z;
    float moodId = uMoodAndVis.x;
    float visAlpha = uMoodAndVis.y;
    float wakeEase = clamp(uMoodAndVis.z, 0.0, 1.0);
    float flyEase = clamp(uMoodAndVis.w, 0.0, 1.0);

    float2 rel = (fragCoord - moonCenter) / moonRad;
    float r2 = dot(rel, rel);
    float rDist = sqrt(r2);

    // Stars: strictly hidden on AOD (wakeEase == 0) and during Home->AOD pull-back. Move DOWN-RIGHT toward AOD; UP when waking to Lock Screen.
    float starVis = smoothstep(0.06, 0.78, wakeEase * (1.0 - flyEase * 0.85));
    float stars = 0.0;
    if (starVis > 0.005) {
        float toAod = 1.0 - wakeEase;
        float2 starScreenShift = float2(0.24 * toAod, 0.34 * toAod)
                               - float2(yaw * 0.018, pitch * 0.012);
        float2 starUv = (fragCoord / max(uRes.x, 1.0)) - starScreenShift;
        float starBright = starLayer(starUv, 14.0, timeSec, 1.0, 0.962) * 0.95;
        float starFine = starLayer(starUv + float2(0.37, 0.19), 26.0, timeSec * 1.15, 7.0, 0.968) * 0.65;
        stars = (starBright + starFine) * starVis;
    }
    float3 spaceCol = float3(stars * 0.90, stars * 0.94, stars * 1.0);

    if (r2 >= 1.0) {
        return half4(clamp(spaceCol * visAlpha, 0.0, 1.0), 1.0);
    }

    float z = sqrt(max(1.0 - r2, 0.0));
    float3 viewNormal = float3(rel.x, rel.y, z);
    float3 spherePos = normalize(rotateSphere(viewNormal, yaw, pitch));
    float3 lightInSphere = normalize(rotateSphere(uLightDir, yaw, pitch));
    float3 viewInSphere = normalize(rotateSphere(float3(0.0, 0.0, 1.0), yaw, pitch));

    // Compute macro illumination early so deep night-side pixels skip expensive multi-scale Voronoi craters
    float ndotlMacro = dot(spherePos, lightInSphere);
    float macroGate = smoothstep(-0.07, 0.12, ndotlMacro);
    bool isLitHemisphere = ndotlMacro > -0.12;

    // Crisp monochrome albedo noises (tiered noise octaves without any smoothing or blur)
    float warpFbm = fbm2(spherePos * 2.9);
    float fineFbm = isLitHemisphere
        ? ((uQuality > 0.5) ? fbm3(spherePos * 11.5) : fbm2(spherePos * 11.5))
        : 0.5;
    float microRegolith = (isLitHemisphere && uQuality > 0.5)
        ? noise3(spherePos * 58.0)
        : (isLitHemisphere ? noise3(spherePos * 38.0) : 0.5);
    float mariaMask = computeMariaMask(spherePos, warpFbm);
    float ridgeCenter = isLitHemisphere ? noise3(spherePos * 22.0) : 0.5;
    float ridgeSignal = isLitHemisphere ? (1.0 - abs(noise3(spherePos * 14.0) - 0.5) * 2.0) : 0.5;

    // Jagged lunar mountain escarpment along maria/highland shore borders
    float shoreBand = isLitHemisphere ? (smoothstep(0.08, 0.48, mariaMask) * smoothstep(0.90, 0.48, mariaMask)) : 0.0;
    float mtnFbm = (isLitHemisphere && shoreBand > 0.02)
        ? ((uQuality > 1.5)
            ? fbm3(spherePos * 21.0 + warpFbm * 1.4)
            : fbm2(spherePos * 21.0 + warpFbm * 1.4))
        : 0.5;
    float mtnNoise = 1.0 - abs(mtnFbm - 0.5) * 2.0;
    float mtnCrag = pow(clamp(mtnNoise, 0.0, 1.0), 1.35) * shoreBand;

    // Zoom-adaptive crisp 3D crater layers based on user's MoonQualityMode (0 = Low, 1 = Medium, 2 = High)
    float4 cMacro = float4(0.0);
    float4 cMed = float4(0.0);
    float4 cSmall = float4(0.0);
    float4 cMicro = float4(0.0);
    float4 cUltra = float4(0.0);

    if (isLitHemisphere) {
        if (uQuality < 0.5) {
            if (moonRad <= 700.0) {
                cMacro = craterFieldLayer(spherePos * 3.3, 3.3, 0.145, mariaMask, 0.82, 0.48);
                cMed = craterFieldLayer(rotMed(spherePos * 8.6), 8.6, 0.135, mariaMask, 0.62, 0.22);
            } else {
                cMed = craterFieldLayer(rotMed(spherePos * 8.6), 8.6, 0.135, mariaMask, 0.62, 0.22);
                cSmall = craterFieldLayer(rotSmall(spherePos * 22.0), 22.0, 0.125, mariaMask, 0.42, 0.0);
            }
        } else if (uQuality < 1.5) {
            if (moonRad <= 700.0) {
                cMacro = craterFieldLayer(spherePos * 3.3, 3.3, 0.145, mariaMask, 0.82, 0.48);
                cMed = craterFieldLayer(rotMed(spherePos * 8.6), 8.6, 0.135, mariaMask, 0.62, 0.22);
                cSmall = craterFieldLayer(rotSmall(spherePos * 19.8), 19.8, 0.122, mariaMask, 0.44, 0.0);
            } else {
                cMed = craterFieldLayer(rotMed(spherePos * 8.6), 8.6, 0.135, mariaMask, 0.62, 0.22);
                cSmall = craterFieldLayer(rotSmall(spherePos * 19.8), 19.8, 0.122, mariaMask, 0.44, 0.0);
                cMicro = craterFieldLayer(rotMed(rotSmall(spherePos * 43.0)), 43.0, 0.095, mariaMask, 0.26, 0.0);
            }
        } else {
            cMacro = craterFieldLayer(spherePos * 3.3, 3.3, 0.145, mariaMask, 0.82, 0.48);
            cMed = craterFieldLayer(rotMed(spherePos * 8.6), 8.6, 0.135, mariaMask, 0.62, 0.22);
            cSmall = craterFieldLayer(rotSmall(spherePos * 19.8), 19.8, 0.122, mariaMask, 0.44, 0.0);
            if (moonRad > 170.0) {
                cMicro = craterFieldLayer(rotMed(rotSmall(spherePos * 43.0)), 43.0, 0.095, mariaMask, 0.26, 0.0);
            }
            if (moonRad > 1050.0) {
                cUltra = craterFieldLayer(rotSmall(spherePos * 88.0), 88.0, 0.075, mariaMask, 0.18, 0.0);
            }
        }
    }

    // Mountain & surface roughness normal perturbation using single-sided tangents (halves noise taps vs symmetric)
    float mtnGradScale = 0.09 + shoreBand * 0.22;
    float ridgeGradA = isLitHemisphere ? (noise3((spherePos + float3(0.010, 0.0, 0.0)) * 22.0) - ridgeCenter) * mtnGradScale : 0.0;
    float ridgeGradB = isLitHemisphere ? (noise3((spherePos + float3(0.0, 0.010, 0.0)) * 22.0) - ridgeCenter) * mtnGradScale : 0.0;

    float3 cMacroGrad = cMacro.xyz;
    float3 cMedGrad = rotMedT(cMed.xyz);
    float3 totalGrad = cMacroGrad
                     + cMedGrad
                     + rotSmallT(cSmall.xyz)
                     + rotSmallT(rotMedT(cMicro.xyz))
                     + rotSmallT(cUltra.xyz)
                     + float3(ridgeGradA, ridgeGradB, (microRegolith - 0.5) * 0.045);

    float3 tangentGrad = totalGrad - spherePos * dot(totalGrad, spherePos);
    float3 bumpedNormal = normalize(spherePos - tangentGrad);

    // Zero-extra-loop bright crater rims & ejecta rays derived directly from Voronoi crater heights
    float totalHeight = cMacro.w + cMed.w + cSmall.w + cMicro.w + cUltra.w + mtnCrag * 0.012;
    float rimHighlight = clamp(max(cMacro.w, 0.0) * 24.0 + max(cMed.w, 0.0) * 38.0 + max(cSmall.w, 0.0) * 52.0, 0.0, 1.0);
    float ejectaRays = rimHighlight * (0.55 + 0.45 * ridgeSignal);
    float cavityShade = clamp(1.0 + totalHeight * 14.5, 0.64, 1.18);

    // Monochrome white/gray lunar regolith palette
    float3 highlandCol = float3(0.84, 0.85, 0.88);
    float3 mariaCol = float3(0.16, 0.17, 0.20);
    float3 brightEjecta = float3(0.97, 0.98, 1.0);

    if (moodId > 0.5 && moodId < 1.5) {
        highlandCol = float3(0.89, 0.90, 0.93);
        mariaCol = float3(0.20, 0.22, 0.26);
    } else if (moodId > 1.5) {
        highlandCol = float3(0.78, 0.80, 0.83);
        mariaCol = float3(0.12, 0.13, 0.16);
    }

    float3 albedo = mix(highlandCol, mariaCol, mariaMask * 0.92);
    albedo *= mix(0.86, 1.10, fineFbm);
    albedo *= mix(0.93, 1.06, microRegolith);
    albedo = mix(albedo, highlandCol * 0.94, ridgeSignal * mariaMask * 0.18);
    albedo = mix(albedo, highlandCol * 1.03, mtnCrag * 0.72);
    albedo = mix(albedo, brightEjecta, clamp(ejectaRays, 0.0, 0.85) * 0.48);
    albedo *= cavityShade;

    // Zero-extra-loop analytical bowl & terminator self-shadowing from primary crater gradient + depth
    float selfShadow = 1.0;
    if (ndotlMacro > -0.04) {
        float3 lightTangRaw = lightInSphere - spherePos * ndotlMacro;
        float ltLen = length(lightTangRaw);
        if (ltLen > 0.001) {
            float3 lightTang = lightTangRaw / ltLen;
            float slopeTowardSun = dot(cMacroGrad + cMedGrad, lightTang);
            float bowlDepth = max(-(cMacro.w + cMed.w), 0.0) * 18.0;
            float estHorizonSlope = slopeTowardSun * 1.15 + bowlDepth * 0.42;
            float sunElev = max(ndotlMacro, 0.0) / sqrt(max(1.0 - ndotlMacro * ndotlMacro, 0.02));
            selfShadow = smoothstep(estHorizonSlope - 0.18, estHorizonSlope + 0.12, sunElev);
        }
    }

    // Lommel-Seeliger + Lambertian dusty regolith reflectance
    float ndotl = dot(bumpedNormal, lightInSphere);
    float ndotv = max(dot(bumpedNormal, viewInSphere), 0.08);
    float directLight = max(ndotl, 0.0);
    float lommelSeeliger = directLight / max(directLight + ndotv * 0.85, 0.12);
    float regolithIllum = mix(directLight, lommelSeeliger * 1.15, 0.42) * selfShadow * macroGate;

    float earthshine = 0.024 * (1.0 - macroGate) * (0.7 + 0.3 * cavityShade);
    float innerRim = pow(1.0 - max(viewNormal.z, 0.0), 18.0) * smoothstep(-0.02, 0.45, ndotlMacro) * 0.18;

    float3 litMoon = albedo * (0.015 + regolithIllum * 1.05 + earthshine);
    litMoon += float3(0.95, 0.97, 1.0) * innerRim;

    float edgeAA = smoothstep(1.0, 0.994, rDist);
    float3 finalCol = mix(spaceCol, litMoon, edgeAA) * visAlpha;
    return half4(clamp(finalCol, 0.0, 1.0), 1.0);
}
"""

private data class FallbackCraterSpec(
    val nx: Float,
    val ny: Float,
    val radiusFrac: Float,
    val depth: Float
)

@Composable
fun MoonSuperWallpaperLayer(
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

    // Keep elapsedSec in a snapshot state read ONLY inside Canvas draw lambda to prevent 60-120fps recomposition lag!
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
        var lastFrameNanos = 0L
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

                val isHidden = lockOrAod && curAodVis <= 0.005f
                if (isHidden) {
                    lastFrameNanos = frameNanos
                    lastTickNanos = frameNanos
                    return@withFrameNanos
                }
                if (lastFrameNanos == 0L) {
                    lastFrameNanos = frameNanos
                    lastTickNanos = frameNanos
                    return@withFrameNanos
                }
                val transitioning = (lockOrAod && (curWake in 0.001f..0.999f || curDrag > 0.001f)) ||
                    (!lockOrAod && (curFly in 0.001f..0.999f ||
                        curDrawer > 0.001f ||
                        curLaunch > 0.001f ||
                        abs(curPage - curPage.roundToInt()) > 0.005f))

                val minTickIntervalNs = when {
                    transitioning -> 0L // Every vsync during swipe / unlock / drag
                    latestQuality == MoonQualityMode.LOW -> 45_000_000L // ~22fps calm spin when idle
                    latestQuality == MoonQualityMode.MEDIUM -> 33_000_000L // ~30fps calm spin when idle
                    else -> 25_000_000L // ~40fps calm spin when idle in High
                }
                if (frameNanos - lastTickNanos >= minTickIntervalNs) {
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

    val effectiveMood = remember(timeMood) {
        resolveEffectiveSuperMood(timeMood)
    }
    val moodId = when (effectiveMood) {
        SuperWallpaperTimeMood.CRISP_DAY, SuperWallpaperTimeMood.AUTO -> 0f
        SuperWallpaperTimeMood.DAWN -> 1f
        SuperWallpaperTimeMood.NIGHT -> 2f
    }

    val runtimeShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(MOON_LAYER_AGSL_SRC) }.getOrNull()
        } else {
            null
        }
    }
    val shaderBrush = remember(runtimeShader) {
        runtimeShader?.let { ShaderBrush(it) }
    }
    val fallbackSpherePath = remember { Path() }

    val fallbackStars = remember {
        listOf(
            Triple(0.11f, 0.09f, 1.5f),
            Triple(0.24f, 0.16f, 1.1f),
            Triple(0.39f, 0.06f, 1.7f),
            Triple(0.55f, 0.12f, 1.2f),
            Triple(0.71f, 0.08f, 1.4f),
            Triple(0.16f, 0.28f, 1.0f),
            Triple(0.32f, 0.34f, 1.3f),
            Triple(0.08f, 0.44f, 1.5f),
            Triple(0.22f, 0.56f, 1.1f),
            Triple(0.14f, 0.68f, 1.4f),
            Triple(0.29f, 0.77f, 1.0f),
            Triple(0.47f, 0.85f, 1.3f),
            Triple(0.68f, 0.88f, 1.2f),
            Triple(0.84f, 0.80f, 1.5f)
        )
    }

    val fallbackCraters = remember {
        listOf(
            FallbackCraterSpec(-0.34f, -0.10f, 0.11f, 0.85f),
            FallbackCraterSpec(-0.18f, 0.46f, 0.14f, 0.95f),
            FallbackCraterSpec(0.16f, 0.54f, 0.12f, 0.85f),
            FallbackCraterSpec(-0.42f, 0.28f, 0.09f, 0.80f),
            FallbackCraterSpec(0.04f, 0.26f, 0.08f, 0.75f),
            FallbackCraterSpec(0.32f, 0.36f, 0.10f, 0.85f),
            FallbackCraterSpec(0.48f, -0.32f, 0.09f, 0.70f),
            FallbackCraterSpec(-0.08f, -0.52f, 0.10f, 0.75f),
            FallbackCraterSpec(-0.56f, -0.02f, 0.08f, 0.75f),
            FallbackCraterSpec(0.54f, 0.12f, 0.07f, 0.65f),
            FallbackCraterSpec(-0.24f, 0.66f, 0.08f, 0.80f),
            FallbackCraterSpec(0.22f, -0.02f, 0.06f, 0.65f),
            FallbackCraterSpec(-0.06f, 0.06f, 0.055f, 0.60f),
            FallbackCraterSpec(0.38f, 0.54f, 0.07f, 0.70f),
            FallbackCraterSpec(-0.46f, -0.38f, 0.075f, 0.70f)
        )
    }

    val qualityLevel = qualityMode.shaderLevel
    val densityPx = density.density

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("moon_super_wallpaper_layer")
    ) {
        val fullW = size.width.coerceAtLeast(1f)
        val fullH = size.height.coerceAtLeast(1f)
        val minDim = minOf(fullW, fullH)
        val diag = sqrt(fullW * fullW + fullH * fullH)

        val stageWake = if (isShowingLockOrAod) (wakeProgressProvider?.invoke() ?: wakeProgress).coerceIn(0f, 1f) else 1f
        val stageFly = (unlockFlyProgressProvider?.invoke() ?: unlockFlyProgress).coerceIn(0f, 1f)
        val effectiveAodVis = if (isShowingLockOrAod) (aodVisibilityProvider?.invoke() ?: aodVisibility).coerceIn(0f, 1f) else 1f
        val interactiveDrag = if (isShowingLockOrAod) (lockDragFractionProvider?.invoke() ?: lockDragFraction).coerceIn(0f, 1f) else 0f
        val curPageProg = homePageProgressProvider?.invoke() ?: homePageProgress
        val curDrawerProg = (drawerProgressProvider?.invoke() ?: drawerProgress).coerceIn(0f, 1f)
        val curLaunchProg = (appLaunchProgressProvider?.invoke() ?: appLaunchProgress).coerceIn(0f, 1f)
        val curBurnX = burnShiftXProvider?.invoke() ?: burnShiftX
        val curBurnY = burnShiftYProvider?.invoke() ?: burnShiftY
        val tilt = tiltProvider?.invoke()
        val tx = tilt?.x ?: tiltX
        val ty = tilt?.y ?: tiltY

        val wakeEase = moonSmoothStep(0f, 1f, stageWake)
        val flyEase = moonSmoothStep(0f, 1f, stageFly)

        // Centered AOD Moon (matches Mi9 Super Wallpaper AOD with overlapping left-aligned clock)
        val aodCx = fullW * 0.52f + (curBurnX * (1f - wakeEase))
        val aodCy = fullH * 0.42f + (curBurnY * (1f - wakeEase))
        val aodRadius = minDim * 0.275f

        // Large right-hand Lock Screen Moon (leaves dark starry space on top-left for clock)
        val lockCx = fullW * 0.84f + (interactiveDrag * -fullW * 0.10f)
        val lockCy = fullH * 0.48f + (interactiveDrag * -fullH * 0.06f)
        val lockRadius = minDim * (0.74f + interactiveDrag * 0.08f)

        // Fullscreen Home Screen Moon dive: fills 100% of screen onto Mare + highland mountain escarpment
        val pageNorm = (curPageProg - 0.5f).coerceIn(-1.5f, 3.5f)
        val launchZoomMult = lerp(1f, wallpaperTargetScale.coerceIn(0.88f, 1.35f), curLaunchProg)
        val drawerZoomMult = 1f - (curDrawerProg * 0.08f)
        val homeCx = fullW * (0.48f - pageNorm * 0.085f)
        val homeCy = fullH * (0.50f - curDrawerProg * 0.03f)
        val homeRadius = diag * 1.58f * launchZoomMult * drawerZoomMult

        val baseCx = lerp(aodCx, lockCx, wakeEase)
        val baseCy = lerp(aodCy, lockCy, wakeEase)
        val baseR = lerp(aodRadius, lockRadius, wakeEase).coerceAtLeast(1f)

        val zoomRatio = (homeRadius / baseR).coerceAtLeast(1f)
        val moonRadius = baseR * zoomRatio.pow(flyEase)
        val camCenterT = if (zoomRatio > 1.05f) {
            ((1f - zoomRatio.pow(-flyEase)) / (1f - 1f / zoomRatio)).coerceIn(0f, 1f)
        } else {
            flyEase
        }
        val moonCx = lerp(baseCx, homeCx, camCenterT) + tx * 14f * densityPx
        val moonCy = lerp(baseCy, homeCy, camCenterT) + ty * 10f * densityPx

        val yawAod = 0.08f
        val yawLock = 0.68f + interactiveDrag * 0.24f
        val yawHome = -0.08f + (pageNorm * 0.14f) + (curDrawerProg * 0.06f) + (curLaunchProg * 0.04f)
        val baseYaw = lerp(lerp(yawAod, yawLock, wakeEase), yawHome, flyEase) + tx * 0.05f

        val pitchAod = -0.10f
        val pitchLock = 0.08f
        val pitchHome = 0.02f + (curDrawerProg * 0.03f)
        val rotPitch = lerp(lerp(pitchAod, pitchLock, wakeEase), pitchHome, flyEase) + ty * 0.05f

        val lx = lerp(lerp(-0.56f, -0.74f, wakeEase), -0.62f, flyEase)
        val ly = lerp(lerp(-0.34f, -0.30f, wakeEase), -0.22f, flyEase)
        val lz = lerp(lerp(0.75f, 0.59f, wakeEase), 0.75f, flyEase)
        val lLen = sqrt(lx * lx + ly * ly + lz * lz).coerceAtLeast(0.001f)
        val normLx = lx / lLen
        val normLy = ly / lLen
        val normLz = lz / lLen

        val spinRate = lerp(0.032f, 0.004f, flyEase)
        val elapsedSec = elapsedSecState.floatValue
        val rotYaw = baseYaw + elapsedSec * spinRate

        if (runtimeShader != null && shaderBrush != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runtimeShader.setFloatUniform("uRes", size.width, size.height)
            runtimeShader.setFloatUniform("uMoonGeom", moonCx, moonCy, moonRadius)
            runtimeShader.setFloatUniform("uAngles", rotYaw, rotPitch, elapsedSec)
            runtimeShader.setFloatUniform("uLightDir", normLx, normLy, normLz)
            runtimeShader.setFloatUniform("uMoodAndVis", moodId, effectiveAodVis, wakeEase, flyEase)
            runtimeShader.setFloatUniform("uQuality", qualityLevel)
            drawRect(brush = shaderBrush)
        } else {
            drawRect(Color.Black)

            val starVis = moonSmoothStep(0.06f, 0.78f, wakeEase * (1f - flyEase * 0.85f)) * effectiveAodVis
            if (starVis > 0.01f) {
                val toAod = 1f - wakeEase
                val shiftX = size.width * 0.24f * toAod
                val shiftY = size.width * 0.34f * toAod
                fallbackStars.forEachIndexed { idx, (nx, ny, radiusDp) ->
                    val twinkle = 0.62f + 0.38f * sin((elapsedSec * 1.4f + idx * 1.3f).toDouble()).toFloat()
                    drawCircle(
                        color = Color(0xFFF0F4FF).copy(alpha = 0.85f * twinkle * starVis),
                        radius = radiusDp.dp.toPx() * 0.55f,
                        center = Offset(
                            x = size.width * nx + shiftX + rotYaw * -6f,
                            y = size.height * ny + shiftY + rotPitch * -6f
                        )
                    )
                }
            }

            fallbackSpherePath.reset()
            fallbackSpherePath.addOval(
                Rect(
                    moonCx - moonRadius,
                    moonCy - moonRadius,
                    moonCx + moonRadius,
                    moonCy + moonRadius
                )
            )
            clipPath(fallbackSpherePath) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFF3F5F8).copy(alpha = effectiveAodVis),
                            Color(0xFF9EA5AF).copy(alpha = effectiveAodVis),
                            Color(0xFF282C33).copy(alpha = effectiveAodVis)
                        ),
                        center = Offset(moonCx + normLx * moonRadius * 0.35f, moonCy + normLy * moonRadius * 0.35f),
                        radius = moonRadius * 1.35f
                    ),
                    radius = moonRadius,
                    center = Offset(moonCx, moonCy)
                )
                drawCircle(
                    color = Color(0xFF31353D).copy(alpha = 0.52f * effectiveAodVis),
                    radius = moonRadius * 0.38f,
                    center = Offset(moonCx - moonRadius * 0.24f, moonCy - moonRadius * 0.26f)
                )
                drawCircle(
                    color = Color(0xFF2B2F37).copy(alpha = 0.58f * effectiveAodVis),
                    radius = moonRadius * 0.30f,
                    center = Offset(moonCx + moonRadius * 0.28f, moonCy - moonRadius * 0.12f)
                )
                val fallbackCount = when (qualityMode) {
                    MoonQualityMode.LOW -> 8
                    MoonQualityMode.MEDIUM -> 12
                    MoonQualityMode.HIGH -> fallbackCraters.size
                }
                fallbackCraters.take(fallbackCount).forEach { c ->
                    val cx = moonCx + c.nx * moonRadius
                    val cy = moonCy + c.ny * moonRadius
                    val cr = c.radiusFrac * moonRadius
                    drawCircle(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color(0xFF1A1D22).copy(alpha = c.depth * 0.65f * effectiveAodVis),
                                Color(0xFFDDE2EA).copy(alpha = c.depth * 0.45f * effectiveAodVis)
                            ),
                            start = Offset(cx + normLx * cr, cy + normLy * cr),
                            end = Offset(cx - normLx * cr, cy - normLy * cr)
                        ),
                        radius = cr,
                        center = Offset(cx, cy)
                    )
                }
            }
        }
    }
}
