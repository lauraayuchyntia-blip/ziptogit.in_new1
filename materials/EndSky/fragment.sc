$input v_texcoord0, v_worldDir

#include <bgfx_shader.sh>
#include "../RenderChunk/config.h"
#include "../RenderChunk/lib/common.sh"
#include "../RenderChunk/lib/tonemap.sh"

SAMPLER2D_AUTOREG(s_MatTexture);
uniform vec4 ViewPositionAndTime;

void main() {
    vec3 dir = safe_norm(v_worldDir);
    float timeSec = ViewPositionAndTime.w;
    vec3 baseTex = srgb_to_linear(texture2D(s_MatTexture, v_texcoord0).rgb);

    vec3 deepVoid = vec3(0.025, 0.014, 0.052);
    vec3 midNeb   = vec3(0.11, 0.045, 0.21);
    vec3 endCol   = mix(deepVoid, midNeb, clamp(1.0 - abs(dir.y), 0.0, 1.0));

#if ENABLE_END_AURORA
    vec2 nUV = dir.xz / max(abs(dir.y) + 0.28, 0.28) * 1.25 + vec2(timeSec * 0.015, -timeSec * 0.010);
    float neb = fbm2(nUV);
    float auroraBand = smoothstep(0.32, 0.82, neb) * smoothstep(0.95, 0.15, abs(dir.y));
    vec3 auraTint = mix(vec3(0.38, 0.14, 0.62), vec3(0.18, 0.56, 0.72), smoothstep(0.2, 0.8, dir.x * 0.5 + 0.5));
    endCol += auraTint * auroraBand * 0.55;
#endif

    // Subtle void stars
    vec2 starCell = floor(v_texcoord0 * 90.0);
    float sr = hash21(starCell);
    float twinkle = 0.6 + 0.4 * sin(timeSec * 2.2 + sr * 42.0);
    float star = step(0.992, sr) * twinkle;
    endCol += vec3(0.86, 0.76, 1.05) * star * 0.85;

    vec3 mixed = max(endCol, baseTex * 0.75);
    gl_FragColor = vec4(apply_dither(linear_to_srgb(apply_color_grading(mixed)), gl_FragCoord.xy), 1.0);
}
