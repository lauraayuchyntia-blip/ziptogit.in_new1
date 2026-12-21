#ifndef AETHERIS_COMMON_H
#define AETHERIS_COMMON_H

// =========================================================================
// Guard Matematika Mobile (Anti-NaN / Anti-Inf untuk PowerVR & Mali GLES3)
// =========================================================================
float safe_div(float a, float b) {
    return a / max(b, 1e-5);
}

float safe_pow(float x, float p) {
    return pow(max(x, 0.0), p);
}

vec3 safe_pow3(vec3 v, float p) {
    return pow(max(v, vec3_splat(0.0)), vec3_splat(p));
}

vec3 safe_norm(vec3 v) {
    float lenSq = dot(v, v);
    if (lenSq < 1e-8) {
        return vec3(0.0, 1.0, 0.0);
    }
    return v * inversesqrt(lenSq);
}

float luma(vec3 c) {
    return dot(c, vec3(0.2126, 0.7152, 0.0722));
}

vec3 srgb_to_linear(vec3 c) {
    return safe_pow3(c, 2.2);
}

vec3 linear_to_srgb(vec3 c) {
    return safe_pow3(max(c, vec3_splat(0.0)), 1.0 / 2.2);
}

// Hash & 2D value noise murah (tanpa loop 3D berat)
float hash21(vec2 p) {
    p = fract(p * vec2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}

float value_noise2D(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    vec2 u = f * f * (3.0 - 2.0 * f);

    float a = hash21(i);
    float b = hash21(i + vec2(1.0, 0.0));
    float c = hash21(i + vec2(0.0, 1.0));
    float d = hash21(i + vec2(1.0, 1.0));

    return mix(mix(a, b, u.x), mix(c, d, u.x), u.y);
}

// 2-octave FBM murah (aman untuk PowerVR)
float fbm2(vec2 p) {
    float v = value_noise2D(p) * 0.62;
    v += value_noise2D(p * 2.13 + vec2(17.1, 31.7)) * 0.38;
    return v;
}

// Evaluasi waktu hari & cuaca
float get_day_factor(vec3 fogColor) {
    return clamp(smoothstep(0.06, 0.58, luma(fogColor)), 0.0, 1.0);
}

float get_sunset_factor(vec3 fogColor) {
    float warmth = clamp((fogColor.r - fogColor.b) * 1.65, 0.0, 1.0);
    float day = get_day_factor(fogColor);
    return warmth * smoothstep(0.0, 0.25, day) * smoothstep(1.0, 0.45, day);
}

float get_rain_factor(vec4 fogControl, vec3 fogColor) {
    float sat = max(max(fogColor.r, fogColor.g), fogColor.b) - min(min(fogColor.r, fogColor.g), fogColor.b);
    float closeFog = smoothstep(0.65, 0.25, fogControl.x);
    return clamp(closeFog * smoothstep(0.28, 0.08, sat), 0.0, 1.0);
}

// Heuristik deteksi dimensi ringan (0=Overworld, 1=Nether, 2=The End)
float detect_nether(vec3 fogColor, vec4 fogControl) {
    float redBias   = smoothstep(0.14, 0.42, fogColor.r - fogColor.b);
    float crimson   = smoothstep(0.05, 0.25, fogColor.r) * smoothstep(0.45, 0.18, fogColor.g);
    float soulBlue  = smoothstep(0.08, 0.22, fogColor.b - fogColor.r) * smoothstep(0.35, 0.12, luma(fogColor));
    float closeFog  = smoothstep(0.42, 0.08, fogControl.x);
    float isNether  = max(redBias * crimson, soulBlue) * closeFog;
    return clamp(isNether, 0.0, 1.0);
}

float detect_end(vec3 fogColor, vec4 fogControl) {
    float purple    = smoothstep(0.02, 0.14, fogColor.b - fogColor.g) * smoothstep(0.01, 0.10, fogColor.r - fogColor.g);
    float dim       = smoothstep(0.28, 0.04, luma(fogColor));
    float farEnough = smoothstep(0.02, 0.20, fogControl.x);
    return clamp(purple * dim * farEnough, 0.0, 1.0);
}


// Deteksi kamera sedang di dalam air (dari warna & jarak kabut biru-cyan)
float detect_underwater(vec3 fogColor, vec4 fogControl) {
    float blueGreen = smoothstep(0.06, 0.25, fogColor.b - fogColor.r) * smoothstep(0.02, 0.16, fogColor.g - fogColor.r);
    float veryClose = smoothstep(0.55, 0.12, fogControl.x);
    return clamp(blueGreen * veryClose, 0.0, 1.0);
}

// Interleaved Gradient Noise (IGN) anti color-banding untuk layar mobile 8-bit
float ign_dither(vec2 screenPos) {
    return fract(52.9829189 * fract(dot(screenPos, vec2(0.06711056, 0.00583715))));
}

vec3 apply_dither(vec3 colorSrgb, vec2 screenPos) {
#if ENABLE_ANTI_BANDING
    float d = (ign_dither(screenPos) - 0.5) / 255.0;
    return clamp(colorSrgb + vec3_splat(d), 0.0, 1.0);
#else
    return colorSrgb;
#endif
}

#endif // AETHERIS_COMMON_H
