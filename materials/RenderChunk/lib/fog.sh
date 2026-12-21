#ifndef AETHERIS_FOG_H
#define AETHERIS_FOG_H

#include "common.sh"

vec3 apply_atmospheric_fog(
    vec3 colorLinear,
    float fogAmount,
    vec3 fogColorLinear,
    vec3 viewDir,
    vec3 worldPos,
    float timeSec,
    float dayFactor,
    float sunsetFactor,
    float rainFactor,
    float netherFactor,
    float endFactor
) {
    float f = clamp(fogAmount * FOG_DENSITY_BOOST, 0.0, 1.0);
    vec3 fogCol = fogColorLinear;

#if ENABLE_MIE_FOG_GLOW
    if (netherFactor < 0.25 && endFactor < 0.25) {
        vec3 sunDir = safe_norm(vec3(0.42, mix(0.28, 0.72, dayFactor) - sunsetFactor * 0.35, 0.55));
        float cosTheta = clamp(dot(safe_norm(viewDir), sunDir), 0.0, 1.0);
        float mie = safe_pow(cosTheta, 6.0) * 0.46 + safe_pow(cosTheta, 24.0) * 0.36;
        vec3 glowTint = mix(vec3(0.95, 0.82, 0.58), vec3(1.36, 0.62, 0.28), sunsetFactor);
        glowTint *= dayFactor * (1.0 - rainFactor * 0.8);
        fogCol += glowTint * mie * f;
    }
#endif

#if ENABLE_NETHER_HAZE
    if (netherFactor > 0.01) {
        float hazeWave = value_noise2D(worldPos.xz * 0.04 + vec2(timeSec * 0.05, -timeSec * 0.03));
        vec3 emberTint = mix(fogColorLinear, vec3(0.88, 0.24, 0.08), 0.38);
        fogCol = mix(fogCol, emberTint, netherFactor * (0.35 + 0.35 * hazeWave));
    }
#endif

    if (endFactor > 0.01) {
        vec3 voidMist = mix(vec3(0.06, 0.03, 0.12), vec3(0.18, 0.09, 0.28), clamp(viewDir.y * 0.5 + 0.5, 0.0, 1.0));
        fogCol = mix(fogCol, voidMist, endFactor * 0.62);
    }

    return mix(colorLinear, fogCol, smoothstep(0.0, 1.0, f));
}

#endif // AETHERIS_FOG_H
