shader_type spatial;
render_mode unshaded, fog_disabled, shadows_disabled, cull_back;
// A room whose light was followed with rays (look/make/world/rooms.py). Colour and light are one picture.
// The door of the changing room stands outside: its picture was made at noon, and the hour tints it.
#include "res://look/shaders/light.gdshaderinc"
uniform sampler2D picture : filter_linear_mipmap_anisotropic, repeat_disable;
uniform float bounce = 0.0;
uniform float bright = 1.0;
uniform float outside = 0.0;
const vec3 DAY = vec3(3.10, 2.86, 2.44);
const vec3 DAY_SHADE = vec3(0.51, 0.60, 0.78);

void fragment() {
	vec3 c = linear(texture(picture, UV).rgb) * 2.6 * bright;
	// Bring back the weave of bedding in moonlight, without clipping the window.
	c += bounce * c / (c + vec3(0.032));
	if (outside > 0.0) {
		float l = dot(c, vec3(0.30, 0.59, 0.11));
		vec3 shade = (hour_up * 0.5 + hour_side * 0.5) / DAY_SHADE;
		c *= mix(shade, (hour_sun * 0.62 + shade * DAY_SHADE) / (DAY * 0.62 + DAY_SHADE), smoothstep(0.10, 0.90, l));
	}
	ALBEDO = to_screen(c);
}
