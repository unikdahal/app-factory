class_name Story
extends Control
## A scene: people of the street talk. One tap shows the whole line, the next goes on.

signal done

var stage: Stage
var sounds: Sounds
var _lines: Array = []
var _at := -1
var _shown := 0.0
var _box: PanelContainer
var _name: Label
var _text: RichTextLabel
var _more: Draw


func _ready() -> void:
	set_anchors_and_offsets_preset(PRESET_FULL_RECT)
	visible = false
	mouse_filter = MOUSE_FILTER_STOP
	var fade := TextureRect.new()
	var g := GradientTexture2D.new()
	g.fill_to = Vector2(0, 1)
	g.gradient = Gradient.new()
	g.gradient.colors = PackedColorArray([Color(Ui.DEEP, 0.0), Color(Ui.DEEP, 0.92)])
	fade.texture = g
	fade.set_anchors_and_offsets_preset(PRESET_FULL_RECT)
	fade.anchor_top = 0.55
	fade.offset_top = 0
	fade.stretch_mode = TextureRect.STRETCH_SCALE
	fade.mouse_filter = MOUSE_FILTER_IGNORE
	add_child(fade)
	_box = PanelContainer.new()
	_box.add_theme_stylebox_override("panel", Ui.panel(Color(Ui.PANEL, 0.96), 22, Vector4(20, 26, 20, 20)))
	_box.mouse_filter = MOUSE_FILTER_IGNORE
	add_child(_box)
	_text = RichTextLabel.new()
	_text.add_theme_font_override("normal_font", Ui.font())
	_text.add_theme_font_size_override("normal_font_size", 21)
	_text.add_theme_color_override("default_color", Color.WHITE)
	_text.mouse_filter = MOUSE_FILTER_IGNORE
	_text.scroll_active = false
	_text.custom_minimum_size = Vector2(0, 92)
	_box.add_child(_text)
	_name = Ui.label("", 19, true, Color("#3A2300"))
	_name.autowrap_mode = TextServer.AUTOWRAP_OFF
	_name.add_theme_stylebox_override("normal", Ui.box(Ui.GOLD, 14, Vector4(16, 2, 16, 2)))
	add_child(_name)
	_more = Draw.icon("back", 22, Ui.GOLD)
	_more.rotation = PI
	_more.pivot_offset = Vector2(11, 11)
	add_child(_more)
	var skip := Ui.big(Words.say("skip"), 2, 17)
	skip.custom_minimum_size = Vector2(84, 48)
	skip.pressed.connect(_finish)
	skip.name = "skip"
	add_child(skip)
	resized.connect(_layout)
	_layout()


func _layout() -> void:
	var h := 146.0
	_box.position = Vector2(14, size.y - h - 34)
	_box.size = Vector2(size.x - 28, h)
	_name.position = _box.position + Vector2(18, -17)
	_more.position = _box.position + _box.size - Vector2(38, 34)
	var s: Button = get_node("skip")
	s.position = Vector2(size.x - 98, Ui.top_notch(self) + 6)


func play(scene: String) -> void:
	_lines = Career.book().scenes.get(scene, [])
	Career.saw(scene)
	if _lines.is_empty():
		done.emit.call_deferred()
		return
	var who: Array = []
	for l: Array in _lines:
		if not who.has(l[0]):
			who.append(l[0])
	if who.size() == 1:
		who.append("you" if who[0] != "you" else "bablu")
	visible = true
	stage.ring(who)
	_at = -1
	_next()


func _next() -> void:
	_at += 1
	if _at >= _lines.size():
		_finish()
		return
	var l: Array = _lines[_at]
	stage.speak(l[0], int(l[1]))
	_name.text = Career.name_of(l[0])
	_name.reset_size()
	_text.text = l[2]
	_text.visible_characters = 0
	_shown = 0.0
	sounds.play("tap", -10.0)


func _finish() -> void:
	if not visible:
		return
	visible = false
	stage.talker = ""
	done.emit()


func _process(dt: float) -> void:
	if not visible:
		return
	_shown += dt * 42.0
	_text.visible_characters = int(_shown)
	var full := _shown >= _text.text.length()
	stage.quiet_mouth = full
	_more.visible = full
	_more.modulate.a = 0.6 + 0.4 * sin(Time.get_ticks_msec() / 180.0)


func _gui_input(e: InputEvent) -> void:
	if e is InputEventMouseButton and e.pressed and e.button_index == MOUSE_BUTTON_LEFT:
		accept_event()
		if _shown < _text.text.length():
			_shown = 1000.0
		else:
			_next()
