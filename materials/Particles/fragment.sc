$input v_color0, v_texcoord0, v_fog

#include <bgfx_shader.sh>
#include "../RenderChunk/config.h"
#include "../RenderChunk/lib/common.sh"
#include "../RenderChunk/lib/tonemap.sh"

SAMPLER2D_AUTOREG(s_ParticleTexture);

void main() {
    vec4 tex = texture2D(s_ParticleTexture, v_texcoord0);
#ifdef ALPHA_TEST
    if (tex.a < 0.5) discard;
#endif
    if (tex.a < 0.02) discard;

    vec3 pSrgb = tex.rgb * v_color0.rgb;
    vec3 pLin  = srgb_to_linear(pSrgb);
    vec3 fogLin = srgb_to_linear(v_fog.rgb);

    // Emissive pop untuk partikel lava, api, dan portal
    float isLavaSpark = smoothstep(0.55, 0.90, pSrgb.r) * smoothstep(0.15, 0.65, pSrgb.g) * smoothstep(0.45, 0.12, pSrgb.b);
    float isPortal    = smoothstep(0.35, 0.78, pSrgb.b) * smoothstep(0.25, 0.70, pSrgb.r) * smoothstep(0.55, 0.20, pSrgb.g);
    float emissive    = max(isLavaSpark * 2.1, isPortal * 1.45);

    pLin *= (1.0 + emissive);
    // Hanya campurkan kabut penuh pada partikel non-emissive agar percikan lava tetap menonjol
    float fogBlend = v_fog.a * (1.0 - clamp(emissive * 0.45, 0.0, 0.85));
    pLin = mix(pLin, fogLin, fogBlend);

    gl_FragColor = vec4(linear_to_srgb(apply_color_grading(pLin)), tex.a * v_color0.a);
}
