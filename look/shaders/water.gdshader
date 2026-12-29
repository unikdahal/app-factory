shader_type spatial;
render_mode unshaded, fog_disabled, shadows_disabled, cull_disabled, blend_mix, depth_draw_never;
// The river beside the ground: slow brown water that shows the sky, the dark trees of the other bank, and the sun in many small pieces.
#include "res://look/shaders/light.gdshaderinc"
uniform float bank = 55.0;              // where it begins
uniform float other_bank = 200.0;
varying highp vec3 world;

void vertex() {
	world = (MODEL_MATRIX * vec4(VERTEX, 1.0)).xyz;
}

vec2 waves(highp vec2 p, float t) {
	vec2 a = texture(relief, vec3(vec2(p.x * 0.16, p.y * 0.055) + vec2(0.010, 0.034) * t, 8.0)).rg - 0.502;
	vec2 b = texture(relief, vec3(p.yx * 0.021 + vec2(-0.012, 0.007) * t, 8.0)).rg - 0.502;
	vec2 c = vec2(sin(p.y * 0.9 + p.x * 0.35 + t * 1.3), sin(p.x * 1.3 - p.y * 0.2 + t * 1.1)) * 0.035;
	return a * 0.9 + b * 0.35 + c;
}

void fragment() {
	highp vec3 to = world - CAMERA_POSITION_WORLD;
	float far_ = length(to);
	vec3 v = -to / far_;
	// Far away many waves lie in one point of the picture, so they get calmer.
	vec2 s = waves(world.xz, TIME) * 0.20 / (1.0 + far_ * 0.010);
	vec3 n = normalize(vec3(s.x, 1.0, s.y));
	vec3 r = reflect(-v, n);
	r.y = abs(r.y);
	float shine = 0.03 + 0.97 * pow(1.0 - clamp(dot(n, v), 0.0, 1.0), 5.0);
	vec3 sky = mix(HAZE * 0.66, SKY_UP * 1.05, smoothstep(0.02, 0.45, r.y));
	// Upside down in it stand the trees of the other bank: the nearer to them, the longer.
	float left = max(other_bank - world.x, 1.0);
	float trees = 1.0 - smoothstep(0.75, 1.15, r.y * left / (7.0 + 3.0 * sin(world.z * 0.09) + 2.0 * sin(world.z * 0.31)));
	sky = mix(sky, vec3(0.045, 0.075, 0.028) * (SKY_SIDE + SUN_LIGHT * 0.35), trees * 0.80);
	vec3 deep = vec3(0.075, 0.078, 0.045) * (SKY_UP * 0.8 + SUN_LIGHT * 0.55);
	vec3 c = mix(deep, sky, clamp(shine * 0.95, 0.0, 1.0));
	// Long bands of rough and smooth water, drawn out by the current.
	float band = texture(relief, vec3(vec2(world.x * 0.034, world.z * 0.0045 + TIME * 0.003), 8.0)).b * 0.6 + texture(relief, vec3(vec2(world.x * 0.12, world.z * 0.012 + TIME * 0.006), 8.0)).b * 0.4;
	c *= 0.62 + 0.76 * smoothstep(0.25, 0.75, band);
	c += SUN_LIGHT * (pow(max(dot(r, SUN), 0.0), 420.0) * 5.0 + pow(max(dot(r, SUN), 0.0), 40.0) * 0.10);
	// The edge is not a line: wet mud first, then water.
	float edge = world.x - bank - 1.7 * sin(world.z * 0.13) - 0.8 * sin(world.z * 0.41 + 1.0) - 0.35 * sin(world.z * 1.3);
	float wet = smoothstep(-1.6, 0.2, edge);
	c = mix(vec3(0.085, 0.062, 0.034) * (SKY_UP * 0.7 + SUN_LIGHT * 0.5), c, smoothstep(0.0, 1.1, edge));
	ALBEDO = to_screen(air(c, far_ * 0.8));
	ALPHA = wet;
}
