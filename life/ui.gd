class_name Ui
## Sizes, letters and buttons for all pages. One place, so every page looks the same.

const INK := Color("#F4F7FF")
const PAPER := Color("#14264A")
const PAPER2 := Color("#22396B")
const MUTED := Color("#B4C3E4")
const LINE := Color("#34538F")
const BRICK := Color("#FFC936")

static var _fonts := {}


## The largest size up to `px` at which a text fits into its place. No word is ever cut off, in no language.
static func fit(f: Font, text: String, width: float, px: int) -> int:
	while px > 10 and f.get_string_size(text, HORIZONTAL_ALIGNMENT_LEFT, -1, px).x > width:
		px -= 1
	return px


## A text in lines that are not wider than `width`.
static func lines(f: Font, text: String, width: float, px: int) -> PackedStringArray:
	var all := PackedStringArray()
	var now := ""
	for word in text.split(" ", false):
		var more := word if now == "" else now + " " + word
		if now != "" and f.get_string_size(more, HORIZONTAL_ALIGNMENT_LEFT, -1, px).x > width:
			all.append(now)
			more = word
		now = more
	all.append(now)
	return all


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
	t.set_constant("line_spacing", "Label", -7)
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
			all[i].add_theme_stylebox_override("normal", box(GOLD if yes else PAPER2, 16, Vector4(8, 8, 8, 8)))
			all[i].add_theme_stylebox_override("hover", box(GOLD if yes else PAPER2, 16, Vector4(8, 8, 8, 8)))
			for c in ["font_color", "font_hover_color", "font_focus_color"]:
				all[i].add_theme_color_override(c, Color("#3A2300") if yes else INK)
			all[i].text = ("✓ " if yes else "") + names[i]
			all[i].accessibility_name = names[i]
	paint.call(chosen)
	for i in all.size():
		all[i].pressed.connect(func() -> void:
			paint.call(i)
			on_pick.call(i))
	return row


# ---------------------------------------------------------------- the pages of the career: night blue, gold, real faces

const DEEP := Color("#0B1730")
const PANEL := Color("#14264A")
const PANEL2 := Color("#1E3564")
const EDGE := Color("#34538F")
const GOLD := Color("#FFC936")
const TEAL := Color("#22C9B4")
const RED := Color("#FF6B5E")
const SOFT := Color("#B4C3E4")


## A solid thing with a lower edge, so it looks like it can be pressed.
static func solid(top: Color, low: Color, radius := 18, deep := 5, pad := Vector4(18, 10, 18, 12)) -> StyleBoxFlat:
	var s := box(top, radius, pad)
	s.border_color = low
	s.border_width_bottom = deep
	s.corner_detail = 8
	return s


static func panel(colour := PANEL, radius := 20, pad := Vector4(16, 14, 16, 14)) -> StyleBoxFlat:
	var s := box(colour, radius, pad)
	s.border_color = Color(EDGE, 0.55)
	s.set_border_width_all(1)
	s.shadow_color = Color(0, 0, 0, 0.30)
	s.shadow_size = 10
	s.shadow_offset = Vector2(0, 4)
	return s


## kind: 0 the one gold button of a page, 1 blue, 2 quiet
static func big(text: String, kind := 0, px := 22) -> Button:
	var b := Button.new()
	b.text = text
	b.custom_minimum_size = Vector2(64, 62 if kind == 0 else 52)
	b.add_theme_font_override("font", font(true))
	b.add_theme_font_size_override("font_size", px)
	var top: Color = [GOLD, PANEL2, Color(PANEL2, 0.55)][kind]
	var low: Color = [Color("#C27F0E"), Color("#0F2146"), Color(0, 0, 0, 0)][kind]
	var up := solid(top, low, 18, 5 if kind < 2 else 0)
	var down := solid(top.darkened(0.10), low, 18, 2 if kind < 2 else 0)
	down.expand_margin_top = -3 if kind < 2 else 0
	var off := solid(Color(PANEL2, 0.6), Color(0, 0, 0, 0.2), 18, 5)
	for n in ["normal", "hover"]:
		b.add_theme_stylebox_override(n, up)
	for n in ["pressed", "hover_pressed"]:
		b.add_theme_stylebox_override(n, down)
	b.add_theme_stylebox_override("disabled", off)
	b.add_theme_stylebox_override("focus", StyleBoxEmpty.new())
	for c in ["font_color", "font_hover_color", "font_focus_color", "font_pressed_color", "font_hover_pressed_color"]:
		b.add_theme_color_override(c, Color("#3A2300") if kind == 0 else Color.WHITE)
	b.add_theme_color_override("font_disabled_color", Color(SOFT, 0.6))
	return b


static func face(who: String, px: float, ring := EDGE) -> Control:
	var c := Control.new()
	c.custom_minimum_size = Vector2(px, px)
	c.size_flags_vertical = Control.SIZE_SHRINK_CENTER
	c.mouse_filter = Control.MOUSE_FILTER_IGNORE
	var path := "res://look/people/%s_face.png" % who
	var t: Texture2D = load(path) if ResourceLoader.exists(path) else null
	c.draw.connect(func() -> void:
		var m := c.size * 0.5
		c.draw_circle(m, px * 0.5, ring, true, -1.0, true)
		c.draw_circle(m, px * 0.5 - 2.5, PANEL2, true, -1.0, true)
		if t != null:
			c.draw_texture_rect(t, Rect2(m - Vector2(1, 1) * (px * 0.5 - 2.5), Vector2(1, 1) * (px - 5.0)), false))
	return c


static func coin_pill() -> PanelContainer:
	var p := PanelContainer.new()
	p.add_theme_stylebox_override("panel", box(Color(DEEP, 0.78), 22, Vector4(8, 5, 16, 5)))
	var h := HBoxContainer.new()
	h.add_theme_constant_override("separation", 8)
	h.add_child(Draw.icon("coin", 30))
	var l := label(thousands(Career.coins()), 21, true, Color.WHITE)
	l.autowrap_mode = TextServer.AUTOWRAP_OFF
	l.name = "n"
	h.add_child(l)
	p.add_child(h)
	return p


static func thousands(n: int) -> String:
	var s := str(n)
	return s if s.length() < 4 else s.substr(0, s.length() - 3) + "," + s.substr(s.length() - 3)


static func top_notch(c: Control) -> float:
	var px := c.get_viewport_rect().size.x / maxf(1.0, DisplayServer.window_get_size().x)
	return maxf(10.0, DisplayServer.get_display_safe_area().position.y * px) if OS.has_feature("android") else 10.0
