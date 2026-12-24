#include "res://look/shaders/light.gdshaderinc"
varying highp vec3 world;
varying vec3 facing;
varying vec3 along;
varying vec3 across;

#define SPREAD world = (MODEL_MATRIX * vec4(VERTEX, 1.0)).xyz; facing = mat3(MODEL_MATRIX) * NORMAL; along = mat3(MODEL_MATRIX) * TANGENT; across = mat3(MODEL_MATRIX) * BINORMAL;

vec3 bumped(vec3 s, float strength, bool front) {
	s = s * 2.0 - 1.0;
	vec3 n = normalize(facing) * (front ? 1.0 : -1.0);
	// Where the picture of the skin has no direction there is no bump. Without this such a point is a black hole.
	vec3 a = along / max(length(along), 0.001);
	vec3 b = across / max(length(across), 0.001);
	return normalize(n * max(s.z, 0.25) + (a * s.x + b * s.y) * strength);
}
