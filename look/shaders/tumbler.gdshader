shader_type spatial;
render_mode unshaded, fog_disabled, shadows_disabled, cull_back, depth_draw_opaque;
#include "res://look/shaders/light.gdshaderinc"
// A small tea glass. COLOR.a: 1 is what is in it or lies beside it, near 0 is glass, which one sees only at its edges and where light falls on it.
varying vec3 facing;
varying highp vec3 world;

void vertex() {
	world = (MODEL_MATRIX * vec4(VERTEX, 1.0)).xyz;
	facing = normalize(mat3(MODEL_MATRIX) * NORMAL);
}

void fragment() {
	vec3 n = normalize(facing);
	vec3 v = normalize(CAMERA_POSITION_WORLD - world);
	float sun = open_sky(world);
	vec3 h = normalize(v + SUN);
	float edge = pow(1.0 - max(dot(n, v), 0.0), 2.2);
	float shine = pow(max(dot(n, h), 0.0), 90.0) * sun + 0.35 * pow(max(dot(n, normalize(v + vec3(0.5, 0.75, 0.3))), 0.0), 60.0);
	vec3 c = linear(COLOR.rgb);
	vec3 r = reflect(-v, n);
	vec3 sky = mix(GROUND_BACK, mix(SKY_SIDE, SKY_UP, smoothstep(0.1, 0.9, r.y)), smoothstep(-0.2, 0.3, r.y));
	// Tea lets light through: at its edge it is lighter and redder.
	vec3 full = c * (SUN_LIGHT * (0.35 + 0.65 * max(dot(n, SUN), 0.0)) * sun + around(n) + lamp(world, n, 0.3) + film(n, INV_VIEW_MATRIX, 0.3)) * mix(vec3(1.0), vec3(1.5, 1.15, 0.8), edge);
	vec3 glass_ = sky * (0.30 + 0.9 * edge) + vec3(0.02, 0.03, 0.028);
	vec3 o = mix(glass_, full, COLOR.a) + SUN_LIGHT * shine * 1.4 + sky * edge * 0.25;
	ALBEDO = to_screen(air(o, length(VERTEX)));
	ALPHA = clamp(mix(0.10 + 0.75 * edge + shine * 3.0, 1.0, COLOR.a), 0.0, 1.0);
}
