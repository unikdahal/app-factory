#include "res://look/shaders/light.gdshaderinc"
uniform sampler2D ground_near : hint_default_black, filter_linear_mipmap, repeat_disable;
uniform sampler2D grain : hint_default_white, filter_linear_mipmap, repeat_enable;

// The colour of the ground, in the sun or in the shade.
vec3 dust(vec2 p, float force_shade) {
	vec3 f = texture(ground_far, (p + 48.0) / 96.0).rgb;
	vec2 un = (p - vec2(-4.0, -20.0)) / vec2(8.0, 28.0);
	float g1 = texture(grain, p * 0.31).r;
	float g2 = texture(grain, p * 1.7).r;
	if (un.x > 0.0 && un.x < 1.0 && un.y > 0.0 && un.y < 1.0) {
		vec3 n = texture(ground_near, un).rgb;
		vec2 e = min(un, 1.0 - un) * vec2(8.0, 28.0);
		float k = smoothstep(0.0, 1.2, min(e.x, e.y));
		f = vec3(max(f.r, n.r), mix(f.g, n.g, k), max(n.b, f.b));
	}
	float w = max(fwidth(f.g) * 0.9, 0.012);
	float tone = f.g + (g1 - 0.5) * 0.10;
	vec3 c = vec3(0.895, 0.705, 0.520);
	c = mix(c, vec3(0.850, 0.645, 0.462), 1.0 - smoothstep(0.38 - w, 0.38 + w, tone));
	c = mix(c, vec3(0.935, 0.765, 0.585), smoothstep(0.60 - w, 0.60 + w, tone));
	c *= 0.965 + 0.07 * g2;
	float cw = max(fwidth(f.b), 0.03);
	float chalk = smoothstep(0.42 - cw, 0.42 + cw, f.b * (0.62 + 0.75 * g2));
	c = mix(c, vec3(0.975, 0.950, 0.890), chalk * 0.92);
	float sw = max(fwidth(f.r), 0.02);
	float lit = 1.0 - max(smoothstep(0.5 - sw, 0.5 + sw, f.r), force_shade);
	return paint(c, lit);
}
