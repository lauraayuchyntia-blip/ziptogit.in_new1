$input a_color0, a_position, a_texcoord0
$output v_color0, v_texcoord0, v_fogAmt

#include <bgfx_shader.sh>

uniform vec4 FogAndDistanceControl;
uniform vec4 ViewPositionAndTime;

void main() {
    vec3 worldPos = mul(u_model[0], vec4(a_position, 1.0)).xyz;
    float dist = length(worldPos - ViewPositionAndTime.xyz);
    float fogAmt = smoothstep(0.0, 1.0, clamp(dist / max(FogAndDistanceControl.z * 0.85, 1.0), 0.0, 1.0));

    v_color0    = a_color0;
    v_texcoord0 = a_texcoord0;
    v_fogAmt    = fogAmt;
    gl_Position = mul(u_viewProj, vec4(worldPos, 1.0));
}
