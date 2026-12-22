extends Node
## Starts the game. In milestone 1 this is one street, one over after the other.

var over: OverPlay
var hud: Hud
var sounds: Sounds
var sheet: Sheet
var _layer: CanvasLayer
var start_ms := 0
var walker: Walker


func _ready() -> void:
	Input.use_accumulated_input = false
	Store.open()
	sounds = Sounds.new()
	sounds.on = Store.fetch("sound", true)
	add_child(sounds)
	_layer = CanvasLayer.new()
	hud = Hud.new()
	hud.theme = Ui.theme()
	over = OverPlay.new()
	over.hud = hud
	over.sounds = sounds
	add_child(over)
	_layer.add_child(hud)
	add_child(_layer)
	sheet = Sheet.new()
	sheet.main = self
	_layer.add_child(sheet)
	hud.open_settings.connect(sheet.open)
	over.thumb.dp = Phone.dp()
	take_settings()
	over.fit.open(Store.fetch("fit", {}))
	over.best = int(Store.fetch("best", 0))
	over.over_no = int(Store.fetch("overs", 0)) + 1
	over.balls_ever = int(Store.fetch("balls", 0))
	over.opening = over.balls_ever == 0
	over.ball_done.connect(_ball_done)
	_show_hint()
	if Walker.wanted():
		walker = Walker.new()
		walker.open()
		over.driver = walker.drive
	over.start_over(_new_seed())
	if Diag.wanted():
		add_child(Diag.new())
		return
	await RenderingServer.frame_post_draw
	start_ms = Time.get_ticks_msec()
	print("CC: first picture after %d ms, exact touch %s" % [start_ms, Phone.bridge() != null])


func take_settings() -> void:
	over.thumb.mode = int(Store.fetch("control", 0))
	over.set_hand(float(Store.fetch("hand", 1.0)))
	over.vibrate = Store.fetch("vibration", true)
	over.calm = Store.fetch("calm", Phone.calm_motion())
	sounds.on = Store.fetch("sound", true)
	hud.show_easy(over.thumb.mode == Thumb.Mode.EASY)
	hud.board(over)
	_show_hint()


func _show_hint() -> void:
	hud.hint(Words.say(["how_flick", "how_hold", "how_easy"][over.thumb.mode]) if over.balls_ever < 5 else "")


func _new_seed() -> int:
	return Dice.mix(int(Time.get_unix_time_from_system()), over.over_no)


func _ball_done(r: Dictionary) -> void:
	if r.is_empty():
		_next_over()
		return
	if OS.is_debug_build():
		print("CC: ball %d stroke %d t %.0f contact %d runs %d out %d" % [over.balls_ever, r.touch.stroke, r.t, r.contact, r.runs, r.out])
	if walker != null and over.balls_ever in [2, 5]:
		_look_at_myself()
	Store.put("balls", over.balls_ever)
	Store.put("fit", over.fit.save())
	_show_hint()
	if over.results.size() >= over.needed():
		_end_of_over()
	Store.save()


## For walks on an emulator: is there a picture at all?
func _look_at_myself() -> void:
	await RenderingServer.frame_post_draw
	var img := get_viewport().get_texture().get_image()
	img.resize(27, 60, Image.INTERPOLATE_BILINEAR)
	var sum := 0.0
	for y in 60:
		for x in 27:
			sum += img.get_pixel(x, y).get_luminance()
	print("CC: picture mean %d, wall %s, ground %s, sky %s" % [int(100.0 * sum / 1620.0), img.get_pixel(3, 1), img.get_pixel(13, 55), img.get_pixel(13, 12)])


func _end_of_over() -> void:
	var n := over.total()
	if over.opening:
		hud.say(Words.say("again"))
		hud.summary({"title": Words.say("you_won" if n >= 4 else "so_close"), "line": Words.say("runs_one" if n == 1 else "runs") % n, "button": Words.say("play_again")})
		return
	var line: String = Words.say("best") % over.best
	if n > over.best:
		over.best = n
		Store.put("best", n)
		line = Words.say("new_best")
	elif n < over.best:
		line = Words.say("short_of") % (over.best - n)
	Store.put("overs", over.over_no)
	over.fit.settle(22.0)
	hud.summary({"title": Words.say("runs_one" if n == 1 else "runs") % n, "line": line, "button": Words.say("play_again")})


func _next_over() -> void:
	if over.opening:
		over.opening = false
	else:
		over.over_no += 1
	over.start_over(_new_seed())


func _unhandled_input(event: InputEvent) -> void:
	# On a phone the exact times come through the bridge. Everywhere else this has to do.
	if Phone.bridge() != null:
		return
	var now := Phone.now_ms()
	if event is InputEventScreenTouch and event.index == 0:
		over.touch(0 if event.pressed else 1, now, _pixels(event.position))
	elif event is InputEventScreenDrag and event.index == 0:
		over.touch(2, now, _pixels(event.position))


## From page units to pixels of the glass.
func _pixels(p: Vector2) -> Vector2:
	return get_viewport().get_final_transform() * p


func _notification(what: int) -> void:
	match what:
		NOTIFICATION_APPLICATION_PAUSED, NOTIFICATION_WM_CLOSE_REQUEST:
			if over != null:
				over.paused = true
				Store.save()
				AudioServer.set_bus_mute(0, true)
		NOTIFICATION_APPLICATION_RESUMED:
			if over != null:
				over.paused = sheet.visible
				over.again()
				AudioServer.set_bus_mute(0, false)
		NOTIFICATION_WM_GO_BACK_REQUEST:
			if sheet.visible:
				sheet.close()
			else:
				Store.save()
				get_tree().quit()
