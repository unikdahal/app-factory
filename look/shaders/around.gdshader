shader_type spatial;
render_mode unshaded, fog_disabled, shadows_disabled, cull_disabled, blend_mix, depth_draw_never;
// The country around a ground: one long picture that was followed with light rays (look/make/world/far.py and ring.py), seen from the middle
// of the pitch. It lies on a wall that stands as far away as the things in it, so it moves the right way when the eye moves.
#include "res://look/shaders/light.gdshaderinc"
uniform mediump sampler2DArray picture : filter_linear_mipmap, repeat_disable;
uniform float pieces = 3.0;
uniform vec2 heights = vec2(-6.0, 20.0);         // degrees
uniform vec3 middle = vec3(0.0, 1.8, 0.0);
uniform float thick = 0.0;                       // how much air lies before it
uniform float wind = 0.0;
uniform float own_light = 0.0;                   // the picture was made at its own hour and needs no other: how bright it is
varying highp vec3 world;
const vec3 DAY = vec3(3.10, 2.86, 2.44);
const vec3 DAY_SHADE = vec3(0.51, 0.60, 0.78);

void vertex() {
	world = (MODEL_MATRIX * vec4(VERTEX, 1.0)).xyz;
}

void fragment() {
	highp vec3 d = normalize(world - middle);
	highp float up = degrees(asin(d.y));
	highp float a = (atan(d.x, -d.z) / 6.2831853 + 0.5);
	if (wind > 0.0) {
		// Crowns move, houses do not: only what is above the ground, a hair's breadth.
		a += wind * 0.00022 * sin(TIME * 1.7 + a * 900.0) * smoothstep(0.5, 6.0, up) * sin(TIME * 0.6 + a * 60.0);
	}
	a *= pieces;
	highp float v = (heights.y - up) / (heights.y - heights.x);
	float layer = min(floor(a), pieces - 1.0);
	highp vec2 at = vec2(a - layer, v);
	// The step from one picture to the next must not look like a far away place, so the size of a pixel is worked out by hand.
	vec2 size = vec2(textureSize(picture, 0).xy);
	vec2 dx = dFdx(vec2(a, v)) * size;
	vec2 dy = dFdy(vec2(a, v)) * size;
	float far_ = max(dot(dx, dx), dot(dy, dy));
	if (far_ > size.x * size.x * 0.1) {
		far_ = 1.0;                                 // where the last picture meets the first one
	}
	vec4 t = textureLod(picture, vec3(at, layer), max(0.0, 0.5 * log2(max(far_, 0.0001)) - 0.25));
	vec3 c = linear(t.rgb) * 2.6;
	// Another hour: what lies in the sun takes the colour of the sun, the shade that of the sky.
	float l = dot(c, vec3(0.30, 0.59, 0.11));
	vec3 shade = (hour_up * 0.5 + hour_side * 0.5) / DAY_SHADE;
	c *= own_light > 0.0 ? vec3(own_light) : mix(shade, (hour_sun * 0.62 + shade * DAY_SHADE) / (DAY * 0.62 + DAY_SHADE), smoothstep(0.02, 0.70, l));
	c = mix(c, HAZE * 0.92, clamp(thick * hour_air.x, 0.0, 0.9) * smoothstep(9.0, 0.0, up));
	ALBEDO = to_screen(c);
	ALPHA = t.a;
}
