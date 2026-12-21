$input v_color0, v_worldPos

#include <bgfx_shader.sh>
#include "../RenderChunk/config.h"
#include "../RenderChunk/lib/common.sh"
#include "../RenderChunk/lib/tonemap.sh"

uniform vec4 FogColor;
uniform vec4 FogAndDistanceControl;

void main() {
    float dayFactor    = get_day_factor(FogColor.rgb);
    float sunsetFactor = get_sunset_factor(FogColor.rgb);
    float rainFactor   = get_rain_factor(FogAndDistanceControl, FogColor.rgb);

    vec3 litCloud   = mix(vec3(0.22, 0.28, 0.42), vec3(1.18, 1.15, 1.10), dayFactor);
    litCloud        = mix(litCloud, vec3(1.42, 0.72, 0.42), sunsetFactor * 0.82);
    litCloud        = mix(litCloud, vec3(0.44, 0.48, 0.54), rainFactor * 0.80);

    vec3 shadeCloud = mix(vec3(0.08, 0.11, 0.19), vec3(0.56, 0.65, 0.78), dayFactor);
    shadeCloud      = mix(shadeCloud, vec3(0.62, 0.35, 0.33), sunsetFactor * 0.72);
    shadeCloud      = mix(shadeCloud, vec3(0.24, 0.28, 0.34), rainFactor * 0.74);

    float brightness = clamp(luma(v_color0.rgb), 0.0, 1.0);
    vec3 cloudCol = mix(shadeCloud, litCloud, smoothstep(0.35, 0.92, brightness));

    float horizDist = length(v_worldPos.xz);
    float fade = 1.0 - smoothstep(140.0, 380.0, horizDist);
    float alpha = clamp(v_color0.a * mix(0.72, 0.92, dayFactor) * fade, 0.0, 0.92);
    if (alpha < 0.02) discard;

    gl_FragColor = vec4(linear_to_srgb(apply_color_grading(cloudCol)), alpha);
}
