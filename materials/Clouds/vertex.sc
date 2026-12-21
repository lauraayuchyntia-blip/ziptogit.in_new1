$input a_color0, a_position
$output v_color0, v_worldPos

#include <bgfx_shader.sh>

uniform vec4 CloudColor;

void main() {
    vec4 worldPos = mul(u_model[0], vec4(a_position, 1.0));
    v_worldPos = worldPos.xyz;
    v_color0   = a_color0 * CloudColor;
    gl_Position = mul(u_viewProj, worldPos);
}
