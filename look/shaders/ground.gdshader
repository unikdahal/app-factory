shader_type spatial;
render_mode unshaded, fog_disabled, shadows_disabled;
#include "res://look/shaders/dust.gdshaderinc"
varying highp vec3 world;

void vertex() {
	world = (MODEL_MATRIX * vec4(VERTEX, 1.0)).xyz;
}

void fragment() {
	float far = length(VERTEX);
	ALBEDO = to_screen(air(dust(world.xz, 0.0, normalize(CAMERA_POSITION_WORLD - world), far), far));
}
