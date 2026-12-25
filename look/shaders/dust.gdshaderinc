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
	vec4 a = texture(surfaces, vec3(p * 0.62, 6.0));
	vec4 b = texture(surfaces, vec3(p.yx * 0.171 + 0.37, 6.0));
	vec4 c4 = texture(surfaces, vec3(p * 2.3 + 0.11, 6.0));
	float tone = f.g + (b.b - 0.5) * 0.72;
	vec3 c = mix(vec3(0.440, 0.272, 0.158), vec3(0.560, 0.360, 0.212), smoothstep(0.30, 0.52, tone));
	c = mix(c, vec3(0.672, 0.470, 0.298), smoothstep(0.50, 0.90, tone));
	c *= (0.30 + 1.40 * a.b) * (0.55 + 0.90 * c4.b);
	// The pitch: rolled by a hundred evenings of feet, finer and paler than the street, worn where people bat and where the ball lands.
	float wave = (b.b - 0.5) * 0.55 + (a.b - 0.5) * 0.16;
	float strip = smoothstep(1.46, 1.22, abs(p.x) + wave) * smoothstep(-17.4, -16.6, p.y + wave) * smoothstep(2.5, 1.7, p.y + wave);
	if (strip > 0.0) {
		vec3 fine = mix(vec3(0.470, 0.325, 0.215), vec3(0.640, 0.470, 0.320), smoothstep(0.25, 0.75, b.b * 0.6 + c4.b * 0.4));
		float worn = 0.0;
		for (int i = 0; i < 3; i++) {
			vec4 w = vec4[3](vec4(-0.45, -0.1, 0.8, 0.85), vec4(0.45, -14.4, 0.7, 1.1), vec4(0.0, -5.0, 0.9, 2.0))[i];
			vec2 q = (p - w.xy) / w.zw;
			worn = max(worn, 1.0 - dot(q, q));
		}
		fine *= 1.0 - 0.26 * smoothstep(0.0, 0.8, worn + (c4.b - 0.5) * 0.9);
		c = mix(c, fine * (0.55 + 0.90 * a.b), strip * 0.78);
	}
	float chalk = smoothstep(0.30, 0.62, f.b * (0.10 + 1.7 * c4.b)) * (0.72 + 0.5 * (a.b - 0.5));
	c = mix(c, vec3(0.86, 0.82, 0.74), clamp(chalk, 0.0, 1.0) * 0.88);
	// After rain: dark earth, and the sky lies in the low places.
	float pool = hour_air.z * smoothstep(0.44, 0.27, tone + (c4.b - 0.5) * 0.10);
	c *= mix(1.0, 0.46, hour_air.z) * (1.0 - 0.45 * smoothstep(0.0, 0.5, pool));
	float near = 1.0 - smoothstep(9.0, 42.0, far);
	vec2 s = (a.rg - 0.502) * 2.4 + (c4.rg - 0.502) * 1.5 * near + (b.rg - 0.502) * 1.2;
	vec3 n = normalize(vec3(s.x, 1.0, -s.y));
	float sun = (1.0 - f.r) * (1.0 - body);
	float open_ = f.a * 1.275 * (1.0 - 0.16 * body);
	vec3 light = SUN_LIGHT * max(dot(n, SUN), 0.0) * sun + (SKY_UP * 0.50 + SKY_SIDE * 0.42) * 0.80 * open_ + lamp(vec3(p.x, 0.0, p.y), n, 0.0) + street_lamps(vec3(p.x, 0.0, p.y), n);
	// Dust shines a little against the low sun.
	vec3 h = normalize(v + SUN);
	vec3 o = c * light + SUN_LIGHT * sun * pow(max(dot(n, h), 0.0), 9.0) * 0.022;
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
