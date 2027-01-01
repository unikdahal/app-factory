class_name Hud
extends Control
## What is written over the street: the chalk wall on top, one word where the ball was hit, the end of the over.

signal open_settings
signal skip_lesson
signal leave_drill
signal share_picture

const WALL := 112.0
const DARK := Color(0.04, 0.07, 0.15)
const GOLD := Color("#FFD98A")
const CHALK := Color("#F3EFE2")

var top := 0.0                       # the notch
var game: OverPlay
var _wall: ColorRect
var _board: Control
var _over: Control
var _gear: Button
var _air: Button
var _skip: Button
var _shown_total := ""
var _write := 1.0
var _word := {}
var _big := {}
var _hint := ""
var _hint_a := 0.0
var review := preload("res://match/over_review.gd").new()
var _summary := {}
var _summary_t := 0.0
var _say := ""
var _say_t := 0.0
var _beat := {}
var _beat_t := 9.0
var _shot := ""
var _shot_new := 0
var _shot_t := 9.0
var _again := ""
var _again_t := 0.0
var _fly := {}                       # runs on their way from the field up to the board
var _landed := 0                     # runs that have arrived before the ball is counted
var count_in := 0                     # three, two, one
var _fire := 9.0                     # seconds since the street came with you
var _warm := 0.0                     # what the clapping bar shows
var _run: Button
var _eye: Button                      # in a replay: stop and look around
var _send: Button                     # and give the picture to a friend
var _run_c := -1.0
var _faces := {}
var _shade: ColorRect
## 0 clear, 1 dark: the moment between two balls.
var shade := 0.0:
	set(v):
		shade = v
		_shade.color.a = v
		_shade.visible = v > 0.0


func _ready() -> void:
	set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	mouse_filter = Control.MOUSE_FILTER_IGNORE
	_shade = ColorRect.new()
	_shade.color = Color(0.05, 0.04, 0.05, 0.0)
	_shade.visible = false
	_shade.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_shade.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	add_child(_shade)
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
	_skip = Ui.button(Words.say("skip"))
	_skip.visible = false
	_skip.pressed.connect(func() -> void: skip_lesson.emit())
	add_child(_skip)
	_run = Button.new()
	_run.visible = false
	_run.accessibility_name = Words.say("one_more")
	for st in ["normal", "hover", "pressed", "hover_pressed", "focus"]:
		_run.add_theme_stylebox_override(st, StyleBoxEmpty.new())
	_run.button_down.connect(func() -> void:
		if _run_back:
			game.call_back()
		else:
			game.call_run())
	_run.draw.connect(_draw_run)
	add_child(_run)
	_eye = Ui.button(Words.say("look_around"))
	_eye.visible = false
	_eye.pressed.connect(func() -> void:
		game.look_around()
		_eye.text = Words.say("look_on" if not game.look.is_empty() else "look_around"))
	add_child(_eye)
	_send = Ui.button(Words.say("look_send"))
	_send.visible = false
	_send.pressed.connect(func() -> void: share_picture.emit())
	add_child(_send)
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
	_gear.position = Vector2(size.x - 60, top + (16 if game != null and game.opening else -4))
	_gear.size = Vector2(52, 52)
	_run.size = Vector2(118, 96)
	_run.position = Vector2(size.x - 126, size.y - 312)
	_skip.size = Vector2(112, 52)
	_skip.position = Vector2(size.x - 126, top + WALL + 34)
	_eye.size = Vector2(168, 52)
	_eye.position = Vector2(size.x - 180, top + 58)
	_send.size = Vector2(168, 52)
	_send.position = Vector2(12, top + 58)
	_air.size = Vector2(190, 56)
	_air.position = Vector2(size.x - 206, size.y - 96)


func show_skip(on: bool) -> void:
	_skip.visible = on


func show_easy(on: bool) -> void:
	_air.visible = on and _summary.is_empty()


## True when a finger there belongs to a button and not to the bat.
func is_button(p: Vector2) -> bool:
	for b in [_eye, _send]:
		if b.visible and Rect2(b.position, b.size).has_point(p):
			return true
	return Rect2(_gear.position, _gear.size).has_point(p) or (_run.visible and Rect2(_run.position, _run.size).grow(12).has_point(p)) or (_air.visible and Rect2(_air.position, _air.size).has_point(p)) or (_skip.visible and Rect2(_skip.position, _skip.size).has_point(p))


func board(g: OverPlay) -> void:
	game = g
	_layout()
	_gear.queue_redraw()
	_landed = 0
	_fly = {}
	if str(g.total()) != _shown_total:
		_shown_total = str(g.total())
		_write = 0.0
	_board.queue_redraw()


func hint(text: String) -> void:
	if text != _hint:
		_hint_t = 0.0
	_hint = text


var _hint_t := 0.0


## A hint is read once. After that it is in the way, and in a replay it has no business at all.
func _can_coach() -> bool:
	return game == null or (not game.shoe_close and not game._swing and game.state in [OverPlay.State.WAIT, OverPlay.State.RUN_UP, OverPlay.State.FLIGHT])


func _hint_on() -> bool:
	if not _can_coach() or _hint == "" or not _summary.is_empty() or _again != "":
		return false
	if game == null or game.state == OverPlay.State.WAIT and _hint_t < 3.0:
		return true
	return _hint_t < 3.0 or game.waits or game.drill.get("kind", "") in ["lesson", "shot"] and game.state in [OverPlay.State.WAIT, OverPlay.State.RUN_UP] or game.opening


const WORD := 0.85


var _gain := 0
var _gain_t := 9.0


## Points of a small game.
func gain(n: int) -> void:
	_gain = n
	_gain_t = 0.0
	_board.queue_redraw()


func done_balls() -> int:
	return game.results.size()


## Early on the left, late on the right, and how much.
func _timing_bar(y: Vector2, t: float, a: float, ms := 0) -> void:
	# The same timing bands as on the practice card. The white marker
	# is the player's input, with early on the left and late on the right.
	review.meter(_over, y, 100.0, t, game.tune, a)
	if ms != 0:
		var f := Ui.font(true)
		var text: String = Words.say("ms_early" if ms < 0 else "ms_late") % absi(ms)
		var w := f.get_string_size(text, HORIZONTAL_ALIGNMENT_LEFT, -1, 17).x
		_over.draw_string_outline(f, y + Vector2(-w * 0.5, 24), text, HORIZONTAL_ALIGNMENT_LEFT, -1, 17, 6, Color(DARK, 0.8 * a))
		_over.draw_string(f, y + Vector2(-w * 0.5, 24), text, HORIZONTAL_ALIGNMENT_LEFT, -1, 17, Color(CHALK, a))


func quiet() -> void:
	_big = {}


## The whole street is on your side now.
func fire() -> void:
	_fire = -1.0 if not _big.is_empty() else 0.0            # after the word for the hit, not at the same time


func word(g: OverPlay, r: Dictionary, at: Vector3) -> void:
	var side := "early" if r.t < 0.0 else "late"
	var key := side
	match int(r.contact):
		BallRule.Contact.PERFECT: key = "perfect"
		BallRule.Contact.GOOD: key = "good" if absf(r.t) < 34.0 * r.window else side
		BallRule.Contact.BLOCKED: key = "blocked"
		BallRule.Contact.EDGE: key = "edge_" + r.edge if r.get("edge", "") != "" else side
		BallRule.Contact.LEFT: key = "left_well" if g._ball.get("bouncer", false) or r.out == BallRule.Out.NO and absf(float(g._ball["line"])) > 0.55 else "left"
	if r.stroke > BallRule.Stroke.BLOCK and r.suit < BallRule.WRONG_BELOW and r.contact < BallRule.Contact.EDGE:
		key = "wrong_side_timed" if key == "perfect" else "wrong_side"          # the time was right, the way was not
	var p := g.cam.unproject_position(at)
	_word = {"text": Words.say(key), "at": Vector2(clampf(p.x, 90.0, size.x - 90.0), p.y), "t": clampf(r.t / (g.tune.edge * maxf(r.window, 0.001)), -1.0, 1.0),
		"ms": roundi(r.t) if absi(roundi(r.t)) >= 5 and r.contact != BallRule.Contact.PERFECT else 0, "age": -0.05 if g.calm else 0.0, "burst": 1.0 if key == "perfect" else (0.6 if r.contact == BallRule.Contact.GOOD else 0.0), "seen": p, "bar": r.stroke > BallRule.Stroke.BLOCK, "colour": GOLD if key == "perfect" else Looks.CHALK}


func too_late(g: OverPlay, at: Vector3) -> void:
	var p := g.cam.unproject_position(at)
	_word = {"text": Words.say("late"), "at": Vector2(clampf(p.x, 90.0, size.x - 90.0), p.y), "t": 1.0, "age": 0.0, "burst": 0.0, "seen": p, "bar": true, "colour": Looks.CHALK}


func result(_g: OverPlay, r: Dictionary) -> void:
	var text := ""
	var strong: bool = r.four or r.six
	var colour := Color(GOLD) if strong else Looks.CHALK
	if r.out != BallRule.Out.NO:
		colour = Color("#FF8A7A")
	elif r.get("called", false):
		colour = Color("#7DF0DC")
	if r.out != BallRule.Out.NO and not game.drill.is_empty():
		text = Words.say("nearly")                  # nobody is out in the first lesson
	elif r.out == BallRule.Out.BOWLED:
		text = Words.say("out_bowled")
	elif r.out == BallRule.Out.RUN_OUT:
		text = Words.say("out_run")
	elif r.out == BallRule.Out.OVER_ROOF:
		text = Words.say("out_roof")
	elif r.out == BallRule.Out.LEG:
		text = Words.say("out_leg")
	elif r.get("wide", false) and not game.plan.is_empty():
		text = Words.say("wide")
		colour = Color("#7DF0DC")
	elif r.get("leg", false) and not game.plan.is_empty():
		text = Words.say("leg_once")
	elif r.out != BallRule.Out.NO:
		text = Words.say("out_caught")
	elif r.get("called", false):
		text = Words.say("run_made") % r.runs
	elif r.four or r.six:
		text = Words.say("six" if r.six else "four")
	elif r.dropped:
		text = Words.say("dropped") if r.runs == 0 else Words.say("drop_one") if r.runs == 1 else Words.say("drop_many") % r.runs
	elif r.runs > 0:
		text = Words.say("runs_one" if r.runs == 1 else "runs") % r.runs
	elif r.contact == BallRule.Contact.MISSED:
		text = Words.say("missed")
	if text != "":
		_big = {"text": text, "age": 0.0, "strong": strong, "bad": r.out != BallRule.Out.NO and game.drill.is_empty(), "loud": strong or r.out != BallRule.Out.NO and game.drill.is_empty() or r.get("called", false), "colour": colour}
	if r.runs > 0 and r.out == BallRule.Out.NO:
		_fly = {"n": int(r.runs), "age": -0.06, "from": Vector2(size.x * 0.13, top + WALL + 96.0)}


## A line from somebody on the street, with his face.
func talk(b: Dictionary) -> void:
	_beat = b.duplicate()
	_beat_t = 0.0
	# After a ball somebody may stand large in the picture: then the words come below, not over his face. They stay where they came.
	_beat.low = game != null and game.state == OverPlay.State.AFTER


## The name of the shot. `coins` above zero: it is a new one in the shot book.
func shot(name_: String, coins: int) -> void:
	_shot = name_
	_shot_new = coins
	_shot_t = -0.30                       # first the word for the timing, then the name


var _again_line := ""


func replay(name_: String, line := "") -> void:
	_again_line = line
	_shot_t = 9.0
	_beat_t = 9.0
	if name_ != "":
		_big = {}
	_again = name_
	_again_t = 0.0
	_board.visible = name_ == ""


var _run_back := false


## The run is called. For a moment the same button sends both back.
func offer_back() -> void:
	_run_back = true
	_run.visible = true
	_run.queue_redraw()


func offer_run(chance: float) -> void:
	_run_back = false
	_run_c = chance
	_run.visible = chance >= 0.0
	# On the side where the ball is not.
	var right: bool = float(game._result.get("angle", 0.0)) * game.view.hand > 24.0
	_run.position.x = 12.0 if right else size.x - 130.0
	_run.queue_redraw()


func _draw_run() -> void:
	if _run_back:
		var rb := Rect2(Vector2(), _run.size)
		_run.draw_style_box(Ui.plate(Ui.RED.lightened(0.10), Ui.RED.darkened(0.12), Color(1, 1, 1, 0.55), Ui.RED.darkened(0.45), 16, Vector4(), 4.0), rb)
		var fb := Ui.font(true)
		var tb: String = Words.say("call_no" if game._ground.get("call", "") != "" else "run_back")
		var pb := Ui.fit(fb, tb, rb.size.x - 14.0, 25)
		_run.draw_string(fb, Vector2((rb.size.x - fb.get_string_size(tb, HORIZONTAL_ALIGNMENT_LEFT, -1, pb).x) * 0.5, 56), tb, HORIZONTAL_ALIGNMENT_LEFT, -1, pb, Color.WHITE)
		return
	var c: Color = Ui.TEAL if _run_c >= BallRule.SURE else (Ui.GOLD if _run_c > 0.55 else Ui.RED)
	var r := Rect2(Vector2(), _run.size)
	_run.draw_style_box(Ui.plate(c.lightened(0.16), c.darkened(0.08), Color(1, 1, 1, 0.55), c.darkened(0.45), 16, Vector4(), 4.0), r)
	var f := Ui.font(true)
	var t := Words.say("call_yes" if game._ground.get("call", "") != "" else "one_more" if game._result.get("runs", 0) > 0 else "run_now")
	var px := Ui.fit(f, t, r.size.x - 14.0, 25)
	# An arrow up: a flick to the top does the same.
	var m := Vector2(r.size.x * 0.5, 18.0 - 2.0 * sin(Time.get_ticks_msec() * 0.012))
	_run.draw_polyline(PackedVector2Array([m + Vector2(-11, 6), m + Vector2(0, -5), m + Vector2(11, 6)]), Color("#1A1204"), 4.0, true)
	_run.draw_string(f, Vector2((r.size.x - f.get_string_size(t, HORIZONTAL_ALIGNMENT_LEFT, -1, px).x) * 0.5, 54), t, HORIZONTAL_ALIGNMENT_LEFT, -1, px, Color("#1A1204"))
	var l := Words.say("run_safe" if _run_c >= BallRule.SURE else ("run_close" if _run_c > 0.55 else "run_mad"))
	var lp := Ui.fit(f, l, r.size.x - 14.0, 18)
	_run.draw_string(f, Vector2((r.size.x - f.get_string_size(l, HORIZONTAL_ALIGNMENT_LEFT, -1, lp).x) * 0.5, 76), l, HORIZONTAL_ALIGNMENT_LEFT, -1, lp, Color(0.10, 0.07, 0.02, 0.88))


var intro := "":
	set(v):
		intro = v
		_intro_t = 0.0
		if _board != null:
			_board.visible = v == ""
var intro_line := ""
var _intro_t := 0.0
var _shout := {}


## One short word over somebody who calls: "Yes!", "Wait!", "Mine!"
func shout(r: Rig, text: String) -> void:
	_shout = {"r": r, "text": text, "age": 0.0}


func _draw_shout() -> void:
	if _shout.is_empty() or game == null:
		return
	_shout.age += get_process_delta_time()
	if _shout.age > 0.9 or not is_instance_valid(_shout.r):
		_shout = {}
		return
	var at: Vector3 = _shout.r.global_position + Vector3(0, 2.05, 0)
	if game.cam.is_position_behind(at):
		return
	var p := game.cam.unproject_position(at)
	var a := clampf(_shout.age / 0.08, 0.0, 1.0) * clampf((0.9 - _shout.age) / 0.2, 0.0, 1.0)
	var f := Ui.font(true)
	var w := f.get_string_size(_shout.text, HORIZONTAL_ALIGNMENT_LEFT, -1, 19).x
	p.x = clampf(p.x, w * 0.5 + 16.0, size.x - w * 0.5 - 16.0)
	p.y = maxf(p.y, top + WALL + 30.0)
	_over.draw_style_box(Ui.box(Color(1, 1, 1, 0.94 * a), 13), Rect2(p.x - w * 0.5 - 10.0, p.y - 22.0, w + 20.0, 28.0))
	_over.draw_colored_polygon(PackedVector2Array([p + Vector2(-5, 5), p + Vector2(6, 5), p + Vector2(0, 14)]), Color(1, 1, 1, 0.94 * a))
	_over.draw_string(f, Vector2(p.x - w * 0.5, p.y - 1.0), _shout.text, HORIZONTAL_ALIGNMENT_LEFT, -1, 19, Color(Ui.DEEP, a))


func _draw_intro() -> void:
	if intro == "":
		return
	_intro_t += get_process_delta_time()
	var k := clampf(_intro_t / 0.35, 0.0, 1.0)
	k = 1.0 - pow(1.0 - k, 3.0)
	var f := Ui.font()
	var h := Ui.font(true)
	var y := size.y * 0.80
	_over.draw_rect(Rect2(0, 0, size.x, top + size.y * 0.05 * k), Color.BLACK)
	_over.draw_rect(Rect2(0, size.y * (1.0 - 0.05 * k), size.x, size.y * 0.05 * k), Color.BLACK)
	_over.draw_rect(Rect2(24, y - 30.0, 5, 64.0 * k), Color(Ui.GOLD, k))
	var px := Ui.fit(h, intro, size.x - 66.0, 30)
	_over.draw_string_outline(h, Vector2(42, y), intro, HORIZONTAL_ALIGNMENT_LEFT, -1, px, 8, Color(DARK, 0.7 * k))
	_over.draw_string(h, Vector2(42, y), intro, HORIZONTAL_ALIGNMENT_LEFT, -1, px, Color(Color.WHITE, k))
	_over.draw_string_outline(h, Vector2(42, y + 29), intro_line, HORIZONTAL_ALIGNMENT_LEFT, -1, 21, 7, Color(DARK, 0.7 * k))
	_over.draw_string(h, Vector2(42, y + 29), intro_line, HORIZONTAL_ALIGNMENT_LEFT, -1, 21, Color(Ui.GOLD, k))
	var tap: String = Words.say("tap_on")
	_over.draw_string(f, Vector2((size.x - f.get_string_size(tap, HORIZONTAL_ALIGNMENT_LEFT, -1, 16).x) * 0.5, size.y * 0.975 + 5.0), tap, HORIZONTAL_ALIGNMENT_LEFT, -1, 16, Color(Color.WHITE, 0.75 * k))


func _draw_story() -> void:
	var f := Ui.font()
	var h := Ui.font(true)
	_draw_intro()
	_draw_shout()
	# Who says what.
	if _beat_t < 3.8 and not _beat.is_empty():
		var k := 1.0 - pow(1.0 - clampf(_beat_t / 0.22, 0.0, 1.0), 3.0)
		var a := k * clampf((3.8 - _beat_t) / 0.3, 0.0, 1.0)
		var tw := f.get_string_size(_beat.text, HORIZONTAL_ALIGNMENT_LEFT, -1, 19).x
		tw = maxf(tw, h.get_string_size(Career.name_of(_beat.who), HORIZONTAL_ALIGNMENT_LEFT, -1, 16).x)
		var wide := minf(size.x - 74.0, tw + 92.0)
		var said := Ui.lines(f, _beat.text, wide - 76, 19)
		var tall := maxf(58.0, 35.0 + 23.0 * said.size())
		var y := top + WALL + (112.0 if not _big.is_empty() else 26.0)
		if _beat.get("low", false) or game != null and (game.on_him or int(game._result.get("out", 0)) == BallRule.Out.BOWLED and game.state != OverPlay.State.WAIT):
			y = size.y * 0.80                # his face and his raised arm stay free
		var x := 12.0 - (1.0 - k) * 40.0
		_over.draw_style_box(Ui.box(Color(Ui.DEEP, 0.84 * a), 26), Rect2(x, y, wide, tall))
		if not _faces.has(_beat.who):
			var path := "res://look/people/%s_face.png" % _beat.who
			_faces[_beat.who] = load(path) if ResourceLoader.exists(path) else null
		_over.draw_circle(Vector2(x + 30, y + 29), 25, Color(Ui.GOLD, a), true, -1.0, true)
		if _faces[_beat.who] != null:
			_over.draw_texture_rect(_faces[_beat.who], Rect2(x + 7, y + 6, 46, 46), false, Color(1, 1, 1, a))
		_over.draw_string(h, Vector2(x + 64, y + 22), Career.name_of(_beat.who), HORIZONTAL_ALIGNMENT_LEFT, -1, 16, Color(Ui.GOLD, a))
		for i in said.size():
			_over.draw_string(f, Vector2(x + 64, y + 43 + i * 23), said[i], HORIZONTAL_ALIGNMENT_LEFT, -1, 19, Color(Color.WHITE, a))
	# The name of the shot.
	if _shot_t >= 0.0 and _shot_t < 2.0 and _shot != "":
		var k := 1.0 - pow(1.0 - clampf(_shot_t / 0.25, 0.0, 1.0), 3.0)
		var a := k * clampf((2.0 - _shot_t) / 0.3, 0.0, 1.0)
		var t := Words.say("shot_" + _shot)
		var y := size.y * (0.735 if game == null or not game.on_him else 0.745)
		var w := h.get_string_size(t, HORIZONTAL_ALIGNMENT_LEFT, -1, 24).x
		if _shot_new > 0:
			var l := Words.say("new_shot") % _shot_new
			var lw := h.get_string_size(l, HORIZONTAL_ALIGNMENT_LEFT, -1, 17).x
			_over.draw_style_box(Ui.box(Color(Ui.GOLD, a), 20), Rect2((size.x - lw) * 0.5 - 38, y + 12, lw + 60, 32))
			Draw.paint(_over, "coin", Vector2((size.x - lw) * 0.5 - 18, y + 28), 10, Color(1, 1, 1, a))
			_over.draw_string(h, Vector2((size.x - lw) * 0.5, y + 34), l, HORIZONTAL_ALIGNMENT_LEFT, -1, 17, Color(0.22, 0.13, 0.0, a))
		_over.draw_string_outline(h, Vector2((size.x - w) * 0.5, y), t, HORIZONTAL_ALIGNMENT_LEFT, -1, 24, 7, Color(DARK, 0.7 * a))
		_over.draw_string(h, Vector2((size.x - w) * 0.5, y), t, HORIZONTAL_ALIGNMENT_LEFT, -1, 24, Color(Color.WHITE, a))
	if _again != "":
		var k := clampf(_again_t / 0.3, 0.0, 1.0)
		# Two thin bars. The name of the shot stands in the picture.
		_over.draw_rect(Rect2(0, 0, size.x, top + size.y * 0.05 * k), Color.BLACK)
		_over.draw_rect(Rect2(0, size.y * (1.0 - 0.05 * k), size.x, size.y * 0.05 * k), Color.BLACK)
		var word: String = Words.say("again_slow")
		_over.draw_circle(Vector2(30, top + 21), 6.5, Color(Ui.RED, k * (1.0 if fmod(_again_t, 1.0) < 0.6 else 0.25)), true, -1.0, true)
		_over.draw_string(h, Vector2(44, top + 28), word, HORIZONTAL_ALIGNMENT_LEFT, -1, 19, Color(Color.WHITE, k))
		var u := clampf((_again_t - 0.25) / 0.45, 0.0, 1.0)
		u = 1.0 - pow(1.0 - u, 3.0)
		var y0 := size.y * 0.95
		_over.draw_style_box(Ui.box(Color(Ui.DEEP, 0.72 * u), 16), Rect2(12, y0 - 90.0, size.x - 24.0, 82.0))
		_over.draw_rect(Rect2(24, y0 - 78.0, 5, 58.0 * k), Color(Ui.GOLD, k))
		var px_ := Ui.fit(h, _again, size.x - 66.0, 34)
		var at_ := Vector2(42.0 - 40.0 * (1.0 - u), y0 - 48.0)
		_over.draw_string_outline(h, at_, _again, HORIZONTAL_ALIGNMENT_LEFT, -1, px_, 8, Color(DARK, 0.7 * u))
		_over.draw_string(h, at_, _again, HORIZONTAL_ALIGNMENT_LEFT, -1, px_, Color(Ui.GOLD, u))
		if _again_line != "":
			var pl := Ui.fit(f, _again_line, size.x - 66.0, 19)
			_over.draw_string_outline(f, at_ + Vector2(0, 29), _again_line, HORIZONTAL_ALIGNMENT_LEFT, -1, pl, 6, Color(DARK, 0.8 * u))
			_over.draw_string(f, at_ + Vector2(0, 29), _again_line, HORIZONTAL_ALIGNMENT_LEFT, -1, pl, Color(Color.WHITE, u))
		var tap: String = Words.say("tap_on" if game.look.is_empty() else "look_hint")
		_over.draw_string(f, Vector2((size.x - f.get_string_size(tap, HORIZONTAL_ALIGNMENT_LEFT, -1, 18).x) * 0.5, y0 + size.y * 0.025 + 6.0), tap, HORIZONTAL_ALIGNMENT_LEFT, -1, 18, Color(Color.WHITE, 0.92 * u))
	if game != null:
		_draw_feet()
		_draw_edges()
	# Where the batter has moved to.
	if game != null and absf(game._move_to) > 0.01 and game.state in [OverPlay.State.WAIT, OverPlay.State.RUN_UP]:
		var c := Vector2(size.x * 0.5, size.y - 54)
		_over.draw_line(c - Vector2(60, 0), c + Vector2(60, 0), Color(Color.WHITE, 0.45), 3.0, true)
		_over.draw_circle(c, 3.0, Color(Color.WHITE, 0.6), true, -1.0, true)
		_over.draw_circle(c + Vector2(60.0 * game._move_to * game.view.hand, 0), 9.0, Ui.GOLD, true, -1.0, true)


## Two small arrows at his feet: he can step to the side. They show while the thumb rests, until one has done it a few times.
func _draw_feet() -> void:
	var g := game
	var on: bool = g.thumb.down and absf(g._move_to) < 0.01 and g.state in [OverPlay.State.WAIT, OverPlay.State.RUN_UP] and g.balls_ever >= 6 and g.balls_ever < 80 and not g.opening and g.thumb.mode != Thumb.Mode.EASY
	_feet_a = move_toward(_feet_a, 1.0 if on else 0.0, get_process_delta_time() * 5.0)
	if _feet_a <= 0.01:
		return
	var foot := g.view.batter.global_position + Vector3(0, 0.02, 0.25)
	if g.cam.is_position_behind(foot):
		return
	for side: float in [-1.0, 1.0]:
		var p := g.cam.unproject_position(foot + Vector3(side * (0.62 + 0.03 * sin(Time.get_ticks_msec() * 0.007)), 0, 0))
		_over.draw_polyline(PackedVector2Array([p + Vector2(-7 * side, -8), p + Vector2(5 * side, 0), p + Vector2(-7 * side, 8)]), Color(DARK, 0.5 * _feet_a), 8.0, true)
		_over.draw_polyline(PackedVector2Array([p + Vector2(-7 * side, -8), p + Vector2(5 * side, 0), p + Vector2(-7 * side, 8)]), Color(Color.WHITE, 0.9 * _feet_a), 4.0, true)


var _feet_a := 0.0
var _edge_a := 0.0
var _edge: GradientTexture2D


## The last ball that can still win it: the edges get dark, and one hears the heart.
func _draw_edges() -> void:
	_edge_a = move_toward(_edge_a, 1.0 if game._last_ball() else 0.0, get_process_delta_time() * 1.6)
	if _edge_a <= 0.01:
		return
	if _edge == null:
		var c := Gradient.new()
		c.set_color(0, Color(0.02, 0.02, 0.05, 0.0))
		c.set_color(1, Color(0.02, 0.02, 0.05, 0.72))
		c.set_offset(0, 0.42)
		_edge = GradientTexture2D.new()
		_edge.gradient = c
		_edge.fill = GradientTexture2D.FILL_RADIAL
		_edge.fill_from = Vector2(0.5, 0.52)
		_edge.fill_to = Vector2(1.12, 1.0)
		_edge.width = 96
		_edge.height = 192
	_over.draw_texture_rect(_edge, Rect2(Vector2(), size), false, Color(1, 1, 1, _edge_a))


func say(text: String) -> void:
	_say = text
	_say_t = 0.0


## d: {title, line, button}
func summary(d: Dictionary) -> void:
	_summary = d
	_air.visible = false
	if d.get("review", false) and game != null and not game.results.is_empty():
		review.begin(game.results, game.practice_balls.size() == game.results.size())
	else:
		_summary.erase("review")
	_summary_t = 0.0
	_big = {}


# Keep touches on the map or a ball from starting a new over.
func review_tap(p: Vector2) -> bool:
	if not _summary.get("review", false):
		return false
	var local := p - Vector2(0, size.y - review.height())
	if review.choose(local, size.x):
		game.sounds.play("tap", -9.0)
		return true
	if review.replay_button(size.x).has_point(local):
		game.watch_delivery(review.selected)
		return true
	if review.can_repeat and review.retry_button(size.x).has_point(local):
		game.repeat_delivery(review.selected)
		return true
	var by := review.height() - 80.0
	return not Rect2(16, by - 4, size.x - 32, 74).has_point(local)


## A tap on the smaller button: away from here.
func wants_back(p: Vector2) -> bool:
	return _summary.has("back") and Rect2(20, size.y - _summary_tall() + _button_y(), _back_wide(), 66).grow(4).has_point(p)


func _back_wide() -> float:
	return minf(126.0, size.x * 0.32)


func _tip_tall() -> float:
	var t: String = _summary.get("tip", "")
	return 0.0 if t == "" else Ui.font().get_multiline_string_size(t, HORIZONTAL_ALIGNMENT_LEFT, size.x - 48, 17).y + 6.0


func _button_y() -> float:
	return review.height() - 80.0 if _summary.get("review", false) else 110.0 + _tip_tall()


func _summary_tall() -> float:
	return review.height() if _summary.get("review", false) else 226.0 + _tip_tall()


func leave_summary() -> void:
	_summary = {}
	if game != null and is_instance_valid(_air):
		show_easy(game.thumb.mode == Thumb.Mode.EASY)


func _process(real_dt: float) -> void:
	var dt := Clock.delta(real_dt)
	if _write < 1.0:
		_write = minf(1.0, _write + dt / 0.28)
		_board.queue_redraw()
	if not _word.is_empty():
		_word.age += dt
		if _word.age > 0.22 + WORD:
			_word = {}
	if not _big.is_empty():
		_big.age += dt
	_hint_a = move_toward(_hint_a, 1.0 if _hint_on() else 0.0, dt * 4.0)
	_hint_t += dt
	_say_t += dt
	_summary_t += dt
	if _summary.get("review", false):
		review.age += dt
	_beat_t += dt * (1.0 if game == null or game.state != OverPlay.State.FLIGHT else 6.0)         # nobody talks over a ball that is in the air
	_shot_t += dt
	_again_t += dt
	_fire += dt
	_gain_t += dt
	if game != null:
		_map_k = move_toward(_map_k, 1.0 if game.state == OverPlay.State.AFTER and not game.on_him and not game.opening else 0.0, dt * 3.2)
		_warm = move_toward(_warm, game.heat, dt * 1.6)
	if not _fly.is_empty():
		_fly.age += dt
		if _fly.age >= 0.32:
			# They are counted one by one: six, seven, eight, nine.
			_landed += 1
			_write = 0.0
			_shown_total = str(game.total() + _landed)
			game.sounds.play("tap", -9.0, 1.22 + 0.06 * _landed)
			_board.queue_redraw()
			if _landed >= int(_fly.n):
				_fly = {}
			else:
				_fly.age = 0.24
				_fly.seen = true
	var films := game != null and game.state == OverPlay.State.REPLAY and not game.paused
	if films != _eye.visible:
		_eye.visible = films
		_eye.text = Words.say("look_around")
	_send.visible = films and not game.look.is_empty() and Phone.bridge() != null
	_over.queue_redraw()
	if game != null and game.state == OverPlay.State.AFTER:
		_board.queue_redraw()
	if game != null:
		# A ball high in the air is more important than the board in front of it.
		var b := game.view.ball
		var under := false
		if game.state == OverPlay.State.AFTER and b.visible and not game.cam.is_position_behind(b.position):
			var p := game.cam.unproject_position(b.position)
			under = Rect2(0, 0, size.x, top + WALL + 16).has_point(p)
		_board.modulate.a = move_toward(_board.modulate.a, 0.30 if under else 1.0, dt * 6.0)


# One delivery. Score and controls stay outside the path of the ball.
const OPEN_INK := Color("#071A24")
const OPEN_GOLD := Color("#FFCD45")
const OPEN_MINT := Color("#91F9D3")


func _opening_score() -> void:
	if not _summary.is_empty():
		return
	var won := game.total() + _landed >= 4
	var goal := Words.say("won").to_upper() if won else Words.say("opener_goal")
	var accent := OPEN_MINT if won else OPEN_GOLD
	var font := Ui.font(true)
	var px := Ui.fit(font, goal, 102, 29)
	_board.draw_colored_polygon(PackedVector2Array([Vector2(0, 14), Vector2(140, 14), Vector2(125, 72), Vector2(0, 72)]), Color(OPEN_INK, 0.96))
	for i in 2:
		var x := 140 + i * 7
		_board.draw_line(Vector2(x, 15), Vector2(x - 15, 71), Color(accent, 1.0 - i * 0.46), 4.0, true)
	_board.draw_circle(Vector2(21, 29), 3.0, accent, true, -1.0, true)
	_board.draw_string(Ui.font(), Vector2(31, 33), Words.say("opener_ball"), HORIZONTAL_ALIGNMENT_LEFT, -1, 13, Color("#C1D6DA"))
	_board.draw_string(font, Vector2(17, 63), goal, HORIZONTAL_ALIGNMENT_LEFT, -1, px, accent)


func _opening_ready(left: float) -> bool:
	return game.waits or absf(left) < 0.040 * game.help_window()


func _opening_target(g: OverPlay, left: float, show: float) -> void:
	if not g.view.ball.visible or g.cam.is_position_behind(g.view.ball.position) or g._swing:
		return
	var p := g.cam.unproject_position(g.view.ball.position)
	var now := _opening_ready(left)
	var r := 19.0 + 15.0 * smoothstep(0.0, 0.8, left)
	var span := 1.36 if now else 0.68
	var col := Color(OPEN_GOLD if now else Color.WHITE, show)
	for i in 4:
		var a := i * PI * 0.5 - span * 0.5
		_over.draw_arc(p, r, a, a + span, 16, Color(OPEN_INK, 0.76 * show), 5.0, true)
		_over.draw_arc(p, r, a, a + span, 16, col, 3.0 if now else 2.0, true)


func _opening_swipe(origin: Vector2, colour: Color) -> void:
	var sides := BallRule.natural_sides(game._ball, game._move_to)
	var way := Vector2.UP.rotated(deg_to_rad(float(sides[0]) * game.view.hand))
	var side := way.orthogonal()
	var start := origin - way * 14.0
	var end := origin + way * 18.0
	_over.draw_circle(start, 6, colour, false, 2.5, true)
	_over.draw_line(start + way * 6, end, colour, 3, true)
	_over.draw_polyline(PackedVector2Array([end - way * 10 + side * 9, end, end - way * 10 - side * 9]), colour, 3.5, true)
	if not game.calm:
		var k := fmod(game._waited * 1.65, 1.0)
		_over.draw_circle(start.lerp(end, smoothstep(0.0, 0.86, k)), 5.0, Color(colour, sin(k * PI)), true, -1.0, true)


func _opening_prompt(text: String, alpha: float, ready: bool) -> void:
	if game.opening_insert():
		return
	var flight := game.state == OverPlay.State.FLIGHT
	var progress := 0.0
	if game.aid and flight and not game._ball.is_empty():
		var ideal: float = game._ball.flight - (BallRule.LEAD_MS - game.fit.used()) / 1000.0
		var t := game._t(game._seen_ms)
		ready = _opening_ready(ideal - t)
		progress = clampf(t / maxf(ideal, 0.01), 0.0, 1.0)
		if ready:
			text = _action_hint()
	if game.thumb.mode == Thumb.Mode.FLICK and game.aid:
		text = Words.say("opener_flick" if ready else ("opener_gold" if flight else "opener_watch"))
	var at := Vector2(size.x * 0.5, _air.position.y - 49.0 if _air.visible else size.y - 62.0)
	var y := size.y
	var shade := Color(OPEN_INK, 0.94 * alpha)
	var clear := Color(OPEN_INK, 0.0)
	_over.draw_polygon(PackedVector2Array([Vector2(0, at.y - 92), Vector2(size.x, at.y - 92), Vector2(size.x, y), Vector2(0, y)]),
		PackedColorArray([clear, clear, shade, shade]))
	var gesture := ready and game.thumb.mode == Thumb.Mode.FLICK
	var font := Ui.font(true)
	var px := Ui.fit(font, text, size.x - 98, 34 if ready else 28)
	var w := font.get_string_size(text, HORIZONTAL_ALIGNMENT_LEFT, -1, px).x
	var fg := Color(OPEN_GOLD if ready else Color.WHITE, alpha)
	var start := at + Vector2(-w * 0.5 + (18 if gesture else 0), 9)
	if gesture:
		_opening_swipe(Vector2(start.x - 28, at.y - 2), fg)
	_over.draw_string(font, start, text, HORIZONTAL_ALIGNMENT_LEFT, -1, px, fg)
	# The lines meet at the moment the ring closes. Keep all gesture
	# instructions away from the ball, bat, and stumps.
	if game.aid:
		var mid := at + Vector2(0, 26)
		for side in [-1, 1]:
			var delta := Vector2(side * 81, 0)
			_over.draw_line(mid, mid + delta, Color(Color.WHITE, alpha * 0.28), 2, true)
			_over.draw_line(mid + delta, mid + delta * (0.0 if ready else 1.0 - progress), Color(OPEN_GOLD, alpha), 3, true)
		_over.draw_circle(mid, 4, Color(OPEN_GOLD, alpha), true, -1.0, true)


## What is different in this match, in two or three words. In the final it is his own score that everybody counts.
func _rule() -> String:
	var p: Dictionary = game.plan
	if p.has("had"):
		return Words.say("own_runs") % (int(p.had) + game.total())
	if p.get("rule", "") != "":
		return Words.say("rule_" + p.rule)
	if p.get("call", "") == "you":
		return Words.say("rule_call")
	if p.get("feet", "") != "" and game.thumb.mode != Thumb.Mode.EASY:
		return Words.say("rule_feet_" + p.feet)
	return Words.say("rule_wind") if p.has("wind") else ""


func _draw_board() -> void:
	if game == null:
		return
	if game.opening:
		_opening_score()
		return
	var w := size.x
	var f := Ui.font()
	var h := Ui.font(true)
	var match_: bool = not game.plan.is_empty() and not game.opening
	Ui.slate(_board, Rect2(10, 6, w - 78, WALL - 14))
	# The runs, large. They jump a little when they change.
	var pop := 1.0 + 0.22 * sin(_write * PI) * float(_write < 1.0)
	var px := int(50.0 * pop)
	_board.draw_string(h, Vector2(24, 60 + (px - 50) * 0.3), _shown_total, HORIZONTAL_ALIGNMENT_LEFT, -1, px, CHALK)
	var x0 := 24.0 + maxf(h.get_string_size(_shown_total, HORIZONTAL_ALIGNMENT_LEFT, -1, 50).x, 30.0) + 14.0
	var head: String = Words.say("over") % game.over_no
	var line: String = Words.say("best") % game.best if game.best > 0 else ""
	if game.plan.is_empty() and game.results.size() > 0 and game.drill.is_empty():
		var fine := 0
		for r: Dictionary in game.results:
			fine += int(int(r.contact) <= BallRule.Contact.GOOD)
		line = Words.say("good_ones") % [fine, game.results.size()]
	if game.opening:
		head = Words.say("last_ball")
		line = ""
	elif not game.drill.is_empty():
		head = Words.say("drill_" + game.drill.kind)
		line = Words.say("drill_points") % int(game.drill.points)
		if game.drill.kind == "shot":
			head = Words.say("shot_" + game.drill.shot)
			line = Words.say("drill_of") % [mini(game.results.size() + 1, 3), 3]
		if game.drill.kind == "repeat":
			line = Words.say("drill_of") % [mini(game.results.size() + 1, 3), 3]
		if game.drill.kind == "lesson":
			line = Words.say("lesson_of") % [mini(int(game.drill.step) + 1, 4), 4]
	elif match_:
		var need := maxi(0, int(game.plan.need) - game.total() - _landed)
		head = Words.say("won")
		line = ""
		if need > 0:
			# Two equal numbers. Whatever is harder to get is red.
			var left := maxi(0, game.needed() - done_balls() - int(_landed > 0))             # runs and balls change together
			head = Words.say("need_runs_one" if need == 1 else "need_runs") % need
			var lt: String = Words.say("balls_left_one") if left == 1 else Words.say("balls_left") % left
			var hard := float(need) / maxf(1.0, left)
			var px_ := Ui.fit(h, head + "  " + lt, w - 92 - x0, 23)
			_board.draw_string(h, Vector2(x0, 36), head, HORIZONTAL_ALIGNMENT_LEFT, -1, px_, Color("#FF9C8E") if hard > 1.6 else Ui.GOLD)
			_board.draw_string(h, Vector2(x0 + h.get_string_size(head + "  ", HORIZONTAL_ALIGNMENT_LEFT, -1, px_).x, 36), lt, HORIZONTAL_ALIGNMENT_LEFT, -1, px_, Color("#FF9C8E") if left <= 3 and hard > 1.0 else CHALK)
			head = ""
	_board.draw_string(h, Vector2(x0, 36), head, HORIZONTAL_ALIGNMENT_LEFT, -1, Ui.fit(h, head, w - 88 - x0, 22), Ui.GOLD)
	if match_:
		# Sticks that still stand: how often you may still be out.
		for i in int(game.plan.outs):
			var up: bool = i < int(game.plan.outs) - game.outs()
			var at := Vector2(x0 + 12 + i * 30, 54)
			Draw.paint(_board, "stumps" if up else "stumps_off", at, 13, CHALK if up else Color("#FF7A68"))
	if match_ and _rule() != "":
		var rt: String = _rule()
		var rx := x0 + 10 + int(game.plan.outs) * 30
		_board.draw_string(f, Vector2(rx, 60), rt, HORIZONTAL_ALIGNMENT_LEFT, -1, Ui.fit(f, rt, w - 84 - rx, 16), Color("#FF7A68") if game.plan.get("rule", "") == "roof" and game.state == OverPlay.State.AFTER and game.view.ball.position.y > 4.0 else Ui.SOFT)
	elif line != "":
		_board.draw_string(f, Vector2(x0, 60), line, HORIZONTAL_ALIGNMENT_LEFT, -1, 16, Ui.SOFT)
	# One mark for each ball, six to an over. The over that is played now is large, the others are small.
	var n: int = game.needed()
	var done_ := game.results.size()
	var at_ := mini(done_, n - 1) / 6
	var groups := ceili(n / 6.0)
	var small_ := n - mini(6, n - at_ * 6)
	var room := w - 102.0 - 7.0 * (groups - 1)
	var big := minf(26.0, (room - small_ * 5.6) / 6.0)
	var x_ := 24.0
	if not game.drill.is_empty() and game.drill.get("kind", "") != "lesson":
		# A small game: five in a row, all of the same size. Nobody is out here, a missed ball is only grey.
		for i in n:
			var p := Vector2(34.0 + (i % 5) * 24.0, 80.0 + (i / 5) * 21.0 - (7.0 if n > 5 else 0.0))
			if i >= done_:
				_board.draw_arc(p, 8.5, 0, TAU, 24, CHALK if i == done_ else Color(CHALK, 0.45), 1.8, true)
				continue
			var r: Dictionary = game.results[i]
			var lost_: bool = r.out != BallRule.Out.NO
			_board.draw_circle(p, 9.0, Color("#6C7F86") if lost_ or r.runs == 0 else Ui.GOLD if r.runs >= 4 else Ui.TEAL, true, -1.0, true)
			var t := "·" if lost_ else str(r.runs)
			_board.draw_string(h, p + Vector2(-h.get_string_size(t, HORIZONTAL_ALIGNMENT_LEFT, -1, 14).x * 0.5, 5.0), t, HORIZONTAL_ALIGNMENT_LEFT, -1, 14, Color("#1A1204"))
	for i in n if game.drill.is_empty() else 0:
		if i > 0 and i % 6 == 0:
			x_ += 7.0
		var here := i / 6 == at_
		var wide := big if here else 5.6
		var r_ := wide * 0.46 if here else 2.4
		var p := Vector2(x_ + wide * 0.5, 80)
		x_ += wide
		if i >= done_:
			_board.draw_arc(p, r_ - 1.0, 0, TAU, 24, CHALK if i == done_ else Color(CHALK, 0.45), 1.8 if here else 1.2, true)
			continue
		var r: Dictionary = game.results[i]
		var out: bool = r.out != BallRule.Out.NO
		var c := Ui.RED if out else (Ui.GOLD if r.runs >= 4 else (Ui.TEAL if r.runs > 0 else Color("#6C7F86")))
		_board.draw_circle(p, r_, c, true, -1.0, true)
		if here:
			var t := "W" if out else str(r.runs)
			var tw := h.get_string_size(t, HORIZONTAL_ALIGNMENT_LEFT, -1, 16).x
			_board.draw_string(h, p + Vector2(-tw * 0.5, 5.8), t, HORIZONTAL_ALIGNMENT_LEFT, -1, 16, Color("#1A1204") if not out else Color.WHITE)
	if match_:
		var full := w - 78.0 - 28.0
		_board.draw_style_box(Ui.box(Color(0, 0, 0, 0.35), 3, Vector4()), Rect2(24, 94, full, 5))
		var part := clampf(float(game.total() + _landed) / float(game.plan.need), 0.0, 1.0)
		if part > 0.01:
			_board.draw_style_box(Ui.box(Ui.GOLD if part >= 1.0 else Ui.TEAL, 3, Vector4()), Rect2(24, 94, maxf(6.0, full * part), 5))
	# The ring with the fielders: bat in the middle, up is the bowler. While the ball runs it is twice as large, and shows the two who run.
	var live: bool = game.state == OverPlay.State.AFTER
	var k_ := _map_k * _map_k * (3.0 - 2.0 * _map_k)
	var big_ := lerpf(32.0, 55.0, k_)
	var o := Vector2(w - 8.0 - big_, 52.0 + big_)
	if game.state in [OverPlay.State.FLIGHT, OverPlay.State.AFTER] and not game._ball.is_empty() and not game.opening and _big.is_empty():
		var kmh: String = Words.say("kmh") % game.speed_kmh()
		var kp := 16
		var kw := f.get_string_size(kmh, HORIZONTAL_ALIGNMENT_LEFT, -1, kp).x
		var ka := Vector2(minf(o.x, w - 8.0 - kw * 0.5) - kw * 0.5, o.y + big_ + 19.0)
		_board.draw_string_outline(f, ka, kmh, HORIZONTAL_ALIGNMENT_LEFT, -1, kp, 6, Color(DARK, 0.85))
		_board.draw_string(f, ka, kmh, HORIZONTAL_ALIGNMENT_LEFT, -1, kp, Color.WHITE)
	var on_map := func(v: Vector3) -> Vector2: return o + (Vector2(v.x, v.z) / float(game._ground.get("rope", 32.0)) * (big_ - 5.0)).limit_length(big_ - 3.0)
	_board.draw_circle(o, big_, Color("#22343A", 0.92), true, -1.0, true)
	_board.draw_arc(o, big_ - 3.0, 0, TAU, 44, Color(CHALK, 0.6), 1.6, true)
	_board.draw_line(on_map.call(Vector3(0, 0, -OverPlay.PITCH)), on_map.call(Vector3(0, 0, 1.0)), Color("#D8B27A"), 3.4 + 2.0 * k_, true)
	if live and game.view.ball.visible and not game._path.is_empty():
		# Only the ground already covered. No preview of where the ball will go.
		var elapsed := game._t(game._seen_ms) - game._contact
		var last := mini(int(elapsed / float(game._result.step)), game._path.size() - 1)
		var path := PackedVector2Array()
		for i in range(0, last, 5):
			path.append(on_map.call(game._path[i]))
		if last > 0:
			path.append(on_map.call(game._path[last]))
			_board.draw_polyline(path, Color("#9AEED8"), 1.8, true)
		if game._parry_time >= 0 and elapsed >= game._parry_time:
			_board.draw_arc(on_map.call(game._parry_point), 6.5, 0, TAU, 18, Ui.GOLD, 2.0, true)
		var receiver := game._who(game._result.fielder)
		if receiver == game.view.keeper or receiver == game.view.bowler:
			_board.draw_circle(on_map.call(receiver.position), 4.0, Ui.RED, true, -1.0, true)
	for i in game._fielder_at.size():
		var a: Vector3 = game.view.fielders[i].position if live else game._fielder_at[i]
		_board.draw_circle(on_map.call(a), 3.4 + 1.4 * k_, Ui.RED, true, -1.0, true)
	if live:
		for r: Rig in [game.view.batter, game.view.partner]:
			if r != null and r.visible and not game.on_him:
				_board.draw_circle(on_map.call(r.position) + Vector2(3.0 if r == game.view.batter else -3.0, 0), 3.8, Ui.GOLD, true, -1.0, true)
	else:
		_board.draw_line(o + Vector2(0, -7), o + Vector2(0, 1), Ui.GOLD, 3.2, true)
	# Which way the wind blows, and how hard.
	var wind: float = float(game._ground.get("wind", 0.0)) * game.view.hand
	if absf(wind) > 0.1:
		var wx := signf(wind) * (9.0 + 5.0 * absf(wind))
		var wy := o + Vector2(0, big_ * 0.5 + sin(Time.get_ticks_msec() * 0.004))
		_board.draw_line(wy - Vector2(wx, 0), wy + Vector2(wx * 0.7, 0), Color("#9FD8FF"), 2.4, true)
		_board.draw_colored_polygon(PackedVector2Array([wy + Vector2(wx * 1.15, 0), wy + Vector2(wx * 0.6, -5), wy + Vector2(wx * 0.6, 5)]), Color("#9FD8FF"))
	for t: float in game._tins:
		var u := deg_to_rad(t * game.view.hand)
		_board.draw_rect(Rect2(o + Vector2(sin(u), -cos(u)) * big_ * 0.4 - Vector2(3, 3.5), Vector2(6, 7)), Ui.GOLD)
	if live and game.view.ball.visible:
		_board.draw_circle(on_map.call(game.view.ball.position), 6.4, DARK, true, -1.0, true)
		_board.draw_circle(on_map.call(game.view.ball.position), 5.0, Color.WHITE, true, -1.0, true)


var _map_k := 0.0


func _draw_gear() -> void:
	var o := Vector2(26, 26)
	if game != null and game.opening:
		_gear.draw_circle(o, 20, Color(OPEN_INK, 0.93), true, -1.0, true)
		Draw.paint(_gear, "gear", o, 11.0, CHALK)
		return
	_gear.draw_circle(o, 21, Color("#22343A", 0.92), true, -1.0, true)
	Draw.paint(_gear, "gear", o, 13.0, CHALK)


func _text(text: String, centre: Vector2, px: int, colour: Color, edge := 0.66) -> void:
	var f := Ui.font(true)
	var w := f.get_string_size(text, HORIZONTAL_ALIGNMENT_LEFT, -1, px).x
	if w > size.x - 28.0:
		px = int(px * (size.x - 28.0) / w)
		w = f.get_string_size(text, HORIZONTAL_ALIGNMENT_LEFT, -1, px).x
	var at := centre + Vector2(-w * 0.5, f.get_ascent(px) * 0.36)
	_over.draw_string_outline(f, at, text, HORIZONTAL_ALIGNMENT_LEFT, -1, px, int(maxf(4.0, px * 0.20)), Color(DARK, edge * colour.a))
	_over.draw_string(f, at, text, HORIZONTAL_ALIGNMENT_LEFT, -1, px, colour)


## Words on a dark plate: they can be read on every wall.
func _plate(text: String, centre: Vector2, px: int, colour: Color) -> void:
	var w := Ui.font(true).get_string_size(text, HORIZONTAL_ALIGNMENT_LEFT, -1, px).x + px * 1.3
	_over.draw_style_box(Ui.box(Color(Ui.DEEP, 0.80 * colour.a), int(px * 0.75)), Rect2(centre.x - w * 0.5, centre.y - px * 0.82, w, px * 1.62))
	_text(text, centre, px, colour)


func _draw_over() -> void:
	if game != null:
		_draw_help()
		_draw_street()
	_draw_story()
	var c := Looks.CHALK
	if not _word.is_empty():
		if _word.burst > 0.0 and _word.age < 0.08 and _word.age >= 0.0:
			_draw_burst(_word.seen, _word.age / 0.08, _word.burst * 0.62)
		# First one sees the hit. A quarter of a second later the word stands beside him.
		var late: float = _word.age - 0.22
		var a: float = clampf(late / 0.08, 0.0, 1.0) * clampf((WORD - late) / 0.3, 0.0, 1.0)
		var at: Vector2 = _word.at + Vector2(-112.0 if _word.at.x > size.x * 0.5 else 112.0, -64.0 - 10.0 * (1.0 - exp(-maxf(late, 0.0) * 6.0)))
		if a > 0.0:
			var font := Ui.font(true)
			var px := Ui.fit(font, _word.text, size.x - 28.0, 24)
			var width := font.get_string_size(_word.text, HORIZONTAL_ALIGNMENT_LEFT, -1, px).x
			var margin := minf(size.x * 0.5, maxf(84.0, width * 0.5 + 14.0))
			at = Vector2(clampf(at.x, margin, size.x - margin), maxf(at.y, top + WALL + 40))
			if game != null and game.opening:
				at = Vector2(size.x * 0.5, size.y - 73.0)
				var base := Color(OPEN_INK, a * 0.87)
				var clear := Color(OPEN_INK, 0.0)
				_over.draw_polygon(PackedVector2Array([Vector2(0, size.y - 152), Vector2(size.x, size.y - 152), size, Vector2(0, size.y)]),
					PackedColorArray([clear, clear, base, base]))
				px = Ui.fit(font, _word.text, size.x - 36, 31)
			_text(_word.text, at, px, Color(_word.colour, a), 0.92)
			if _word.bar:
				_timing_bar(at + Vector2(0, 20), _word.t, a, _word.get("ms", 0))
	if not _big.is_empty():
		var k: float = _big.age
		var pop := 1.0 + (0.35 * exp(-k * 13.0) * cos(k * 20.0) if not game.calm else 0.0)
		var at := Vector2(size.x * 0.5, _free_place() if game.on_him else top + WALL + 62)
		if _big.strong and k < 0.5:
			_draw_rays(at, k / 0.5)
		if not _big.strong and _big.get("bad", false):
			# A dark band behind it: it is read on every wall.
			var wide := Ui.font(true).get_string_size(_big.text, HORIZONTAL_ALIGNMENT_LEFT, -1, 38).x + 56.0
			_over.draw_style_box(Ui.box(Color(Ui.DEEP, 0.78 * clampf(k / 0.08, 0.0, 1.0)), 26), Rect2(at.x - wide * 0.5, at.y - 27.0, wide, 54.0))
			_text(_big.text, at, int(38.0 * pop), Color(_big.colour, clampf(k / 0.05, 0.0, 1.0)))
		else:
			_text(_big.text, at, int((66.0 if _big.strong else (50.0 if _big.loud else 38.0)) * pop), Color(_big.colour, clampf(k / 0.05, 0.0, 1.0)))
	if not _fly.is_empty() and _fly.age > 0.0 and not _fly.has("seen"):
		var u: float = _fly.age / 0.32
		var e := u * u * (3.0 - 2.0 * u)
		var goal := Vector2(48, top + 48)
		var p: Vector2 = _fly.from.lerp(goal, e) + Vector2(0, -36.0 * sin(u * PI))
		_text("+%d" % _fly.n, p, int(lerpf(44.0, 30.0, e)), Ui.GOLD if _fly.n >= 4 else Color("#7DF0DC"))
	if game != null and game.waits and not game.paused and _can_coach():
		_draw_hint(_action_hint(), 1.0, true)
	elif _hint_a > 0.01 and _can_coach():
		_draw_hint(_hint, _hint_a, false)
		if game == null or (not game.opening and (not game.aid or game.state not in [OverPlay.State.FLIGHT, OverPlay.State.AFTER])):
			_draw_thumb(thumb_place(), _hint_a)
	if _say != "" and _say_t < 2.2:
		_bubble(_say, clampf(_say_t / 0.12, 0.0, 1.0) * clampf((2.2 - _say_t) / 0.25, 0.0, 1.0))
	if _gain_t < 1.3:
		var u := clampf(_gain_t / 1.3, 0.0, 1.0)
		_text(Words.say("drill_points") % _gain if game.drill.get("kind", "") != "placing" else "+%d" % _gain, Vector2(size.x * 0.5, size.y * 0.36 - 40.0 * u), 44, Color(Ui.GOLD if _gain > 0 else CHALK, clampf((1.0 - u) * 4.0, 0.0, 1.0)))
	if not _summary.is_empty():
		_draw_summary()


## Keep the player's eyes on the same instruction when the first ball stops.
func _action_hint() -> String:
	match game.thumb.mode:
		Thumb.Mode.EASY: return Words.say("tap_now")
		Thumb.Mode.HOLD:
			return Words.say("release_now" if game.thumb.down and game.thumb.size >= 12.0 else "aim_now")
	return Words.say("flick_now")


func _draw_hint(text: String, alpha: float, ready: bool) -> void:
	if game != null and game.opening:
		_opening_prompt(text, alpha, ready)
		return
	var font := Ui.font()
	var px := Ui.fit(font, text, size.x - 64.0, 20)
	var width := font.get_string_size(text, HORIZONTAL_ALIGNMENT_LEFT, -1, px).x
	var y := _air.position.y - 54.0 if _air.visible else size.y - 97.0
	var x := (size.x - width) * 0.5
	var bg := GOLD if ready else Color(Ui.DEEP, 0.80 * alpha)
	var ink := Ui.DEEP if ready else Color(Color.WHITE, alpha)
	_over.draw_style_box(Ui.box(bg, 14), Rect2(x - 18.0, y, width + 36.0, 42.0))
	_over.draw_string(font, Vector2(x, y + 28.0), text, HORIZONTAL_ALIGNMENT_LEFT, -1, px, ink)


## Where this ball likes to go, drawn on the ground, and a ring that closes on the ball. When it is gold: now!
func _draw_help() -> void:
	var g := game
	if g.state not in [OverPlay.State.FLIGHT, OverPlay.State.AFTER] or g._ball.is_empty() or g.paused:
		return
	var t := g._t(g._seen_ms)
	var at := thumb_place()
	if not g.opening:
		_draw_flick(at, t)
	if not g.aid:
		return
	var ideal: float = (g._ball["flight"] * 1000.0 - BallRule.LEAD_MS + g.fit.used()) / 1000.0
	var left := ideal - t
	var show := clampf((t - 0.05) / 0.16, 0.0, 1.0)
	if g._swing:
		show *= clampf(1.0 - (t - g._swing_ms / 1000.0) / 0.16, 0.0, 1.0)
	else:
		show *= clampf(1.0 + (left + 0.16) / 0.10, 0.0, 1.0)
	show *= clampf((float(g._ball["flight"]) - 0.06 - t) / 0.05, 0.0, 1.0)            # the bat is in front of it now
	if g.waits:
		show = 1.0
	if show <= 0.0:
		return
	if g.opening:
		_opening_target(g, left, show)
		return
	_over.draw_arc(at, 17.0, 0, TAU, 36, Color(DARK, 0.4 * show), 5.0, true)
	_over.draw_arc(at, 17.0, 0, TAU, 36, Color(Color.WHITE, 0.85 * show), 2.6, true)
	if g.thumb.mode != Thumb.Mode.EASY:
		_draw_field(at, show * 0.70)
		# The arrow helps at first. From part 4 on it fades when the ball bounces, from part 7 on he reads the ball himself.
		var arrow := g.arrow_left(t)
		if arrow > 0.0:
			for side: float in BallRule.natural_sides(g._ball, g._move_to):
				_way(at, side * g.view.hand, Color(GOLD, 0.90 * show * arrow))
	if g.thumb.mode == Thumb.Mode.HOLD and g.thumb.down and g.thumb.size > 12.0:
		_way(at, g.thumb.angle, Color(Color.WHITE, 0.75 * show), 0.6)
	if not g.view.ball.visible or g.cam.is_position_behind(g.view.ball.position):
		return
	var p := g.cam.unproject_position(g.view.ball.position)
	var w: float = g.help_window()
	var now := absf(left) < 0.040 * w
	var near := absf(left) < 0.084 * w
	var r := 17.0 + 54.0 * clampf(left / 0.85, 0.0, 1.0)
	var c := GOLD if now else (Color("#7DF0DC") if near else Color.WHITE)
	_over.draw_arc(p, 17.0, 0, TAU, 40, Color(DARK, 0.35 * show), 5.0, true)
	_over.draw_arc(p, 17.0, 0, TAU, 40, Color(c, 0.85 * show), 2.4, true)
	_over.draw_arc(p, r, 0, TAU, 64, Color(DARK, 0.30 * show), 7.0, true)
	_over.draw_arc(p, r, 0, TAU, 64, Color(c, (0.95 if near else 0.62) * show), 5.0 if now else 3.4, true)
	if now:
		_now_marks(p, 30.0, Color(c, show))


## The ring lies on the ground, so it is a little flat.
const LIE := Vector2(1.0, 0.86)


## The middle of the ring for the thumb.
func thumb_place() -> Vector2:
	return Vector2(size.x * 0.5, size.y - (196.0 if _air.visible else 165.0))


## How many units of this page one dp of the thumb is. The ring is as large as the flick must be for a hit in the air.
func _dp() -> float:
	return game.thumb.dp * size.x / maxf(1.0, DisplayServer.window_get_size().x)


## Round the thumb: a red dot where a fielder stands, seen from the bat. Between the dots are the gaps.
## A flick inside the ring stays on the ground, one across it goes into the air.
func _draw_field(at: Vector2, a: float) -> void:
	var r := BallRule.BIG_FROM_DP * _dp()
	var ring := PackedVector2Array()
	for i in 49:
		var u := TAU * i / 48.0
		ring.append(at + Vector2(sin(u), -cos(u)) * r * LIE)
	_over.draw_polyline(ring, Color(DARK, 0.30 * a), 5.0, true)
	_over.draw_polyline(ring, Color(Color.WHITE, 0.50 * a), 2.0, true)
	for t: float in game._tins:
		# The tins of the small game: this way.
		var u := deg_to_rad(t * game.view.hand)
		Draw.paint(_over, "tin", at + Vector2(sin(u), -cos(u)) * r * 0.86 * LIE, 13.0, Color(Ui.GOLD, a))
	for f: Array in game.field if game._tins.is_empty() else []:
		var u := deg_to_rad(float(f[0]) * game.view.hand)
		var p := at + Vector2(sin(u), -cos(u)) * r * LIE
		_over.draw_circle(p, 9.0, Color(DARK, 0.55 * a), true, -1.0, true)
		_over.draw_circle(p, 6.5, Color(Ui.RED, a), true, -1.0, true)


## What the thumb has done, and what the ball made of it: the flick as a stroke of chalk, the ball as a white dot that runs to the ring.
func _draw_flick(at: Vector2, t: float) -> void:
	var g := game
	if not g._swing or g.thumb.mode == Thumb.Mode.EASY or _run.visible:
		return
	var known: bool = g._decided and not g._result.is_empty()
	if known and g._result.get("contact", 0) == BallRule.Contact.LEFT:
		return
	var s := t - g._swing_ms / 1000.0
	var a := clampf(s / 0.05, 0.0, 1.0) * clampf((0.62 - s) / 0.25, 0.0, 1.0)
	if a <= 0.0:
		return
	if g.aid:
		_draw_field(at, a * 0.75)
	var flick := g.thumb.stroke()
	var long: float = g._result.get("size", 0.0) if known else flick.size
	var stroke: int = g._result.stroke if known else flick.stroke
	if stroke <= BallRule.Stroke.BLOCK:
		return
	var way: float = float(g._result.touch.angle) * g.view.hand if known else flick.angle
	var u := deg_to_rad(way)
	var d := Vector2(sin(u), -cos(u))
	var to := at + d * minf(long, 150.0) * _dp() * LIE
	var across := Vector2(-d.y, d.x)
	var c: Color = {BallRule.Stroke.PUSH: Ui.TEAL, BallRule.Stroke.NORMAL: Ui.GOLD, BallRule.Stroke.BIG: Color("#FF9A3C")}[stroke]
	_over.draw_colored_polygon(PackedVector2Array([at, to + across * 8.0, to + d * 5.0, to - across * 8.0]), Color(DARK, 0.40 * a))
	_over.draw_colored_polygon(PackedVector2Array([at, to + across * 5.5, to + d * 3.0, to - across * 5.5]), Color(c, 0.92 * a))
	if not known or g.state != OverPlay.State.AFTER or g._result.contact == BallRule.Contact.MISSED or g._result.speed <= 0.0:
		return
	var v := deg_to_rad(float(g._result.angle) * g.view.hand)
	var e := Vector2(sin(v), -cos(v))
	var k := 1.0 - pow(1.0 - clampf((t - g._contact) / 0.35, 0.0, 1.0), 3.0)
	var ball := at + e * BallRule.BIG_FROM_DP * _dp() * k * LIE
	_over.draw_line(at, ball, Color(Color.WHITE, 0.55 * a), 2.4, true)
	_over.draw_circle(ball, 9.0, Color(DARK, 0.55 * a), true, -1.0, true)
	_over.draw_circle(ball, 7.0, Color(Color.WHITE, a), true, -1.0, true)


## An arrow in the sand, where the thumb is: flick like this.
func _way(at: Vector2, angle: float, c: Color, wide := 1.0) -> void:
	var a := deg_to_rad(angle)
	var d := Vector2(sin(a), -cos(a))
	var s := Vector2(-d.y, d.x) * wide
	var sway := 5.0 * sin(Time.get_ticks_msec() * 0.011)
	var shapes := [[d * 26.0 + s * 6.0, d * (64.0 + sway) + s * 9.0, d * (64.0 + sway) - s * 9.0, d * 26.0 - s * 6.0],
		[d * (62.0 + sway) + s * 23.0, d * (98.0 + sway), d * (62.0 + sway) - s * 23.0]]
	for one: Array in shapes:
		var p := PackedVector2Array()
		for v: Vector2 in one:
			p.append(at + v * Vector2(1.0, 0.86))
		_over.draw_colored_polygon(p, c)
		p.append(p[0])
		_over.draw_polyline(p, Color(DARK, 0.5 * c.a), 2.0, true)


## A flame and a bar: how much the street is with you.
var _glow: GradientTexture2D
var _third := 0
var _grew := 9.0                         # seconds since the bar last moved


func _draw_street() -> void:
	if count_in > 0 and _again == "" and _summary.is_empty():
		_text(str(count_in), Vector2(size.x * 0.5, size.y * 0.42), 92, Ui.GOLD, 1.0)
	if game.opening or game.on_him or not _summary.is_empty() or _again != "" or intro != "" or game.drill.get("kind", "") == "lesson":
		return
	var x := 34.0
	var y := top + WALL + 1.0
	var w := size.x - 78.0 - 34.0
	var hot := game.heat >= 1.0
	var beat := 0.5 + 0.5 * sin(Time.get_ticks_msec() * 0.012)
	_over.draw_style_box(Ui.box(Color(Ui.DEEP, 0.78), 7, Vector4()), Rect2(x - 8, y, w + 8, 13))
	var fill := (w - 6.0) * _warm
	if fill > 2.0:
		var c := Ui.GOLD.lerp(Color("#FF8A3C"), beat) if hot else Ui.GOLD.lerp(Ui.TEAL, 1.0 - _warm)
		_over.draw_style_box(Ui.box(c, 4, Vector4()), Rect2(x, y + 3, fill, 7))
	var at := Vector2(x - 11, y + 6)
	_over.draw_circle(at, 13.0 + (1.5 * beat if hot else 0.0), Color(Ui.GOLD if hot else Ui.DEEP, 1.0 if hot else 0.90), true, -1.0, true)
	Draw.paint(_over, "flame", at, 9.5, Color("#3A2300") if hot else Color.WHITE)
	for q in [1.0 / 3.0, 2.0 / 3.0]:
		_over.draw_line(Vector2(x + w * q, y + 1), Vector2(x + w * q, y + 12), Color(CHALK, 0.55), 1.6, true)
	var third := int(_warm * 3.0 + 0.001)
	if third > _third and game.state == OverPlay.State.AFTER:
		game.sounds.play("beat", -8.0 + third, 1.0 + 0.10 * third)
	_third = third
	if absf(_warm - game.heat) > 0.004:
		_grew = 0.0
	_grew += get_process_delta_time()
	if game.balls_ever < 14 and _warm > 0.02 and _fire > 3.2 and _grew < 2.0 and _big.is_empty() and _beat_t > 3.8 and game.state != OverPlay.State.FLIGHT:
		var lf := Ui.font(true)
		var lt: String = Words.say("fire_name" if game.view.place == "street" else "fire_name_2")
		var lw := lf.get_string_size(lt, HORIZONTAL_ALIGNMENT_LEFT, -1, 17).x
		_over.draw_style_box(Ui.box(Color(Ui.DEEP, 0.80), 13), Rect2(x - 10, y + 24, lw + 20, 28))
		_over.draw_string(lf, Vector2(x, y + 44), lt, HORIZONTAL_ALIGNMENT_LEFT, -1, 17, Ui.GOLD)
	if hot and not game.calm:
		# The edges of the picture glow, softly.
		if _glow == null:
			var g := Gradient.new()
			g.offsets = PackedFloat32Array([0.0, 0.70, 0.84, 1.0])
			g.colors = PackedColorArray([Color(1, 1, 1, 0), Color(1, 1, 1, 0), Color(1, 1, 1, 0.22), Color(1, 1, 1, 0.75)])
			_glow = GradientTexture2D.new()
			_glow.gradient = g
			_glow.fill = GradientTexture2D.FILL_RADIAL
			_glow.fill_from = Vector2(0.5, 0.5)
			_glow.fill_to = Vector2(1.0, 1.0)
			_glow.width = 128
			_glow.height = 256
		_over.draw_texture_rect(_glow, Rect2(Vector2(), size), false, Color(Ui.GOLD, (0.62 + 0.22 * beat) * (1.0 - shade)))
	if _fire >= 0.0 and _fire < 3.2:
		var a := clampf(_fire / 0.12, 0.0, 1.0) * clampf((3.2 - _fire) / 0.4, 0.0, 1.0)
		_text(Words.say("with_you" if game.view.place == "street" else "with_you_2"), Vector2(size.x * 0.5, size.y * 0.55), 32, Color(Ui.GOLD, a), 0.8)
		_text(Words.say("with_you_line"), Vector2(size.x * 0.5, size.y * 0.55 + 32), 20, Color(Color.WHITE, a), 0.8)


## In the picture of him alone: above his head if there is room, or else below his chest. Never on his face or his raised arm.
func _free_place() -> float:
	var r := game.view.batter
	var high := 1e9
	for p: Vector3 in [r.head_at + Vector3(0, 0.16, 0), r.hand_l.origin, r.hand_r.origin]:
		high = minf(high, game.cam.unproject_position(r.global_transform * p).y)
	var under_board := top + WALL + 50.0
	if high - 50.0 > under_board:
		return maxf(under_board, high - 90.0)
	return size.y * 0.63


func _draw_rays(at: Vector2, k: float) -> void:
	for i in 14:
		var a := TAU * i / 14.0 + 0.2
		var d := Vector2(cos(a), sin(a) * 0.62)
		var go := 1.0 - pow(1.0 - k, 3.0)
		_over.draw_line(at + d * (70.0 + 90.0 * go), at + d * (90.0 + 170.0 * go), Color(Ui.GOLD, 0.75 * (1.0 - k)), 6.0 * (1.0 - k) + 1.0, true)


## Chalk lines that jump away from the place where bat and ball met.
func _draw_burst(at: Vector2, k: float, strength: float) -> void:
	strength *= 0.7                                     # it lies round the ball, never over the bat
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
	var him: bool = game != null and game.on_him
	var at := Vector2(size.x * 0.5 - w * 0.5, size.y * (0.72 if him else 0.30))
	_over.draw_style_box(Ui.box(Color(Color.WHITE, a), 18), Rect2(at, Vector2(w, 46)))
	if not him:
		_over.draw_colored_polygon(PackedVector2Array([at + Vector2(w * 0.5 - 9, 45), at + Vector2(w * 0.5 + 9, 45), at + Vector2(w * 0.5 + 2, 58)]), Color(Color.WHITE, a))
	_over.draw_string(f, at + Vector2(17, 32), text, HORIZONTAL_ALIGNMENT_LEFT, -1, 24, Color(Ui.DEEP, a))


func _draw_summary() -> void:
	var k := clampf(_summary_t / 0.30, 0.0, 1.0)
	k = 1.0 - (1.0 - k) * (1.0 - k)
	var h := _summary_tall()
	var y := lerpf(size.y, size.y - h, k)
	_over.draw_style_box(Ui.panel(Color(Ui.PANEL, 0.97), 28), Rect2(0, y, size.x, h + 40))
	var f := Ui.font(true)
	if _summary.get("review", false):
		review.draw(_over, size.x, y, _summary, game.calm, game.tune)
	else:
		_over.draw_string(f, Vector2(24, y + 50), _summary.title, HORIZONTAL_ALIGNMENT_LEFT, -1, Ui.fit(f, _summary.title, size.x - 48, 34), Color.WHITE)
		_over.draw_string(Ui.font(), Vector2(24, y + 80), _summary.line, HORIZONTAL_ALIGNMENT_LEFT, -1, Ui.fit(Ui.font(), _summary.line, size.x - 48, 18), Ui.SOFT)
		if _tip_tall() > 0.0:
			_over.draw_multiline_string(Ui.font(), Vector2(24, y + 108), _summary.tip, HORIZONTAL_ALIGNMENT_LEFT, size.x - 48, 17, -1, Ui.GOLD)
	var by := y + _button_y()
	var from := 20.0
	if _summary.has("back"):
		var bw := _back_wide()
		_over.draw_style_box(Ui.plate(Color("#35569C"), Color("#223E7A"), Color("#6C8FD8"), Color("#12234A")), Rect2(20, by, bw, 66))
		var bt: String = _summary.back
		_over.draw_string(f, Vector2(20 + (bw - f.get_string_size(bt, HORIZONTAL_ALIGNMENT_LEFT, -1, 21).x) * 0.5, by + 40), bt, HORIZONTAL_ALIGNMENT_LEFT, -1, 21, Color.WHITE)
		from = 32.0 + bw
	_over.draw_style_box(Ui.plate(Color("#FFDE6E"), Color("#F7A81B"), Color("#FFF6CF"), Color("#B46A05")), Rect2(from, by, size.x - 20 - from, 66))
	var t: String = _summary.button
	var w := f.get_string_size(t, HORIZONTAL_ALIGNMENT_LEFT, -1, 25).x
	_over.draw_string(f, Vector2((from + size.x - 20 - w) * 0.5, by + 41), t, HORIZONTAL_ALIGNMENT_LEFT, -1, 25, Color("#3A2300"))


## Four short lines around the ring: "now" can also be seen without its colour.
func _now_marks(p: Vector2, r: float, c: Color) -> void:
	for i in 4:
		var d := Vector2.from_angle(PI * 0.25 + i * PI * 0.5)
		_over.draw_line(p + d * r, p + d * (r + 13.0), Color(DARK, 0.5 * c.a), 7.0, true)
		_over.draw_line(p + d * r, p + d * (r + 13.0), c, 3.6, true)
