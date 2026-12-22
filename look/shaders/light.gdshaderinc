// One light for everything: a lit and a shade colour with a hard edge, and warm air far away.
// All colours are worked out as painted (sRGB).
const vec3 SUN = vec3(-0.7747, 0.4067, -0.4842);
const vec3 LIT = vec3(1.06, 0.985, 0.88);
const vec3 SHADE = vec3(0.60, 0.47, 0.66);
const vec3 LIFT = vec3(0.030, 0.012, 0.070);
const vec3 HAZE = vec3(0.965, 0.690, 0.470);

uniform sampler2D ground_far : hint_default_black, filter_linear, repeat_disable;

// The engine changes painted colours for the screen by itself.
vec3 to_screen(vec3 c) {
	return clamp(c, 0.0, 1.0);
}

vec3 paint(vec3 c, float lit) {
	return mix(c * SHADE + LIFT, c * LIT, lit);
}

vec3 air(vec3 c, float distance_m) {
	return mix(c, HAZE, 1.0 - exp(-max(distance_m - 14.0, 0.0) * 0.0075));
}

// Is this place in the shade of a house? Follow the sunlight down to the ground and look there.
float open_sky(vec3 world) {
	vec2 q = world.xz - SUN.xz * (world.y / SUN.y);
	return 1.0 - smoothstep(0.42, 0.58, texture(ground_far, (q + 48.0) / 96.0).r);
}
