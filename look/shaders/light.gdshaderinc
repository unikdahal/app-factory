// One evening for everything. The sun is low and warm, the sky gives soft light from all sides,
// the ground throws some of it back. All sums are done in linear light, and shown like a film would.
const vec3 SUN = vec3(-0.7747, 0.4067, -0.4842);
const vec3 SUN_LIGHT = vec3(3.15, 2.52, 1.78);
const vec3 SKY_UP = vec3(0.50, 0.64, 0.96);
const vec3 SKY_SIDE = vec3(0.80, 0.78, 0.80);
const vec3 GROUND_BACK = vec3(0.62, 0.47, 0.32);
const vec3 HAZE = vec3(0.72, 0.70, 0.70);

// The light from all sides was worked out for an orange evening. This makes it the light of a clear afternoon.
const vec3 CLEAR = vec3(0.90, 1.16, 1.60);

uniform highp sampler2D ground_far : hint_default_black, filter_linear, repeat_disable;
uniform mediump sampler2DArray surfaces : filter_linear_mipmap, repeat_enable;

vec3 linear(vec3 c) {
	return c * (c * (c * 0.305306011 + 0.682171111) + 0.012522878);
}

// From light to the colours of a screen: soft shoulder, deep but open shadows.
vec3 to_screen(vec3 c) {
	c = max(c, 0.0) * 0.70;
	c = (c * (2.51 * c + 0.03)) / (c * (2.43 * c + 0.59) + 0.14);
	return pow(clamp(c, 0.0, 1.0), vec3(0.4545));
}

vec3 air(vec3 c, float distance_m) {
	return mix(c, HAZE, 1.0 - exp(-max(distance_m - 16.0, 0.0) * 0.0036));
}

// Soft light for people and things that move.
vec3 around(vec3 n) {
	vec3 side = SKY_SIDE * (0.72 + 0.55 * dot(n, vec3(-0.848, 0.0, -0.530)));
	return mix(mix(GROUND_BACK, side, smoothstep(-0.9, 0.15, n.y)), SKY_UP * 1.15, smoothstep(0.0, 1.1, n.y)) * 0.70;
}

// Is this place in the shade of a house? Follow the sunlight down to the ground and look there.
float open_sky(vec3 world) {
	vec2 q = world.xz - SUN.xz * (world.y / SUN.y);
	return 1.0 - smoothstep(0.25, 0.75, texture(ground_far, (q + 48.0) / 96.0).r);
}

// Leans the surface by what the texture says. t runs along the wall, b up the wall.
vec3 lean(vec3 n, vec3 t, vec3 b, vec2 slope, float strength) {
	vec2 s = (slope - 0.502) * 2.0 * strength;
	return normalize(n + t * s.x + b * s.y);
}
