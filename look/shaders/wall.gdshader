shader_type canvas_item;
// The brick wall that carries the score. Size in dp comes from the page.
uniform vec2 size = vec2(360.0, 120.0);
uniform float solid = 1.0;

float rnd(vec2 p) {
	return fract(sin(dot(p, vec2(12.9898, 78.233))) * 43758.5453);
}

void fragment() {
	vec2 p = UV * size;
	vec2 b = vec2(46.0, 19.0);
	float row = floor((size.y - p.y) / b.y);
	float x = p.x + b.x * 0.5 * mod(row, 2.0);
	vec2 id = vec2(floor(x / b.x), row);
	vec2 q = vec2(mod(x, b.x), mod(size.y - p.y, b.y));
	float w = 0.8;
	float inside = smoothstep(1.4 - w, 1.4 + w, q.x) * smoothstep(b.x - 1.4 + w, b.x - 1.4 - w, q.x) * smoothstep(1.4 - w, 1.4 + w, q.y) * smoothstep(b.y - 1.4 + w, b.y - 1.4 - w, q.y);
	float r = rnd(id);
	vec3 brick = mix(vec3(0.545, 0.265, 0.235), vec3(0.625, 0.315, 0.255), r);
	brick = mix(brick, vec3(0.480, 0.235, 0.245), step(0.86, r));
	vec3 c = mix(vec3(0.435, 0.225, 0.240), brick, inside);
	c += vec3(0.05, 0.03, 0.01) * inside * step(b.y - 3.2, q.y);
	c *= mix(0.82, 1.05, UV.y);
	// A warm edge where the evening sun still touches the wall.
	c = mix(c, vec3(0.945, 0.640, 0.420), smoothstep(size.y - 3.4, size.y - 2.6, p.y) * 0.85);
	COLOR = vec4(c, solid);
}
