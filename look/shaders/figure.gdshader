shader_type spatial;
render_mode unshaded, fog_disabled, shadows_disabled;
#include "res://look/shaders/light.gdshaderinc"
// Skin, shirt, trousers, shoes, hair, trim, sole, gear.
uniform vec3 wear[8];
uniform sampler2D faces : hint_default_transparent, filter_linear_mipmap, repeat_disable;
uniform float face = 0.0;
uniform float shirt_mark = 0.0;
varying vec3 world;
varying vec3 facing;
varying flat int place;

void vertex() {
	world = (MODEL_MATRIX * vec4(VERTEX, 1.0)).xyz;
	facing = normalize(mat3(MODEL_MATRIX) * NORMAL);
	place = int(COLOR.r * 8.0);
}

void fragment() {
	vec3 n = normalize(facing);
	vec3 c = wear[place];
	float d = dot(n, SUN);
	float w = max(fwidth(d), 0.01);
	float lit = smoothstep(0.06 - w, 0.06 + w, d) * open_sky(world);
	vec3 v = normalize(CAMERA_POSITION_WORLD - world);
	float edge = 1.0 - max(dot(n, v), 0.0);
	float ew = max(fwidth(edge), 0.01);
	float rim = smoothstep(0.60 - ew, 0.60 + ew, edge) * smoothstep(-0.25, -0.1, d) * open_sky(world);
	vec3 o = paint(c, lit);
	if (UV.x >= 0.0 && place == 0) {
		vec4 f = texture(faces, vec2((clamp(UV.x, 0.0, 1.0) + face) / 6.0, clamp(UV.y, 0.0, 1.0)));
		o = mix(o, f.rgb * mix(vec3(0.72, 0.62, 0.78), vec3(1.0), lit), f.a);
	}
	o = mix(o, min(c * 1.15 + vec3(0.30, 0.20, 0.06), vec3(1.0, 0.95, 0.82)), rim * (place == 2 ? 0.22 : 0.85));
	ALBEDO = to_screen(air(o, length(VERTEX)));
}
