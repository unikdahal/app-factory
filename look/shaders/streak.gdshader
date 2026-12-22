shader_type spatial;
render_mode unshaded, fog_disabled, shadows_disabled, depth_draw_never, cull_disabled, blend_mix;
#include "res://look/shaders/light.gdshaderinc"

void fragment() {
	ALBEDO = to_screen(COLOR.rgb);
	ALPHA = COLOR.a;
}
