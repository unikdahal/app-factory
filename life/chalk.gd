class_name Chalk
## Figures and small signs drawn by a hand with chalk. Every stroke is a list of points in a 10 x 16 box.

const FIGURES := {
	"0": [[5, 0.5, 2, 2, 0.8, 6, 0.9, 11, 2.6, 15, 5.4, 15.6, 8.2, 13.6, 9.2, 9, 8.8, 4, 7, 1.2, 4.6, 0.6]],
	"1": [[2, 3.6, 5.6, 0.6, 5.3, 8, 5.5, 15.6], [2.4, 15.5, 8.6, 15.3]],
	"2": [[1, 3.8, 2.6, 1.2, 5.4, 0.5, 8, 1.8, 8.6, 4.8, 7, 8, 3.8, 11.6, 0.9, 15.2, 5, 15, 9.3, 15.4]],
	"3": [[1.2, 2.4, 4, 0.6, 7.4, 1.3, 8.4, 3.9, 7, 6.6, 4, 7.4, 7.4, 8.2, 9, 11, 7.8, 14.2, 4.6, 15.6, 1, 14.2]],
	"4": [[6.4, 0.6, 3.6, 5.6, 0.7, 10.6, 5, 10.5, 9.5, 10.7], [6.9, 5.6, 6.8, 10.6, 7, 15.7]],
	"5": [[8.6, 0.9, 2.4, 0.8, 2, 4, 1.7, 7, 4.8, 6, 7.8, 7, 9, 10, 8, 13.6, 5, 15.6, 1, 14.4]],
	"6": [[7.8, 0.8, 4.4, 3, 1.6, 7.4, 1, 11.4, 2.6, 14.8, 5.6, 15.5, 8.4, 13.8, 8.9, 10.8, 7, 8.2, 4.2, 8.2, 1.4, 10.6]],
	"7": [[0.8, 1.2, 5, 0.9, 9.2, 1, 6.6, 6, 4.4, 11, 3.6, 15.7]],
	"8": [[5.2, 7.2, 2, 5.4, 1.8, 2.4, 4.4, 0.6, 7.4, 1.4, 8.2, 4, 6, 6.8, 2.4, 9, 0.9, 12, 2.6, 15, 6, 15.6, 8.8, 13.4, 8.6, 10.2, 5.2, 7.2]],
	"9": [[8.6, 5.4, 6.2, 8, 3, 7.6, 1.2, 5, 2, 2, 5, 0.5, 8, 2, 8.7, 5.4, 8.3, 10, 6, 15.6]],
	"W": [[0.4, 1, 2.6, 14.8, 5, 6, 7.4, 14.8, 9.7, 1]],
	".": [[4.2, 8, 5.4, 7.2, 6, 8.4, 5, 9.2, 4.2, 8]],
}


static func width(text: String, h: float) -> float:
	return text.length() * h * 0.78 - h * 0.155


## Draws a number. `grow` from 0 to 1 writes it, like a hand would.
static func write(on: CanvasItem, text: String, at: Vector2, h: float, colour: Color, grow := 1.0, seed_value := 1) -> void:
	var x := at.x
	var k := h / 16.0
	var n := text.length()
	for i in n:
		var part := clampf(grow * n - i, 0.0, 1.0)
		if part <= 0.0:
			return
		var strokes: Array = FIGURES.get(text[i], [])
		var count := strokes.size()
		for s in count:
			var some := clampf(part * count - s, 0.0, 1.0)
			if some > 0.0:
				_stroke(on, strokes[s], Vector2(x, at.y), k, colour, some, seed_value + i * 7 + s)
		x += h * 0.78


static func _stroke(on: CanvasItem, raw: Array, at: Vector2, k: float, colour: Color, some: float, seed_value: int) -> void:
	var pts := PackedVector2Array()
	var n := raw.size() / 2
	for i in n - 1:
		var a := Vector2(raw[i * 2], raw[i * 2 + 1])
		var b := Vector2(raw[i * 2 + 2], raw[i * 2 + 3])
		var pre := Vector2(raw[maxi(i - 1, 0) * 2], raw[maxi(i - 1, 0) * 2 + 1])
		var q := mini(i + 2, n - 1)
		var post := Vector2(raw[q * 2], raw[q * 2 + 1])
		for j in 5:
			pts.append(a.cubic_interpolate(b, pre, post, j / 5.0))
	pts.append(Vector2(raw[n * 2 - 2], raw[n * 2 - 1]))
	var last := int(ceilf((pts.size() - 1) * some))
	var line := PackedVector2Array()
	for i in last + 1:
		var wob := Vector2(sin(i * 2.1 + seed_value), cos(i * 1.7 + seed_value * 2.0)) * 0.10
		line.append(at + (pts[i] + wob) * k)
	if line.size() < 2:
		return
	# A soft wide stroke, a hard one on top, and grains that are missing.
	on.draw_polyline(line, Color(colour, colour.a * 0.30), k * 2.5, true)
	on.draw_polyline(line, colour, k * 1.55, true)
	on.draw_circle(line[0], k * 0.75, colour)
	on.draw_circle(line[line.size() - 1], k * 0.75, colour)
	for i in range(1, line.size() - 1, 2):
		var off := Vector2(sin(i * 5.3 + seed_value * 1.3), cos(i * 3.1 + seed_value)) * k * 0.55
		on.draw_circle(line[i] + off, k * 0.17, Color(0.55, 0.28, 0.22, 0.55))
