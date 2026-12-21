$input v_color0, v_starPos

#include <bgfx_shader.sh>
#include "../RenderChunk/config.h"
#include "../RenderChunk/lib/common.sh"

uniform vec4 StarsColor;
uniform vec4 FogColor;
uniform vec4 FogAndDistanceControl;
uniform vec4 ViewPositionAndTime;

void main() {
    float dayFactor  = get_day_factor(FogColor.rgb);
    float rainFactor = get_rain_factor(FogAndDistanceControl, FogColor.rgb);

    float seed = hash21(v_starPos.xy * 13.7 + v_starPos.z * 7.3);
    float twinkle = 0.65 + 0.35 * sin(ViewPositionAndTime.w * (1.8 + seed * 3.0) + seed * 24.0);

    float vis = (1.0 - smoothstep(0.18, 0.55, dayFactor)) * (1.0 - rainFactor * 0.92);
    vec3 col = v_color0.rgb * StarsColor.rgb * twinkle * 1.25;
    float alpha = clamp(v_color0.a * StarsColor.a * vis, 0.0, 1.0);
    if (alpha < 0.01) discard;

    gl_FragColor = vec4(col, alpha);
}
