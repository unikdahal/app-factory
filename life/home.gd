class_name Home
extends Control
## The street is the menu. You stand in it; around you is what you can do. Four more pages slide over it.

signal play_match(index: int)
signal practice
signal settings

var stage: Stage
var sounds: Sounds
var page := "home"
var _top: Control
var _coins: PanelContainer
var _body: Control
var _nav: HBoxContainer
var _shade: ColorRect
var _tabs := {}


func _ready() -> void:
	set_anchors_and_offsets_preset(PRESET_FULL_RECT)
	mouse_filter = MOUSE_FILTER_STOP
	visible = false
	for i in 2:
		var fade := TextureRect.new()
		var g := GradientTexture2D.new()
		g.fill_from = Vector2(0, 1 - i)
		g.fill_to = Vector2(0, i)
		g.gradient = Gradient.new()
		g.gradient.colors = PackedColorArray([Color(Ui.DEEP, 0.0), Color(Ui.DEEP, 0.95 if i == 1 else 0.70)])
		fade.texture = g
		fade.stretch_mode = TextureRect.STRETCH_SCALE
		fade.mouse_filter = MOUSE_FILTER_IGNORE
		fade.set_anchors_and_offsets_preset(PRESET_FULL_RECT)
		fade.anchor_top = 0.0 if i == 0 else 0.58
		fade.anchor_bottom = 0.20 if i == 0 else 1.0
		fade.offset_top = 0
		fade.offset_bottom = 0
		add_child(fade)
	_shade = ColorRect.new()
	_shade.color = Color(Ui.DEEP, 0.88)
	_shade.mouse_filter = MOUSE_FILTER_IGNORE
	_shade.set_anchors_and_offsets_preset(PRESET_FULL_RECT)
	add_child(_shade)
	_body = Control.new()
	_body.mouse_filter = MOUSE_FILTER_PASS
	add_child(_body)
	_top = Control.new()
	_top.mouse_filter = MOUSE_FILTER_IGNORE
	add_child(_top)
	_nav = HBoxContainer.new()
	_nav.add_theme_constant_override("separation", 0)
	var back := Panel.new()
	back.add_theme_stylebox_override("panel", Ui.box(Color(Ui.DEEP, 0.96), 0))
	back.name = "navback"
	add_child(back)
	add_child(_nav)
	for t: Array in [["home", "home"], ["map", "map"], ["train", "train"], ["bat", "bat"], ["goals", "goals"]]:
		_nav.add_child(_tab(t[0], t[1]))
	resized.connect(_layout)


func _tab(name_: String, icon: String) -> Button:
	var b := Button.new()
	b.size_flags_horizontal = SIZE_EXPAND_FILL
	b.custom_minimum_size = Vector2(0, 68)
	b.accessibility_name = Words.say("tab_" + name_)
	for s in ["normal", "hover", "pressed", "hover_pressed", "focus"]:
		b.add_theme_stylebox_override(s, StyleBoxEmpty.new())
	b.draw.connect(func() -> void:
		var on := page == name_
		var c := b.size * Vector2(0.5, 0.36)
		if on:
			b.draw_style_box(Ui.box(Color(Ui.GOLD, 0.16), 16), Rect2(b.size.x * 0.5 - 27, 5, 54, 36))
		Draw.paint(b, icon, c, 12.5, Ui.GOLD if on else Ui.SOFT)
		var f := Ui.font(true)
		var text: String = Words.say("tab_" + name_)
		var w := f.get_string_size(text, HORIZONTAL_ALIGNMENT_LEFT, -1, 14).x
		b.draw_string(f, Vector2(b.size.x * 0.5 - w * 0.5, 58), text, HORIZONTAL_ALIGNMENT_LEFT, -1, 14, Ui.GOLD if on else Ui.SOFT)
		if name_ == "goals" and Career.waiting_goals() > 0:
			b.draw_circle(Vector2(b.size.x * 0.5 + 17, 12), 6, Ui.RED, true, -1.0, true))
	b.pressed.connect(func() -> void:
		sounds.play("tap", -8.0)
		show_page(name_))
	_tabs[name_] = b
	return b


func open(which := "home") -> void:
	visible = true
	stage.portrait()
	page = which
	_layout()


func close() -> void:
	visible = false


func _layout() -> void:
	var low := 14.0
	_nav.position = Vector2(4, size.y - 70 - low)
	_nav.size = Vector2(size.x - 8, 68)
	var back: Panel = get_node("navback")
	back.position = Vector2(0, size.y - 74 - low)
	back.size = Vector2(size.x, 74 + low)
	_body.position = Vector2(0, Ui.top_notch(self) + 64)
	_body.size = Vector2(size.x, size.y - 74 - low - _body.position.y)
	_top.position = Vector2(0, Ui.top_notch(self))
	_top.size = Vector2(size.x, 58)
	if visible:
		show_page(page)


func show_page(which: String) -> void:
	page = which
	_shade.visible = which != "home"
	for c in _body.get_children() + _top.get_children():
		c.queue_free()
	for t: Button in _tabs.values():
		t.queue_redraw()
	_head()
	match which:
		"home": _home()
		"map": _map()
		"train": _train()
		"bat": _bats()
		"goals": _goals()
	_body.modulate.a = 0.0
	create_tween().tween_property(_body, "modulate:a", 1.0, 0.16)


func _head() -> void:
	_coins = Ui.coin_pill()
	_top.add_child(_coins)
	_coins.position = Vector2(12, 8)
	var gear := Button.new()
	gear.accessibility_name = Words.say("settings")
	gear.add_theme_stylebox_override("normal", Ui.box(Color(Ui.DEEP, 0.78), 22))
	gear.add_theme_stylebox_override("hover", Ui.box(Color(Ui.DEEP, 0.78), 22))
	gear.add_theme_stylebox_override("pressed", Ui.box(Ui.PANEL2, 22))
	gear.size = Vector2(48, 44)
	gear.position = Vector2(size.x - 60, 8)
	var i := Draw.icon("gear", 24, Color.WHITE)
	i.position = Vector2(12, 10)
	gear.add_child(i)
	gear.pressed.connect(func() -> void: settings.emit())
	_top.add_child(gear)
	var st := HBoxContainer.new()
	st.add_theme_constant_override("separation", 5)
	st.add_child(Draw.icon("star", 26))
	var l := Ui.label("%d / %d" % [Career.all_stars(), Career.matches().size() * 3], 19, true, Color.WHITE)
	l.autowrap_mode = TextServer.AUTOWRAP_OFF
	st.add_child(l)
	var p := PanelContainer.new()
	p.add_theme_stylebox_override("panel", Ui.box(Color(Ui.DEEP, 0.78), 22, Vector4(8, 7, 14, 7)))
	p.add_child(st)
	_top.add_child(p)
	p.position = Vector2(size.x - 60 - 116, 8)


func _column(title: String, line := "") -> VBoxContainer:
	var s := ScrollContainer.new()
	s.horizontal_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
	s.size = _body.size
	_body.add_child(s)
	var m := MarginContainer.new()
	m.size_flags_horizontal = SIZE_EXPAND_FILL
	for k in ["left", "right"]:
		m.add_theme_constant_override("margin_" + k, 14)
	m.add_theme_constant_override("margin_bottom", 24)
	s.add_child(m)
	var v := VBoxContainer.new()
	v.add_theme_constant_override("separation", 12)
	m.add_child(v)
	v.add_child(Ui.label(title, 30, true, Color.WHITE))
	if line != "":
		v.add_child(Ui.label(line, 17, false, Ui.SOFT))
	return v


func _card(colour := Ui.PANEL) -> Array:
	var p := PanelContainer.new()
	p.add_theme_stylebox_override("panel", Ui.panel(colour, 20, Vector4(14, 12, 14, 12)))
	p.mouse_filter = MOUSE_FILTER_PASS
	var h := HBoxContainer.new()
	h.add_theme_constant_override("separation", 14)
	p.add_child(h)
	return [p, h]


func _stars(n: int, px: float) -> HBoxContainer:
	var h := HBoxContainer.new()
	h.add_theme_constant_override("separation", 3)
	for i in 3:
		h.add_child(Draw.icon("star" if i < n else "star_off", px))
	return h


# ---- you, and the next match

func _home() -> void:
	var i := Career.next()
	var m: Dictionary = Career.matches()[i]
	var over_ := Career.stars(m.id) > 0
	var c := _card(Color(Ui.PANEL, 0.94))
	var card: PanelContainer = c[0]
	var v := VBoxContainer.new()
	v.size_flags_horizontal = SIZE_EXPAND_FILL
	v.add_theme_constant_override("separation", 1)
	c[1].add_child(Ui.face(m.vs, 66, Ui.GOLD))
	v.custom_minimum_size.x = size.x - 28 - 28 - 66 - 14
	v.add_child(Ui.label(Words.say("street_done") if over_ else Words.say("match_no") % (i + 1), 15, true, Ui.GOLD))
	v.add_child(Ui.label(m.name, 22, true, Color.WHITE))
	v.add_child(Ui.label(Words.say("need_line") % [m.need, m.balls], 17, false, Ui.SOFT))
	for l: Label in v.get_children():
		l.custom_minimum_size.x = v.custom_minimum_size.x
	c[1].add_child(v)
	_body.add_child(card)
	card.size = Vector2(size.x - 28, 0)
	var lay := func() -> void: card.position = Vector2(14, _body.size.y - 92 - card.size.y)
	card.resized.connect(lay)
	lay.call()
	var go := Ui.big(Words.say("play"), 0, 27)
	go.size = Vector2(size.x - 28 - 116, 68)
	go.position = Vector2(14, _body.size.y - 80)
	go.pressed.connect(func() -> void: play_match.emit(i))
	_body.add_child(go)
	var pr := Ui.big(Words.say("practice"), 1, 18)
	pr.size = Vector2(106, 68)
	pr.position = Vector2(size.x - 14 - 106, _body.size.y - 80)
	pr.pressed.connect(func() -> void: practice.emit())
	_body.add_child(pr)
	if Career.waiting_goals() > 0:
		var b := Ui.big(Words.say("goal_ready"), 1, 17)
		b.position = Vector2(14, 6)
		b.pressed.connect(show_page.bind("goals"))
		_body.add_child(b)


# ---- the road

func _map() -> void:
	var v := _column(Words.say("the_street"), Words.say("the_street_line"))
	for i in Career.matches().size():
		var m: Dictionary = Career.matches()[i]
		var free := Career.open_to(i)
		var now := free and Career.stars(m.id) == 0
		var c := _card(Ui.PANEL2 if now else Ui.PANEL)
		var h: HBoxContainer = c[1]
		h.add_child(Ui.face(m.vs, 58, Ui.GOLD if now else Ui.EDGE))
		var t := VBoxContainer.new()
		t.size_flags_horizontal = SIZE_EXPAND_FILL
		t.add_theme_constant_override("separation", 0)
		t.add_child(Ui.label("%d. %s" % [i + 1, m.name], 19, true, Color.WHITE))
		t.add_child(Ui.label(Words.say("need_line") % [m.need, m.balls], 16, false, Ui.SOFT))
		if Career.stars(m.id) > 0:
			t.add_child(_stars(Career.stars(m.id), 22))
		h.add_child(t)
		if free:
			var b := Ui.big(Words.say("play" if now else "again_short"), 0 if now else 1, 18)
			b.custom_minimum_size = Vector2(80, 50)
			b.size_flags_vertical = SIZE_SHRINK_CENTER
			b.pressed.connect(func() -> void: play_match.emit(i))
			h.add_child(b)
		else:
			var l := Draw.icon("lock", 26, Ui.SOFT)
			l.size_flags_vertical = SIZE_SHRINK_CENTER
			h.add_child(l)
			c[0].modulate.a = 0.62
		v.add_child(c[0])
	var next_ := _card(Color(Ui.PANEL, 0.6))
	next_[1].add_child(Ui.face("coach", 58))
	var w := Ui.label(Words.say("school_soon"), 17, false, Ui.SOFT)
	w.size_flags_horizontal = SIZE_EXPAND_FILL
	next_[1].add_child(w)
	v.add_child(next_[0])


# ---- training

func _train() -> void:
	var v := _column(Words.say("tab_train"), Words.say("train_line"))
	for s: String in Career.SKILLS:
		var c := _card()
		var n := Career.skill(s)
		var tint: Color = {"timing": Ui.TEAL, "power": Ui.RED, "placing": Ui.GOLD}[s]
		var disc := PanelContainer.new()
		disc.add_theme_stylebox_override("panel", Ui.box(Color(tint, 0.18), 18, Vector4(13, 13, 13, 13)))
		disc.size_flags_vertical = SIZE_SHRINK_CENTER
		disc.add_child(Draw.icon(s, 30, tint))
		c[1].add_child(disc)
		var t := VBoxContainer.new()
		t.size_flags_horizontal = SIZE_EXPAND_FILL
		t.add_theme_constant_override("separation", 3)
		t.add_child(Ui.label(Words.say("skill_" + s), 21, true, Color.WHITE))
		t.add_child(Ui.label(Words.say("skill_" + s + "_line"), 15, false, Ui.SOFT))
		var bar := Control.new()
		bar.custom_minimum_size = Vector2(0, 12)
		bar.draw.connect(func() -> void:
			var g := 3.0
			var w := (bar.size.x - g * 9.0) / 10.0
			for k in 10:
				bar.draw_style_box(Ui.box(tint if k < n else Color(0, 0, 0, 0.32), 3), Rect2(k * (w + g), 1, w, 10)))
		t.add_child(bar)
		c[1].add_child(t)
		c[1].add_child(_price(Career.skill_cost(s), n >= Career.SKILL_TOP, Words.say("full"), func() -> void:
			if Career.train(s):
				_bought()))
		v.add_child(c[0])


func _price(cost: int, full: bool, text: String, act: Callable) -> Button:
	var b := Ui.big(text if full else "", 1 if full else 0, 18)
	b.custom_minimum_size = Vector2(84, 54)
	b.size_flags_vertical = SIZE_SHRINK_CENTER
	b.disabled = full or Career.coins() < cost
	if not full:
		var h := HBoxContainer.new()
		h.alignment = BoxContainer.ALIGNMENT_CENTER
		h.set_anchors_and_offsets_preset(PRESET_FULL_RECT)
		h.offset_bottom = -5
		h.mouse_filter = MOUSE_FILTER_IGNORE
		h.add_child(Draw.icon("coin", 22))
		var l := Ui.label(Ui.thousands(cost), 19, true, Color("#3A2300") if not b.disabled else Ui.SOFT)
		l.autowrap_mode = TextServer.AUTOWRAP_OFF
		l.size_flags_vertical = SIZE_SHRINK_CENTER
		h.add_child(l)
		h.get_child(0).size_flags_vertical = SIZE_SHRINK_CENTER
		b.add_child(h)
		b.accessibility_name = Words.say("costs") % cost
	b.pressed.connect(act)
	return b


func _bought() -> void:
	sounds.play("drum_four", -8.0)
	Store.save()
	show_page(page)


# ---- bats

func _bats() -> void:
	var v := _column(Words.say("tab_bat"), Words.say("bat_line"))
	for b: Dictionary in Career.book().bats:
		var mine: bool = Career.bat().id == b.id
		var c := _card(Ui.PANEL2 if mine else Ui.PANEL)
		var pic := Control.new()
		pic.custom_minimum_size = Vector2(50, 92)
		pic.draw.connect(func() -> void:
			pic.draw_set_transform(Vector2(25, 46), 0.20)
			pic.draw_line(Vector2(0, -44), Vector2(0, -14), Color(b.tape), 7, true)
			pic.draw_line(Vector2(0, -32), Vector2(0, -26), Color(b.tape2), 7, true)
			pic.draw_style_box(Ui.box(Color(b.wood).darkened(0.25), 6), Rect2(-11, -15, 24, 60))
			pic.draw_style_box(Ui.box(Color(b.wood), 6), Rect2(-13, -16, 24, 60))
			pic.draw_rect(Rect2(-13, 0, 24, 9), Color(b.tape, 0.85))
			for q in 3:
				pic.draw_line(Vector2(-7 + q * 6, -10), Vector2(-7 + q * 6, 40), Color(b.wood).darkened(0.10), 1.0, true))
		c[1].add_child(pic)
		var t := VBoxContainer.new()
		t.size_flags_horizontal = SIZE_EXPAND_FILL
		t.alignment = BoxContainer.ALIGNMENT_CENTER
		t.add_theme_constant_override("separation", 1)
		t.add_child(Ui.label(b.name, 21, true, Color.WHITE))
		t.add_child(Ui.label(b.line, 15, false, Ui.SOFT))
		var tags := HBoxContainer.new()
		tags.add_theme_constant_override("separation", 6)
		for k: String in ["timing", "power"]:
			if absf(b[k]) > 0.001:
				var g := Ui.label("%s %+d" % [Words.say("skill_" + k), roundi(b[k] * 100.0)], 14, true, Ui.TEAL if b[k] > 0 else Ui.RED)
				g.autowrap_mode = TextServer.AUTOWRAP_OFF
				tags.add_child(g)
		t.add_child(tags)
		c[1].add_child(t)
		var take := func() -> void:
			if Career.take_bat(b):
				stage.fresh_bat()
				_bought()
		if mine:
			c[1].add_child(_price(0, true, Words.say("in_use"), Callable(self, "queue_redraw")))
		elif Career.owns(b.id):
			var use := Ui.big(Words.say("use"), 1, 18)
			use.custom_minimum_size = Vector2(84, 54)
			use.size_flags_vertical = SIZE_SHRINK_CENTER
			use.pressed.connect(take)
			c[1].add_child(use)
		else:
			c[1].add_child(_price(int(b.cost), false, "", take))
		v.add_child(c[0])


# ---- goals of the day

func _goals() -> void:
	var v := _column(Words.say("goals_today"), Words.say("goals_line"))
	var g: Array = Career.goals().list
	for i in g.size():
		var x: Dictionary = g[i]
		var full: bool = int(x.have) >= int(x.need)
		var c := _card(Ui.PANEL2 if full and not x.paid else Ui.PANEL)
		var t := VBoxContainer.new()
		t.size_flags_horizontal = SIZE_EXPAND_FILL
		t.add_theme_constant_override("separation", 6)
		t.add_child(Ui.label(Words.say("goal_" + x.what) % x.need, 19, true, Color.WHITE))
		var bar := Control.new()
		bar.custom_minimum_size = Vector2(0, 16)
		bar.draw.connect(func() -> void:
			bar.draw_style_box(Ui.box(Color(0, 0, 0, 0.35), 8), Rect2(0, 0, bar.size.x, 16))
			var k := clampf(float(x.have) / float(x.need), 0.0, 1.0)
			if k > 0.0:
				bar.draw_style_box(Ui.box(Ui.TEAL, 8), Rect2(0, 0, maxf(16.0, bar.size.x * k), 16)))
		t.add_child(bar)
		t.add_child(Ui.label("%d / %d" % [x.have, x.need], 15, false, Ui.SOFT))
		c[1].add_child(t)
		if x.paid:
			var ok := Draw.icon("tick", 40, Ui.TEAL)
			ok.size_flags_vertical = SIZE_SHRINK_CENTER
			c[1].add_child(ok)
		else:
			var b := _price(int(x.coins), false, "", func() -> void:
				if Career.collect(i) > 0:
					_bought())
			b.disabled = not full
			c[1].add_child(b)
		v.add_child(c[0])
