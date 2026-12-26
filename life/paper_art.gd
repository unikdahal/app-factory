class_name PaperArt
extends Control
## What is printed and written on the things of the story: a photo, tickets, letters, a shirt. It is drawn once into a small picture,
## and that picture lies on a real, bent, lit piece of paper or cloth. See Insert.

var what := ""
var photo: Texture2D

## Size of each thing in units of the drawing, with its middle at zero.
const SIZE := {"photo": Vector2(280, 330), "ticket0": Vector2(260, 104), "ticket1": Vector2(260, 104), "rana": Vector2(255, 165), "letter12": Vector2(268, 176), "shirt": Vector2(300, 290)}


func _draw() -> void:
	draw_set_transform(size * 0.5, 0.0, Vector2.ONE * size.x / SIZE[what].x)
	match what:
		"photo": _picture()
		"ticket0": _ticket(0)
		"ticket1": _ticket(1)
		"letter12": _last_letter()
		"rana": _returned()
		"shirt": _shirt()


func _soft(_r: Rect2, _grow := 14.0) -> void:
	pass


func _picture() -> void:
	var r := Rect2(-140, -165, 280, 330)
	_soft(r)
	draw_rect(r, Color("#D9C9A2"))
	var inner := Rect2(-126, -151, 252, 252)
	draw_rect(inner, Color("#6B5536"))
	if photo != null:
		draw_texture_rect(photo, inner, false)
	draw_line(Vector2(-126, -40), Vector2(40, 94), Color(1, 0.95, 0.8, 0.35), 1.4, true)
	for i in 3:
		draw_rect(Rect2(-120, 113 + i * 14.0, [236, 214, 128][i], 5), Color(0.25, 0.18, 0.10, 0.55))
	draw_colored_polygon(PackedVector2Array([Vector2(140, 165), Vector2(140, 129), Vector2(104, 165)]), Color("#B9A67C"))


func _ticket(i: int) -> void:
	var r := Rect2(-130, -52, 260, 104)
	var edge := PackedVector2Array()
	# The edges left and right are torn from a roll.
	for q in 10:
		edge.append(Vector2(-130 + (3.4 if q % 2 == 0 else 0.0), -52 + q * 11.5))
	for q in 10:
		edge.append(Vector2(130 - (3.4 if q % 2 == 0 else 0.0), 52 - q * 11.5))
	draw_colored_polygon(edge, Color("#E6CF9A") if i == 0 else Color("#E2C78E"))
	draw_line(Vector2(52, -46), Vector2(52, 46), Color(0.4, 0.25, 0.12, 0.5), 1.2, true)
	var ink := Color("#5A3A1C")
	draw_string(Ui.font(true), Vector2(-116, -27), "STATE TRIAL  ·  06:00", HORIZONTAL_ALIGNMENT_LEFT, -1, 18, ink)
	draw_string(Ui.font(true), Vector2(-116, 10), "ONE WAY", HORIZONTAL_ALIGNMENT_LEFT, -1, 34, Color("#7A2B1C"))
	draw_string(Ui.font(true), Vector2(-116, 37), "Not valid after this day", HORIZONTAL_ALIGNMENT_LEFT, -1, 19, ink)
	draw_string(Ui.font(true), Vector2(66, -22), "SEAT", HORIZONTAL_ALIGNMENT_LEFT, -1, 20, ink)
	draw_string(Ui.font(true), Vector2(66, 26), str(14 + i), HORIZONTAL_ALIGNMENT_LEFT, -1, 48, ink)
	if i == 1:
		draw_arc(Vector2(28, -2), 8, 0, TAU, 20, Color(0.3, 0.18, 0.08), 3.0, true)
		draw_circle(Vector2(28, -2), 7, Color(0.10, 0.07, 0.05), true, -1.0, true)


## The uppermost of eleven: written to Rana, and sent back.
func _returned() -> void:
	draw_polyline(PackedVector2Array([Vector2(-127, -82), Vector2(0, 4), Vector2(127, -82)]), Color(0.35, 0.25, 0.15, 0.30), 1.6, true)
	draw_string(Ui.font(), Vector2(-112, 62), "Rana", HORIZONTAL_ALIGNMENT_LEFT, -1, 40, Color("#2B3557"))
	draw_arc(Vector2(76, -34), 27, 0, TAU, 30, Color(0.55, 0.12, 0.10, 0.75), 2.6, true)
	draw_arc(Vector2(76, -34), 19, 0, TAU, 30, Color(0.55, 0.12, 0.10, 0.45), 1.6, true)
	draw_set_transform(size * 0.5 + Vector2(20, 26) * size.x / 255.0, -0.10, Vector2.ONE * size.x / 255.0)
	draw_string(Ui.font(true), Vector2(0, 30), "RETURN", HORIZONTAL_ALIGNMENT_LEFT, -1, 28, Color(0.66, 0.12, 0.10, 0.88))
	draw_rect(Rect2(-6, 6, 90, 30), Color(0.66, 0.12, 0.10, 0.75), false, 2.4)


func _last_letter() -> void:
	var r := Rect2(-134, -88, 268, 176)
	_soft(r)
	draw_rect(r, Color("#DCE4EA"))
	draw_polyline(PackedVector2Array([r.position, r.position + Vector2(r.size.x * 0.5, r.size.y * 0.52), r.position + Vector2(r.size.x, 0)]), Color(0.35, 0.25, 0.15, 0.35), 1.4, true)
	for i in 17:
		var c: Color = [Color("#B5402F"), Color("#2F5B94")][i % 2]
		for y in [-88.0, 82.0]:
			draw_colored_polygon(PackedVector2Array([Vector2(-134 + i * 16.0, y), Vector2(-124 + i * 16.0, y), Vector2(-128 + i * 16.0, y + 6), Vector2(-134 + i * 16.0, y + 6)]), c)
	draw_rect(Rect2(74, -78, 46, 54), Color("#7FA08A"))
	draw_rect(Rect2(78, -74, 38, 46), Color("#D9E4D4"))
	draw_colored_polygon(PackedVector2Array([Vector2(82, -34), Vector2(94, -58), Vector2(104, -44), Vector2(112, -34)]), Color("#54785F"))
	for i in 3:
		draw_arc(Vector2(64, -40), 18 + i * 6.0, 1.2, 4.6, 18, Color(0.15, 0.17, 0.25, 0.5), 1.6, true)
	draw_string(Ui.font(), Vector2(-104, 34), "Mohan", HORIZONTAL_ALIGNMENT_LEFT, -1, 30, Color("#3A2A55"))
	draw_line(Vector2(-104, 50), Vector2(20, 50), Color("#3A2A55", 0.5), 1.4, true)
	draw_line(Vector2(-104, 64), Vector2(-20, 64), Color("#3A2A55", 0.5), 1.4, true)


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
