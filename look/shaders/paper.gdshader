shader_type spatial;
render_mode unshaded, fog_disabled, shadows_disabled, cull_disabled, depth_draw_opaque;
#include "res://look/shaders/light.gdshaderinc"
// A sheet that one holds: printed in front, plain behind, a little bent, and light shines through it.
uniform sampler2D print : filter_linear_mipmap_anisotropic, repeat_disable;
uniform vec3 back = vec3(0.80, 0.70, 0.52);
uniform float bend = 0.10;           // how far it is bent, in metres for a metre
uniform float wave = 0.0;            // cloth moves
uniform float shine = 0.05;          // a photo shines
varying highp vec3 world;
varying vec3 facing;

void vertex() {
	float x = VERTEX.x;
	float y = VERTEX.y;
	VERTEX.z += -bend * x * x * 6.0 + wave * (sin(y * 19.0 + TIME * 1.7 + x * 6.0) * 0.012 + sin(x * 25.0 - TIME * 1.1) * 0.006) * smoothstep(0.18, -0.15, y);
	NORMAL = normalize(vec3(bend * 12.0 * x + wave * 0.18 * cos(y * 19.0 + TIME * 1.7), wave * 0.22 * cos(y * 19.0 + TIME * 1.7), 1.0));
	world = (MODEL_MATRIX * vec4(VERTEX, 1.0)).xyz;
	facing = normalize(mat3(MODEL_MATRIX) * NORMAL);
}

void fragment() {
	vec4 t = texture(print, UV);
	if (t.a < 0.5) {
		discard;
	}
	vec3 v = normalize(CAMERA_POSITION_WORLD - world);
	vec3 n = normalize(facing);
	bool front = dot(n, v) > 0.0;
	if (!front) {
		n = -n;
	}
	vec3 c = linear(front ? t.rgb : back);
	float d = dot(n, SUN);
	vec3 o = c * (SUN_LIGHT * (max(d, 0.0) * 0.55 + max(-d, 0.0) * 0.16) + around(n) * 1.1 + film(n, INV_VIEW_MATRIX, 0.4) + lamp(world, n, 0.3));
	vec3 h = normalize(v + SUN);
	o += SUN_LIGHT * pow(max(dot(n, h), 0.0), 40.0) * shine * 3.0;
	o += around(reflect(-v, n)) * shine * pow(1.0 - max(dot(n, v), 0.0), 3.0) * 2.0;
	ALBEDO = to_screen(o * 0.86);
}
