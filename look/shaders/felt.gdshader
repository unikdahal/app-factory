shader_type spatial;
render_mode unshaded, fog_disabled, shadows_disabled;
#include "res://look/shaders/light.gdshaderinc"

uniform float tape = 0.0;
uniform float in_hand = 0.0;
varying vec3 own;
varying vec3 facing;
varying highp vec3 world;

void vertex() {
	own = NORMAL;
	facing = mat3(MODEL_MATRIX) * NORMAL;
	world = (MODEL_MATRIX * vec4(VERTEX, 1.0)).xyz;
}

void fragment() {
	vec3 n = normalize(facing);
	vec3 p = normalize(own);
	vec3 v = normalize(CAMERA_POSITION_WORLD - world);
	// Curved join between two felt panels, filtered as it recedes.
	vec3 q = vec3(p.x, 0.866*p.y + 0.5*p.z, 0.866*p.z - 0.5*p.y);
	float curve = q.z - 1.42 * (q.x*q.x - q.y*q.y);
	float dist = abs(curve) / length(vec3(-2.84*q.x, 2.84*q.y, 1.0));
	float px = max(0.005, length(fwidth(p)));
	float seam = 1.0 - smoothstep(0.022 - px, 0.038 + px, dist);
	float edge = 1.0 - smoothstep(0.045 - px, 0.067 + px, dist);
	float detail = 1.0 - smoothstep(0.03, 0.22, px);
	vec3 felt = vec3(0.48, 0.72, 0.016);
	float nap = texture(photos, vec3((p.xy + p.yz * 0.42) * 1.9, 4.0)).r;
	felt *= 1.0 + detail * ((nap - 0.5) * 0.85 - edge * 0.55);
	vec3 c = mix(felt, vec3(0.71, 0.73, 0.53), seam * detail);
	// Narrow overlaps on the white taped ball. Filter them at distance.
	float band = abs(fract(p.y * 3.5 + p.x * 0.32) - 0.5);
	c = mix(c, vec3(0.91, 0.89, 0.82) * (1.0 - 0.24 * detail * smoothstep(0.44, 0.49, band)), tape);
	float d = dot(n, SUN);
	// Contact areas in the same hand-local frame as Rig.CUP.
	float contact = max(dot(p, vec3(0.618, 0.301, -0.726)), dot(p, vec3(-0.04, 0.144, 0.989)));
	contact = max(contact, dot(p, vec3(-0.823, 0.038, 0.567)));
	contact = max(contact, dot(p, vec3(-0.779, -0.604, 0.17)));
	contact = max(contact, dot(p, vec3(-0.441, -0.206, -0.873)));
	contact = max(contact, dot(p, vec3(-0.596, 0.801, -0.07)));
	c *= 1.0 - 0.74 * in_hand * smoothstep(0.85, 1.0, contact);
	vec3 lit = c * (SUN_LIGHT * max(d, 0.0) * open_sky(world) * 0.57 + around(n) * 0.59 + vec3(0.07));
	lit += vec3(0.35, 0.39, 0.10) * pow(1.0 - max(dot(n, v), 0.0), 3.0);
	lit = mix(lit, mix(vec3(0.76, 1.0, 0.025), vec3(1.0, 0.97, 0.87), tape), 0.58 * smoothstep(0.18, 0.65, px));
	ALBEDO = to_screen(air(lit, length(VERTEX)));
}
