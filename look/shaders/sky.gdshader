shader_type sky;
render_mode use_debanding;
// The evening sky, painted once by sky.py: gold at the roofs, violet at the top, real-looking clouds.
uniform sampler2D dome : filter_linear, repeat_enable;

void sky() {
	vec2 at = vec2(atan(EYEDIR.x, -EYEDIR.z) / 6.2831853 + 0.5, 1.0 - clamp(EYEDIR.y, 0.0, 0.999));
	COLOR = texture(dome, at).rgb;
}
