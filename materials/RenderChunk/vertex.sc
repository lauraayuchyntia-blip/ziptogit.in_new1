$input a_color0, a_position, a_texcoord0, a_texcoord1
#ifdef INSTANCING
    $input i_data0, i_data1, i_data2
#endif
$output v_color0, v_fog, v_texcoord0, v_lightmapUV, v_worldPos, v_chunkPos, v_waterFlag

#include <bgfx_shader.sh>
#include "config.h"
#include "lib/common.sh"
#include "lib/water.sh"

uniform vec4 FogAndDistanceControl;
uniform vec4 FogColor;
uniform vec4 ViewPositionAndTime;
uniform vec4 RenderChunkFogAlpha;

void main() {
    mat4 model;
#ifdef INSTANCING
    model = mtxFromCols(i_data0, i_data1, i_data2, vec4(0.0, 0.0, 0.0, 1.0));
#else
    model = u_model[0];
#endif

    vec3 worldPos = mul(model, vec4(a_position, 1.0)).xyz;
    float timeSec = ViewPositionAndTime.w;

#if defined(DEPTH_ONLY_OPAQUE) || defined(DEPTH_ONLY)
    vec2 lightmapUV = vec2(0.0, 0.0);
#else
    vec2 lightmapUV = a_texcoord1;
#endif

    float isWater = 0.0;
#ifdef TRANSPARENT
    if (a_color0.a < 0.95 && a_color0.a > 0.05) {
        isWater = 1.0;
    }
#endif

#if ENABLE_WAVING_FOLIAGE && defined(ALPHA_TEST)
    float windMask = smoothstep(0.35, 0.95, lightmapUV.y);
    float sway = sin(timeSec * 1.85 + worldPos.x * 1.15 + worldPos.z * 0.95) * 0.042;
    float gust = cos(timeSec * 0.72 + worldPos.x * 0.35 - worldPos.z * 0.40) * 0.024;
    worldPos.x += (sway + gust) * windMask;
    worldPos.z += (sway * 0.65 - gust * 0.45) * windMask;
#endif

#if ENABLE_WATER_WAVES && defined(TRANSPARENT)
    if (isWater > 0.5) {
        worldPos.y += water_wave_height(worldPos.xz, timeSec);
    }
#endif

    vec3 relPos = worldPos - ViewPositionAndTime.xyz;
    float dist = length(relPos);
    float fogDenom = max(FogAndDistanceControl.y - FogAndDistanceControl.x, 0.0001);
    float fogDist = dist / max(FogAndDistanceControl.z, 0.0001);
    float fogAmount = smoothstep(0.0, 1.0, clamp((fogDist - FogAndDistanceControl.x) / fogDenom, 0.0, 1.0));

    v_color0     = a_color0;
    v_texcoord0  = a_texcoord0;
    v_lightmapUV = lightmapUV;
    v_worldPos   = worldPos;
    v_chunkPos   = a_position;
    v_waterFlag  = isWater;
    v_fog        = vec4(FogColor.rgb, fogAmount);

    gl_Position = mul(u_viewProj, vec4(worldPos, 1.0));
}
