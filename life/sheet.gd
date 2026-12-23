class_name Sheet
extends Control
## Settings, and behind five taps on the version the page with the sliders for testers.

var main: Node
var _panel: PanelContainer
var _scroll: ScrollContainer
var _list: VBoxContainer
var _taps := 0
var _test := false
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
	var s := Ui.box(Ui.PAPER, 28, Vector4(20, 14, 20, 0))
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
	var h := minf(size.y - 60.0, 700.0)
	_panel.position = Vector2(0, size.y - h)
	_panel.size = Vector2(size.x, h)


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
	visible = false
	Store.save()
	main.take_settings()
	main.over.paused = main.stage.on
	if not main.stage.on:
		main.over.again()


func _keep(key: String, value: Variant) -> void:
	Store.put(key, value)
	main.take_settings()
	main.sounds.play("tap", -6.0)


func _head(text: String, line := "") -> void:
	var l := Ui.label(text, 19, true)
	_list.add_child(l)
	if line != "":
		_list.add_child(Ui.label(line, 16, false, Ui.MUTED))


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


func _fill() -> void:
	for c in _list.get_children():
		c.queue_free()
	var over: OverPlay = main.over
	if _test:
		_fill_test()
		return
	if not main.stage.on and not main.over.opening:
		var out := Ui.big(Words.say("go_home"), 0, 19)
		out.pressed.connect(func() -> void:
			visible = false
			main.leave_pitch())
		_list.add_child(out)
	var lines := ["control_flick_line", "control_hold_line", "control_easy_line"]
	_head(Words.say("control"))
	var about := Ui.label(Words.say(lines[over.thumb.mode]), 16, false, Ui.MUTED)
	_list.add_child(Ui.choice([Words.say("control_flick"), Words.say("control_hold"), Words.say("control_easy")], over.thumb.mode, func(i: int) -> void:
		about.text = Words.say(lines[i])
		_keep("control", i)))
	_list.add_child(about)
	_switch(Words.say("aid"), "aid", over.aid, Words.say("aid_line"))
	_head(Words.say("hand"))
	_list.add_child(Ui.choice([Words.say("right"), Words.say("left_hand")], 0 if over.view.hand > 0.0 else 1, func(i: int) -> void: _keep("hand", 1.0 if i == 0 else -1.0)))
	_head(Words.say("help"), Words.say("help_line"))
	_list.add_child(Ui.choice([Words.say("help_me"), Words.say("normal"), Words.say("hard")], over.fit.help_mode, func(i: int) -> void:
		over.fit.help_mode = i
		over.fit.settle(22.0)
		_keep("fit", over.fit.save())))
	_head(Words.say("timing_fit"), Words.say("timing_fit_line") % roundi(over.fit.used()))
	var row := HBoxContainer.new()
	row.add_theme_constant_override("separation", 8)
	var on := Ui.button(("✓  " if over.fit.on else "–  ") + Words.say("timing_fit"))
	on.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	on.pressed.connect(func() -> void:
		over.fit.on = not over.fit.on
		on.text = ("✓  " if over.fit.on else "–  ") + Words.say("timing_fit")
		_keep("fit", over.fit.save()))
	row.add_child(on)
	var back := Ui.button(Words.say("reset"))
	back.pressed.connect(func() -> void:
		over.fit.reset()
		_keep("fit", over.fit.save())
		_fill())
	row.add_child(back)
	_list.add_child(row)
	_switch(Words.say("sound"), "sound", main.sounds.on)
	_switch(Words.say("vibration"), "vibration", over.vibrate)
	_switch(Words.say("calm"), "calm", over.calm, Words.say("calm_line"))
	var v := Ui.button(Words.say("version") % ProjectSettings.get_setting("application/config/version"))
	v.pressed.connect(func() -> void:
		_taps += 1
		if _taps >= 5 and not OS.has_feature("store"):
			_test = true
			_fill())
	_list.add_child(v)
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
		"start_ms": main.get("start_ms"), "frame_mid": snappedf(mid, 0.1), "frame_99": snappedf(bad, 0.1), "overs": over.over_no, "best": over.best,
		"control": over.thumb.mode, "fit": snappedf(over.fit.ms, 0.1), "help": snappedf(over.fit.help, 0.01), "lighter": over.step_down, "exact_touch": Phone.bridge() != null,
		"tune": over.tune, "balls": over.log_})


func _process(_dt: float) -> void:
	if visible and _test and is_instance_valid(_frames):
		_frames.text = "%d fps" % Engine.get_frames_per_second()
