#include "res://look/shaders/light.gdshaderinc"
uniform highp sampler2D ground_near : hint_default_black, filter_linear_mipmap, repeat_disable;

// The ground: trodden earth, small stones, chalk. `body` is the shadow of a person.
vec3 dust(vec2 p, float body, vec3 v, float far) {
	vec4 f = texture(ground_far, (p + 48.0) / 96.0);
	vec2 un = (p - vec2(-4.0, -20.0)) / vec2(8.0, 28.0);
	if (un.x > 0.0 && un.x < 1.0 && un.y > 0.0 && un.y < 1.0) {
		vec4 n = texture(ground_near, un);
		vec2 e = min(un, 1.0 - un) * vec2(8.0, 28.0);
		float k = smoothstep(0.0, 1.4, min(e.x, e.y));
		f = vec4(mix(f.r, n.r, k), mix(f.g, n.g, k), max(n.b * k, f.b * (1.0 - k)), mix(f.a, n.a, k));
	}
	// Four photographs of trodden earth, laid over each other so that no pattern can be seen: which one lies on top changes from place to place.
	vec2 q1 = p * 0.46;
	vec2 q2 = mat2(vec2(0.80, 0.60), vec2(-0.60, 0.80)) * p * 0.31 + 0.37;
	vec3 r1 = texture(relief, vec3(q1, 6.0)).rgb;
	vec3 r2 = texture(relief, vec3(q2, 8.0)).rgb;
	vec3 wide = texture(relief, vec3(p * 0.043 + 0.2, 7.0)).rgb;
	vec3 mid = texture(relief, vec3(p.yx * 0.137, 10.0)).rgb;
	float tone = f.g + (wide.b - 0.5) * 0.55 + (mid.b - 0.5) * 0.28;
	float pick = smoothstep(0.34, 0.66, tone + (r1.b - r2.b) * 0.55);
	vec3 c1 = linear(texture(photos, vec3(q1, 6.0)).rgb);
	vec3 c2 = linear(texture(photos, vec3(q2, 8.0)).rgb) * vec3(1.30, 1.16, 1.02);
	vec3 c = mix(c2, c1, pick);
	vec2 slope = mix(r2.rg, r1.rg, pick) - 0.502;
	// Broad light and dark, as wind, water and feet leave them.
	c *= 0.80 + 0.42 * smoothstep(0.15, 0.85, tone);
	// Where nobody walks grass stands and small stones lie.
	float out_ = smoothstep(27.0, 33.5, length(p) + (mid.b - 0.5) * 7.0);
	if (out_ > 0.0) {
		vec4 g = texture(photos, vec3(p * 0.40, 12.0));
		c = mix(c, linear(g.rgb) * vec3(1.05, 0.98, 0.90), out_ * 0.85);
		slope = mix(slope, texture(relief, vec3(p * 0.40, 12.0)).rg - 0.502, out_ * 0.85);
	}
	// The pitch: rolled by a hundred evenings of feet, finer and paler than the street, worn where people bat and where the ball lands.
	float wave = (mid.b - 0.5) * 0.45 + (r1.b - 0.5) * 0.18;
	float strip = smoothstep(1.52, 1.18, abs(p.x) + wave) * smoothstep(-17.4, -16.6, p.y + wave) * smoothstep(2.5, 1.7, p.y + wave);
	if (strip > 0.0) {
		vec3 fine = linear(texture(photos, vec3(p * 0.70, 9.0)).rgb) * vec3(1.42, 1.26, 1.10);
		vec3 r3 = texture(relief, vec3(p * 0.70, 9.0)).rgb;
		float worn = 0.0;
		for (int i = 0; i < 3; i++) {
			vec4 w = vec4[3](vec4(-0.45, -0.1, 0.8, 0.85), vec4(0.45, -14.4, 0.7, 1.1), vec4(0.0, -5.0, 0.9, 2.0))[i];
			vec2 q = (p - w.xy) / w.zw;
			worn = max(worn, 1.0 - dot(q, q));
		}
		fine *= 1.0 - 0.24 * smoothstep(0.0, 0.8, worn + (mid.b - 0.5) * 0.9);
		fine *= 0.84 + 0.30 * f.g;
		c = mix(c, fine, strip * 0.72);
		slope = mix(slope, r3.rg - 0.502, strip * 0.55);
	}
	// Real earth takes in more light than one thinks: people, ball and chalk stand out from it.
	c = mix(vec3(dot(c, vec3(0.30, 0.59, 0.11))), c, 0.88) * 0.80;
	float chalk = smoothstep(0.30, 0.66, f.b * (0.35 + 1.25 * mix(r2.b, r1.b, pick))) * (0.78 + 0.4 * (r1.b - 0.5));
	c = mix(c, vec3(0.74, 0.72, 0.67), clamp(chalk, 0.0, 1.0) * 0.82);
	// After rain: dark earth, and the sky lies in the low places.
	float pool = hour_air.z * smoothstep(0.44, 0.27, tone + (r1.b - 0.5) * 0.10);
	c *= mix(1.0, 0.60, hour_air.z) * (1.0 - 0.45 * smoothstep(0.0, 0.5, pool));
	float near = 1.0 - smoothstep(9.0, 42.0, far);
	vec2 s = slope * mix(1.1, 2.3, near);
	vec3 n = normalize(vec3(s.x, 1.0, -s.y));
	float sun = (1.0 - f.r) * (1.0 - body);
	float open_ = f.a * 1.275 * (1.0 - 0.16 * body);
	vec3 light = SUN_LIGHT * max(dot(n, SUN), 0.0) * sun + (SKY_UP * 0.62 + SKY_SIDE * 0.34) * open_ + lamp(vec3(p.x, 0.0, p.y), n, 0.0) + street_lamps(vec3(p.x, 0.0, p.y), n);
	// Dust shines a little against the low sun.
	vec3 h = normalize(v + SUN);
	vec3 o = c * light + SUN_LIGHT * sun * pow(max(dot(n, h), 0.0), 9.0) * 0.012;
	float edge = pow(1.0 - clamp(v.y, 0.0, 1.0), 3.0);
	if (hour_air.z < 0.01) {
		return o;
	}
	// A pool is a dark mirror: the earth under it, the sky in it, houses at its far side, rings where drops fall.
	vec2 g = p * 1.7;
	vec2 id = floor(g);
	float r = fract(sin(dot(id, vec2(41.3, 289.1))) * 43758.5);
	float age = fract(TIME * 0.9 + r);
	float ring = length(fract(g) - 0.3 - 0.4 * vec2(r, fract(r * 17.0))) - age * 0.42;
	float drop = exp(-ring * ring * 1800.0) * (1.0 - age) * near;
	vec3 mirror = mix(SKY_UP * 0.55, SKY_SIDE * 0.50, edge) * (0.10 + 0.72 * edge) * (1.0 - 0.45 * body);
	mirror *= mix(1.0, 0.62, smoothstep(0.10, 0.03, v.y));
	vec3 wet = o * 0.55 + mirror + vec3(0.10) * drop;
	// Everything else is only damp: it shines a little when one looks along it.
	o += SKY_SIDE * 0.10 * edge * hour_air.z;
	return mix(o, wet, pool);
}
