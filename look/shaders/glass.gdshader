shader_type spatial;
render_mode unshaded, cull_disabled;
// Old coloured glass: thick and thin places, small bubbles, lead lines round a diamond, light from inside the room.
varying vec3 at;
varying vec3 nn;
uniform float broken = 0.0;
float h(vec2 p) { return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453); }
float n(vec2 p) {
	vec2 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f);
	return mix(mix(h(i), h(i + vec2(1, 0)), f.x), mix(h(i + vec2(0, 1)), h(i + vec2(1, 1)), f.x), f.y);
}
void vertex() { at = VERTEX; nn = NORMAL; }
void fragment() {
	vec2 cell = vec2(at.x < 0.0 ? -0.14 : 0.14, floor((at.y + 0.40) / 0.2665) * 0.2665 - 0.2665);
	vec2 q = (at.xy - cell) / vec2(0.12, 0.1155);
	float wave = n(at.xy * vec2(26.0, 14.0) + n(at.xy * 31.0) * 1.4);
	float fine = n(at.xy * 120.0);
	vec3 c = COLOR.rgb;
	float d = abs(q.x) + abs(q.y);
	float w = fwidth(d);
	float inner = 1.0 - smoothstep(0.62 - w, 0.62 + w, d);
	c = mix(c, mix(c.brg, vec3(0.95, 0.86, 0.62), 0.55), inner * (1.0 - broken));
	float lead = smoothstep(0.045 + w, 0.045, abs(d - 0.62));
	lead = max(lead, smoothstep(0.035, 0.0, min(abs(q.x), abs(q.y)) - 0.012) * step(0.62, d));
	float lamp = exp(-3.2 * length(at.xy - vec2(0.05, 0.10)));
	vec3 col = c * c * (0.35 + 1.5 * lamp + 0.55 * wave) + c * 0.10 * fine;
	vec2 b = at.xy * 46.0; vec2 bi = floor(b);
	float bub = smoothstep(0.20, 0.12, abs(length(fract(b) - 0.5 - 0.25 * (vec2(h(bi + 3.0), h(bi + 7.0)) - 0.5)) - 0.12)) * step(0.90, h(bi));
	col += bub * 0.10;
	float edge = max(abs(q.x), abs(q.y));
	col *= mix(0.55, 1.0, smoothstep(1.02, 0.80, edge));
	vec3 v = normalize(VIEW);
	float gleam = smoothstep(0.10, 0.0, abs(fract(at.x * 1.3 - at.y * 0.9 + v.x * 0.8 + wave * 0.05) - 0.5) - 0.05);
	col += vec3(0.75, 0.82, 0.95) * gleam * 0.13;
	col = mix(col, vec3(0.045, 0.045, 0.05) + 0.10 * fine, lead * (1.0 - broken));
	col += broken * pow(max(nn.x * 0.6 + nn.y * 0.5, 0.0), 2.0) * 2.0;
	ALBEDO = col;
}
