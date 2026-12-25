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
var title: TitlePage
var _match := -1                          # the place in the list, or -1 for practice
var _after := Callable()
var ask: AskCard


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
	title = TitlePage.new()
	title.sounds = sounds
	title.theme = hud.theme
	title.go.connect(_from_title)
	_layer.add_child(title)
	home.talk.connect(func(id: String) -> void: through(talk.bind(id)))
	home.play_match.connect(func(i: int) -> void: through(play_match.bind(i)))
	home.practice.connect(func() -> void: through(practice))
	home.settings.connect(func() -> void: sheet.open())
	story.done.connect(func() -> void:
		through(func() -> void:
			story.visible = false
			var f := _after
			_after = Callable()
			if f.is_valid():
				f.call()))
	done.again.connect(func() -> void: through(play_match.bind(_match, true)))
	done.friend.connect(func() -> void: through(_friend_finishes))
	done.go_on.connect(func() -> void: through(_after_match))
	over.said.connect(func(b: Dictionary) -> void:
		hud.talk(b)
		sounds.speak(b.who, b.text, -12.0))
	over.shot_played.connect(_shot_played)
	if not _direct():
		Career.renew()
	_take_player()
	sheet = Sheet.new()
	sheet.main = self
	_layer.add_child(sheet)
	hud.open_settings.connect(func() -> void:
		# Between the last ball and its result nothing else may open.
		if over.state != OverPlay.State.DONE or (over.plan.is_empty() and not over.opening):
			sheet.open())
	ask = AskCard.new()
	ask.theme = hud.theme
	ask.closed.connect(_play_on)
	_layer.add_child(ask)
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
	elif _without_title():
		_begin(not Career.seen("intro"))
	else:
		over.start_over(_new_seed())
		over.paused = true
		hud.visible = false
		title.open(not Career.seen("intro"))
	if Diag.wanted():
		add_child(Diag.new())
		return
	await RenderingServer.frame_post_draw
	start_ms = Time.get_ticks_msec()
	print("CC: first picture after %d ms, exact touch %s" % [start_ms, Phone.bridge() != null])


## From one place to another: the picture goes dark, everything changes, the picture comes back. Never a hard cut.
func through(f: Callable) -> void:
	if Clock.fixed or DisplayServer.get_name() == "headless":
		f.call()
		return
	if _going:
		return
	_going = true
	if _back != null:
		_back.kill()
	if _curtain == null:
		var layer := CanvasLayer.new()
		layer.layer = 50
		add_child(layer)
		_curtain = ColorRect.new()
		_curtain.color = Color(0.02, 0.03, 0.06)
		_curtain.modulate.a = 0.0
		_curtain.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
		layer.add_child(_curtain)
	_curtain.visible = true
	_curtain.mouse_filter = Control.MOUSE_FILTER_STOP
	var t := create_tween()
	t.tween_property(_curtain, "modulate:a", 1.0, 0.20 * (1.0 - _curtain.modulate.a) + 0.01)
	await t.finished
	f.call()
	# The first picture of a new place may take longer. Nobody sees it.
	for i in 3:
		await get_tree().process_frame
	_going = false
	_curtain.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_back = create_tween()
	_back.tween_property(_curtain, "modulate:a", 0.0, 0.32)
	_back.tween_callback(func() -> void:
		if not _going:
			_curtain.visible = false)


var _curtain: ColorRect
var _going := false
var _back: Tween


## Tests and pictures play the pitch alone, without the story around it.
func _direct() -> bool:
	if Walker.wanted():
		return true
	for a in OS.get_cmdline_user_args():
		if a.begins_with("what=") and not a.begins_with("what=life") and not a.begins_with("what=play"):
			return true
	return false


## Pictures and tests that want one page of the game go straight to it.
func _without_title() -> bool:
	for a in OS.get_cmdline_user_args():
		if a.begins_with("what="):
			return true
	return false


func _from_title(new_career: bool) -> void:
	through(func() -> void:
		title.close()
		_begin(new_career))


func _begin(new_career: bool) -> void:
	if new_career:
		_first_time()
	else:
		over.start_over(_new_seed())
		var owed: Dictionary = Store.fetch("owed", {})
		if not Career.opening_done():
			_first_ball()
		elif not owed.is_empty() and int(owed.i) < Career.matches().size():
			# The game was closed between the match and what the people say to it.
			_match = int(owed.i)
			_last_won = bool(owed.won)
			_after_match()
		else:
			_go_home()


func tell(scene: String, then: Callable, title := {}) -> void:
	_after = then
	hud.visible = false
	home.close()
	story.play(scene, title)


## A new game: the people first, then the one ball that starts it all.
func _first_time() -> void:
	over.start_over(_new_seed())
	tell("intro", _first_ball)


func _first_ball() -> void:
	over.view.cast_match("rafi", "bablu", "")
	stage.leave()
	Hours.set_to("gold")
	hud.visible = true
	_match = -1
	over.opening = true
	over.plan = {}
	over.start_over(_new_seed())


func _go_home(page := "home") -> void:
	hud.visible = false
	Store.save()
	home.open(page)


func _shot_played(name_: String) -> void:
	var first := not _direct() and Career.learn_shot(name_)
	var coins := Shots.worth(name_) if first else 0
	if first:
		Career.earn(coins)
		sounds.play("drum_four", -10.0, 1.2)
	hud.shot(name_, coins)


func _take_player() -> void:
	over.player = Career.player(over.plan)
	var b := Career.bat_for(over.plan)
	over.view.bat.mesh = Things.bat(Color(b.wood), Color(b.tape), Color(b.tape2))


func play_match(i: int, again := false) -> void:
	var m: Dictionary = Career.matches()[i]
	# What they said to an earlier win comes first, if he went on to something else before he heard it.
	for j in i:
		var before: String = Career.matches()[j].id
		if Career.stars(before) > 0 and Career.book().scenes.has(before + "_won") and not Career.seen(before + "_won"):
			_match = j
			tell(before + "_won", play_match.bind(i, again))
			return
	_match = i
	var was := Career.waiting_match()
	if again or int(was.get("i", -1)) != i:
		was = {}
	Store.data.erase("live")
	Store.data.erase("owed")
	var start := func() -> void:
		over.view.cast_match(m.vs, "bablu", m.get("guest", ""), m.get("then", {}).get("who", ""))
		stage.leave()
		home.close()
		sounds.song("")
		Hours.set_to(m.hour)
		hud.visible = true
		over.opening = false
		over.plan = m.duplicate()
		over.plan.lost = Career.lost(m.id) if Career.stars(m.id) == 0 else 0
		over.plan.beats = m.beats.filter(func(b: Dictionary) -> bool: return Career.holds(b.get("if", "")))
		_take_player()
		if was.is_empty():
			over.start_over(_new_seed())
		else:
			over.resume(was)
			_keep_match()
			if over.finished():
				_match_over()
		_show_hint()
	if was.is_empty() and not again and not Career.seen(m.id):
		tell(m.id, start, {"small": Words.say("episode") % (i + 1), "big": m.name})
	else:
		start.call()


## Somebody on the street has something to say.
func talk(id: String) -> void:
	var first := not Career.seen(id)
	for t: Dictionary in Career.book().talks:
		if t.id == id:
			tell(id, func() -> void:
				if first:
					Career.earn(20)
				_go_home("home" if first else "map"), {"small": Career.name_of(t.who), "big": t.title})


func practice() -> void:
	_match = -1
	over.view.cast_match("bablu", "sunny", "")
	stage.leave()
	home.close()
	sounds.song("")
	Hours.set_to(Hours.now if Hours.now != "night" else "gold")
	hud.visible = true
	over.plan = {}
	_take_player()
	over.opening = false
	over.start_over(_new_seed())


## After every ball: the match as it stands. So a call, an empty battery or a closed game takes nothing away.
func _keep_match() -> void:
	if _match >= 0 and not over.plan.is_empty() and not over.opening:
		var was := over.as_it_is()
		was.i = _match
		Store.put("live", was)


func _match_over() -> void:
	Store.data.erase("live")
	var m: Dictionary = Career.matches()[_match]
	var d := Career.judge(m, over.results)
	d.before = Career.step_part()
	d.map = over.results.duplicate()
	d.miles = Career.add_and_reach(d)
	Career.earn(d.coins)
	Career.set_stars(m.id, d.stars)
	if d.won:
		Career.count("wins")
	_last_won = d.won
	if not d.won:
		Career.count_lost(m.id)
	Store.put("owed", {"i": _match, "won": d.won})
	Store.save()
	await get_tree().create_timer(0.7).timeout
	hud.visible = false
	done.show_result(m, d)


var _last_won := false


## What the people say to it. The first win and the first defeat of each match have their own scene.
func _after_match() -> void:
	var m: Dictionary = Career.matches()[_match]
	var scene: String = m.id + ("_won" if _last_won else "_lost")
	var last: bool = _last_won and _match == Career.matches().size() - 1
	var home_ := func(page := "home") -> void:
		Store.data.erase("owed")
		_go_home(page)
	var end := func() -> void:
		tell("end", home_.bind("book"), {"small": Words.say("that_night"), "big": Career.book().book[-1].title})
	if Career.book().scenes.has(scene) and not Career.seen(scene):
		tell(scene, func() -> void:
			if last:
				end.call()
			else:
				home_.call())
	elif last and not Career.seen("end"):
		end.call()
	else:
		home_.call()


## After three defeats a friend may bat the last over. The story goes on; the other stars wait for a better day.
func _friend_finishes() -> void:
	Career.set_stars(Career.matches()[_match].id, 1)
	_last_won = true
	Store.put("owed", {"i": _match, "won": true})
	Store.save()
	_after_match()


## From the settings: leave a match or practice.
func leave_pitch() -> void:
	Hours.film(false)
	hud.replay("")
	over.count_now()
	_keep_match()
	over.plan = {}
	over.opening = false
	over.start_over(_new_seed())
	_go_home()


func take_settings() -> void:
	over.thumb.mode = int(Store.fetch("control", 0))
	over.set_hand(float(Store.fetch("hand", 1.0)))
	over.vibrate = Store.fetch("vibration", true)
	over.calm = Store.fetch("calm", Phone.calm_motion())
	over.aid = Store.fetch("aid", true)
	sounds.on = Store.fetch("sound", true)
	hud.show_easy(over.thumb.mode == Thumb.Mode.EASY)
	hud.board(over)
	_show_hint()


func _show_hint() -> void:
	var text := ""
	if not over.plan.is_empty() and int(over.plan.get("lost", 0)) > 0 and over.results.size() < 2:
		text = Words.say("easier_today") % Career.name_of(over.plan.vs)
	elif over.balls_ever < 5:
		text = Words.say(["how_flick_aid" if over.aid else "how_flick", "how_hold", "how_easy"][over.thumb.mode])
	elif over.balls_ever < 10 and over.aid and over.thumb.mode == Thumb.Mode.FLICK:
		text = Words.say("how_gap")
	elif over.balls_ever < 16 and over.thumb.mode != Thumb.Mode.EASY:
		text = Words.say("how_move")
	hud.hint(text)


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
	if not over.plan.is_empty():               # goals are for matches, not for practice
		Career.count("runs", int(r.runs))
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
	elif not over.plan.is_empty() and over.plan.has("mid") and (over.results.size() >= int(over.plan.mid.ball) or over.total() * 2 >= int(over.plan.need)) and not Career.seen(over.plan.mid.scene):
		var hour: String = over.plan.hour
		tell(over.plan.mid.scene, func() -> void:
			stage.leave()
			Hours.set_to(hour)
			hud.visible = true
			over.go_on())
	if not over.finished():
		_keep_match()
	Store.save()


## For walks on an emulator: is there a picture at all?
func _look_at_myself() -> void:
	# Between two balls the picture is dark on purpose. Look when the next bowler runs in.
	# On a very slow machine the last dark picture may still stand when the shade is already gone, so three in a row have to be light.
	var light := 0
	for i in 600:
		light = light + 1 if hud.shade <= 0.0 and over.state in [OverPlay.State.RUN_UP, OverPlay.State.FLIGHT] else 0
		if light >= 3:
			break
		await get_tree().process_frame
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
				over.count_now()
				if not stage.on and not Store.data.has("owed"):
					_keep_match()
				over.paused = true
				Store.save()
				AudioServer.set_bus_mute(0, true)
		NOTIFICATION_APPLICATION_RESUMED:
			if over != null:
				over.paused = sheet.visible or ask.visible or stage.on or title.visible
				if not over.paused:
					over.again()
				AudioServer.set_bus_mute(0, false)
		NOTIFICATION_WM_GO_BACK_REQUEST:
			if over != null and not _direct():
				_back_key()


## The back key of the phone goes one step back, wherever you are. Only the first page closes the game.
func _back_key() -> void:
	if _going:
		return
	if ask.visible:
		ask.close()
	elif sheet.visible:
		sheet.close()
	elif title.visible:
		_close_game()
	elif story.visible:
		ask.open(Words.say("pause_scene"), Words.say("pause_scene_line"), Words.say("stay_scene"), Words.say("close_game"), _close_game)
	elif done.visible:
		done.go_on.emit()
	elif home.visible:
		if home.page != "home":
			sounds.play("tap", -8.0)
			home.show_page("home")
		else:
			through(func() -> void:
				home.close()
				title.open(false, true))
	elif over.opening:
		over.paused = true
		ask.open(Words.say("leave_first"), Words.say("leave_first_line"), Words.say("stay_match"), Words.say("close_game"), _close_game)
	else:
		over.paused = true
		var match_ := not over.plan.is_empty()
		ask.open(Words.say("leave_match" if match_ else "leave_practice"), Words.say("leave_match_line" if match_ else "leave_practice_line"),
			Words.say("stay_match"), Words.say("leave"), func() -> void: through(func() -> void:
				over.paused = false
				leave_pitch()))


func _play_on() -> void:
	if not stage.on and not title.visible and not home.visible and not story.visible:
		over.paused = false
		over.again()


func _close_game() -> void:
	Store.save()
	get_tree().quit()
