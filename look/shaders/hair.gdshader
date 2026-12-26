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
	// COLOR: r how light, g 0 at the root and 1 at the tip, b 1 on the photographed shell that lies on the head.
	float shell = step(0.1, COLOR.b);
	float root = mix(mix(0.34, 1.0, COLOR.g), 1.0, shell);
	// Between two strands it is dark, on top of them light lies.
	float relief_ = smoothstep(0.14, 0.72, strand);
	vec3 c = colour * (0.35 + 1.15 * relief_) * mix(COLOR.r * 1.6, 1.0, shell);
	n = normalize(n + (across * (strand - 0.42) + along * (0.42 - strand)) * 1.1);
	float sun = open_sky(world);
	float d = dot(n, SUN);
	vec3 o = c * (SUN_LIGHT * clamp(d * 0.7 + 0.3, 0.0, 1.0) * sun + around(n) * 2.0 + lamp(world, n, 0.5) * 0.8 + film(n, INV_VIEW_MATRIX, 0.5) * 2.4) * root;
	// Two lines of light run across the hair, one white, one in its own colour. On a head with short hair they break into many small ones.
	vec3 h = normalize(v + SUN);
	float a = dot(normalize(way + n * (0.10 + 0.55 * (strand - 0.42))), h);
	float b = dot(normalize(way - n * (0.16 + 0.55 * (strand - 0.42))), h);
	float shade = smoothstep(-0.15, 0.5, d) * sun * root * relief_;
	float line = mix(pow(max(1.0 - a * a, 0.0), 60.0) * 0.012, pow(max(dot(n, h), 0.0), 18.0) * 0.011, shell);
	o += SUN_LIGHT * shade * (line + pow(max(1.0 - b * b, 0.0), 16.0) * c * 0.8);
	// Hair is smooth: also in the shade each strand mirrors a little of the sky, so it is never a black hole.
	o += (around(n) + film(n, INV_VIEW_MATRIX, 0.5)) * (0.020 + 0.050 * pow(1.0 - abs(dot(n, v)), 2.0) + 0.022 * max(n.y, 0.0)) * root * (0.15 + 1.25 * relief_ * relief_);
	ALBEDO = to_screen(air(o, length(VERTEX)));
	ALPHA = t.a * mix(1.0, smoothstep(0.0, 0.55, (COLOR.b - 0.25) / 0.75 * 1.5 - 0.35 + (strand - 0.42) * 2.2), shell);
	ALPHA_SCISSOR_THRESHOLD = min(cut + thin * length(VERTEX), 0.98);
}
