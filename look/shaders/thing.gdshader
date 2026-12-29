shader_type spatial;
render_mode unshaded, fog_disabled, shadows_disabled, cull_disabled;
// A large thing from the workshop (look/make/world/props.py): its picture holds colour and the shade of its own corners, the light is the
// light of the hour.
#include "res://look/shaders/light.gdshaderinc"
uniform sampler2D picture : filter_linear_mipmap_anisotropic, repeat_disable;
uniform float gloss = 0.25;
varying vec3 facing;
varying highp vec3 world;

void vertex() {
	world = (MODEL_MATRIX * vec4(VERTEX, 1.0)).xyz;
	facing = mat3(MODEL_MATRIX) * NORMAL;
}

void fragment() {
	vec3 n = normalize(facing) * (FRONT_FACING ? 1.0 : -1.0);
	vec3 v = normalize(CAMERA_POSITION_WORLD - world);
	vec3 c = linear(texture(picture, UV).rgb) * 2.6;
	float sun = open_sky(world);
	float d = dot(n, SUN);
	vec3 o = c * (SUN_LIGHT * max(d, 0.0) * sun + around(n) + lamp(world, n, 0.10) + film(n, INV_VIEW_MATRIX, 0.25) * 0.35);
	vec3 h = normalize(v + SUN);
	o += SUN_LIGHT * sun * pow(max(dot(n, h), 0.0), 46.0) * gloss * step(0.0, d);
	o += mix(GROUND_BACK, SKY_UP, smoothstep(-0.3, 0.6, reflect(-v, n).y)) * pow(1.0 - abs(dot(n, v)), 4.0) * gloss;
	ALBEDO = to_screen(air(o, length(VERTEX)));
}
