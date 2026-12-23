shader_type spatial;
render_mode unshaded, fog_disabled, shadows_disabled, cull_disabled;
#include "res://look/shaders/person.gdshaderinc"
uniform sampler2D colours : filter_linear_mipmap, repeat_disable;
uniform sampler2D bumps : hint_normal, filter_linear_mipmap, repeat_disable;

void vertex() {
	SPREAD
}

void fragment() {
	vec4 t = texture(colours, UV);
	vec3 c = linear(t.rgb);
	vec2 s = texture(bumps, UV).rg;
	vec3 n = bumped(vec3(s, sqrt(max(1.0 - dot(s * 2.0 - 1.0, s * 2.0 - 1.0), 0.0)) * 0.5 + 0.5), 1.0, FRONT_FACING);
	vec3 v = normalize(CAMERA_POSITION_WORLD - world);
	float open_ = FRONT_FACING ? t.a : 0.25;
	float sun = open_sky(world) * smoothstep(0.08, 0.55, open_);
	float d = dot(n, SUN);
	vec3 o = c * (SUN_LIGHT * max(d + 0.06, 0.0) / 1.06 * sun + around(n) * mix(0.10, 1.0, open_) + (lamp(world, n, 0.15) + film(n, INV_VIEW_MATRIX, 0.25)) * mix(0.35, 1.0, open_));
	// Fine hairs of the cotton catch the light at the edge.
	float edge = pow(1.0 - abs(dot(n, v)), 3.5);
	o += (c * 0.6 + 0.04) * edge * (around(n) * 0.9 * open_ + SUN_LIGHT * sun * smoothstep(-0.4, 0.4, d) * 0.22);
	ALBEDO = to_screen(air(o, length(VERTEX)));
}
