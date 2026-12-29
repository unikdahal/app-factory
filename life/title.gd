class_name TitlePage
extends Control
## The first thing one sees. The same picture stands here while the phone is still opening the app, so nothing jumps.
## New people see the road of their career before the first ball. Whoever comes back is home after a moment.

signal go(new_career: bool)
signal players

var sounds: Sounds
var _picture: TextureRect
var _dark: ColorRect
var _alive: Control                       # flags of paper, flashes among the people, a ball that rolls to his feet
var _where: Label                         # which part comes next
var _who: Button                          # another player
var _road: Road
var _head: Label
var _small: Label
var _line: Label
var _button: Button
var _hint: Label
var _t := 0.0
var _new := false
var _stay := false
var _step := 0                            # 0 the title, 1 the road, 2 on the way out


func _ready() -> void:
	set_anchors_and_offsets_preset(PRESET_FULL_RECT)
	mouse_filter = MOUSE_FILTER_STOP
	visible = false
	clip_contents = true
	_picture = TextureRect.new()
	_picture.set_anchors_and_offsets_preset(PRESET_FULL_RECT)
	_picture.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	_picture.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_COVERED
	_picture.mouse_filter = MOUSE_FILTER_IGNORE
	add_child(_picture)
	_alive = Control.new()
	_alive.set_anchors_and_offsets_preset(PRESET_FULL_RECT)
	_alive.mouse_filter = MOUSE_FILTER_IGNORE
	_alive.draw.connect(_draw_alive)
	add_child(_alive)
	_dark = ColorRect.new()
	_dark.color = Color(0.01, 0.03, 0.09, 0.0)
	_dark.set_anchors_and_offsets_preset(PRESET_FULL_RECT)
	_dark.mouse_filter = MOUSE_FILTER_IGNORE
	add_child(_dark)
	_road = Road.new()
	_road.visible = false
	add_child(_road)
	_head = Ui.label(Words.say("your_goal"), 33, true, Color.WHITE)
	_small = Ui.label(Words.say("your_goal_small"), 20, true, Ui.GOLD)
	_line = Ui.label(Words.say("your_goal_line"), 16, false, Color("#D6E2FA"))
	for l: Label in [_small, _head, _line]:
		l.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		l.visible = false
		l.add_theme_constant_override("line_spacing", -6)
		add_child(l)
	_hint = Ui.label(Words.say("tap_start"), 24, true, Color("#3A2300"))
	_hint.autowrap_mode = TextServer.AUTOWRAP_OFF
	_hint.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	_hint.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	_hint.add_theme_stylebox_override("normal", Ui.box(Ui.GOLD, 23, Vector4(10, 2, 10, 2)))
	add_child(_hint)
	_where = Ui.label("", 19, true, Color.WHITE)
	_where.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	_where.autowrap_mode = TextServer.AUTOWRAP_OFF
	_where.add_theme_stylebox_override("normal", Ui.box(Color(Ui.DEEP, 0.82), 16, Vector4(16, 3, 16, 4)))
	add_child(_where)
	_who = Ui.big(Words.say("players"), 2, 16)
	_who.pressed.connect(func() -> void:
		_t = 0.5
		_stay = true
		_hint.visible = true
		players.emit())
	add_child(_who)
	_button = Ui.big(Words.say("start_career"), 0, 25)
	_button.visible = false
	_button.pressed.connect(_leave)
	add_child(_button)
	resized.connect(_layout)


## `stay`: he came back to this page with the back key. It waits for him, and the back key closes the game.
func open(new_career: bool, stay := false) -> void:
	_new = new_career
	_stay = stay
	_step = 0
	_t = 0.0
	_picture.texture = load("res://look/story/title.jpg")
	_hint.visible = new_career or stay
	var i := Career.next()
	_where.text = Words.say("episode") % (i + 1) + ": " + Career.matches()[i].name if Career.stars(Career.matches()[i].id) == 0 else Words.say("story_end" if Career.chapter() == 0 else "story_end_2")
	_where.visible = not new_career
	_who.visible = true
	visible = true
	sounds.song("final", -8.0)
	_layout()


func _layout() -> void:
	var notch := Ui.top_notch(self)
	_picture.pivot_offset = size * Vector2(0.5, 0.75)
	_small.position = Vector2(10, notch + 26)
	_small.size = Vector2(size.x - 20, 0)
	_head.position = Vector2(4, notch + 48)
	_head.size = Vector2(size.x - 8, 0)
	_line.position = Vector2(4, notch + 98)
	_line.size = Vector2(size.x - 8, 0)
	_hint.size = Vector2(minf(size.x - 60.0, 240.0 * Ui.letters()), 54)
	_hint.position = Vector2((size.x - _hint.size.x) * 0.5, size.y - 78)
	_hint.pivot_offset = _hint.size * 0.5
	_where.reset_size()
	_where.position = Vector2((size.x - _where.size.x) * 0.5, size.y - 92 - _where.size.y)
	_who.size = Vector2(0, 44)
	_who.position = Vector2(size.x - _who.get_combined_minimum_size().x - 10, size.y * 0.74)
	_button.size = Vector2(size.x - 40, 70)
	_button.position = Vector2(20, size.y - 104)
	var top := notch + 142.0
	_road.gap = clampf((size.y - 128.0 - top - 50.0) / 6.0, 58.0, 92.0)
	_road.size = Vector2(size.x, _road.gap * 6.0 + 84.0)
	_road.position = Vector2(8, size.y - 122.0 - _road.size.y)


func _process(dt: float) -> void:
	if not visible:
		return
	_t += dt
	_picture.scale = Vector2.ONE * (1.0 + 0.035 * smoothstep(0.4, 9.0, _t))      # the eye comes slowly nearer
	_hint.modulate.a = smoothstep(0.7, 1.1, _t) if _step == 0 else 0.0
	_hint.scale = Vector2.ONE * (1.0 + 0.022 * sin(_t * 2.6))
	_where.modulate.a = smoothstep(0.3, 0.7, _t) if _step == 0 else 0.0
	_who.visible = _step == 0
	_alive.queue_redraw()
	if _step == 0 and not _new and not _stay and _t > 1.5:
		_leave()
	if _step == 1:
		_road.grown = smoothstep(0.35, 2.5, _t)
		var all := smoothstep(2.3, 2.7, _t)
		_button.modulate.a = all
		_button.disabled = all < 0.5


func _gui_input(e: InputEvent) -> void:
	if e is InputEventMouseButton and e.pressed and e.button_index == MOUSE_BUTTON_LEFT:
		accept_event()
		tap()


func _draw_alive() -> void:
	if _step == 2:
		return
	var w := size.x
	var h := size.y
	var on := 1.0 if _step == 0 else 0.35
	# Paper falls slowly and turns.
	for i in 26:
		var z := 0.5 + fmod(i * 0.618, 1.0)
		var y := fmod(i * 0.381 + _t * 0.050 * z, 1.0)
		var x := fmod(i * 0.731, 1.0) * w + 16.0 * sin(_t * 0.9 * z + i)
		var c: Color = [Ui.GOLD, Ui.TEAL, Color.WHITE][i % 3]
		_alive.draw_set_transform(Vector2(x, h * (0.30 + 0.70 * y)), _t * (0.7 + 0.5 * z) + i, Vector2(1.0, absf(sin(_t * 2.1 * z + i)) + 0.15))
		_alive.draw_rect(Rect2(-3.0 * z, -4.6 * z, 6.0 * z, 9.2 * z), Color(c, 0.75 * on * sin(PI * y)))
	_alive.draw_set_transform(Vector2())
	# Somebody takes a picture up there.
	for i in 9:
		var u := fmod(_t * 0.7 + i * 0.37, 1.0)
		if u < 0.10:
			var p := Vector2(fmod(i * 0.419 + floorf(_t * 0.7 + i * 0.37) * 0.233, 1.0) * w, h * (0.52 + 0.12 * fmod(i * 0.77, 1.0)))
			var a := sin(u / 0.10 * PI) * on
			for q in 3:
				_alive.draw_circle(p, 3.0 + q * 4.0, Color(1, 1, 1, a * (0.55 - q * 0.17)), true, -1.0, true)
	if _step == 0:
		# The ball rolls in and lies down beside his shoe.
		var k := 1.0 - pow(1.0 - clampf((_t - 0.25) / 1.5, 0.0, 1.0), 2.6)
		var r := w * 0.022
		var p := Vector2(lerpf(-20.0, w * 0.87, k), h * 0.930)
		_alive.draw_set_transform(p + Vector2(0, r * 0.95), 0.0, Vector2(1.0, 0.25))
		_alive.draw_circle(Vector2(), r * 1.25, Color(0, 0.05, 0, 0.45), true, -1.0, true)
		_alive.draw_set_transform(p, k * (w * 0.87 + 20.0) / r)
		_alive.draw_circle(Vector2(), r, Color("#D9E24A"), true, -1.0, true)
		_alive.draw_arc(Vector2(-r * 1.1, 0), r * 0.95, -0.8, 0.8, 12, Color.WHITE, 1.4, true)
		_alive.draw_arc(Vector2(r * 1.1, 0), r * 0.95, PI - 0.8, PI + 0.8, 12, Color.WHITE, 1.4, true)
		_alive.draw_set_transform(Vector2())


func tap() -> void:
	if _step == 0 and _t > 0.4:
		if _new:
			_show_road()
		else:
			_leave()
	elif _step == 1 and _t < 2.4:
		_t = 2.4                              # whoever has seen enough need not wait


func _show_road() -> void:
	_step = 1
	_t = 0.0
	sounds.play("whistle", -10.0)
	sounds.play("clap_big", -9.0)
	var from := TextureRect.new()             # the old picture goes, the empty ground stays
	from.texture = _picture.texture
	from.set_anchors_and_offsets_preset(PRESET_FULL_RECT)
	from.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	from.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_COVERED
	from.mouse_filter = MOUSE_FILTER_IGNORE
	add_child(from)
	move_child(from, 1)
	_picture.texture = load("res://look/story/dream.jpg")
	for c: CanvasItem in [_road, _small, _head, _line, _button]:
		c.visible = true
		c.modulate.a = 0.0
	_layout()
	var t := create_tween().set_parallel()
	t.tween_property(from, "modulate:a", 0.0, 0.5)
	t.tween_property(_dark, "color:a", 0.66, 0.5)
	for c: CanvasItem in [_road, _small, _head, _line]:
		t.tween_property(c, "modulate:a", 1.0, 0.45).set_delay(0.15)
	t.chain().tween_callback(from.queue_free)


func _leave() -> void:
	if _step == 2:
		return
	_step = 2
	sounds.play("drum_four", -9.0)
	go.emit(_new)


func close() -> void:
	visible = false
	_picture.texture = null                   # a large picture that nobody needs any more
