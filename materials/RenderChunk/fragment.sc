$input v_color0, v_fog, v_texcoord0, v_lightmapUV, v_worldPos, v_chunkPos, v_waterFlag

#include <bgfx_shader.sh>
#include "config.h"
#include "lib/common.sh"
#include "lib/tonemap.sh"
#include "lib/lighting.sh"
#include "lib/lava.sh"
#include "lib/water.sh"
#include "lib/fog.sh"

SAMPLER2D_AUTOREG(s_MatTexture);
SAMPLER2D_AUTOREG(s_LightMapTexture);
SAMPLER2D_AUTOREG(s_SeasonsTexture);

uniform vec4 FogAndDistanceControl;
uniform vec4 FogColor;
uniform vec4 ViewPositionAndTime;

void main() {
#if defined(DEPTH_ONLY_OPAQUE) || defined(DEPTH_ONLY)
    vec4 diffuse = texture2D(s_MatTexture, v_texcoord0);
    #ifdef ALPHA_TEST
        if (diffuse.a < 0.5) discard;
    #endif
    gl_FragColor = vec4(1.0, 1.0, 1.0, 1.0);
    return;
#endif

    vec4 diffuse = texture2D(s_MatTexture, v_texcoord0);
#ifdef ALPHA_TEST
    if (diffuse.a < 0.5) discard;
#endif

    float vertexAO    = clamp(max(max(v_color0.r, v_color0.g), v_color0.b), 0.0, 1.0);
    vec3 albedoSrgb   = diffuse.rgb * v_color0.rgb;
    vec3 albedoLinear = srgb_to_linear(albedoSrgb);
    vec3 fogColorLin  = srgb_to_linear(v_fog.rgb);
    float timeSec     = ViewPositionAndTime.w;
    vec3 relPos       = v_worldPos - ViewPositionAndTime.xyz;
    float camDist     = length(relPos);
    vec3 viewDir      = safe_norm(relPos);

    float dayFactor    = get_day_factor(v_fog.rgb);
    float sunsetFactor = get_sunset_factor(v_fog.rgb);
    float rainFactor   = get_rain_factor(FogAndDistanceControl, v_fog.rgb);
    float netherFactor = detect_nether(v_fog.rgb, FogAndDistanceControl);
    float endFactor    = detect_end(v_fog.rgb, FogAndDistanceControl);
    float underwaterF  = detect_underwater(v_fog.rgb, FogAndDistanceControl);

    vec3 sunDir = safe_norm(vec3(0.42, mix(0.28, 0.72, dayFactor) - sunsetFactor * 0.35, 0.55));

    vec3 lighting = compute_world_lighting(
        v_lightmapUV,
        vertexAO,
        v_worldPos,
        v_fog.rgb,
        timeSec,
        rainFactor,
        netherFactor,
        endFactor
    );

    // ---- Directional Face Sunlight (tanpa extra vertex attribute via dFdx/dFdy) ----
#if ENABLE_FACE_SUNLIGHT && !defined(TRANSPARENT)
    if (netherFactor < 0.5 && endFactor < 0.5) {
        vec3 faceN = safe_norm(cross(dFdx(v_worldPos), dFdy(v_worldPos)));
        float ndl = clamp(dot(faceN, sunDir), 0.0, 1.0);
        float sunMask = smoothstep(0.55, 0.95, v_lightmapUV.y) * dayFactor * (1.0 - rainFactor * 0.75);
        float shadeScale = mix(0.84, 1.18, ndl);
        lighting *= mix(1.0, shadeScale, sunMask);
    }
#endif

    // ---- Dynamic Camera Torch Aura (opsional untuk eksplorasi gua tanpa addon) ----
#if ENABLE_DYNAMIC_TORCH_AURA
    float aura = clamp(1.0 - camDist / DYNAMIC_TORCH_RADIUS, 0.0, 1.0);
    aura = safe_pow(aura, 2.0);
    float darkMask = 1.0 - smoothstep(0.25, 0.85, max(v_lightmapUV.x, v_lightmapUV.y * dayFactor));
    lighting += vec3(1.15, 0.68, 0.30) * aura * darkMask * 0.85;
#endif

    vec3 finalLinear;
    float finalAlpha = diffuse.a;

#ifdef TRANSPARENT
    if (v_waterFlag > 0.5) {
        vec4 wOut = shade_water_surface(
            albedoLinear,
            v_worldPos,
            viewDir,
            lighting,
            fogColorLin,
            v_fog.rgb,
            v_lightmapUV.y,
            timeSec,
            rainFactor
        );
        finalLinear = wOut.rgb;
        finalAlpha  = wOut.a;
    } else {
        finalLinear = albedoLinear * lighting;
        finalAlpha  = diffuse.a * v_color0.a;
    }
#else
    float lavaMask = detect_lava_mask(albedoSrgb, v_lightmapUV.x);
    if (lavaMask > 0.25) {
        vec3 lavaCol = shade_lava_surface(albedoLinear, v_worldPos, timeSec);
        finalLinear  = mix(albedoLinear * lighting, lavaCol, smoothstep(0.25, 0.85, lavaMask));
    } else {
        apply_rain_wetness(albedoLinear, rainFactor, v_lightmapUV.y, netherFactor, endFactor, v_worldPos, viewDir, fogColorLin);
        finalLinear = albedoLinear * lighting;

        // ---- Foliage Subsurface Scattering (daun/rumput backlit hangat) ----
        #if ENABLE_FOLIAGE_SSS && defined(ALPHA_TEST)
            float backLit = safe_pow(clamp(dot(viewDir, sunDir), 0.0, 1.0), 4.0);
            float sssMask = smoothstep(0.45, 0.95, v_lightmapUV.y) * dayFactor * (1.0 - rainFactor * 0.8);
            vec3 sssTint  = mix(vec3(0.85, 1.08, 0.38), vec3(1.38, 0.82, 0.28), sunsetFactor);
            finalLinear += albedoLinear * sssTint * backLit * sssMask * 0.55;
        #endif

        // ---- Underwater Caustics pada dasar laut/sungai ----
        #if ENABLE_UNDERWATER_CAUSTICS
            if (underwaterF > 0.05) {
                float uCaustic = water_caustic_pattern(v_worldPos.xz + v_worldPos.y * 0.25, timeSec * 0.92);
                finalLinear += vec3(0.24, 0.68, 0.82) * uCaustic * underwaterF * smoothstep(0.2, 0.9, v_lightmapUV.y) * 0.42;
            }
        #endif

        #if ENABLE_EMISSIVE_BOOST
            float emMask = smoothstep(0.84, 0.99, v_lightmapUV.x) * smoothstep(0.45, 0.88, luma(albedoSrgb));
            finalLinear += albedoLinear * emMask * 0.68;
        #endif

        apply_ice_sparkle(finalLinear, albedoSrgb, v_worldPos, viewDir, timeSec);
    }
#endif

    finalLinear = apply_atmospheric_fog(
        finalLinear,
        v_fog.a,
        fogColorLin,
        viewDir,
        v_worldPos,
        timeSec,
        dayFactor,
        sunsetFactor,
        rainFactor,
        netherFactor,
        endFactor
    );

    vec3 outSrgb = linear_to_srgb(apply_color_grading(finalLinear));
    outSrgb = apply_dither(outSrgb, gl_FragCoord.xy);
    gl_FragColor = vec4(outSrgb, finalAlpha);
}
