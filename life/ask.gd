class_name AskCard
extends Control
## A short question over everything else: one thing to keep, one thing to do. The gold button is always the safe one.

signal closed

var _panel: PanelContainer
var _head: Label
var _line: Label
var _stay: Button
var _go: Button
var _then := Callable()


var _long := false
var _held := 0.0


func _ready() -> void:
	visible = false
	set_anchors_and_offsets_preset(PRESET_FULL_RECT)
	mouse_filter = MOUSE_FILTER_STOP
	var dim := ColorRect.new()
	dim.color = Color(0.02, 0.04, 0.10, 0.72)
	dim.set_anchors_and_offsets_preset(PRESET_FULL_RECT)
	dim.mouse_filter = MOUSE_FILTER_IGNORE
	add_child(dim)
	_panel = PanelContainer.new()
	_panel.add_theme_stylebox_override("panel", Ui.panel(Ui.PANEL, 24, Vector4(20, 20, 20, 20)))
	add_child(_panel)
	var v := VBoxContainer.new()
	v.add_theme_constant_override("separation", 14)
	_panel.add_child(v)
	_head = Ui.label("", 27, true, Color.WHITE)
	_line = Ui.label("", 17, false, Ui.SOFT)
	for l: Label in [_head, _line]:
		l.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		v.add_child(l)
	_stay = Ui.big("", 0, 21)
	_stay.pressed.connect(close)
	v.add_child(_stay)
	_go = Ui.big("", 1, 18)
	_go.pressed.connect(func() -> void:
		if _long:
			return
		_yes())
	_go.draw.connect(func() -> void:
		if _long and _held > 0.0:
			# It fills while the thumb stays on it.
			_go.draw_style_box(Ui.box(Color(Ui.RED, 0.75), 14), Rect2(4, 4, maxf(28.0, (_go.size.x - 8) * _held), _go.size.y - 13)))
	v.add_child(_go)
	resized.connect(_layout)


func _yes() -> void:
	visible = false
	if _then.is_valid():
		_then.call()


## What cannot be taken back wants a thumb that stays for a moment.
func _process(dt: float) -> void:
	if not visible or not _long:
		return
	_held = clampf(_held + (dt / 1.4 if _go.button_pressed or _go.is_pressed() else -dt * 4.0), 0.0, 1.0)
	_go.queue_redraw()
	if _held >= 1.0:
		_long = false
		_yes()


## `closed` is sent when he stays. Whoever goes, goes with `then`.
func open(head: String, line: String, stay: String, go: String, then: Callable, hold := false) -> void:
	_long = hold
	_held = 0.0
	_head.text = head
	_line.text = line
	_stay.text = stay.to_upper()
	_stay.accessibility_name = stay
	_go.text = go.to_upper()
	_go.accessibility_name = go
	_go.visible = go != ""
	_then = then
	visible = true
	_layout()
	_layout.call_deferred()
	modulate.a = 0.0
	create_tween().tween_property(self, "modulate:a", 1.0, 0.14)


func close() -> void:
	if visible:
		visible = false
		closed.emit()


func _layout() -> void:
	var w := minf(size.x - 48.0, 360.0)
	for l: Label in [_head, _line]:
		l.custom_minimum_size.x = w - 40.0
	_panel.size = Vector2(w, 0)
	_panel.position = (size - _panel.size) * 0.5
