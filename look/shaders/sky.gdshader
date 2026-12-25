shader_type sky;
global uniform vec3 sky_tint;
global uniform vec4 hour_air;
global uniform vec3 hour_haze;
render_mode use_debanding;
// The evening sky, painted once by sky.py: gold at the roofs, violet at the top, real-looking clouds.
uniform sampler2D dome : filter_linear, repeat_enable;

void sky() {
	vec2 at = vec2(atan(EYEDIR.x, -EYEDIR.z) / 6.2831853 + 0.5 + 0.018 * sin(TIME * 0.013), 1.0 - clamp(EYEDIR.y, 0.0, 0.999));
	// Other clouds at other hours: the picture is turned over around the sun, or its clouds stand lower. The sun stays where it is.
	float sun_at = 0.5 - 0.1611;
	if (hour_haze.r > 0.80 && hour_haze.b > 0.80 || hour_air.y > 0.3 && hour_air.y < 0.8) {
		at.x = 2.0 * sun_at - at.x;
	}
	if (hour_haze.r > 0.80 && hour_haze.b > 0.80 || hour_air.y > 0.8) {
		at.y = 1.0 - pow(1.0 - at.y, 0.80);
	}
	vec3 c = texture(dome, at).rgb;
	float grey = dot(c, vec3(0.33));
	c = mix(c, vec3(grey), clamp(hour_air.y * 0.65 + hour_air.z * 0.75, 0.0, 1.0)) * sky_tint;
	float low = 1.0 - smoothstep(0.0, 0.42, EYEDIR.y);
	c = mix(c, c + pow(max(hour_haze, 0.0), vec3(0.4545)) * 0.55, low * smoothstep(0.1, 0.5, hour_air.y) * 0.8);
	// Stars, and the moon where the sun stood.
	vec3 q = floor(EYEDIR * 190.0);
	float star = fract(sin(dot(q, vec3(12.9898, 78.233, 37.719))) * 43758.5453);
	c += vec3(0.95, 0.95, 1.0) * smoothstep(0.9975, 1.0, star) * smoothstep(0.7, 1.0, hour_air.y) * smoothstep(0.05, 0.35, EYEDIR.y) * (1.0 - grey * 0.6);
	float moon = dot(EYEDIR, vec3(-0.7747, 0.4067, -0.4842));
	c += vec3(0.95, 0.96, 0.88) * smoothstep(0.99955, 0.9997, moon) * smoothstep(0.7, 1.0, hour_air.y) + vec3(0.10, 0.12, 0.18) * smoothstep(0.96, 1.0, moon) * smoothstep(0.7, 1.0, hour_air.y);
	COLOR = c;
}
