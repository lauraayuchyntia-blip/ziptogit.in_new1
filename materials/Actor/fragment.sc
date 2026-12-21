$input v_color0, v_texcoord0, v_normal, v_fog, v_viewDir

#include <bgfx_shader.sh>
#include "../RenderChunk/config.h"
#include "../RenderChunk/lib/common.sh"
#include "../RenderChunk/lib/tonemap.sh"

SAMPLER2D_AUTOREG(s_MatTexture);
uniform vec4 OverlayColor;
uniform vec4 TileLightColor;
uniform vec4 FogAndDistanceControl;

void main() {
    vec4 albedo = texture2D(s_MatTexture, v_texcoord0);
#ifdef ALPHA_TEST
    if (albedo.a < 0.5) discard;
#endif
    albedo.rgb = mix(albedo.rgb, OverlayColor.rgb, OverlayColor.a);

    vec3 albedoLin = srgb_to_linear(albedo.rgb * v_color0.rgb);
    vec3 fogLin    = srgb_to_linear(v_fog.rgb);

    float netherFactor = detect_nether(v_fog.rgb, FogAndDistanceControl);
    float endFactor    = detect_end(v_fog.rgb, FogAndDistanceControl);

    vec3 N = safe_norm(v_normal);
    vec3 V = safe_norm(v_viewDir);
    vec3 lightDir = safe_norm(vec3(0.35, 0.85, 0.42));
    float ndl = clamp(dot(N, lightDir) * 0.5 + 0.5, 0.0, 1.0);

    // Subtle rim light agar mob/pemain menonjol di gua, Nether & The End
    float rim = safe_pow(1.0 - clamp(dot(N, V), 0.0, 1.0), 3.2);
    vec3 rimCol = mix(vec3(0.32, 0.42, 0.58), vec3(0.95, 0.35, 0.14), netherFactor);
    rimCol = mix(rimCol, vec3(0.55, 0.36, 0.92), endFactor);

    vec3 tileLight = max(srgb_to_linear(TileLightColor.rgb), vec3_splat(0.14));
    vec3 lit = albedoLin * tileLight * mix(0.76, 1.18, ndl) + rimCol * rim * 0.16;
    lit = mix(lit, fogLin, v_fog.a);

    gl_FragColor = vec4(linear_to_srgb(apply_color_grading(lit)), albedo.a);
}
