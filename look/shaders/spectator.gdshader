shader_type spatial;
render_mode unshaded, fog_disabled, shadows_disabled, cull_disabled;
#include "res://look/shaders/light.gdshaderinc"
// Behind the rope the whole face spans only a few pixels. Light the posed
// vertices, keeping the actual team's colours, strands and baked occlusion.
uniform sampler2D colours : filter_linear_mipmap, repeat_disable;
uniform vec3 hair = vec3(-1.0);
varying vec3 sun;
varying vec3 shade;
varying float distance_m;

void vertex() {
	vec3 p = (MODEL_MATRIX * vec4(VERTEX, 1.0)).xyz;
	vec3 n = normalize(mat3(MODEL_MATRIX) * NORMAL);
	sun = SUN_LIGHT * open_sky(p) * max(0.0, dot(n, SUN) * 0.92 + 0.08);
	shade = around(n) * 1.45;
	distance_m = length(p - CAMERA_POSITION_WORLD);
}

void fragment() {
	vec4 t = texture(colours, UV);
	vec3 c = linear(t.rgb);
	if (hair.x >= 0.0) {
		if (t.a < 0.38) {
			discard;
		}
		c = hair * (0.4 + t.r * 1.25);
	}
	vec3 lit = c * (sun + shade) * (0.4 + 0.6 * t.a);
	ALBEDO = to_screen(air(lit, distance_m));
}
