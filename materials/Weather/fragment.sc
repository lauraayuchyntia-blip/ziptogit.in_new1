$input v_color0, v_texcoord0, v_fogAmt

#include <bgfx_shader.sh>
#include "../RenderChunk/config.h"
#include "../RenderChunk/lib/common.sh"

SAMPLER2D_AUTOREG(s_WeatherTexture);
uniform vec4 FogColor;

void main() {
    vec4 tex = texture2D(s_WeatherTexture, v_texcoord0);
    if (tex.a < 0.08) discard;

    // Rain tinted softly with sky/fog so it blends naturally at dusk & night
    vec3 tint = mix(vec3(0.75, 0.84, 0.96), FogColor.rgb * 1.15, 0.45);
    vec3 col = tex.rgb * v_color0.rgb * tint;
    float alpha = tex.a * v_color0.a * (1.0 - v_fogAmt * 0.85) * 0.72;
    if (alpha < 0.02) discard;

    gl_FragColor = vec4(col, alpha);
}
