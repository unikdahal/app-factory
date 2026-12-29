class_name Hours
## The hour of the day. One street, seven kinds of light.

## sun, sky from above, sky from the sides, light from the ground, air, tint of the worked-out light, sky picture,
## [air, night, wet, exposure]
const ALL := {
	"day": [Vector3(3.10, 2.86, 2.44), Vector3(0.36, 0.48, 0.76), Vector3(0.66, 0.72, 0.80), Vector3(0.52, 0.43, 0.33), Vector3(0.80, 0.90, 1.04), Vector3(1.0, 1.0, 1.0), Vector3(1.0, 1.0, 1.0), Vector4(0.42, 0.0, 0.0, 1.10)],
	"morning": [Vector3(2.70, 2.34, 1.82), Vector3(0.44, 0.54, 0.76), Vector3(0.78, 0.80, 0.82), Vector3(0.50, 0.43, 0.35), Vector3(0.80, 0.82, 0.84), Vector3(1.10, 1.08, 1.04), Vector3(1.02, 1.01, 0.98), Vector4(0.75, 0.0, 0.0, 1.10)],
	"gold": [Vector3(3.00, 2.06, 1.22), Vector3(0.40, 0.44, 0.64), Vector3(0.80, 0.68, 0.62), Vector3(0.54, 0.40, 0.29), Vector3(0.82, 0.66, 0.54), Vector3(1.04, 0.92, 0.82), Vector3(1.16, 1.00, 0.86), Vector4(0.75, 0.08, 0.0, 1.08)],
	"dusk": [Vector3(0.78, 0.50, 0.30), Vector3(0.24, 0.31, 0.54), Vector3(0.40, 0.42, 0.52), Vector3(0.20, 0.18, 0.17), Vector3(0.40, 0.36, 0.42), Vector3(0.62, 0.64, 0.76), Vector3(0.74, 0.70, 0.86), Vector4(1.1, 0.50, 0.0, 1.38)],
	"night": [Vector3(0.12, 0.17, 0.31), Vector3(0.055, 0.080, 0.17), Vector3(0.060, 0.075, 0.135), Vector3(0.038, 0.040, 0.056), Vector3(0.040, 0.054, 0.100), Vector3(0.105, 0.135, 0.230), Vector3(0.12, 0.15, 0.27), Vector4(1.2, 1.0, 0.0, 1.65)],
	"rain": [Vector3(0.30, 0.31, 0.32), Vector3(0.60, 0.65, 0.72), Vector3(0.62, 0.66, 0.70), Vector3(0.32, 0.30, 0.28), Vector3(0.52, 0.55, 0.58), Vector3(1.02, 1.00, 0.98), Vector3(0.86, 0.88, 0.90), Vector4(1.6, 0.22, 1.0, 1.22)],
}
const SKIES := {"gold": "evening", "dusk": "evening", "rain": "rain"}
## How much soft light the faces get in a scene.
const FILM := {"day": Vector3(0.27, 0.26, 0.26), "morning": Vector3(0.25, 0.25, 0.25), "gold": Vector3(0.38, 0.32, 0.27), "dusk": Vector3(0.62, 0.47, 0.40), "night": Vector3(0.46, 0.40, 0.36), "rain": Vector3(0.40, 0.42, 0.44)}
const NAMES := ["hour_sun", "hour_up", "hour_side", "hour_back", "hour_haze", "hour_clear", "sky_tint", "hour_air"]
static var now := "day"
static var _scene := false
static var power := true                  # without it no window and no street lamp is lit


## What the ground throws back: sand is warm, a lawn is green.
static var floor_tint := Vector3.ONE


static var dome: ShaderMaterial           # the sky; its photograph changes with the hour


static func set_to(hour: String) -> void:
	now = hour if ALL.has(hour) else "day"
	if dome != null:
		dome.set_shader_parameter("dome", load("res://look/baked/sky_%s.webp" % SKIES.get(now, "day")))
	var h: Array = ALL[now]
	for i in NAMES.size():
		RenderingServer.global_shader_parameter_set(NAMES[i], h[i] if NAMES[i] != "hour_back" else h[i] * floor_tint)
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


## A warm key against cooler, softer shadows for the last ball of the opener.
## The next scene restores its own complete lighting preset in set_to().
static func opening_light() -> void:
	RenderingServer.global_shader_parameter_set("hour_sun", Vector3(3.35, 2.32, 1.49))
	RenderingServer.global_shader_parameter_set("hour_up", Vector3(0.32, 0.46, 0.80))
	RenderingServer.global_shader_parameter_set("hour_side", Vector3(0.49, 0.52, 0.66))
	RenderingServer.global_shader_parameter_set("hour_back", Vector3(0.32, 0.32, 0.36))
	RenderingServer.global_shader_parameter_set("hour_clear", Vector3(0.88, 0.86, 0.89))
	RenderingServer.global_shader_parameter_set("hour_haze", Vector3(0.78, 0.71, 0.69))
	RenderingServer.global_shader_parameter_set("hour_air", Vector4(1.48, 0.055, 0.0, 1.04))
