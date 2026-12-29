shader_type spatial;
render_mode unshaded, fog_disabled, shadows_disabled, depth_draw_never;
#include "res://look/shaders/light.gdshaderinc"
// Where the ball will land: a chalk ring that closes, with a filled middle.
uniform float grow = 0.0;
uniform float fade = 0.0;
uniform vec3 tint = vec3(1.0, 0.985, 0.93);

void fragment() {
	float d = length(UV - 0.5) * 2.0;
	float r = mix(1.0, 0.42, grow);
	float w = fwidth(d) * 1.2;
	float ring = smoothstep(r + w, r, d) * smoothstep(r - 0.16 - w, r - 0.16, d);
	float dot_ = smoothstep(0.24 + w, 0.24, d);
	ALBEDO = to_screen(tint);
	ALPHA = max(ring, dot_ * 0.9) * fade;
}
