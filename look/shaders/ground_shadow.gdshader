shader_type spatial;
render_mode unshaded, fog_disabled, shadows_disabled, cull_disabled, world_vertex_coords;
// A person's shadow: the body pressed flat along the sunlight, painted with the ground in the shade.
// It is not see-through, so two shadows never get darker where they cross.
#include "res://look/shaders/dust.gdshaderinc"
varying vec3 world;

void vertex() {
	float up = max(VERTEX.y, 0.0);
	VERTEX.xz -= SUN.xz * (up / SUN.y);
	VERTEX.y = 0.014;
	world = VERTEX;
}

void fragment() {
	ALBEDO = to_screen(air(dust(world.xz, 1.0), length(VERTEX)));
}
