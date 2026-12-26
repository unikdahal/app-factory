shader_type spatial;
render_mode unshaded, fog_disabled, shadows_disabled;
#include "res://look/shaders/light.gdshaderinc"
// Houses and things that stand still. Their surfaces are photographs. How much sun and sky each place gets was worked out
// with real rays: for walls in a picture of its own (UV2), for small and round things at their corners.
varying highp vec3 world;
varying vec3 facing;
varying vec4 baked;
varying flat int kind;
varying vec2 corner;
varying vec2 place;
uniform sampler2D leaves : filter_linear_mipmap_anisotropic, repeat_disable;
uniform sampler2D sunlight : filter_linear, repeat_disable;
//                           plaster brick wood  tin   cloth leaf dust  concr glass air   bark  flat  streak
const float SIZE[14] = {0.35, 0.50, 0.62, 0.90, 1.10, 1.0, 0.50, 0.45, 1.0, 1.0, 0.70, 1.0, 0.35, 0.55};
const int PICTURE[14] = {0, 1, 2, 14, 4, 0, 8, 7, 0, 0, 11, 4, 0, 3};

void vertex() {
	kind = int(CUSTOM0.a * 16.0 + 0.5);
	float s = kind == 5 ? 0.35 : kind == 12 || kind == 8 ? 0.0 : UV.x;
	corner = UV;
	place = UV2;
	float a = TIME * 1.9 + VERTEX.x * 0.7 + VERTEX.z * 0.5;
	VERTEX += vec3(sin(a) * 0.10, sin(a * 1.3) * 0.02, cos(a * 0.8) * 0.13) * s;
	world = (MODEL_MATRIX * vec4(VERTEX, 1.0)).xyz;
	facing = mat3(MODEL_MATRIX) * NORMAL;
	baked = vec4(CUSTOM0.rgb * 2.0, COLOR.a);
}

void fragment() {
	float far = length(VERTEX);
	vec3 c = linear(COLOR.rgb);
	vec3 n = normalize(facing);
	if (kind == 9) {
		ALBEDO = to_screen(mix(vec3(dot(c, vec3(0.33))) * hour_side * vec3(0.62, 0.74, 0.86), HAZE, smoothstep(22.0, -2.0, world.y) * 0.30 + 0.62));
	} else {
		vec4 light_here = baked;
		if (place.x > 0.0) {
			light_here = texture(sunlight, place);
			light_here.rgb *= light_here.rgb * 2.0;
		}
		light_here.rgb *= CLEAR;
		vec3 t = abs(n.y) > 0.95 ? vec3(1.0, 0.0, 0.0) : normalize(cross(vec3(0.0, 1.0, 0.0), n));
		vec3 b = cross(n, t);
		vec2 at = vec2(dot(world, t), dot(world, b));
		vec3 v = normalize(CAMERA_POSITION_WORLD - world);
		vec3 m = n;
		float gloss = 0.012;
		float deep = 1.0;
		vec3 through = vec3(0.0);
		if (kind == 5) {
			// Bunches of real leaves. The edge is cut later the farther away it is, so a tree does not get thin.
			vec4 l = texture(leaves, corner, -0.7);
			if (l.a < mix(0.46, 0.20, smoothstep(10.0, 60.0, far))) {
				discard;
			}
			vec3 leaf = linear(l.rgb);
			float grey = dot(leaf, vec3(0.30, 0.59, 0.11));
			c = c.r > c.g * 1.3 ? c * grey * 7.5 : mix(vec3(grey), leaf, 0.80) * c * 4.3;
			through = c * vec3(1.05, 1.25, 0.35);
		} else if (kind == 8) {
			deep = 1.0;
		} else {
			vec2 uv = at * SIZE[kind];
			if (kind == 4 && COLOR.a >= 0.0) {
				uv *= 1.7;
			}
			vec4 p = texture(photos, vec3(uv, float(PICTURE[kind])));
			vec3 r = texture(relief, vec3(uv, float(PICTURE[kind]))).rgb;
			if (kind == 10) {
				// Round things turn, so their picture is laid on from two sides and mixed, or it would smear to one tone.
				float side = smoothstep(0.35, 0.65, abs(n.x) / (abs(n.x) + abs(n.z) + 0.001));
				vec2 lean_in = world.y * vec2(0.13, 0.09);
				vec3 one = vec3(vec2(world.x + lean_in.x, world.y) * SIZE[10], 11.0);
				vec3 two = vec3(vec2(world.z + lean_in.y + 0.4, world.y) * SIZE[10], 11.0);
				p = mix(texture(photos, one), texture(photos, two), side);
				r = mix(texture(relief, one).rgb, texture(relief, two).rgb, side);
			}
			if (kind == 0 || kind == 12) {
				// A painted wall. Here and there the plaster has come off and the bricks look out, most near the ground.
				vec2 wide = at * 0.055 + dot(floor(n * 3.0), vec3(3.1, 7.7, 5.3)) * 0.37;
				float worn = texture(relief, vec3(wide, 10.0)).b + 0.35 * (texture(relief, vec3(wide * 3.7, 7.0)).b - 0.5);
				float gone = smoothstep(0.60, 0.70, worn + 0.16 * smoothstep(2.4, 0.2, world.y)) * step(abs(n.y), 0.5);
				if (gone > 0.0) {
					vec2 uv2 = at * 0.40 + 0.31;
					p = mix(p, texture(photos, vec3(uv2, 5.0)), gone);
					r = mix(r, texture(relief, vec3(uv2, 5.0)).rgb, gone);
				}
				c = painted(p, c);
				// Years of rain and dust: dark growth in broad patches, earth thrown up at the foot.
				vec3 grime = linear(texture(photos, vec3(at * 0.21 + 0.13, 10.0)).rgb) * 2.5;
				grime = mix(vec3(dot(grime, vec3(0.33))) * vec3(1.02, 1.0, 0.95), grime, 0.35);
				// Clean in one place, black with old rain in another: high up under the roof, and in patches.
				float old = smoothstep(0.42, 0.72, texture(relief, vec3(at * 0.047 + 0.61, 7.0)).b);
				c *= mix(vec3(1.0), min(grime, vec3(1.25)), 0.16 + 0.42 * old);
				float low = smoothstep(1.1, 0.0, world.y + (p.g - 0.6) * 0.8) * step(abs(n.y), 0.5);
				c = mix(c, vec3(0.30, 0.215, 0.14) * (0.5 + p.g * 0.7), low * 0.62);
				if (kind == 12) {
					vec3 run = texture(photos, vec3(corner, 13.0)).rgb;
					c *= 1.0 - 0.78 * clamp(run.g * 0.8 + run.r * 0.35, 0.0, 1.0);
				}
			} else if (kind == 1) {
				float tone = texture(relief, vec3(at * 0.06, 7.0)).b;
				c = linear(p.rgb) * (0.62 + 0.62 * tone);
				c *= mix(vec3(1.0), vec3(dot(texture(photos, vec3(at * 0.19, 10.0)).rgb, vec3(0.33))) * 1.55, 0.40);
			} else if (kind == 6) {
				c = c * (0.55 + 1.6 * dot(linear(p.rgb), vec3(0.8)));
			} else if (kind == 10) {
				c = linear(p.rgb) * vec3(1.02, 0.95, 0.88);
			} else if (kind == 11) {
				gloss = 0.03;
			} else {
				c = painted(p, c);
				if (kind == 7) {
					c *= mix(vec3(1.0), vec3(dot(texture(photos, vec3(at * 0.23 + 0.4, 10.0)).rgb, vec3(0.33))) * 1.55, 0.35);
				}
				gloss = kind == 3 || kind == 13 ? 0.10 : gloss;
			}
			if (kind != 11) {
				m = lean(n, t, b, r.rg, kind == 10 ? 1.7 : 1.35);
				deep = 0.72 + 0.56 * smoothstep(0.1, 0.7, r.b);
			}
		}
		// Wet walls are darker, and shine a little toward the sky.
		c *= 1.0 - 0.34 * hour_air.z;
		gloss += 0.05 * hour_air.z;
		float d = dot(m, SUN);
		vec3 light;
		if (kind == 5) {
			vec3 soft = light_here.rgb * 1.10 + SKY_UP * 0.10;
			light = SUN_LIGHT * light_here.a * (0.26 + 0.74 * clamp(d * 0.75 + 0.25, 0.0, 1.0)) * 0.95 + soft;
			// Leaves that stand before the sun glow.
			light += SUN_LIGHT * light_here.a * max(-dot(v, SUN), 0.0) * 0.4;
		} else {
			light = SUN_LIGHT * max(d, 0.0) * light_here.a + light_here.rgb * deep * (0.86 + 0.34 * dot(m, n) + 0.42 * (m.y - n.y));
		}
		light += lamp(world, m, 0.0) * 0.9 + street_lamps(world, m);
		vec3 o = c * light;
		if (kind == 5) {
			o += through * SUN_LIGHT * light_here.a * 0.10 * clamp(0.6 - d, 0.0, 1.0);
		}
		vec3 h = normalize(v + SUN);
		o += SUN_LIGHT * light_here.a * pow(max(dot(m, h), 0.0), 24.0) * gloss * step(0.0, d);
		if (kind == 8) {
			// Window glass: dark inside, and the sky in it.
			vec3 r = reflect(-v, normalize(n + vec3(0.02, 0.03, 0.0)));
			vec3 sky = mix(SKY_SIDE, SKY_UP, smoothstep(0.0, 0.6, r.y));
			float pane = smoothstep(0.35, 0.75, fract(dot(world, t) * 0.33 + world.y * 0.45 + dot(world, n) * 0.21));
			o = vec3(0.012, 0.013, 0.016) + light_here.rgb * 0.02 + sky * (0.030 + 0.045 * pane + 0.80 * pow(1.0 - max(dot(n, v), 0.0), 4.0)) * step(0.0, r.y + 0.2);
			// In the evening somebody turns the light on, not in every room.
			float room = fract(sin(floor(dot(world, t) / 2.1) * 12.9 + floor(world.y / 3.0) * 78.2 + floor(dot(world, n) / 3.0) * 37.7) * 43758.5);
			// Three kinds of bulbs, a curtain before some, and in one room the blue of a television.
			float which = fract(room * 57.3);
			vec3 bulb = which < 0.45 ? vec3(1.9, 1.02, 0.36) : which < 0.70 ? vec3(1.45, 1.10, 0.68) : which < 0.90 ? vec3(1.10, 0.42, 0.20) : vec3(0.30, 0.52, 1.10) * (0.65 + 0.35 * sin(TIME * 7.0 + room * 40.0) * sin(TIME * 2.3));
			bulb *= which > 0.25 && which < 0.6 ? 0.45 + 0.35 * step(0.5, fract(dot(world, t) * 6.0)) : 1.0;
			o += bulb * step(fract(room * 13.7 + floor(TIME / 41.0 + room * 5.0) * 0.31), 0.60) * smoothstep(0.15, 0.75, hour_air.y) * (0.45 + 0.55 * room) * (0.7 + 0.3 * smoothstep(1.0, 2.4, mod(world.y, 3.0)));
		}
		if (kind == 8 && COLOR.b > 0.8 && COLOR.r < 0.3) {
			// The one television of the street, an old one with a round glass: now from behind the bowler, now from the side, people that run.
			vec2 q = corner * 2.0 - 1.0;
			vec2 bent = q * (1.0 + 0.10 * dot(q, q));
			float cut = floor(TIME * 0.21);
			float u = TIME * 0.21 - cut;
			vec2 s = bent * vec2(1.25, 1.0);
			s.x += 0.010 * sin(s.y * 40.0 + TIME * 3.0) * step(0.985, fract(TIME * 0.13));
			vec3 grass = vec3(0.055, 0.19, 0.045);
			vec3 tv;
			float back = mod(cut, 2.0);
			if (back < 0.5) {
				float deep = 1.0 / max(0.62 - s.y, 0.08);
				tv = grass * (0.85 + 0.35 * step(0.5, fract(deep * 1.4)));
				tv = mix(tv, vec3(0.42, 0.34, 0.20), smoothstep(0.02, 0.0, abs(s.x) - 0.46 / deep * 0.62) * step(s.y, 0.42));
				vec2 a1 = (s - vec2(0.10 + 0.05 * sin(u * 9.0), -0.42 + 0.02 * abs(sin(u * 30.0)))) / vec2(0.085, 0.27);
				vec2 a2 = (s - vec2(-0.04, 0.22)) / vec2(0.035, 0.12);
				tv = mix(tv, vec3(0.70, 0.72, 0.78), smoothstep(1.1, 0.8, length(a1)));
				tv = mix(tv, vec3(0.20, 0.30, 0.62), smoothstep(1.2, 0.8, length(a2)));
			} else {
				float pan = u * 1.6;
				tv = grass * (0.85 + 0.35 * step(0.5, fract((s.x + pan) * 1.7 + s.y * 0.6)));
				for (int i = 0; i < 4; i++) {
					float f = float(i);
					vec2 a = (s - vec2(fract(f * 0.37 + 0.2 - pan * 0.3 + u * (0.1 + 0.1 * f)) * 2.6 - 1.3, -0.45 + 0.21 * f + 0.02 * abs(sin(u * 40.0 + f)))) / (vec2(0.05, 0.13) * (1.2 - 0.18 * f));
					tv = mix(tv, i == 1 ? vec3(0.70, 0.72, 0.78) : vec3(0.20, 0.30, 0.62), smoothstep(1.2, 0.8, length(a)));
				}
			}
			// Far away many people sit, and below stands the score.
			float crowd = smoothstep(0.50, 0.54, s.y);
			vec2 seat = floor(s * vec2(34.0, 26.0));
			vec3 many = 0.10 + 0.32 * fract(sin(dot(seat, vec2(12.9, 78.2)) + vec3(0.0, 1.3, 2.1) + floor(TIME * 3.0) * step(0.93, fract(dot(seat, vec2(0.37, 0.71))))) * 43758.5);
			tv = mix(tv, many, crowd);
			tv = mix(tv, vec3(0.03, 0.06, 0.20), step(s.y, -0.72) * step(abs(s.x), 0.95));
			tv = mix(tv, vec3(0.75, 0.75, 0.70), step(abs(s.y + 0.82), 0.035) * step(0.35, fract(s.x * 9.0)) * step(abs(s.x), 0.85) * step(0.3, fract(floor(s.x * 9.0) * 0.37)));
			tv = mix(vec3(dot(tv, vec3(0.33))), tv, 0.75) * vec3(0.92, 1.0, 1.12);
			tv *= 0.82 + 0.18 * sin(corner.y * 460.0);
			tv *= 1.0 + 0.10 * smoothstep(0.12, 0.0, abs(fract(corner.y + TIME * 0.17) - 0.5)) + 0.04 * sin(TIME * 47.0);
			vec2 rim = smoothstep(vec2(1.0), vec2(0.90), abs(bent));
			o = tv * 1.7 * rim.x * rim.y + vec3(0.010) + light_here.rgb * 0.035 * smoothstep(0.2, 1.6, q.x + q.y);
		}
		ALBEDO = to_screen(air(o, far));
	}
}
