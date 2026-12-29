shader_type spatial;
render_mode unshaded, fog_disabled, shadows_disabled, cull_disabled;
// Helmet, pads, gloves, caps. COLOR.a: how much it shines; zero is cloth that takes the colour of the team.
#include "res://look/shaders/light.gdshaderinc"
uniform vec3 team = vec3(0.02, 0.05, 0.16);
varying vec3 facing;
varying highp vec3 world;
varying vec3 own;
varying vec3 own_n;

void vertex() {
	own = VERTEX;
	own_n = NORMAL;
	world = (MODEL_MATRIX * vec4(VERTEX, 1.0)).xyz;
	facing = mat3(MODEL_MATRIX) * NORMAL;
}

void fragment() {
	vec3 n = normalize(facing) * (FRONT_FACING ? 1.0 : -1.0);
	vec3 v = normalize(CAMERA_POSITION_WORLD - world);
	vec3 c = linear(COLOR.rgb);
	float cloth = step(COLOR.a, 0.02);
	c = mix(c, team * c, cloth);
	float near = 1.0 - smoothstep(1.5, 7.0, length(VERTEX));
	vec2 uv = abs(own_n.y) > 0.75 ? own.xz : vec2(abs(own_n.z) > 0.6 ? own.x : own.z, own.y);
	vec3 thread = texture(relief, vec3(uv * 6.0, 4.0)).rgb;
	float dirt = texture(relief, vec3(uv * 1.7, 10.0)).b;
	float hard = smoothstep(0.35, 0.7, COLOR.a);
	c *= mix(0.86 + 0.24 * dirt, 1.0, hard);
	c *= mix(1.0, 0.84 + 0.32 * thread.b, near * (1.0 - hard));
	n = normalize(n + vec3(thread.r - 0.5, thread.g - 0.5, 0.0) * 0.35 * near * (1.0 - hard));
	float sun = open_sky(world);
	float d = dot(n, SUN);
	vec3 o = c * (SUN_LIGHT * max(d + 0.04, 0.0) / 1.04 * sun + around(n) + lamp(world, n, 0.15) + film(n, INV_VIEW_MATRIX, 0.25));
	vec3 h = normalize(v + SUN);
	o += SUN_LIGHT * sun * pow(max(dot(n, h), 0.0), mix(14.0, 70.0, hard)) * mix(0.02, 0.45, hard) * step(0.0, d);
	o += mix(GROUND_BACK, SKY_UP, smoothstep(-0.3, 0.6, reflect(-v, n).y)) * pow(1.0 - abs(dot(n, v)), 4.0) * mix(0.10, 0.55, hard);
	ALBEDO = to_screen(air(o, length(VERTEX)));
}
