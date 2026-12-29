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
	var w := 700 if heavy else 600
	if not _fonts.has(w):
		var name_ := "khand" if heavy else "mukta"
		var f: FontFile = load("res://look/font/%s-latin-%d.ttf" % [name_, w])
		f.fallbacks = [load("res://look/font/%s-devanagari-%d.ttf" % [name_, w])]
		_fonts[w] = f
	return _fonts[w]


## Handwriting: the coach (and everybody's letters) with a pen, and the quick thin hand of a pencil.
static func hand(who := "coach") -> Font:
	var name_: String = {"coach": "kalam-regular", "bold": "kalam-bold", "thin": "caveat"}.get(who, "kalam-regular")
	if not _fonts.has(name_):
		_fonts[name_] = load("res://look/font/%s.ttf" % name_)
	return _fonts[name_]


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


## How large somebody wants his letters: the setting of the phone, up to 130 percent. Boxes grow with them.
static func letters() -> float:
	return clampf(Phone.text_scale(), 1.0, 1.3)


static func label(text: String, px := 17, heavy := false, colour := INK) -> Label:
	var l := Label.new()
	l.text = text
	px = roundi(px * letters())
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


## Mark the selected option with a tick as well as colour.
static func choice(names: Array, chosen: int, on_pick: Callable) -> VBoxContainer:
	# Five buttons exceed the available width on a portrait phone. Keep a
	# single selection across rows, with the same touch targets on each.
	var group := VBoxContainer.new()
	group.add_theme_constant_override("separation", 8)
	var row: HBoxContainer
	var columns := 3 if names.size() > 4 else 4
	var all: Array[Button] = []
	for i in names.size():
		if i % columns == 0:
			row = HBoxContainer.new()
			row.add_theme_constant_override("separation", 8)
			group.add_child(row)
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
	return group


# ---------------------------------------------------------------- the pages of the career: night blue, gold, real faces

const DEEP := Color("#070F22")
const PANEL := Color("#101D3B")
const PANEL2 := Color("#1B2F5A")
const EDGE := Color("#34538F")
const GOLD := Color("#FFC936")
const TEAL := Color("#22C9B4")
const RED := Color("#FF6B5E")
const SOFT := Color("#B4C3E4")


static var _made := {}


## A plate with light on it: brighter at the top, one thin bright line where the light catches the edge, a darker foot.
## It is made once in code, three times as fine as a unit of the page, and stretched from its middle.
static func plate(top: Color, low: Color, edge: Color, foot: Color, radius := 11, pad := Vector4(18, 10, 18, 12), deep := 3.0) -> StyleBoxTexture:
	var key := "%s%s%s%s%d%.0f" % [top.to_html(), low.to_html(), edge.to_html(), foot.to_html(), radius, deep]
	if not _made.has(key):
		var k := 3
		var side := radius * 2 + 12
		var n := side * k
		var im := Image.create(n, n, false, Image.FORMAT_RGBA8)
		var half := side * 0.5
		for y in n:
			for x in n:
				var p := Vector2(x + 0.5, y + 0.5) / k
				var q := (p - Vector2(half, half)).abs() - Vector2.ONE * (half - 0.6 - radius)
				var d := Vector2(maxf(q.x, 0.0), maxf(q.y, 0.0)).length() + minf(maxf(q.x, q.y), 0.0) - radius
				var c := top.lerp(low, smoothstep(0.0, 1.0, p.y / side))
				var up := clampf((half - p.y) / half, 0.0, 1.0)
				c = c.lerp(edge, clampf(1.5 + d, 0.0, 1.0) * lerpf(0.25, 1.0, up) * edge.a)
				if deep > 0.0:
					var e := (p + Vector2(0, deep) - Vector2(half, half)).abs() - Vector2.ONE * (half - 0.6 - radius)
					var f := Vector2(maxf(e.x, 0.0), maxf(e.y, 0.0)).length() + minf(maxf(e.x, e.y), 0.0) - radius
					if p.y > half:
						c = c.lerp(foot, clampf(f * k * 0.5 + 0.5, 0.0, 1.0))
				c.a = (top.lerp(low, p.y / side).a if deep <= 0.0 else 1.0 * top.a) * clampf(0.5 - d * k * 0.5, 0.0, 1.0)
				im.set_pixel(x, y, c)
		im.fix_alpha_edges()
		var t := ImageTexture.create_from_image(im)
		t.set_size_override(Vector2i(side, side))
		_made[key] = t
	var s := StyleBoxTexture.new()
	s.texture = _made[key]
	s.set_texture_margin_all(radius + 5)
	s.content_margin_left = pad.x
	s.content_margin_top = pad.y
	s.content_margin_right = pad.z
	s.content_margin_bottom = pad.w
	return s


## A small slate in a wooden frame, as shops hang it at the door. Everything of the match is written on it with chalk.
static func slate(on: CanvasItem, r: Rect2) -> void:
	var out := box(Color("#5B3D22"), 13)
	out.shadow_color = Color(0, 0.01, 0.03, 0.45)
	out.shadow_size = 9
	out.shadow_offset = Vector2(0, 4)
	on.draw_style_box(out, r)
	var light := box(Color("#8A6238"), 12)
	on.draw_style_box(light, Rect2(r.position + Vector2(1, 1), r.size - Vector2(2, 4)))
	for i in 5:                                                          # the grain of the frame
		var y := r.position.y + 2.5 + i * 0.9
		on.draw_line(Vector2(r.position.x + 12 + i * 17, y), Vector2(r.end.x - 20 - i * 11, y), Color(0.30, 0.18, 0.08, 0.28), 0.7, true)
	on.draw_style_box(box(Color("#22343A"), 7), r.grow(-5.0))
	# Old chalk that never goes away.
	for i in 7:
		var p := r.position + Vector2(r.size.x * fmod(0.13 + i * 0.381, 0.86), 14.0 + fmod(i * 23.7, r.size.y - 34.0))
		on.draw_line(p, p + Vector2(34.0 + 9.0 * (i % 3), -5.0 + 2.0 * (i % 4)), Color(1, 1, 1, 0.028), 9.0, true)


static func panel(colour := PANEL, radius := 14, pad := Vector4(16, 14, 16, 14)) -> StyleBoxFlat:
	var s := box(Color(colour, colour.a * 0.94), radius, pad)
	s.border_color = Color(1, 1, 1, 0.13)
	s.border_width_top = 1
	s.border_width_left = 1
	s.border_width_right = 1
	s.corner_detail = 8
	s.shadow_color = Color(0, 0.01, 0.05, 0.42)
	s.shadow_size = 14
	s.shadow_offset = Vector2(0, 6)
	return s


## kind: 0 the one gold button of a page, 1 blue, 2 quiet
static func big(text: String, kind := 0, px := 22) -> Button:
	var b := Button.new()
	b.text = text.to_upper()
	b.accessibility_name = text
	b.custom_minimum_size = Vector2(64, 60 if kind == 0 else 52)
	b.add_theme_font_override("font", font(true))
	b.add_theme_font_size_override("font_size", px + 2)
	var up: StyleBoxTexture
	var down: StyleBoxTexture
	match kind:
		0:
			up = plate(Color("#FFDE6E"), Color("#F7A81B"), Color("#FFF6CF"), Color("#B46A05"))
			down = plate(Color("#F2BE45"), Color("#E09412"), Color("#FFE9A0"), Color("#B46A05"), 11, Vector4(18, 12, 18, 10), 1.0)
		1:
			up = plate(Color("#31549A"), Color("#1C3568"), Color("#7FA0DC"), Color("#0C1B3C"))
			down = plate(Color("#284785"), Color("#182E5C"), Color("#6A8AC6"), Color("#0C1B3C"), 11, Vector4(18, 12, 18, 10), 1.0)
		_:
			up = plate(Color(PANEL2, 0.62), Color(PANEL, 0.62), Color(1, 1, 1, 0.35), Color(0, 0, 0, 0), 11, Vector4(18, 10, 18, 10), 0.0)
			down = plate(Color(PANEL2, 0.9), Color(PANEL, 0.9), Color(1, 1, 1, 0.35), Color(0, 0, 0, 0), 11, Vector4(18, 10, 18, 10), 0.0)
	var off := plate(Color("#26396280"), Color("#1A294980"), Color(1, 1, 1, 0.12), Color(0, 0, 0, 0), 11, Vector4(18, 10, 18, 10), 0.0)
	for n in ["normal", "hover"]:
		b.add_theme_stylebox_override(n, up)
	for n in ["pressed", "hover_pressed"]:
		b.add_theme_stylebox_override(n, down)
	b.add_theme_stylebox_override("disabled", off)
	b.add_theme_stylebox_override("focus", StyleBoxEmpty.new())
	for c in ["font_color", "font_hover_color", "font_focus_color", "font_pressed_color", "font_hover_pressed_color"]:
		b.add_theme_color_override(c, Color("#2A1800") if kind == 0 else Color.WHITE)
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
		if t != null and who != "you":
			c.draw_texture_rect(t, Rect2(m - Vector2(1, 1) * (px * 0.5 - 2.5), Vector2(1, 1) * (px - 5.0)), false)
		elif who == "nobody":
			c.draw_circle(m - Vector2(0, px * 0.09), px * 0.15, Color(EDGE, 0.8), true, -1.0, true)
			c.draw_arc(m + Vector2(0, px * 0.36), px * 0.15, PI, TAU, 24, Color(EDGE, 0.8), px * 0.17, true))
	if who == "you" and t != null:
		# Your own skin and hair, as you have chosen them.
		var p := TextureRect.new()
		p.name = "you"
		p.texture = t
		p.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
		p.mouse_filter = Control.MOUSE_FILTER_IGNORE
		p.position = Vector2(2.5, 2.5)
		p.size = Vector2(px - 5.0, px - 5.0)
		var s := ShaderMaterial.new()
		s.shader = _own_shader()
		p.material = s
		c.add_child(p)
		colour_of(c, int(Store.fetch("own_tone", 1)), int(Store.fetch("own_hair", 0)))
	return c


static var _own: Shader


static func _own_shader() -> Shader:
	if _own == null:
		_own = Shader.new()
		_own.code = """shader_type canvas_item;
uniform vec3 tone = vec3(1.0);
uniform vec3 hair = vec3(0.0);
void fragment() {
	vec4 c = texture(TEXTURE, UV);
	float warm = smoothstep(0.03, 0.12, c.r - c.b);
	float dark = 1.0 - smoothstep(0.10, 0.24, c.r);
	float top = 1.0 - smoothstep(0.42, 0.62, UV.y);
	c.rgb = mix(c.rgb, c.rgb * tone, warm * (1.0 - dark));
	c.rgb += hair * dark * top * c.a * (0.4 + 3.0 * c.r);
	COLOR = c;
}"""
	return _own


static func colour_of(face_: Control, tone: int, hair_: int) -> void:
	var p := face_.get_node_or_null("you") as TextureRect
	if p == null:
		return
	var a: Vector3 = Rig.TONES[clampi(tone, 0, Rig.TONES.size() - 1)]
	var h: Vector3 = Rig.HAIRS[clampi(hair_, 0, Rig.HAIRS.size() - 1)] - Rig.HAIRS[0]
	# The people are drawn with light, the small picture is not: the same step looks right with the root of it.
	p.material.set_shader_parameter("tone", Vector3(pow(a.x, 0.55), pow(a.y, 0.55), pow(a.z, 0.55)))
	p.material.set_shader_parameter("hair", Vector3(maxf(0.0, h.x), maxf(0.0, h.y), maxf(0.0, h.z)) * 4.0)


static func coin_pill(n := -1) -> PanelContainer:
	var p := PanelContainer.new()
	p.add_theme_stylebox_override("panel", box(Color(DEEP, 0.78), 22, Vector4(8, 5, 16, 5)))
	p.custom_minimum_size.y = 44
	var h := HBoxContainer.new()
	h.add_theme_constant_override("separation", 8)
	h.add_child(Draw.icon("coin", 30))
	var l := label(thousands(Career.coins() if n < 0 else n), 21, true, Color.WHITE)
	l.autowrap_mode = TextServer.AUTOWRAP_OFF
	l.name = "n"
	h.add_child(l)
	p.add_child(h)
	return p


static func thousands(n: int) -> String:
	var s := str(n)
	return s if s.length() < 4 else s.substr(0, s.length() - 3) + "," + s.substr(s.length() - 3)


## The strip at the lower edge that belongs to the phone and its gestures.
static func low_edge(c: Control) -> float:
	if not OS.has_feature("android"):
		return 14.0
	var glass := DisplayServer.window_get_size()
	var px := c.get_viewport_rect().size.x / maxf(1.0, glass.x)
	return clampf((glass.y - DisplayServer.get_display_safe_area().end.y) * px + 6.0, 14.0, 60.0)


static func top_notch(c: Control) -> float:
	var px := c.get_viewport_rect().size.x / maxf(1.0, DisplayServer.window_get_size().x)
	return maxf(10.0, DisplayServer.get_display_safe_area().position.y * px) if OS.has_feature("android") else 10.0
