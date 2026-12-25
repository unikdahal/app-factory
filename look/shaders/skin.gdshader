shader_type spatial;
render_mode unshaded, fog_disabled, shadows_disabled;
#include "res://look/shaders/person.gdshaderinc"
// Living skin: light goes in, turns red and comes out again next to where it went in.
uniform sampler2D colours : filter_linear_mipmap, repeat_disable;
uniform sampler2D bumps : hint_normal, filter_linear_mipmap, repeat_disable;
uniform float wet = 0.0;
uniform vec3 tone = vec3(1.0);
uniform float card = 0.0;            // in scenes: a white card near the face, so that also dark skin in the shade can be read

void vertex() {
	SPREAD
}

void fragment() {
	vec4 t = texture(colours, UV);
	vec3 c = linear(t.rgb) * tone * 1.12;
	c = mix(vec3(dot(c, vec3(0.30, 0.59, 0.11))), c, 0.86);        // skin is less orange than one thinks
	vec3 base = normalize(facing);
	vec3 n = bumped(vec3(texture(bumps, UV).rg, 1.0), 0.55, true);
	vec3 v = normalize(CAMERA_POSITION_WORLD - world);
	// A shadow on skin is never black: light from the sunny side comes through under it.
	float sun = 0.32 + 0.68 * open_sky(world);
	float open_ = 0.28 + 0.72 * t.a;                  // even under the chin some light comes from the ground
	float d = dot(n, SUN);
	float ds = dot(base, SUN);
	// Red light travels farthest under the skin.
	vec3 wrap = vec3(0.30, 0.17, 0.12);
	vec3 direct = clamp((vec3(mix(ds, d, 0.35), mix(ds, d, 0.75), d) + wrap) / (1.0 + wrap), 0.0, 1.0);
	direct *= 0.80 + 0.20 * direct;
	float closed = smoothstep(0.10, 0.62, open_);
	vec3 soft = around(normalize(mix(n, base, 0.4))) * 1.55;
	// Closed corners are not grey but deep red.
	vec3 ao = pow(vec3(clamp(open_, 0.02, 1.0)), vec3(0.88, 1.04, 1.12));
	vec3 o = c * (SUN_LIGHT * direct * sun * mix(vec3(0.42, 0.30, 0.27), vec3(1.0), closed) + soft * ao + (lamp(world, n, 0.25) + film(n, INV_VIEW_MATRIX, 0.35)) * mix(vec3(0.45, 0.32, 0.28), vec3(1.0), closed));
	const vec3 EYE = vec3(0.30, 0.59, 0.11);
	if (card > 0.0) {
		// The card stands beside the eye and a little above it, so the face keeps its shape: brow, nose and cheek stay lighter than the side.
		vec3 from = normalize(v + INV_VIEW_MATRIX[0].xyz * 0.75 + vec3(0.0, 0.55, 0.0));
		float bright = dot(c, EYE);
		float level = card * mix(0.30, 1.28, smoothstep(0.05, 0.95, dot(mix(n, base, 0.25), from))) * mix(0.55, 1.0, closed) * clamp(bright / 0.16, 0.55, 1.15);
		float miss = level - dot(o, EYE);
		o += mix(c / max(bright, 0.02), vec3(1.0), 0.16) * 0.5 * (miss + sqrt(miss * miss + 0.0006)) * smoothstep(0.003, 0.02, bright);
	}
	// Under black hair nothing shines.
	float bare = smoothstep(0.004, 0.035, dot(c, vec3(0.333)));
	vec3 h = normalize(v + SUN);
	float nh = max(dot(n, h), 0.0);
	float fres = 0.028 + 0.55 * pow(1.0 - max(dot(v, h), 0.0), 5.0);
	float shine = pow(nh, 22.0) * 0.55 + pow(nh, 70.0) * (0.8 + 14.0 * wet);
	o += SUN_LIGHT * sun * shine * fres * step(0.0, d) * closed * bare;
	float edge = pow(1.0 - max(dot(n, v), 0.0), 4.0) * bare;
	o += soft * edge * (0.24 + 0.4 * wet) * open_;
	o += SUN_LIGHT * vec3(1.0, 0.55, 0.35) * sun * edge * smoothstep(-0.45, 0.25, ds) * 0.10 * open_;
	ALBEDO = to_screen(air(o, length(VERTEX)));
}
