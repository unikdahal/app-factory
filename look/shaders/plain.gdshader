shader_type spatial;
render_mode unshaded, fog_disabled, shadows_disabled;
#include "res://look/shaders/light.gdshaderinc"
uniform vec3 colour = vec3(1.0);
varying vec3 facing;
varying vec3 world;

void vertex() {
	world = (MODEL_MATRIX * vec4(VERTEX, 1.0)).xyz;
	facing = normalize(mat3(MODEL_MATRIX) * NORMAL);
}

void fragment() {
	float d = dot(normalize(facing), SUN);
	float w = max(fwidth(d), 0.01);
	ALBEDO = to_screen(air(paint(colour * COLOR.rgb, smoothstep(0.05 - w, 0.05 + w, d) * open_sky(world)), length(VERTEX)));
}
