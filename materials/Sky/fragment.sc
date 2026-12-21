$input v_color0, v_worldDir

#include <bgfx_shader.sh>
#include "../RenderChunk/config.h"
#include "../RenderChunk/lib/common.sh"
#include "../RenderChunk/lib/tonemap.sh"

uniform vec4 SkyColor;
uniform vec4 FogColor;
uniform vec4 FogAndDistanceControl;
uniform vec4 ViewPositionAndTime;

void main() {
    vec3 dir = safe_norm(v_worldDir);
    float horizon = clamp(1.0 - abs(dir.y), 0.0, 1.0);
    float timeSec = ViewPositionAndTime.w;

    vec3 fogLin = srgb_to_linear(FogColor.rgb);
    vec3 skyLin = srgb_to_linear(SkyColor.rgb);

    float dayFactor    = get_day_factor(FogColor.rgb);
    float sunsetFactor = get_sunset_factor(FogColor.rgb);
    float rainFactor   = get_rain_factor(FogAndDistanceControl, FogColor.rgb);

    vec3 zenith = mix(vec3(0.014, 0.024, 0.068), vec3(0.07, 0.29, 0.78), dayFactor);
    vec3 hCol   = mix(vec3(0.055, 0.090, 0.168), vec3(0.54, 0.76, 0.96), dayFactor);

    zenith = mix(zenith, vec3(0.18, 0.23, 0.50), sunsetFactor * 0.76);
    hCol   = mix(hCol, vec3(1.22, 0.52, 0.25), sunsetFactor * 0.88);

    zenith = mix(zenith, fogLin * 0.72, rainFactor * 0.78);
    hCol   = mix(hCol, fogLin * 0.96, rainFactor * 0.72);

    vec3 col = mix(hCol, zenith, safe_pow(clamp(dir.y, 0.0, 1.0), 0.56));

#if ENABLE_SKY_WISPS
    if (dir.y > 0.04) {
        vec2 wispUV = dir.xz / max(dir.y + 0.18, 0.18) * 1.4 + vec2(timeSec * 0.012, -timeSec * 0.008);
        float wisp = smoothstep(0.48, 0.84, fbm2(wispUV)) * smoothstep(0.04, 0.35, dir.y);
        vec3 wispCol = mix(vec3(0.28, 0.34, 0.48), vec3(1.22, 1.15, 1.06), dayFactor);
        wispCol = mix(wispCol, vec3(1.38, 0.68, 0.38), sunsetFactor * 0.75);
        col = mix(col, wispCol, wisp * 0.28 * (1.0 - rainFactor * 0.7));
    }
#endif

    float hazeBand = safe_pow(horizon, 5.0);
    col = mix(col, mix(fogLin, hCol, 0.5), hazeBand * 0.72);

    vec3 sunDir = safe_norm(vec3(0.42, mix(0.28, 0.72, dayFactor) - sunsetFactor * 0.35, 0.55));
    float sDot = max(dot(dir, sunDir), 0.0);
    float corona = safe_pow(sDot, 12.0) * 0.32 + safe_pow(sDot, 96.0) * 0.95;
    vec3 sunCol = mix(vec3(0.65, 0.76, 1.0), vec3(1.58, 1.24, 0.82), dayFactor);
    sunCol = mix(sunCol, vec3(1.98, 0.84, 0.38), sunsetFactor * 0.74);
    col += sunCol * corona * (1.0 - rainFactor * 0.88);

    col = mix(col, skyLin, 0.12);
    gl_FragColor = vec4(apply_dither(linear_to_srgb(apply_color_grading(col)), gl_FragCoord.xy), 1.0);
}
