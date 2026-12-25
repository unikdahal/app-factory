shader_type spatial;
render_mode unshaded, fog_disabled, shadows_disabled, depth_draw_never, blend_mul, cull_disabled;
// The print of a shoe in the sand: a sole and a heel, a little darker, with a brighter edge where the sand was pushed up.
void fragment() {
	vec2 q = (UV - 0.5) * 2.0;
	float sole = length((q - vec2(0.0, -0.32)) / vec2(0.72, 0.60));
	float heel = length((q - vec2(0.0, 0.66)) / vec2(0.52, 0.30));
	float d = min(sole, heel);
	float in_ = 1.0 - smoothstep(0.80, 1.0, d);
	float edge = smoothstep(0.88, 1.02, d) * (1.0 - smoothstep(1.02, 1.30, d));
	float groove = 0.5 + 0.5 * sin(q.y * 34.0);
	ALBEDO = vec3(1.0) - vec3(0.17, 0.19, 0.20) * in_ * (0.6 + 0.4 * groove) * COLOR.a + vec3(0.07) * edge * COLOR.a;
}
