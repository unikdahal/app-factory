shader_type spatial;
render_mode unshaded, fog_disabled, shadows_disabled, depth_draw_never, blend_add, cull_disabled;
// Dust that stands in the evening light. Every grain goes its own slow way inside a box.
global uniform vec3 hour_sun;
global uniform vec4 hour_air;
varying float shine;

void vertex() {
	float i = float(INSTANCE_ID);
	vec3 r = fract(vec3(i * 0.618, i * 0.381 + 0.3, i * 0.7549 + 0.1));
	vec3 at = vec3(r.x * 9.0 - 4.5, r.y * 2.9 + 0.1, r.z * 13.0 - 12.0);
	at.x += 0.5 * sin(TIME * 0.21 + i) + mod(TIME * 0.05 * (0.5 + r.y), 2.0) - 1.0;
	at.y += 0.16 * sin(TIME * 0.33 + i * 1.7);
	at.z += 0.4 * cos(TIME * 0.17 + i * 2.3);
	shine = (0.35 + 0.65 * abs(sin(TIME * 0.7 + i * 3.1))) * (0.5 + r.x);
	float s = 0.006 + 0.007 * r.z;
	vec4 v = VIEW_MATRIX * MODEL_MATRIX * vec4(at, 1.0);
	shine *= smoothstep(1.2, 3.0, -v.z) * (1.0 - smoothstep(9.0, 14.0, -v.z));
	MODELVIEW_MATRIX = mat4(vec4(s, 0.0, 0.0, 0.0), vec4(0.0, s, 0.0, 0.0), vec4(0.0, 0.0, s, 0.0), v);
}

void fragment() {
	vec2 q = (UV - 0.5) * 2.0;
	float d = clamp(1.0 - dot(q, q), 0.0, 1.0);
	ALBEDO = hour_sun * 0.16 * d * d * shine * (1.0 - hour_air.y);
}
