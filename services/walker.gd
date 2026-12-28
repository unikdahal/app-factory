class_name Walker
extends RefCounted
## Plays the real app from a file with steps, for test builds only. One line for each ball:
## flick <degrees> <dp> <ms late>    tap <ms late>    leave
## The touches carry their exact times, so a slow emulator plays the same balls as a fast phone.

const FILE := "user://walk.txt"

var steps: Array = []
var _done := {}


static func wanted() -> bool:
	return OS.is_debug_build() and FileAccess.file_exists(FILE)


func open() -> void:
	for line in FileAccess.get_file_as_string(FILE).split("\n", false):
		steps.append(line.split(" ", false))
	print("CC: walk with ", steps.size(), " balls")


func drive(over: OverPlay, now: float) -> void:
	if over.state == OverPlay.State.DONE and over._since() > 1.2:
		# Over review consumes taps outside the two buttons. Hit Play
		# again in HUD coordinates, then convert to device pixels.
		var size := over.hud.size
		var play := Vector2(size.x * 0.75, size.y - 48.0)
		var point := play * DisplayServer.window_get_size().x / maxf(size.x, 1.0)
		over.touch(0, now, point)
		over.touch(1, now + 1.0, point)
		return
	if over.state != OverPlay.State.FLIGHT or _done.has(over.balls_ever) or steps.is_empty():
		return
	var step: PackedStringArray = steps[over.balls_ever % steps.size()]
	if step[0] == "leave":
		_done[over.balls_ever] = true
		return
	var late := float(step[1] if step[0] == "tap" else step[3])
	var start: float = over._release + over._held + over._ball["flight"] * 1000.0 - BallRule.LEAD_MS + late
	if now < start:
		return
	_done[over.balls_ever] = true
	var at := Vector2(over.get_viewport().get_visible_rect().size.x * 0.5, 1500)
	if step[0] == "tap":
		over.touch(0, start - 60.0, at)
		over.touch(1, start, at)
		return
	var a := deg_to_rad(float(step[1]))
	var dir := Vector2(sin(a), -cos(a)) * over.thumb.dp
	over.touch(0, start - 300.0, at)
	over.touch(2, start - 1.0, at)
	for i in 8:
		over.touch(2, start + i * 9.0, at + dir * lerpf(10.0, float(step[2]), i / 7.0))
	over.touch(1, start + 70.0, at + dir * float(step[2]))
