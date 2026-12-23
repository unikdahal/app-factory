extends Node
## Starts the game. In milestone 1 this is one street, one over after the other.

var over: OverPlay
var hud: Hud
var sounds: Sounds
var sheet: Sheet
var _layer: CanvasLayer
var start_ms := 0
var walker: Walker
var stage: Stage
var story: Story
var home: Home
var done: MatchDone
var _match := -1                          # the place in the list, or -1 for practice
var _after := Callable()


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
	stage = Stage.new()
	stage.over = over
	add_child(stage)
	home = Home.new()
	home.stage = stage
	home.sounds = sounds
	home.theme = hud.theme
	_layer.add_child(home)
	story = Story.new()
	story.stage = stage
	story.sounds = sounds
	story.theme = hud.theme
	_layer.add_child(story)
	done = MatchDone.new()
	done.sounds = sounds
	done.theme = hud.theme
	_layer.add_child(done)
	home.play_match.connect(play_match)
	home.practice.connect(practice)
	home.settings.connect(func() -> void: sheet.open())
	story.done.connect(func() -> void:
		var f := _after
		_after = Callable()
		if f.is_valid():
			f.call())
	done.again.connect(func() -> void: play_match(_match, true))
	done.go_on.connect(_after_match)
	_take_player()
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
	over.log_ = Store.fetch("log", [])
	over.ball_done.connect(_ball_done)
	_show_hint()
	if Walker.wanted():
		walker = Walker.new()
		walker.open()
		over.driver = walker.drive
	over.told = not _direct()
	if _direct():
		over.opening = over.balls_ever == 0
		over.start_over(_new_seed())
	elif not Career.seen("intro"):
		_first_time()
	else:
		over.start_over(_new_seed())
		_go_home()
	if Diag.wanted():
		add_child(Diag.new())
		return
	await RenderingServer.frame_post_draw
	start_ms = Time.get_ticks_msec()
	print("CC: first picture after %d ms, exact touch %s" % [start_ms, Phone.bridge() != null])


## Tests and pictures play the pitch alone, without the story around it.
func _direct() -> bool:
	if Walker.wanted():
		return true
	for a in OS.get_cmdline_user_args():
		if a.begins_with("what=") and not a.begins_with("what=life"):
			return true
	return false


func tell(scene: String, then: Callable) -> void:
	_after = then
	hud.visible = false
	home.close()
	story.play(scene)


## A new game: the people first, then the one ball that starts it all.
func _first_time() -> void:
	over.start_over(_new_seed())
	tell("intro", func() -> void:
		stage.leave()
		hud.visible = true
		_match = -1
		over.opening = true
		over.plan = {}
		over.start_over(_new_seed()))


func _go_home(page := "home") -> void:
	hud.visible = false
	Store.save()
	home.open(page)


func _take_player() -> void:
	over.player = Career.player()
	var b := Career.bat()
	over.view.bat.mesh = Things.bat(Color(b.wood), Color(b.tape), Color(b.tape2))


func play_match(i: int, again := false) -> void:
	var m: Dictionary = Career.matches()[i]
	_match = i
	var start := func() -> void:
		stage.leave()
		home.close()
		hud.visible = true
		_take_player()
		over.opening = false
		over.plan = m
		over.start_over(_new_seed())
	if not again and not Career.seen(m.id):
		tell(m.id, start)
	else:
		start.call()


func practice() -> void:
	_match = -1
	stage.leave()
	home.close()
	hud.visible = true
	_take_player()
	over.plan = {}
	over.opening = false
	over.start_over(_new_seed())


func _match_over() -> void:
	var m: Dictionary = Career.matches()[_match]
	var d := Career.judge(m, over.results)
	Career.earn(d.coins)
	Career.set_stars(m.id, d.stars)
	if d.won:
		Career.count("wins")
	_last_won = d.won
	Store.save()
	await get_tree().create_timer(0.7).timeout
	hud.visible = false
	done.show_result(m, d)


var _last_won := false


func _after_match() -> void:
	var m: Dictionary = Career.matches()[_match]
	var scene: String = m.id + "_won"
	if _last_won and Career.book().scenes.has(scene) and not Career.seen(scene):
		tell(scene, _go_home)
	else:
		_go_home()


## From the settings: leave a match or practice.
func leave_pitch() -> void:
	over.plan = {}
	over.opening = false
	over.start_over(_new_seed())
	_go_home()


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
	if walker != null and over.balls_ever in [1, 3, 5]:
		_look_at_myself()
	Career.count("fours", int(r.four))
	Career.count("perfect", int(r.contact == BallRule.Contact.PERFECT))
	Store.put("log", over.log_)
	Store.put("balls", over.balls_ever)
	Store.put("fit", over.fit.save())
	_show_hint()
	if over.finished():
		if not over.plan.is_empty():
			_match_over()
		elif over.opening and not _direct():
			_opening_over()
		else:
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


func _opening_over() -> void:
	var won := over.total() >= 4
	await get_tree().create_timer(1.6).timeout
	over.opening = false
	Career.earn(50)
	tell("intro_won" if won else "intro_lost", _go_home)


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
