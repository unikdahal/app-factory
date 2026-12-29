shader_type sky;
global uniform vec3 sky_tint;
global uniform vec4 hour_air;
global uniform vec3 hour_haze;
render_mode use_debanding;
// The sky is a photograph (see look/make/sky.py): one for the day, one for the evening, one for rain.
uniform sampler2D dome : filter_linear, repeat_enable;

void sky() {
	vec2 at = vec2(atan(EYEDIR.x, -EYEDIR.z) / 6.2831853 + 0.5 + 0.012 * sin(TIME * 0.013), 1.0 - clamp(EYEDIR.y, 0.0, 0.999));
	vec3 c = texture(dome, at).rgb;
	// Straight above, all sides of the photograph meet in one point. There the sky is what lies all around it.
	float top = smoothstep(0.965, 0.999, EYEDIR.y);
	if (top > 0.0) {
		vec3 all = vec3(0.0);
		for (int i = 0; i < 12; i++) {
			all += textureLod(dome, vec2((float(i) + 0.5) / 12.0, 0.05), 0.0).rgb;
		}
		c = mix(c, all / 12.0, top);
	}
	float grey = dot(c, vec3(0.33));
	c = mix(c, vec3(grey), smoothstep(0.7, 1.0, hour_air.y) * 0.6) * sky_tint;
	// Near the ground the air of the day lies before it.
	float low = 1.0 - smoothstep(-0.02, 0.16, EYEDIR.y);
	c = mix(c, pow(max(hour_haze * 0.8, 0.0), vec3(0.4545)), low * 0.45);
	// Stars, and the moon where the sun stood.
	vec3 q = floor(EYEDIR * 190.0);
	float star = fract(sin(dot(q, vec3(12.9898, 78.233, 37.719))) * 43758.5453);
	c += vec3(0.95, 0.95, 1.0) * smoothstep(0.9975, 1.0, star) * smoothstep(0.7, 1.0, hour_air.y) * smoothstep(0.05, 0.35, EYEDIR.y) * (1.0 - grey * 0.6);
	float moon = dot(EYEDIR, vec3(-0.6576, 0.5979, 0.4583));
	c += vec3(0.95, 0.96, 0.88) * smoothstep(0.99955, 0.9997, moon) * smoothstep(0.7, 1.0, hour_air.y) + vec3(0.10, 0.12, 0.18) * smoothstep(0.96, 1.0, moon) * smoothstep(0.7, 1.0, hour_air.y);
	COLOR = c;
}
