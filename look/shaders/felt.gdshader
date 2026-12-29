shader_type spatial;
render_mode unshaded, fog_disabled, shadows_disabled;
#include "res://look/shaders/light.gdshaderinc"

uniform float tape = 0.0;
uniform float in_hand = 0.0;
uniform float leather = 0.0;          // the red ball of the school: polished, with six rows of stitches round the middle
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
	float gloss = 0.0;
	if (leather > 0.5) {
		float round_ = atan(p.z, p.x);
		float worn = texture(photos, vec3((p.xy + p.yz * 0.42) * 1.3, 4.0)).r;
		vec3 red = mix(vec3(0.36, 0.018, 0.014), vec3(0.22, 0.012, 0.012), worn);
		red *= 0.86 + 0.28 * smoothstep(0.35, 0.65, worn);
		// The other half of the cover is sewn the other way round, a fine line across.
		red *= 1.0 - 0.45 * detail * smoothstep(0.030, 0.006, abs(p.x)) * step(0.0, p.y);
		float rows = abs(p.y) / 0.155;
		float band_ = smoothstep(1.0 + px * 4.0, 1.0 - px * 4.0, rows);
		float row = smoothstep(0.32, 0.12, abs(fract(rows * 2.98) - 0.5));
		float stitch = smoothstep(0.42, 0.22, abs(fract(round_ * 12.7 + floor(rows * 2.98) * 0.5 + step(0.0, p.y) * 0.25) - 0.5));
		vec3 thread = mix(red * 0.55, vec3(0.78, 0.74, 0.62), mix(0.55, row * stitch, detail));
		c = mix(red, thread, band_);
		gloss = (1.0 - band_) * (0.55 + 0.45 * worn);
	}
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
	if (leather > 0.5) {
		vec3 h = normalize(v + SUN);
		lit = c * (SUN_LIGHT * max(d, 0.0) * open_sky(world) * 0.95 + around(n) * 0.9 + vec3(0.05)) + lamp(world, n, 0.2) * c;
		lit += SUN_LIGHT * open_sky(world) * pow(max(dot(n, h), 0.0), 60.0) * 0.55 * gloss + SKY_UP * pow(1.0 - max(dot(n, v), 0.0), 4.0) * 0.22 * gloss;
		// Small and far away it stays a red spark that one can follow.
		lit = mix(lit, vec3(1.35, 0.10, 0.06), 0.62 * smoothstep(0.18, 0.65, px));
	} else {
		lit = mix(lit, mix(vec3(0.76, 1.0, 0.025), vec3(1.0, 0.97, 0.87), tape), 0.58 * smoothstep(0.18, 0.65, px));
	}
	ALBEDO = to_screen(air(lit, length(VERTEX)));
}
