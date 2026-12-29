shader_type spatial;
render_mode unshaded, shadows_disabled, depth_draw_never;
// Inside a room no sun throws a shadow.
void vertex() {
	VERTEX = vec3(0.0);
}
void fragment() {
	discard;
}
