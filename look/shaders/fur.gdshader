shader_type spatial;
render_mode unshaded, fog_disabled, shadows_disabled;
#include "res://look/shaders/light.gdshaderinc"
// Short hair of an animal: it lies back and down, each hair takes a little light of its own, and at the edge it lets light through.
uniform vec3 tint = vec3(1.0);
// How far up the hairs get larger with the animal; how much ears and tail move, from which height and place on.
uniform float size = 1.0;
uniform float breath = 0.0;
varying vec3 facing;
varying highp vec3 world;
varying vec3 own;
varying vec3 own_n;

float grain(vec2 p) {
	vec2 i = floor(p);
	vec2 f = p - i;
	f = f * f * (3.0 - 2.0 * f);
	vec4 h = fract(sin(vec4(dot(i, vec2(12.99, 78.23)), dot(i + vec2(1.0, 0.0), vec2(12.99, 78.23)), dot(i + vec2(0.0, 1.0), vec2(12.99, 78.23)), dot(i + 1.0, vec2(12.99, 78.23)))) * 437.585);
	return mix(mix(h.x, h.y, f.x), mix(h.z, h.w, f.x), f.y);
}

// Hairs, and tufts of hairs. What gets finer than the screen goes over into an even tone.
float hairs(vec2 at) {
	at.x += 0.0035 * sin(at.y * 23.0 + at.x * 31.0) + 0.0012 * sin(at.y * 97.0 + at.x * 53.0);
	vec2 w = fwidth(at);
	float fine = grain(at * vec2(480.0, 62.0));
	float tuft = grain(at * vec2(120.0, 34.0) + 7.0);
	return mix(fine, 0.5, smoothstep(0.3, 1.0, w.x * 480.0)) * 0.68 + mix(tuft, 0.5, smoothstep(0.3, 1.0, w.x * 120.0)) * 0.32;
}

void vertex() {
	own = VERTEX / size;
	// It breathes: the sides go out and in.
	VERTEX += NORMAL * breath * (0.5 + 0.5 * sin(TIME * 2.1)) * exp(-VERTEX.z * VERTEX.z * 9.0 / (size * size));
	own_n = NORMAL;
	world = (MODEL_MATRIX * vec4(VERTEX, 1.0)).xyz;
	facing = normalize(mat3(MODEL_MATRIX) * NORMAL);
}

void fragment() {
	vec3 w = pow(abs(normalize(own_n)), vec3(3.0));
	w /= w.x + w.y + w.z;
	vec2 a = vec2(own.y * 0.87 - own.z * 0.50, own.z * 0.87 + own.y * 0.50);
	float t = hairs(a) * w.x + hairs(own.xz) * w.y + hairs(own.xy) * w.z;
	vec3 n = normalize(normalize(facing) + vec3(t - 0.5, (t - 0.5) * 0.6, 0.5 - t) * 0.55);
	vec3 v = normalize(CAMERA_POSITION_WORLD - world);
	vec3 c = linear(COLOR.rgb) * tint * 0.86 * (0.50 + 1.0 * t);
	float sun = open_sky(world);
	float d = dot(n, SUN);
	float edge = pow(1.0 - max(dot(normalize(facing), v), 0.0), 3.0);
	vec3 o = c * (SUN_LIGHT * clamp(d * 0.85 + 0.15, 0.0, 1.0) * sun + around(n) + lamp(world, n, 0.1) + film(n, INV_VIEW_MATRIX, 0.25));
	o += (c * 0.6 + 0.02) * edge * (SKY_SIDE * 0.8 + SUN_LIGHT * sun * 0.35);
	ALBEDO = to_screen(air(o, length(VERTEX)));
}
