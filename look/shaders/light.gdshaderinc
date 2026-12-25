// The sun always stands at the same place, so shade can be worked out once. Its colour and strength, the sky,
// the air and the lamps change with the hour (see look/hours.gd). All sums are done in linear light.
const vec3 SUN = vec3(-0.7747, 0.4067, -0.4842);
global uniform vec3 hour_sun;
global uniform vec3 hour_up;
global uniform vec3 hour_side;
global uniform vec3 hour_back;
global uniform vec3 hour_haze;
global uniform vec3 hour_clear;
global uniform vec4 hour_air;      // x how thick the air is, y night, z wet ground, w exposure
global uniform vec3 lamp_at;
global uniform vec3 lamp_light;
global uniform vec3 film_light;    // a soft light next to the eye, for people in scenes
#define SUN_LIGHT hour_sun
#define SKY_UP hour_up
#define SKY_SIDE hour_side
#define GROUND_BACK hour_back
#define HAZE hour_haze
#define CLEAR hour_clear

uniform highp sampler2D ground_far : hint_default_black, filter_linear, repeat_disable;
uniform mediump sampler2DArray surfaces : filter_linear_mipmap, repeat_enable;

vec3 linear(vec3 c) {
	return c * (c * (c * 0.305306011 + 0.682171111) + 0.012522878);
}

// From light to the colours of a screen: soft shoulder, deep but open shadows.
vec3 to_screen(vec3 c) {
	c = max(c, 0.0) * 0.70 * hour_air.w;
	c = (c * (2.51 * c + 0.03)) / (c * (2.43 * c + 0.59) + 0.14);
	c = pow(clamp(c, 0.0, 1.0), vec3(0.4545));
	// The last hand of a film: a little more depth, fuller colours, shadows toward blue, light toward gold.
	float l = dot(c, vec3(0.299, 0.587, 0.114));
	c = mix(vec3(l), c, 1.12);
	c = mix(c, c * c * (3.0 - 2.0 * c), 0.24);
	return c + mix(vec3(-0.010, 0.000, 0.018), vec3(0.014, 0.004, -0.014), l) * (1.0 - hour_air.z);
}

vec3 air(vec3 c, float distance_m) {
	// In the rain the air is thick, but only behind the field.
	return mix(c, HAZE, 1.0 - exp(-max(distance_m - mix(16.0, 30.0, hour_air.z), 0.0) * 0.0036 * hour_air.x));
}

// Soft light for people and things that move.
vec3 around(vec3 n) {
	// The bright walls and the sunny sand throw light back at the side that looks away from the sun.
	vec3 side = SKY_SIDE * (0.86 + 0.40 * dot(n, vec3(-0.848, 0.0, -0.530))) + GROUND_BACK * 0.16;
	return mix(mix(GROUND_BACK * 1.25, side, smoothstep(-0.9, 0.25, n.y)), SKY_UP * 1.15, smoothstep(0.0, 1.1, n.y)) * 0.74;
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

// The light of the film crew: from the side of the eye, a little above.
vec3 film(vec3 n, mat4 inv_view, float wrap) {
	vec3 from = normalize(inv_view[2].xyz * 0.62 + inv_view[0].xyz * 0.66 + vec3(0.0, 0.42, 0.0));
	return film_light * max((dot(n, from) + wrap) / (1.0 + wrap), 0.0);
}

// Two lamps on the poles and the one of the tea shop. When it is dark each makes its own circle on the ground.
vec3 street_lamps(vec3 world, vec3 n) {
	float on = smoothstep(0.45, 0.95, hour_air.y);
	vec3 sum = vec3(0.0);
	if (on > 0.0) {
		for (int i = 0; i < 3; i++) {
			vec4 l = vec4[3](vec4(-5.05, 5.6, -32.8, 1.0), vec4(14.1, 5.6, -30.1, 1.0), vec4(-8.6, 2.3, -35.9, 0.30))[i];
			vec3 d = l.xyz - world;
			float q = dot(d, d);
			sum += vec3(15.0, 8.4, 3.2) * l.w * max(dot(n, d) / sqrt(q + 0.01), 0.0) / (0.8 + q) * exp(-q * 0.012);
		}
	}
	return sum * on;
}

// One warm lamp near the people. Light falls off, and wraps a little around soft things.
vec3 lamp(vec3 world, vec3 n, float wrap) {
	vec3 d = lamp_at - world;
	float q = dot(d, d);
	return lamp_light * max((dot(n, d) / sqrt(q + 0.01) + wrap) / (1.0 + wrap), 0.0) / (0.6 + q);
}
