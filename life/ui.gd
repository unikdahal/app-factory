class_name Ui
## Sizes, letters and buttons for all pages. One place, so every page looks the same.

const INK := Color("#33264A")
const PAPER := Color("#FBF1DF")
const PAPER2 := Color("#F1DDBF")
const MUTED := Color("#6E5A6B")
const LINE := Color("#DCC19D")
const BRICK := Color("#A9472F")

static var _fonts := {}


static func font(heavy := false) -> Font:
	var w := 800 if heavy else 600
	if not _fonts.has(w):
		var f: FontFile = load("res://look/font/baloo2-latin-%d.ttf" % w)
		f.fallbacks = [load("res://look/font/baloo2-devanagari-%d.ttf" % w)]
		_fonts[w] = f
	return _fonts[w]


static func theme() -> Theme:
	var t := Theme.new()
	t.default_font = font()
	t.default_font_size = 17
	t.set_color("font_color", "Label", INK)
	t.set_constant("line_spacing", "Label", -5)
	# A thin line shows how long a page is. Nobody has to hit it.
	var thin := box(Color(INK, 0.28), 3, Vector4(2, 2, 2, 2))
	for s in ["grabber", "grabber_highlight", "grabber_pressed"]:
		t.set_stylebox(s, "VScrollBar", thin)
	t.set_stylebox("scroll", "VScrollBar", StyleBoxEmpty.new())
	return t


static func box(colour: Color, radius := 16.0, pad := Vector4(16, 10, 16, 10)) -> StyleBoxFlat:
	var s := StyleBoxFlat.new()
	s.bg_color = colour
	s.set_corner_radius_all(int(radius))
	s.corner_detail = 6
	s.content_margin_left = pad.x
	s.content_margin_top = pad.y
	s.content_margin_right = pad.z
	s.content_margin_bottom = pad.w
	return s


static func label(text: String, px := 17, heavy := false, colour := INK) -> Label:
	var l := Label.new()
	l.text = text
	l.add_theme_font_override("font", font(heavy))
	l.add_theme_font_size_override("font_size", px)
	l.add_theme_color_override("font_color", colour)
	l.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	return l


## strong: the one main thing on a page.
static func button(text: String, strong := false) -> Button:
	var b := Button.new()
	b.text = text
	b.focus_mode = Control.FOCUS_ALL
	b.custom_minimum_size = Vector2(64, 64 if strong else 52)
	b.add_theme_font_override("font", font(true))
	b.add_theme_font_size_override("font_size", 22 if strong else 17)
	var up := box(INK if strong else PAPER2, 20 if strong else 16)
	var press := box(INK.lightened(0.14) if strong else LINE, 20 if strong else 16)
	b.add_theme_stylebox_override("normal", up)
	b.add_theme_stylebox_override("hover", up)
	b.add_theme_stylebox_override("pressed", press)
	b.add_theme_stylebox_override("hover_pressed", press)
	var ring := StyleBoxFlat.new()
	ring.draw_center = false
	ring.set_border_width_all(3)
	ring.border_color = BRICK
	ring.set_corner_radius_all(20)
	ring.set_expand_margin_all(3)
	b.add_theme_stylebox_override("focus", ring)
	for c in ["font_color", "font_hover_color", "font_focus_color", "font_pressed_color", "font_hover_pressed_color"]:
		b.add_theme_color_override(c, PAPER if strong else INK)
	return b


## Two or three answers side by side. The chosen one is dark and has a tick, so it does not depend on colour.
static func choice(names: Array, chosen: int, on_pick: Callable) -> HBoxContainer:
	var row := HBoxContainer.new()
	row.add_theme_constant_override("separation", 8)
	var all: Array[Button] = []
	for i in names.size():
		var b := button(names[i])
		b.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		b.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
		b.clip_text = false
		all.append(b)
		row.add_child(b)
	var paint := func(which: int) -> void:
		for i in all.size():
			var yes := i == which
			all[i].add_theme_stylebox_override("normal", box(INK if yes else PAPER2, 16, Vector4(8, 8, 8, 8)))
			all[i].add_theme_stylebox_override("hover", box(INK if yes else PAPER2, 16, Vector4(8, 8, 8, 8)))
			for c in ["font_color", "font_hover_color", "font_focus_color"]:
				all[i].add_theme_color_override(c, PAPER if yes else INK)
			all[i].text = ("✓ " if yes else "") + names[i]
			all[i].accessibility_name = names[i]
	paint.call(chosen)
	for i in all.size():
		all[i].pressed.connect(func() -> void:
			paint.call(i)
			on_pick.call(i))
	return row
