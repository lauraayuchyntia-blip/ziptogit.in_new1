#ifndef AETHERIS_LIGHTING_H
#define AETHERIS_LIGHTING_H

#include "common.sh"

vec3 compute_world_lighting(
    vec2 lightmapUV,
    float vertexAO,
    vec3 worldPos,
    vec3 fogColor,
    float timeSec,
    float rainFactor,
    float netherFactor,
    float endFactor
) {
    float blockL = clamp(lightmapUV.x, 0.0, 1.0);
    float skyL   = clamp(lightmapUV.y, 0.0, 1.0);

    float dayFactor    = get_day_factor(fogColor);
    float sunsetFactor = get_sunset_factor(fogColor);

#if ENABLE_SOFT_AO
    float ao = mix(0.45, 1.0, safe_pow(vertexAO, 1.15));
#else
    float ao = mix(0.65, 1.0, vertexAO);
#endif

    // ---- 1. OVERWORLD SKYLIGHT ----
    vec3 noonSky    = vec3(1.06, 1.09, 1.14);
    vec3 sunsetSky  = vec3(1.25, 0.75, 0.48);
    vec3 nightSky   = vec3(0.16, 0.24, 0.44);
    vec3 rainSky    = vec3(0.56, 0.62, 0.70);

    vec3 skyTint = mix(nightSky, noonSky, dayFactor);
    skyTint = mix(skyTint, sunsetSky, sunsetFactor * 0.72);
    skyTint = mix(skyTint, rainSky, rainFactor * 0.65 * dayFactor);

    float skyCurve = safe_pow(skyL, mix(1.42, 1.14, dayFactor));
    vec3 overworldSky = skyTint * skyCurve * (0.34 + 0.66 * ao);

    float shadeMask = (1.0 - smoothstep(0.35, 0.85, skyL)) * dayFactor * (1.0 - rainFactor * 0.5);
    overworldSky += vec3(0.04, 0.07, 0.13) * shadeMask * ao * SHADOW_COOLNESS;

    // ---- 2. NETHER LIGHTING (Warm ember bounce + basalt/soul harmony) ----
    vec3 fogLin = srgb_to_linear(fogColor);
    vec3 netherBase = mix(vec3(0.42, 0.19, 0.14), max(fogLin * 1.45, vec3(0.24, 0.12, 0.10)), 0.55);
    // Sedikit pulsing glow lava atmosferik
    float emberPulse = 0.94 + 0.06 * sin(timeSec * 1.1 + worldPos.y * 0.25);
    vec3 netherLight = netherBase * NETHER_AMBIENT_BOOST * emberPulse * (0.48 + 0.52 * ao);

    // ---- 3. THE END LIGHTING (Cool violet void ambient + crisp rim) ----
    vec3 endBase = mix(vec3(0.26, 0.24, 0.42), vec3(0.48, 0.42, 0.68), smoothstep(0.0, 1.0, ao));
    vec3 endLight = endBase * END_AMBIENT_BOOST * (0.50 + 0.50 * ao);

    // Blend lighting per dimensi
    vec3 skyContribution = mix(overworldSky, netherLight, netherFactor);
    skyContribution = mix(skyContribution, endLight, endFactor);

    // ---- 4. BLOCKLIGHT (Obor / Lantern / Lava / Glowstone / Ice Crystals 26.70) ----
    float flicker = 1.0;
#if ENABLE_TORCH_FLICKER
    float wA = sin(timeSec * 3.1 + worldPos.x * 0.7 + worldPos.z * 0.5);
    float wB = sin(timeSec * 7.3 + worldPos.y * 1.1);
    flicker = 1.0 + (wA * 0.036 + wB * 0.018) * smoothstep(0.1, 0.9, blockL);
#endif

    float torchCurve = safe_pow(blockL, 1.62) * 0.95 + safe_pow(blockL, 4.0) * 0.90;
    vec3 warmCore    = vec3(1.42, 0.80, 0.34);
    vec3 warmTail    = vec3(0.96, 0.45, 0.17);
    vec3 blockColor  = mix(warmTail, warmCore, smoothstep(0.2, 0.92, blockL));

    float boostDim   = mix(mix(1.18, 0.86, dayFactor * skyL), 1.32, max(netherFactor, endFactor));
    vec3 blockContribution = blockColor * torchCurve * TORCH_STRENGTH * boostDim * flicker;

    // ---- 5. MINIMUM AMBIENT FLOOR ----
    vec3 ambientFloor = mix(vec3(0.055, 0.068, 0.095), vec3(0.075, 0.080, 0.090), dayFactor);
    ambientFloor = mix(ambientFloor, vec3(0.12, 0.06, 0.05), netherFactor);
    ambientFloor = mix(ambientFloor, vec3(0.09, 0.08, 0.14), endFactor);
    ambientFloor *= MIN_AMBIENT_LIGHT * 12.0 * mix(0.65, 1.0, ao);

    return max(skyContribution + blockContribution + ambientFloor, vec3_splat(0.018));
}

// Efek basah & genangan saat hujan (Overworld saja)
void apply_rain_wetness(
    inout vec3 albedoLinear,
    float rainFactor,
    float skyL,
    float netherFactor,
    float endFactor,
    vec3 worldPos,
    vec3 viewDir,
    vec3 fogColorLin
) {
#if ENABLE_RAIN_WETNESS
    float overworldMask = (1.0 - netherFactor) * (1.0 - endFactor);
    float wetness = rainFactor * smoothstep(0.55, 0.95, skyL) * overworldMask;
    if (wetness > 0.01) {
        float puddle = smoothstep(0.42, 0.72, value_noise2D(worldPos.xz * 0.18));
        albedoLinear *= mix(1.0, 0.75, wetness * (0.55 + 0.45 * puddle));
        float ndv = clamp(dot(vec3(0.0, 1.0, 0.0), -viewDir), 0.0, 1.0);
        float fres = safe_pow(1.0 - ndv, 4.0) * puddle * wetness * 0.34;
        albedoLinear += fogColorLin * fres;
    }
#endif
}

// Kilau kristal halus untuk es & salju (mendukung nuansa 26.70 Deep Freeze)
void apply_ice_sparkle(
    inout vec3 colorLinear,
    vec3 albedoSrgb,
    vec3 worldPos,
    vec3 viewDir,
    float timeSec
) {
#if ENABLE_ICE_SPARKLE
    float blueDominance = smoothstep(0.06, 0.22, albedoSrgb.b - albedoSrgb.r);
    float brightFrost   = smoothstep(0.52, 0.90, luma(albedoSrgb));
    float iceMask       = blueDominance * brightFrost;
    if (iceMask > 0.02) {
        float cell = hash21(floor(worldPos.xz * 4.0 + worldPos.y * 2.0));
        float blink = safe_pow(max(sin(timeSec * 2.4 + cell * 28.0 + dot(viewDir, worldPos) * 0.05), 0.0), 16.0);
        colorLinear += vec3(0.48, 0.76, 1.05) * blink * iceMask * 0.28;
    }
#endif
}

#endif // AETHERIS_LIGHTING_H
