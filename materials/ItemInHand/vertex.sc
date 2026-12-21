$input a_color0, a_normal, a_position, a_texcoord0
$output v_color0, v_texcoord0, v_normal, v_fog

#include <bgfx_shader.sh>

uniform vec4 FogColor;

void main() {
    vec3 n = mul(u_model[0], vec4(a_normal, 0.0)).xyz;
    v_color0    = a_color0;
    v_texcoord0 = a_texcoord0;
    v_normal    = n;
    v_fog       = vec4(FogColor.rgb, 0.0);
    gl_Position = mul(u_modelViewProj, vec4(a_position, 1.0));
}
