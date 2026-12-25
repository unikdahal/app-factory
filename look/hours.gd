class_name Hours
## The hour of the day. One street, seven kinds of light.

## sun, sky from above, sky from the sides, light from the ground, air, tint of the worked-out light, sky picture,
## [air, night, wet, exposure]
const ALL := {
	"day": [Vector3(3.15, 2.52, 1.78), Vector3(0.50, 0.64, 0.96), Vector3(0.80, 0.78, 0.80), Vector3(0.62, 0.47, 0.32), Vector3(0.72, 0.70, 0.70), Vector3(0.90, 1.16, 1.60), Vector3(1.0, 1.0, 1.0), Vector4(0.85, 0.0, 0.0, 1.0)],
	"morning": [Vector3(2.75, 2.42, 1.98), Vector3(0.56, 0.70, 0.95), Vector3(0.92, 0.90, 0.90), Vector3(0.58, 0.49, 0.38), Vector3(0.90, 0.90, 0.90), Vector3(1.02, 1.36, 1.86), Vector3(1.06, 1.05, 1.02), Vector4(1.35, 0.0, 0.0, 0.98)],
	"gold": [Vector3(3.30, 2.14, 1.16), Vector3(0.44, 0.50, 0.78), Vector3(0.90, 0.70, 0.60), Vector3(0.62, 0.42, 0.28), Vector3(0.90, 0.62, 0.46), Vector3(1.0, 1.02, 1.08), Vector3(1.12, 0.88, 0.70), Vector4(1.25, 0.08, 0.0, 1.0)],
	"dusk": [Vector3(0.52, 0.37, 0.38), Vector3(0.26, 0.29, 0.54), Vector3(0.46, 0.41, 0.53), Vector3(0.20, 0.17, 0.19), Vector3(0.44, 0.32, 0.35), Vector3(0.52, 0.57, 0.92), Vector3(0.68, 0.56, 0.63), Vector4(1.8, 0.55, 0.0, 1.28)],
	"night": [Vector3(0.12, 0.17, 0.33), Vector3(0.055, 0.080, 0.19), Vector3(0.060, 0.075, 0.150), Vector3(0.040, 0.040, 0.060), Vector3(0.050, 0.065, 0.130), Vector3(0.090, 0.150, 0.420), Vector3(0.13, 0.17, 0.33), Vector4(1.2, 1.0, 0.0, 1.55)],
	"rain": [Vector3(0.42, 0.42, 0.42), Vector3(0.62, 0.68, 0.76), Vector3(0.66, 0.70, 0.76), Vector3(0.36, 0.32, 0.29), Vector3(0.56, 0.60, 0.65), Vector3(0.80, 1.14, 1.72), Vector3(0.74, 0.79, 0.86), Vector4(2.2, 0.22, 1.0, 1.05)],
}
## How much soft light the faces get in a scene.
const FILM := {"day": Vector3(0.27, 0.26, 0.26), "morning": Vector3(0.25, 0.25, 0.25), "gold": Vector3(0.38, 0.32, 0.27), "dusk": Vector3(0.62, 0.47, 0.40), "night": Vector3(0.46, 0.40, 0.36), "rain": Vector3(0.40, 0.42, 0.44)}
const NAMES := ["hour_sun", "hour_up", "hour_side", "hour_back", "hour_haze", "hour_clear", "sky_tint", "hour_air"]
static var now := "day"
static var _scene := false
static var power := true                  # without it no window and no street lamp is lit


static func set_to(hour: String) -> void:
	now = hour if ALL.has(hour) else "day"
	var h: Array = ALL[now]
	for i in NAMES.size():
		RenderingServer.global_shader_parameter_set(NAMES[i], h[i])
	if not power:
		RenderingServer.global_shader_parameter_set("hour_air", h[7] * Vector4(1.0, 0.0, 1.0, 1.0))
	film(_scene)


## A lamp hangs near the people when it is dark. Zero turns it off.
static func lamp(at: Vector3, light := Vector3()) -> void:
	RenderingServer.global_shader_parameter_set("lamp_at", at)
	RenderingServer.global_shader_parameter_set("lamp_light", light)


## Soft light on people while a scene plays. On the pitch there is less of it, just so much that nobody is only a dark shape.
## `much`: a replay looks at him also from the dark side, there a reflector helps.
static func film(yes: bool, much := 1.0) -> void:
	_scene = yes
	RenderingServer.global_shader_parameter_set("film_light", FILM[now] * (much if yes else 0.95))
