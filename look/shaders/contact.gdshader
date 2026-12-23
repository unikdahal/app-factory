shader_type spatial;
render_mode unshaded, fog_disabled, shadows_disabled, depth_draw_never, blend_mul, cull_disabled;
// Where a shoe stands on the ground no light comes in.
void fragment() {
	vec2 q = (UV - 0.5) * 2.0;
	float d = clamp(1.0 - dot(q, q), 0.0, 1.0);
	ALBEDO = vec3(1.0) - vec3(0.52, 0.56, 0.58) * d * d;
}
