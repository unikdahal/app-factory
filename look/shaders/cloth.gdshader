shader_type spatial;
render_mode unshaded, fog_disabled, shadows_disabled, cull_disabled;
#include "res://look/shaders/person.gdshaderinc"
uniform sampler2D colours : filter_linear_mipmap, repeat_disable;
uniform sampler2D bumps : hint_normal, filter_linear_mipmap, repeat_disable;

// Folds that come and go with the movement. The numbers come from the rig, all in a body that stands still.
uniform vec4 trunk;                 // turn of the chest against the hips, bend forward, bend to the left, how far folds are drawn at all
uniform vec4 limbs;                 // bend of the left knee, right knee, left hip, right hip
uniform vec2 arms;                  // how high the left and the right arm are
uniform vec4 joints;                // height of the hips, height of the ribs, height of the knees, how far a knee is from the middle
uniform vec2 dusty = vec2(0.0);     // the front after a dive, the legs after a long match
uniform float own;                  // no two people have the same folds
varying highp vec3 lies;

void vertex() {
	SPREAD
	lies = CUSTOM0.xyz;
}

// One fold: a round back and a narrow valley.
float fold(float x) {
	float s = 0.5 + 0.5 * sin(x);
	return s * s * (1.6 - 0.6 * s);
}

// x how high the cloth stands at this place, in metres, y how deep it lies between two folds.
vec2 folds(vec3 p) {
	vec3 w = p + 0.020 * sin(p.yzx * vec3(23.0, 19.0, 27.0) + own) + 0.008 * sin(p.zxy * vec3(61.0, 53.0, 47.0) + own * 2.3);
	float h = 0.0;
	float all = 0.0;
	float m;
	float up = (p.y - joints.x) / (joints.y - joints.x);
	float body = smoothstep(-0.25, 0.15, up) * (1.0 - smoothstep(1.7, 2.6, up)) * (1.0 - smoothstep(0.17, 0.23, abs(p.x)));
	float round_ = atan(w.x, w.z);
	// A chest that turns against the hips pulls the shirt into long folds across.
	float turn = clamp(trunk.x, -1.0, 1.0);
	m = body * smoothstep(0.10, 0.75, abs(turn)) * 0.0065;
	h += fold(7.0 * round_ - sign(turn) * w.y * 46.0) * m;
	all += m;
	// Where the body bends, the cloth has too much length and lies in rolls.
	vec2 to = vec2(trunk.z, trunk.y);
	float bent = length(to);
	float inside = smoothstep(0.0, 0.8, dot(vec2(sin(round_), cos(round_)), to / max(bent, 0.001)));
	m = body * (1.0 - smoothstep(0.9, 1.5, up)) * inside * smoothstep(0.12, 0.70, bent) * 0.0070;
	h += fold(w.y * 92.0 + 1.4 * sin(2.0 * round_ + own)) * m;
	all += m;
	// A raised arm lifts the shirt at its side.
	vec2 lift = arms * smoothstep(vec2(0.02), vec2(0.13), vec2(p.x, -p.x));
	m = body * smoothstep(-0.2, 0.5, up) * (lift.x + lift.y) * 0.0055;
	h += fold(9.0 * round_ + (p.x > 0.0 ? 1.0 : -1.0) * w.y * 17.0) * m;
	all += m;
	// Trousers: rolls behind the knee and rays from it, rolls in the groin.
	vec2 side = smoothstep(vec2(-0.03), vec2(0.03), vec2(p.x, -p.x));
	float knee = dot(limbs.xy, side);
	float hip = dot(limbs.zw, side);
	float at = p.y - joints.z;
	float across_ = atan(abs(w.x) - joints.w, w.z);
	float behind = smoothstep(0.5, -0.6, cos(across_));
	m = exp(-at * at / 0.0090) * mix(0.18, 1.0, behind) * smoothstep(0.25, 1.4, knee) * 0.0075;
	h += fold(w.y * 105.0 + 1.2 * cos(across_) * 2.0) * m;
	all += m;
	m = exp(-at * at / 0.045) * smoothstep(0.35, 1.5, knee) * 0.0045;
	h += fold(3.0 * across_ + w.y * 34.0) * m;
	all += m;
	float groin = p.y - joints.x + 0.10;
	m = exp(-groin * groin / 0.0065) * smoothstep(-0.02, 0.06, p.z) * smoothstep(0.30, 1.3, hip) * 0.0065;
	h += fold(w.y * 82.0 - abs(w.x) * 48.0) * m;
	all += m;
	return vec2(h * 3.6, max(all - h, 0.0) * 140.0) * trunk.w;
}

// Leans a surface by the difference of height between one dot and the next.
vec3 raised(vec3 n, float h) {
	vec3 dx = dFdx(world);
	vec3 dy = dFdy(world);
	vec3 a = cross(dy, n);
	vec3 b = cross(n, dx);
	float d = dot(dx, a);
	return normalize(abs(d) * n - sign(d) * (dFdx(h) * a + dFdy(h) * b));
}

void fragment() {
	vec4 t = texture(colours, UV);
	vec3 c = linear(t.rgb);
	float spots = 0.55 + 0.45 * sin(lies.x * 41.0 + 3.0 * sin(lies.y * 23.0)) * sin(lies.y * 37.0 + 2.0 * sin(lies.x * 19.0));
	float sand_ = dusty.x * smoothstep(0.0, 0.09, lies.z) * (0.35 + 0.65 * spots) + dusty.y * (1.0 - smoothstep(0.05, 0.42, lies.y)) * spots;
	c = mix(c, vec3(0.46, 0.31, 0.17), clamp(sand_, 0.0, 0.62));
	vec2 s = texture(bumps, UV).rg;
	// A pinched place in the cloth is no mirror: no fold is steeper than this.
	vec2 steep = s * 2.0 - 1.0;
	s = steep * min(1.0, 0.50 / max(length(steep), 0.01)) * 0.5 + 0.5;
	vec3 n = bumped(vec3(s, sqrt(max(1.0 - dot(s * 2.0 - 1.0, s * 2.0 - 1.0), 0.0)) * 0.5 + 0.5), 1.15, FRONT_FACING);
	float deep = 0.0;
	if (trunk.w > 0.0 && lies.y > 0.0) {
		vec2 h = folds(lies);
		n = raised(n, h.x);
		deep = h.y;
	}
	vec3 v = normalize(CAMERA_POSITION_WORLD - world);
	// Real woven cotton, seen from near: single threads, and cloth that is never one colour all over.
	float near = 1.0 - smoothstep(1.2, 6.0, length(VERTEX));
	vec2 on = abs(n.x) > 0.75 ? lies.zy : lies.xy;
	float wide = texture(relief, vec3(on * 1.9 + own, 7.0)).b;
	float mid = texture(relief, vec3(on.yx * 5.3 + own * 0.7, 10.0)).b;
	c *= 0.86 + 0.20 * wide + 0.10 * mid;
	c = mix(vec3(dot(c, vec3(0.30, 0.59, 0.11))), c, 0.88);
	if (near > 0.0) {
		vec3 thread = texture(relief, vec3(on * 7.0, 4.0)).rgb;
		c *= mix(1.0, 0.80 + 0.40 * thread.b, near);
		n = normalize(n + (along * (thread.r - 0.5) + across * (thread.g - 0.5)) * 0.9 * near);
	}
	float open_ = FRONT_FACING ? t.a : 0.25;
	// Between two folds it is darker.
	open_ *= 1.0 - 0.55 * min(deep, 1.0);
	float sun = open_sky(world) * smoothstep(0.08, 0.55, open_);
	float d = dot(n, SUN);
	vec3 o = c * (SUN_LIGHT * max(d + 0.06, 0.0) / 1.06 * sun + around(n) * mix(0.10, 1.0, open_) + (lamp(world, n, 0.15) + film(n, INV_VIEW_MATRIX, 0.25)) * mix(0.35, 1.0, open_));
	// Fine hairs of the cotton catch the light at the edge.
	float edge = pow(1.0 - abs(dot(n, v)), 3.5);
	o += (c * 0.6 + 0.04) * edge * (around(n) * 0.9 * open_ + SUN_LIGHT * sun * smoothstep(-0.4, 0.4, d) * 0.22);
	ALBEDO = to_screen(air(o, length(VERTEX)));
}
