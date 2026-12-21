#ifndef AETHERIS_WATER_H
#define AETHERIS_WATER_H

#include "common.sh"

float water_wave_height(vec2 xz, float t) {
    float h = 0.0;
    h += sin(xz.x * 0.68 + t * 1.35) * cos(xz.y * 0.54 + t * 0.92) * 0.045;
#if WATER_WAVE_LAYERS >= 2
    h += sin((xz.x * 0.95 - xz.y * 0.62) + t * 1.95) * 0.028;
#endif
#if WATER_WAVE_LAYERS >= 3
    h += cos((xz.x * 1.55 + xz.y * 1.25) - t * 2.40) * 0.016;
#endif
#if WATER_WAVE_LAYERS >= 4
    h += sin((xz.x * 2.35 - xz.y * 1.85) + t * 3.10) * 0.009;
#endif
    return h;
}

vec3 compute_water_normal(vec2 xz, float t) {
    const float eps = 0.08;
    float hL = water_wave_height(xz - vec2(eps, 0.0), t);
    float hR = water_wave_height(xz + vec2(eps, 0.0), t);
    float hD = water_wave_height(xz - vec2(0.0, eps), t);
    float hU = water_wave_height(xz + vec2(0.0, eps), t);
    return safe_norm(vec3(hL - hR, 2.0 * eps, hD - hU));
}

float water_caustic_pattern(vec2 xz, float t) {
#if ENABLE_WATER_CAUSTICS
    vec2 uv1 = xz * 0.44 + vec2(t * 0.06, -t * 0.045);
    float n1 = abs(value_noise2D(uv1) * 2.0 - 1.0);
    float c1 = safe_pow(1.0 - n1, 4.0);
    #if WATER_CAUSTIC_LAYERS >= 2
        vec2 uv2 = xz * 0.70 - vec2(t * 0.052, t * 0.075);
        float n2 = abs(value_noise2D(uv2) * 2.0 - 1.0);
        float c2 = safe_pow(1.0 - n2, 4.0);
        return clamp((c1 + c2) * 0.74, 0.0, 1.0);
    #else
        return clamp(c1 * 1.18, 0.0, 1.0);
    #endif
#else
    return 0.0;
#endif
}

vec4 shade_water_surface(
    vec3 baseLinear,
    vec3 worldPos,
    vec3 viewDir,
    vec3 lighting,
    vec3 fogColorLin,
    vec3 fogColorSrgb,
    float skyL,
    float timeSec,
    float rainFactor
) {
    float dayFactor    = get_day_factor(fogColorSrgb);
    float sunsetFactor = get_sunset_factor(fogColorSrgb);

    vec3 wNormal = compute_water_normal(worldPos.xz, timeSec);
    vec3 V = safe_norm(-viewDir);
    float ndv = clamp(dot(wNormal, V), 0.0, 1.0);

    float fresnel = clamp(0.04 + 0.96 * safe_pow(1.0 - ndv, 4.2), 0.0, 0.94);

    // Absorpsi warna dangkal -> dalam berpadu warna biome
    vec3 shallowTint = mix(vec3(0.07, 0.44, 0.50), baseLinear * 1.1, 0.35);
    vec3 deepTint    = mix(vec3(0.02, 0.13, 0.25), baseLinear * 0.45, 0.30);
    vec3 waterBody   = mix(shallowTint, deepTint, clamp(1.0 - ndv * 0.85, 0.0, 1.0)) * lighting;

    // Caustics bergerak di air
    float caustic = water_caustic_pattern(worldPos.xz, timeSec) * smoothstep(0.25, 0.95, skyL);
    vec3 causticColor = mix(vec3(0.20, 0.58, 0.72), vec3(0.78, 0.96, 1.00), dayFactor);
    waterBody += causticColor * caustic * (0.30 + 0.18 * dayFactor) * (1.0 - rainFactor * 0.5);

    // Pantulan langit halus (non-RTX Schlick)
    vec3 reflSky = mix(fogColorLin * 0.88, vec3(0.30, 0.58, 0.94), dayFactor * 0.55);
    reflSky = mix(reflSky, vec3(1.18, 0.68, 0.36), sunsetFactor * 0.60);
    reflSky = mix(reflSky, vec3(0.08, 0.13, 0.25), (1.0 - dayFactor) * 0.65);

    // Specular glint matahari / bulan
    vec3 sunDir = safe_norm(vec3(0.42, mix(0.28, 0.72, dayFactor) - sunsetFactor * 0.35, 0.55));
    vec3 H = safe_norm(sunDir + V);
    float spec = safe_pow(max(dot(wNormal, H), 0.0), 104.0);
    vec3 specColor = mix(vec3(0.65, 0.78, 1.0), vec3(1.75, 1.42, 1.04), dayFactor);
    specColor = mix(specColor, vec3(1.95, 0.92, 0.45), sunsetFactor * 0.68);
    float glint = spec * smoothstep(0.45, 0.95, skyL) * (1.0 - rainFactor * 0.78);

    // Busa puncak ombak tipis
    float waveH = water_wave_height(worldPos.xz, timeSec);
    float foam = smoothstep(0.044, 0.070, waveH) * 0.20 * smoothstep(0.3, 0.9, skyL);

    vec3 finalRgb = mix(waterBody, reflSky, fresnel * 0.80) + specColor * glint + vec3_splat(foam);
    float alpha = clamp(mix(1.0 - WATER_CLARITY * 0.56, 0.94, fresnel), 0.40, 0.95);
    return vec4(finalRgb, alpha);
}

#endif // AETHERIS_WATER_H
