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
var players: PlayersPage


func _ready() -> void:
	Input.use_accumulated_input = false
	Store.open()
	Words.take(Store.fetch("language", "en"))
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
	done.stage = stage
	done.theme = hud.theme
	_layer.add_child(done)
	title = TitlePage.new()
	title.sounds = sounds
	title.theme = hud.theme
	title.go.connect(_from_title)
	_layer.add_child(title)
	home.talk.connect(func(id: String) -> void: through(talk.bind(id)))
	home.play_match.connect(func(i: int) -> void: through(play_match.bind(i)))
	home.read.connect(func(i: int) -> void: through(read_again.bind(i)))
	home.practice.connect(func() -> void: through(practice))
	home.settings.connect(func() -> void: sheet.open())
	home.try_bat.connect(func(b: Dictionary) -> void: through(func() -> void:
		_trying = b
		practice()))
	home.drill.connect(func(kind: String) -> void: through(func() -> void:
		over.start_drill(kind)
		practice()))
	home.try_shot.connect(func(name_: String) -> void: through(func() -> void:
		over.start_drill("shot")
		over.drill.shot = name_
		practice()))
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
	hud.skip_lesson.connect(_lesson_done)
	hud.leave_drill.connect(func() -> void: through(func() -> void:
		var train: bool = not over.drill.is_empty() and over.drill.kind != "repeat"
		leave_pitch()
		if train:
			home._side_train = 0
			home.show_page("train")))
	hud.share_picture.connect(func() -> void:
		hud.visible = false
		await RenderingServer.frame_post_draw
		var png := get_viewport().get_texture().get_image().save_png_to_buffer()
		hud.visible = true
		if not Phone.share_picture(png, Words.say("look_send")):
			hud.say(Words.say("look_cant")))
	# Every button can be felt.
	get_tree().node_added.connect(func(n: Node) -> void:
		if n is BaseButton:
			n.button_down.connect(func() -> void:
				if over.vibrate:
					Phone.tick(0)))
	hud.open_settings.connect(func() -> void:
		if can_stop():
			sheet.open())
	ask = AskCard.new()
	ask.theme = hud.theme
	ask.closed.connect(_play_on)
	_layer.add_child(ask)
	players = PlayersPage.new()
	players.theme = hud.theme
	players.ask = ask
	players.chosen.connect(func() -> void:
		Words.take(Store.fetch("language", "en"))
		get_tree().reload_current_scene())
	_layer.add_child(players)
	_layer.move_child(ask, -1)
	title.players.connect(players.open)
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
	over.view.go("street")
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
	if title.visible and DisplayServer.get_name() != "headless":
		start_ms = await over.view.prepare_title(title)
	if Tour.wanted():
		add_child(Tour.new())
		return
	if OS.has_feature("chapter2") and Career.opened() < 2 and not Career.seen("intro") and Store.lost == "":
		# The test version of chapter 2 begins there, if one likes.
		ask.open("Test version", "Go straight to chapter 2? The street is then won, with two stars for each part.", "Play from the street", "Go to chapter 2", func() -> void:
			Career.jump_to_school()
			get_tree().reload_current_scene())
	if Store.lost != "":
		_cannot_read()
	elif Store.rescued != "":
		ask.open(Words.say("rescued"), Words.say("rescued_line") % Store.rescued, Words.say("fine"), "", Callable())
	await RenderingServer.frame_post_draw
	if start_ms == 0:
		start_ms = Time.get_ticks_msec()
	_try_phone()
	print("CC: first picture after %d ms, exact touch %s" % [start_ms, Phone.bridge() != null])


## No copy of the career can be read, or a newer game wrote it. Nothing begins from zero without a word.
func _cannot_read() -> void:
	if Store.lost == "newer":
		ask.open(Words.say("newer_save"), Words.say("newer_save_line"), Words.say("close_game"), "", Callable())
		ask.closed.connect(get_tree().quit, CONNECT_ONE_SHOT)
		return
	ask.open(Words.say("lost_save"), Words.say("lost_save_line"), Words.say("read_once_more"), Words.say("begin_again"), func() -> void:
		Store.begin_again()
		get_tree().reload_current_scene())
	ask.closed.connect(func() -> void: get_tree().reload_current_scene(), CONNECT_ONE_SHOT)


## While the title stands there, the street is drawn behind it. How long that takes says how much this phone can do: one of four levels,
## kept for the next start.
func _try_phone() -> void:
	if Clock.fixed or DisplayServer.get_name() == "headless" or _direct():
		return
	var level := int(Store.fetch("light", -1))
	if level < 0 and title.visible:
		for i in 12:
			await get_tree().process_frame
		var from := Time.get_ticks_usec()
		var n := 0
		while n < 40 and title.visible:
			await get_tree().process_frame
			n += 1
		if n >= 20:
			var one := (Time.get_ticks_usec() - from) / 1000.0 / n
			level = 0 if one < 19.0 else 1 if one < 25.0 else 2 if one < 38.0 else 3
			Store.put("light", level)
	if level > over.step_down:
		over.lighter(level)


## A page on which nothing moves needs only half the pictures. That keeps the phone cool.
var _still_for := 0.0


func _process(dt: float) -> void:
	if Clock.fixed or DisplayServer.get_name() == "headless":
		return
	_still_for += dt
	var quiet: bool = _still_for > 2.5 and (sheet.visible or players.visible or (home.visible and home.page != "home" and home._film == ""))
	Engine.max_fps = 30 if quiet else 0


func _input(e: InputEvent) -> void:
	if e is InputEventScreenTouch or e is InputEventScreenDrag or e is InputEventMouseButton:
		_still_for = 0.0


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
		elif not owed.is_empty() and int(owed.get("chapter", 0)) == Career.chapter() and int(owed.i) < Career.matches().size():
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
	stage.leave()
	over.view.cast_match("rafi", "bablu", "")
	Hours.set_to("gold")
	Hours.opening_light()
	hud.visible = true
	_match = -1
	over.opening = true
	over.plan = {}
	over.start_over(_new_seed())


## Between the last ball and its result, and after the opening ball, nothing else may open.
func can_stop() -> bool:
	if _going or done.visible:
		return false
	return over.state != OverPlay.State.DONE or (over.plan.is_empty() and not over.opening and _match < 0 and not _after_first)


var _after_first := false


func _go_home(page := "home") -> void:
	hud.visible = false
	Store.save()
	home.open(page)


func _shot_played(name_: String) -> void:
	var first := not _direct() and Career.learn_shot(name_)
	var coins := Shots.worth(name_) if first else 0
	if first:
		Career.earn(coins, Words.say("shot_" + name_))
		Career.count("new_shot")
		sounds.play("drum_four", -10.0, 1.2)
	if not _direct() and not over.plan.is_empty():
		Career.count_shot(name_, over._result)
	hud.shot(name_, coins)


func _take_player() -> void:
	over.player = Career.player(over.plan)
	var b: Dictionary = _trying if not _trying.is_empty() and over.plan.is_empty() else Career.bat_for(over.plan)
	if not _trying.is_empty() and over.plan.is_empty():
		over.player = {"timing": maxf(0.0, Career.skill("timing") * 0.05 + b.timing), "power": maxf(0.0, Career.skill("power") * 0.05 + b.power), "placing": Career.skill("placing") * 0.05}
	over.view.bat.mesh = Career.mesh_of(b)
	over.bat_tone = float(b.get("tone", 1.0))
	over.bat_way = float(b.get("way", 1.0))
	over.bat_door = b.id == "door"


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
		if not was.is_empty() and Career.stars(Career.matches()[int(was.i)].id) == 0:
			Career.count_lost(Career.matches()[int(was.i)].id)            # a match thrown away is a match lost
		was = {}
	Store.data.erase("live")
	Store.data.erase("owed")
	var start := func() -> void:
		if i == 0 and Career.chapter() == 0 and was.is_empty() and not Store.fetch("lesson", false) and not Clock.fixed and walker == null and not _direct():
			_lesson(play_match.bind(i, true))
			return
		stage.leave()
		over.view.cast_match(m.vs, m.get("runs", "bablu"), m.get("guest", ""), m.get("then", {}).get("who", ""), Career.field_of(m).size(), m)
		home.close()
		sounds.song("")
		Hours.set_to(m.hour)
		hud.visible = true
		over.opening = false
		over.plan = m.duplicate()
		over.plan.lost = Career.lost(m.id) if Career.stars(m.id) == 0 else 0
		over.plan.hard = Career.stars(m.id) == 3
		if m.get("guest", "") in ["father", "all"] and Career.trusts("father"):
			over.plan.outs = int(m.outs) + 1
		if was.has("need"):
			over.plan.need = int(was.need)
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
		# The last question of the street stands over its last part.
		var card := {"small": Words.say("episode") % (i + 1), "big": m.name, "line": m.tease if i == Career.matches().size() - 1 and Career.chapter() == 0 else ""}
		if i == 0 and not Career.seen(Career.first_scene()) and Career.chapter() > 0:
			# A new chapter: first the bus, then the first morning.
			tell(Career.first_scene(), func() -> void: tell(m.id, start, card), {"small": Words.say("chapter_n") % (Career.chapter() + 1), "big": Career.book().title, "line": Words.say("chapter_line_%d" % (Career.chapter() + 1))})
			return
		tell(m.id, start, card)
	else:
		start.call()


## Before the first match of all: four balls from Bablu, four touches.
func _lesson(then: Callable) -> void:
	_after_lesson = then
	_match = -1
	stage.leave()
	home.close()
	sounds.song("")
	over.view.cast_match("bablu", "sunny", "")
	Hours.set_to("day")
	over.plan = {}
	over.opening = false
	over.start_lesson()
	hud.visible = true
	hud.show_skip(true)
	over.start_over(_new_seed())
	_show_hint()


func _lesson_done() -> void:
	if not _after_lesson.is_valid():
		return
	var then := _after_lesson
	_after_lesson = Callable()
	hud.show_skip(false)
	Store.put("lesson", true)
	Store.save()
	over.end_drill()
	through(then)


var _after_lesson := Callable()


## The two scenes of a part, to be read once more. Nothing in them counts now.
func read_again(i: int) -> void:
	var m: Dictionary = Career.matches()[i]
	tell(m.id, func() -> void:
		tell(m.id + "_won", _go_home.bind("map")), {"small": Words.say("episode") % (i + 1), "big": m.name})


## Somebody on the street has something to say.
func talk(id: String) -> void:
	var first := not Career.seen(id)
	for t: Dictionary in Career.book().talks:
		if t.id == id:
			tell(id, func() -> void:
				if first:
					Career.earn(20, Words.say("listened") % Career.name_of(t.who))
				_go_home("home" if first else "map"), {"small": Career.name_of(t.who), "big": t.title})


var _trying := {}                         # a bat from the shop, for three balls


func practice() -> void:
	_match = -1
	if not _trying.is_empty():
		over.drill = {"kind": "try", "balls": 3, "points": 0}
	stage.leave()
	over.view.cast_match("bablu", "sunny", "")
	home.close()
	sounds.song("")
	var hour: String = Store.fetch("practice_hour", "") if Career.all_stars() >= 18 else ""
	Hours.set_to(hour if hour != "" else Hours.now if Hours.now != "night" else "gold")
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
		was.chapter = Career.chapter()
		was.need = int(over.plan.need)
		Store.put("live", was)


func _match_over() -> void:
	Store.data.erase("live")
	var m: Dictionary = Career.matches()[_match].duplicate()
	m.need = int(over.plan.need)
	var d := Career.judge(m, over.results, over.wides)
	d.before = Career.step_part()
	d.map = over.results.duplicate()
	d.miles = Career.add_and_reach(d)
	if not d.miles.is_empty():
		var extra := 0
		for x: Array in d.miles:
			extra += int(x[2])
		d.pay.append(["miles", extra])
	Career.earn(d.coins, m.name)
	Career.set_stars(m.id, d.stars)
	if d.gold:
		var g: Array = Store.fetch("gold", [])
		g.append(m.id)
		Store.put("gold", g)
	Career.count_match(d, m)
	Career.keep_innings(m, d)
	_last_won = d.won
	if not d.won:
		Career.count_lost(m.id)
	Store.put("owed", {"i": _match, "won": d.won, "chapter": Career.chapter()})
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
		var last_ := Career.ending()
		var small: String = Words.say("that_night")
		if last_.size() > 1:
			tell(last_[0], func() -> void: tell(last_[1], home_.bind("book"), {"small": Words.say("two_weeks"), "big": Career.book().book[-1].title}), {"small": small, "big": Words.say("after_final")})
		else:
			tell(last_[0], func() -> void:
				if Career.chapter() == 0 and Career.opened() > 1:
					# The street is told. The bus of the school stands at the corner.
					Store.data.erase("owed")
					Career.turn_to(1)
				home_.call(), {"small": small, "big": Career.book().book[-1].title})
	if Career.book().scenes.has(scene) and not Career.seen(scene):
		tell(scene, func() -> void:
			if last:
				end.call()
			else:
				home_.call())
	elif last and not Career.seen(Career.ending()[-1]):
		end.call()
	else:
		home_.call()


## After three defeats a friend may bat the last over. The story goes on; the other stars wait for a better day.
func _friend_finishes() -> void:
	var m: Dictionary = Career.matches()[_match]
	# Bablu bats: three balls that everybody can watch.
	stage.leave()
	hud.visible = true
	if Career.chapter() == 0:
		over.view.cast_match(m.vs, "you", m.get("guest", ""))          # you run with him
		over.view.who_bats("bablu")
	else:
		# At the school your partner makes the last runs, and you stand at the other end and watch.
		over.view.cast_match(m.vs, m.runs, m.get("guest", ""), "", 9, m)
		over.view.changes_ends()
	Hours.set_to(m.hour)
	over.plan = m.duplicate()
	over.plan.merge({"need": 10, "balls": 3, "outs": 9, "beats": [], "lost": 4, "bablu": true, "goal": ["fours", 9], "call": "", "feet": "", "short": 0.0, "tell": ""}, true)
	over.plan.erase("mid")
	var w := Walker.new()
	w.steps = [["flick", "-20", "84", "0"], ["flick", "16", "84", "0"], ["flick", "-6", "150", "0"]]
	var seed_ := 0
	for s in 600:
		if _bablu_makes(s, w.steps) >= 10:
			seed_ = s
			break
	over.balls_ever = over.balls_ever / 3 * 3
	over.driver = w.drive
	over.start_over(seed_)


func _bablu_makes(s: int, steps: Array) -> int:
	var g := Career.ground_of(over.plan)
	var n := 0
	for i in 3:
		var b := BallRule.bowl(g, g.level, Career.bowls(over.plan, i).kinds, Dice.mix(s, i))
		var step: Array = steps[i]
		var r := BallRule.play(b, {"stroke": BallRule.stroke_of(float(step[2])), "angle": float(step[1]), "start_ms": b["flight"] * 1000.0 - BallRule.LEAD_MS}, over.player, g, over.field)
		if r.out != BallRule.Out.NO:
			return 0
		n += int(r.runs)
	return n


func _bablu_done() -> void:
	over.driver = Callable()
	if Career.chapter() > 0:
		over.view.changes_ends(false)
	else:
		over.view.who_bats("you")
	Career.set_stars(Career.matches()[_match].id, 1)
	_last_won = true
	Store.put("owed", {"i": _match, "won": true, "chapter": Career.chapter()})
	Store.save()
	_after_match()


## From the settings: leave a match or practice.
func leave_pitch() -> void:
	Hours.film(false)
	hud.replay("")
	over.count_now()
	if over.plan.get("bablu", false):
		_bablu_done()
		over.plan = {}
		_after_match()
		return
	_keep_match()
	over.plan = {}
	over.end_drill()
	hud.show_skip(false)
	_after_lesson = Callable()
	_trying = {}
	over.opening = false
	over.start_over(_new_seed())
	_go_home()


func take_settings() -> void:
	over.thumb.mode = int(Store.fetch("control", 0))
	over.set_hand(float(Store.fetch("hand", 1.0)))
	over.vibrate = Store.fetch("vibration", true)
	over.calm = Store.fetch("calm", Phone.calm_motion())
	over.aid = Store.fetch("aid", true)
	over.arrows = Store.fetch("arrows", false)
	sounds.on = Store.fetch("sound", true)
	hud.show_easy(over.thumb.mode == Thumb.Mode.EASY)
	hud.board(over)
	_show_hint()


## One thing at a time: each ball of a new player teaches one small step.
func _show_hint() -> void:
	var text := ""
	var n := over.balls_ever
	if over.drill.get("kind", "") == "lesson":
		text = ["how_block", "how_short", "how_flick", "how_move"][mini(int(over.drill.step), 3)]
		text = Words.say(text)
	elif over.drill.get("kind", "") == "shot":
		text = Words.say("shot_%s_how" % over.drill.shot)
	elif not over.drill.is_empty():
		text = Words.say("trying") % _trying.name if not _trying.is_empty() else Words.say("drill_%s_line" % over.drill.kind) if over.results.is_empty() else ""
	elif not over.plan.is_empty() and int(over.plan.get("lost", 0)) > 0 and over.results.size() < 2:
		text = Words.say("easier_today") % Career.name_of(over.plan.vs)
	elif not over.plan.is_empty() and Career.chapter() > 0 and _school_hint() != "":
		text = Words.say(_school_hint())
	elif not over.plan.is_empty() and over.view.bowler.who == "girl" and Career.trusts("girl") and over._ball.has("kind"):
		var k := int(over._ball.kind)
		text = Words.say("off_word" if k == BallRule.Kind.IN else "off_word_away" if k == BallRule.Kind.AWAY else "off_word_slow" if k == BallRule.Kind.SLOWER else "off_word_straight") % Career.name_of("girl")
	elif over.thumb.mode != Thumb.Mode.FLICK:
		text = Words.say(["", "how_hold", "how_easy"][over.thumb.mode]) if n < 5 else ""
	elif not over.aid:
		text = Words.say("how_flick") if n < 5 else ""
	elif n < 2:
		text = Words.say("how_flick_aid")
	elif n < 5:
		text = Words.say("how_flick_aid_2")
	elif n < 8:
		text = Words.say("how_gap")
	elif n < 11:
		text = Words.say("how_gap_2")
	elif n < 14:
		text = Words.say("how_block")
	elif n < 17:
		text = Words.say("how_move")
	hud.hint(text)


## At the school each match brings one new thing. It is said once, in the first two balls.
func _school_hint() -> String:
	var p := over.plan
	if over.results.size() >= 2:
		return ""
	if p.get("call", "") == "you":
		return "how_call"
	if p.get("feet", "") == "go":
		return "how_feet_go"
	if p.get("feet", "") == "hold" and p.id in ["s8", "s9", "s11"] and over.thumb.mode != Thumb.Mode.EASY:
		return "how_feet_hold"
	if p.id == "s3" or p.id == "s6" and Career.mark("told_shoe") <= 0:
		return "how_shoe"
	return "how_dew" if p.get("rule", "") == "dew" and p.id == "s2" else ""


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
	if over.plan.get("bablu", false):
		if over.finished():
			await get_tree().create_timer(1.6).timeout
			_bablu_done()
			_after_match()
		return
	if not over.plan.is_empty():               # goals are for matches, not for practice
		Career.count_ball(r)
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
	_after_first = true
	await get_tree().create_timer(1.6).timeout
	over.opening = false
	_after_first = false
	Career.earn(50, Words.say("first_ball_pay"))
	tell("intro_won" if won else "intro_lost", _go_home)


func _end_of_over() -> void:
	var n := over.total()
	if not _trying.is_empty():
		_trying = {}
		over.end_drill()
		_take_player()
		through(_go_home.bind("train"))
		return
	if over.drill.get("kind", "") == "repeat":
		# A rehearsal has no leaderboard, best-score or reward effects.
		hud.summary({"title": Words.say("runs_one" if n == 1 else "runs") % n, "line": Words.say("review_attempts"), "review": true, "button": Words.say("new_over"), "back": Words.say("tab_home")})
		return
	if over.drill.get("kind", "") == "shot":
		# Back to the page of the shots, where he left it.
		over.end_drill()
		get_tree().create_timer(0.9).timeout.connect(func() -> void: through(func() -> void:
			home._side = 2
			_go_home("book")))
		return
	if over.drill.get("kind", "") == "lesson":
		get_tree().create_timer(0.8).timeout.connect(_lesson_done)
		return
	if not over.drill.is_empty():
		var k: String = over.drill.kind
		var p := int(over.drill.points)
		var all: Dictionary = Store.fetch("drills", {})
		var best := int(all.get(k, 0))
		if p > best:
			all[k] = p
			Store.put("drills", all)
			if p >= {"timing": 60, "power": 160, "placing": 4}[k] and best < {"timing": 60, "power": 160, "placing": 4}[k]:
				Career.earn(40, Words.say("drill_" + k))
		hud.summary({"title": Words.say("drill_points") % p, "line": Words.say("drill_new") if p > best else Words.say("best") % best, "tip": MatchDone.advice(over.results) if k == "timing" and p < 70 else "", "button": Words.say("drill_again"), "back": Words.say("tab_train")})
		return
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
	hud.summary({"review": true, "title": Words.say("runs_one" if n == 1 else "runs") % n, "line": line, "button": Words.say("play_again"), "back": Words.say("tab_home")})


func _next_over() -> void:
	if over.drill.get("kind", "") == "repeat":
		over.end_drill()
	if over.opening:
		over.opening = false
	elif not over.drill.is_empty():
		over.start_drill(over.drill.kind)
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
				over.paused = sheet.visible or ask.visible or players.visible or stage.on or title.visible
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
	elif players.visible:
		players.close()
	elif sheet.visible:
		sheet.close()
	elif title.visible:
		_close_game()
	elif story.visible:
		ask.open(Words.say("pause_scene"), Words.say("pause_scene_line"), Words.say("stay_scene"), Words.say("close_game"), _close_game)
	elif done.visible:
		done.go_on.emit()
	elif home.visible:
		if home._film != "":
			home.close_film()
		elif home.page != "home":
			sounds.play("tap", -8.0)
			home.show_page("home")
		else:
			through(func() -> void:
				home.close()
				title.open(false, true))
	elif not can_stop():
		return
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
