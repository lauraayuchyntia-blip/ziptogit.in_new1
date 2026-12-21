$input v_texcoord0

#include <bgfx_shader.sh>
#include "../RenderChunk/config.h"
#include "../RenderChunk/lib/common.sh"
#include "../RenderChunk/lib/tonemap.sh"

SAMPLER2D_AUTOREG(s_SunMoonTexture);
uniform vec4 SunMoonColor;
uniform vec4 FogColor;
uniform vec4 FogAndDistanceControl;

void main() {
    vec4 tex = texture2D(s_SunMoonTexture, v_texcoord0);
    float rainFactor = get_rain_factor(FogAndDistanceControl, FogColor.rgb);
    float dayFactor  = get_day_factor(FogColor.rgb);

    vec3 col = srgb_to_linear(tex.rgb * SunMoonColor.rgb);
    vec3 glowTint = mix(vec3(0.72, 0.84, 1.15), vec3(1.55, 1.24, 0.86), dayFactor);
    col *= glowTint * mix(1.25, 0.35, rainFactor);

    float alpha = clamp(tex.a * SunMoonColor.a * (1.0 - rainFactor * 0.78), 0.0, 1.0);
    if (alpha < 0.01) discard;

    gl_FragColor = vec4(linear_to_srgb(apply_color_grading(col)), alpha);
}
