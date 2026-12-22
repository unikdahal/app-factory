shader_type spatial;
render_mode unshaded, fog_disabled, shadows_disabled, depth_draw_never, cull_disabled;
#include "res://look/shaders/light.gdshaderinc"
// Dust or chalk that rises and falls apart. age goes from 0 to 1.
uniform float age = 1.0;
uniform vec3 colour = vec3(0.95, 0.80, 0.62);
uniform float seed = 0.0;

void vertex() {
	// Always turned to the eye.
	mat4 m = VIEW_MATRIX * mat4(INV_VIEW_MATRIX[0], INV_VIEW_MATRIX[1], INV_VIEW_MATRIX[2], MODEL_MATRIX[3]);
	float s = length(MODEL_MATRIX[0].xyz);
	MODELVIEW_MATRIX = m * mat4(vec4(s, 0, 0, 0), vec4(0, s, 0, 0), vec4(0, 0, s, 0), vec4(0, 0, 0, 1));
}

void fragment() {
	vec2 p = (UV - 0.5) * 2.0;
	float a = 0.0;
	float go = 1.0 - pow(1.0 - age, 3.0);
	for (int i = 0; i < 6; i++) {
		float f = float(i) + seed * 7.0;
		float ang = f * 2.4 + 0.6;
		vec2 c = vec2(cos(ang), sin(ang) * 0.55 + 0.25) * go * (0.35 + 0.35 * fract(f * 0.618));
		float r = (0.16 + 0.16 * fract(f * 0.37)) * (0.35 + go) * (1.0 - age * age);
		a = max(a, step(length(p - c), r));
	}
	ALBEDO = to_screen(colour);
	ALPHA = a * 0.75 * (1.0 - age * 0.5);
}
