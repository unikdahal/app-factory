shader_type spatial;
render_mode unshaded, fog_disabled, shadows_disabled, cull_disabled, alpha_to_coverage;
#include "res://look/shaders/person.gdshaderinc"
uniform sampler2D strands : filter_linear_mipmap, repeat_disable;
uniform vec3 colour = vec3(0.012, 0.009, 0.008);
uniform float cut = 0.38;
uniform float soft = 0.0;           // lashes: strands that are too thin to be seen one by one become one fine line
uniform float thin = 0.0;           // how much finer it gets with every metre: lashes are gone before they turn into dirt

void vertex() {
	SPREAD
}

void fragment() {
	vec4 t = texture(strands, UV, soft);
	vec3 n = normalize(facing);
	vec3 v = normalize(CAMERA_POSITION_WORLD - world);
	vec3 way = normalize(across);
	float strand = t.r;
	float root = mix(1.0, 0.30, UV.y);
	vec3 c = colour * (0.45 + 1.3 * strand) * COLOR.r * 1.6;
	float sun = open_sky(world);
	float d = dot(n, SUN);
	vec3 o = c * (SUN_LIGHT * clamp(d * 0.6 + 0.4, 0.0, 1.0) * sun + around(n) + lamp(world, n, 0.5) * 0.8 + film(n, INV_VIEW_MATRIX, 0.5) * 1.4) * root;
	// Two lines of light run across the hair, one white, one in its own colour.
	vec3 h = normalize(v + SUN);
	float a = dot(normalize(way + n * (0.10 + 0.22 * (strand - 0.5))), h);
	float b = dot(normalize(way - n * (0.16 + 0.22 * (strand - 0.5))), h);
	float shade = smoothstep(-0.25, 0.4, d) * sun * root;
	o += SUN_LIGHT * shade * (pow(max(1.0 - a * a, 0.0), 60.0) * 0.0035 + pow(max(1.0 - b * b, 0.0), 18.0) * c * 1.3);
	o += around(n) * pow(1.0 - abs(dot(n, v)), 3.0) * 0.006 * root;
	ALBEDO = to_screen(air(o, length(VERTEX)));
	ALPHA = t.a;
	ALPHA_SCISSOR_THRESHOLD = min(cut + thin * length(VERTEX), 0.98);
}
