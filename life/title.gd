class_name TitlePage
extends Control
## The first thing one sees. The same picture stands here while the phone is still opening the app, so nothing jumps.
## New people see the road of their career before the first ball. Whoever comes back is home after a moment.

signal go(new_career: bool)

var sounds: Sounds
var _picture: TextureRect
var _dark: ColorRect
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
	_hint = Ui.label(Words.say("tap_start"), 23, true, Color("#3A2300"))
	_hint.autowrap_mode = TextServer.AUTOWRAP_OFF
	_hint.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	_hint.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	_hint.add_theme_stylebox_override("normal", Ui.box(Ui.GOLD, 23, Vector4(10, 2, 10, 2)))
	add_child(_hint)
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
	_hint.position = Vector2(size.x * 0.5 - 100, size.y - 66)
	_hint.size = Vector2(200, 46)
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
	_hint.modulate.a = smoothstep(0.7, 1.1, _t) * (0.86 + 0.14 * sin(_t * 3.4)) if _step == 0 else 0.0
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
