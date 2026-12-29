shader_type spatial;
render_mode unshaded, fog_disabled, shadows_disabled, cull_disabled;
// Single blades of grass around the eye. The field of them goes along with it, so there are never more than a few hundred tufts.
#include "res://look/shaders/light.gdshaderinc"
uniform float field = 16.0;                   // how wide the field of blades is
uniform float tall = 1.0;
uniform vec3 green = vec3(1.0);
uniform float dry = 0.0;
uniform vec4 pitch = vec4(1.55, -17.6, 3.6, 1.0);
uniform float dew = 0.0;
varying vec3 tint;
varying float up;
varying highp vec3 world;
varying float turned;

void vertex() {
	vec3 root = MODEL_MATRIX[3].xyz;
	vec2 eye = CAMERA_POSITION_WORLD.xz - INV_VIEW_MATRIX[2].xz * field * 0.36;
	vec2 cell = root.xz + field * floor((eye - root.xz) / field + 0.5);
	vec3 p = mat3(MODEL_MATRIX) * VERTEX;
	highp vec2 at = cell + p.xz;
	float far = length(at - CAMERA_POSITION_WORLD.xz);
	vec2 h = fract(sin(vec2(dot(floor(at * 9.0), vec2(12.9, 78.2)), dot(floor(at * 9.0), vec2(39.3, 11.1)))) * 43758.5);
	// None on the pitch, fewer where people walk, and they sink into the ground before the field of them ends.
	float on = smoothstep(field * 0.50, field * 0.28, length(at - eye));
	float clay = smoothstep(pitch.x + 0.05, pitch.x + 0.45, abs(at.x) + 0.3 * (h.x - 0.5)) + step(at.y, pitch.y) + step(pitch.z, at.y);
	on *= clamp(clay, 0.0, 1.0) * step(dry * 0.65, h.y);
	vec4 f = texture(ground_far, (at + map_half) / (2.0 * map_half));
	on *= 1.0 - smoothstep(0.15, 0.5, f.g);
	up = COLOR.r;
	float size = tall * (0.6 + 0.8 * h.x) * on;
	float sway = 0.010 * sin(TIME * 2.1 + at.x * 1.7 + at.y * 1.1) * up * up;
	world = vec3(at.x + sway, max(p.y * size, -0.01), at.y);
	if (on < 0.02) {
		world = vec3(at.x, -0.05, at.y);
	}
	POSITION = PROJECTION_MATRIX * (VIEW_MATRIX * vec4(world, 1.0));
	NORMAL = vec3(0.0, 0.0, 1.0);
	turned = COLOR.g;
	vec3 c = mix(vec3(0.052, 0.112, 0.018), vec3(0.105, 0.150, 0.030), h.y) * green;
	c = mix(c, vec3(0.30, 0.235, 0.115), clamp(dry + step(0.93, h.x) * 0.6, 0.0, 1.0));
	tint = c * (1.0 - f.r * 0.0);
	tint *= mix(0.45, 1.35, up);
	float sun = 1.0 - f.r;
	vec3 v = normalize(CAMERA_POSITION_WORLD - world);
	float through = max(dot(-v, normalize(vec3(SUN.x, 0.15, SUN.z))), 0.0);
	vec3 light = SUN_LIGHT * sun * (0.50 + 0.28 * turned + 0.75 * through * up) + (SKY_UP * 0.60 + SKY_SIDE * 0.34) * f.a * 1.2;
	tint = tint * light + SUN_LIGHT * sun * dew * step(0.90, h.x) * up * 0.35 + lamp(world, vec3(0.0, 1.0, 0.0), 0.3) * c;
	tint = to_screen(air(tint, far));
}

void fragment() {
	ALBEDO = tint;
}
