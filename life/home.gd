class_name Home
extends Control
## The street is the menu. You stand in it; around you is what you can do. Four more pages slide over it.

signal play_match(index: int)
signal practice
signal talk(id: String)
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
	for t: Array in [["home", "home"], ["map", "map"], ["book", "book"], ["train", "bat"], ["goals", "goals"]]:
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
	stage.portrait(Career.matches()[Career.next()].hour)
	sounds.song("warm" if Career.next() < 8 else "hope", -15.0)
	page = which
	_layout()


func close() -> void:
	visible = false


func _layout() -> void:
	var low := Ui.low_edge(self)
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
		"book": _book()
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
	if over_:
		# The story of the street is told. The street itself goes on: first where a star is still missing, then another match every day.
		i = Career.street_match()
		m = Career.matches()[i]
	_body.add_child(_road_strip())
	var c := _card(Color(Ui.PANEL, 0.94))
	var card: PanelContainer = c[0]
	var v := VBoxContainer.new()
	v.size_flags_horizontal = SIZE_EXPAND_FILL
	v.add_theme_constant_override("separation", 1)
	c[1].add_child(Ui.face(m.vs, 66, Ui.GOLD))
	v.custom_minimum_size.x = size.x - 28 - 28 - 66 - 14
	v.add_child(Ui.label(Words.say("story_end") if over_ else Words.say("episode") % (i + 1), 15, true, Ui.GOLD))
	v.add_child(Ui.label(m.name, 23, true, Color.WHITE))
	# The question that is still open. It was asked at the end of the last scene.
	var open_: String = Career.matches()[i - 1].tease if i > 0 and not over_ else (Career.street_line(i) if over_ else Words.say("first_question"))
	v.add_child(Ui.label(open_, 17, false, Ui.SOFT))
	for l: Label in v.get_children():
		l.custom_minimum_size.x = v.custom_minimum_size.x
	c[1].add_child(v)
	_body.add_child(card)
	card.size = Vector2(size.x - 28, 0)
	var lay := func() -> void: card.position = Vector2(14, _body.size.y - 92 - card.size.y)
	card.resized.connect(lay)
	lay.call()
	var fresh := Career.talks(true)
	if not fresh.is_empty():
		var t: Dictionary = fresh[-1]
		var b := Button.new()
		for s in ["normal", "hover", "pressed", "hover_pressed", "focus"]:
			b.add_theme_stylebox_override(s, Ui.box(Color(Ui.DEEP, 0.80), 30))
		b.size = Vector2(minf(size.x - 28, 300), 60)
		b.position = Vector2(14, 86)
		b.accessibility_name = Career.name_of(t.who) + ": " + t.title
		var f := Ui.face(t.who, 50, Ui.GOLD)
		f.position = Vector2(5, 5)
		f.mouse_filter = MOUSE_FILTER_IGNORE
		b.add_child(f)
		var a := Ui.label(Words.say("wants_to_talk") % Career.name_of(t.who), 14, true, Ui.GOLD)
		a.position = Vector2(66, 6)
		a.autowrap_mode = TextServer.AUTOWRAP_OFF
		b.add_child(a)
		var w := Ui.label(t.title, 18, true, Color.WHITE)
		w.position = Vector2(66, 25)
		w.autowrap_mode = TextServer.AUTOWRAP_OFF
		b.add_child(w)
		b.pressed.connect(func() -> void: talk.emit(t.id))
		_body.add_child(b)
	# A match that was left in the middle comes first.
	var was := Career.waiting_match()
	if not was.is_empty():
		i = int(was.i)
		var w: Dictionary = Career.matches()[i]
		var d := Career.measure(was.results)
		var left := int(w.balls) - int(d.balls)
		(v.get_child(0) as Label).text = Words.say("episode") % (i + 1)
		(v.get_child(1) as Label).text = w.name
		(v.get_child(2) as Label).text = Words.say("match_waits") % [d.runs, int(w.need), Words.say("ball_one") if left == 1 else Words.say("balls_n") % left]
	var go := Ui.big(Words.say("go_on_match" if not was.is_empty() else "go_story" if not over_ else "play"), 0, 25)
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
		b.position = Vector2(14, 86 if fresh.is_empty() else 156)
		b.pressed.connect(show_page.bind("goals"))
		_body.add_child(b)


## Where all this goes: seven steps, the cup at the end. It stands on the home page all the time.
func _road_strip() -> Button:
	var b := Button.new()
	for s in ["normal", "hover", "pressed", "hover_pressed", "focus"]:
		b.add_theme_stylebox_override(s, Ui.box(Color(Ui.DEEP, 0.80), 20))
	b.position = Vector2(14, 6)
	b.size = Vector2(size.x - 28, 70)
	b.accessibility_name = Words.say("road_goal")
	b.draw.connect(func() -> void:
		var f := Ui.font(true)
		b.draw_string(f, Vector2(14, 23), Words.say("road_step") % [Career.step() + 1, Road.text(Career.step())], HORIZONTAL_ALIGNMENT_LEFT, -1, 16, Color.WHITE)
		var g: String = Words.say("n_wins") + " %d/%d" % [roundi(Career.step_part() * Career.matches().size()), Career.matches().size()]
		var w := f.get_string_size(g, HORIZONTAL_ALIGNMENT_LEFT, -1, 15).x
		b.draw_string(f, Vector2(b.size.x - w - 14, 23), g, HORIZONTAL_ALIGNMENT_LEFT, -1, 15, Ui.GOLD)
		Road.strip(b, Rect2(8, 32, b.size.x - 16, 32), Career.step(), Career.step_part()))
	b.pressed.connect(func() -> void:
		sounds.play("tap", -8.0)
		show_page("map"))
	return b


## The card of a player: who you are now, and everything you have done with the bat.
func _player_card() -> Control:
	var c := _card(Ui.PANEL2)
	var v := VBoxContainer.new()
	v.size_flags_horizontal = SIZE_EXPAND_FILL
	v.add_theme_constant_override("separation", 10)
	var top_ := HBoxContainer.new()
	top_.add_theme_constant_override("separation", 14)
	top_.add_child(Ui.face("you", 74, Ui.GOLD))
	var w := VBoxContainer.new()
	w.size_flags_horizontal = SIZE_EXPAND_FILL
	w.size_flags_vertical = SIZE_SHRINK_CENTER
	w.add_theme_constant_override("separation", -2)
	w.add_child(Ui.label(Career.rank(), 25, true, Color.WHITE))
	w.add_child(Ui.label(Words.say("road_step") % [Career.step() + 1, Road.text(Career.step())], 16, false, Ui.GOLD))
	top_.add_child(w)
	var no := Ui.label("14", 46, true, Color(Ui.TEAL, 0.95))
	no.autowrap_mode = TextServer.AUTOWRAP_OFF
	no.size_flags_vertical = SIZE_SHRINK_CENTER
	top_.add_child(no)
	v.add_child(top_)
	var g := GridContainer.new()
	g.columns = 4
	g.add_theme_constant_override("h_separation", 6)
	g.add_theme_constant_override("v_separation", 6)
	for k: String in ["matches", "wins", "runs", "best", "rate", "fours", "sixes", "perfect"]:
		var p := PanelContainer.new()
		p.add_theme_stylebox_override("panel", Ui.box(Color(Ui.DEEP, 0.55), 12, Vector4(4, 4, 4, 6)))
		p.size_flags_horizontal = SIZE_EXPAND_FILL
		var q := VBoxContainer.new()
		q.add_theme_constant_override("separation", -5)
		for l: Label in [Ui.label(str(Career.number(k)), 23, true, Color.WHITE), Ui.label(Words.say("n_" + k), 13, false, Ui.SOFT)]:
			l.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
			l.autowrap_mode = TextServer.AUTOWRAP_OFF
			q.add_child(l)
		p.add_child(q)
		g.add_child(p)
	v.add_child(g)
	c[1].add_child(v)
	return c[0]


## The milestones: what is done, what comes next, and how far it still is.
func _miles_card() -> Control:
	var c := _card(Ui.PANEL)
	var v := VBoxContainer.new()
	v.size_flags_horizontal = SIZE_EXPAND_FILL
	v.add_theme_constant_override("separation", 4)
	for k: String in Career.MILES:
		var done_ := Career.miles(k)
		var all: Array = Career.MILES[k]
		var row := Control.new()
		row.custom_minimum_size = Vector2(0, 54)
		row.mouse_filter = MOUSE_FILTER_IGNORE
		row.draw.connect(func() -> void:
			var f := Ui.font(true)
			# Wood, copper, silver, gold: the metal says how far you have come.
			var metal: Color = [Color("#5D6C93"), Color("#C98A54"), Color("#C98A54"), Color("#C9D3E6"), Color("#C9D3E6"), Ui.GOLD][mini(done_, 5)]
			Draw.paint(row, "medal", Vector2(22, 26), 19, metal)
			var goal: int = all[mini(done_, all.size() - 1)]
			var have := mini(Career.number(k), goal)
			row.draw_string(f, Vector2(52, 22), Career.mile_text(k, goal), HORIZONTAL_ALIGNMENT_LEFT, -1, 17, Color.WHITE)
			var t := "%d / %d" % [have, goal]
			row.draw_string(f, Vector2(row.size.x - f.get_string_size(t, HORIZONTAL_ALIGNMENT_LEFT, -1, 15).x, 22), t, HORIZONTAL_ALIGNMENT_LEFT, -1, 15, Ui.SOFT)
			var wide := row.size.x - 52.0
			row.draw_style_box(Ui.box(Color(0, 0, 0, 0.35), 5, Vector4()), Rect2(52, 32, wide, 10))
			var part := clampf(float(have) / goal, 0.0, 1.0)
			if part > 0.0:
				row.draw_style_box(Ui.box(Ui.GOLD if part >= 1.0 else Ui.TEAL, 5, Vector4()), Rect2(52, 32, maxf(10.0, wide * part), 10)))
		v.add_child(row)
	c[1].add_child(v)
	return c[0]


# ---- the road

func _map() -> void:
	var v := _column(Words.say("my_numbers"))
	v.add_child(_player_card())
	v.add_child(Ui.label(Words.say("miles"), 25, true, Color.WHITE))
	v.add_child(_miles_card())
	v.add_child(Ui.label(Words.say("road_goal"), 25, true, Color.WHITE))
	var r := Road.new()
	r.at = Career.step()
	r.gap = 66.0
	v.add_child(r)
	v.add_child(Ui.label(Words.say("road_soon"), 16, false, Ui.SOFT))
	v.add_child(Ui.label(Career.book().title, 25, true, Color.WHITE))
	v.add_child(Ui.label(Words.say("the_street_line"), 17, false, Ui.SOFT))
	for i in Career.matches().size():
		var m: Dictionary = Career.matches()[i]
		var free := Career.open_to(i)
		var now := free and Career.stars(m.id) == 0
		var c := _card(Ui.PANEL2 if now else Ui.PANEL)
		var h: HBoxContainer = c[1]
		h.add_child(Ui.face(m.vs if free else "nobody", 58, Ui.GOLD if now else Ui.EDGE))
		var t := VBoxContainer.new()
		t.size_flags_horizontal = SIZE_EXPAND_FILL
		t.add_theme_constant_override("separation", 0)
		t.add_child(Ui.label(("%d. %s" % [i + 1, m.name]) if free else "%d. ..." % (i + 1), 19, true, Color.WHITE))
		t.add_child(Ui.label(Words.say("need_line") % [m.need, m.balls] if free else Career.matches()[i - 1].tease, 16, false, Ui.SOFT))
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
		for k: Dictionary in Career.talks():
			if int(k.after) == i + 1:
				v.add_child(_talk_row(k))
	var next_ := _card(Color(Ui.PANEL, 0.6))
	next_[1].add_child(Ui.face("coach", 58))
	var w := Ui.label(Words.say("school_soon"), 17, false, Ui.SOFT)
	w.size_flags_horizontal = SIZE_EXPAND_FILL
	next_[1].add_child(w)
	v.add_child(next_[0])


## A talk stands a little to the right under the match after which it opened.
func _talk_row(t: Dictionary) -> Control:
	var new_ := not Career.seen(t.id)
	var m := MarginContainer.new()
	m.add_theme_constant_override("margin_left", 34)
	var b := Button.new()
	for s in ["normal", "hover", "pressed", "hover_pressed", "focus"]:
		b.add_theme_stylebox_override(s, Ui.box(Ui.PANEL2 if new_ else Color(Ui.PANEL, 0.75), 26))
	b.custom_minimum_size = Vector2(0, 54)
	b.accessibility_name = Career.name_of(t.who) + ": " + t.title
	b.mouse_filter = MOUSE_FILTER_PASS
	var f := Ui.face(t.who, 42, Ui.GOLD if new_ else Ui.EDGE)
	f.position = Vector2(6, 6)
	b.add_child(f)
	var l := Ui.label(t.title, 17, true, Color.WHITE if new_ else Ui.SOFT)
	l.position = Vector2(60, 14)
	l.autowrap_mode = TextServer.AUTOWRAP_OFF
	b.add_child(l)
	b.pressed.connect(func() -> void: talk.emit(t.id))
	m.add_child(b)
	return m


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
	_bats(v)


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

func _bats(v: VBoxContainer) -> void:
	v.add_child(Ui.label(Words.say("tab_bat"), 26, true, Color.WHITE))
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
		t.add_child(Ui.label(Words.goal(x.what, int(x.need)), 19, true, Color.WHITE))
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
			if not full:
				for l: Label in b.find_children("*", "Label", true, false):
					l.add_theme_color_override("font_color", Ui.SOFT)
			c[1].add_child(b)
		v.add_child(c[0])


# ---- the book: what Asha wrote, and every shot you have played

var _side := 0


func _book() -> void:
	var v := _column(Words.say("tab_book"))
	var tabs := HBoxContainer.new()
	tabs.add_theme_constant_override("separation", 10)
	tabs.add_theme_constant_override("separation", 8)
	for i in 3:
		var b := Ui.big(Words.say(["book_story", "book_people", "book_shots"][i]) + (" %d/%d" % [Career.shots().size(), Shots.ALL.size()] if i == 2 else ""), 0 if i == _side else 1, 16)
		b.size_flags_horizontal = SIZE_EXPAND_FILL
		b.custom_minimum_size = Vector2(0, 52)
		b.pressed.connect(func() -> void:
			_side = i
			sounds.play("page", -6.0)
			show_page("book"))
		tabs.add_child(b)
	v.add_child(tabs)
	if _side == 0:
		var all := Career.pages()
		all.reverse()
		for p: Dictionary in all:
			v.add_child(_page(p))
		if all.is_empty():
			v.add_child(Ui.label(Words.say("book_empty"), 18, false, Ui.SOFT))
		return
	if _side == 1:
		for w: Dictionary in Career.book().who:
			var facts := Career.known_of(w.who)
			if not facts.is_empty():
				v.add_child(_person(w.who, facts, w.lines.size()))
		return
	var grid := GridContainer.new()
	grid.columns = 2
	grid.add_theme_constant_override("h_separation", 10)
	grid.add_theme_constant_override("v_separation", 10)
	v.add_child(grid)
	for name_: String in Shots.ALL:
		grid.add_child(_shot_card(name_, Career.shots().has(name_)))


func _person(who: String, facts: Array, all: int) -> Control:
	var c := _card(Ui.PANEL)
	var f := Ui.face(who, 72, Ui.GOLD)
	f.size_flags_vertical = SIZE_SHRINK_BEGIN
	c[1].add_child(f)
	var t := VBoxContainer.new()
	t.size_flags_horizontal = SIZE_EXPAND_FILL
	t.add_theme_constant_override("separation", 3)
	var top := HBoxContainer.new()
	var n := Ui.label(Career.name_of(who), 20, true, Color.WHITE)
	n.size_flags_horizontal = SIZE_EXPAND_FILL
	top.add_child(n)
	var have := Career.hearts(who)
	var hearts := Control.new()
	hearts.custom_minimum_size = Vector2(Career.HEARTS * 19, 22)
	hearts.mouse_filter = MOUSE_FILTER_IGNORE
	hearts.draw.connect(func() -> void:
		for i in Career.HEARTS:
			Draw.paint(hearts, "heart", Vector2(9 + i * 19, 13), 7.5, Color("#F0605A") if i < have else Color(Ui.SOFT, 0.25)))
	top.add_child(hearts)
	t.add_child(top)
	for l: String in facts:
		t.add_child(Ui.label(l, 16, false, Ui.INK))
	if facts.size() < all:
		t.add_child(Ui.label(Words.say("more_to_know"), 15, false, Color(Ui.SOFT, 0.7)))
	c[1].add_child(t)
	return c[0]


## A sheet of a school book, with blue lines and a red edge.
func _page(p: Dictionary) -> Control:
	var c := PanelContainer.new()
	var paper := Ui.box(Color("#F3ECD8"), 6, Vector4(48, 14, 18, 18))
	c.add_theme_stylebox_override("panel", paper)
	c.mouse_filter = MOUSE_FILTER_PASS
	c.draw.connect(func() -> void:
		var y := 48.0
		while y < c.size.y - 4.0:
			c.draw_line(Vector2(8, y), Vector2(c.size.x - 8, y), Color(0.35, 0.50, 0.75, 0.30), 1.0, true)
			y += 27.0
		c.draw_line(Vector2(38, 0), Vector2(38, c.size.y), Color(0.80, 0.25, 0.25, 0.45), 1.4, true)
		for k in 3:
			c.draw_circle(Vector2(19, c.size.y * (0.2 + 0.3 * k)), 6.0, Ui.DEEP, true, -1.0, true))
	var v := VBoxContainer.new()
	v.add_theme_constant_override("separation", 4)
	v.add_child(Ui.label(p.title, 20, true, Color("#8A2F23")))
	v.add_child(Ui.label(p.text, 18, false, Color("#2B3557")))
	c.add_child(v)
	return c


func _shot_card(name_: String, known: bool) -> Control:
	var c := PanelContainer.new()
	c.add_theme_stylebox_override("panel", Ui.panel(Ui.PANEL2 if known else Color(Ui.PANEL, 0.7), 16, Vector4(10, 10, 10, 10)))
	c.size_flags_horizontal = SIZE_EXPAND_FILL
	c.mouse_filter = MOUSE_FILTER_PASS
	var v := VBoxContainer.new()
	v.add_theme_constant_override("separation", 2)
	var pic := Control.new()
	pic.custom_minimum_size = Vector2(0, 132)
	pic.mouse_filter = MOUSE_FILTER_IGNORE
	var sheet: Texture2D = load("res://look/story/shots.png")
	var nr := Shots.ALL.find(name_)
	pic.draw.connect(func() -> void:
		# He stands in a soft light, on a floor. A shot nobody has seen from you yet is only a shape.
		var m := pic.size * Vector2(0.5, 1.0)
		if known:
			for i in 4:
				pic.draw_circle(m - Vector2(0, 62), 62.0 - i * 11.0, Color(0.45, 0.66, 1.0, 0.055), true, -1.0, true)
		pic.draw_set_transform(m - Vector2(0, 5), 0.0, Vector2(1.0, 0.16))
		pic.draw_circle(Vector2(), 46, Color(0, 0, 0, 0.34), true, -1.0, true)
		pic.draw_set_transform(Vector2())
		pic.draw_texture_rect_region(sheet, Rect2(m.x - 65, pic.size.y - 131, 130, 130), Rect2(nr % 5 * 256, nr / 5 * 256, 256, 256), Color.WHITE if known else Color(0.10, 0.17, 0.33, 0.95))
		# Where the ball goes.
		var o := Vector2(17, 17)
		var tint := Ui.GOLD if known else Color(Ui.SOFT, 0.35)
		pic.draw_circle(o, 16, Color(Ui.DEEP, 0.55), true, -1.0, true)
		pic.draw_arc(o, 16, 0, TAU, 36, Color(Color.WHITE, 0.45 if known else 0.15), 1.2, true)
		var a := deg_to_rad(Shots.way(name_))
		var d := Vector2(sin(a), -cos(a))
		var side := Vector2(-d.y, d.x)
		pic.draw_line(o - d * 9.0, o + d * 7.0, tint, 2.2, true)
		pic.draw_colored_polygon(PackedVector2Array([o + d * 12.5, o + d * 5.0 + side * 4.6, o + d * 5.0 - side * 4.6]), tint))
	v.add_child(pic)
	var n := Ui.label(Words.say("shot_" + name_), 17, true, Color.WHITE if known else Ui.SOFT)
	n.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	v.add_child(n)
	var l := Ui.label(Words.say("shot_%s_how" % name_), 14, false, Ui.SOFT)
	l.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	v.add_child(l)
	c.add_child(v)
	return c
