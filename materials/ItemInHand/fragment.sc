$input v_color0, v_texcoord0, v_normal, v_fog

#include <bgfx_shader.sh>
#include "../RenderChunk/config.h"
#include "../RenderChunk/lib/common.sh"
#include "../RenderChunk/lib/tonemap.sh"

uniform vec4 OverlayColor;
uniform vec4 TileLightColor;
uniform vec4 ChangeColor;
uniform vec4 FogAndDistanceControl;

void main() {
    vec3 baseCol = mix(v_color0.rgb, ChangeColor.rgb, ChangeColor.a);
    baseCol = mix(baseCol, OverlayColor.rgb, OverlayColor.a);

    vec3 albedoLin = srgb_to_linear(baseCol);
    vec3 N = safe_norm(v_normal);
    vec3 lightDir = safe_norm(vec3(0.32, 0.86, 0.38));
    float ndl = clamp(dot(N, lightDir) * 0.5 + 0.5, 0.0, 1.0);

    vec3 tileLight = max(srgb_to_linear(TileLightColor.rgb), vec3_splat(0.16));
    vec3 lit = albedoLin * tileLight * mix(0.80, 1.18, ndl);

    vec3 outSrgb = apply_dither(linear_to_srgb(apply_color_grading(lit)), gl_FragCoord.xy);
    gl_FragColor = vec4(outSrgb, v_color0.a);
}
