shader_type spatial;
render_mode unshaded, fog_disabled, shadows_disabled;
#include "res://look/shaders/light.gdshaderinc"
// Skin, shirt, trousers, shoes, hair, trim, sole, gear.
uniform vec3 wear[8];
uniform sampler2D faces : hint_default_transparent, filter_linear_mipmap, repeat_disable;
uniform float face = 0.0;
uniform float wet = 0.0;
// The shirt: 0 plain, 1 a band over the chest, 2 stripes, 3 buttons and a pocket, 4 a border at the hem.
uniform float pattern = 0.0;
varying highp vec3 world;
varying vec3 facing;
varying float shut;
varying flat int place;

void vertex() {
	world = (MODEL_MATRIX * vec4(VERTEX, 1.0)).xyz;
	facing = normalize(mat3(MODEL_MATRIX) * NORMAL);
	place = int(COLOR.r * 8.0);
	shut = COLOR.g;
}

void fragment() {
	vec3 n = normalize(facing);
	vec3 v = normalize(CAMERA_POSITION_WORLD - world);
	vec3 c = linear(wear[place]);
	vec3 t = normalize(cross(vec3(0.02, 1.0, 0.01), n));
	vec3 b = cross(n, t);
	float sun = open_sky(world);
	float gloss = 0.05;
	float power = 12.0;
	bool skin = place == 0;
	if (place == 1) {
		vec3 second = linear(wear[5]);
		float y = UV2.y;
		float round_ = UV2.x;
		int p = int(pattern + 0.5);
		if (p == 1) {
			c = mix(c, second, step(1.165, y) * step(y, 1.215));
			c = mix(c, second, step(1.225, y) * step(y, 1.235));
		} else if (p == 2) {
			c = mix(c, second, step(0.5, fract(y * 13.0)));
		} else if (p == 3) {
			float line = smoothstep(0.012, 0.007, abs(round_ - 0.022));
			c *= 1.0 - 0.40 * line;
			vec2 button = vec2(round_ * 0.42, fract(y * 11.0) * 0.0909 - 0.045);
			c = mix(c, vec3(0.75, 0.70, 0.60), step(length(button), 0.0055));
		} else if (p == 4) {
			c = mix(c, second, step(y, 0.545) * step(0.35, fract(y * 38.0)) + step(1.30, y) * step(abs(round_), 0.10) * step(0.4, fract(y * 30.0)) * 0.8);
		}
	}
	bool cloth = place == 1 || place == 2 || place == 5;
	if (cloth) {
		vec4 s = texture(surfaces, vec3(UV2 * (place == 2 ? vec2(1.1, 1.0) : vec2(1.0, 0.9)), 4.0));
		n = lean(n, t, b, s.rg, place == 2 ? 1.5 : 2.2);
		c *= 0.35 + 1.30 * s.b;
	} else if (place == 4) {
		// Hair: fine strands.
		float strand = texture(surfaces, vec3(UV2 * vec2(3.2, 0.35), 2.0)).b;
		c *= 0.35 + 1.5 * strand;
		n = normalize(n + t * (strand - 0.5) * 0.9);
		gloss = 0.10;
		power = 26.0;
	}
	if (UV.x >= 0.0 && skin) {
		vec4 f = texture(faces, vec2((clamp(UV.x, 0.004, 0.996) + face) / 6.0, clamp(UV.y, 0.0, 1.0)));
		c = mix(c, linear(f.rgb), f.a);
	}
	float d = dot(n, SUN);
	// Skin lets some light through, so its edge between light and shade is soft and red.
	vec3 direct = skin ? max(vec3(d) + vec3(0.24, 0.09, 0.04), 0.0) / vec3(1.24, 1.09, 1.04) : vec3(max(d, 0.0));
	direct *= mix(0.35, 1.0, smoothstep(0.15, 0.65, shut));
	vec3 soft = around(n) * mix(0.30, 1.0, shut);
	vec3 o = c * (SUN_LIGHT * direct * sun + soft);
	float edge = pow(1.0 - max(dot(n, v), 0.0), 4.0);
	if (skin) {
		gloss = 0.12 + 0.25 * wet;
		power = 22.0;
	} else if (cloth) {
		o += c * edge * 0.55 * soft;
	}
	vec3 h = normalize(v + SUN);
	o += SUN_LIGHT * sun * pow(max(dot(n, h), 0.0), power) * gloss * step(0.0, d) * shut;
	// Light from behind draws a thin warm line.
	o += SUN_LIGHT * sun * edge * smoothstep(-0.35, 0.35, d) * 0.16 * shut;
	ALBEDO = to_screen(air(o, length(VERTEX)));
}
