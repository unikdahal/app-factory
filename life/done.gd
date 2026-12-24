class_name MatchDone
extends Control
## After a match: won or not, three stars that land one by one, coins that count up.

signal again
signal go_on
signal friend

var sounds: Sounds
var _d := {}
var _m := {}
var _t := 0.0
var _heard := 0
var _paint: Control
var _row: HBoxContainer
var _help: Button
var _shown := 0


func _ready() -> void:
	set_anchors_and_offsets_preset(PRESET_FULL_RECT)
	mouse_filter = MOUSE_FILTER_STOP
	visible = false
	_paint = Control.new()
	_paint.mouse_filter = MOUSE_FILTER_IGNORE
	_paint.set_anchors_and_offsets_preset(PRESET_FULL_RECT)
	_paint.draw.connect(_draw_all)
	add_child(_paint)
	_row = HBoxContainer.new()
	_row.add_theme_constant_override("separation", 12)
	add_child(_row)
	_help = Ui.big(Words.say("friend_finish"), 1, 18)
	_help.visible = false
	_help.pressed.connect(func() -> void: _leave(friend))
	add_child(_help)


func show_result(m: Dictionary, d: Dictionary) -> void:
	_m = m
	_d = d
	_t = 0.0
	_heard = 0
	_shown = 0
	visible = true
	for c in _row.get_children():
		c.queue_free()
	var a := Ui.big(Words.say("try_again"), 1 if d.won else 0, 20)
	var b := Ui.big(Words.say("go_on"), 0 if d.won else 1, 22)
	a.pressed.connect(func() -> void: _leave(again))
	b.pressed.connect(func() -> void: _leave(go_on))
	for x: Button in [a, b]:
		x.size_flags_horizontal = SIZE_EXPAND_FILL
		x.custom_minimum_size.y = 66
		_row.add_child(x)
	# The story never stops at a match that is too hard.
	_help.visible = not d.won and Career.stars(m.id) == 0 and Career.lost(m.id) >= 3
	_row.modulate.a = 0.0
	if d.won:
		sounds.play("clap_big", -3.0)
		sounds.play("big_cheer", -5.0)
	else:
		sounds.play("aww", -5.0)


func _leave(s: Signal) -> void:
	if _t < 0.5:
		return
	visible = false
	sounds.play("tap", -8.0)
	s.emit()


func _process(dt: float) -> void:
	if not visible:
		return
	_t += dt
	var h := _tall()
	_row.position = Vector2(20, size.y * 0.5 + h * 0.5 + 18 + (12.0 if _has_map() else 0.0))
	_row.size = Vector2(size.x - 40, 66)
	_help.position = Vector2(20, _row.position.y + 80)
	_help.size = Vector2(size.x - 40, 56)
	_help.modulate.a = _row.modulate.a
	_row.modulate.a = clampf((_t - 0.5) / 0.3, 0.0, 1.0)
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
			sounds.play("tap", -14.0, 1.6)
		_shown = to
	_paint.queue_redraw()


## The card has room for the map of the shots, except on a very short phone.
func _tall() -> float:
	return 372.0 + (MAP if _has_map() else 0.0)


const MAP := 108.0


func _has_map() -> bool:
	return size.y > 770.0 and not _help.visible and _d.get("map", []).any(func(b: Dictionary) -> bool: return b.has("far"))


func _mid(text: String, y: float, px: int, c: Color, heavy := true) -> void:
	var f := Ui.font(heavy)
	var w := f.get_string_size(text, HORIZONTAL_ALIGNMENT_LEFT, -1, px).x
	_paint.draw_string(f, Vector2((size.x - w) * 0.5, y), text, HORIZONTAL_ALIGNMENT_LEFT, -1, px, c)


func _draw_all() -> void:
	if _d.is_empty():
		return
	var k := 1.0 - pow(1.0 - clampf(_t / 0.3, 0.0, 1.0), 3.0)
	_paint.draw_rect(Rect2(Vector2(), size), Color(Ui.DEEP, 0.72 * k))
	var h := _tall()
	var y := size.y * 0.5 - h * 0.5 + (1.0 - k) * 60.0 + (12.0 if _has_map() else 0.0)
	if _d.won:
		# Slow rays of light behind the card.
		for i in 14:
			var a := TAU * i / 14.0 + _t * 0.12
			var o := Vector2(size.x * 0.5, y + 86)
			_paint.draw_colored_polygon(PackedVector2Array([o, o + Vector2(cos(a), sin(a)) * 520, o + Vector2(cos(a + 0.17), sin(a + 0.17)) * 520]), Color(Ui.GOLD, 0.055 * k))
	_paint.draw_style_box(Ui.panel(Ui.PANEL, 26), Rect2(20, y, size.x - 40, h))
	# Where this match has brought you on the way to the cup.
	var way := Rect2(20, y - 92, size.x - 40, 78)
	var now := Career.step_part()
	var part := lerpf(float(_d.get("before", now)), now, smoothstep(1.6, 2.4, _t))
	_paint.draw_style_box(Ui.box(Color(Ui.DEEP, 0.92 * k), 20), way)
	_paint.draw_string(Ui.font(true), way.position + Vector2(16, 26), Words.say("road_step") % [Career.step() + 1, Road.text(Career.step())], HORIZONTAL_ALIGNMENT_LEFT, -1, 17, Color.WHITE)
	var won_ := Words.say("n_wins") + " %d/%d" % [roundi(part * Career.matches().size()), Career.matches().size()]
	_paint.draw_string(Ui.font(true), Vector2(way.end.x - 16 - Ui.font(true).get_string_size(won_, HORIZONTAL_ALIGNMENT_LEFT, -1, 16).x, way.position.y + 26), won_, HORIZONTAL_ALIGNMENT_LEFT, -1, 16, Ui.GOLD)
	# A milestone of the whole career, when this match has reached one.
	var reached: Array = _d.get("miles", [])
	if not reached.is_empty() and _t > 1.0:
		var q := 1.0 - pow(1.0 - clampf((_t - 1.0) / 0.35, 0.0, 1.0), 3.0)
		var f_ := Ui.font(true)
		var i := mini(int((_t - 1.0) / 1.6), reached.size() - 1)
		var text: String = Words.say("mile_new") % Career.mile_text(reached[i][0], reached[i][1])
		var px := Ui.fit(f_, text, size.x - 120, 19)
		var w_ := f_.get_string_size(text, HORIZONTAL_ALIGNMENT_LEFT, -1, px).x + 62
		var at := Rect2((size.x - w_) * 0.5, way.position.y - 54 - (1.0 - q) * 30.0, w_, 42)
		_paint.draw_style_box(Ui.box(Color(Ui.GOLD, q), 21), at)
		Draw.paint(_paint, "medal", at.position + Vector2(25, 19), 14, Color("#A65B12", q))
		_paint.draw_string(f_, at.position + Vector2(46, 28), text, HORIZONTAL_ALIGNMENT_LEFT, -1, px, Color(0.22, 0.13, 0.0, q))
	Road.strip(_paint, Rect2(way.position + Vector2(10, 36), Vector2(way.size.x - 20, 34)), Career.step(), part)
	_mid(Words.say("won" if _d.won else "lost"), y + 58, 40, Ui.GOLD if _d.won else Color.WHITE)
	_mid(Words.say("made_line") % [_d.runs, _m.need, _d.balls], y + 86, 17, Ui.SOFT, false)
	for i in 3:
		var c := Vector2(size.x * 0.5 + (i - 1) * 84.0, y + 142 - (8 if i == 1 else 0))
		Draw.paint(_paint, "star_off", c, 32, Color.WHITE)
		if i < int(_d.stars):
			var s := clampf((_t - 0.55 - i * 0.32) / 0.22, 0.0, 1.0)
			if s > 0.0:
				var big := 32.0 * (1.0 + 1.3 * (1.0 - s) * (1.0 - s) + 0.10 * sin(s * PI))
				Draw.paint(_paint, "star", c, big, Color.WHITE)
	var f := Ui.font()
	var rows := [[_d.won, Words.say("star_win")], [_d.clean, Words.say("star_clean") if _m.goal[0] != "clean" else Words.say("star_early")], [_d.goal, Words.goal(_m.goal[0], int(_m.goal[1]))]]
	for i in 3:
		var yy := y + 208 + i * 28
		var got: bool = rows[i][0]
		if got:
			Draw.paint(_paint, "tick", Vector2(56, yy - 6), 9, Ui.TEAL)
		else:
			_paint.draw_circle(Vector2(56, yy - 6), 3.5, Color(Ui.SOFT, 0.6), true, -1.0, true)
		_paint.draw_string(f, Vector2(76, yy), rows[i][1], HORIZONTAL_ALIGNMENT_LEFT, -1, Ui.fit(f, rows[i][1], size.x - 130, 18), Color.WHITE if got else Ui.SOFT)
	if _has_map():
		var my := y + 208 + 3 * 28 - 10
		_paint.draw_line(Vector2(40, my), Vector2(size.x - 40, my), Color(1, 1, 1, 0.12), 1.5)
		ShotMap.paint(_paint, Vector2(98, my + 57), 44.0, _d.map, smoothstep(0.9, 2.0, _t))
		_paint.draw_string(Ui.font(true), Vector2(162, my + 28), Words.say("map_title"), HORIZONTAL_ALIGNMENT_LEFT, -1, 18, Ui.GOLD)
		var lines := ShotMap.lines(_d.map)
		for i in lines.size():
			_paint.draw_string(f, Vector2(162, my + 50 + i * 20), lines[i], HORIZONTAL_ALIGNMENT_LEFT, -1, Ui.fit(f, lines[i], size.x - 162 - 40, 16), Color.WHITE)
	_paint.draw_style_box(Ui.box(Color(0, 0, 0, 0.30), 18), Rect2(40, y + h - 78, size.x - 80, 56))
	Draw.paint(_paint, "coin", Vector2(size.x * 0.5 - 40, y + h - 50), 18, Color.WHITE)
	_paint.draw_string(Ui.font(true), Vector2(size.x * 0.5 - 12, y + h - 40), "+%d" % _shown, HORIZONTAL_ALIGNMENT_LEFT, -1, 30, Ui.GOLD)
