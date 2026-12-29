class_name MatchDone
extends Control
## After a match: you and your friend on the ground, happy or tired, and under you what it was: stars that land one by one, every ball,
## and coins that say what they are for.

signal again
signal go_on
signal friend

var sounds: Sounds
var stage: Stage
var _d := {}
var _m := {}
var _t := 0.0
var _heard := 0
var _road: Control
var _card: PanelContainer
var _fade: TextureRect
var _paint: Control                      # stars
var _sum: Label
var _balls: Control
var _line: Label
var _shown := 0
var helps := false                       # a friend may finish it
var _touched := -1
var _wide := 360.0


func _ready() -> void:
	set_anchors_and_offsets_preset(PRESET_FULL_RECT)
	mouse_filter = MOUSE_FILTER_STOP
	visible = false
	_fade = TextureRect.new()
	var g := GradientTexture2D.new()
	g.fill_from = Vector2(0, 0)
	g.fill_to = Vector2(0, 1)
	g.gradient = Gradient.new()
	g.gradient.offsets = PackedFloat32Array([0.0, 0.18, 0.40, 0.62, 1.0])
	g.gradient.colors = PackedColorArray([Color(Ui.DEEP, 0.75), Color(Ui.DEEP, 0.10), Color(Ui.DEEP, 0.05), Color(Ui.DEEP, 0.85), Color(Ui.DEEP, 1.0)])
	_fade.texture = g
	_fade.stretch_mode = TextureRect.STRETCH_SCALE
	_fade.mouse_filter = MOUSE_FILTER_IGNORE
	_fade.set_anchors_and_offsets_preset(PRESET_FULL_RECT)
	add_child(_fade)
	_road = Control.new()
	_road.mouse_filter = MOUSE_FILTER_IGNORE
	_road.draw.connect(_draw_road)
	add_child(_road)


## An innings the way it stands in a score book.
static func innings_text(runs: int, balls: int, outs: int) -> String:
	return Words.say("innings_not_out" if outs == 0 else "innings") % [runs, balls]


func show_result(m: Dictionary, d: Dictionary) -> void:
	_m = m
	_d = d
	_t = 0.0
	_heard = 0
	_shown = 0
	_touched = -1
	visible = true
	_wide = minf(size.x, 560.0)
	if stage != null:
		stage.after_match(d.won)
	if _card != null:
		if _paint.get_parent() != null:
			_paint.get_parent().remove_child(_paint)
		_card.queue_free()
	else:
		# Until the first result there is no card to own the stars.
		_paint = Control.new()
		_paint.mouse_filter = MOUSE_FILTER_IGNORE
		_paint.draw.connect(_draw_stars)
	_card = PanelContainer.new()
	_card.add_theme_stylebox_override("panel", Ui.panel(Color(Ui.PANEL, 0.97), 26, Vector4(16, 14, 16, 16)))
	add_child(_card)
	var v := VBoxContainer.new()
	v.add_theme_constant_override("separation", 5)
	_card.add_child(v)
	move_child(_road, -1)
	# What it was, in a sentence.
	var left := int(m.balls) - int(d.balls)
	var short_ := int(m.need) - int(d.runs)
	var head := Ui.label(Words.say("won") if d.won else Words.say("lost_one") if short_ == 1 else Words.say("lost") % short_, 38, true, Ui.GOLD if d.won else Color.WHITE)
	var line := (Words.say("made_line_one") % int(m.need) if int(d.runs) == 1 else Words.say("made_line") % [d.runs, int(m.need)]) + ("  " + (Words.say("balls_over_one") if left == 1 else Words.say("balls_over") % left) if d.won and left > 0 else "")
	var small := Ui.label(line, 17, false, Color("#D3DDF2"))
	if d.won and m.has("had") and int(m.had) + int(d.runs) >= 50:
		# The first one of a life. Nobody asks for the rest of the numbers.
		head.text = Words.say("fifty")
		small.text = Words.say("fifty_line") % (int(m.had) + int(d.runs))
	elif m.has("world") and d.balls > 0:
		small.text = line + "\n" + innings_text(d.runs, d.balls, d.outs)
	for l: Label in [head, small]:
		l.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		v.add_child(l)
	_paint.custom_minimum_size = Vector2(0, 74)
	_paint.accessibility_name = Words.say("stars_got") % int(d.stars)
	v.add_child(_paint)
	# Under every star what it was for.
	var rows := [[d.won, Words.say("star_win")], [d.clean, Words.say(Career.clean_rule(m))], [d.goal, Words.goal(m.goal[0], int(m.goal[1]))]]
	var under := HBoxContainer.new()
	under.add_theme_constant_override("separation", 6)
	for r: Array in rows:
		var l := Ui.label(r[1], 15, r[0], Color.WHITE if r[0] else Color("#8FA3CC"))
		l.size_flags_horizontal = SIZE_EXPAND_FILL
		l.size_flags_stretch_ratio = 1.0
		l.custom_minimum_size.x = 60
		l.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		l.add_theme_constant_override("line_spacing", -3)
		under.add_child(l)
	v.add_child(under)
	# Every ball. A touch says what it was.
	_balls = Control.new()
	var per := floori((_wide - 24 - 32) / 28.0)
	_balls.custom_minimum_size = Vector2(0, 30.0 * ceili(d.map.size() / float(per)) + 4.0)
	_balls.mouse_filter = MOUSE_FILTER_STOP
	_balls.accessibility_name = Words.say("ball_row") % d.map.size()
	_balls.draw.connect(_draw_balls.bind(per))
	_balls.gui_input.connect(func(e: InputEvent) -> void:
		if e is InputEventScreenTouch and e.pressed or e is InputEventMouseButton and e.pressed:
			var i := int(e.position.x / 28.0) + per * int(e.position.y / 30.0)
			if i >= 0 and i < _d.map.size():
				_touched = i
				sounds.play("tap", -9.0)
				_line.text = about(_d.map[i], i)
				_balls.queue_redraw())
	v.add_child(_balls)
	_line = Ui.label(advice(d.map) if not d.won else Words.say("ball_touch"), 16, false, Ui.GOLD if not d.won else Color("#B9C7E6"))
	v.add_child(_line)
	# What the coins are for.
	var pay := HFlowContainer.new()
	pay.add_theme_constant_override("h_separation", 14)
	pay.add_theme_constant_override("v_separation", 0)
	for p: Array in d.pay:
		if int(p[1]) > 0:
			var l := Ui.label("%s +%d" % [Words.say("pay_" + p[0]), int(p[1])], 16, false, Color("#D3DDF2"))
			l.autowrap_mode = TextServer.AUTOWRAP_OFF
			pay.add_child(l)
	pay.visible = false                       # the sum says enough. A touch on it says what it is made of.
	var c := HBoxContainer.new()
	c.alignment = BoxContainer.ALIGNMENT_CENTER
	c.add_theme_constant_override("separation", 8)
	c.add_child(Draw.icon("coin", 30))
	_sum = Ui.label("+0", 28, true, Ui.GOLD)
	_sum.autowrap_mode = TextServer.AUTOWRAP_OFF
	c.add_child(_sum)
	var i_ := Ui.label("?", 17, true, Ui.GOLD)
	i_.autowrap_mode = TextServer.AUTOWRAP_OFF
	i_.size_flags_vertical = SIZE_SHRINK_CENTER
	i_.add_theme_stylebox_override("normal", Ui.box(Color(1, 1, 1, 0.10), 12, Vector4(9, 0, 9, 0)))
	c.add_child(i_)
	c.custom_minimum_size.y = 44
	var over_ := Button.new()
	for st in ["normal", "hover", "pressed", "hover_pressed", "focus"]:
		over_.add_theme_stylebox_override(st, StyleBoxEmpty.new())
	over_.accessibility_name = Words.say("coins_name") % int(d.coins)
	over_.pressed.connect(func() -> void:
		sounds.play("tap", -9.0)
		pay.visible = not pay.visible)
	var line_ := MarginContainer.new()
	line_.add_child(c)
	line_.add_child(over_)
	v.add_child(line_)
	v.add_child(pay)
	var row := HBoxContainer.new()
	row.add_theme_constant_override("separation", 12)
	var a := Ui.big(Words.say("try_again"), 1 if d.won else 0, 20)
	var b := Ui.big(Words.say("go_on"), 0 if d.won else 1, 22)
	a.pressed.connect(func() -> void: _leave(again))
	b.pressed.connect(func() -> void: _leave(go_on))
	for x: Button in [a, b]:
		x.size_flags_horizontal = SIZE_EXPAND_FILL
		x.custom_minimum_size.y = 62
		row.add_child(x)
	v.add_child(row)
	# The story never stops at a match that is too hard.
	helps = not d.won and Career.stars(m.id) == 0 and Career.lost(m.id) >= 3
	if helps:
		var help := Ui.big(Words.say("friend_finish"), 1, 18)
		help.pressed.connect(func() -> void: _leave(friend))
		v.add_child(help)
	_lay()
	if d.won:
		sounds.play("clap_big", -3.0)
		sounds.play("big_cheer", -5.0)
	else:
		sounds.play("aww", -5.0)


func _lay() -> void:
	if _card == null:
		return
	_card.size = Vector2(_wide - 24, 0)              # texts that wrap know their height only when they know their width
	var x := (size.x - _wide) * 0.5
	var k := 1.0 - pow(1.0 - clampf(_t / 0.35, 0.0, 1.0), 3.0)
	_card.position = Vector2(x + 12, size.y - _card.size.y - Ui.low_edge(self) + (1.0 - k) * 90.0)
	_card.modulate.a = k
	_road.position = Vector2(x + 12, Ui.top_notch(self) + 4)
	_road.size = Vector2(_wide - 24, 130)
	if stage != null:
		stage.free = Vector2(_road.position.y + 14.0, size.y - _card.size.y - Ui.low_edge(self)) / size.y


func _leave(s: Signal) -> void:
	if _t < 0.5:
		return
	visible = false
	if stage != null:
		stage.after_match(null)
	sounds.play("tap", -8.0)
	s.emit()


func _process(dt: float) -> void:
	if not visible or _card == null:
		return
	_t += dt
	_lay()
	if not _d.get("miles", []).is_empty() and _t > 1.0 and _heard < 10:
		_heard += 10
		sounds.play("drum_six", -8.0)
	for i in int(_d.stars):
		if _t > 0.55 + i * 0.32 and _heard % 10 <= i:
			_heard = _heard / 10 * 10 + i + 1
			sounds.play("drum_four", -9.0, 1.0 + i * 0.14)
	var to := int(float(_d.coins) * clampf((_t - 1.5) / 0.7, 0.0, 1.0))
	if to != _shown:
		if to / 8 != _shown / 8:
			sounds.play("coin", -3.0, 1.0 + 0.25 * float(to) / maxf(1.0, float(_d.coins)))
		_shown = to
		_sum.text = "+%d" % to
	_paint.queue_redraw()
	_road.queue_redraw()


func _draw_stars() -> void:
	for i in 3:
		var c := Vector2(_paint.size.x * (i + 0.5) / 3.0, 38 - (6 if i == 1 else 0))
		Draw.paint(_paint, "star_off", c, 31, Color.WHITE)
		if i < int(_d.stars):
			var s := clampf((_t - 0.55 - i * 0.32) / 0.22, 0.0, 1.0)
			if s > 0.0:
				Draw.paint(_paint, "star", c, 31.0 * (1.0 + 1.3 * (1.0 - s) * (1.0 - s) + 0.10 * sin(s * PI)), Color.WHITE)


func _draw_balls(per: int) -> void:
	var f := Ui.font(true)
	for i in _d.map.size():
		var r: Dictionary = _d.map[i]
		var p := Vector2(14 + (i % per) * 28, 15 + (i / per) * 30)
		var out: bool = r.out != BallRule.Out.NO
		_balls.draw_circle(p, 13 if i == _touched else 11.5, Color.WHITE if i == _touched else Color(0, 0, 0, 0.3), true, -1.0, true)
		_balls.draw_circle(p, 11, Ui.RED if out else (Ui.GOLD if r.runs >= 4 else (Ui.TEAL if r.runs > 0 else Color("#6C7F96"))), true, -1.0, true)
		var t := "W" if out else str(r.runs)
		_balls.draw_string(f, p + Vector2(-f.get_string_size(t, HORIZONTAL_ALIGNMENT_LEFT, -1, 16).x * 0.5, 5.8), t, HORIZONTAL_ALIGNMENT_LEFT, -1, 16, Color.WHITE if out else Color("#1A1204"))


## One ball in words: "Ball 5: Cover drive, 4 runs, 12 ms early".
static func about(r: Dictionary, i: int) -> String:
	var t: String = Words.say("ball_n") % (i + 1)
	if r.get("shot", "") != "":
		t += Words.say("shot_" + r.shot) + ", "
	t += Words.say("out_word") if r.out != BallRule.Out.NO else Words.say("runs_one" if r.runs == 1 else "runs") % int(r.runs)
	var ms := roundi(float(r.get("t", 0.0)))
	if r.get("shot", "") not in ["", "block"] and absi(ms) >= 5:
		t += ", " + Words.say("ms_early" if ms < 0 else "ms_late") % absi(ms)
	return t


## The coach has seen it: the mistake that came most often.
static func advice(all: Array) -> String:
	var n := {"early": 0, "late": 0, "side": 0, "left": 0}
	var tried := 0
	for r: Dictionary in all:
		if r.get("shot", "") == "":
			n.left += int(r.out != BallRule.Out.NO)
			continue
		tried += 1
		if float(r.get("suit", 1.0)) < 0.45:
			n.side += 1
		elif float(r.get("t", 0.0)) < -38.0:
			n.early += 1
		elif float(r.get("t", 0.0)) > 38.0:
			n.late += 1
	var most := "early"
	for k: String in n:
		if n[k] > n[most]:
			most = k
	if n[most] == 0:
		return Words.say("advice_none")
	return Words.say("advice_" + most) % ([n[most]] if most == "left" else [n[most], tried])


## Over the card a milestone, when there is one.
func _draw_road() -> void:
	if _d.is_empty():
		return
	var f := Ui.font(true)
	var way := Rect2(0, 0, _road.size.x, 0)
	var reached: Array = _d.get("miles", [])
	if not reached.is_empty() and _t > 1.0:
		var q := 1.0 - pow(1.0 - clampf((_t - 1.0) / 0.35, 0.0, 1.0), 3.0)
		var i := mini(int((_t - 1.0) / 1.6), reached.size() - 1)
		var text: String = Words.say("mile_new") % Career.mile_text(reached[i][0], reached[i][1])
		var px := Ui.fit(f, text, way.size.x - 80, 19)
		var w_ := f.get_string_size(text, HORIZONTAL_ALIGNMENT_LEFT, -1, px).x + 62
		var at := Rect2((way.size.x - w_) * 0.5, _card.position.y - _road.position.y - 34.0 + (1.0 - q) * 20.0, w_, 42)
		_road.draw_style_box(Ui.box(Color(Ui.GOLD, q), 21), at)
		Draw.paint(_road, "medal", at.position + Vector2(25, 19), 14, Color("#A65B12", q))
		_road.draw_string(f, at.position + Vector2(46, 28), text, HORIZONTAL_ALIGNMENT_LEFT, -1, px, Color(0.22, 0.13, 0.0, q))
