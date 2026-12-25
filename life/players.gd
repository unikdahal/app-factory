class_name PlayersPage
extends Control
## Three careers on one phone: for a brother, a sister, a friend. Nothing is ever deleted without a question.

signal chosen
signal closed

var ask: AskCard
var _panel: PanelContainer
var _list: VBoxContainer


func _ready() -> void:
	visible = false
	set_anchors_and_offsets_preset(PRESET_FULL_RECT)
	mouse_filter = MOUSE_FILTER_STOP
	var dim := ColorRect.new()
	dim.color = Color(0.02, 0.04, 0.10, 0.80)
	dim.set_anchors_and_offsets_preset(PRESET_FULL_RECT)
	dim.mouse_filter = MOUSE_FILTER_IGNORE
	add_child(dim)
	_panel = PanelContainer.new()
	_panel.add_theme_stylebox_override("panel", Ui.panel(Ui.PANEL, 24, Vector4(16, 16, 16, 16)))
	add_child(_panel)
	_list = VBoxContainer.new()
	_list.add_theme_constant_override("separation", 12)
	_panel.add_child(_list)


func open() -> void:
	visible = true
	for c in _list.get_children():
		c.queue_free()
	_list.add_child(Ui.label(Words.say("players"), 27, true, Color.WHITE))
	for i in Store.PLACES:
		_list.add_child(_row(i, Store.peek(i)))
	var back := Ui.big(Words.say("back"), 1, 18)
	back.pressed.connect(close)
	_list.add_child(back)


static func name_of(i: int, d: Dictionary) -> String:
	return String(d.get("name", Words.say("player_n") % (i + 1)))


func _row(i: int, d: Dictionary) -> Control:
	var there: bool = not d.get("seen", []).is_empty()
	var p := PanelContainer.new()
	p.add_theme_stylebox_override("panel", Ui.panel(Ui.PANEL2 if i == Store.place else Color(Ui.DEEP, 0.7), 18, Vector4(12, 10, 12, 12)))
	var h := HBoxContainer.new()
	h.add_theme_constant_override("separation", 10)
	var v := VBoxContainer.new()
	v.size_flags_horizontal = SIZE_EXPAND_FILL
	v.add_theme_constant_override("separation", 0)
	if there and i == Store.place:
		var e := LineEdit.new()
		e.text = name_of(i, d)
		e.max_length = 12
		e.add_theme_font_override("font", Ui.font(true))
		e.add_theme_font_size_override("font_size", 21)
		e.accessibility_name = Words.say("player_name")
		e.text_changed.connect(func(t: String) -> void:
			Store.put("name", t.strip_edges() if t.strip_edges() != "" else Words.say("player_n") % (i + 1)))
		v.add_child(e)
	else:
		v.add_child(Ui.label(name_of(i, d) if there else Words.say("player_free"), 21, true, Color.WHITE))
	if there:
		var stars := 0
		var part := 0
		for m: Dictionary in Career.matches():
			var n := int(d.get("stars", {}).get(m.id, 0))
			stars += n
			part += int(n > 0)
		v.add_child(Ui.label(Words.say("player_line") % [mini(part + 1, Career.matches().size()), stars], 16, false, Color("#D3DDF2")))
	# A face, or a grey shape where nobody plays yet.
	var f := Ui.face("you" if there else "nobody", 48, Ui.GOLD if i == Store.place else Ui.EDGE)
	if there:
		Ui.colour_of(f, int(d.get("own_tone", 1)), int(d.get("own_hair", 0)))
	h.add_child(f)
	h.add_child(v)
	var go := Ui.big(Words.say("play" if there else "player_new"), 0 if i == Store.place else 1, 17)
	go.size_flags_vertical = SIZE_SHRINK_CENTER
	go.pressed.connect(func() -> void:
		if i == Store.place:
			Store.save()
			close()
			return
		Store.choose(i)
		visible = false
		chosen.emit())
	h.add_child(go)
	if there and i != Store.place:
		var x := Ui.big("×", 2, 22)
		x.custom_minimum_size = Vector2(46, 50)
		x.accessibility_name = Words.say("player_delete") % name_of(i, d)
		x.size_flags_vertical = SIZE_SHRINK_CENTER
		x.pressed.connect(func() -> void:
			ask.open(Words.say("player_delete") % name_of(i, d), Words.say("player_delete_line"), Words.say("keep"), Words.say("delete"), func() -> void:
				Store.erase(i)
				open(), true))
		h.add_child(x)
	p.add_child(h)
	return p


func close() -> void:
	if visible:
		visible = false
		Store.save()
		closed.emit()


func _process(_dt: float) -> void:
	if visible:
		var w := minf(size.x - 28.0, 460.0)
		_panel.size = Vector2(w, 0)
		_panel.position = (size - _panel.size) * 0.5
