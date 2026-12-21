#ifndef AETHERIS_LAVA_H
#define AETHERIS_LAVA_H

#include "common.sh"

// Deteksi blok lava / magma panas dari warna tekstur sRGB
float detect_lava_mask(vec3 albedoSrgb, float blockL) {
    float hotOrange = smoothstep(0.55, 0.88, albedoSrgb.r) *
                      smoothstep(0.18, 0.72, albedoSrgb.g) *
                      smoothstep(0.45, 0.14, albedoSrgb.b);
    float highGlow  = smoothstep(0.68, 0.96, blockL);
    return clamp(hotOrange * highGlow, 0.0, 1.0);
}

vec3 shade_lava_surface(vec3 baseLinear, vec3 worldPos, float timeSec) {
#if ENABLE_LAVA_FLOW
    vec2 flowA = worldPos.xz * 0.65 + vec2(timeSec * 0.075, -timeSec * 0.052);
    vec2 flowB = worldPos.xz * 1.15 - vec2(timeSec * 0.048, timeSec * 0.085);

    float nA = fbm2(flowA);
    float nB = fbm2(flowB + nA * 0.45);
    float heat = clamp(nA * 0.55 + nB * 0.45, 0.0, 1.0);

    // Dual-layer crust gelap vs celah magma pijar
    vec3 crust   = vec3(0.22, 0.03, 0.01);
    vec3 magma   = vec3(1.18, 0.28, 0.03);
    vec3 core    = vec3(2.15, 1.18, 0.28);

    vec3 lavaCol = mix(crust, magma, smoothstep(0.22, 0.62, heat));
    lavaCol      = mix(lavaCol, core, smoothstep(0.64, 0.94, heat));

    // Subtle pulsing thermal wave
    float pulse = 0.92 + 0.08 * sin(timeSec * 2.2 + worldPos.x * 0.6 + worldPos.z * 0.6);
    vec3 blended = mix(baseLinear * 1.35, lavaCol, 0.72);
    return blended * LAVA_EMISSIVE_BOOST * pulse;
#else
    return baseLinear * LAVA_EMISSIVE_BOOST;
#endif
}

#endif // AETHERIS_LAVA_H
