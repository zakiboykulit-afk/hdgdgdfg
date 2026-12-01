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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.example.ui.customization.MoonQualityMode
import com.example.ui.customization.SuperWallpaperPreset
import com.example.ui.customization.SuperWallpaperTimeMood
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

private fun planetarySmoothStep(edge0: Float, edge1: Float, x: Float): Float {
    val t = ((x - edge0) / (edge1 - edge0).coerceAtLeast(0.0001f)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

// Unified high-speed zero-blur AGSL 3D Super Wallpaper shader:
// uPresetId: 0=Mars, 1=Earth, 2=Saturn, 3=Clouds, 4=Jupiter, 5=Neptune, 6=BlackHole, 7=SolarEclipse, 8=OrionNebula
private const val PLANETARY_AGSL_SRC = """
uniform float2 uRes;
uniform float3 uGeom;
uniform float3 uAngles;
uniform float3 uLightDir;
uniform float4 uMoodAndVis;
uniform float2 uPresetAndQual;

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
    return mix(
        mix(mix(n000, n100, f.x), mix(n010, n110, f.x), f.y),
        mix(mix(n001, n101, f.x), mix(n011, n111, f.x), f.y),
        f.z
    );
}

float fbm2(float3 p) {
    return (0.58 * noise3(p) + 0.34 * noise3(p * 2.27 + float3(1.7, 2.3, 1.1))) * 1.087;
}

float fbm3(float3 p) {
    float v = 0.52 * noise3(p);
    p = p * 2.25 + float3(1.7, 2.3, 1.1);
    v += 0.31 * noise3(p);
    p = p * 2.31 + float3(1.7, 2.3, 1.1);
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

// Fast single-pass 3D Voronoi craters for Mars
float4 marsCraterLayer(float3 p, float scale, float slopeAmp) {
    float3 base = floor(p - 0.5);
    float3 gradSum = float3(0.0);
    float hSum = 0.0;
    for (int ix = 0; ix <= 1; ix++) {
        for (int iy = 0; iy <= 1; iy++) {
            for (int iz = 0; iz <= 1; iz++) {
                float3 cell = base + float3(float(ix), float(iy), float(iz));
                float3 rnd = hash33(cell);
                float3 center = cell + 0.5 + (rnd - 0.5) * 0.36;
                float3 diff = p - center;
                float d2 = dot(diff, diff);
                if (d2 >= 0.34) continue;
                float rnd2 = hash31(cell * 1.73 + 19.3);
                if (rnd2 > 0.72) continue;
                float rad = mix(0.16, 0.42, fract(rnd.x * 7.31 + rnd.y * 13.17));
                float maxR = rad * 1.28;
                if (d2 >= maxR * maxR) continue;
                float d = sqrt(max(d2, 1e-6));
                float3 dir = diff / d;
                float wobble = 1.0 + 0.04 * (dir.x * dir.y - dir.z * 0.5);
                float u = (d / rad) * wobble;
                if (u >= 1.26) continue;

                float tRim = clamp(1.0 - abs(u - 0.94) / 0.34, 0.0, 1.0);
                float rimShape = tRim * tRim * (3.0 - 2.0 * tRim);
                float rimSign = (u < 0.94) ? 1.0 : -1.0;
                float drim_du = (tRim > 0.0 && tRim < 1.0)
                    ? (6.0 * tRim * (1.0 - tRim) * rimSign / 0.34)
                    : 0.0;

                float bowl = 0.0;
                float dbowl_du = 0.0;
                if (u < 0.94) {
                    float un = u / 0.94;
                    float q = clamp(1.0 - un * un, 0.0, 1.0);
                    bowl = -q * (0.58 + 0.42 * q);
                    dbowl_du = (0.58 + 0.84 * q) * (2.0 * un / 0.94);
                }
                float crisp = mix(0.50, 1.15, rnd2);
                float hCell = (0.20 * rimShape + 0.78 * bowl) * crisp;
                float dh_du = (0.20 * drim_du + 0.78 * dbowl_du) * crisp;
                hSum += (hCell * 0.075) / scale;
                gradSum += dir * (dh_du / rad) * slopeAmp;
            }
        }
    }
    return float4(gradSum, hSum);
}

// Saturn concentric ring alpha + icy champagne color
float4 saturnRingSample(float rr) {
    if (rr < 1.24 || rr > 2.38) return float4(0.0);
    float ringsFine = 0.5 + 0.5 * sin(rr * 92.0 + sin(rr * 31.0) * 1.8);
    float ringBand = 0.5 + 0.5 * sin(rr * 24.0);
    float alpha = 0.0;
    float3 col = float3(0.86, 0.80, 0.70);

    if (rr < 1.52) {
        // C-Ring: delicate sheer slate-amber inner gauze
        alpha = smoothstep(1.24, 1.32, rr) * (0.22 + 0.16 * ringsFine);
        col = float3(0.62, 0.56, 0.50);
    } else if (rr < 1.94) {
        // B-Ring: dense bright icy cream & gold ringlets
        alpha = 0.86 + 0.12 * ringsFine;
        col = mix(float3(0.95, 0.89, 0.77), float3(0.76, 0.68, 0.58), ringBand * 0.55 + ringsFine * 0.25);
    } else if (rr < 2.02) {
        // Cassini Division: dramatic dark gap
        alpha = 0.05;
        col = float3(0.18, 0.16, 0.15);
    } else {
        // A-Ring with sharp Encke gap around 2.26
        float outerEdge = smoothstep(2.38, 2.35, rr);
        float encke = 1.0 - smoothstep(0.014, 0.0, abs(rr - 2.26)) * 0.88;
        alpha = (0.64 + 0.16 * ringsFine) * outerEdge * encke;
        col = mix(float3(0.88, 0.83, 0.74), float3(0.70, 0.65, 0.58), ringsFine * 0.45);
    }
    return float4(col, clamp(alpha, 0.0, 0.96));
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
    float presetId = uPresetAndQual.x;
    float qual = uPresetAndQual.y;

    float2 rel = (fragCoord - center) / rad;
    float r2 = dot(rel, rel);
    float rDist = sqrt(r2);

    // Stars: strictly hidden on AOD and during direct Home -> AOD zoom out
    float starVis = smoothstep(0.06, 0.78, wakeEase * (1.0 - flyEase * 0.85));
    float stars = 0.0;
    if (starVis > 0.005) {
        float toAod = 1.0 - wakeEase;
        float2 starShift = float2(0.24 * toAod, 0.34 * toAod) - float2(yaw * 0.018, pitch * 0.012);
        float2 starUv = (fragCoord / max(uRes.x, 1.0)) - starShift;
        stars = (starLayer(starUv, 14.0, timeSec, 1.0, 0.962) * 0.95
               + starLayer(starUv + float2(0.37, 0.19), 26.0, timeSec * 1.15, 7.0, 0.968) * 0.65) * starVis;
    }
    float3 spaceCol = float3(stars * 0.90, stars * 0.94, stars * 1.0);

    // SPECIAL CASE: SATURN (presetId around 2.0) — 3D planet + analytical ray-plane front/back icy rings + mutual shadows!
    if (presetId > 1.5 && presetId < 2.5) {
        float3 rn = normalize(rotateSphere(normalize(float3(-0.22, 0.89, 0.40)), 0.04 * sin(timeSec * 0.25), 0.12 * flyEase));
        float3 pRing = float3(rel.x, rel.y, -(rel.x * rn.x + rel.y * rn.y) / (abs(rn.z) > 0.08 ? rn.z : 0.08));
        float ringR2 = dot(pRing, pRing);

        float3 outCol = spaceCol;
        bool hitSphere = r2 < 1.0;
        float zSph = hitSphere ? sqrt(max(1.0 - r2, 0.0)) : -10.0;

        if (hitSphere) {
            float3 viewNorm = float3(rel.x, rel.y, zSph);
            float rawNdl = dot(viewNorm, uLightDir);
            float3 sp = normalize(rotateSphere(viewNorm, yaw, pitch));
            float bandsNoise = (qual > 0.5) ? fbm3(sp * float3(2.5, 16.0, 2.5)) : fbm2(sp * float3(2.5, 14.0, 2.5));
            float storm = (rawNdl > -0.12) ? noise3(sp * 11.0 + float3(bandsNoise * 1.6)) : 0.5;
            float lat = sp.y + (bandsNoise - 0.5) * 0.11;

            float3 gold = float3(0.92, 0.81, 0.62);
            float3 cream = float3(0.98, 0.93, 0.82);
            float3 ocher = float3(0.71, 0.55, 0.37);
            float3 polar = float3(0.58, 0.63, 0.66);
            if (moodId > 0.5 && moodId < 1.5) {
                gold = float3(0.98, 0.78, 0.58);
                ocher = float3(0.76, 0.48, 0.35);
            } else if (moodId > 1.5) {
                gold = float3(0.84, 0.75, 0.62);
                ocher = float3(0.56, 0.46, 0.36);
            }

            float bandWave = 0.5 + 0.5 * sin(lat * 26.0 + bandsNoise * 3.0);
            float3 alb = mix(ocher, gold, smoothstep(0.15, 0.85, bandWave));
            alb = mix(alb, cream, smoothstep(0.60, 0.95, sin(lat * 13.0) * 0.5 + 0.5) * 0.65);
            alb = mix(alb, polar, smoothstep(0.76, 0.96, abs(sp.y)));
            alb *= mix(0.92, 1.07, storm);

            // Shadow cast by rings onto Saturn globe (skip on dark hemisphere)
            float ringCastShadow = 1.0;
            if (rawNdl > -0.10) {
                float tHit = -dot(viewNorm, rn) / (abs(dot(uLightDir, rn)) > 0.05 ? dot(uLightDir, rn) : 0.05);
                if (tHit > 0.0) {
                    float3 hitP = viewNorm + uLightDir * tHit;
                    float hitR2 = dot(hitP, hitP);
                    if (hitR2 >= 1.5376 && hitR2 <= 5.6644) {
                        float4 castSample = saturnRingSample(sqrt(hitR2));
                        ringCastShadow = 1.0 - castSample.a * 0.72;
                    }
                }
            }

            float ndl = max(rawNdl, 0.0);
            float lit = smoothstep(-0.08, 0.18, rawNdl) * (0.28 + 0.72 * pow(ndl, 0.72)) * ringCastShadow;
            float limbGlow = pow(1.0 - max(viewNorm.z, 0.0), 6.0) * smoothstep(-0.05, 0.55, rawNdl) * 0.24;
            float3 sphCol = alb * (0.018 + lit * 1.04) + float3(0.98, 0.88, 0.70) * limbGlow;
            float edgeAA = smoothstep(1.0, 0.992, rDist);
            outCol = mix(spaceCol, sphCol, edgeAA);
        }

        // Composite rings only when strictly outside sphere behind-plane and inside ring radial bounds
        if ((!hitSphere || pRing.z > zSph) && ringR2 >= 1.5376 && ringR2 <= 5.6644) {
            float4 ringTex = saturnRingSample(sqrt(ringR2));
            if (ringTex.a > 0.005) {
                float tSun = dot(-pRing, uLightDir);
                float planetShadowOnRing = 1.0;
                if (tSun > 0.0) {
                    float rayDist = length(pRing + uLightDir * tSun);
                    planetShadowOnRing = smoothstep(0.94, 1.06, rayDist);
                }
                float ringSunAngle = abs(dot(rn, uLightDir));
                float ringBright = (0.35 + 0.65 * smoothstep(0.04, 0.45, ringSunAngle)) * (0.04 + 0.96 * planetShadowOnRing);
                float3 rCol = ringTex.rgb * ringBright;
                outCol = mix(outCol, rCol, ringTex.a);
            }
        }

        return half4(clamp(outCol * visAlpha, 0.0, 1.0), 1.0);
    }

    // GARGANTUA BLACK HOLE (presetId ~ 6.0) — Fullscreen gravitational lensing + photon ring + accretion disk
    if (presetId > 5.5 && presetId < 6.5) {
        float2 bhRel = rel * mix(1.0, 0.85, flyEase);
        float2 warpRel = float2(bhRel.x, bhRel.y * 1.0);
        float d2 = dot(warpRel, warpRel);
        float d = sqrt(max(d2, 1e-5));
        float shadowR = 0.56;

        // Relativistic gravitational deflection for background stars
        float lensPull = (shadowR * shadowR * 0.85) / max(d2, 0.08);
        float2 lensedUv = (fragCoord / max(uRes.x, 1.0)) + normalize(warpRel + 1e-4) * lensPull * 0.14;
        float lensedStars = starVis > 0.005
            ? (starLayer(lensedUv, 14.0, timeSec, 2.0, 0.960) + starLayer(lensedUv + 0.21, 25.0, timeSec * 1.1, 9.0, 0.966) * 0.65) * starVis
            : 0.0;
        float3 col = float3(lensedStars * 0.92, lensedStars * 0.95, lensedStars);

        // Upper + lower gravitationally bent accretion halo wrapping around the shadow
        float haloR = abs(d - shadowR * 1.14);
        float haloEnv = exp(-haloR * 11.0) * smoothstep(shadowR * 0.96, shadowR * 1.04, d);
        float swirlA = noise3(float3(atan(warpRel.y, warpRel.x) * 2.5 - timeSec * 0.35, d * 9.0, timeSec * 0.08));
        float3 diskWarm = float3(1.00, 0.72, 0.34);
        float3 diskHot = float3(1.00, 0.95, 0.84);
        float doppler = clamp(0.75 - warpRel.x * 0.42, 0.35, 1.25);

        // Tilted primary equatorial accretion disk
        float tiltAng = 0.18 + flyEase * 0.12;
        float ct = cos(tiltAng);
        float st = sin(tiltAng);
        float2 dRot = float2(warpRel.x * ct - warpRel.y * st, warpRel.x * st + warpRel.y * ct);
        float diskY = abs(dRot.y);
        float diskThick = mix(0.055, 0.025, clamp(abs(dRot.x) / 1.8, 0.0, 1.0));
        float diskBand = exp(-diskY / diskThick) * smoothstep(shadowR * 0.86, shadowR * 1.25, abs(dRot.x)) * smoothstep(2.45, 0.75, length(float2(dRot.x, dRot.y * 3.8)));
        float diskDetail = 0.65 + 0.55 * noise3(float3(dRot.x * 5.0 - timeSec * 0.55, dRot.y * 18.0, d * 4.0));

        // Photon ring razor edge around black shadow
        float photonRing = exp(-abs(d - shadowR * 1.02) * 42.0) * 1.35;

        float3 accCol = mix(diskWarm, diskHot, clamp(swirlA * 0.7 + haloEnv * 0.4, 0.0, 1.0)) * doppler;
        col += accCol * (haloEnv * (0.55 + swirlA * 0.65) + diskBand * diskDetail * 1.25);
        col += diskHot * photonRing;

        // Pitch-black event horizon (allow front equatorial disk band to pass IN FRONT of lower half of shadow!)
        float frontDiskMask = clamp(diskBand * smoothstep(0.0, 0.08, dRot.y + 0.03) * 1.35, 0.0, 1.0);
        float horizonMask = smoothstep(shadowR * 1.01, shadowR * 0.97, d) * (1.0 - frontDiskMask * 0.85);
        col *= (1.0 - horizonMask);

        return half4(clamp(col * visAlpha, 0.0, 1.0), 1.0);
    }

    // SOLAR ECLIPSE (presetId ~ 7.0) — Total lunar occultation + sweeping solar corona + diamond ring flare
    if (presetId > 6.5 && presetId < 7.5) {
        float ang = atan(rel.y, rel.x);
        float d = rDist;
        float occR = 0.74;

        float3 col = spaceCol * smoothstep(occR * 0.98, occR * 1.35, d);
        if (d > occR * 0.96) {
            float rayN = noise3(float3(cos(ang) * 3.2, sin(ang) * 3.2, d * 2.2 - timeSec * 0.14));
            float rayFine = noise3(float3(cos(ang) * 9.0, sin(ang) * 9.0, timeSec * 0.10));
            float streamer = pow(clamp(0.45 + 0.65 * rayN * (0.6 + 0.4 * rayFine), 0.0, 1.2), 1.8);
            float radialFall = exp(-(d - occR) * mix(3.4, 2.2, wakeEase));
            float innerLimb = exp(-abs(d - occR) * 26.0);

            float3 coronaCol = mix(float3(0.45, 0.68, 1.00), float3(1.00, 0.95, 0.88), innerLimb);
            float3 prominence = float3(1.00, 0.34, 0.24) * exp(-abs(d - occR) * 44.0) * smoothstep(0.55, 0.88, rayFine);
            col += coronaCol * radialFall * streamer * (0.55 + 0.55 * max(wakeEase, flyEase)) + prominence * 0.85;
            col += float3(1.00, 0.96, 0.86) * innerLimb * 0.95;

            // Diamond Ring flare on upper-left limb blooming during Lock/Home
            float2 dPos = float2(-0.56, -0.49) * (occR / 0.74);
            float dFlare = length(rel - dPos);
            float flareGlow = exp(-dFlare * 11.0) * (0.45 + 0.85 * wakeEase) + exp(-dFlare * 38.0) * 1.4;
            float spikes = exp(-abs(rel.y - dPos.y) * 38.0) * exp(-abs(rel.x - dPos.x) * 4.5)
                         + exp(-abs(rel.x - dPos.x) * 38.0) * exp(-abs(rel.y - dPos.y) * 4.5);
            col += float3(1.0, 0.92, 0.78) * (flareGlow + spikes * 0.65 * wakeEase);
        }
        float limbCut = smoothstep(occR * 0.985, occR * 1.015, d);
        col *= limbCut;
        return half4(clamp(col * visAlpha, 0.0, 1.0), 1.0);
    }

    // ORION NEBULA (presetId ~ 8.0) — Volumetric emission dust + Trapezium star core
    if (presetId > 7.5) {
        float2 pNeb = rel * mix(1.45, 0.75, flyEase);
        float aodClip = smoothstep(1.35, 0.55, length(pNeb)) + max(wakeEase, flyEase);
        aodClip = clamp(aodClip, 0.0, 1.0);

        float3 np = float3(pNeb.x * 1.35 + yaw * 0.5, pNeb.y * 1.35 + pitch * 0.5, timeSec * 0.025);
        float nWarp = fbm2(np * 1.6);
        float nCloud = (qual > 0.5) ? fbm3(np * 2.7 + nWarp * 1.15) : fbm2(np * 2.7 + nWarp * 1.15);
        float filament = 1.0 - abs(noise3(np * 5.2 + nCloud * 1.3) - 0.5) * 2.0;

        float3 tealGas = float3(0.08, 0.62, 0.78);
        float3 magentaGas = float3(0.86, 0.24, 0.68);
        float3 goldCore = float3(1.00, 0.84, 0.62);
        float coreFall = exp(-dot(pNeb, pNeb) * 1.85);

        float3 nebCol = mix(tealGas, magentaGas, smoothstep(0.28, 0.76, nWarp));
        nebCol *= smoothstep(0.24, 0.84, nCloud) * (0.65 + 0.55 * filament);
        nebCol += goldCore * coreFall * (0.45 + 0.55 * nCloud);

        float2 nStUv = (fragCoord / max(uRes.x, 1.0)) - float2(yaw * 0.02, pitch * 0.015);
        float sA = starLayer(nStUv, 16.0, timeSec, 3.0, 0.945);
        float sB = starLayer(nStUv + float2(0.19, 0.43), 28.0, timeSec * 1.2, 11.0, 0.955) * 0.72;
        float3 denseStars = float3(sA + sB) * float3(0.92, 0.96, 1.0);
        float3 finalNeb = (nebCol + denseStars * max(wakeEase, flyEase) * 0.85) * aodClip;
        return half4(clamp(finalNeb * visAlpha, 0.0, 1.0), 1.0);
    }

    // CLOUDS (presetId around 3.0) — Orbital Cloud World on AOD -> Fullscreen Sunlit Stratosphere Cloud Sea on Home!
    if (presetId > 2.5 && presetId < 3.5) {
        if (r2 >= 1.0) {
            return half4(clamp(spaceCol * visAlpha, 0.0, 1.0), 1.0);
        }
        float z = sqrt(max(1.0 - r2, 0.0));
        float3 vn = float3(rel.x, rel.y, z);
        float3 sp = normalize(rotateSphere(vn, yaw * 1.6 + timeSec * 0.018, pitch));
        float3 lSp = normalize(rotateSphere(uLightDir, yaw * 1.6 + timeSec * 0.018, pitch));

        float warp = fbm2(sp * 3.1 + float3(timeSec * 0.02, 0.0, 0.0));
        float deckA = (qual > 0.5) ? fbm3(sp * 6.8 + warp * 1.1) : fbm2(sp * 6.8 + warp * 1.1);
        float deckB = fbm2(sp * 15.5 - warp * 0.8 + float3(0.0, timeSec * 0.012, 0.0));
        float puffs = clamp(deckA * 0.72 + deckB * 0.42 - 0.14, 0.0, 1.0);

        float gradX = fbm2((sp + float3(0.014, 0.0, 0.0)) * 7.2) - deckA;
        float gradY = fbm2((sp + float3(0.0, 0.014, 0.0)) * 7.2) - deckA;
        float3 puffNormal = normalize(sp - float3(gradX, gradY, 0.0) * 1.85);

        float3 skyDeep = float3(0.08, 0.28, 0.58);
        float3 skyMid = float3(0.28, 0.62, 0.94);
        float3 crestWhite = float3(0.98, 0.99, 1.0);
        float3 valleyTint = float3(0.55, 0.68, 0.84);
        if (moodId > 0.5 && moodId < 1.5) {
            skyDeep = float3(0.22, 0.18, 0.42);
            skyMid = float3(0.88, 0.46, 0.40);
            crestWhite = float3(1.0, 0.91, 0.82);
            valleyTint = float3(0.56, 0.44, 0.58);
        } else if (moodId > 1.5) {
            skyDeep = float3(0.03, 0.07, 0.18);
            skyMid = float3(0.11, 0.22, 0.44);
            crestWhite = float3(0.84, 0.90, 0.99);
            valleyTint = float3(0.24, 0.34, 0.52);
        }

        float3 skyCol = mix(skyDeep, skyMid, smoothstep(0.2, 0.85, vn.y * 0.5 + 0.5));
        float cloudCover = smoothstep(0.32, 0.66, puffs);
        float3 cloudAlb = mix(valleyTint, crestWhite, smoothstep(0.45, 0.88, puffs));

        float ndlMacro = dot(sp, lSp);
        float ndlCloud = max(dot(puffNormal, lSp), 0.0);
        float macroGate = smoothstep(-0.08, 0.16, ndlMacro);
        float3 surfCol = mix(skyCol, cloudAlb * (0.48 + 0.62 * ndlCloud), cloudCover);
        float3 litClouds = surfCol * (0.04 + 0.98 * macroGate);
        float limbAtmo = pow(1.0 - max(vn.z, 0.0), 5.0) * smoothstep(-0.05, 0.55, ndlMacro) * 0.40;
        litClouds += skyMid * limbAtmo;

        float edgeAA = smoothstep(1.0, 0.993, rDist);
        return half4(clamp(mix(spaceCol, litClouds, edgeAA) * visAlpha, 0.0, 1.0), 1.0);
    }

    // Outside disk for spherical worlds (Mars, Earth)
    if (r2 >= 1.0) {
        return half4(clamp(spaceCol * visAlpha, 0.0, 1.0), 1.0);
    }

    float z = sqrt(max(1.0 - r2, 0.0));
    float3 vn = float3(rel.x, rel.y, z);
    float3 sp = normalize(rotateSphere(vn, yaw, pitch));
    float3 lSp = normalize(rotateSphere(uLightDir, yaw, pitch));
    float3 vSp = normalize(rotateSphere(float3(0.0, 0.0, 1.0), yaw, pitch));
    float ndlMacro = dot(sp, lSp);
    float macroGate = smoothstep(-0.07, 0.13, ndlMacro);
    bool isLitHemisphere = ndlMacro > -0.12;

    // JUPITER (presetId ~ 4.0) — Zonal gas belts + Great Red Spot anticyclone
    if (presetId > 3.5 && presetId < 4.5) {
        float warp = fbm2(sp * 3.8);
        float fine = (qual > 0.5) ? fbm3(sp * float3(5.0, 18.0, 5.0) + warp * 0.75) : fbm2(sp * float3(5.0, 16.0, 5.0) + warp * 0.75);
        float lat = sp.y + (warp - 0.5) * 0.14 + (fine - 0.5) * 0.04;
        float belts = 0.5 + 0.5 * sin(lat * 28.0 + sin(lat * 11.0) * 1.2);
        float3 creamZone = float3(0.95, 0.89, 0.78);
        float3 ochreBelt = float3(0.76, 0.48, 0.30);
        float3 slateBelt = float3(0.46, 0.38, 0.34);
        float3 albJ = mix(ochreBelt, creamZone, smoothstep(0.2, 0.82, belts));
        albJ = mix(albJ, slateBelt, smoothstep(0.65, 0.95, abs(sp.y)) * 0.75);

        // Great Red Spot near southern tropical belt
        float3 spotCenter = normalize(float3(0.28, 0.24, 0.93));
        float3 dSpot = sp - spotCenter;
        float spotEll = length(float2(dSpot.x * 0.82, dSpot.y * 1.48));
        float grsMask = smoothstep(0.24, 0.08, spotEll) * smoothstep(0.0, 0.35, sp.z);
        float swirl = 0.5 + 0.5 * sin(spotEll * 34.0 + atan(dSpot.y, dSpot.x) * 2.0);
        albJ = mix(albJ, mix(float3(0.78, 0.28, 0.17), float3(0.96, 0.56, 0.36), swirl), grsMask * 0.92);

        float ndlJ = max(dot(sp, lSp), 0.0);
        float limb = pow(max(vn.z, 0.02), 0.32);
        float atmo = pow(1.0 - max(vn.z, 0.0), 8.0) * smoothstep(-0.05, 0.5, ndlMacro) * 0.25;
        float3 litJ = albJ * (0.02 + ndlJ * macroGate * limb * 1.08) + float3(0.98, 0.82, 0.64) * atmo;
        float edgeAA = smoothstep(1.0, 0.994, rDist);
        return half4(clamp(mix(spaceCol, litJ, edgeAA) * visAlpha, 0.0, 1.0), 1.0);
    }

    // NEPTUNE (presetId ~ 5.0) — Cobalt ice giant + supersonic white methane cirrus streaks
    if (presetId > 4.5 && presetId < 5.5) {
        float warp = fbm2(sp * 3.2 + float3(timeSec * 0.015, 0.0, 0.0));
        float bands = 0.5 + 0.5 * sin(sp.y * 18.0 + (warp - 0.5) * 3.0);
        float3 deepCobalt = float3(0.07, 0.20, 0.66);
        float3 azureBand = float3(0.20, 0.48, 0.94);
        float3 albN = mix(deepCobalt, azureBand, bands);

        float3 spotN = sp - normalize(float3(-0.22, 0.16, 0.96));
        float darkSpot = smoothstep(0.20, 0.06, length(float2(spotN.x * 0.78, spotN.y * 1.4))) * smoothstep(0.0, 0.3, sp.z);
        albN = mix(albN, float3(0.03, 0.09, 0.38), darkSpot * 0.82);

        float cirrus = smoothstep(0.68, 0.90, noise3(sp * float3(2.2, 22.0, 2.2) + float3(timeSec * 0.03, 0.0, 0.0)));
        albN = mix(albN, float3(0.88, 0.95, 1.0), cirrus * 0.62);

        float ndlN = max(dot(sp, lSp), 0.0);
        float atmoN = pow(1.0 - max(vn.z, 0.0), 6.5) * smoothstep(-0.06, 0.52, ndlMacro) * 0.45;
        float3 litN = albN * (0.02 + ndlN * macroGate * 1.06) + float3(0.32, 0.68, 1.0) * atmoN;
        float edgeAA = smoothstep(1.0, 0.994, rDist);
        return half4(clamp(mix(spaceCol, litN, edgeAA) * visAlpha, 0.0, 1.0), 1.0);
    }

    // MARS (presetId ~ 0.0)
    if (presetId < 0.5) {
        float warp = fbm2(sp * 2.8);
        float detail = isLitHemisphere
            ? ((qual > 0.5) ? fbm3(sp * 11.0 + warp * 0.6) : fbm2(sp * 11.0 + warp * 0.6))
            : 0.5;
        float grit = isLitHemisphere ? noise3(sp * 48.0) : 0.5;

        // Valles Marineris giant equatorial canyon scar
        float canyonBand = abs(sp.y + 0.08 + (warp - 0.5) * 0.16);
        float canyonLon = smoothstep(-0.55, -0.10, sp.x) * smoothstep(0.62, 0.12, sp.x) * smoothstep(0.0, 0.4, sp.z);
        float canyonTrench = smoothstep(0.11, 0.018, canyonBand) * canyonLon;

        float4 cA = isLitHemisphere ? marsCraterLayer(sp * 3.6, 3.6, 0.13) : float4(0.0);
        float4 cB = (isLitHemisphere && (qual > 0.5 || rad > 650.0)) ? marsCraterLayer(sp * 10.4 + float3(3.1), 10.4, 0.11) : float4(0.0);
        float4 cC = (isLitHemisphere && qual > 1.5 && rad > 350.0) ? marsCraterLayer(sp * 24.0 + float3(7.2), 24.0, 0.08) : float4(0.0);

        float gradCanyon = (smoothstep(0.11, 0.018, abs(sp.y + 0.095 + (warp - 0.5) * 0.16)) - smoothstep(0.11, 0.018, abs(sp.y + 0.065 + (warp - 0.5) * 0.16))) * canyonLon * 1.4;
        float3 totalGrad = cA.xyz + cB.xyz + cC.xyz + float3(0.0, gradCanyon, (grit - 0.5) * 0.05);
        float3 bumpedN = normalize(sp - (totalGrad - sp * dot(totalGrad, sp)));

        float basaltMask = smoothstep(0.42, 0.68, warp + sp.x * 0.12);
        float3 rustLight = float3(0.85, 0.48, 0.30);
        float3 rustMid = float3(0.68, 0.33, 0.19);
        float3 darkBasalt = float3(0.28, 0.14, 0.10);
        float3 frostCap = float3(0.95, 0.90, 0.87);
        if (moodId > 1.5) {
            rustLight = float3(0.75, 0.40, 0.26);
            darkBasalt = float3(0.20, 0.10, 0.08);
        }

        float3 alb = mix(rustMid, rustLight, detail);
        alb = mix(alb, darkBasalt, basaltMask * 0.72);
        alb = mix(alb, darkBasalt * 0.78, canyonTrench * 0.82);
        alb *= mix(0.92, 1.07, grit);
        alb *= clamp(1.0 + (cA.w + cB.w + cC.w) * 11.0, 0.72, 1.15);
        alb = mix(alb, frostCap, smoothstep(0.84, 0.95, abs(sp.y) + detail * 0.08) * 0.85);

        float ndl = max(dot(bumpedN, lSp), 0.0);
        float ndv = max(dot(bumpedN, vSp), 0.08);
        float ls = ndl / max(ndl + ndv * 0.85, 0.12);
        float illum = mix(ndl, ls * 1.12, 0.38) * macroGate;
        float atmoRim = pow(1.0 - max(vn.z, 0.0), 10.0) * smoothstep(-0.02, 0.45, ndlMacro) * 0.28;

        float3 litMars = alb * (0.018 + illum * 1.04) + float3(0.96, 0.56, 0.40) * atmoRim;
        float edgeAA = smoothstep(1.0, 0.994, rDist);
        return half4(clamp(mix(spaceCol, litMars, edgeAA) * visAlpha, 0.0, 1.0), 1.0);
    }

    // EARTH (presetId ~ 1.0)
    float continentWarp = fbm2(sp * 2.1 + float3(1.2, -0.4, 0.8));
    float terrainH = (qual > 0.5) ? fbm3(sp * 3.4 + continentWarp * 0.85) : fbm2(sp * 3.4 + continentWarp * 0.85);
    float ridge = isLitHemisphere ? noise3(sp * 22.0) : 0.5;
    float seaLevel = 0.51;
    float landMask = smoothstep(seaLevel - 0.02, seaLevel + 0.025, terrainH);
    float elev = clamp((terrainH - seaLevel) / 0.45, 0.0, 1.0);

    float3 oceanDeep = float3(0.03, 0.15, 0.36);
    float3 oceanShallow = float3(0.08, 0.52, 0.64);
    float3 forest = float3(0.16, 0.40, 0.20);
    float3 desert = float3(0.76, 0.62, 0.40);
    float3 snowPeak = float3(0.95, 0.97, 1.0);

    float shelf = smoothstep(seaLevel - 0.09, seaLevel, terrainH) * (1.0 - landMask);
    float3 oceanCol = mix(oceanDeep, oceanShallow, shelf);

    float aridBand = smoothstep(0.45, 0.05, abs(abs(sp.y) - 0.28)) * smoothstep(0.35, 0.72, continentWarp);
    float3 landCol = mix(forest, desert, aridBand);
    landCol = mix(landCol, snowPeak, smoothstep(0.55, 0.85, elev + (ridge - 0.5) * 0.18 + abs(sp.y) * 0.35));

    // Ocean sun specular reflection
    float oceanGlint = 0.0;
    if (isLitHemisphere && landMask < 0.98) {
        float3 halfVec = normalize(lSp + vSp);
        oceanGlint = pow(max(dot(sp, halfVec), 0.0), 42.0) * (1.0 - landMask) * 0.55;
    }

    float3 groundCol = mix(oceanCol, landCol, landMask) + float3(1.0, 0.96, 0.88) * oceanGlint;

    // Animated swirling orbital cloud layer + subtle projected cloud shadow onto earth surface
    float3 cloudSpin = sp + float3(timeSec * 0.025, 0.0, 0.0);
    float cloudNoise = (qual > 0.5)
        ? fbm3(cloudSpin * 4.8 + float3(continentWarp * 1.4))
        : fbm2(cloudSpin * 4.8 + float3(continentWarp * 1.4));
    float cloudCover = smoothstep(0.52, 0.76, cloudNoise);
    float cloudShadow = 1.0;
    if (isLitHemisphere) {
        float cloudShadowNoise = fbm2((cloudSpin + lSp * 0.024) * 4.8 + float3(continentWarp * 1.4));
        cloudShadow = 1.0 - smoothstep(0.54, 0.78, cloudShadowNoise) * 0.36;
    }

    float3 albEarth = mix(groundCol * cloudShadow, float3(0.97, 0.98, 1.0), cloudCover * 0.92);

    float ridgeGradA = (isLitHemisphere && landMask > 0.02) ? (noise3((sp + float3(0.012, 0.0, 0.0)) * 22.0) - ridge) * landMask * 0.25 : 0.0;
    float ridgeGradB = (isLitHemisphere && landMask > 0.02) ? (noise3((sp + float3(0.0, 0.012, 0.0)) * 22.0) - ridge) * landMask * 0.25 : 0.0;
    float3 earthN = normalize(sp - float3(ridgeGradA, ridgeGradB, 0.0));
    float ndlEarth = max(dot(earthN, lSp), 0.0);
    float atmosRim = pow(1.0 - max(vn.z, 0.0), 5.5) * smoothstep(-0.08, 0.55, ndlMacro) * 0.45;
    float cityGlow = (macroGate < 0.95 && landMask > 0.05)
        ? (1.0 - macroGate) * landMask * smoothstep(0.68, 0.92, noise3(sp * 36.0)) * (1.0 - cloudCover) * 0.28
        : 0.0;

    float3 litEarth = albEarth * (0.018 + ndlEarth * macroGate * 1.05)
                    + float3(0.32, 0.66, 1.0) * atmosRim
                    + float3(1.0, 0.78, 0.42) * cityGlow;
    float edgeAA = smoothstep(1.0, 0.994, rDist);
    return half4(clamp(mix(spaceCol, litEarth, edgeAA) * visAlpha, 0.0, 1.0), 1.0);
}
"""

@Composable
fun PlanetarySuperWallpaperLayer(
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
    if (preset == SuperWallpaperPreset.SATURN) {
        SaturnSuperWallpaperLayer(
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
            tiltX = tiltX,
            tiltY = tiltY,
            qualityMode = qualityMode,
            animateLiveSpin = animateLiveSpin,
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
    val density = LocalDensity.current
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

                val minInterval = when {
                    transitioning -> 0L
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

    val presetId = when (preset) {
        SuperWallpaperPreset.MARS -> 0f
        SuperWallpaperPreset.EARTH -> 1f
        SuperWallpaperPreset.SATURN -> 2f
        SuperWallpaperPreset.CLOUDS -> 3f
        SuperWallpaperPreset.JUPITER -> 4f
        SuperWallpaperPreset.NEPTUNE -> 5f
        SuperWallpaperPreset.BLACK_HOLE -> 6f
        SuperWallpaperPreset.SOLAR_ECLIPSE -> 7f
        SuperWallpaperPreset.NEBULA_CORE -> 8f
        else -> 0f
    }

    val runtimeShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(PLANETARY_AGSL_SRC) }.getOrNull()
        } else {
            null
        }
    }
    val shaderBrush = remember(runtimeShader) {
        runtimeShader?.let { ShaderBrush(it) }
    }
    val fallbackPath = remember { Path() }
    val qualityLevel = qualityMode.shaderLevel
    val densityPx = density.density

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("planetary_super_wallpaper_${preset.name.lowercase()}")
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

        val wakeEase = planetarySmoothStep(0f, 1f, stageWake)
        val flyEase = planetarySmoothStep(0f, 1f, stageFly)

        // Centered AOD orb/sphere -> Hero Lock Screen horizon curve -> Fullscreen Home zoom
        val aodCx = fullW * 0.50f + (curBurnX * (1f - wakeEase))
        val aodCy = fullH * 0.42f + (curBurnY * (1f - wakeEase))
        val aodRadius = minDim * 0.275f

        val lockCx = fullW * 0.82f + interactiveDrag * -fullW * 0.09f
        val lockCy = fullH * 0.48f + interactiveDrag * -fullH * 0.05f
        val lockRadius = minDim * (0.74f + interactiveDrag * 0.08f)

        val pageNorm = (curPageProg - 0.5f).coerceIn(-1.5f, 3.5f)
        val launchZoomMult = lerp(1f, wallpaperTargetScale.coerceIn(0.88f, 1.35f), curLaunchProg)
        val drawerZoomMult = 1f - (curDrawerProg * 0.08f)
        val homeCx = fullW * (0.48f - pageNorm * 0.085f)
        val homeCy = fullH * (0.50f - curDrawerProg * 0.03f)
        val homeRadius = diag * 1.56f * launchZoomMult * drawerZoomMult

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

        val baseYaw = lerp(lerp(0.10f, 0.62f + interactiveDrag * 0.22f, wakeEase), -0.08f + pageNorm * 0.14f, flyEase) + tx * 0.05f
        val rotPitch = lerp(lerp(-0.10f, 0.08f, wakeEase), 0.04f + curDrawerProg * 0.03f, flyEase) + ty * 0.05f

        val lx = lerp(lerp(-0.56f, -0.74f, wakeEase), -0.62f, flyEase)
        val ly = lerp(lerp(-0.34f, -0.30f, wakeEase), -0.22f, flyEase)
        val lz = lerp(lerp(0.75f, 0.59f, wakeEase), 0.75f, flyEase)
        val lLen = sqrt(lx * lx + ly * ly + lz * lz).coerceAtLeast(0.001f)
        val normLx = lx / lLen
        val normLy = ly / lLen
        val normLz = lz / lLen

        val spinRate = lerp(0.032f, 0.005f, flyEase)
        val elapsedSec = elapsedSecState.floatValue
        val rotYaw = baseYaw + elapsedSec * spinRate

        if (runtimeShader != null && shaderBrush != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runtimeShader.setFloatUniform("uRes", size.width, size.height)
            runtimeShader.setFloatUniform("uGeom", curCx, curCy, curRadius)
            runtimeShader.setFloatUniform("uAngles", rotYaw, rotPitch, elapsedSec)
            runtimeShader.setFloatUniform("uLightDir", normLx, normLy, normLz)
            runtimeShader.setFloatUniform("uMoodAndVis", moodId, effectiveAodVis, wakeEase, flyEase)
            runtimeShader.setFloatUniform("uPresetAndQual", presetId, qualityLevel)
            drawRect(brush = shaderBrush)
        } else {
            drawRect(Color.Black)
            val (cBright, cMid, cDark) = when (preset) {
                SuperWallpaperPreset.MARS -> Triple(Color(0xFFE08860), Color(0xFF9C4728), Color(0xFF28110B))
                SuperWallpaperPreset.EARTH -> Triple(Color(0xFF7FD0FF), Color(0xFF1F63B0), Color(0xFF071A38))
                SuperWallpaperPreset.SATURN -> Triple(Color(0xFFF7E5BE), Color(0xFFC29B63), Color(0xFF332617))
                SuperWallpaperPreset.JUPITER -> Triple(Color(0xFFF3D4B0), Color(0xFFC77346), Color(0xFF381E14))
                SuperWallpaperPreset.NEPTUNE -> Triple(Color(0xFF7EC2FF), Color(0xFF2559D4), Color(0xFF091746))
                SuperWallpaperPreset.BLACK_HOLE -> Triple(Color(0xFFFFD88E), Color(0xFFCC6818), Color(0xFF000000))
                SuperWallpaperPreset.SOLAR_ECLIPSE -> Triple(Color(0xFFFFFFFF), Color(0xFF6BA6FF), Color(0xFF000000))
                SuperWallpaperPreset.NEBULA_CORE -> Triple(Color(0xFFFF92E2), Color(0xFF2C7FD6), Color(0xFF08091A))
                else -> Triple(Color(0xFFF6FAFF), Color(0xFF5389CC), Color(0xFF132D58))
            }
            fallbackPath.reset()
            fallbackPath.addOval(Rect(curCx - curRadius, curCy - curRadius, curCx + curRadius, curCy + curRadius))
            clipPath(fallbackPath) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(cBright, cMid, cDark).map { it.copy(alpha = effectiveAodVis) },
                        center = Offset(curCx + normLx * curRadius * 0.35f, curCy + normLy * curRadius * 0.35f),
                        radius = curRadius * 1.35f
                    ),
                    radius = curRadius,
                    center = Offset(curCx, curCy)
                )
            }
        }
    }
}
