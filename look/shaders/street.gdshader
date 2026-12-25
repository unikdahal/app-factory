shader_type spatial;
render_mode unshaded, fog_disabled, shadows_disabled;
#include "res://look/shaders/light.gdshaderinc"
// Houses and things that stand still. How much sun and sky each place gets was worked out with real rays.
varying highp vec3 world;
varying vec3 facing;
varying vec4 baked;
varying flat int kind;
varying vec2 corner;
uniform sampler2D leaves : filter_linear_mipmap_anisotropic, repeat_disable;
const vec2 SIZE[10] = {vec2(0.31), vec2(0.694, 0.781), vec2(1.3, 0.55), vec2(0.9), vec2(0.8), vec2(0.95), vec2(0.6), vec2(0.42), vec2(1.0), vec2(1.0)};

void vertex() {
	kind = int(CUSTOM0.a * 16.0 + 0.5);
	float s = kind == 5 ? 0.35 : UV.x;
	corner = UV;
	float a = TIME * 1.9 + VERTEX.x * 0.7 + VERTEX.z * 0.5;
	VERTEX += vec3(sin(a) * 0.10, sin(a * 1.3) * 0.02, cos(a * 0.8) * 0.13) * s;
	world = (MODEL_MATRIX * vec4(VERTEX, 1.0)).xyz;
	facing = mat3(MODEL_MATRIX) * NORMAL;
	baked = vec4(CUSTOM0.rgb * 2.0 * CLEAR, COLOR.a);
}

void fragment() {
	float far = length(VERTEX);
	vec3 c = linear(COLOR.rgb);
	vec3 n = normalize(facing);
	if (kind == 9) {
		ALBEDO = to_screen(mix(vec3(dot(c, vec3(0.33))) * hour_side * vec3(1.35, 1.65, 2.0), HAZE, smoothstep(14.0, -4.0, world.y) * 0.65));
	} else {
		vec3 t = abs(n.y) > 0.95 ? vec3(1.0, 0.0, 0.0) : normalize(cross(vec3(0.0, 1.0, 0.0), n));
		vec3 b = cross(n, t);
		vec2 uv = vec2(dot(world, t), dot(world, b)) * SIZE[kind];
		vec4 s = texture(surfaces, vec3(uv, float(kind == 8 ? 0 : kind)));
		vec3 v = normalize(CAMERA_POSITION_WORLD - world);
		vec3 m = lean(n, t, b, s.rg, kind == 1 ? 1.5 : 1.1);
		float gloss = 0.02;
		if (kind == 5) {
			// A bunch of real leaves on each card. Green says how far it is to the edge, so the edge is sharp at any size.
			vec4 l = texture(leaves, corner, -0.6);
			if (l.g < 0.5) {
				discard;
			}
			float side = l.b * 2.0 - 1.0;
			m = normalize(n + t * side * 0.7 + b * (l.r - 0.5) * 0.5);
			c *= 0.18 + 1.15 * l.r;
		} else if (kind == 1) {
			c = mix(c * (0.10 + 1.9 * s.b), vec3(0.42, 0.33, 0.26) * (0.4 + s.b), smoothstep(0.84, 0.89, s.a));
		} else if (kind == 3) {
			c = mix(c, vec3(0.30, 0.12, 0.05), smoothstep(0.52, 0.72, s.a)) * (0.2 + 1.6 * s.b);
			gloss = 0.16;
		} else {
			c *= 0.10 + 1.80 * s.b;
		}
		float d = dot(m, SUN);
		vec3 light;
		if (kind == 5) {
			light = SUN_LIGHT * baked.a * (0.30 + 0.70 * abs(d)) * 0.80 + baked.rgb * 1.15;
		} else {
			light = SUN_LIGHT * max(d, 0.0) * baked.a + baked.rgb * (0.80 + 0.40 * dot(m, n) + 0.30 * (m.y - n.y));
		}
		light += lamp(world, m, 0.0) * 0.9;
		vec3 o = c * light;
		vec3 h = normalize(v + SUN);
		o += SUN_LIGHT * baked.a * pow(max(dot(m, h), 0.0), 18.0) * gloss;
		if (kind == 8) {
			// Window glass: dark inside, and the sky in it.
			vec3 r = reflect(-v, normalize(n + vec3(0.02, 0.03, 0.0)));
			vec3 sky = mix(SKY_SIDE, SKY_UP, smoothstep(0.0, 0.6, r.y));
			float pane = smoothstep(0.35, 0.75, fract(dot(world, t) * 0.33 + world.y * 0.45 + dot(world, n) * 0.21));
			o = vec3(0.020, 0.022, 0.034) + sky * (0.022 + 0.055 * pane + 0.75 * pow(1.0 - max(dot(n, v), 0.0), 4.0)) * step(0.0, r.y + 0.2);
			// In the evening somebody turns the light on, not in every room.
			float room = fract(sin(floor(dot(world, t) / 2.1) * 12.9 + floor(world.y / 3.0) * 78.2 + floor(dot(world, n) / 3.0) * 37.7) * 43758.5);
			o += vec3(1.9, 1.02, 0.36) * step(fract(room * 13.7 + floor(TIME / 41.0 + room * 5.0) * 0.31), 0.60) * smoothstep(0.15, 0.75, hour_air.y) * (0.45 + 0.55 * room) * (0.7 + 0.3 * smoothstep(1.0, 2.4, mod(world.y, 3.0)));
		}
		ALBEDO = to_screen(air(o, far));
	}
}
