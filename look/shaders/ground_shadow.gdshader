shader_type spatial;
render_mode unshaded, fog_disabled, shadows_disabled, cull_disabled, world_vertex_coords;
// A person's shadow: the body pressed flat along the sunlight, painted with the ground in the shade.
// It is not see-through, so two shadows never get darker where they cross.
#include "res://look/shaders/dust.gdshaderinc"
varying highp vec3 world;
varying float high;

void vertex() {
	high = max(VERTEX.y, 0.0);
	VERTEX.xz -= SUN.xz * (high / SUN.y);
	VERTEX.y = 0.014;
	world = VERTEX;
}

void fragment() {
	float far = length(VERTEX);
	ALBEDO = to_screen(air(dust(world.xz, 1.0 - 0.10 * smoothstep(0.4, 1.8, high), normalize(CAMERA_POSITION_WORLD - world), far), far));
}
