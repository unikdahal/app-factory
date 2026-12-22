shader_type spatial;
render_mode unshaded, fog_disabled, shadows_disabled;
#include "res://look/shaders/light.gdshaderinc"
varying float far_away;

void vertex() {
	float s = UV.x;
	float a = TIME * 1.9 + VERTEX.x * 0.7 + VERTEX.z * 0.5;
	VERTEX += vec3(sin(a) * 0.10, sin(a * 1.3) * 0.02, cos(a * 0.8) * 0.13) * s;
	far_away = UV.y;
}

void fragment() {
	vec3 c = COLOR.rgb;
	ALBEDO = to_screen(far_away < 0.5 ? c : air(c, length(VERTEX)));
}
