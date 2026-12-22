shader_type sky;
render_mode use_debanding;
// Evening: gold at the roofs, rose above, violet at the top. The clouds are shapes in street.py.
const vec3 SUN = vec3(-0.7747, 0.4067, -0.4842);

void sky() {
	float h = EYEDIR.y;
	vec3 c = mix(vec3(1.0, 0.800, 0.520), vec3(0.985, 0.655, 0.455), smoothstep(0.0, 0.16, h));
	c = mix(c, vec3(0.845, 0.500, 0.505), smoothstep(0.14, 0.42, h));
	c = mix(c, vec3(0.435, 0.340, 0.560), smoothstep(0.40, 0.95, h));
	float s = dot(EYEDIR, SUN);
	c += vec3(0.30, 0.20, 0.05) * smoothstep(0.55, 1.0, s);
	c = mix(c, vec3(1.0, 0.965, 0.800), smoothstep(0.9965, 0.9970, s));
	COLOR = clamp(c, 0.0, 1.0);
}
