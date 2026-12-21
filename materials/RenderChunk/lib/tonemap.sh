#ifndef AETHERIS_TONEMAP_H
#define AETHERIS_TONEMAP_H

#include "common.sh"

vec3 tonemap_aces_fast(vec3 x) {
    const float a = 2.51;
    const float b = 0.03;
    const float c = 2.43;
    const float d = 0.59;
    const float e = 0.14;
    return clamp((x * (a * x + b)) / max(x * (c * x + d) + e, vec3_splat(1e-5)), 0.0, 1.0);
}

vec3 tonemap_reinhard_ext(vec3 x) {
    const float whitePt = 2.5;
    vec3 num = x * (1.0 + x / (whitePt * whitePt));
    return clamp(num / max(1.0 + x, vec3_splat(1e-5)), 0.0, 1.0);
}

vec3 tonemap_agx_lite(vec3 x) {
    x = max(x, vec3_splat(0.0));
    mat3 m = mat3(
        0.842479, 0.042328, 0.042376,
        0.078434, 0.878469, 0.078434,
        0.079224, 0.079166, 0.879143
    );
    vec3 c = mul(m, x);
    c = clamp(c / max(c + vec3_splat(0.85), vec3_splat(1e-5)), 0.0, 1.0);
    c = safe_pow3(c, 1.16);
    return clamp(c * 1.12, 0.0, 1.0);
}

vec3 apply_color_grading(vec3 colorLinear) {
    vec3 c = max(colorLinear * EXPOSURE, vec3_splat(0.0));
#if TONEMAP_MODE == 0
    c = tonemap_reinhard_ext(c);
#elif TONEMAP_MODE == 2
    c = tonemap_agx_lite(c);
#else
    c = tonemap_aces_fast(c);
#endif
    c = mix(c, c * c * (3.0 - 2.0 * c), CONTRAST - 1.0);
    float lum = luma(c);
    c = mix(vec3_splat(lum), c, SATURATION);
    return clamp(c, 0.0, 1.0);
}

#endif // AETHERIS_TONEMAP_H
