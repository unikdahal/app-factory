shader_type spatial;
render_mode unshaded, fog_disabled, shadows_disabled;
#include "res://look/shaders/person.gdshaderinc"
uniform sampler2D colours : filter_linear_mipmap, repeat_disable;
uniform vec2 gaze = vec2(0.0);       // to his left, up (radians)

void vertex() {
	SPREAD
}

void fragment() {
	vec2 at = UV + vec2(-0.20, 0.20) * sin(gaze);
	vec3 c = linear(texture(colours, at).rgb);
	// Light falls into the iris and makes it brown; without that an eye is a black hole.
	float far = min(distance(at, vec2(0.290, 0.708)), distance(at, vec2(0.706, 0.296)));
	float iris = smoothstep(0.112, 0.098, far) * smoothstep(0.038, 0.052, far);
	c = mix(c, c * vec3(3.3, 2.7, 2.2) + vec3(0.016, 0.007, 0.003) * smoothstep(0.03, 0.10, far), iris);
	vec3 n = normalize(facing);
	vec3 v = normalize(CAMERA_POSITION_WORLD - world);
	float sun = open_sky(world);
	vec3 o = c * (SUN_LIGHT * smoothstep(-0.2, 1.0, dot(n, SUN)) * sun * 0.5 + around(n) * vec3(1.05, 0.98, 0.90) + lamp(world, n, 0.4) * 0.6 + film(n, INV_VIEW_MATRIX, 0.4) * 0.8);
	o += film_light * 0.55 * smoothstep(0.968, 0.985, dot(reflect(-v, n), normalize(INV_VIEW_MATRIX[2].xyz * 0.62 + INV_VIEW_MATRIX[0].xyz * 0.5 + vec3(0.0, 0.5, 0.0))));
	vec3 to_lamp = normalize(lamp_at - world);
	o += lamp_light * 0.10 * smoothstep(0.975, 0.992, dot(reflect(-v, n), to_lamp));
	// The wet eye mirrors the sky and the sun.
	vec3 r = reflect(-v, n);
	o += mix(SKY_SIDE, SKY_UP, smoothstep(0.0, 0.5, r.y)) * smoothstep(0.05, 0.35, r.y) * 0.03;
	o += SUN_LIGHT * smoothstep(0.985, 0.996, dot(r, normalize(SUN + vec3(0.0, 0.25, 0.0)))) * 0.8 * max(sun, 0.35);
	ALBEDO = to_screen(o);
}
