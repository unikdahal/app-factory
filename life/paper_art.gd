class_name PaperArt
extends Control
## What is printed and written on the things of the story: a photo, tickets, letters, a shirt. It is drawn once into a small picture,
## and that picture lies on a real, bent, lit piece of paper or cloth. See Insert.

var what := ""
var photo: Texture2D

## Size of each thing in units of the drawing, with its middle at zero.
const SIZE := {"photo": Vector2(280, 330), "ticket0": Vector2(260, 104), "ticket1": Vector2(260, 104), "rana": Vector2(255, 165), "letter12": Vector2(268, 176), "shirt": Vector2(300, 290), "shirt14": Vector2(300, 290),
	"sheet16": Vector2(300, 400), "sheet10": Vector2(300, 400), "sheet11": Vector2(300, 400), "sheet7": Vector2(300, 400), "sheet_gone": Vector2(300, 400), "sheet3": Vector2(300, 400), "sheet2": Vector2(300, 400), "sheet_ink": Vector2(300, 400),
	"page16": Vector2(280, 360), "page0": Vector2(280, 360), "page301": Vector2(280, 360), "boxes301": Vector2(280, 360), "eleven": Vector2(280, 340), "busstop": Vector2(300, 220), "good": Vector2(280, 370), "list30": Vector2(300, 420),
	"board98": Vector2(400, 300), "label14": Vector2(100, 74)}


func _draw() -> void:
	draw_set_transform(size * 0.5, 0.0, Vector2.ONE * size.x / SIZE[what].x)
	match what:
		"photo": _picture()
		"ticket0": _ticket(0)
		"ticket1": _ticket(1)
		"letter12": _last_letter()
		"rana": _returned()
		"shirt": _shirt()
		"shirt14": _shirt14()
		"page16", "page0", "page301": _page_of_the_coach()
		"boxes301": _ashas_boxes()
		"eleven": _eleven_lines()
		"busstop": _bus_stop()
		"good": _good()
		"list30": _thirty()
		"board98": _board()
		"label14": _label()
		_: _sheet()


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


# ---- chapter 2: paper, pencil, ink

const INK := Color("#1B3C86")
const PENCIL := Color(0.24, 0.24, 0.27, 0.72)
const NAMES := ["Neel", "Dev", "Karan", "Milo", "Anton", "Isaac", "Leo", "Sam", "Jonas", "Timo", "Ravi"]


## The name the player has given himself. Nobody has told us another one.
static func my_name() -> String:
	var n := String(Store.fetch("name", ""))
	return "" if n.begins_with("Player ") else n


## Your line on a sheet: your name, or, if you never told it, a name one cannot quite read.
static func my_line(on: CanvasItem, at: Vector2, px: int, ink: Color, wide := 90.0) -> void:
	var n := my_name()
	if n != "":
		var f := Ui.hand()
		on.draw_string(f, at, n, HORIZONTAL_ALIGNMENT_LEFT, -1, Ui.fit(f, n, wide, px), ink)
		return
	var p := PackedVector2Array()
	var l := minf(wide, px * 4.0)
	for i in 90:
		var u := i / 89.0
		var tall := px * (0.62 if u < 0.13 else 0.26 + 0.16 * sin(u * 23.0) * sin(u * 9.0))
		p.append(at + Vector2(l * u + px * 0.10 * sin(u * 62.0), -px * 0.17 - tall * (0.5 + 0.5 * sin(u * 62.0 + 1.0)) * (1.0 - 0.45 * u)))
	on.draw_polyline(p, ink, maxf(1.1, px * 0.062), true)


func _paper(r: Rect2, c: Color, lines := 0.0, first := 0.0) -> void:
	draw_rect(r, c)
	for i in 26:                                                    # paper is never quite even
		var q := Vector2(sin(i * 12.99) * 0.5, sin(i * 78.23 + 1.0) * 0.5) * r.size
		draw_circle(r.get_center() + q, 14.0 + 12.0 * absf(sin(i * 3.1)), Color(0.45, 0.33, 0.18, 0.022), true, -1.0, true)
	if lines > 0.0:
		var y := r.position.y + first
		while y < r.end.y - 8.0:
			draw_line(Vector2(r.position.x, y), Vector2(r.end.x, y), Color(0.30, 0.45, 0.72, 0.30), 1.0, true)
			y += lines


## Written by a hand: never quite straight, and a pencil leaves two lines beside each other.
func _write(t: String, at: Vector2, px: int, ink: Color, lean := 0.0, font_ := "coach", times := 1) -> void:
	var f := Ui.hand(font_)
	var k: float = size.x / SIZE[what].x
	for i in times:
		draw_set_transform(size * 0.5 + (at + Vector2(0.5, 0.35) * i) * k, lean, Vector2.ONE * k)
		draw_string(f, Vector2(), t, HORIZONTAL_ALIGNMENT_LEFT, -1, px, ink)
	draw_set_transform(size * 0.5, 0.0, Vector2.ONE * k)


## Thursday's sheet: eleven numbers, eleven names. `mine`: your number, and how it is written.
func _sheet() -> void:
	var r := Rect2(-150, -200, 300, 400)
	_paper(r, Color("#ECE4D0"), 28.0, 74.0)
	draw_line(Vector2(-98, -200), Vector2(-98, 200), Color(0.75, 0.25, 0.22, 0.35), 1.2, true)
	draw_line(Vector2(-150, 4), Vector2(150, 7), Color(0.35, 0.28, 0.18, 0.16), 2.0, true)      # where it was folded
	_write({"sheet16": "Thursday", "sheet_ink": "Thursday.  Last one"}.get(what, "Thursday"), Vector2(-88, -152), 27, INK, -0.02, "bold")
	var me: int = {"sheet16": 0, "sheet10": 10, "sheet11": 11, "sheet7": 7, "sheet_gone": 0, "sheet3": 3, "sheet2": 2, "sheet_ink": 2}[what]
	var omi: int = {"sheet16": 11, "sheet10": 11, "sheet_gone": 11, "sheet3": 8, "sheet2": 8, "sheet_ink": 8}.get(what, 0)
	var n := 0
	for i in range(1, 12):
		var y := -126.0 + 28.0 * (i - 1) + 22.0
		var pencil: bool = i == omi or i == me
		var ink := PENCIL if pencil else INK
		var lean := 0.012 * sin(i * 2.7)
		_write("%d." % i, Vector2(-140 if i < 10 else -146, y), 23, ink if what != "sheet_ink" or i != 2 else INK, lean)
		if i == me:
			var at := Vector2(-84, y)
			if what == "sheet_ink":
				my_line(self, at, 24, Color(PENCIL, 0.4), 170.0)
				my_line(self, at + Vector2(0.6, -0.4), 24, Color("#16409F"), 170.0)
				my_line(self, at + Vector2(1.0, -0.2), 24, Color("#16409F", 0.6), 170.0)
			else:
				my_line(self, at, 24, PENCIL, 170.0)
				if what == "sheet7":
					my_line(self, at + Vector2(0.9, -0.5), 24, Color(PENCIL, 0.8), 170.0)
			continue
		if i == omi:
			_write("Omi", Vector2(-84, y), 24, PENCIL, lean)
			continue
		if what == "sheet_gone" and i == 6:
			# Here something was rubbed out. If you hold it to the light, you can still read it.
			draw_circle(Vector2(-40, y - 8), 26, Color(0.62, 0.60, 0.56, 0.16), true, -1.0, true)
			draw_circle(Vector2(0, y - 7), 22, Color(0.62, 0.60, 0.56, 0.13), true, -1.0, true)
			my_line(self, Vector2(-84, y), 24, Color(0.3, 0.3, 0.33, 0.13), 170.0)
		_write(NAMES[n], Vector2(-84 + 2.0 * sin(i * 5.1), y), 24, INK, lean)
		n += 1


## The coach's own book: one page for each of them.
func _page_of_the_coach() -> void:
	var r := Rect2(-140, -180, 280, 360)
	_paper(r, Color("#E8E0CB"), 26.0, 66.0)
	draw_line(Vector2(-96, -180), Vector2(-96, 180), Color(0.75, 0.25, 0.22, 0.35), 1.2, true)
	for i in 6:
		draw_circle(Vector2(-126, -150 + i * 60.0), 5.0, Color(0.10, 0.08, 0.06, 0.55), true, -1.0, true)
	if what == "page16":
		_write("16.", Vector2(-84, -88), 50, Color(PENCIL, 0.62), -0.03)
		my_line(self, Vector2(-4, -92), 27, Color(PENCIL, 0.42), 124.0)
		return
	my_line(self, Vector2(-84, -128), 27, PENCIL, 150.0)
	_write("River School", Vector2(-84, -92), 21, INK, 0.01)
	_write("0.", Vector2(-84, -40), 38, INK, -0.02)
	_write("not out.", Vector2(-26, -40), 38, INK, -0.02)
	if what == "page301":
		_write("Hill School", Vector2(-84, -6), 19, Color(INK, 0.75))
		for x: Array in [["3", 30.0], ["0", 66.0], ["1", 102.0]]:
			_write(x[0], Vector2(-70, x[1]), 40, INK, 0.02)
			draw_line(Vector2(-30, x[1] - 12.0), Vector2(110, x[1] - 11.0), Color(INK, 0.35), 1.4, true)


func _ashas_boxes() -> void:
	_paper(Rect2(-140, -180, 280, 360), Color("#EFE7D2"), 24.0, 40.0)
	var ink := Color("#5A2E78")
	_write("Things Tuesday can't do", Vector2(-124, -146), 23, ink, 0.0, "bold")
	for i in 4:
		_write(["1. write letters", "2. lie", "3. whistle", "4. be bad at something and say so"][i], Vector2(-118, -112 + i * 24.0), 17, ink)
	draw_line(Vector2(-124, 2), Vector2(124, 2), Color(ink, 0.5), 1.4, true)
	for i in 3:
		var b := Rect2(-118 + i * 82.0, 40, 72, 78)
		for k in 2:
			draw_rect(b.grow(-k * 1.4), ink, false, 1.8)
		_write(["3", "0", "1"][i], b.position + Vector2(24, 56), 40, PENCIL)


func _eleven_lines() -> void:
	_paper(Rect2(-140, -170, 280, 340), Color("#E9E2D0"), 26.0, 34.0)
	var ink := Color("#2A2A30")
	var t := ["It's flat here. There are no walls.", "I bowl against the gate of the", "factory. They have a team of", "", "grown men. They laughed. Now they", "", "keep a chair for me at lunch.", "My father watched.", "", "The lamp still works.", ""]
	for i in 11:
		var y := -142.0 + i * 26.0
		if t[i] != "":
			_write(t[i], Vector2(-126, y), 18, ink, 0.008 * sin(i * 3.0))
			continue
		var p := PackedVector2Array()                               # four lines nobody will ever read
		for k in 70:
			p.append(Vector2(-126 + k * [3.2, 2.5, 2.9, 1.6][(i / 2) % 4], y - 6.0 + 6.5 * sin(k * 1.7 + i)))
		draw_polyline(p, ink, 2.6, true)
		draw_line(p[0] + Vector2(-3, 1), p[-1] + Vector2(4, -1), ink, 3.0, true)
	draw_circle(Vector2(104, 138), 13, Color(0.35, 0.22, 0.14, 0.38), true, -1.0, true)      # his thumb
	for i in 5:
		draw_arc(Vector2(104, 141), 3.0 + i * 2.3, PI * 1.05, PI * 1.95, 12, Color(0.93, 0.89, 0.80, 0.6), 1.0, true)


func _bus_stop() -> void:
	_paper(Rect2(-150, -110, 300, 220), Color("#EFE8D4"), 22.0, 22.0)
	var ink := Color("#23439A")
	draw_polyline(PackedVector2Array([Vector2(-140, 70), Vector2(-60, 66), Vector2(20, 71), Vector2(140, 67)]), ink, 2.4, true)
	draw_line(Vector2(-20, 68), Vector2(-22, -40), ink, 3.0, true)
	draw_rect(Rect2(-46, -72, 50, 34), ink, false, 2.6)
	_write("BUS", Vector2(-40, -47), 22, ink, -0.05, "bold")
	# One very small person, with a cap that is too big.
	draw_arc(Vector2(26, 38), 6.5, 0, TAU, 20, ink, 2.2, true)
	draw_line(Vector2(18, 33), Vector2(38, 34), ink, 2.6, true)
	for l: Array in [[26, 45, 26, 58], [26, 58, 20, 68], [26, 58, 32, 68], [26, 49, 18, 55], [26, 49, 36, 42]]:
		draw_line(Vector2(l[0], l[1]), Vector2(l[2], l[3]), ink, 2.2, true)
	_write("me", Vector2(42, 60), 17, ink)
	draw_line(Vector2(66, 54), Vector2(44, 48), ink, 1.6, true)
	for c: Array in [[80, -70, 13], [94, -74, 16], [110, -68, 12]]:
		draw_arc(Vector2(c[0], c[1]), c[2], PI, TAU, 14, ink, 1.8, true)
	for g in 5:                                                     # there was rice in it
		draw_circle(Vector2(-120 + g * 13.0, 92 - 5.0 * sin(g * 2.0)), 2.6, Color("#FBF7EA"), true, -1.0, true)
	_write("p. 8", Vector2(112, 100), 15, Color(ink, 0.7))


func _good() -> void:
	_paper(Rect2(-140, -185, 280, 370), Color("#F1EEE6"))
	var ink := Color("#20242E")
	_write("Good.", Vector2(-62, -60), 50, ink, -0.03, "bold")
	draw_line(Vector2(-140, -8), Vector2(140, -6), Color(0.3, 0.3, 0.3, 0.10), 2.0, true)
	_write("Me, too. In the elevator.", Vector2(-96, 164), 17, ink, 0.01, "thin")


func _thirty() -> void:
	_paper(Rect2(-150, -210, 300, 420), Color("#F0EEE8"))
	var f := Ui.font()
	draw_string(Ui.font(true), Vector2(-134, -176), "DISTRICT.  TRAINING CAMP", HORIZONTAL_ALIGNMENT_LEFT, -1, 20, Color("#202024"))
	draw_line(Vector2(-134, -168), Vector2(134, -168), Color("#202024"), 1.4, true)
	var first := ["T. Tej", "Alvar", "Bruno", "Cem", "Dario", "Emil", "Farid", "Gil", "Hugo", "Ivo", "Jan", "Kofi", "Luca", "Marek", "Nils", "Otto", "Pavel", "Quim", "Ruben", "Sandro", "Taro", "Ugo", "Viktor", "Wim", "Xaver", "Yann", "Zeno", "Adil", "Boris", ""]
	for i in 30:
		var at := Vector2(-134 + 140.0 * (i / 15), -146.0 + 19.4 * (i % 15))
		draw_string(f, at, "%d." % (i + 1), HORIZONTAL_ALIGNMENT_RIGHT, 24, 14, Color("#35353A"))
		if i < 29:
			draw_string(f, at + Vector2(32, 0), first[i], HORIZONTAL_ALIGNMENT_LEFT, -1, 14, Color("#35353A"))
		else:
			my_line(self, at + Vector2(32, 1), 17, Color("#202024"), 88.0)
	draw_line(Vector2(-134, 156), Vector2(134, 156), Color("#B23A30"), 1.2, true)
	draw_string(f, Vector2(-134, 178), "On the first evening fifteen go home.", HORIZONTAL_ALIGNMENT_LEFT, -1, 16, Color("#B23A30"))
	draw_set_transform(size * 0.5 + Vector2(92, 118) * size.x / 300.0, -0.25, Vector2.ONE * size.x / 300.0)
	draw_arc(Vector2(), 30, 0, TAU, 40, Color(0.18, 0.26, 0.55, 0.55), 2.4, true)
	draw_arc(Vector2(), 23, 0, TAU, 40, Color(0.18, 0.26, 0.55, 0.40), 1.4, true)
	draw_string(Ui.font(true), Vector2(-19, 5), "DISTRICT", HORIZONTAL_ALIGNMENT_LEFT, -1, 12, Color(0.18, 0.26, 0.55, 0.6))
	draw_set_transform(size * 0.5, 0.0, Vector2.ONE * size.x / 300.0)


## The black board beside the ground, numbers of chalk.
func _board() -> void:
	draw_rect(Rect2(-200, -150, 400, 300), Color("#5B4330"))
	draw_rect(Rect2(-184, -134, 368, 268), Color("#17211E"))
	for i in 14:
		draw_line(Vector2(-180, -128 + i * 20.0 + 7.0 * sin(i * 4.0)), Vector2(180, -120 + i * 20.0), Color(1, 1, 1, 0.016), 13.0, true)
	var chalk := Color(0.93, 0.93, 0.88, 0.92)
	_write("RIVER SCHOOL", Vector2(-166, -88), 26, chalk, -0.01, "bold")
	_write("98", Vector2(84, -84), 44, chalk, 0.0, "bold")
	draw_line(Vector2(-166, -64), Vector2(166, -62), Color(chalk, 0.6), 2.0, true)
	_write("WE", Vector2(-166, -22), 26, chalk, 0.0, "bold")
	_write("75", Vector2(84, -14), 44, chalk, 0.0, "bold")
	_write("14", Vector2(-120, 46), 32, chalk)
	_write("26", Vector2(-30, 46), 32, Color("#F2CF6A"))
	_write("not out", Vector2(24, 44), 22, Color(chalk, 0.8))
	_write("to win", Vector2(-166, 108), 26, chalk)
	_write("24", Vector2(-60, 112), 48, Color("#F2CF6A"), 0.02, "bold")
	_write("balls 21", Vector2(56, 108), 24, Color(chalk, 0.85))


func _label() -> void:
	_paper(Rect2(-50, -37, 100, 74), Color("#F1EBDA"))
	draw_rect(Rect2(-47, -34, 94, 68), Color(0.45, 0.35, 0.22, 0.35), false, 1.2)
	_write("14", Vector2(-22, 0), 36, Color("#20242E"), 0.0, "bold")
	_write("Tuesday", Vector2(-32, 25), 20, Color("#20242E"), 0.0)


## White, stiff, with a number. Somebody has tried to fold it, and then given up.
func _shirt14() -> void:
	_shirt()
	var c := Color("#F1E9D2")
	for q: Array in [[-86, -10, 86, -4], [-86, 62, 86, 56], [-34, -96, -30, 146], [38, -96, 34, 146], [-60, 20, 20, 40], [-20, 96, 70, 84]]:
		draw_line(Vector2(q[0], q[1]), Vector2(q[2], q[3]), c.darkened(0.14), 3.0, true)
		draw_line(Vector2(q[0], q[1] + 3.0), Vector2(q[2], q[3] + 3.0), c.lightened(0.5), 2.0, true)
	draw_string(Ui.font(true), Vector2(-52, 74), "14", HORIZONTAL_ALIGNMENT_LEFT, -1, 124, Color("#1C2540"))
	for x: float in [-79.0, 79.0]:
		draw_line(Vector2(x, -26), Vector2(x, 146), c.darkened(0.06), 4.0, true)
