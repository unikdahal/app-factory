class_name Hud
extends Control
## What is written over the street: the chalk wall on top, one word where the ball was hit, the end of the over.

signal open_settings

const WALL := 104.0
const DARK := Color(0.04, 0.07, 0.15)
const GOLD := Color("#FFD98A")

var top := 0.0                       # the notch
var game: OverPlay
var _wall: ColorRect
var _board: Control
var _over: Control
var _gear: Button
var _air: Button
var _shown_total := ""
var _write := 1.0
var _word := {}
var _big := {}
var _hint := ""
var _hint_a := 0.0
var _summary := {}
var _summary_t := 0.0
var _say := ""
var _say_t := 0.0


func _ready() -> void:
	set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	mouse_filter = Control.MOUSE_FILTER_IGNORE
	_wall = ColorRect.new()
	_wall.mouse_filter = Control.MOUSE_FILTER_IGNORE
	var m := ShaderMaterial.new()
	m.shader = load("res://look/shaders/wall.gdshader")
	_wall.material = m
	_wall.visible = false
	add_child(_wall)
	_over = _layer(_draw_over)
	_over.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	_board = _layer(_draw_board)
	_gear = Button.new()
	_gear.accessibility_name = Words.say("settings")
	_gear.draw.connect(_draw_gear)
	_gear.pressed.connect(func() -> void: open_settings.emit())
	for s in ["normal", "hover", "pressed", "hover_pressed"]:
		_gear.add_theme_stylebox_override(s, StyleBoxEmpty.new())
	add_child(_gear)
	_air = Ui.button(Words.say("ground_hit"))
	_air.visible = false
	_air.pressed.connect(func() -> void:
		game.air_hit = not game.air_hit
		_air.text = Words.say("air_hit" if game.air_hit else "ground_hit"))
	add_child(_air)
	resized.connect(_layout)
	_layout()


func _layer(draw_: Callable) -> Control:
	var c := Control.new()
	c.mouse_filter = Control.MOUSE_FILTER_IGNORE
	c.draw.connect(draw_)
	add_child(c)
	return c


func _layout() -> void:
	var px := size.x / maxf(1.0, DisplayServer.window_get_size().x)
	top = maxf(0.0, DisplayServer.get_display_safe_area().position.y * px) if OS.has_feature("android") else 0.0
	_wall.position = Vector2()
	_wall.size = Vector2(size.x, top + WALL)
	(_wall.material as ShaderMaterial).set_shader_parameter("size", _wall.size)
	_board.position = Vector2(0, top)
	_board.size = Vector2(size.x, WALL)
	_gear.position = Vector2(size.x - 60, top - 4)
	_gear.size = Vector2(52, 52)
	_air.size = Vector2(190, 56)
	_air.position = Vector2(size.x - 206, size.y - 96)


func show_easy(on: bool) -> void:
	_air.visible = on


## True when a finger there belongs to a button and not to the bat.
func is_button(p: Vector2) -> bool:
	return Rect2(_gear.position, _gear.size).has_point(p) or (_air.visible and Rect2(_air.position, _air.size).has_point(p))


func board(g: OverPlay) -> void:
	game = g
	if str(g.total()) != _shown_total:
		_shown_total = str(g.total())
		_write = 0.0
	_board.queue_redraw()


func hint(text: String) -> void:
	_hint = text


func quiet() -> void:
	_big = {}


func word(g: OverPlay, r: Dictionary, at: Vector3) -> void:
	var side := "early" if r.t < 0.0 else "late"
	var key := side
	match int(r.contact):
		BallRule.Contact.PERFECT: key = "perfect"
		BallRule.Contact.GOOD: key = "good" if absf(r.t) < 34.0 * r.window else side
		BallRule.Contact.BLOCKED: key = "blocked"
		BallRule.Contact.LEFT: key = "left"
	if r.contact != BallRule.Contact.PERFECT and r.stroke > BallRule.Stroke.BLOCK and r.suit < 0.45:
		key = "wrong_side"
	var p := g.cam.unproject_position(at)
	_word = {"text": Words.say(key), "at": Vector2(clampf(p.x, 90.0, size.x - 90.0), p.y), "t": clampf(r.t / (142.0 * maxf(r.window, 0.2)), -1.0, 1.0),
		"age": 0.0, "burst": 1.0 if key == "perfect" else (0.6 if r.contact == BallRule.Contact.GOOD else 0.0), "seen": p, "bar": r.stroke > BallRule.Stroke.BLOCK, "colour": GOLD if key == "perfect" else Looks.CHALK}


func too_late(g: OverPlay, at: Vector3) -> void:
	var p := g.cam.unproject_position(at)
	_word = {"text": Words.say("late"), "at": Vector2(clampf(p.x, 90.0, size.x - 90.0), p.y), "t": 1.0, "age": 0.0, "burst": 0.0, "seen": p, "bar": true, "colour": Looks.CHALK}


func result(_g: OverPlay, r: Dictionary) -> void:
	var text := ""
	var strong: bool = r.four or r.six
	if r.out == BallRule.Out.BOWLED:
		text = Words.say("out_bowled")
	elif r.out != BallRule.Out.NO:
		text = Words.say("out_caught")
	elif strong:
		text = Words.say("six" if r.six else "four")
	elif r.dropped:
		text = Words.say("dropped")
	elif r.runs > 0:
		text = Words.say("runs_one" if r.runs == 1 else "runs") % r.runs
	elif r.contact == BallRule.Contact.MISSED:
		text = Words.say("missed")
	if text != "":
		_big = {"text": text, "age": 0.0, "strong": strong}


func say(text: String) -> void:
	_say = text
	_say_t = 0.0


## d: {title, line, button}
func summary(d: Dictionary) -> void:
	_summary = d
	_summary_t = 0.0
	_big = {}


func leave_summary() -> void:
	_summary = {}


func _process(real_dt: float) -> void:
	var dt := Clock.delta(real_dt)
	if _write < 1.0:
		_write = minf(1.0, _write + dt / 0.28)
		_board.queue_redraw()
	if not _word.is_empty():
		_word.age += dt
		if _word.age > 0.8:
			_word = {}
	if not _big.is_empty():
		_big.age += dt
	_hint_a = move_toward(_hint_a, 1.0 if _hint != "" and _summary.is_empty() else 0.0, dt * 4.0)
	_say_t += dt
	_summary_t += dt
	_over.queue_redraw()


func _draw_board() -> void:
	if game == null:
		return
	var w := size.x
	var f := Ui.font()
	var h := Ui.font(true)
	var match_: bool = not game.plan.is_empty() and not game.opening
	_board.draw_style_box(Ui.panel(Color(Ui.DEEP, 0.80), 20), Rect2(10, 6, w - 78, WALL - 14))
	# The runs, large. They jump a little when they change.
	var pop := 1.0 + 0.22 * sin(_write * PI) * float(_write < 1.0)
	var px := int(50.0 * pop)
	_board.draw_string(h, Vector2(24, 60 + (px - 50) * 0.3), _shown_total, HORIZONTAL_ALIGNMENT_LEFT, -1, px, Color.WHITE)
	var x0 := 24.0 + maxf(h.get_string_size(_shown_total, HORIZONTAL_ALIGNMENT_LEFT, -1, 50).x, 30.0) + 14.0
	var head: String = Words.say("over") % game.over_no
	var line: String = Words.say("best") % game.best if game.best > 0 else ""
	if game.opening:
		head = Words.say("last_ball")
		line = ""
	elif match_:
		var need := maxi(0, int(game.plan.need) - game.total())
		head = Words.say("need_now") % [need, game.needed() - game.results.size()] if need > 0 else Words.say("won")
		line = ""
	_board.draw_string(h, Vector2(x0, 36), head, HORIZONTAL_ALIGNMENT_LEFT, w - 88 - x0, 20, Ui.GOLD)
	if match_:
		# Sticks that still stand: how often you may still be out.
		for i in int(game.plan.outs):
			var up: bool = i < int(game.plan.outs) - game.outs()
			var at := Vector2(x0 + 10 + i * 22, 54)
			Draw.paint(_board, "stumps", at, 9, Color.WHITE if up else Color(Ui.SOFT, 0.28))
	elif line != "":
		_board.draw_string(f, Vector2(x0, 60), line, HORIZONTAL_ALIGNMENT_LEFT, -1, 16, Ui.SOFT)
	# One mark for each ball.
	var n: int = game.needed()
	var step := minf(24.0, (w - 112.0) / n)
	var r_ := minf(9.5, step * 0.44)
	for i in n:
		var p := Vector2(32 + step * i, 80)
		if i >= game.results.size():
			_board.draw_arc(p, r_ - 1.5, 0, TAU, 20, Color.WHITE if i == game.results.size() else Color(Ui.SOFT, 0.45), 1.6, true)
			continue
		var r: Dictionary = game.results[i]
		var out: bool = r.out != BallRule.Out.NO
		var c := Ui.RED if out else (Ui.GOLD if r.runs >= 4 else (Ui.TEAL if r.runs > 0 else Ui.EDGE))
		_board.draw_circle(p, r_, c, true, -1.0, true)
		if r_ > 6.0:
			var t := "W" if out else str(r.runs)
			var tw := h.get_string_size(t, HORIZONTAL_ALIGNMENT_LEFT, -1, 13).x
			_board.draw_string(h, p + Vector2(-tw * 0.5, 4.8), t, HORIZONTAL_ALIGNMENT_LEFT, -1, 13, Color("#1A1204") if r.runs >= 1 and not out else Color.WHITE)
	# The ring with the fielders: bat in the middle, up is the bowler.
	var o := Vector2(w - 34, 74)
	_board.draw_circle(o, 25, Color(Ui.DEEP, 0.80), true, -1.0, true)
	_board.draw_arc(o, 22, 0, TAU, 40, Color(Color.WHITE, 0.55), 1.4, true)
	_board.draw_line(o + Vector2(0, -5), o + Vector2(0, 1), Ui.GOLD, 2.6, true)
	for a: Vector3 in game._fielder_at:
		_board.draw_circle(o + Vector2(a.x, a.z) / 32.0 * 20.0, 2.6, Ui.RED, true, -1.0, true)


func _draw_gear() -> void:
	var o := Vector2(26, 26)
	_gear.draw_circle(o, 21, Color(Ui.DEEP, 0.80), true, -1.0, true)
	var c := Color(Looks.CHALK, 0.95)
	for i in 3:
		var y := -7.0 + i * 7.0
		_gear.draw_line(o + Vector2(-10, y), o + Vector2(10, y), c, 2.2, true)
		_gear.draw_circle(o + Vector2([4.0, -4.0, 2.0][i], y), 3.4, c)


func _text(text: String, centre: Vector2, px: int, colour: Color, edge := 0.66) -> void:
	var f := Ui.font(true)
	var w := f.get_string_size(text, HORIZONTAL_ALIGNMENT_LEFT, -1, px).x
	if w > size.x - 28.0:
		px = int(px * (size.x - 28.0) / w)
		w = f.get_string_size(text, HORIZONTAL_ALIGNMENT_LEFT, -1, px).x
	var at := centre + Vector2(-w * 0.5, f.get_ascent(px) * 0.36)
	_over.draw_string_outline(f, at, text, HORIZONTAL_ALIGNMENT_LEFT, -1, px, int(maxf(4.0, px * 0.20)), Color(DARK, edge * colour.a))
	_over.draw_string(f, at, text, HORIZONTAL_ALIGNMENT_LEFT, -1, px, colour)


func _draw_over() -> void:
	var c := Looks.CHALK
	if not _word.is_empty():
		var a: float = clampf(_word.age / 0.06, 0.0, 1.0) * clampf((0.8 - _word.age) / 0.4, 0.0, 1.0)
		var at: Vector2 = _word.at - Vector2(0, 46.0 + 14.0 * (1.0 - exp(-_word.age * 6.0)))
		at.y = maxf(at.y, top + WALL + 40)
		if _word.burst > 0.0 and _word.age < 0.22:
			_draw_burst(_word.seen, _word.age / 0.22, _word.burst)
		_text(_word.text, at, 27, Color(_word.colour, a))
		if _word.bar:
			var y := at + Vector2(0, 23)
			_over.draw_line(y + Vector2(-42, 0), y + Vector2(42, 0), Color(DARK, 0.6 * a), 7.0, true)
			_over.draw_line(y + Vector2(-40, 0), y + Vector2(40, 0), Color(c, 0.8 * a), 2.6, true)
			_over.draw_line(y + Vector2(0, -6), y + Vector2(0, 6), Color(c, a), 2.6, true)
			_over.draw_circle(y + Vector2(_word.t * 40.0, 0), 6.5, Color(DARK, 0.8 * a))
			_over.draw_circle(y + Vector2(_word.t * 40.0, 0), 5.0, Color(GOLD, a))
	if not _big.is_empty():
		var k: float = _big.age
		var pop := 1.0 + (0.35 * exp(-k * 13.0) * cos(k * 20.0) if not game.calm else 0.0)
		_text(_big.text, Vector2(size.x * 0.5, top + WALL + 58), int((62.0 if _big.strong else 38.0) * pop),
			Color(GOLD if _big.strong else c, clampf(k / 0.05, 0.0, 1.0)))
	if _hint_a > 0.01:
		_text(_hint, Vector2(size.x * 0.5, size.y - 70), 21, Color(c, _hint_a), 0.8)
		_draw_thumb(Vector2(size.x * 0.5, size.y - 128), _hint_a)
	if _say != "" and _say_t < 2.2:
		_bubble(_say, clampf(_say_t / 0.12, 0.0, 1.0) * clampf((2.2 - _say_t) / 0.25, 0.0, 1.0))
	if not _summary.is_empty():
		_draw_summary()


## Chalk lines that jump away from the place where bat and ball met.
func _draw_burst(at: Vector2, k: float, strength: float) -> void:
	var go := 1.0 - pow(1.0 - k, 3.0)
	var n := 9 if strength > 0.9 else 6
	for i in n:
		var a := TAU * (i + 0.3 * sin(i * 5.1)) / n + 0.35
		var d := Vector2(cos(a), sin(a))
		var far := (15.0 + 7.0 * absf(sin(i * 2.7))) * strength
		var from := at + d * (11.0 + far * go)
		var to := at + d * (11.0 + far * (0.35 + 1.35 * go))
		_over.draw_line(from, to, Color(DARK, 0.45 * (1.0 - k)), 6.0 * strength * (1.0 - k) + 2.0, true)
		_over.draw_line(from, to, Color(GOLD if strength > 0.9 else Looks.CHALK, 1.0 - k * k), 3.6 * strength * (1.0 - k) + 0.8, true)


## A thumb that shows the movement once and again.
func _draw_thumb(at: Vector2, a: float) -> void:
	var t := fmod(Time.get_ticks_msec() / 1000.0, 2.0)
	var c := Looks.CHALK
	var press := smoothstep(0.0, 0.25, t)
	var go := smoothstep(0.95, 1.12, t)
	var fade := (1.0 - smoothstep(1.35, 1.7, t)) * a
	var mode := game.thumb.mode if game != null else 0
	var move := Vector2(34, -52) * go if mode != Thumb.Mode.EASY else Vector2()
	if mode == Thumb.Mode.HOLD:
		move = Vector2(34, -52) * smoothstep(0.4, 0.95, t)
	var p := at + move
	if go > 0.0 and mode == Thumb.Mode.FLICK:
		_over.draw_line(at, p, Color(c, 0.55 * fade), 9.0, true)
	_over.draw_arc(p, 21.0 + 5.0 * (1.0 - press), 0, TAU, 36, Color(c, fade * press), 2.6, true)
	_over.draw_circle(p, 14.0, Color(c, 0.85 * fade * press))


func _bubble(text: String, a: float) -> void:
	var f := Ui.font(true)
	var w := f.get_string_size(text, HORIZONTAL_ALIGNMENT_LEFT, -1, 24).x + 34
	var at := Vector2(size.x * 0.5 - w * 0.5, size.y * 0.30)
	_over.draw_style_box(Ui.box(Color(Color.WHITE, a), 18), Rect2(at, Vector2(w, 46)))
	_over.draw_colored_polygon(PackedVector2Array([at + Vector2(w * 0.5 - 9, 45), at + Vector2(w * 0.5 + 9, 45), at + Vector2(w * 0.5 + 2, 58)]), Color(Color.WHITE, a))
	_over.draw_string(f, at + Vector2(17, 32), text, HORIZONTAL_ALIGNMENT_LEFT, -1, 24, Color(Ui.DEEP, a))


func _draw_summary() -> void:
	var k := clampf(_summary_t / 0.30, 0.0, 1.0)
	k = 1.0 - (1.0 - k) * (1.0 - k)
	var h := 226.0
	var y := lerpf(size.y, size.y - h, k)
	_over.draw_style_box(Ui.panel(Color(Ui.PANEL, 0.97), 28), Rect2(0, y, size.x, h + 40))
	var f := Ui.font(true)
	_over.draw_string(f, Vector2(24, y + 50), _summary.title, HORIZONTAL_ALIGNMENT_LEFT, size.x - 48, 34, Color.WHITE)
	_over.draw_string(Ui.font(), Vector2(24, y + 80), _summary.line, HORIZONTAL_ALIGNMENT_LEFT, size.x - 48, 18, Ui.SOFT)
	var by := y + 110
	_over.draw_style_box(Ui.solid(Ui.GOLD, Color("#C27F0E"), 20), Rect2(20, by, size.x - 40, 66))
	var t: String = _summary.button
	var w := f.get_string_size(t, HORIZONTAL_ALIGNMENT_LEFT, -1, 25).x
	_over.draw_string(f, Vector2(size.x * 0.5 - w * 0.5, by + 41), t, HORIZONTAL_ALIGNMENT_LEFT, -1, 25, Color("#3A2300"))
