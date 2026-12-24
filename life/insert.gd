class_name Insert
extends Control
## A thing shown from near during a scene: the bat, a photo, two tickets. All drawn, except the photo.

var what := ""
var _t := 0.0
var _photo: Texture2D


func _ready() -> void:
	mouse_filter = MOUSE_FILTER_IGNORE
	visible = false


func open(name_: String) -> void:
	what = name_
	_t = 0.0
	visible = true
	if what.begins_with("dream"):
		_photo = load("res://look/story/%s.jpg" % what)
	if what == "photo" and ResourceLoader.exists("res://look/story/photo.jpg"):
		_photo = load("res://look/story/photo.jpg")


func _process(dt: float) -> void:
	if visible:
		_t += dt
		queue_redraw()


func _draw() -> void:
	var k := 1.0 - pow(1.0 - clampf(_t / 0.35, 0.0, 1.0), 3.0)
	if what.begins_with("dream"):
		# The whole picture, slowly coming nearer.
		var s := _photo.get_size()
		var z := maxf(size.x / s.x, size.y / s.y) * (1.02 + (0.012 if what == "dream" else 0.022) * minf(_t, 9.0))
		draw_texture_rect(_photo, Rect2((size - s * z) * Vector2(0.5, 0.62), s * z), false)
		# Darker below, where the words stand.
		var low := size.y * 0.52
		draw_polygon(PackedVector2Array([Vector2(0, low), Vector2(size.x, low), Vector2(size.x, size.y * 0.80), Vector2(0, size.y * 0.80)]), PackedColorArray([Color(0, 0.02, 0.05, 0), Color(0, 0.02, 0.05, 0), Color(0, 0.02, 0.05, 0.62), Color(0, 0.02, 0.05, 0.62)]))
		draw_rect(Rect2(0, size.y * 0.80, size.x, size.y * 0.20), Color(0, 0.02, 0.05, 0.62))
		return
	draw_rect(Rect2(Vector2(), size), Color(0.02, 0.03, 0.07, 0.72 * k))
	var c := Vector2(size.x * 0.5, size.y * 0.40 + (1.0 - k) * 40.0)
	draw_set_transform(c, deg_to_rad(-3.0 + 3.0 * (1.0 - k)) + 0.006 * sin(_t * 0.8), Vector2.ONE * (0.92 + 0.08 * k) * (1.0 + 0.012 * _t if _t < 6.0 else 1.072) * size.x / 412.0)
	match what:
		"bat": _bat()
		"photo": _picture()
		"ticket": _tickets()
		"letters": _letters(11)
		"letter12": _last_letter()
		"window": _window()
		"shirt": _shirt()
	draw_set_transform(Vector2())


func _soft(r: Rect2, grow := 14.0) -> void:
	for i in 5:
		draw_style_box(Ui.box(Color(0, 0, 0, 0.09), 10), r.grow(grow - i * 3.0))


func _text(t: String, at: Vector2, px: int, c: Color, turn := 0.0) -> void:
	var f := Ui.font(true)
	var w := f.get_string_size(t, HORIZONTAL_ALIGNMENT_LEFT, -1, px).x
	draw_string(f, at - Vector2(w * 0.5, 0), t, HORIZONTAL_ALIGNMENT_LEFT, -1, px, c)


func _bat() -> void:
	var wood := Color("#C99B5F")
	_soft(Rect2(-92, -190, 184, 400))
	draw_style_box(Ui.box(wood.darkened(0.35), 14), Rect2(-88, -186, 184, 404))
	draw_style_box(Ui.box(wood, 14), Rect2(-92, -190, 180, 400))
	for i in 34:
		var x := -86.0 + i * 5.2
		var p := PackedVector2Array()
		for j in 9:
			p.append(Vector2(x + 2.4 * sin(j * 0.9 + i * 1.7) , -186 + j * 49.0))
		draw_polyline(p, Color(wood.darkened(0.22 + 0.16 * absf(sin(i * 2.3))), 0.42), 1.2 + 0.9 * absf(sin(i * 5.1)), true)
	for q in [Vector2(34, 96), Vector2(-46, 150)]:
		draw_circle(q, 13, Color(0.45, 0.10, 0.07, 0.30), true, -1.0, true)
	# The tape, torn open.
	var tape := Color("#3E3557")
	draw_colored_polygon(PackedVector2Array([Vector2(-94, -192), Vector2(90, -192), Vector2(90, -112), Vector2(52, -100), Vector2(20, -118), Vector2(-14, -98), Vector2(-50, -114), Vector2(-94, -96)]), tape)
	draw_colored_polygon(PackedVector2Array([Vector2(52, -100), Vector2(90, -112), Vector2(104, -58), Vector2(70, -48)]), tape.lightened(0.10))
	for i in 7:
		draw_line(Vector2(-92, -184 + i * 11.0), Vector2(88, -186 + i * 11.0), Color(1, 1, 1, 0.05), 1.0, true)
	for off in [Vector2(1.6, 2.0), Vector2()]:
		var ink := Color(0.16, 0.08, 0.03, 0.92) if off == Vector2() else Color(1.0, 0.85, 0.6, 0.35)
		_text("M + R", Vector2(0, 28) + off, 58, ink)
	draw_arc(Vector2(0, 8), 82, 0.3, 2.8, 20, Color(0.16, 0.08, 0.03, 0.10), 9, true)


func _picture() -> void:
	var r := Rect2(-140, -172, 280, 330)
	_soft(r)
	draw_style_box(Ui.box(Color("#D9C9A2"), 4), r)
	var inner := Rect2(-126, -158, 252, 252)
	draw_rect(inner, Color("#6B5536"))
	if _photo != null:
		draw_texture_rect(_photo, inner, false)
	draw_line(Vector2(-126, -40), Vector2(40, 94), Color(1, 0.95, 0.8, 0.35), 1.4, true)
	for i in 3:
		draw_rect(Rect2(-120, 106 + i * 14.0, [236, 214, 128][i], 5), Color(0.25, 0.18, 0.10, 0.55))
	draw_colored_polygon(PackedVector2Array([Vector2(140, 158), Vector2(140, 122), Vector2(104, 158)]), Color("#B9A67C"))


func _tickets() -> void:
	for i in 2:
		draw_set_transform_matrix(Transform2D(-0.10 + 0.20 * i, Vector2.ONE * size.x / 412.0, 0.0, Vector2(size.x * 0.5 + (i * 2 - 1) * 14.0, size.y * 0.40 + (i * 2 - 1) * 62.0)))
		var r := Rect2(-130, -52, 260, 104)
		_soft(r)
		draw_style_box(Ui.box(Color("#E6CF9A") if i == 0 else Color("#E2C78E"), 6), r)
		for q in 9:
			draw_circle(Vector2(-130, -44 + q * 11), 3.4, Color(0.05, 0.07, 0.14), true, -1.0, true)
			draw_circle(Vector2(130, -44 + q * 11), 3.4, Color(0.05, 0.07, 0.14), true, -1.0, true)
		draw_line(Vector2(56, -44), Vector2(56, 44), Color(0.4, 0.25, 0.12, 0.5), 1.2, true)
		draw_string(Ui.font(), Vector2(-112, -24), "STATE TRIAL  ·  06:00", HORIZONTAL_ALIGNMENT_LEFT, -1, 14, Color("#5A3A1C"))
		draw_string(Ui.font(true), Vector2(-112, 14), "ONE WAY", HORIZONTAL_ALIGNMENT_LEFT, -1, 30, Color("#7A2B1C"))
		draw_string(Ui.font(), Vector2(-112, 38), "Not valid after this day", HORIZONTAL_ALIGNMENT_LEFT, -1, 12, Color("#5A3A1C"))
		draw_string(Ui.font(), Vector2(70, -20), "SEAT", HORIZONTAL_ALIGNMENT_LEFT, -1, 13, Color("#5A3A1C"))
		draw_string(Ui.font(true), Vector2(68, 20), str(14 + i), HORIZONTAL_ALIGNMENT_LEFT, -1, 38, Color("#5A3A1C"))
		if i == 1:
			draw_circle(Vector2(28, -8), 8, Color(0.05, 0.07, 0.14), true, -1.0, true)


func _letter(r: Rect2, paper: Color) -> void:
	draw_style_box(Ui.box(paper, 3), r)
	draw_polyline(PackedVector2Array([r.position, r.position + Vector2(r.size.x * 0.5, r.size.y * 0.52), r.position + Vector2(r.size.x, 0)]), Color(0.35, 0.25, 0.15, 0.35), 1.4, true)


func _letters(n: int) -> void:
	_soft(Rect2(-130, -100, 260, 190))
	for i in n:
		var o := Vector2(5.0 * sin(i * 2.1), 60.0 - i * 13.0)
		_letter(Rect2(Vector2(-126, -62) + o, Vector2(252, 140)), Color("#E9DDBF").darkened(0.05 * (i % 3)).lerp(Color("#CBB48A"), 0.02 * (n - i)))
	var top := Vector2(5.0 * sin((n - 1) * 2.1), 60.0 - (n - 1) * 13.0)
	draw_string(Ui.font(), Vector2(-100, 16) + top, "Rana", HORIZONTAL_ALIGNMENT_LEFT, -1, 26, Color("#2B3557"))
	draw_arc(Vector2(70, -26) + top, 25, 0, TAU, 30, Color(0.55, 0.12, 0.10, 0.75), 2.4, true)
	draw_string(Ui.font(true), Vector2(40, 40) + top, "RETURN", HORIZONTAL_ALIGNMENT_LEFT, -1, 19, Color(0.62, 0.12, 0.10, 0.85))
	for l in [[Vector2(-30, -150), Vector2(-24, 142)], [Vector2(-130, 8), Vector2(130, 14)]]:
		draw_line(l[0], l[1], Color("#C2412E"), 3.4, true)


func _last_letter() -> void:
	var r := Rect2(-134, -92, 268, 176)
	_soft(r)
	_letter(r, Color("#DCE4EA"))
	for i in 17:
		var c: Color = [Color("#B5402F"), Color("#2F5B94")][i % 2]
		for y in [-92.0, 78.0]:
			draw_colored_polygon(PackedVector2Array([Vector2(-134 + i * 16.0, y), Vector2(-124 + i * 16.0, y), Vector2(-128 + i * 16.0, y + 6), Vector2(-134 + i * 16.0, y + 6)]), c)
	draw_rect(Rect2(74, -78, 46, 54), Color("#7FA08A"))
	draw_rect(Rect2(78, -74, 38, 46), Color("#D9E4D4"))
	draw_colored_polygon(PackedVector2Array([Vector2(82, -34), Vector2(94, -58), Vector2(104, -44), Vector2(112, -34)]), Color("#54785F"))
	for i in 3:
		draw_arc(Vector2(64, -40), 18 + i * 6.0, 1.2, 4.6, 18, Color(0.15, 0.17, 0.25, 0.5), 1.6, true)
	draw_string(Ui.font(), Vector2(-104, 34), "Mohan", HORIZONTAL_ALIGNMENT_LEFT, -1, 30, Color("#3A2A55"))
	draw_line(Vector2(-104, 50), Vector2(20, 50), Color("#3A2A55", 0.5), 1.4, true)
	draw_line(Vector2(-104, 64), Vector2(-20, 64), Color("#3A2A55", 0.5), 1.4, true)


func _window() -> void:
	_soft(Rect2(-120, -160, 240, 310))
	draw_rect(Rect2(-120, -160, 240, 310), Color("#6B4630"))
	var cols := [Color("#C2412E"), Color("#E0A72E"), Color("#2F7D78"), Color("#34538F"), Color("#D9774A"), Color("#5E8C4A")]
	for x in 2:
		for y in 3:
			var r := Rect2(-108 + x * 112.0, -148 + y * 98.0, 104, 90)
			draw_rect(r, cols[x * 3 + y] if not (x == 1 and y == 1) else Color(0.03, 0.04, 0.09))
			draw_colored_polygon(PackedVector2Array([r.position, r.position + Vector2(46, 0), r.position + Vector2(0, 60)]), Color(1, 1, 1, 0.16) if not (x == 1 and y == 1) else Color(0, 0, 0, 0))
	var o := Vector2(56, -4)
	for i in 11:
		var a := TAU * i / 11.0
		draw_line(o + Vector2(cos(a), sin(a)) * 16.0, o + Vector2(cos(a + 0.12), sin(a + 0.12)) * (54.0 + 30.0 * absf(sin(i * 3.3))), Color(0.95, 0.97, 1.0, 0.75), 1.5, true)
	for i in 8:
		var a := TAU * i / 8.0 + 0.2
		var p := o + Vector2(cos(a), sin(a)) * 46.0
		draw_colored_polygon(PackedVector2Array([p, p + Vector2(cos(a + 1.0), sin(a + 1.0)) * 18.0, p + Vector2(cos(a - 0.9), sin(a - 0.9)) * 15.0]), Color(cols[4], 0.9))


func _shirt() -> void:
	var c := Color("#F1E9D2")
	_soft(Rect2(-90, -120, 180, 260))
	var body := PackedVector2Array([Vector2(-44, -130), Vector2(-84, -116), Vector2(-146, -44), Vector2(-108, -12), Vector2(-86, -36), Vector2(-86, 146), Vector2(86, 146), Vector2(86, -36), Vector2(108, -12), Vector2(146, -44), Vector2(84, -116), Vector2(44, -130), Vector2(0, -96)])
	draw_colored_polygon(body, c)
	body.append(body[0])
	draw_polyline(body, c.darkened(0.25), 2.0, true)
	draw_colored_polygon(PackedVector2Array([Vector2(-44, -130), Vector2(0, -96), Vector2(-14, -70), Vector2(-56, -112)]), c.darkened(0.06))
	draw_colored_polygon(PackedVector2Array([Vector2(44, -130), Vector2(0, -96), Vector2(14, -70), Vector2(56, -112)]), c.darkened(0.06))
	draw_line(Vector2(0, -96), Vector2(0, 146), c.darkened(0.18), 1.8, true)
	for i in 5:
		draw_circle(Vector2(5, -60 + i * 44.0), 3.4, c.darkened(0.35), true, -1.0, true)
	for q in [[-60, -10, -40, 120], [52, 0, 66, 128], [-22, 20, -30, 130], [28, -30, 34, 70]]:
		draw_line(Vector2(q[0], q[1]), Vector2(q[2], q[3]), c.darkened(0.10), 5.0, true)
	for i in 14:                                                       # mother's new seams
		draw_line(Vector2(-79, -26 + i * 12.0), Vector2(-79, -20 + i * 12.0), Color("#2F5B94"), 2.0, true)
		draw_line(Vector2(79, -26 + i * 12.0), Vector2(79, -20 + i * 12.0), Color("#2F5B94"), 2.0, true)
