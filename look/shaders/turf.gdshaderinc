#include "res://look/shaders/light.gdshaderinc"
// A cricket ground: mown grass, a pitch of rolled clay, chalk. All of it from photographs, see look/make/world/turf.py.
uniform highp sampler2D ground_near : hint_default_black, filter_linear_mipmap, repeat_disable;
uniform mediump sampler2DArray turf : filter_linear_mipmap_anisotropic, repeat_enable;     // short grass, longer grass, dry grass, clay
uniform mediump sampler2DArray turf_n : filter_linear_mipmap_anisotropic, repeat_enable;   // slope, and how high it stands
uniform float dry = 0.0;            // 0 a watered school lawn, 1 the river in summer
uniform float stripes = 1.0;        // how clearly one sees the way of the mower
uniform float dew = 0.0;            // early in the morning
uniform vec4 pitch = vec4(1.55, -17.6, 3.6, 1.0);     // half its width, from, to, how bare it is
uniform float rope = 42.0;
uniform vec3 green = vec3(1.0);     // no two grounds are the same green
uniform float bare = 0.0;           // 1: a yard, trodden earth instead of grass

vec3 lawn(vec2 p, float body, vec3 v, float far) {
	vec4 f = texture(ground_far, (p + map_half) / (2.0 * map_half));
	f = mix(vec4(0.0, 0.0, 0.0, 0.784), f, step(max(abs(p.x), abs(p.y)), map_half - 0.2));
	vec2 un = (p - vec2(-4.0, -20.0)) / vec2(8.0, 28.0);
	if (un.x > 0.0 && un.x < 1.0 && un.y > 0.0 && un.y < 1.0) {
		vec4 n = texture(ground_near, un);
		vec2 e = min(un, 1.0 - un) * vec2(8.0, 28.0);
		float k = smoothstep(0.0, 1.0, min(e.x, e.y));
		f = mix(f, n, k);
	}
	// Broad patches: where water stands longer, where the sun burns, where clover grows.
	vec3 wide = texture(turf_n, vec3(p * 0.021 + 0.31, 2.0)).rgb;
	vec3 mid = texture(turf_n, vec3(p.yx * 0.083 + 0.17, 1.0)).rgb;
	float tone = clamp(0.5 + (wide.b - 0.5) * 1.3 + (mid.b - 0.5) * 0.5, 0.0, 1.0);
	// Two photographs of grass over each other, turned, so that no tile repeats.
	vec2 q1 = p * 0.62;
	vec2 q2 = mat2(vec2(0.79, 0.61), vec2(-0.61, 0.79)) * p * 0.37 + 0.43;
	vec3 r1 = texture(turf_n, vec3(q1, 0.0)).rgb;
	vec3 r2 = texture(turf_n, vec3(q2, 1.0)).rgb;
	float pick = smoothstep(0.30, 0.72, tone + (r2.b - r1.b) * 0.7);
	vec3 c1 = linear(texture(turf, vec3(q1, 0.0)).rgb);
	vec3 c2 = linear(texture(turf, vec3(q2, 1.0)).rgb);
	vec3 c = mix(c1, c2 * vec3(1.08, 1.12, 1.0), pick * 0.75);
	vec2 slope = mix(r1.rg, r2.rg, pick * 0.75) - 0.502;
	float high = mix(r1.b, r2.b, pick * 0.75);
	c *= green * (0.80 + 0.42 * tone);
	c = mix(c, c * vec3(1.45, 1.10, 0.75), smoothstep(0.55, 0.95, wide.b) * 0.45);
	// Dry grass comes through where people walk, and everywhere when it has not rained.
	vec2 q3 = p * 0.41 + 0.2;
	vec4 straw = texture(turf, vec3(q3, 2.0));
	vec3 r3 = texture(turf_n, vec3(q3, 2.0)).rgb;
	float thin = clamp(max(f.g * 1.5, dry * (0.55 + 0.9 * tone)) + (r3.b - 0.5) * 0.5 - 0.12, 0.0, 1.0);
	c = mix(c, linear(straw.rgb) * vec3(1.02, 1.0, 0.92), thin * 0.88);
	slope = mix(slope, r3.rg - 0.502, thin * 0.8);
	// The way of the mower: blades lie toward the eye or away from it, so one band is dark and the next one light.
	float out_ = smoothstep(rope + 0.8, rope - 0.4, length(p));
	float band = sin((p.x * 0.18 + p.y * 0.98) * 0.92);
	float lay = smoothstep(-0.16, 0.16, band) * 2.0 - 1.0;
	float cross_ = smoothstep(-0.16, 0.16, sin((p.x * 0.98 - p.y * 0.18) * 0.92)) * 2.0 - 1.0;
	vec2 look = normalize(v.xz + vec2(0.0001));
	float shine = lay * dot(look, vec2(0.18, 0.98)) + 0.55 * cross_ * dot(look, vec2(0.98, -0.18));
	c *= 1.0 + 0.23 * shine * stripes * out_ * (1.0 - thin) * smoothstep(0.75, 0.25, v.y);
	// Beyond the rope nobody mows as short.
	c = mix(c * vec3(0.92, 0.90, 0.82), c, out_ * 0.8 + 0.2);
	// The square and the pitch: rolled clay with a little dry grass in it, cracks, and dark places where feet land.
	float wave = (mid.b - 0.5) * 0.34 + (r2.b - 0.5) * 0.16;
	float square = smoothstep(pitch.x + 5.2, pitch.x + 3.4, abs(p.x) + wave * 2.0) * smoothstep(pitch.y - 1.8, pitch.y, p.y + wave) * smoothstep(pitch.z + 1.8, pitch.z, p.y + wave);
	c = mix(c, c * vec3(1.18, 1.05, 0.86), square * 0.5 * (1.0 - dry));
	float strip = smoothstep(pitch.x + 0.16, pitch.x - 0.20, abs(p.x) + wave * 0.7) * smoothstep(pitch.y - 0.5, pitch.y + 0.3, p.y + wave) * smoothstep(pitch.z + 0.5, pitch.z - 0.3, p.y + wave) * pitch.w;
	strip = max(strip, bare * 0.96);
	if (strip > 0.0) {
		vec2 q4 = p * 0.52;
		vec3 clay = linear(texture(turf, vec3(q4, 3.0)).rgb);
		vec3 r4 = texture(turf_n, vec3(q4, 3.0)).rgb;
		vec3 fine = texture(turf_n, vec3(p * 2.3, 2.0)).rgb;
		vec3 mean_ = vec3(0.330, 0.262, 0.175);
		clay = mix(mean_, clay, 0.55 + 0.35 * dry) * (0.86 + 0.32 * tone) * (0.93 + 0.20 * (fine.b - 0.5));
		// What is left of the grass, rolled flat and pale.
		float left = smoothstep(0.42, 0.78, fine.b * 0.6 + mid.b * 0.5 + 0.10 - f.g * 0.55) * (1.0 - 0.75 * dry) * (1.0 - bare);
		clay = mix(clay, linear(straw.rgb) * vec3(0.92, 1.06, 0.62), left * 0.55);
		clay *= 1.0 - 0.34 * smoothstep(0.10, 0.95, f.g + (fine.b - 0.5) * 0.35);
		c = mix(c, clay, strip * 0.97);
		slope = mix(slope, (r4.rg - 0.502) * 0.75 + (fine.rg - 0.502) * 0.35, strip);
		high = mix(high, 0.45 + 0.3 * r4.b, strip);
	}
	float chalk = smoothstep(0.24, 0.62, f.b * (0.55 + 0.85 * high));
	c = mix(c, vec3(0.78, 0.77, 0.73), clamp(chalk, 0.0, 1.0) * 0.90);
	c *= mix(1.0, 0.60, hour_air.z);
	float near = 1.0 - smoothstep(7.0, 38.0, far);
	vec2 s = slope * mix(0.8, 1.9, near);
	vec3 n = normalize(vec3(s.x, 1.0, -s.y));
	float sun = (1.0 - f.r) * (1.0 - body);
	float open_ = f.a * 1.275 * (1.0 - 0.18 * body);
	// Between the blades it is dark.
	float deep = mix(1.0, 0.60 + 0.80 * high, mix(0.35, 1.0, near) * (1.0 - 0.5 * strip));
	vec3 light = SUN_LIGHT * (max(dot(n, SUN), 0.0) * 0.92 + 0.05) * sun * mix(1.0, deep, 0.75) + (SKY_UP * 0.60 + SKY_SIDE * 0.34) * open_ * deep + lamp(vec3(p.x, 0.0, p.y), n, 0.0);
	vec3 o = c * light;
	// Blades let light through when one looks toward the sun, and shine when one looks along them.
	float blades = (1.0 - strip) * (1.0 - thin * 0.6);
	float edge = pow(1.0 - clamp(v.y, 0.0, 1.0), 4.0);
	o += c * SUN_LIGHT * sun * blades * pow(max(dot(-normalize(vec3(v.x, 0.12, v.z)), SUN), 0.0), 2.0) * 0.55;
	o += (SKY_SIDE * 0.035 + SUN_LIGHT * 0.010 * sun) * edge * blades * (0.5 + high);
	if (dew > 0.0) {
		// Every blade carries water: grey silver from far, and dark lines where somebody has walked.
		float drops = smoothstep(0.55, 0.85, texture(turf_n, vec3(p * 3.1, 1.0)).b);
		float path = smoothstep(0.10, 0.02, abs(p.x + 3.2 + 0.7 * sin(p.y * 0.21) + 0.12 * sin(p.y * 1.7))) + smoothstep(0.10, 0.02, abs(p.x - 4.6 + 0.9 * sin(p.y * 0.16 + 1.0)));
		vec3 wet = mix(o, SKY_SIDE * 0.24, 0.10 + 0.42 * edge);
		wet += SUN_LIGHT * sun * drops * near * 0.10;
		o = mix(o, wet, dew * blades * (1.0 - 0.8 * clamp(path, 0.0, 1.0)));
	}
	return o;
}
