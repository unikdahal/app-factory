class_name Sheet
extends Control
## Settings, and behind five taps on the version the page with the sliders for testers.

var main: Node
var _panel: PanelContainer
var _scroll: ScrollContainer
var _list: VBoxContainer
var _taps := 0
var _test := false
var _page := ""                           # "", "about", "new"
var _closing := false
var _you: Control                         # his face, it changes at once
var _frames: Label
const RANGES := {
	"perfect": [8, 40, 1], "good": [40, 140, 2], "edge": [80, 220, 2], "window_easy": [0.7, 2.0, 0.05], "turn": [0, 0.6, 0.02],
	"suit_floor": [0, 1, 0.05], "suit_width": [20, 100, 5], "push_v": [6, 20, 0.5], "normal_v": [4, 20, 0.5], "normal_q": [6, 26, 0.5],
	"big_v": [4, 20, 0.5], "big_q": [10, 34, 0.5], "drag": [0, 0.02, 0.0005], "flight_ms": [0, 1500, 25]}


func _ready() -> void:
	visible = false
	set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	theme = Ui.theme()
	var dim := ColorRect.new()
	dim.color = Color(0.04, 0.07, 0.15, 0.65)
	dim.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	dim.gui_input.connect(func(e: InputEvent) -> void:
		if e is InputEventScreenTouch and e.pressed:
			close())
	add_child(dim)
	_panel = PanelContainer.new()
	var s := Ui.panel(Ui.PANEL, 28, Vector4(18, 14, 18, 0))
	s.corner_radius_bottom_left = 0
	s.corner_radius_bottom_right = 0
	_panel.add_theme_stylebox_override("panel", s)
	add_child(_panel)
	var col := VBoxContainer.new()
	col.add_theme_constant_override("separation", 6)
	_panel.add_child(col)
	var head := HBoxContainer.new()
	var title := Ui.label(Words.say("settings"), 26, true)
	title.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	head.add_child(title)
	var shut := Ui.button(Words.say("close"))
	shut.pressed.connect(close)
	head.add_child(shut)
	col.add_child(head)
	_scroll = ScrollContainer.new()
	_scroll.size_flags_vertical = Control.SIZE_EXPAND_FILL
	_scroll.horizontal_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
	col.add_child(_scroll)
	_list = VBoxContainer.new()
	_list.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	_list.add_theme_constant_override("separation", 8)
	_scroll.add_child(_list)
	resized.connect(_layout)


func _layout() -> void:
	var h := minf(size.y - 60.0, 740.0)
	var w := minf(size.x, 560.0)
	_panel.position = Vector2((size.x - w) * 0.5, size.y - h)
	_panel.size = Vector2(w, h)


func open() -> void:
	main.over.paused = true
	_fill()
	visible = true
	_layout()
	if not main.over.calm:
		var to := _panel.position.y
		_panel.position.y = to + 60.0
		_panel.modulate.a = 0.0
		var t := create_tween().set_parallel()
		t.tween_property(_panel, "position:y", to, 0.18).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_OUT)
		t.tween_property(_panel, "modulate:a", 1.0, 0.12)


func close() -> void:
	if not visible or _closing:
		return
	_page = ""
	Store.save()
	main.take_settings()
	var after := func() -> void:
		visible = false
		_closing = false
		main.over.paused = main.stage.on
		if not main.stage.on:
			main.over.again()
	if main.over.calm or Clock.fixed:
		after.call()
		return
	# It goes the way it came.
	_closing = true
	var t := create_tween().set_parallel()
	t.tween_property(_panel, "position:y", _panel.position.y + 90.0, 0.15).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_IN)
	t.tween_property(_panel, "modulate:a", 0.0, 0.15)
	t.chain().tween_callback(func() -> void:
		_panel.modulate.a = 1.0
		after.call())


func _keep(key: String, value: Variant) -> void:
	Store.put(key, value)
	main.take_settings()
	main.sounds.play("tap", -6.0)


func _head(text: String, line := "") -> void:
	var l := Ui.label(text, 19, true)
	_list.add_child(l)
	if line != "":
		_list.add_child(Ui.label(line, 16, false, Ui.MUTED))


## A row of colours to choose from. The chosen one has a ring and a tick.
func _dots(key: String, colours: Array, usual: int, name_: String) -> void:
	var row := HBoxContainer.new()
	row.add_theme_constant_override("separation", 10)
	var all: Array[Button] = []
	for i in colours.size():
		var b := Button.new()
		b.custom_minimum_size = Vector2(52, 52)
		b.accessibility_name = Words.say(name_) % (i + 1)
		for st in ["normal", "hover", "pressed", "hover_pressed"]:
			b.add_theme_stylebox_override(st, StyleBoxEmpty.new())
		b.draw.connect(func() -> void:
			var o := b.size * 0.5
			var on: bool = int(Store.fetch(key, usual)) == i
			b.draw_circle(o, 20.0, colours[i], true, -1.0, true)
			b.draw_arc(o, 24.0 if on else 20.5, 0, TAU, 40, Ui.GOLD if on else Color(1, 1, 1, 0.35), 3.4 if on else 1.6, true)
			if on:
				b.draw_polyline(PackedVector2Array([o + Vector2(-7, 0), o + Vector2(-2, 6), o + Vector2(8, -6)]), Color.WHITE if (colours[i] as Color).get_luminance() < 0.55 else Color("#2A1A00"), 3.4, true))
		b.pressed.connect(func() -> void:
			Store.put(key, i)
			Store.save()
			main.sounds.play("tap", -6.0)
			get_tree().call_group("you", "own_look", int(Store.fetch("own_tone", 1)), int(Store.fetch("own_hair", 0)))
			Ui.colour_of(_you, int(Store.fetch("own_tone", 1)), int(Store.fetch("own_hair", 0)))
			for o: Button in all:
				o.queue_redraw())
		all.append(b)
		row.add_child(b)
	_list.add_child(row)


func _switch(text: String, key: String, on: bool, line := "") -> void:
	var b := Ui.button("")
	b.toggle_mode = true
	b.button_pressed = on
	b.alignment = HORIZONTAL_ALIGNMENT_LEFT
	b.custom_minimum_size.y = 56
	b.accessibility_name = text
	var show_ := func(v: bool) -> void:
		b.text = ("✓  " if v else "–  ") + text
	show_.call(on)
	b.toggled.connect(func(v: bool) -> void:
		show_.call(v)
		_keep(key, v))
	_list.add_child(b)
	if line != "":
		_list.add_child(Ui.label(line, 16, false, Ui.MUTED))


## Three steps from silent to loud, with a thumb that is easy to catch.
func _slider(text: String, key: String, sample: String) -> void:
	var h := HBoxContainer.new()
	h.add_theme_constant_override("separation", 12)
	var l := Ui.label(text, 17, false)
	l.custom_minimum_size.x = 118
	l.size_flags_vertical = SIZE_SHRINK_CENTER
	h.add_child(l)
	var s := HSlider.new()
	s.min_value = 0.0
	s.max_value = 1.0
	s.step = 0.05
	s.value = float(Store.fetch("loud_" + key, 1.0))
	s.custom_minimum_size = Vector2(0, 46)
	s.size_flags_horizontal = SIZE_EXPAND_FILL
	s.accessibility_name = text
	s.value_changed.connect(func(v: float) -> void:
		Store.put("loud_" + key, v)
		Sounds.loud(key, v))
	s.drag_ended.connect(func(_c: bool) -> void:
		if sample != "":
			main.sounds.play(sample, -6.0))
	h.add_child(s)
	_list.add_child(h)


func _more(text: String, page: String) -> void:
	var b := Ui.button(text)
	b.pressed.connect(func() -> void:
		_page = page
		_scroll.scroll_vertical = 0
		_fill())
	_list.add_child(b)


func _fill() -> void:
	for c in _list.get_children():
		c.queue_free()
	var over: OverPlay = main.over
	if _test:
		_fill_test()
		return
	if _page != "":
		_fill_page()
		return
	if not main.stage.on and not main.over.opening:
		var out := Ui.big(Words.say("go_home" if not over.plan.is_empty() else "go_home_practice"), 0, 19)
		out.pressed.connect(func() -> void:
			visible = false
			main.leave_pitch())
		_list.add_child(out)
		if over.plan.is_empty() and over.drill.is_empty():
			_fill_practice()
	var lines := ["control_flick_line", "control_hold_line", "control_easy_line"]
	_head(Words.say("control"))
	var about := Ui.label(Words.say(lines[over.thumb.mode]), 16, false, Ui.MUTED)
	_list.add_child(Ui.choice([Words.say("control_flick"), Words.say("control_hold"), Words.say("control_easy")], over.thumb.mode, func(i: int) -> void:
		about.text = Words.say(lines[i])
		_keep("control", i)))
	_list.add_child(about)
	# One question, not two switches: how much of the ball is shown.
	_head(Words.say("aid"))
	var shows := ["aid_both", "aid_ring", "aid_none"]
	var now := 2 if not over.aid else 0 if over.arrows else 1
	var shows_ := Ui.label(Words.say(shows[now] + "_line"), 16, false, Ui.MUTED)
	_list.add_child(Ui.choice(shows.map(func(k: String) -> String: return Words.say(k)), now, func(i: int) -> void:
		shows_.text = Words.say(shows[i] + "_line")
		Store.put("arrows", i == 0)
		_keep("aid", i < 2)))
	_list.add_child(shows_)
	_head(Words.say("hand"))
	_list.add_child(Ui.choice([Words.say("right"), Words.say("left_hand")], 0 if over.view.hand > 0.0 else 1, func(i: int) -> void: _keep("hand", 1.0 if i == 0 else -1.0)))
	_head(Words.say("own_look"))
	_you = Ui.face("you", 84, Ui.GOLD)
	_you.size_flags_horizontal = SIZE_SHRINK_CENTER
	_list.add_child(_you)
	_dots("own_tone", Rig.TONES.map(func(v: Vector3) -> Color: return Color(minf(1.0, 0.80 * v.x), 0.60 * v.y, 0.46 * v.z)), 1, "own_tone_name")
	_dots("own_hair", Rig.HAIRS.map(func(v: Vector3) -> Color: return Color(sqrt(v.x), sqrt(v.y), sqrt(v.z))), 0, "own_hair_name")
	_head(Words.say("help"))
	var helps := ["help_me_line", "normal_line", "hard_line"]
	var help_ := Ui.label(Words.say(helps[over.fit.help_mode]), 16, false, Ui.MUTED)
	_list.add_child(Ui.choice([Words.say("help_me"), Words.say("normal"), Words.say("hard")], over.fit.help_mode, func(i: int) -> void:
		over.fit.help_mode = i
		over.fit.settle(22.0)
		help_.text = Words.say(helps[i])
		_keep("fit", over.fit.save())))
	_list.add_child(help_)
	# What the game has learned about the thumb, in words.
	var ms := roundi(over.fit.used())
	_head(Words.say("timing_fit"), Words.say("fit_off" if not over.fit.on else "fit_new" if over.fit.errors.size() < 6 else "fit_good" if absi(ms) < 6 else "fit_late" if ms > 0 else "fit_early"))
	var bar := Control.new()
	bar.custom_minimum_size = Vector2(0, 34)
	bar.mouse_filter = MOUSE_FILTER_IGNORE
	bar.draw.connect(func() -> void:
		var o := Vector2(bar.size.x * 0.5, 14)
		var w := bar.size.x * 0.40
		bar.draw_line(o - Vector2(w, 0), o + Vector2(w, 0), Color(1, 1, 1, 0.30), 4.0, true)
		for e: float in over.fit.errors:
			bar.draw_circle(o + Vector2(clampf(e / 90.0, -1.0, 1.0) * w, 0), 4.0, Color(Ui.TEAL, 0.55), true, -1.0, true)
		bar.draw_line(o + Vector2(clampf(over.fit.used() / 90.0, -1.0, 1.0) * w, -11), o + Vector2(clampf(over.fit.used() / 90.0, -1.0, 1.0) * w, 11), Ui.GOLD, 4.0, true)
		var f := Ui.font()
		bar.draw_string(f, Vector2(0, 32), Words.say("early"), HORIZONTAL_ALIGNMENT_LEFT, -1, 15, Ui.MUTED)
		bar.draw_string(f, Vector2(bar.size.x - f.get_string_size(Words.say("late"), HORIZONTAL_ALIGNMENT_LEFT, -1, 15).x, 32), Words.say("late"), HORIZONTAL_ALIGNMENT_LEFT, -1, 15, Ui.MUTED))
	_list.add_child(bar)
	var row := HBoxContainer.new()
	row.add_theme_constant_override("separation", 8)
	var on := Ui.button(("✓  " if over.fit.on else "–  ") + Words.say("timing_fit"))
	on.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	on.pressed.connect(func() -> void:
		over.fit.on = not over.fit.on
		_keep("fit", over.fit.save())
		_fill())
	row.add_child(on)
	if main.stage.on:
		var ten := Ui.button(Words.say("fit_test"))
		ten.pressed.connect(func() -> void:
			visible = false
			main.home.drill.emit("timing"))
		row.add_child(ten)
	_list.add_child(row)
	var back := Ui.button(Words.say("reset"))
	back.pressed.connect(func() -> void:
		main.ask.open(Words.say("reset_ask"), Words.say("reset_line"), Words.say("no"), Words.say("yes"), func() -> void:
			over.fit.reset()
			_keep("fit", over.fit.save())
			_fill()))
	_list.add_child(back)
	_head(Words.say("sound"))
	_switch(Words.say("sound_on"), "sound", main.sounds.on)
	_slider(Words.say("loud_music"), "music", "")
	_slider(Words.say("loud_street"), "street", "clap")
	_slider(Words.say("loud_play"), "play", "bat_good")
	if Phone.other_music():
		_list.add_child(Ui.label(Words.say("other_music"), 16, false, Ui.MUTED))
	_head(Words.say("motion"))
	_switch(Words.say("vibration"), "vibration", over.vibrate)
	_switch(Words.say("calm"), "calm", over.calm, Words.say("calm_line"))
	if Words.languages().size() > 1:
		_head(Words.say("language"))
		var all := Words.languages()
		_list.add_child(Ui.choice(all.map(func(l: String) -> String: return Words.name_of(l)), all.find(Words.now()), func(i: int) -> void:
			_keep("language", all[i])
			Words.take(all[i])
			_fill()))
	_head(Words.say("more"))
	if main.stage.on:
		var who := Ui.button(Words.say("players"))
		who.pressed.connect(func() -> void:
			close()
			main.players.open())
		_list.add_child(who)
	_more(Words.say("whats_new"), "new")
	_more(Words.say("about"), "about")
	var v := Ui.button(Words.say("version") % ProjectSettings.get_setting("application/config/version"))
	v.pressed.connect(func() -> void:
		_taps += 1
		if _taps >= 5 and not OS.has_feature("store"):
			_test = true
			_fill())
	_list.add_child(v)
	_list.add_child(_gap(28))


## In practice one may wish: which ball, how long, how fast the world goes, and what time of the day it is.
func _fill_practice() -> void:
	var over: OverPlay = main.over
	_head(Words.say("practice"), Words.say("practice_line"))
	var kinds := [-1, BallRule.Kind.STRAIGHT, BallRule.Kind.IN, BallRule.Kind.AWAY, BallRule.Kind.SLOWER]
	_list.add_child(Ui.choice([Words.say("any"), Words.say("ball_straight"), Words.say("ball_in"), Words.say("ball_away"), Words.say("ball_slow")], maxi(0, kinds.find(int(over.wish.get("kind", -1)))), func(i: int) -> void:
		over.wish.kind = kinds[i]
		main.sounds.play("tap", -6.0)))
	var longs := [-1, BallRule.Length.FULL, BallRule.Length.GOOD, BallRule.Length.SHORT]
	_list.add_child(Ui.choice([Words.say("any"), Words.say("ball_full"), Words.say("ball_good"), Words.say("ball_short")], maxi(0, longs.find(int(over.wish.get("length", -1)))), func(i: int) -> void:
		over.wish.length = longs[i]
		main.sounds.play("tap", -6.0)))
	_list.add_child(Ui.choice([Words.say("speed_normal"), Words.say("speed_slow")], int(over.wish.get("slow", false)), func(i: int) -> void:
		over.wish.slow = i == 1
		main.sounds.play("tap", -6.0)))
	if Career.all_stars() >= 18:
		var hours := ["morning", "day", "gold", "dusk", "night"]
		_list.add_child(Ui.choice(hours.map(func(h: String) -> String: return Words.say("hour_" + h)), hours.find(Hours.now), func(i: int) -> void:
			Store.put("practice_hour", hours[i])
			Hours.set_to(hours[i])
			main.sounds.play("tap", -6.0)))


## What is new, who made what, and what happens with your data: nothing.
func _fill_page() -> void:
	var back := Ui.big(Words.say("back"), 1, 18)
	back.pressed.connect(func() -> void:
		_page = ""
		_fill())
	_list.add_child(back)
	if _page == "new":
		_head(Words.say("whats_new"))
		for i in range(1, 9):
			var k := "new_%d" % i
			if Words.has(k):
				_list.add_child(Ui.label("·  " + Words.say(k), 17))
		return
	_head(Words.say("about_data"))
	for k: String in ["about_data_1", "about_data_2", "about_data_3"]:
		_list.add_child(Ui.label(Words.say(k), 17))
	_head(Words.say("about_made"))
	_list.add_child(Ui.label(Words.say("about_made_1"), 17))
	_list.add_child(Ui.label(Words.say("about_made_2"), 17))
	_head(Words.say("about_parts"))
	_list.add_child(Ui.label(FileAccess.get_file_as_string("res://content/parts.txt"), 15, false, Ui.MUTED))
	var engine := Ui.label(Engine.get_license_text(), 13, false, Ui.MUTED)
	_list.add_child(engine)
	_list.add_child(_gap(28))


func _gap(h: float) -> Control:
	var c := Control.new()
	c.custom_minimum_size.y = h
	return c


func _fill_test() -> void:
	var over: OverPlay = main.over
	_head(Words.say("tuning"))
	_frames = Ui.label("", 16, false, Ui.MUTED)
	_list.add_child(_frames)
	for who: String in ["bablu", "rafi"]:
		var jump := Ui.button("Chapter 2, with " + Career.name_of(who), true)
		jump.pressed.connect(func() -> void:
			Career.jump_to_school(who == "bablu")
			get_tree().reload_current_scene())
		_list.add_child(jump)
	var copy := Ui.button(Words.say("copy_numbers"), true)
	copy.pressed.connect(func() -> void:
		DisplayServer.clipboard_set(numbers())
		copy.text = Words.say("copied"))
	_list.add_child(copy)
	for key: String in RANGES:
		var r: Array = RANGES[key]
		var name := Ui.label("%s  %s" % [key, over.tune[key]], 16)
		_list.add_child(name)
		var s := HSlider.new()
		s.min_value = r[0]
		s.max_value = r[1]
		s.step = r[2]
		s.value = over.tune[key]
		s.custom_minimum_size.y = 40
		s.accessibility_name = key
		s.value_changed.connect(func(v: float) -> void:
			over.tune[key] = v
			name.text = "%s  %s" % [key, v])
		_list.add_child(s)
	var back := Ui.button(Words.say("reset_sliders"))
	back.pressed.connect(func() -> void:
		over.tune = BallRule.TUNING.duplicate()
		_fill())
	_list.add_child(back)
	_list.add_child(_gap(28))


## One short text that a tester can paste. Nothing is sent by itself.
func numbers() -> String:
	var over: OverPlay = main.over
	var f := Array(over.frames)
	f.sort()
	var mid: float = f[f.size() / 2] if not f.is_empty() else 0.0
	var bad: float = f[int(f.size() * 0.99)] if not f.is_empty() else 0.0
	return "CC1 " + JSON.stringify({"v": ProjectSettings.get_setting("application/config/version"), "phone": OS.get_model_name(), "gpu": RenderingServer.get_video_adapter_name(),
		"screen": [DisplayServer.window_get_size().x, DisplayServer.window_get_size().y, snappedf(DisplayServer.screen_get_refresh_rate(), 0.1)],
		"start_ms": main.get("start_ms"), "prepare_ms": over.view.preparation_ms, "frame_mid": snappedf(mid, 0.1), "frame_99": snappedf(bad, 0.1), "overs": over.over_no, "best": over.best,
		"control": over.thumb.mode, "fit": snappedf(over.fit.ms, 0.1), "help": snappedf(over.fit.help, 0.01), "lighter": over.step_down, "exact_touch": Phone.bridge() != null,
		"tune": over.tune, "balls": over.log_})


func _process(_dt: float) -> void:
	if visible and _test and is_instance_valid(_frames):
		_frames.text = "%d fps" % Engine.get_frames_per_second()
