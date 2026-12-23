shader_type spatial;
render_mode unshaded, fog_disabled, shadows_disabled;
#include "res://look/shaders/light.gdshaderinc"
// Things that move: bat, ball, stumps. COLOR.a says how much they shine.
uniform vec3 colour = vec3(1.0);
uniform float layer = 2.0;
uniform vec2 grain_size = vec2(3.0, 0.8);
uniform float gloss = 0.10;
varying vec3 facing;
varying highp vec3 world;
varying vec3 own;
varying vec3 own_n;

void vertex() {
	own = VERTEX;
	own_n = NORMAL;
	world = (MODEL_MATRIX * vec4(VERTEX, 1.0)).xyz;
	facing = normalize(mat3(MODEL_MATRIX) * NORMAL);
}

void fragment() {
	vec3 n = normalize(facing);
	vec3 v = normalize(CAMERA_POSITION_WORLD - world);
	vec2 uv = vec2(abs(own_n.z) > 0.6 ? own.x : own.z, own.y) * grain_size;
	vec4 s = texture(surfaces, vec3(uv, layer));
	vec3 c = linear(colour * COLOR.rgb) * (0.45 + 1.1 * s.b);
	float sun = open_sky(world);
	float d = dot(n, SUN);
	vec3 o = c * (SUN_LIGHT * max(d, 0.0) * sun + around(n) + lamp(world, n, 0.1) + film(n, INV_VIEW_MATRIX, 0.25));
	vec3 h = normalize(v + SUN);
	o += SUN_LIGHT * sun * pow(max(dot(n, h), 0.0), 30.0) * gloss * step(0.0, d);
	o += SKY_SIDE * pow(1.0 - max(dot(n, v), 0.0), 4.0) * gloss * 1.6;
	ALBEDO = to_screen(air(o, length(VERTEX)));
}
