$input v_color0, v_texcoord0, v_normal, v_fog, v_viewDir

#include <bgfx_shader.sh>
#include "../RenderChunk/config.h"
#include "../RenderChunk/lib/common.sh"
#include "../RenderChunk/lib/tonemap.sh"

SAMPLER2D_AUTOREG(s_MatTexture);
uniform vec4 TileLightColor;
uniform vec4 FogAndDistanceControl;

void main() {
    vec4 tex = texture2D(s_MatTexture, v_texcoord0);
#ifdef ALPHA_TEST
    if (tex.a < 0.5) discard;
#endif

    vec3 albedoLin = srgb_to_linear(tex.rgb * v_color0.rgb);
    vec3 fogLin    = srgb_to_linear(v_fog.rgb);

    float netherFactor = detect_nether(v_fog.rgb, FogAndDistanceControl);
    float endFactor    = detect_end(v_fog.rgb, FogAndDistanceControl);

    vec3 N = safe_norm(v_normal);
    vec3 V = safe_norm(v_viewDir);
    vec3 lightDir = safe_norm(vec3(0.35, 0.85, 0.42));
    float ndl = clamp(dot(N, lightDir) * 0.5 + 0.5, 0.0, 1.0);

    vec3 tileLight = clamp(srgb_to_linear(TileLightColor.rgb), vec3_splat(0.10), vec3_splat(1.15));
    float dimFloor = mix(1.0, 0.88, max(netherFactor, endFactor));
    vec3 shade = tileLight * mix(0.72, 1.14, ndl) * dimFloor;

    float rim = safe_pow(1.0 - clamp(dot(N, V), 0.0, 1.0), 3.6);
    vec3 rimCol = mix(vec3(0.28, 0.36, 0.50), vec3(0.88, 0.32, 0.14), netherFactor);
    rimCol = mix(rimCol, vec3(0.50, 0.34, 0.86), endFactor);

    vec3 lit = albedoLin * shade + rimCol * rim * 0.08;
    lit = mix(lit, fogLin, v_fog.a);

    vec3 outSrgb = apply_dither(linear_to_srgb(apply_color_grading(lit)), gl_FragCoord.xy);
    gl_FragColor = vec4(outSrgb, tex.a * v_color0.a);
}
