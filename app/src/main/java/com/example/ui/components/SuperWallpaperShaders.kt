package com.example.ui.components

import com.example.ui.customization.SuperWallpaperPreset

private const val AGSL_COMMON_HELPERS = """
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

float3 computeStars(float2 fragCoord, float wakeEase, float flyEase, float yaw, float pitch, float timeSec) {
    float starVis = smoothstep(0.06, 0.78, wakeEase) * (1.0 - smoothstep(0.25, 0.85, flyEase));
    if (starVis <= 0.005) return float3(0.0);
    float toAod = 1.0 - wakeEase;
    float2 starScreenShift = float2(0.24 * toAod, 0.34 * toAod)
                           - float2(yaw * 0.018, pitch * 0.012);
    float2 starUv = (fragCoord / max(uRes.x, 1.0)) - starScreenShift;
    float starBright = starLayer(starUv, 14.0, timeSec, 1.0, 0.962) * 0.95;
    float starFine = starLayer(starUv + float2(0.37, 0.19), 26.0, timeSec * 1.15, 7.0, 0.968) * 0.65;
    float stars = (starBright + starFine) * starVis;
    return float3(stars * 0.90, stars * 0.94, stars * 1.0);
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
"""

internal const val MOON_AGSL_SRC = AGSL_COMMON_HELPERS + """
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

    float3 spaceCol = computeStars(fragCoord, wakeEase, flyEase, yaw, pitch, timeSec);
    if (r2 >= 1.0) {
        return half4(clamp(spaceCol * visAlpha, 0.0, 1.0), 1.0);
    }

    float z = sqrt(max(1.0 - r2, 0.0));
    float3 viewNormal = float3(rel.x, rel.y, z);
    float3 spherePos = normalize(rotateSphere(viewNormal, yaw, pitch));
    float3 lightInSphere = normalize(rotateSphere(uLightDir, yaw, pitch));
    float3 viewInSphere = normalize(rotateSphere(float3(0.0, 0.0, 1.0), yaw, pitch));

    float warpFbm = fbm2(spherePos * 2.9);
    float fineFbm = (uQuality > 0.5) ? fbm3(spherePos * 11.5) : fbm2(spherePos * 11.5);
    float microRegolith = (uQuality > 0.5) ? noise3(spherePos * 58.0) : noise3(spherePos * 38.0);
    float mariaMask = computeMariaMask(spherePos, warpFbm);
    float ridgeCenter = noise3(spherePos * 22.0);
    float ridgeSignal = 1.0 - abs(noise3(spherePos * 14.0) - 0.5) * 2.0;

    float shoreBand = smoothstep(0.08, 0.48, mariaMask) * smoothstep(0.90, 0.48, mariaMask);
    float mtnFbm = (uQuality > 1.5)
        ? fbm3(spherePos * 21.0 + warpFbm * 1.4)
        : fbm2(spherePos * 21.0 + warpFbm * 1.4);
    float mtnNoise = 1.0 - abs(mtnFbm - 0.5) * 2.0;
    float mtnCrag = pow(clamp(mtnNoise, 0.0, 1.0), 1.35) * shoreBand;

    float4 cMacro = float4(0.0);
    float4 cMed = float4(0.0);
    float4 cSmall = float4(0.0);
    float4 cMicro = float4(0.0);
    float4 cUltra = float4(0.0);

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

    float mtnGradScale = 0.09 + shoreBand * 0.22;
    float ridgeGradA = (noise3((spherePos + float3(0.010, 0.0, 0.0)) * 22.0) - ridgeCenter) * mtnGradScale;
    float ridgeGradB = (noise3((spherePos + float3(0.0, 0.010, 0.0)) * 22.0) - ridgeCenter) * mtnGradScale;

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

    float totalHeight = cMacro.w + cMed.w + cSmall.w + cMicro.w + cUltra.w + mtnCrag * 0.012;
    float rimHighlight = clamp(max(cMacro.w, 0.0) * 24.0 + max(cMed.w, 0.0) * 38.0 + max(cSmall.w, 0.0) * 52.0, 0.0, 1.0);
    float ejectaRays = rimHighlight * (0.55 + 0.45 * ridgeSignal);
    float cavityShade = clamp(1.0 + totalHeight * 14.5, 0.64, 1.18);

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

    float ndotlMacro = dot(spherePos, lightInSphere);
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

    float ndotl = dot(bumpedNormal, lightInSphere);
    float ndotv = max(dot(bumpedNormal, viewInSphere), 0.08);
    float macroGate = smoothstep(-0.07, 0.12, ndotlMacro);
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

internal const val MARS_AGSL_SRC = AGSL_COMMON_HELPERS + """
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

    float3 spaceCol = computeStars(fragCoord, wakeEase, flyEase, yaw, pitch, timeSec);
    if (r2 >= 1.0) {
        return half4(clamp(spaceCol * visAlpha, 0.0, 1.0), 1.0);
    }

    float z = sqrt(max(1.0 - r2, 0.0));
    float3 viewNormal = float3(rel.x, rel.y, z);
    float3 spherePos = normalize(rotateSphere(viewNormal, yaw, pitch));
    float3 lightInSphere = normalize(rotateSphere(uLightDir, yaw, pitch));
    float3 viewInSphere = normalize(rotateSphere(float3(0.0, 0.0, 1.0), yaw, pitch));

    float warpFbm = fbm2(spherePos * 3.1 + float3(2.4, -1.3, 0.9));
    float fineFbm = (uQuality > 0.5) ? fbm3(spherePos * 12.0 + 4.1) : fbm2(spherePos * 12.0 + 4.1);
    float dustGrain = noise3(spherePos * 52.0);

    // Dark basaltic Syrtis Major & Acidalia plains vs rusted highlands
    float darkPlainMask = smoothstep(0.45, 0.72, warpFbm + spherePos.y * 0.14);

    // Valles Marineris tectonic canyon scar sweeping across equatorial red desert
    float canyonCurve = sin(spherePos.x * 3.2 + warpFbm * 2.2) * 0.16;
    float canyonDist = abs(spherePos.y + 0.06 - canyonCurve) - smoothstep(0.2, 0.9, warpFbm) * 0.04;
    float canyonMask = smoothstep(0.095, 0.015, canyonDist) * smoothstep(-0.70, -0.25, spherePos.x) * smoothstep(0.75, 0.30, spherePos.x);

    // Crisp 3D Martian impact craters (zoom-adaptive across quality levels)
    float4 cMacro = float4(0.0);
    float4 cMed = float4(0.0);
    float4 cSmall = float4(0.0);
    float4 cMicro = float4(0.0);
    if (uQuality < 0.5) {
        if (moonRad <= 700.0) {
            cMacro = craterFieldLayer(spherePos * 3.6 + 1.9, 3.6, 0.125, darkPlainMask, 0.55, 0.35);
            cMed = craterFieldLayer(rotMed(spherePos * 9.2), 9.2, 0.115, darkPlainMask, 0.45, 0.15);
        } else {
            cMed = craterFieldLayer(rotMed(spherePos * 9.2), 9.2, 0.115, darkPlainMask, 0.45, 0.15);
            cSmall = craterFieldLayer(rotSmall(spherePos * 23.0), 23.0, 0.105, darkPlainMask, 0.32, 0.0);
        }
    } else if (uQuality < 1.5) {
        if (moonRad <= 700.0) {
            cMacro = craterFieldLayer(spherePos * 3.6 + 1.9, 3.6, 0.125, darkPlainMask, 0.55, 0.35);
            cMed = craterFieldLayer(rotMed(spherePos * 9.2), 9.2, 0.115, darkPlainMask, 0.45, 0.15);
            cSmall = craterFieldLayer(rotSmall(spherePos * 21.0), 21.0, 0.105, darkPlainMask, 0.32, 0.0);
        } else {
            cMed = craterFieldLayer(rotMed(spherePos * 9.2), 9.2, 0.115, darkPlainMask, 0.45, 0.15);
            cSmall = craterFieldLayer(rotSmall(spherePos * 21.0), 21.0, 0.105, darkPlainMask, 0.32, 0.0);
            cMicro = craterFieldLayer(rotMed(rotSmall(spherePos * 46.0)), 46.0, 0.082, darkPlainMask, 0.22, 0.0);
        }
    } else {
        cMacro = craterFieldLayer(spherePos * 3.6 + 1.9, 3.6, 0.125, darkPlainMask, 0.55, 0.35);
        cMed = craterFieldLayer(rotMed(spherePos * 9.2), 9.2, 0.115, darkPlainMask, 0.45, 0.15);
        cSmall = craterFieldLayer(rotSmall(spherePos * 21.0), 21.0, 0.105, darkPlainMask, 0.32, 0.0);
        if (moonRad > 220.0) {
            cMicro = craterFieldLayer(rotMed(rotSmall(spherePos * 46.0)), 46.0, 0.082, darkPlainMask, 0.22, 0.0);
        }
    }

    float ridgeC = noise3(spherePos * 24.0);
    float ridgeDx = (noise3((spherePos + float3(0.01, 0.0, 0.0)) * 24.0) - ridgeC) * (0.10 + canyonMask * 0.35);
    float ridgeDy = (noise3((spherePos + float3(0.0, 0.01, 0.0)) * 24.0) - ridgeC) * (0.10 + canyonMask * 0.35);
    float canyonSlopeY = sign(spherePos.y + 0.06 - canyonCurve) * canyonMask * 0.42;

    float3 totalGrad = cMacro.xyz
                     + rotMedT(cMed.xyz)
                     + rotSmallT(cSmall.xyz)
                     + rotSmallT(rotMedT(cMicro.xyz))
                     + float3(ridgeDx, ridgeDy + canyonSlopeY, (dustGrain - 0.5) * 0.04);
    float3 tangentGrad = totalGrad - spherePos * dot(totalGrad, spherePos);
    float3 bumpedNormal = normalize(spherePos - tangentGrad);

    float3 rustHighland = float3(0.76, 0.33, 0.18);
    float3 brightDust = float3(0.91, 0.56, 0.34);
    float3 darkBasalt = float3(0.30, 0.14, 0.10);
    float3 canyonFloor = float3(0.22, 0.09, 0.07);
    if (moodId > 0.5 && moodId < 1.5) {
        rustHighland = float3(0.84, 0.38, 0.21);
        brightDust = float3(0.96, 0.63, 0.38);
    } else if (moodId > 1.5) {
        rustHighland = float3(0.66, 0.27, 0.15);
        darkBasalt = float3(0.22, 0.10, 0.08);
    }

    float polarIce = smoothstep(0.78, 0.90, abs(spherePos.y) + (warpFbm - 0.5) * 0.09);

    float3 albedo = mix(rustHighland, darkBasalt, darkPlainMask * 0.85);
    albedo = mix(albedo, brightDust, smoothstep(0.55, 0.85, fineFbm) * 0.65);
    albedo = mix(albedo, canyonFloor, canyonMask * 0.72);
    albedo *= clamp(1.0 + (cMacro.w + cMed.w + cSmall.w + cMicro.w) * 12.0, 0.68, 1.15);
    albedo = mix(albedo, float3(0.94, 0.92, 0.90), polarIce * 0.92);

    float ndotlMacro = dot(spherePos, lightInSphere);
    float ndotl = dot(bumpedNormal, lightInSphere);
    float ndotv = max(dot(bumpedNormal, viewInSphere), 0.10);
    float macroGate = smoothstep(-0.08, 0.12, ndotlMacro);
    float directLight = max(ndotl, 0.0);
    float regolithIllum = mix(directLight, directLight / max(directLight + ndotv * 0.8, 0.15), 0.35) * macroGate;

    // Warm Martian butterscotch dust atmosphere strictly inside the limb
    float innerAtmo = pow(1.0 - max(viewNormal.z, 0.0), 11.0) * smoothstep(-0.08, 0.50, ndotlMacro) * 0.34;
    float3 litMars = albedo * (0.02 + regolithIllum * 1.08);
    litMars += float3(0.95, 0.56, 0.30) * innerAtmo;

    float edgeAA = smoothstep(1.0, 0.994, rDist);
    return half4(clamp(mix(spaceCol, litMars, edgeAA) * visAlpha, 0.0, 1.0), 1.0);
}
"""

internal const val EARTH_AGSL_SRC = AGSL_COMMON_HELPERS + """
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

    float3 spaceCol = computeStars(fragCoord, wakeEase, flyEase, yaw, pitch, timeSec);
    if (r2 >= 1.0) {
        return half4(clamp(spaceCol * visAlpha, 0.0, 1.0), 1.0);
    }

    float z = sqrt(max(1.0 - r2, 0.0));
    float3 viewNormal = float3(rel.x, rel.y, z);
    float3 spherePos = normalize(rotateSphere(viewNormal, yaw, pitch));
    float3 lightInSphere = normalize(rotateSphere(uLightDir, yaw, pitch));
    float3 viewInSphere = normalize(rotateSphere(float3(0.0, 0.0, 1.0), yaw, pitch));

    // Fractal tectonic continents + coastal shelves
    float plateFbm = (uQuality > 0.5)
        ? fbm3(spherePos * 2.45 + float3(1.2, -0.7, 2.8))
        : fbm2(spherePos * 2.45 + float3(1.2, -0.7, 2.8));
    float detailFbm = (uQuality > 0.5)
        ? fbm3(spherePos * 8.4 + float3(-1.4, 2.1, 0.6))
        : fbm2(spherePos * 8.4 + float3(-1.4, 2.1, 0.6));
    float elevation = plateFbm * 0.72 + detailFbm * 0.28;

    float landMask = smoothstep(0.505, 0.528, elevation);
    float shallowMask = smoothstep(0.455, 0.508, elevation) * (1.0 - landMask);
    float mtnMask = smoothstep(0.67, 0.80, elevation);
    float polarIce = smoothstep(0.79, 0.90, abs(spherePos.y) + (detailFbm - 0.5) * 0.08);

    // Biome colors: emerald temperate, subtropical gold desert belt, snow peaks
    float aridBelt = smoothstep(0.32, 0.06, abs(abs(spherePos.y) - 0.26)) * smoothstep(0.45, 0.72, detailFbm);
    float3 oceanDeep = float3(0.03, 0.14, 0.36);
    float3 oceanShallow = float3(0.07, 0.42, 0.58);
    float3 landForest = float3(0.14, 0.36, 0.17);
    float3 landDesert = float3(0.76, 0.62, 0.39);
    float3 landPeak = float3(0.56, 0.54, 0.50);

    float3 surfaceCol = mix(oceanDeep, oceanShallow, shallowMask * 0.85);
    float3 landCol = mix(landForest, landDesert, aridBelt * 0.85);
    landCol = mix(landCol, landPeak, mtnMask * 0.75);
    surfaceCol = mix(surfaceCol, landCol, landMask);
    surfaceCol = mix(surfaceCol, float3(0.95, 0.97, 1.0), polarIce);

    // Surface mountain bump (land only, oceans remain glossy flat with micro waves)
    float mtnGradScale = landMask * 0.22;
    float eX = noise3((spherePos + float3(0.012, 0.0, 0.0)) * 18.0) - noise3(spherePos * 18.0);
    float eY = noise3((spherePos + float3(0.0, 0.012, 0.0)) * 18.0) - noise3(spherePos * 18.0);
    float3 surfNormal = normalize(spherePos - (float3(eX, eY, 0.0) - spherePos * dot(float3(eX, eY, 0.0), spherePos)) * mtnGradScale);

    // Drifting multi-band swirling clouds + cast shadow offset on planet surface
    float3 cloudDomain = rotateSphere(spherePos, timeSec * 0.014, 0.0);
    float3 swirlOffset = float3(sin(cloudDomain.y * 4.5) * 0.22, cos(cloudDomain.x * 3.5) * 0.14, 0.0);
    float cloudNoise = (uQuality > 0.5)
        ? fbm3(cloudDomain * 4.4 + swirlOffset)
        : fbm2(cloudDomain * 4.4 + swirlOffset);
    float cloudCover = smoothstep(0.49, 0.74, cloudNoise);
    float cloudShadow = smoothstep(0.51, 0.75, fbm2((cloudDomain - lightInSphere * 0.025) * 4.4 + swirlOffset));

    float ndotlMacro = dot(spherePos, lightInSphere);
    float ndotlSurf = max(dot(surfNormal, lightInSphere), 0.0);
    float ndotlCloud = max(ndotlMacro, 0.0);
    float macroGate = smoothstep(-0.07, 0.12, ndotlMacro);

    // Ocean sun specular glint
    float3 halfVec = normalize(lightInSphere + viewInSphere);
    float oceanGlint = pow(max(dot(spherePos, halfVec), 0.0), 42.0) * (1.0 - landMask) * (1.0 - polarIce) * 0.55;

    // City lights sprinkle subtly on night side in Medium/High quality
    float nightSide = smoothstep(0.04, -0.18, ndotlMacro);
    float cityGlow = 0.0;
    if (uQuality > 0.5) {
        float cityHash = hash31(floor(spherePos * 92.0));
        cityGlow = step(0.955, cityHash) * landMask * (1.0 - aridBelt) * (1.0 - polarIce) * (1.0 - cloudCover * 0.8) * nightSide;
    }

    float3 litSurface = surfaceCol * (0.02 + ndotlSurf * macroGate * (1.0 - cloudShadow * 0.42) * 1.05) + oceanGlint;
    litSurface += float3(1.0, 0.80, 0.46) * cityGlow * 0.52;

    float3 cloudCol = float3(0.96, 0.98, 1.0) * (0.025 + ndotlCloud * macroGate * 1.06);
    float3 litEarth = mix(litSurface, cloudCol, cloudCover * 0.90);

    // Razor-sharp azure Rayleigh atmospheric rim inside limb
    float rimPow = pow(1.0 - max(viewNormal.z, 0.0), 12.0) * smoothstep(-0.10, 0.48, ndotlMacro);
    float3 atmoTint = (moodId > 0.5 && moodId < 1.5) ? float3(0.45, 0.68, 1.0) : float3(0.26, 0.66, 1.0);
    litEarth += atmoTint * rimPow * 0.65;

    float edgeAA = smoothstep(1.0, 0.994, rDist);
    return half4(clamp(mix(spaceCol, litEarth, edgeAA) * visAlpha, 0.0, 1.0), 1.0);
}
"""

internal const val SATURN_AGSL_SRC = AGSL_COMMON_HELPERS + """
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

    // Compact base sphere radius slightly on AOD/Lock so 2.28x icy rings frame cleanly on screen
    float saturnRad = moonRad * mix(0.62, 0.92, flyEase);
    float2 rel = (fragCoord - moonCenter) / max(saturnRad, 1.0);
    float r2 = dot(rel, rel);
    float rDist = sqrt(r2);

    float3 spaceCol = computeStars(fragCoord, wakeEase, flyEase, yaw, pitch, timeSec);

    // Fixed dramatic diagonal tilted ring plane normal (tilt ~22deg, roll ~-16deg)
    float3 rN = normalize(float3(0.24, 0.90, 0.36));
    float denom = rN.z;
    float zRing = -(rel.x * rN.x + rel.y * rN.y) / denom;
    float3 ringPos = float3(rel.x, rel.y, zRing);
    float ringR = length(ringPos);

    bool inRingRadial = (ringR >= 1.24 && ringR <= 2.28);
    float zSphere = (r2 < 1.0) ? sqrt(max(1.0 - r2, 0.0)) : -99.0;
    bool hitSphere = (r2 < 1.0);
    bool hitRingFront = inRingRadial && (!hitSphere || zRing > zSphere);
    bool hitRingBack = inRingRadial && !hitSphere;

    if (!hitSphere && !hitRingFront && !hitRingBack) {
        return half4(clamp(spaceCol * visAlpha, 0.0, 1.0), 1.0);
    }

    // Ring pattern & shadow helper
    float3 ringCol = float3(0.0);
    float ringAlpha = 0.0;
    if (inRingRadial && (hitRingFront || hitRingBack)) {
        float cRing = smoothstep(1.24, 1.29, ringR) * smoothstep(1.48, 1.44, ringR) * 0.32;
        float bRing = smoothstep(1.46, 1.50, ringR) * smoothstep(1.87, 1.84, ringR) * 0.92;
        float aRing = smoothstep(1.92, 1.95, ringR) * smoothstep(2.28, 2.23, ringR) * 0.72;
        float enckeGap = 1.0 - smoothstep(2.14, 2.155, ringR) * smoothstep(2.18, 2.165, ringR) * 0.85;
        float bandWaves = 0.84 + 0.16 * sin(ringR * 82.0 + sin(ringR * 29.0) * 1.4);
        if (uQuality > 0.5) {
            bandWaves *= 0.90 + 0.10 * sin(ringR * 195.0);
        }

        ringAlpha = clamp((cRing + bRing + aRing * enckeGap) * bandWaves, 0.0, 0.95);
        float3 bColor = float3(0.92, 0.86, 0.76);
        float3 aColor = float3(0.74, 0.72, 0.69);
        float3 cColor = float3(0.45, 0.42, 0.40);
        ringCol = cColor * step(ringR, 1.47) + bColor * (step(1.47, ringR) * step(ringR, 1.89)) + aColor * step(1.89, ringR);

        // Planet shadow cast onto back section of icy rings
        float dotL = dot(ringPos, uLightDir);
        float perp2 = max(dot(ringPos, ringPos) - dotL * dotL, 0.0);
        float planetShadow = (dotL < 0.0) ? smoothstep(0.94, 1.02, sqrt(perp2)) : 1.0;
        ringCol *= mix(0.06, 1.05, planetShadow);
    }

    if (!hitSphere) {
        return half4(clamp(mix(spaceCol, ringCol, ringAlpha) * visAlpha, 0.0, 1.0), 1.0);
    }

    float3 viewNormal = float3(rel.x, rel.y, zSphere);
    float3 spherePos = normalize(rotateSphere(viewNormal, yaw, pitch));
    float3 lightInSphere = normalize(rotateSphere(uLightDir, yaw, pitch));

    // Saturn golden butterscotch & ivory cream jet stream bands aligned along planet axis
    float lat = dot(viewNormal, rN);
    float jetWarp = (uQuality > 0.5) ? fbm2(spherePos * 6.5) * 0.06 : 0.02 * noise3(spherePos * 5.0);
    float bandSignal = lat * 18.0 + jetWarp * 14.0;
    float bands = 0.5 + 0.5 * sin(bandSignal + cos(bandSignal * 0.45) * 0.8);
    float fineStreaks = 0.5 + 0.5 * sin(lat * 44.0 + noise3(spherePos * 11.0) * 3.0);

    float3 creamBand = float3(0.94, 0.86, 0.70);
    float3 honeyBand = float3(0.76, 0.60, 0.42);
    float3 polarSlate = float3(0.48, 0.50, 0.52);
    float3 saturnAlbedo = mix(honeyBand, creamBand, bands);
    saturnAlbedo = mix(saturnAlbedo, creamBand * 0.96, fineStreaks * 0.25);
    saturnAlbedo = mix(saturnAlbedo, polarSlate, smoothstep(0.76, 0.94, abs(lat)) * 0.80);

    if (moodId > 1.5) {
        saturnAlbedo *= float3(0.86, 0.88, 0.95);
    }

    // Ring shadow cast onto Saturn's sunlit hemisphere
    float ringShadowOnPlanet = 1.0;
    float lDotN = dot(uLightDir, rN);
    if (abs(lDotN) > 0.04) {
        float tHit = -dot(viewNormal, rN) / lDotN;
        if (tHit > 0.0) {
            float rHit = length(viewNormal + uLightDir * tHit);
            if (rHit >= 1.24 && rHit <= 2.28) {
                float gap = smoothstep(1.86, 1.88, rHit) * smoothstep(1.94, 1.92, rHit);
                float density = mix(0.68, 0.10, gap);
                ringShadowOnPlanet = 1.0 - density;
            }
        }
    }

    float ndotl = max(dot(viewNormal, uLightDir), 0.0);
    float limbDark = pow(max(viewNormal.z, 0.04), 0.35);
    float3 litPlanet = saturnAlbedo * (0.025 + ndotl * ringShadowOnPlanet * limbDark * 1.10);

    float edgeAA = smoothstep(1.0, 0.992, rDist);
    float3 sphereFinal = mix(spaceCol, litPlanet, edgeAA);
    float3 combined = hitRingFront ? mix(sphereFinal, ringCol, ringAlpha) : sphereFinal;
    return half4(clamp(combined * visAlpha, 0.0, 1.0), 1.0);
}
"""

internal const val CLOUDS_AGSL_SRC = AGSL_COMMON_HELPERS + """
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

    float3 spaceCol = computeStars(fragCoord, wakeEase, flyEase, yaw, pitch, timeSec);
    if (r2 >= 1.0) {
        return half4(clamp(spaceCol * visAlpha, 0.0, 1.0), 1.0);
    }

    float z = sqrt(max(1.0 - r2, 0.0));
    float3 viewNormal = float3(rel.x, rel.y, z);
    float3 spherePos = normalize(rotateSphere(viewNormal, yaw + timeSec * 0.008, pitch));
    float3 lightInSphere = normalize(rotateSphere(uLightDir, yaw + timeSec * 0.008, pitch));

    // Towering stratified cumulus & altocumulus cauliflower cloud sea
    float macroBank = fbm2(spherePos * 3.4 + float3(timeSec * 0.012, 0.0, -timeSec * 0.009));
    float billows = (uQuality > 0.5)
        ? fbm3(spherePos * 9.5 + macroBank * 1.6)
        : fbm2(spherePos * 9.5 + macroBank * 1.6);
    float crispPuffs = 1.0 - abs(noise3(spherePos * 19.0 + billows * 1.4) - 0.5) * 2.0;

    float cloudDensity = smoothstep(0.28, 0.78, macroBank * 0.55 + billows * 0.45);
    float puffHeight = cloudDensity * (0.55 + 0.45 * crispPuffs);

    // Analytic cloud deck normal from two nearby noise taps for sharp sunlit silver tops
    float hDx = (noise3((spherePos + float3(0.015, 0.0, 0.0)) * 9.5 + macroBank) - noise3(spherePos * 9.5 + macroBank)) * 0.65;
    float hDy = (noise3((spherePos + float3(0.0, 0.015, 0.0)) * 9.5 + macroBank) - noise3(spherePos * 9.5 + macroBank)) * 0.65;
    float3 cloudNormal = normalize(spherePos - float3(hDx, hDy, 0.0));

    float ndotlMacro = dot(spherePos, lightInSphere);
    float ndotlCloud = max(dot(cloudNormal, lightInSphere), 0.0);
    float macroGate = smoothstep(-0.08, 0.14, ndotlMacro);

    float3 deepSky = float3(0.06, 0.14, 0.34);
    float3 cloudShadowBlue = float3(0.32, 0.45, 0.68);
    float3 cloudSunlitWhite = float3(0.98, 0.98, 1.00);
    if (moodId > 0.5 && moodId < 1.5) {
        deepSky = float3(0.18, 0.14, 0.30);
        cloudShadowBlue = float3(0.56, 0.44, 0.60);
        cloudSunlitWhite = float3(1.00, 0.86, 0.72);
    } else if (moodId > 1.5) {
        deepSky = float3(0.03, 0.06, 0.16);
        cloudShadowBlue = float3(0.18, 0.28, 0.48);
        cloudSunlitWhite = float3(0.84, 0.90, 0.98);
    }

    float3 skyBase = deepSky * (0.04 + macroGate * 0.92);
    float3 cloudLit = mix(cloudShadowBlue, cloudSunlitWhite, smoothstep(0.10, 0.78, ndotlCloud * puffHeight + 0.18)) * (0.03 + macroGate * 1.04);
    float3 litWorld = mix(skyBase, cloudLit, clamp(cloudDensity * 1.08, 0.0, 1.0));

    float horizonGlow = pow(1.0 - max(viewNormal.z, 0.0), 10.0) * smoothstep(-0.05, 0.55, ndotlMacro) * 0.45;
    litWorld += float3(0.52, 0.78, 1.0) * horizonGlow;

    float edgeAA = smoothstep(1.0, 0.994, rDist);
    return half4(clamp(mix(spaceCol, litWorld, edgeAA) * visAlpha, 0.0, 1.0), 1.0);
}
"""

internal fun shaderSourceForPreset(preset: SuperWallpaperPreset): String = when (preset) {
    SuperWallpaperPreset.MARS -> MARS_AGSL_SRC
    SuperWallpaperPreset.EARTH -> EARTH_AGSL_SRC
    SuperWallpaperPreset.SATURN -> SATURN_AGSL_SRC
    SuperWallpaperPreset.CLOUDS -> CLOUDS_AGSL_SRC
    SuperWallpaperPreset.MOON, SuperWallpaperPreset.SNOW_MOUNTAIN, SuperWallpaperPreset.NONE -> MOON_AGSL_SRC
}
