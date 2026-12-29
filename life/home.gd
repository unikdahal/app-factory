class_name Home
extends Control
## The street is the menu. You stand in it; around you is what you can do. Four more pages slide over it.

signal play_match(index: int)
signal practice
signal talk(id: String)
signal settings
signal try_bat(b: Dictionary)
signal drill(kind: String)
signal read(i: int)
signal try_shot(name_: String)

var stage: Stage
var sounds: Sounds
var page := "home"
var _top: Control
var _coins: PanelContainer
var _body: Control
var _nav: HBoxContainer
var _wall: TextureRect
var _tabs := {}
var _wide := 360.0                       # the column of the page: on a tablet it stays as wide as one can read
var _at := {}                            # how far down each page was, so that it stays there after a tap
var _shown_page := ""
var _from := "home"                      # the page with a tab from which coins, stars or sides were opened
var _side_map := 0
var _side_train := 0
var _coins_shown := -1
const ORDER := ["home", "map", "book", "train", "goals", "coins", "stars", "sides"]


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
	# The wall behind the pages: night blue with a little light from above.
	_wall = TextureRect.new()
	var wg := GradientTexture2D.new()
	wg.fill = GradientTexture2D.FILL_RADIAL
	wg.fill_from = Vector2(0.5, 0.0)
	wg.fill_to = Vector2(0.5, 1.1)
	wg.width = 128
	wg.height = 128
	wg.gradient = Gradient.new()
	wg.gradient.colors = PackedColorArray([Color("#15274F"), Color("#0A1428")])
	_wall.texture = wg
	_wall.stretch_mode = TextureRect.STRETCH_SCALE
	_wall.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	_wall.mouse_filter = MOUSE_FILTER_IGNORE
	_wall.visible = false
	_wall.set_anchors_and_offsets_preset(PRESET_FULL_RECT)
	add_child(_wall)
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
		var on := page == name_ or page in ["coins", "stars", "sides"] and _from == name_
		var c := b.size * Vector2(0.5, 0.36)
		if on:
			b.draw_style_box(Ui.box(Color(Ui.GOLD, 0.16), 16), Rect2(b.size.x * 0.5 - 27, 5, 54, 36))
		Draw.paint(b, icon, c, 12.5, Ui.GOLD if on else Ui.SOFT)
		var f := Ui.font(true)
		var text: String = Words.say("tab_" + name_)
		var w := f.get_string_size(text, HORIZONTAL_ALIGNMENT_LEFT, -1, 16).x
		b.draw_string(f, Vector2(b.size.x * 0.5 - w * 0.5, 59), text, HORIZONTAL_ALIGNMENT_LEFT, -1, 16, Ui.GOLD if on else Color("#D3DDF2"))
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
	_street(true)


## Behind a page nobody sees the street. It is not drawn then: the phone stays cool.
func _street(on: bool) -> void:
	get_viewport().disable_3d = not on
	_wall.visible = not on


func _layout() -> void:
	var low := Ui.low_edge(self)
	_wide = minf(size.x, 560.0)
	var x := (size.x - _wide) * 0.5
	_nav.position = Vector2(x + 4, size.y - 70 - low)
	_nav.size = Vector2(_wide - 8, 68)
	var back: Panel = get_node("navback")
	back.position = Vector2(0, size.y - 74 - low)
	back.size = Vector2(size.x, 74 + low)
	_body.position = Vector2(x, Ui.top_notch(self) + 64)
	_body.size = Vector2(_wide, size.y - 74 - low - _body.position.y)
	_top.position = Vector2(x, Ui.top_notch(self))
	_top.size = Vector2(_wide, 58)
	if visible:
		show_page(page)


func show_page(which: String) -> void:
	var same := which + str({"book": _side, "map": _side_map, "train": _side_train}.get(which, 0)) == _shown_page
	if not same:
		_at.erase(which)
	var was := ORDER.find(page if _shown_page != "" else which)
	page = which
	if not which in ["coins", "stars", "sides"]:
		_from = which
	if _film != "":
		_film = ""
		stage.portrait(Career.matches()[Career.next()].hour)
	_street(which == "home")
	_nav.visible = true
	get_node("navback").visible = true
	for c in _body.get_children():
		if c is ScrollContainer and same:
			_at[which] = c.scroll_vertical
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
		"coins": _coins_page()
		"stars": _stars_page()
		"sides": _sides_page()
	_shown_page = which + str({"book": _side, "map": _side_map, "train": _side_train}.get(which, 0))
	var x := (size.x - _wide) * 0.5
	if same:
		# Only numbers have changed: the page stays where it is, nothing flashes.
		_body.modulate.a = 1.0
		_body.position.x = x
		return
	# The page comes from the side where its tab is.
	_body.modulate.a = 0.0
	_body.position.x = x + (28.0 if ORDER.find(which) > was else -28.0 if ORDER.find(which) < was else 0.0)
	var t := create_tween().set_parallel()
	t.tween_property(_body, "modulate:a", 1.0, 0.18)
	t.tween_property(_body, "position:x", x, 0.18).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_OUT)


func _head() -> void:
	_coins = Ui.coin_pill(_coins_shown if _coins_shown >= 0 else Career.coins())
	_top.add_child(_coins)
	_coins.position = Vector2(12, 8)
	_over(_coins, Words.say("coins_name") % Career.coins(), show_page.bind("coins" if page != "coins" else _from))
	if _coins_shown >= 0 and _coins_shown != Career.coins():
		# The number runs to the new one.
		var l: Label = _coins.find_child("n", true, false)
		if Career.coins() > _coins_shown:
			# What he got flies up into the purse.
			var got := Ui.label("+%d" % (Career.coins() - _coins_shown), 30, true, Ui.GOLD)
			got.autowrap_mode = TextServer.AUTOWRAP_OFF
			got.position = Vector2(_wide * 0.5 - 30.0, 300.0)
			got.mouse_filter = MOUSE_FILTER_IGNORE
			_top.add_child(got)
			var fly := create_tween()
			fly.tween_interval(0.25)
			fly.tween_property(got, "position", Vector2(30, 14), 0.45).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_IN)
			fly.parallel().tween_property(got, "modulate:a", 0.0, 0.12).set_delay(0.38)
			fly.tween_callback(got.queue_free)
			for q in 4:
				get_tree().create_timer(0.62 + q * 0.07).timeout.connect(func() -> void: sounds.play("coin", -2.0, 0.94 + 0.09 * q))
		var from := _coins_shown
		var to := Career.coins()
		l.create_tween().tween_method(func(v: float) -> void: l.text = Ui.thousands(roundi(v)), float(from), float(to), 0.4)      # it ends when the number goes
	_coins_shown = Career.coins()
	var gear := Button.new()
	gear.accessibility_name = Words.say("settings")
	gear.add_theme_stylebox_override("normal", Ui.box(Color(Ui.DEEP, 0.78), 22))
	gear.add_theme_stylebox_override("hover", Ui.box(Color(Ui.DEEP, 0.78), 22))
	gear.add_theme_stylebox_override("pressed", Ui.box(Ui.PANEL2, 22))
	gear.size = Vector2(48, 44)
	gear.position = Vector2(_wide - 60, 8)
	var i := Draw.icon("gear", 28, Color.WHITE)
	i.position = Vector2(10, 8)
	gear.add_child(i)
	gear.pressed.connect(func() -> void: settings.emit())
	_top.add_child(gear)
	var st := HBoxContainer.new()
	st.add_theme_constant_override("separation", 5)
	st.add_child(Draw.icon("star", 26))
	var l := Ui.label("%d / %d" % [Career.all_stars(), Career.matches().size() * 3 * Career.opened()], 19, true, Color.WHITE)
	l.autowrap_mode = TextServer.AUTOWRAP_OFF
	st.add_child(l)
	var p := PanelContainer.new()
	p.add_theme_stylebox_override("panel", Ui.box(Color(Ui.DEEP, 0.78), 22, Vector4(8, 7, 14, 7)))
	p.custom_minimum_size.y = 44
	p.add_child(st)
	_top.add_child(p)
	p.position = Vector2(_wide - 60 - 116, 8)
	_over(p, Words.say("stars_name") % Career.all_stars(), show_page.bind("stars" if page != "stars" else _from))


## An unseen button over something that is drawn, with a name for people who listen to the page.
func _over(c: Control, name_: String, act: Callable) -> void:
	var b := Button.new()
	for s in ["normal", "hover", "pressed", "hover_pressed"]:
		b.add_theme_stylebox_override(s, StyleBoxEmpty.new())
	b.accessibility_name = name_
	b.mouse_filter = MOUSE_FILTER_PASS
	b.set_anchors_and_offsets_preset(PRESET_FULL_RECT)
	b.pressed.connect(func() -> void:
		sounds.play("tap", -8.0)
		Phone.tick(1)
		act.call())
	c.add_child(b)


## A long page melts away at both ends. Nothing is cut through the middle of a letter.
func _soft_edges() -> Control:
	var c := Control.new()
	c.size = _body.size
	c.mouse_filter = MOUSE_FILTER_IGNORE
	c.draw.connect(func() -> void:
		for e: Array in [[-2.0, 16.0, Color("#14264D")], [c.size.y + 1.0, c.size.y - 17.0, Color("#0A152B")]]:
			var full: Color = e[2]
			var none := Color(full, 0.0)
			c.draw_polygon(PackedVector2Array([Vector2(0, e[0]), Vector2(c.size.x, e[0]), Vector2(c.size.x, e[1]), Vector2(0, e[1])]), PackedColorArray([full, full, none, none])))
	return c


func _column(title: String, line := "") -> VBoxContainer:
	var s := ScrollContainer.new()
	s.horizontal_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
	s.size = _body.size
	_body.add_child(s)
	_body.add_child(_soft_edges())
	if _at.has(page):
		s.set_deferred.call_deferred("scroll_vertical", int(_at[page]))
	var m := MarginContainer.new()
	m.size_flags_horizontal = SIZE_EXPAND_FILL
	for k in ["left", "right"]:
		m.add_theme_constant_override("margin_" + k, 14)
	m.add_theme_constant_override("margin_bottom", 24)
	s.add_child(m)
	var v := VBoxContainer.new()
	v.add_theme_constant_override("separation", 12)
	m.add_child(v)
	if page in ["coins", "stars", "sides"]:
		# These three are opened from somewhere: an arrow leads back there.
		var row := HBoxContainer.new()
		row.add_theme_constant_override("separation", 6)
		var b := Button.new()
		for k in ["normal", "hover", "pressed", "hover_pressed", "focus"]:
			b.add_theme_stylebox_override(k, StyleBoxEmpty.new())
		b.custom_minimum_size = Vector2(44, 44)
		b.accessibility_name = Words.say("back")
		b.draw.connect(func() -> void: b.draw_polyline(PackedVector2Array([Vector2(26, 11), Vector2(14, 22), Vector2(26, 33)]), Color.WHITE, 4.0, true))
		b.pressed.connect(func() -> void:
			sounds.play("tap", -8.0)
			show_page(_from))
		row.add_child(b)
		var t := Ui.label(title, 30, true, Color.WHITE)
		t.size_flags_horizontal = SIZE_EXPAND_FILL
		row.add_child(t)
		v.add_child(row)
	elif title != "":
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
	# He is touched: he answers.
	var him := Control.new()
	him.position = Vector2(_wide * 0.18, 150)
	him.size = Vector2(_wide * 0.64, _body.size.y - 330)
	him.mouse_filter = MOUSE_FILTER_PASS
	_body.add_child(him)
	_over(him, Words.say("him_name"), func() -> void:
		stage.touched()
		sounds.speak("you", "Hm? Hey!", -12.0))
	_body.add_child(_road_strip())
	var c := _card(Color(Ui.PANEL, 0.94))
	var card: PanelContainer = c[0]
	var v := VBoxContainer.new()
	v.size_flags_horizontal = SIZE_EXPAND_FILL
	v.add_theme_constant_override("separation", -2)
	var foe := VBoxContainer.new()
	foe.add_theme_constant_override("separation", -4)
	foe.size_flags_vertical = SIZE_SHRINK_CENTER
	foe.add_child(Ui.face(m.vs, 58, Ui.GOLD))
	if Career.sheet() != [] and not over_:
		_body.add_child(_sheet_note())
	var foe_ := Ui.label(Words.say("against") % Career.name_of(m.vs), 14, true, Color("#D3DDF2"))
	foe_.autowrap_mode = TextServer.AUTOWRAP_OFF
	foe_.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	foe.add_child(foe_)
	foe.custom_minimum_size.x = 66
	foe_.clip_text = true
	c[1].add_child(foe)
	v.custom_minimum_size.x = _wide - 28 - 28 - 66 - 14
	var was := Career.waiting_match()
	if not was.is_empty():
		# A match that was left in the middle comes first.
		i = int(was.i)
		m = Career.matches()[i]
	v.add_child(Ui.label((Words.say("episode") % (i + 1) + ": " if not over_ or not was.is_empty() else "") + m.name, 21, true, Color.WHITE))
	if not was.is_empty():
		var d := Career.measure(was.results)
		d.runs += int(was.get("wides", 0))
		var left := int(m.balls) - int(d.balls)
		v.add_child(Ui.label(Words.say("match_waits") % [d.runs, int(m.need), Words.say("ball_one") if left == 1 else Words.say("balls_n") % left], 16, true, Ui.GOLD))
	else:
		v.add_child(Ui.label(need_of(m), 16, true, Ui.GOLD))
		# The question that is still open. It was asked at the end of the last scene.
		v.add_child(Ui.label(Career.matches()[i - 1].tease if i > 0 and not over_ else (Career.street_line(i) if over_ else Words.say("first_question" if Career.chapter() == 0 else "first_question_2")), 16, false, Color("#D3DDF2")))
	for l: Label in v.get_children():
		l.custom_minimum_size.x = v.custom_minimum_size.x
	c[1].add_child(v)
	_body.add_child(card)
	card.size = Vector2(_wide - 28, 0)
	var lay := func() -> void: card.position = Vector2(14, _body.size.y - 90 - card.size.y)
	card.resized.connect(lay)
	lay.call()
	_faces()
	var go := Ui.big(Words.say("go_on_match" if not was.is_empty() else "go_story" if not over_ else "play"), 0, 25)
	go.size = Vector2(_wide - 28 - 116, 68)
	go.position = Vector2(14, _body.size.y - 80)
	go.pressed.connect(func() -> void: play_match.emit(i))
	_body.add_child(go)
	var pr := Ui.big(Words.say("practice"), 1, 18)
	pr.size = Vector2(106, 68)
	pr.position = Vector2(_wide - 14 - 106, _body.size.y - 80)
	pr.pressed.connect(func() -> void: practice.emit())
	_body.add_child(pr)


## A corner of Thursday's sheet on the page: the number, in pencil or in ink.
func _sheet_note() -> Control:
	var x := Career.sheet()
	var q := Control.new()
	q.size = Vector2(118, 74)
	q.position = Vector2(_wide - 14 - 118, 132)
	q.rotation = 0.05
	q.mouse_filter = MOUSE_FILTER_IGNORE
	var say_: String = Words.say("sheet_none") if x[0] == "" else Words.say("sheet_" + x[1]) % x[0]
	q.accessibility_name = say_
	q.draw.connect(func() -> void:
		q.draw_rect(Rect2(3, 4, 118, 74), Color(0, 0, 0, 0.28))
		q.draw_rect(Rect2(0, 0, 118, 74), Color("#EFE8D6"))
		for i in 4:
			q.draw_line(Vector2(8, 18 + i * 15), Vector2(110, 18 + i * 15), Color(0.35, 0.45, 0.65, 0.28), 1.0)
		q.draw_circle(Vector2(59, 5), 3.6, Color("#B23A30"), true, -1.0, true)
		var ink := Color("#1D3F8F") if x[1] == "ink" else Color(0.32, 0.32, 0.36, 0.55 if x[1] == "thin" else 0.85)
		var f := Ui.hand()
		var no: String = x[0] + "." if x[0] != "" else "—"
		q.draw_string(f, Vector2(12, 50), no, HORIZONTAL_ALIGNMENT_LEFT, -1, 34, ink)
		if x[0] != "":
			PaperArt.my_line(q, Vector2(24 + f.get_string_size(no, HORIZONTAL_ALIGNMENT_LEFT, -1, 34).x, 48), 19, ink, 104.0 - f.get_string_size(no, HORIZONTAL_ALIGNMENT_LEFT, -1, 34).x))
	return q


static func need_of(m: Dictionary) -> String:
	var more: String = m.line if m.has("line") else Words.say("rule_" + m.rule) if m.get("rule", "") != "" else ""
	return Words.say("need_line") % [m.need, m.balls] + ("  ·  " + more if more != "" else "")


## Everybody who waits for a word: a row of faces. The first one says why.
func _faces() -> void:
	var fresh := Career.talks(true)
	var y := 86.0
	if Store.full:
		var w_ := Ui.label(Words.say("phone_full"), 16, true, Color.WHITE)
		w_.add_theme_stylebox_override("normal", Ui.box(Color("#B3402F"), 16, Vector4(14, 6, 14, 7)))
		w_.position = Vector2(14, y)
		w_.size.x = _wide - 28
		_body.add_child(w_)
		y += 44.0
	if not fresh.is_empty():
		fresh.reverse()
		var t: Dictionary = fresh[0]
		var b := Button.new()
		for s in ["normal", "hover", "pressed", "hover_pressed", "focus"]:
			b.add_theme_stylebox_override(s, Ui.box(Color(Ui.DEEP, 0.92), 30))
		b.accessibility_name = "%s. %s" % [t.why, t.title]
		var f := Ui.face(t.who, 50, Ui.GOLD)
		f.position = Vector2(5, 5)
		b.add_child(f)
		var h := Ui.font(true)
		var room := _wide - 28.0 - 66.0 - 26.0 - 58.0 * mini(fresh.size() - 1, 2)
		var name_: String = Career.name_of(t.who)
		var a := Ui.label(name_, 16, true, Ui.GOLD)
		a.position = Vector2(66, 4)
		a.autowrap_mode = TextServer.AUTOWRAP_OFF
		b.add_child(a)
		var px := maxi(15, Ui.fit(h, t.title, room, 18))
		var w := Ui.label(t.title, px, true, Color.WHITE)
		w.position = Vector2(66, 4.0 + 21.0 * Ui.letters())
		w.size.x = room
		w.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART if h.get_string_size(t.title, HORIZONTAL_ALIGNMENT_LEFT, -1, px).x > room else TextServer.AUTOWRAP_OFF
		b.add_child(w)
		var wide := maxf(h.get_string_size(name_, HORIZONTAL_ALIGNMENT_LEFT, -1, 16).x, h.get_string_size(t.title, HORIZONTAL_ALIGNMENT_LEFT, -1, px).x)
		wide = minf(wide, room) + 90.0
		b.size = Vector2(wide * lerpf(1.0, 1.2, (Ui.letters() - 1.0) / 0.3) if Ui.letters() > 1.0 else wide, (60 if w.autowrap_mode == TextServer.AUTOWRAP_OFF else 78) * lerpf(1.0, 1.22, (Ui.letters() - 1.0) / 0.3))
		wide = b.size.x
		b.position = Vector2(14, y)
		b.pressed.connect(func() -> void: talk.emit(t.id))
		_body.add_child(b)
		for i in range(1, mini(fresh.size(), 3)):
			var o: Dictionary = fresh[i]
			var q := Control.new()
			q.size = Vector2(50, 50)
			q.position = Vector2(14 + wide + 8 + (i - 1) * 56, y + 5)
			q.add_child(Ui.face(o.who, 50, Ui.GOLD))
			_body.add_child(q)
			_over(q, "%s. %s" % [o.why, o.title], func() -> void: talk.emit(o.id))
		y += b.size.y + 10.0
	if Career.waiting_goals() > 0:
		# A small sign over the tab "Goals". It never lies on him.
		var b := Ui.big(Words.say("goal_ready"), 0, 15)
		b.custom_minimum_size = Vector2(64, 40)
		b.pressed.connect(show_page.bind("goals"))
		_body.add_child(b)
		b.reset_size()
		b.position = Vector2(_wide - 14 - b.size.x, 84.0 if fresh.is_empty() else y)


## Where all this goes: seven steps, the cup at the end. It stands on the home page all the time.
func _road_strip() -> Button:
	var b := Button.new()
	for s in ["normal", "hover", "pressed", "hover_pressed", "focus"]:
		b.add_theme_stylebox_override(s, Ui.box(Color(Ui.DEEP, 0.80), 20))
	b.position = Vector2(14, 6)
	b.size = Vector2(_wide - 28, 70)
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


# ---- coins: where they come from. Stars: what they open.

func _coins_page() -> void:
	var v := _column(Words.say("coins_head"), Words.say("coins_line"))
	var c := _card(Ui.PANEL)
	var t := VBoxContainer.new()
	t.size_flags_horizontal = SIZE_EXPAND_FILL
	t.add_theme_constant_override("separation", 8)
	var last_day := ""
	for e: Array in Career.earned():
		var h := HBoxContainer.new()
		var day := _day_of(int(e[2]) if e.size() > 2 else -1)
		if day != "" and day != last_day:
			last_day = day
			t.add_child(Ui.label(day, 15, true, Ui.SOFT))
		var a := Ui.label(e[1], 17, false, Color.WHITE)
		a.size_flags_horizontal = SIZE_EXPAND_FILL
		h.add_child(a)
		h.add_child(Draw.icon("coin", 20))
		var n := Ui.label("+%d" % int(e[0]), 18, true, Ui.GOLD)
		n.autowrap_mode = TextServer.AUTOWRAP_OFF
		h.add_child(n)
		t.add_child(h)
	if Career.earned().is_empty():
		t.add_child(Ui.label(Words.say("coins_none"), 17, false, Ui.SOFT))
	c[1].add_child(t)
	v.add_child(c[0])


static func _day_of(day: int) -> String:
	if day < 0:
		return ""
	var ago := Career.day_now() - day
	return Words.say("today" if ago <= 0 else "yesterday") if ago < 2 else Words.say("days_ago") % ago


func _stars_page() -> void:
	var v := _column(Words.say("stars_head"), Words.say("stars_line" if Career.opened() < 2 else "stars_line_2"))
	for x: Array in [[9, "stars_9"], [18, "stars_18"], [30, "stars_30"]]:
		var got := Career.all_stars() >= int(x[0])
		var c := _card(Ui.PANEL2 if got else Ui.PANEL)
		var q := VBoxContainer.new()
		var st_ := Control.new()
		st_.custom_minimum_size = Vector2(58, 58)
		st_.draw.connect(func() -> void:
			Draw.paint(st_, "star" if got else "star_off", Vector2(29, 29), 27, Ui.GOLD if got else Color("#5470AE"))
			var f := Ui.font(true)
			var w := f.get_string_size(str(x[0]), HORIZONTAL_ALIGNMENT_LEFT, -1, 21).x
			st_.draw_string(f, Vector2(29 - w * 0.5, 38), str(x[0]), HORIZONTAL_ALIGNMENT_LEFT, -1, 21, Color("#3A2300") if got else Color.WHITE))
		q.add_child(st_)
		c[1].add_child(q)
		var t := VBoxContainer.new()
		t.size_flags_horizontal = SIZE_EXPAND_FILL
		t.size_flags_vertical = SIZE_SHRINK_CENTER
		t.add_child(Ui.label(Words.say(x[1]), 20, true, Color.WHITE))
		t.add_child(Ui.label(Words.say(x[1] + "_line"), 16, false, Color("#D3DDF2")))
		if not got:
			t.add_child(Ui.label(Words.say("stars_missing") % (int(x[0]) - Career.all_stars()), 16, true, Ui.GOLD))
		c[1].add_child(t)
		v.add_child(c[0])


# ---- the career: who you are, what you have done, the way to the cup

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
	w.add_child(Ui.label(Career.next_rank(), 16, false, Ui.GOLD))
	top_.add_child(w)
	var no := Ui.label("14", 46, true, Color(Ui.TEAL, 0.95))
	no.autowrap_mode = TextServer.AUTOWRAP_OFF
	no.size_flags_vertical = SIZE_SHRINK_CENTER
	top_.add_child(no)
	v.add_child(top_)
	if Career.number("matches") == 0:
		v.add_child(Ui.label(Words.say("numbers_none"), 17, false, Color("#D3DDF2")))
	else:
		var g := GridContainer.new()
		g.columns = 4 if _wide > 480.0 else 3
		g.add_theme_constant_override("h_separation", 6)
		g.add_theme_constant_override("v_separation", 6)
		for k: String in ["matches", "wins", "best", "runs", "balls", "rate", "perfect", "fours", "sixes"]:
			var p := PanelContainer.new()
			p.add_theme_stylebox_override("panel", Ui.box(Color(Ui.DEEP, 0.55), 12, Vector4(4, 5, 4, 7)))
			p.size_flags_horizontal = SIZE_EXPAND_FILL
			var q := VBoxContainer.new()
			q.add_theme_constant_override("separation", -5)
			for l: Label in [Ui.label(str(Career.number(k)), 25, true, Color.WHITE), Ui.label(Words.say("n_" + k), 15, false, Color("#D3DDF2"))]:
				l.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
				l.autowrap_mode = TextServer.AUTOWRAP_OFF
				q.add_child(l)
			p.add_child(q)
			g.add_child(p)
		v.add_child(g)
	c[1].add_child(v)
	return c[0]


## A page from the coach's book: your last innings, in his hand.
func _coach_page() -> Control:
	var all := Career.innings()
	var q := Control.new()
	q.custom_minimum_size = Vector2(0, 34.0 + 31.0 * all.size())
	q.mouse_filter = MOUSE_FILTER_PASS
	var said := PackedStringArray()
	for x: Array in all:
		said.append(MatchDone.innings_text(int(x[1]), int(x[2]), int(x[3])))
	q.accessibility_name = Words.say("coach_book") + ": " + ", ".join(said)
	q.draw.connect(func() -> void:
		var f := Ui.hand()
		var r := Rect2(Vector2(2, 2), q.size - Vector2(4, 6))
		q.draw_rect(Rect2(r.position + Vector2(2, 4), r.size), Color(0, 0, 0, 0.35))
		q.draw_rect(r, Color("#E8E0CB"))
		q.draw_line(Vector2(62, 2), Vector2(62, q.size.y - 4), Color(0.75, 0.25, 0.22, 0.40), 1.2, true)
		for i in all.size():
			var y := 40.0 + 31.0 * i
			q.draw_line(Vector2(4, y + 6), Vector2(q.size.x - 4, y + 6), Color(0.30, 0.45, 0.72, 0.30), 1.0, true)
			var ink := PaperArt.INK
			q.draw_string(f, Vector2(20, y), str(int(String(all[i][0]).trim_prefix("s"))) + ".", HORIZONTAL_ALIGNMENT_LEFT, -1, 19, Color(ink, 0.7))
			var no: String = str(int(all[i][1])) + ("*" if int(all[i][3]) == 0 else "")
			q.draw_string(f, Vector2(74, y), no, HORIZONTAL_ALIGNMENT_LEFT, -1, 25, ink)
			q.draw_string(f, Vector2(128, y), Words.say("innings_balls") % int(all[i][2]), HORIZONTAL_ALIGNMENT_LEFT, -1, 18, Color(ink, 0.8))
			var m: Array = Career.book_of(1).matches.filter(func(b: Dictionary) -> bool: return b.id == all[i][0])
			if not m.is_empty():
				var w := q.size.x - 236.0
				q.draw_string(f, Vector2(224, y), m[0].name, HORIZONTAL_ALIGNMENT_LEFT, -1, Ui.fit(f, m[0].name, w, 17), Color(ink, 0.6)))
	return q


## The milestones: what is done, what comes next, what it brings. Each kind has a picture, and wood turns to copper, silver and gold.
func _miles_card() -> Control:
	var c := _card(Ui.PANEL)
	var v := VBoxContainer.new()
	v.size_flags_horizontal = SIZE_EXPAND_FILL
	v.add_theme_constant_override("separation", 6)
	for k: String in Career.MILES:
		var done_ := Career.miles(k)
		var all: Array = Career.MILES[k]
		var row := Control.new()
		row.custom_minimum_size = Vector2(0, 66)
		row.mouse_filter = MOUSE_FILTER_IGNORE
		var goal: int = all[mini(done_, all.size() - 1)]
		var have := mini(Career.number(k), goal)
		row.accessibility_name = "%s, %d / %d" % [Career.mile_text(k, goal), have, goal]
		row.draw.connect(func() -> void:
			var f := Ui.font(true)
			var metal: Color = [Color("#8A6238"), Color("#C98A54"), Color("#C98A54"), Color("#C9D3E6"), Color("#C9D3E6"), Ui.GOLD][mini(done_, 5)]
			row.draw_circle(Vector2(23, 30), 22, metal.darkened(0.45), true, -1.0, true)
			row.draw_circle(Vector2(23, 28), 21, metal, true, -1.0, true)
			row.draw_arc(Vector2(23, 28), 17.5, 0, TAU, 40, metal.lightened(0.35), 1.6, true)
			Draw.paint(row, {"runs": "shoe", "fours": "placing", "sixes": "power", "perfect": "timing", "wins": "cup"}[k], Vector2(23, 28), 11.5, Color("#2A1C10"))
			row.draw_string(f, Vector2(56, 23), Career.mile_text(k, goal), HORIZONTAL_ALIGNMENT_LEFT, -1, 18, Color.WHITE)
			var t := "%d / %d" % [have, goal]
			row.draw_string(f, Vector2(56, 57), t, HORIZONTAL_ALIGNMENT_LEFT, -1, 16, Color("#D3DDF2"))
			var gift := "+%d" % (20 + 20 * mini(done_, all.size() - 1))
			var gw := f.get_string_size(gift, HORIZONTAL_ALIGNMENT_LEFT, -1, 18).x
			Draw.paint(row, "coin", Vector2(row.size.x - gw - 16, 17), 9, Color.WHITE)
			row.draw_string(f, Vector2(row.size.x - gw, 23), gift, HORIZONTAL_ALIGNMENT_LEFT, -1, 18, Ui.GOLD)
			var wide := row.size.x - 56.0
			row.draw_style_box(Ui.box(Color(0, 0, 0, 0.35), 5, Vector4()), Rect2(56, 31, wide, 9))
			var part := clampf(float(have) / goal, 0.0, 1.0)
			if part > 0.0:
				row.draw_style_box(Ui.box(Ui.GOLD if part >= 1.0 else Ui.TEAL, 5, Vector4()), Rect2(56, 31, maxf(9.0, wide * part), 9)))
		v.add_child(row)
	c[1].add_child(v)
	return c[0]


## A board in the room: one small thing from every part, and what you bought for others.
func _shelf_card() -> Control:
	var c := _card(Color("#4A3320"))
	var v := VBoxContainer.new()
	v.size_flags_horizontal = SIZE_EXPAND_FILL
	v.add_theme_constant_override("separation", 8)
	var g := GridContainer.new()
	g.columns = 6
	g.add_theme_constant_override("h_separation", 4)
	g.add_theme_constant_override("v_separation", 10)
	var line := Ui.label(Words.say("shelf_line"), 16, false, Color("#F0E2C6"))
	var all := []
	for n in Career.opened():
		all.append_array(Career.book_of(n).shelf.map(func(x: Dictionary) -> Dictionary: return {"have": Career.done_to(int(x.after), n), "icon": x.icon, "name": x.name, "line": x.line, "after": int(x.after)}))
	for t: Dictionary in Career.book().shop:
		if t.kind == "room":
			all.append({"have": Career.has(t.id), "icon": t.icon, "name": t.name, "line": t.line, "room": true})
	for x: Dictionary in all:
		if x.get("room", false) and not x.have:
			continue
		var q := Control.new()
		q.custom_minimum_size = Vector2((_wide - 28 - 28 - 20 - 12) / 6.0, 50)
		q.draw.connect(func() -> void:
			var m := Vector2(q.size.x * 0.5, 21)
			q.draw_rect(Rect2(-2, 42, q.size.x + 4, 6), Color("#7A5530"))
			q.draw_rect(Rect2(-2, 48, q.size.x + 4, 2), Color("#2A1B10"))
			if x.have:
				q.draw_circle(Vector2(m.x, 41), 12, Color(0, 0, 0, 0.18), true, -1.0, true)
				Draw.paint(q, x.icon, m, 16, Color("#F3D9A4"))
			else:
				# A shadow of what will stand here, and after which part.
				Draw.paint(q, x.icon, m, 15, Color(0, 0, 0, 0.30))
				var no := str(int(x.get("after", 0)))
				q.draw_string(Ui.font(true), m + Vector2(-Ui.font(true).get_string_size(no, HORIZONTAL_ALIGNMENT_LEFT, -1, 15).x * 0.5, 6), no, HORIZONTAL_ALIGNMENT_LEFT, -1, 15, Color(1, 1, 1, 0.55)))
		var none: String = Words.say("shelf_part") % int(x.get("after", 0)) if not x.have else ""
		_over(q, x.name if x.have else none, func() -> void: line.text = ("%s. %s" % [x.name, x.line]) if x.have else none)
		g.add_child(q)
	v.add_child(g)
	v.add_child(line)
	c[1].add_child(v)
	return c[0]


func _map() -> void:
	var v := _column("")
	_parts(v, [Words.say("map_parts"), Words.say("map_me"), Words.say("map_road")], _side_map, func(i: int) -> void: _side_map = i)
	if _side_map == 1:
		v.add_child(_player_card())
		if not Career.innings().is_empty():
			v.add_child(Ui.label(Words.say("coach_book"), 25, true, Color.WHITE))
			v.add_child(_coach_page())
		v.add_child(Ui.label(Words.say("miles"), 25, true, Color.WHITE))
		v.add_child(_miles_card())
		v.add_child(Ui.label(Words.say("shelf"), 25, true, Color.WHITE))
		v.add_child(_shelf_card())
		return
	if _side_map == 2:
		v.add_child(Ui.label(Words.say("road_goal"), 25, true, Color.WHITE))
		var r := Road.new()
		r.at = Career.step()
		r.gap = maxf(66.0, (_body.size.y - 150.0) / Road.STEPS.size())
		v.add_child(r)
		if Career.opened() < 2:
			v.add_child(_gate())
		return
	if Career.opened() > 1:
		# Two chapters: one can always go back to the street.
		_parts(v, range(Career.opened()).map(func(n: int) -> String: return "%d. " % (n + 1) + Words.say("chapter_%d" % (n + 1)) + "  %d/36" % Career.stars_in(n)), Career.chapter(), func(n: int) -> void: Career.turn_to(n))
	v.add_child(Ui.label(Career.book().title, 25, true, Color.WHITE))
	v.add_child(_three_stars({}))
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
		t.add_child(Ui.label(("%d. %s" % [i + 1, m.name]) if free else Words.say("episode") % (i + 1), 19, true, Color.WHITE))
		t.add_child(Ui.label(need_of(m) if free else Career.matches()[i - 1].tease, 16, false, Color("#D3DDF2")))
		if free and m.has("goal") and Career.stars(m.id) < 3:
			t.add_child(Ui.label("★ " + Words.goal(m.goal[0], int(m.goal[1])), 15, false, Ui.GOLD))
		if Career.stars(m.id) > 0:
			var row := HBoxContainer.new()
			row.add_theme_constant_override("separation", 6)
			row.add_child(_stars(Career.stars(m.id), 19))
			if Career.gold(m.id):
				row.add_child(Draw.icon("cup", 19, Ui.GOLD))
			# The scenes of this part, once more.
			var again := Ui.button(Words.say("read"))
			again.custom_minimum_size = Vector2(66, 44)
			again.add_theme_font_size_override("font_size", 15)
			again.pressed.connect(func() -> void: read.emit(i))
			row.add_child(again)
			t.add_child(row)
			var b := Career.best_of(m.id)
			if b.has("balls"):
				t.add_child(Ui.label(Words.say("best_line") % [int(b.runs), int(b.balls)], 15, false, Ui.TEAL))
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
		if now:
			_go_to(c[0])


## The page opens where you are, not at its beginning.
func _go_to(c: Control) -> void:
	if _at.has("map") or c.get_index() < 5:
		return
	await get_tree().process_frame
	await get_tree().process_frame
	if not is_instance_valid(c) or not c.is_inside_tree():
		return
	var up := c.get_parent()
	while up != null and not up is ScrollContainer:
		up = up.get_parent()
	if up is ScrollContainer:
		(up as ScrollContainer).scroll_vertical = maxi(0, int(c.position.y - 90.0))


## Three stars, each with its own line. For one match, or for all of them.
func _three_stars(m: Dictionary) -> Control:
	var c := _card(Color(Ui.PANEL, 0.7))
	var v := VBoxContainer.new()
	v.size_flags_horizontal = SIZE_EXPAND_FILL
	v.add_theme_constant_override("separation", 5)
	for k: String in ["star_rule_1", "star_rule_2", "star_rule_3", "star_rule_gold"]:
		var h := HBoxContainer.new()
		h.add_theme_constant_override("separation", 10)
		var i := Draw.icon("cup" if k == "star_rule_gold" else "star", 22, Ui.GOLD)
		i.size_flags_vertical = SIZE_SHRINK_CENTER
		h.add_child(i)
		var l := Ui.label(Words.say(k), 16, false, Color.WHITE)
		l.size_flags_horizontal = SIZE_EXPAND_FILL
		h.add_child(l)
		v.add_child(h)
	c[1].add_child(v)
	return c[0]


## The gate of the school, still shut.
func _gate() -> Control:
	var c := PanelContainer.new()
	c.add_theme_stylebox_override("panel", Ui.box(Ui.PANEL, 20, Vector4()))
	c.clip_children = CanvasItem.CLIP_CHILDREN_AND_DRAW
	c.accessibility_name = Words.say("road_2") + ", " + Words.say("road_soon")
	var view := TextureRect.new()
	view.texture = load("res://look/baked/school.webp")
	view.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	view.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_COVERED
	view.custom_minimum_size = Vector2(0, 208)
	view.draw.connect(func() -> void:
		var w := view.size.x
		var f := Ui.font(true)
		var t: String = Words.say("road_2") + "  ·  " + Words.say("road_soon")
		var tw := f.get_string_size(t, HORIZONTAL_ALIGNMENT_LEFT, -1, 19).x
		view.draw_style_box(Ui.box(Color(Ui.DEEP, 0.86), 15), Rect2((w - tw) * 0.5 - 14, 166, tw + 28, 32))
		view.draw_string(f, Vector2((w - tw) * 0.5, 188), t, HORIZONTAL_ALIGNMENT_LEFT, -1, 19, Color.WHITE))
	c.add_child(view)
	return c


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


# ---- training: three small games, then what coins can teach

func _train() -> void:
	var v := _column("")
	_parts(v, [Words.say("train_1"), Words.say("train_2"), Words.say("tab_bat"), Words.say("train_4")], _side_train, func(i: int) -> void: _side_train = i)
	match _side_train:
		1:
			_skills(v)
			return
		2:
			_bats(v)
			return
		3:
			_shop(v)
			return
	v.add_child(Ui.label(Words.say("train_games"), 17, false, Ui.SOFT))
	for d: Array in [["timing", "timing", Ui.TEAL], ["power", "power", Ui.RED], ["placing", "tin", Ui.GOLD]]:
		var c := _card(Ui.PANEL2)
		c[1].add_child(_disc(d[1], d[2]))
		var t := VBoxContainer.new()
		t.size_flags_horizontal = SIZE_EXPAND_FILL
		t.add_theme_constant_override("separation", 0)
		t.add_child(Ui.label(Words.say("drill_" + d[0]), 20, true, Color.WHITE))
		t.add_child(Ui.label(Words.say("drill_%s_line" % d[0]), 16, false, Color("#D3DDF2")))
		var best := int(Store.fetch("drills", {}).get(d[0], 0))
		if best > 0:
			t.add_child(Ui.label(Words.say("best") % best, 16, true, Ui.GOLD))
		c[1].add_child(t)
		var b := Ui.big(Words.say("play"), 0, 18)
		b.custom_minimum_size = Vector2(80, 50)
		b.size_flags_vertical = SIZE_SHRINK_CENTER
		b.pressed.connect(func() -> void: drill.emit(d[0]))
		c[1].add_child(b)
		v.add_child(c[0])


func _skills(v: VBoxContainer) -> void:
	v.add_child(Ui.label(Words.say("train_line"), 16, false, Color("#D3DDF2")))
	for s: String in Career.SKILLS:
		var c := _card()
		var n := Career.skill(s)
		var tint: Color = {"timing": Ui.TEAL, "power": Ui.RED, "placing": Ui.GOLD}[s]
		c[1].add_child(_disc(s, tint))
		var t := VBoxContainer.new()
		t.size_flags_horizontal = SIZE_EXPAND_FILL
		t.add_theme_constant_override("separation", 3)
		t.add_child(Ui.label(Words.say("skill_" + s), 21, true, Color.WHITE))
		var gives := Career.skill_gives(s, n)
		t.add_child(Ui.label(Words.say("skill_%s_line" % s), 16, false, Color("#D3DDF2")))
		var far := Control.new()
		far.custom_minimum_size = Vector2(0, 30)
		far.accessibility_name = _gain_text(s, gives)
		far.draw.connect(func() -> void: _draw_gain(far, s, gives, tint))
		t.add_child(far)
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


## Now and after the next point: a gold band that gets wider, a ball that gets faster, a cone that gets narrower.
func _draw_gain(on: Control, s: String, g: Array, tint: Color) -> void:
	var f := Ui.font(true)
	var text := _gain_text(s, g)
	on.draw_string(f, Vector2(0, 14), text, HORIZONTAL_ALIGNMENT_LEFT, -1, Ui.fit(f, text, on.size.x, 16), Color.WHITE)
	var w := on.size.x
	var y := 23.0
	on.draw_line(Vector2(0, y), Vector2(w, y), Color(1, 1, 1, 0.16), 5.0, true)
	# From the first step to the last one, so each step can be seen.
	var least := float(Career.skill_gives(s, 0)[0])
	var last := float(Career.skill_gives(s, Career.SKILL_TOP)[0])
	g = g.map(func(x: String) -> float: return lerpf(0.22, 0.96, (float(x) - least) / (last - least)) if s != "placing" else lerpf(0.96, 0.22, (float(x) - least) / (last - least)))
	var most := 1.0
	if s == "power":
		on.draw_line(Vector2(0, y), Vector2(w * float(g[1]) / most, y), Color(Ui.GOLD, 0.9), 5.0, true)
		on.draw_line(Vector2(0, y), Vector2(w * float(g[0]) / most, y), tint, 5.0, true)
	else:
		var one: float = w * 0.5 * float(g[0]) / most
		var two: float = w * 0.5 * float(g[1]) / most
		on.draw_line(Vector2(w * 0.5 - maxf(one, two), y), Vector2(w * 0.5 + maxf(one, two), y), Color(Ui.GOLD, 0.9 if s == "timing" else 0.35), 5.0, true)
		on.draw_line(Vector2(w * 0.5 - minf(one, two), y), Vector2(w * 0.5 + minf(one, two), y), tint, 5.0, true)
		on.draw_line(Vector2(w * 0.5, y - 5), Vector2(w * 0.5, y + 5), Color.WHITE, 2.0, true)


## What the next step brings, in words anybody understands: a time, a speed, or that the way gets straighter.
func _gain_text(s: String, g: Array) -> String:
	if s == "placing":
		return Words.say("skill_placing_full") if g[0] == g[1] else Words.say("skill_placing_now")
	var a := [str(g[0]), str(g[1])]
	if s == "timing":
		a = ["%.2f" % (float(g[0]) * 0.002), "%.2f" % (float(g[1]) * 0.002)]
	return Words.say("skill_%s_now" % s) % a if a[0] != a[1] else Words.say("skill_%s_full" % s) % a[0]


func _disc(icon: String, tint: Color) -> Control:
	var disc := PanelContainer.new()
	disc.add_theme_stylebox_override("panel", Ui.box(Color(tint, 0.18), 18, Vector4(12, 12, 12, 12)))
	disc.size_flags_vertical = SIZE_SHRINK_CENTER
	disc.add_child(Draw.icon(icon, 30, tint))
	return disc


func _price(cost: int, full: bool, text: String, act: Callable) -> Control:
	var v := VBoxContainer.new()
	v.size_flags_vertical = SIZE_SHRINK_CENTER
	v.add_theme_constant_override("separation", 0)
	var b := Ui.big(text if full else "", 1 if full else 0, 18)
	b.custom_minimum_size = Vector2(84, 54)
	b.disabled = full or Career.coins() < cost
	if b.disabled and not full:
		b.custom_minimum_size.x = 98.0 * Ui.letters()
	if not full:
		var h := HBoxContainer.new()
		h.alignment = BoxContainer.ALIGNMENT_CENTER
		h.set_anchors_and_offsets_preset(PRESET_FULL_RECT)
		h.offset_bottom = -5
		h.mouse_filter = MOUSE_FILTER_IGNORE
		h.add_child(Draw.icon("coin", 22 if not b.disabled else 18))
		# What it costs, or how much is still missing.
		var l := Ui.label(Ui.thousands(cost) if not b.disabled else Words.say("coins_to_go") % Ui.thousands(cost - Career.coins()), 19 if not b.disabled else 16, true, Color("#3A2300") if not b.disabled else Color("#D3DDF2"))
		l.autowrap_mode = TextServer.AUTOWRAP_OFF
		l.size_flags_vertical = SIZE_SHRINK_CENTER
		h.add_child(l)
		h.get_child(0).size_flags_vertical = SIZE_SHRINK_CENTER
		b.add_child(h)
		b.accessibility_name = Words.say("costs") % cost
	b.pressed.connect(act)
	v.add_child(b)
	return v


func _bought() -> void:
	sounds.play("drum_four", -8.0)
	Phone.tick(2)
	Store.save()
	show_page(page)


# ---- bats

func _bats(v: VBoxContainer) -> void:
	v.add_child(Ui.label(Words.say("bat_line"), 16, false, Color("#D3DDF2")))
	for b: Dictionary in Career.book().bats:
		var mine: bool = Career.bat().id == b.id
		var c := _card(Ui.PANEL2 if mine else Ui.PANEL)
		var pic := ThingView.make(Career.mesh_of(b), Vector2(92, 164), 1.86, Vector3(0, -0.445, 0), 27.0)
		pic.turn = -0.45
		c[1].add_child(pic)
		var t := VBoxContainer.new()
		t.size_flags_horizontal = SIZE_EXPAND_FILL
		t.alignment = BoxContainer.ALIGNMENT_CENTER
		t.add_theme_constant_override("separation", 3)
		t.add_child(Ui.label(b.name, 21, true, Color.WHITE))
		t.add_child(Ui.label(b.line, 16, false, Color("#D3DDF2")))
		for k: String in ["timing", "power"]:
			if absf(b[k]) > 0.001:
				t.add_child(_value(Words.say("skill_" + k), b[k]))
		var row := HBoxContainer.new()
		row.add_theme_constant_override("separation", 8)
		t.add_child(row)
		var take := func() -> void:
			if Career.take_bat(b):
				stage.fresh_bat()
				_bought()
		if mine:
			row.add_child(_price(0, true, Words.say("in_use"), Callable(self, "queue_redraw")))
		elif Career.owns(b.id):
			var use := Ui.big(Words.say("use"), 1, 18)
			use.custom_minimum_size = Vector2(84, 54)
			use.pressed.connect(take)
			row.add_child(use)
		elif b.has("stars"):
			row.add_child(Ui.label(Words.say("stars_missing") % (int(b.stars) - Career.all_stars()), 16, true, Ui.GOLD))
			(row.get_child(0) as Label).custom_minimum_size.x = 150
		else:
			row.add_child(_price(int(b.cost), false, "", take))
			var go := Ui.big(Words.say("try_bat"), 1, 17)
			go.custom_minimum_size = Vector2(84, 54)
			go.size_flags_vertical = SIZE_SHRINK_BEGIN
			go.pressed.connect(func() -> void: try_bat.emit(b))
			row.add_child(go)
		c[1].add_child(t)
		v.add_child(c[0])


## A value with a small bar to the right for more, to the left for less.
func _value(name_: String, x: float) -> Control:
	var g := Control.new()
	g.custom_minimum_size = Vector2(0, 22)
	g.accessibility_name = "%s %+d" % [name_, roundi(x * 100.0)]
	g.draw.connect(func() -> void:
		var f := Ui.font(true)
		g.draw_string(f, Vector2(0, 16), "%s %+d" % [name_, roundi(x * 100.0)], HORIZONTAL_ALIGNMENT_LEFT, -1, 17, Color("#5FE3D2") if x > 0 else Color("#FF9C8E"))
		var from := 108.0
		var w := g.size.x - from - 6.0
		g.draw_line(Vector2(from, 11), Vector2(from + w, 11), Color(1, 1, 1, 0.16), 6.0, true)
		# The thin line is the taped bat you began with.
		var o := from + w * 0.3
		g.draw_line(Vector2(o, 3), Vector2(o, 19), Color(1, 1, 1, 0.75), 2.0, true)
		g.draw_line(Vector2(o, 11), Vector2(clampf(o + w * x * 3.2, from, from + w), 11), Ui.TEAL if x > 0 else Ui.RED, 6.0, true))
	return g


## Small things: a grip, a sticker, something for Asha.
func _shop(v: VBoxContainer) -> void:
	v.add_child(Ui.label(Words.say("shop_line"), 16, false, Color("#D3DDF2")))
	for t: Dictionary in Career.book().shop:
		var on: bool = t.kind != "room" and Store.fetch("on_" + t.kind, "") == t.id
		var c := _card(Ui.PANEL2 if on else Ui.PANEL)
		if t.kind == "room":
			c[1].add_child(_disc(t.icon, Color("#F3D9A4")))
		else:
			var b := Career.bat()
			var mesh := Things.bat(Color(b.wood), Color(t.colour if t.kind == "grip" else b.tape), Color(b.tape2), 1.0, "", t.id if t.kind == "mark" else "", Color(t.colour))
			var pic := ThingView.make(mesh, Vector2(66, 78), 0.62, Vector3(0, -0.14 if t.kind == "grip" else -0.462, 0), 28.0)
			pic.spin = 0.0
			pic.turn = -0.25
			c[1].add_child(pic)
		var l := VBoxContainer.new()
		l.size_flags_horizontal = SIZE_EXPAND_FILL
		l.size_flags_vertical = SIZE_SHRINK_CENTER
		l.add_theme_constant_override("separation", 0)
		l.add_child(Ui.label(t.name, 19, true, Color.WHITE))
		l.add_child(Ui.label(t.line, 16, false, Color("#D3DDF2")))
		c[1].add_child(l)
		var act := func() -> void:
			if Career.take(t):
				stage.fresh_bat()
				_bought()
		if not Career.has(t.id):
			c[1].add_child(_price(int(t.cost), false, "", act))
		elif t.kind == "room":
			var ok := Draw.icon("tick", 34, Ui.TEAL)
			ok.size_flags_vertical = SIZE_SHRINK_CENTER
			c[1].add_child(ok)
		else:
			var use := Ui.big(Words.say("take_off" if on else "use"), 1, 17)
			use.custom_minimum_size = Vector2(84, 54)
			use.size_flags_vertical = SIZE_SHRINK_CENTER
			use.pressed.connect(act)
			c[1].add_child(use)
		v.add_child(c[0])


# ---- goals of the day and of the week

func _goals() -> void:
	var v := _column(Words.say("goals_today"), Words.say("goals_line"))
	var g := Career.goals()
	var list: Array = g.list
	for i in list.size():
		v.add_child(_goal_card(list[i], i))
	# The chest: all three of today.
	var full := 0
	for x: Dictionary in list:
		full += int(int(x.have) >= int(x.need))
	var c := _card(Ui.PANEL2 if Career.chest_ready() else Ui.PANEL)
	c[1].add_child(_disc("chest", Ui.GOLD))
	var t := VBoxContainer.new()
	t.size_flags_horizontal = SIZE_EXPAND_FILL
	t.size_flags_vertical = SIZE_SHRINK_CENTER
	t.add_child(Ui.label(Words.say("chest"), 19, true, Color.WHITE))
	t.add_child(Ui.label(Words.say("chest_line") % full, 16, false, Color("#D3DDF2")))
	c[1].add_child(t)
	if g.get("chest", false):
		var ok := Draw.icon("tick", 40, Ui.TEAL)
		ok.size_flags_vertical = SIZE_SHRINK_CENTER
		c[1].add_child(ok)
	else:
		c[1].add_child(_claim(Career.CHEST, Career.chest_ready(), func() -> void:
			if Career.open_chest() > 0:
				sounds.play("clap", -6.0)
				_bought()))
	v.add_child(c[0])
	if int(g.get("best", 0)) > 0:
		v.add_child(Ui.label(Words.say("best_today") % int(g.best), 18, true, Ui.GOLD))
	v.add_child(Ui.label(Words.say("goals_week"), 26, true, Color.WHITE))
	v.add_child(_week_strip())
	var week: Array = g.get("week", {}).get("list", [])
	for i in week.size():
		v.add_child(_goal_card(week[i], list.size() + i))


## The seven days of the week, today with a ring.
func _week_strip() -> Control:
	var c := Control.new()
	c.custom_minimum_size = Vector2(0, 34)
	c.draw.connect(func() -> void:
		var today: int = (int(Time.get_datetime_dict_from_system().weekday) + 6) % 7
		var f := Ui.font(true)
		for i in 7:
			var p := Vector2(c.size.x * (i + 0.5) / 7.0, 16)
			c.draw_circle(p, 14, Color(Ui.TEAL, 0.85) if i < today else Color(Ui.PANEL2, 0.9), true, -1.0, true)
			if i == today:
				c.draw_arc(p, 14, 0, TAU, 32, Ui.GOLD, 2.4, true)
			var t := Words.say("days").substr(i, 1)
			c.draw_string(f, p + Vector2(-f.get_string_size(t, HORIZONTAL_ALIGNMENT_LEFT, -1, 16).x * 0.5, 6), t, HORIZONTAL_ALIGNMENT_LEFT, -1, 16, Color("#04211E") if i < today else Color.WHITE))
	return c


func _claim(coins: int, ready: bool, act: Callable) -> Button:
	var b := Ui.big("", 0, 18)
	b.custom_minimum_size = Vector2(84, 54)
	b.size_flags_vertical = SIZE_SHRINK_CENTER
	b.disabled = not ready
	if not ready:
		b.add_theme_stylebox_override("disabled", StyleBoxEmpty.new())          # it only says what it brings, it is no button yet
	b.accessibility_name = "+%d" % coins
	var h := HBoxContainer.new()
	h.alignment = BoxContainer.ALIGNMENT_CENTER
	h.set_anchors_and_offsets_preset(PRESET_FULL_RECT)
	h.offset_bottom = -5
	h.mouse_filter = MOUSE_FILTER_IGNORE
	var q := Draw.icon("coin", 22)
	q.size_flags_vertical = SIZE_SHRINK_CENTER
	h.add_child(q)
	var l := Ui.label("+%d" % coins, 19, true, Color("#3A2300") if ready else Color("#D3DDF2"))
	l.autowrap_mode = TextServer.AUTOWRAP_OFF
	l.size_flags_vertical = SIZE_SHRINK_CENTER
	h.add_child(l)
	b.add_child(h)
	b.pressed.connect(act)
	return b


func _goal_card(x: Dictionary, i: int) -> Control:
	var full: bool = int(x.have) >= int(x.need)
	var c := _card(Ui.PANEL2 if full and not x.paid else Ui.PANEL)
	var t := VBoxContainer.new()
	t.size_flags_horizontal = SIZE_EXPAND_FILL
	t.add_theme_constant_override("separation", 6)
	t.add_child(Ui.label(Words.goal(x.what, int(x.need)), 19, true, Color.WHITE))
	var bar := Control.new()
	bar.custom_minimum_size = Vector2(0, 16)
	bar.draw.connect(func() -> void:
		var rim := Ui.box(Color(0, 0, 0, 0.35), 8)
		rim.border_color = Color(1, 1, 1, 0.32)
		rim.set_border_width_all(1)
		bar.draw_style_box(rim, Rect2(0, 0, bar.size.x, 16))
		var k := clampf(float(x.have) / float(x.need), 0.0, 1.0)
		if k > 0.0:
			bar.draw_style_box(Ui.box(Ui.TEAL, 8), Rect2(0, 0, maxf(16.0, bar.size.x * k), 16)))
	t.add_child(bar)
	t.add_child(Ui.label("%d / %d" % [x.have, x.need], 16, false, Color("#D3DDF2")))
	c[1].add_child(t)
	if x.paid:
		var ok := Draw.icon("tick", 40, Ui.TEAL)
		ok.size_flags_vertical = SIZE_SHRINK_CENTER
		c[1].add_child(ok)
	else:
		c[1].add_child(_claim(int(x.coins), full, func() -> void:
			if Career.collect(i) > 0:
				_bought()))
	return c[0]


# ---- the book: what Asha wrote, the people, and every shot

var _side := 0
var _film := ""
const GROUPS := [["shots_ground", ["block", "push", "straight_drive", "cover_drive", "on_drive", "square_drive", "back_punch", "flick", "glance", "cut", "late_cut", "pull", "sweep"]],
	["shots_air", ["lofted_straight", "lofted_on", "inside_out", "pick_up", "slash", "hook", "slog_sweep"]],
	["shots_special", ["reverse_sweep", "ramp", "scoop", "upper_cut", "helicopter"]]]


## The parts of a page side by side. The chosen one is white and has a line under it.
func _parts(v: VBoxContainer, names: Array, chosen: int, pick: Callable) -> void:
	var tabs := HBoxContainer.new()
	tabs.add_theme_constant_override("separation", 0)
	for i in names.size():
		var text: String = names[i]
		var b := Button.new()
		for s in ["normal", "hover", "pressed", "hover_pressed", "focus"]:
			b.add_theme_stylebox_override(s, StyleBoxEmpty.new())
		b.size_flags_horizontal = SIZE_EXPAND_FILL
		b.custom_minimum_size = Vector2(0, 50)
		b.accessibility_name = text
		b.draw.connect(func() -> void:
			var f := Ui.font(true)
			var px := Ui.fit(f, text, b.size.x - 8.0, 19)
			var w := f.get_string_size(text, HORIZONTAL_ALIGNMENT_LEFT, -1, px).x
			b.draw_string(f, Vector2((b.size.x - w) * 0.5, 32), text, HORIZONTAL_ALIGNMENT_LEFT, -1, px, Color.WHITE if i == chosen else Color("#B9C7E6"))
			b.draw_rect(Rect2(6, 46, b.size.x - 12, 4 if i == chosen else 1), Color.WHITE if i == chosen else Color(1, 1, 1, 0.25)))
		b.pressed.connect(func() -> void:
			pick.call(i)
			sounds.play("page", -6.0)
			show_page(page))
		tabs.add_child(b)
	v.add_child(tabs)


func _book() -> void:
	var v := _column("")
	_parts(v, [Words.say("book_story"), Words.say("book_people"), Words.say("book_shots") + " %d/%d" % [Career.shots().size(), Shots.ALL.size()]], _side, func(i: int) -> void: _side = i)
	if _side == 0:
		var all := Career.pages()
		all.reverse()
		for p: Dictionary in all:
			v.add_child(_page(p))
		if all.is_empty():
			v.add_child(Ui.label(Words.say("book_empty"), 18, false, Color("#D3DDF2")))
		return
	if _side == 1:
		for who: String in Career.met():
			var facts := Career.known_of(who)
			if not facts.is_empty():
				v.add_child(_person(who, facts, Career.facts_of(who)))
		return
	var help := Ui.big(Words.say("sides_ask"), 1, 17)
	help.pressed.connect(show_page.bind("sides"))
	v.add_child(help)
	for g: Array in GROUPS:
		v.add_child(Ui.label(Words.say(g[0]), 22, true, Color.WHITE))
		var grid := GridContainer.new()
		grid.columns = 3 if _wide > 480.0 else 2
		grid.add_theme_constant_override("h_separation", 10)
		grid.add_theme_constant_override("v_separation", 10)
		v.add_child(grid)
		for name_: String in g[1]:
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
	var gift: String = Career.TRUST.get(who, "")
	t.add_child(Ui.label(Words.say("trust_%d" % clampi(have, 0, 5)) + (". " + Words.say(gift) if gift != "" else ""), 16, true, Ui.TEAL if have >= 3 and gift != "" else Color("#D3DDF2")))
	for l: String in facts:
		t.add_child(Ui.label(l, 17, false, Ui.INK))
	if facts.size() < all:
		t.add_child(Ui.label(Words.say("more_to_know"), 16, false, Color("#B9C7E6")))
	c[1].add_child(t)
	return c[0]


## A sheet of a school book, with blue lines and a red edge.
func _page(p: Dictionary) -> Control:
	var c := PanelContainer.new()
	var paper := Ui.box(Color("#E2D3B2"), 6, Vector4(48, 14, 18, 18))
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


## Three pictures of the finished movement in a loop: lift, hit, finish. A tap plays the whole of it in 3D.
func _shot_card(name_: String, known: bool) -> Control:
	var c := PanelContainer.new()
	c.add_theme_stylebox_override("panel", Ui.panel(Ui.PANEL2 if known else Color(Ui.PANEL, 0.7), 16, Vector4(8, 8, 8, 10)))
	c.size_flags_horizontal = SIZE_EXPAND_FILL
	c.mouse_filter = MOUSE_FILTER_PASS
	var v := VBoxContainer.new()
	v.add_theme_constant_override("separation", 1)
	var pic := Control.new()
	pic.custom_minimum_size = Vector2(0, 152)
	pic.mouse_filter = MOUSE_FILTER_IGNORE
	var sheet: Texture2D = load("res://look/story/shots.png")
	var nr := Shots.ALL.find(name_)
	pic.draw.connect(func() -> void:
		# He stands in a soft light, on a floor. A shot nobody has seen from you yet is only a shape.
		var m := pic.size * Vector2(0.5, 1.0)
		if known:
			for i in 4:
				pic.draw_circle(m - Vector2(0, 72), 72.0 - i * 13.0, Color(0.45, 0.66, 1.0, 0.055), true, -1.0, true)
		pic.draw_set_transform(m - Vector2(0, 5), 0.0, Vector2(1.0, 0.16))
		pic.draw_circle(Vector2(), 50, Color(0, 0, 0, 0.34), true, -1.0, true)
		pic.draw_set_transform(Vector2())
		var t := fmod(Time.get_ticks_msec() / 1000.0 + nr * 0.37, 2.1)
		var k := 0 if t < 0.55 else 1 if t < 0.95 else 2
		pic.draw_texture_rect_region(sheet, Rect2(m.x - 75, pic.size.y - 151, 150, 150), Rect2((nr * 3 + k) % 9 * 224, (nr * 3 + k) / 9 * 224, 224, 224), Color.WHITE if known else Color(0.30, 0.42, 0.68, 0.85))
		if not known:
			var f := Ui.font(true)
			pic.draw_string_outline(f, Vector2(m.x - 11, 88), "?", HORIZONTAL_ALIGNMENT_LEFT, -1, 46, 10, Color(Ui.DEEP, 0.7))
			pic.draw_string(f, Vector2(m.x - 11, 88), "?", HORIZONTAL_ALIGNMENT_LEFT, -1, 46, Color(1, 1, 1, 0.85))
		_draw_way(pic, Vector2(17, 17), name_, known))
	pic.set_meta("film", true)
	v.add_child(pic)
	var n := Ui.label(Words.say("shot_" + name_), 18, true, Color.WHITE if known else Color("#B9C7E6"))
	n.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	v.add_child(n)
	var l := Ui.label(Words.say("shot_%s_how" % name_), 16, false, Color(1, 1, 1, 0.85))
	l.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	v.add_child(l)
	var log := Career.shot_log(name_)
	if int(log[0]) > 0:
		# Three small signs: how often, how many runs at best, how many perfect.
		var q := Control.new()
		q.custom_minimum_size = Vector2(0, 24)
		q.accessibility_name = Words.say("shot_log") % [int(log[0]), int(log[1]), int(log[2])]
		q.draw.connect(func() -> void:
			var f := Ui.font(true)
			for i in 3:
				var x := q.size.x * (i + 0.5) / 3.0
				Draw.paint(q, ["bat", "shoe", "timing"][i], Vector2(x - 11, 12), 8, Ui.SOFT)
				q.draw_string(f, Vector2(x + 2, 18), str(int(log[i])), HORIZONTAL_ALIGNMENT_LEFT, -1, 16, Ui.GOLD))
		v.add_child(q)
	c.add_child(v)
	_over(c, Words.say("shot_" + name_) + ". " + Words.say("shot_%s_how" % name_), film.bind(name_))
	return c


## Where the ball goes. For a left-hander the other way round.
func _draw_way(on: CanvasItem, o: Vector2, name_: String, known := true, r := 16.0) -> void:
	var tint := Ui.GOLD if known else Color(Ui.SOFT, 0.35)
	on.draw_circle(o, r, Color(Ui.DEEP, 0.55), true, -1.0, true)
	on.draw_arc(o, r, 0, TAU, 36, Color(Color.WHITE, 0.45 if known else 0.15), 1.2, true)
	var a := deg_to_rad(Shots.way(name_)) * float(Store.fetch("hand", 1.0))
	var d := Vector2(sin(a), -cos(a))
	var side := Vector2(-d.y, d.x)
	var k := r / 16.0
	on.draw_line(o - d * 9.0 * k, o + d * 7.0 * k, tint, 2.2 * k, true)
	on.draw_colored_polygon(PackedVector2Array([o + d * 12.5 * k, o + d * 5.0 * k + side * 4.6 * k, o + d * 5.0 * k - side * 4.6 * k]), tint)


func _process(_dt: float) -> void:
	if visible and page == "book" and _side == 2 and _film == "":
		for p in _body.find_children("*", "Control", true, false):
			if p.has_meta("film"):
				p.queue_redraw()
	if _film != "" and is_instance_valid(_thumb):
		_thumb.queue_redraw()
		_plate.size = Vector2(_wide - 24, 0)
		_plate.position = Vector2(12, _body.size.y + 74 - _plate.size.y - 6)


# ---- one shot as a film: on the real ground, slow where bat and ball meet, a finger goes round him

var _thumb: Control
var _plate: PanelContainer


func film(name_: String) -> void:
	_film = name_
	_street(true)
	_nav.visible = false
	get_node("navback").visible = false
	for c in _body.get_children():
		if c is ScrollContainer:
			_at[page] = c.scroll_vertical
		c.queue_free()
	for c in _top.get_children():
		c.queue_free()
	stage.show_shot(name_)
	var turn := Control.new()
	turn.set_anchors_and_offsets_preset(PRESET_FULL_RECT)
	turn.mouse_filter = MOUSE_FILTER_STOP
	turn.gui_input.connect(func(e: InputEvent) -> void:
		if e is InputEventScreenDrag or (e is InputEventMouseMotion and e.button_mask != 0):
			stage.go_round(e.relative.x))
	_body.add_child(turn)
	var back := Ui.big(Words.say("back"), 1, 18)
	back.position = Vector2(12, 4)
	back.pressed.connect(close_film)
	_top.add_child(back)
	var p := PanelContainer.new()
	p.add_theme_stylebox_override("panel", Ui.panel(Color(Ui.PANEL, 0.95), 22, Vector4(16, 12, 16, 16)))
	var h := HBoxContainer.new()
	h.add_theme_constant_override("separation", 14)
	var v := VBoxContainer.new()
	v.size_flags_horizontal = SIZE_EXPAND_FILL
	v.add_theme_constant_override("separation", 3)
	v.add_child(Ui.label(Words.say("shot_" + name_), 27, true, Color.WHITE))
	v.add_child(Ui.label(Words.say("shot_%s_what" % name_), 17, false, Color.WHITE))
	v.add_child(Ui.label(Words.say("shot_%s_how" % name_), 17, true, Ui.GOLD))
	var log := Career.shot_log(name_)
	v.add_child(Ui.label(Words.say("shot_log") % [int(log[0]), int(log[1]), int(log[2])] if int(log[0]) > 0 else Words.say("shot_never"), 16, false, Color("#D3DDF2")))
	h.add_child(v)
	_thumb = Control.new()
	_thumb.custom_minimum_size = Vector2(104, 148)
	_thumb.draw.connect(func() -> void: _draw_lesson(_thumb, name_))
	h.add_child(_thumb)
	var all := VBoxContainer.new()
	all.add_theme_constant_override("separation", 10)
	all.add_child(h)
	var go := Ui.big(Words.say("try_shot"), 0, 20)
	go.pressed.connect(func() -> void: try_shot.emit(name_))
	all.add_child(go)
	p.add_child(all)
	_body.add_child(p)
	_plate = p
	_body.modulate.a = 1.0


func close_film() -> void:
	_film = ""
	sounds.play("page", -8.0)
	stage.portrait(Career.matches()[Career.next()].hour)
	show_page(page)


## The field with the way of the ball, and under it what the thumb does.
func _draw_lesson(on: Control, name_: String) -> void:
	var o := Vector2(52, 46)
	on.draw_circle(o, 44, Color("#A97F4C"), true, -1.0, true)
	on.draw_arc(o, 44, 0, TAU, 48, Color(1, 1, 1, 0.7), 1.6, true)
	on.draw_rect(Rect2(o + Vector2(-3, -20), Vector2(6, 22)), Color("#E3C79A"))
	var hand := float(Store.fetch("hand", 1.0))
	var a := deg_to_rad(Shots.way(name_)) * hand
	var d := Vector2(sin(a), -cos(a))
	var air := name_ in GROUPS[1][1] or name_ in ["ramp", "scoop", "upper_cut", "helicopter"]
	if name_ != "block":
		if air:
			for i in 8:
				on.draw_circle(o + d * (6.0 + i * 5.2), 1.9, Ui.GOLD, true, -1.0, true)
		else:
			on.draw_line(o, o + d * 40.0, Ui.GOLD, 3.0, true)
	on.draw_circle(o, 3.2, Color.WHITE, true, -1.0, true)
	# The thumb: a tap, a short way or a long way.
	var lf := Ui.font(true)
	var lt: String = Words.say("your_thumb")
	on.draw_string(lf, Vector2(52 - lf.get_string_size(lt, HORIZONTAL_ALIGNMENT_LEFT, -1, 14).x * 0.5, 146), lt, HORIZONTAL_ALIGNMENT_LEFT, -1, 14, Color("#D3DDF2"))
	var t := fmod(Time.get_ticks_msec() / 1000.0, 1.7)
	var far := 0.0 if name_ == "block" else 14.0 if name_ in ["push", "glance", "ramp"] else 40.0 if air else 26.0
	var q := Vector2(52, 118) - d * far * 0.4
	var go := smoothstep(0.45, 0.62, t)
	var fade := smoothstep(0.0, 0.2, t) * (1.0 - smoothstep(1.2, 1.5, t))
	on.draw_line(q, q + d * far * go, Color(1, 1, 1, 0.55 * fade), 7.0, true)
	on.draw_circle(q + d * far * go, 11.0, Color(1, 1, 1, 0.92 * fade), true, -1.0, true)
	on.draw_arc(q + d * far * go, 14.0 + 5.0 * (1.0 - smoothstep(0.0, 0.3, t)), 0, TAU, 30, Color(1, 1, 1, 0.6 * fade), 1.8, true)


# ---- off side and leg side, once and for all

func _sides_page() -> void:
	var v := _column(Words.say("sides_head"))
	var c := _card(Ui.PANEL)
	var q := Control.new()
	q.custom_minimum_size = Vector2(_wide - 72, 300)
	q.accessibility_name = Words.say("sides_line")
	q.draw.connect(func() -> void:
		var hand := float(Store.fetch("hand", 1.0))
		var o := Vector2(q.size.x * 0.5, 176)
		var r := 116.0
		for half: float in [1.0, -1.0]:
			var p := PackedVector2Array([o])
			for i in 25:
				var a := PI * i / 24.0 * half
				p.append(o + Vector2(sin(a), -cos(a)) * r)
			q.draw_colored_polygon(p, Color("#2F7D78") if half * hand > 0.0 else Color("#A5643A"))
		q.draw_arc(o, r, 0, TAU, 64, Color.WHITE, 2.0, true)
		q.draw_rect(Rect2(o + Vector2(-9, -64), Vector2(18, 70)), Color("#E3C79A"))
		Draw.paint(q, "stumps", o + Vector2(0, 12), 9, Color.WHITE)
		# He from above: shoulders, head, and the bat on one side.
		q.draw_set_transform(o + Vector2(-17 * hand, -4), 0.0, Vector2(1.45 * hand, 1.45))
		for y_: float in [-13.0, 9.0]:                                    # two shoes, toes to the ball
			q.draw_style_box(Ui.box(Color("#F2F0EA"), 4), Rect2(-3, y_ - 1.0, 14, 7))
		q.draw_style_box(Ui.box(Color("#0B7C7C"), 8), Rect2(-9, -17, 17, 34))
		q.draw_style_box(Ui.box(Color("#12B5B5"), 7), Rect2(-7, -15, 12, 30))
		q.draw_line(Vector2(0, -14), Vector2(11, -5), Color("#C98A62"), 5.0, true)
		q.draw_line(Vector2(0, 13), Vector2(11, 1), Color("#C98A62"), 5.0, true)
		q.draw_line(Vector2(11, 4), Vector2(12, -7), Color("#3E3557"), 4.0, true)
		q.draw_line(Vector2(12, -7), Vector2(16, -30), Color("#A97F4C"), 8.0, true)
		q.draw_line(Vector2(12, -8), Vector2(16, -30), Color("#F0D2A0"), 6.0, true)
		q.draw_circle(Vector2(-1, -1), 8.0, Color("#1D1622"), true, -1.0, true)
		q.draw_circle(Vector2(3.5, -2), 4.0, Color("#C98A62"), true, -1.0, true)
		q.draw_set_transform(Vector2())
		var f := Ui.font(true)
		for x: Array in [["off_side", hand], ["leg_side", -hand]]:
			var t: String = Words.say(x[0])
			var w := f.get_string_size(t, HORIZONTAL_ALIGNMENT_LEFT, -1, 22).x
			q.draw_string(f, o + Vector2(float(x[1]) * 62.0 - w * 0.5, 34), t, HORIZONTAL_ALIGNMENT_LEFT, -1, 22, Color.WHITE)
		var b: String = Words.say("bowler_up")
		q.draw_string(f, Vector2(o.x - f.get_string_size(b, HORIZONTAL_ALIGNMENT_LEFT, -1, 18).x * 0.5, 40), b, HORIZONTAL_ALIGNMENT_LEFT, -1, 18, Color("#D3DDF2")))
	c[1].add_child(q)
	v.add_child(c[0])
	v.add_child(Ui.label(Words.say("sides_line"), 18, false, Color.WHITE))

