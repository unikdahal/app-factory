class_name Draw
extends Control
## Small pictures that are drawn, not loaded: sharp at every size.

var what := ""
var colour := Color.WHITE
var part := 1.0


static func icon(name_: String, px := 24.0, c := Color.WHITE) -> Draw:
	var d := Draw.new()
	d.what = name_
	d.colour = c
	d.custom_minimum_size = Vector2(px, px)
	d.size = Vector2(px, px)
	d.mouse_filter = Control.MOUSE_FILTER_IGNORE
	return d


func _draw() -> void:
	paint(self, what, size * 0.5, minf(size.x, size.y) * 0.5, colour, part)


static func star(c: Vector2, r: float) -> PackedVector2Array:
	var p := PackedVector2Array()
	for i in 10:
		var a := -PI * 0.5 + i * PI / 5.0
		p.append(c + Vector2(cos(a), sin(a)) * (r if i % 2 == 0 else r * 0.46))
	return p


static func paint(on: CanvasItem, what: String, c: Vector2, r: float, col: Color, part := 1.0) -> void:
	var w := maxf(1.6, r * 0.17)
	match what:
		"coin":
			on.draw_circle(c + Vector2(0, r * 0.09), r * 0.94, Color("#A9680C"), true, -1.0, true)
			on.draw_circle(c, r * 0.92, Color("#FFC936"), true, -1.0, true)
			on.draw_arc(c, r * 0.68, 0, TAU, 32, Color("#D98F12"), r * 0.13, true)
			on.draw_arc(c, r * 0.80, PI * 1.05, PI * 1.55, 12, Color("#FFF0B0"), r * 0.10, true)
			on.draw_line(c + Vector2(r * 0.20, -r * 0.34), c + Vector2(-r * 0.16, r * 0.36), Color("#B8740E"), r * 0.22, true)
		"star", "star_off":
			on.draw_colored_polygon(star(c + Vector2(0, r * 0.10), r), Color("#A9680C") if what == "star" else Color(0, 0, 0, 0.35))
			on.draw_colored_polygon(star(c, r), Color("#FFC936") if what == "star" else Color("#3A4C74"))
			if what == "star":
				on.draw_colored_polygon(star(c + Vector2(-r * 0.05, -r * 0.08), r * 0.55), Color("#FFE48A"))
		"bat":
			on.draw_set_transform(c, PI * 0.22)
			on.draw_line(Vector2(0, -r), Vector2(0, -r * 0.35), col, r * 0.24, true)
			on.draw_style_box(Ui.box(col, r * 0.16), Rect2(-r * 0.27, -r * 0.42, r * 0.54, r * 1.42))
			on.draw_set_transform(Vector2())
			on.draw_circle(c + Vector2(r * 0.62, -r * 0.42), r * 0.24, col, true, -1.0, true)
		"train", "power":
			on.draw_colored_polygon(PackedVector2Array([c + Vector2(r * 0.22, -r), c + Vector2(-r * 0.62, r * 0.14), c + Vector2(-r * 0.06, r * 0.14), c + Vector2(-r * 0.22, r), c + Vector2(r * 0.62, -r * 0.20), c + Vector2(r * 0.04, -r * 0.20)]), col)
		"timing":
			on.draw_arc(c, r * 0.82, 0, TAU, 40, col, w, true)
			on.draw_polyline(PackedVector2Array([c + Vector2(0, -r * 0.50), c, c + Vector2(r * 0.36, r * 0.20)]), col, w, true)
		"placing", "goals":
			for k in [0.86, 0.48]:
				on.draw_arc(c, r * k, 0, TAU, 40, col, w, true)
			on.draw_circle(c, r * 0.18, col, true, -1.0, true)
		"home":
			on.draw_colored_polygon(PackedVector2Array([c + Vector2(0, -r * 0.92), c + Vector2(r * 0.96, -r * 0.06), c + Vector2(-r * 0.96, -r * 0.06)]), col)
			on.draw_rect(Rect2(c + Vector2(-r * 0.64, -r * 0.06), Vector2(r * 0.46, r * 0.90)), col)
			on.draw_rect(Rect2(c + Vector2(r * 0.18, -r * 0.06), Vector2(r * 0.46, r * 0.90)), col)
			on.draw_rect(Rect2(c + Vector2(-r * 0.20, -r * 0.06), Vector2(r * 0.40, r * 0.30)), col)
		"map":
			on.draw_polyline(PackedVector2Array([c + Vector2(-r * 0.7, r * 0.75), c + Vector2(-r * 0.1, r * 0.35), c + Vector2(-r * 0.4, -r * 0.1), c + Vector2(r * 0.5, -r * 0.45)]), Color(col, 0.7), w, true)
			for q in [Vector2(-0.7, 0.75), Vector2(-0.4, -0.1), Vector2(0.5, -0.45)]:
				on.draw_circle(c + q * r, r * 0.24, col, true, -1.0, true)
		"book":
			on.draw_style_box(Ui.box(col, r * 0.12), Rect2(c + Vector2(-r * 0.78, -r * 0.86), Vector2(r * 1.56, r * 1.72)))
			for i in 3:
				on.draw_line(c + Vector2(-r * 0.30, (-0.42 + i * 0.38) * r), c + Vector2(r * 0.52, (-0.42 + i * 0.38) * r), Color(Ui.DEEP, 0.85), w * 0.8, true)
			on.draw_line(c + Vector2(-r * 0.52, -r * 0.86), c + Vector2(-r * 0.52, r * 0.86), Color(Ui.DEEP, 0.85), w * 0.7, true)
		"heart":
			var p := PackedVector2Array()
			for i in 28:
				var t := TAU * i / 28.0
				p.append(c + Vector2(pow(sin(t), 3.0) * 1.05, -(13.0 * cos(t) - 5.0 * cos(2.0 * t) - 2.0 * cos(3.0 * t) - cos(4.0 * t)) / 15.5) * r)
			on.draw_colored_polygon(p, col)
			p.append(p[0])
			on.draw_polyline(p, col, 1.0, true)
		"lock":
			on.draw_arc(c + Vector2(0, -r * 0.22), r * 0.42, PI, TAU, 20, col, w * 1.2, true)
			on.draw_style_box(Ui.box(col, r * 0.18), Rect2(c + Vector2(-r * 0.68, -r * 0.18), Vector2(r * 1.36, r * 1.02)))
		"tick":
			on.draw_polyline(PackedVector2Array([c + Vector2(-r * 0.62, r * 0.04), c + Vector2(-r * 0.16, r * 0.50), c + Vector2(r * 0.66, -r * 0.46)]), col, w * 1.7, true)
		"cup":
			# A cup with two ears on a foot.
			on.draw_colored_polygon(PackedVector2Array([c + Vector2(-r * 0.62, -r * 0.92), c + Vector2(r * 0.62, -r * 0.92), c + Vector2(r * 0.54, -r * 0.20), c + Vector2(r * 0.30, r * 0.18), c + Vector2(-r * 0.30, r * 0.18), c + Vector2(-r * 0.54, -r * 0.20)]), col)
			for m in [-1.0, 1.0]:
				on.draw_arc(c + Vector2(m * r * 0.62, -r * 0.48), r * 0.30, -PI * 0.5 if m > 0.0 else PI * 0.5, PI * 0.5 if m > 0.0 else PI * 1.5, 14, col, r * 0.15, true)
			on.draw_line(c + Vector2(0, r * 0.12), c + Vector2(0, r * 0.62), col, r * 0.24, true)
			on.draw_line(c + Vector2(-r * 0.48, r * 0.80), c + Vector2(r * 0.48, r * 0.80), col, r * 0.34, true)
		"medal":
			# A ribbon and a coin with a star.
			for m in [-1.0, 1.0]:
				on.draw_line(c + Vector2(m * r * 0.52, -r), c + Vector2(m * r * 0.12, -r * 0.05), col.darkened(0.35), r * 0.34, true)
			on.draw_circle(c + Vector2(0, r * 0.32), r * 0.66, col, true, -1.0, true)
			on.draw_arc(c + Vector2(0, r * 0.32), r * 0.50, 0, TAU, 28, col.darkened(0.28), r * 0.09, true)
			var pts := PackedVector2Array()
			for q in 10:
				var a := -PI * 0.5 + q * PI / 5.0
				pts.append(c + Vector2(0, r * 0.32) + Vector2(cos(a), sin(a)) * r * (0.34 if q % 2 == 0 else 0.15))
			on.draw_colored_polygon(pts, col.lightened(0.55))
		"flame":
			var knots: Array = [Vector2(0.06, -1.05), Vector2(0.20, -0.62), Vector2(0.58, -0.30), Vector2(0.74, 0.18), Vector2(0.60, 0.62), Vector2(0.26, 0.90), Vector2(-0.22, 0.92), Vector2(-0.60, 0.64), Vector2(-0.72, 0.20), Vector2(-0.56, -0.18), Vector2(-0.34, -0.44), Vector2(-0.26, -0.06), Vector2(-0.10, -0.34), Vector2(-0.12, -0.72)]
			# A smooth line through the knots; only the tip stays a tip.
			var p := PackedVector2Array()
			var n := knots.size()
			for i in n:
				var a: Vector2 = knots[i]
				var b: Vector2 = knots[(i + 1) % n]
				var before: Vector2 = knots[(i - 1 + n) % n] if i != 0 else a * 2.0 - b
				var after: Vector2 = knots[(i + 2) % n] if i != n - 1 else b * 2.0 - a
				for q in 6:
					p.append(c + a.cubic_interpolate(b, before, after, q / 6.0) * r)
			on.draw_colored_polygon(p, col)
			p.append(p[0])
			on.draw_polyline(p, col, 1.2, true)
		"gear":
			var p := PackedVector2Array()
			for i in 32:
				var u := TAU * i / 32.0
				p.append(c + Vector2(cos(u), sin(u)) * r * (1.0 if i % 4 in [0, 1] else 0.74))
			on.draw_colored_polygon(p, col)
			on.draw_circle(c, r * 0.32, Color("#22343A") if col.get_luminance() > 0.5 else Color.WHITE, true, -1.0, true)
		"stumps_off":
			# Knocked over: one still stands, one leans, one lies.
			on.draw_line(c + Vector2(-r * 0.50, -r * 0.40), c + Vector2(-r * 0.30, r * 0.82), col, w * 1.2, true)
			on.draw_line(c + Vector2(r * 0.62, -r * 0.30), c + Vector2(r * 0.02, r * 0.82), col, w * 1.2, true)
			on.draw_line(c + Vector2(-r * 0.70, r * 0.86), c + Vector2(r * 0.70, r * 0.80), col, w * 1.2, true)
		"ball":
			on.draw_circle(c, r * 0.80, col, true, -1.0, true)
			on.draw_arc(c + Vector2(-r * 0.95, 0), r * 0.80, -0.9, 0.9, 14, col.darkened(0.45), w * 0.7, true)
			on.draw_arc(c + Vector2(r * 0.95, 0), r * 0.80, PI - 0.9, PI + 0.9, 14, col.darkened(0.45), w * 0.7, true)
		"wall":
			for y in 4:
				for x in 3:
					var q := Vector2(-r * 0.90 + x * r * 0.62 - (r * 0.31 if y % 2 == 1 else 0.0), -r * 0.80 + y * r * 0.42)
					var from := maxf(q.x, -r * 0.9)
					on.draw_rect(Rect2(c + Vector2(from, q.y), Vector2(minf(q.x + r * 0.54, r * 0.9) - from, r * 0.34)), col)
		"tin":
			on.draw_rect(Rect2(c + Vector2(-r * 0.55, -r * 0.62), Vector2(r * 1.10, r * 1.36)), col)
			on.draw_rect(Rect2(c + Vector2(-r * 0.55, -r * 0.24), Vector2(r * 1.10, r * 0.60)), col.darkened(0.35))
			on.draw_line(c + Vector2(-r * 0.62, -r * 0.66), c + Vector2(r * 0.62, -r * 0.66), col.lightened(0.25), w, true)
		"shoe":
			on.draw_colored_polygon(PackedVector2Array([c + Vector2(-r * 0.85, -r * 0.45), c + Vector2(-r * 0.15, -r * 0.45), c + Vector2(r * 0.15, 0), c + Vector2(r * 0.85, r * 0.22), c + Vector2(r * 0.85, r * 0.48), c + Vector2(-r * 0.85, r * 0.48)]), col)
			on.draw_line(c + Vector2(-r * 0.88, r * 0.58), c + Vector2(r * 0.88, r * 0.58), col.darkened(0.4), w * 1.2, true)
		"cap":
			on.draw_colored_polygon(PackedVector2Array([c + Vector2(-r * 0.70, r * 0.25), c + Vector2(-r * 0.62, -r * 0.25), c + Vector2(-r * 0.25, -r * 0.60), c + Vector2(r * 0.18, -r * 0.55), c + Vector2(r * 0.45, -r * 0.10), c + Vector2(r * 0.50, r * 0.25)]), col)
			on.draw_line(c + Vector2(r * 0.30, r * 0.25), c + Vector2(r * 0.98, r * 0.32), col.darkened(0.2), w * 1.8, true)
		"chest":
			on.draw_style_box(Ui.box(col, r * 0.14), Rect2(c + Vector2(-r * 0.9, -r * 0.55), Vector2(r * 1.8, r * 1.25)))
			on.draw_line(c + Vector2(-r * 0.9, -r * 0.05), c + Vector2(r * 0.9, -r * 0.05), col.darkened(0.45), w, true)
			on.draw_rect(Rect2(c + Vector2(-r * 0.15, -r * 0.22), Vector2(r * 0.30, r * 0.40)), col.darkened(0.55))
		# ---- the small things on the shelf, each in its own colours. A dark `col` makes only the shadow of it.
		"s2_1", "s2_2", "s2_3", "s2_4", "s2_5", "s2_6", "s2_7", "s2_8", "s2_9", "s2_10", "s2_11", "s2_12":
			_from_school(on, what, c, r, col)
		"s_tape", "s_glass", "s_hinge", "s_page", "s_lace", "s_onion", "s_mud", "s_line", "s_feather", "s_ribbon", "s_ticket":
			var t := func(h: String) -> Color: return Color(h) if col.a > 0.9 else col
			match what:
				"s_tape":
					on.draw_circle(c, r * 0.86, t.call("#7A4FB0"), true, -1.0, true)
					on.draw_circle(c, r * 0.46, t.call("#D9C6A0"), true, -1.0, true)
					on.draw_circle(c, r * 0.34, t.call("#4A3320"), true, -1.0, true)
					on.draw_colored_polygon(PackedVector2Array([c + Vector2(r * 0.40, r * 0.56), c + Vector2(r * 1.0, r * 0.70), c + Vector2(r * 1.0, r * 0.98), c + Vector2(r * 0.10, r * 0.84)]), t.call("#8F62C8"))
				"s_glass":
					on.draw_colored_polygon(PackedVector2Array([c + Vector2(-r * 0.75, r * 0.60), c + Vector2(-r * 0.30, -r * 0.85), c + Vector2(r * 0.35, -r * 0.30), c + Vector2(r * 0.80, r * 0.35), c + Vector2(r * 0.05, r * 0.75)]), t.call("#D8322E"))
					on.draw_colored_polygon(PackedVector2Array([c + Vector2(-r * 0.40, r * 0.30), c + Vector2(-r * 0.22, -r * 0.50), c + Vector2(r * 0.10, -r * 0.18)]), t.call("#FF8C7C"))
				"s_hinge":
					for q in 2:
						var x0 := -r * 0.92 if q == 0 else r * 0.14
						on.draw_style_box(Ui.box(t.call("#9AA0A6"), r * 0.12), Rect2(c + Vector2(x0, -r * 0.70), Vector2(r * 0.78, r * 1.40)))
						for k in 3:
							on.draw_circle(c + Vector2(x0 + r * 0.39, (k - 1) * r * 0.42), r * 0.10, t.call("#4B4F55"), true, -1.0, true)
					on.draw_line(c + Vector2(0, -r * 0.80), c + Vector2(0, r * 0.80), t.call("#C98A54"), r * 0.24, true)
				"s_page", "s_line":
					on.draw_set_transform(c, -0.10)
					on.draw_rect(Rect2(-r * 0.66, -r * 0.86, r * 1.32, r * 1.72), t.call("#F2E8D0" if what == "s_page" else "#3E4A46"))
					if what == "s_page":
						on.draw_line(Vector2(-r * 0.36, 0), Vector2(r * 0.36, -r * 0.05), t.call("#2B3557"), r * 0.13, true)
					else:
						on.draw_line(Vector2(-r * 0.40, r * 0.50), Vector2(r * 0.42, -r * 0.50), t.call("#FFFFFF"), r * 0.18, true)
					on.draw_set_transform(Vector2())
				"s_lace", "s_ribbon":
					var l := PackedVector2Array()
					for k in 25:
						var u := k / 24.0 * TAU
						l.append(c + Vector2(sin(u) * r * 0.85, sin(u * 2.0) * r * 0.42 - r * 0.15))
					on.draw_polyline(l, t.call("#FFFFFF" if what == "s_lace" else "#D23B34"), r * (0.15 if what == "s_lace" else 0.26), true)
					for q: float in [-1.0, 1.0]:
						on.draw_line(c + Vector2(0, -r * 0.15), c + Vector2(q * r * 0.42, r * 0.85), t.call("#E8E4DA" if what == "s_lace" else "#B02C28"), r * (0.13 if what == "s_lace" else 0.24), true)
				"s_onion":
					on.draw_circle(c + Vector2(0, r * 0.16), r * 0.70, t.call("#C98A4A"), true, -1.0, true)
					on.draw_colored_polygon(PackedVector2Array([c + Vector2(-r * 0.30, -r * 0.42), c + Vector2(0, -r * 1.0), c + Vector2(r * 0.30, -r * 0.42)]), t.call("#C98A4A"))
					for k: float in [-0.36, 0.0, 0.36]:
						on.draw_arc(c + Vector2(k * r, r * 0.16), r * 0.60, -PI * 0.5 - 0.7, -PI * 0.5 + 0.7, 12, t.call("#8F5A2A"), w * 0.5, true)
				"s_mud":
					var m := PackedVector2Array()
					for k in 12:
						var u := k / 12.0 * TAU
						m.append(c + Vector2(cos(u), sin(u) * 0.72) * r * (0.78 + 0.14 * sin(k * 2.7)) + Vector2(0, r * 0.18))
					on.draw_colored_polygon(m, t.call("#7B5638"))
					on.draw_polyline(PackedVector2Array([c + Vector2(-r * 0.4, 0), c + Vector2(0, r * 0.25), c + Vector2(r * 0.12, r * 0.6)]), t.call("#4E3320"), w * 0.7, true)
				"s_feather":
					on.draw_set_transform(c, 0.6)
					var f := PackedVector2Array()
					for k in 13:
						f.append(Vector2(sin(k / 12.0 * PI) * r * 0.34, lerpf(-r, r * 0.55, k / 12.0)))
					for k in 13:
						f.append(Vector2(-sin((12 - k) / 12.0 * PI) * r * 0.26, lerpf(-r, r * 0.55, (12 - k) / 12.0)))
					on.draw_polyline(f, t.call("#A47B55"), r * 0.10, true)
					for k in 9:
						var y := lerpf(-r * 0.8, r * 0.4, k / 8.0)
						var half := sin((y + r) / (r * 1.55) * PI) * r * 0.32
						on.draw_line(Vector2(0, y + r * 0.10), Vector2(half, y - r * 0.05), t.call("#C9A377"), r * 0.13, true)
						on.draw_line(Vector2(0, y + r * 0.10), Vector2(-half, y - r * 0.05), t.call("#8E6845"), r * 0.13, true)
					on.draw_line(Vector2(0, -r * 0.9), Vector2(0, r * 1.05), t.call("#F1E3CC"), w * 0.6, true)
					on.draw_set_transform(Vector2())
				"s_ticket":
					on.draw_set_transform(c, -0.18)
					on.draw_style_box(Ui.box(t.call("#F0D9A0"), r * 0.12), Rect2(-r * 0.98, -r * 0.55, r * 1.96, r * 1.10))
					on.draw_line(Vector2(r * 0.36, -r * 0.50), Vector2(r * 0.36, r * 0.50), t.call("#B08A4A"), w * 0.5, true)
					var fo := Ui.font(true)
					on.draw_string(fo, Vector2(-r * 0.82, r * 0.34), "14", HORIZONTAL_ALIGNMENT_LEFT, -1, maxi(8, roundi(r * 0.95)), t.call("#B3392B"))
					on.draw_set_transform(Vector2())
		"back":
			on.draw_polyline(PackedVector2Array([c + Vector2(r * 0.28, -r * 0.62), c + Vector2(-r * 0.36, 0), c + Vector2(r * 0.28, r * 0.62)]), col, w * 1.5, true)
		"stumps":
			for i in 3:
				on.draw_line(c + Vector2((i - 1) * r * 0.44, -r * 0.72), c + Vector2((i - 1) * r * 0.44, r * 0.82), col, w * 1.2, true)
			on.draw_line(c + Vector2(-r * 0.62, -r * 0.80), c + Vector2(r * 0.62, -r * 0.80), col, w, true)


## What chapter 2 leaves on the shelf: one small thing for each match. `col` that one can see through: only its shadow.
static func _from_school(on: CanvasItem, what: String, c: Vector2, r: float, col: Color) -> void:
	var t := func(h: String) -> Color: return Color(h) if col.a > 0.9 else col
	var pts := func(l: Array) -> PackedVector2Array:
		var out := PackedVector2Array()
		for q: Array in l:
			out.append(c + Vector2(q[0], q[1]) * r)
		return out
	var f := Ui.hand("bold")
	match what:
		"s2_1":                                                   # a corner of paper with a 16 in pencil
			on.draw_colored_polygon(pts.call([[-0.85, -0.70], [0.80, -0.80], [0.55, -0.30], [0.62, 0.05], [0.30, 0.30], [0.35, 0.62], [-0.10, 0.78], [-0.78, 0.86]]), t.call("#EFE7D2"))
			on.draw_string(f, c + Vector2(-0.62, 0.38) * r, "16", HORIZONTAL_ALIGNMENT_LEFT, -1, int(r * 1.15), t.call("#8A8A90"))
		"s2_2":                                                   # a cork
			on.draw_colored_polygon(pts.call([[-0.50, -0.62], [0.50, -0.62], [0.38, 0.72], [-0.38, 0.72]]), t.call("#C08A50"))
			on.draw_style_box(Ui.box(t.call("#D9A768"), r * 0.18), Rect2(c + Vector2(-0.52, -0.80) * r, Vector2(1.04, 0.34) * r))
			for q: Array in [[-0.18, -0.10], [0.16, 0.16], [-0.10, 0.44], [0.20, -0.28]]:
				on.draw_circle(c + Vector2(q[0], q[1]) * r, r * 0.07, t.call("#8A5A2E"), true, -1.0, true)
		"s2_3":                                                   # a red thread
			var l := PackedVector2Array()
			for k in 40:
				var u := k / 39.0
				l.append(c + Vector2(-0.85 + 1.7 * u, 0.50 * sin(u * 9.0) * (1.0 - 0.4 * u) + 0.10 * sin(u * 31.0)) * r)
			on.draw_polyline(l, t.call("#C42A26"), r * 0.13, true)
		"s2_4":                                                   # the sticker of a banana
			on.draw_set_transform(c, -0.25, Vector2(1.0, 0.78))
			on.draw_circle(Vector2(), r * 0.88, t.call("#2C5FA8"), true, -1.0, true)
			on.draw_circle(Vector2(), r * 0.72, t.call("#F2D23C"), true, -1.0, true)
			on.draw_arc(Vector2(0, -r * 0.50), r * 0.62, 0.55, 2.6, 18, t.call("#2C5FA8"), r * 0.20, true)
			on.draw_set_transform(Vector2())
		"s2_5":                                                   # a piece of a towel
			on.draw_colored_polygon(pts.call([[-0.80, -0.62], [0.76, -0.72], [0.70, 0.20], [0.84, 0.66], [0.10, 0.60], [-0.66, 0.74]]), t.call("#E6E9EC"))
			for y: float in [0.20, 0.40]:
				on.draw_line(c + Vector2(-0.72, y + 0.05) * r, c + Vector2(0.72, y) * r, t.call("#4C7FA8"), r * 0.10, true)
			for k in 3:
				on.draw_circle(c + Vector2(-0.4 + k * 0.4, 0.92 - 0.06 * (k % 2)) * r, r * 0.08, t.call("#7FB4DC"), true, -1.0, true)
		"s2_6":                                                   # a flat stone
			on.draw_set_transform(c + Vector2(0, r * 0.15), -0.12, Vector2(1.0, 0.62))
			on.draw_circle(Vector2(), r * 0.92, t.call("#6E7780"), true, -1.0, true)
			on.draw_circle(Vector2(-r * 0.10, -r * 0.16), r * 0.72, t.call("#939CA5"), true, -1.0, true)
			on.draw_arc(Vector2(0, 0), r * 0.60, 3.4, 5.4, 18, t.call("#C9D0D6"), r * 0.09, true)
			on.draw_set_transform(Vector2())
		"s2_7":                                                   # a paper bag, white at the edge
			on.draw_colored_polygon(pts.call([[-0.62, -0.55], [-0.40, -0.80], [-0.15, -0.58], [0.12, -0.84], [0.36, -0.60], [0.64, -0.78], [0.72, 0.82], [-0.70, 0.86]]), t.call("#B98A56"))
			on.draw_line(c + Vector2(0.30, -0.50) * r, c + Vector2(0.36, 0.80) * r, t.call("#9A6E40"), r * 0.07, true)
			for q: Array in [[-0.38, 0.62, 0.20], [-0.05, 0.72, 0.14], [0.20, 0.58, 0.10], [-0.44, 0.30, 0.09]]:
				on.draw_circle(c + Vector2(q[0], q[1]) * r, r * float(q[2]), t.call("#F6F1E4"), true, -1.0, true)
		"s2_8":                                                   # one grey sock
			on.draw_colored_polygon(pts.call([[-0.42, -0.86], [0.26, -0.86], [0.24, 0.10], [0.72, 0.40], [0.80, 0.68], [0.52, 0.86], [-0.02, 0.80], [-0.44, 0.42]]), t.call("#8C9098"))
			on.draw_line(c + Vector2(-0.42, -0.66) * r, c + Vector2(0.26, -0.66) * r, t.call("#5E626A"), r * 0.16, true)
			on.draw_circle(c + Vector2(-0.22, 0.42) * r, r * 0.17, t.call("#6A6E76"), true, -1.0, true)
		"s2_9":                                                   # a bottle top with an 8
			var edge := PackedVector2Array()
			for k in 40:
				edge.append(c + Vector2.from_angle(TAU * k / 40.0) * r * (0.92 if k % 2 == 0 else 0.80))
			on.draw_colored_polygon(edge, t.call("#B9BEC6"))
			on.draw_circle(c, r * 0.66, t.call("#D8DCE2"), true, -1.0, true)
			on.draw_string(f, c + Vector2(-0.26, 0.38) * r, "8", HORIZONTAL_ALIGNMENT_LEFT, -1, int(r * 1.05), t.call("#23439A"))
		"s2_10":                                                  # a leaf
			var leaf := PackedVector2Array()
			for k in 21:
				var u := k / 20.0
				leaf.append(c + (Vector2(-0.80, 0.70).lerp(Vector2(0.78, -0.76), u) + Vector2(-0.70, -0.72) * 0.62 * sin(u * PI)) * r)
			for k in 21:
				var u := 1.0 - k / 20.0
				leaf.append(c + (Vector2(-0.80, 0.70).lerp(Vector2(0.78, -0.76), u) + Vector2(0.70, 0.72) * 0.50 * sin(u * PI)) * r)
			on.draw_colored_polygon(leaf, t.call("#7F8E2F"))
			on.draw_line(c + Vector2(-0.95, 0.85) * r, c + Vector2(0.70, -0.68) * r, t.call("#4E5A1C"), r * 0.09, true)
		"s2_11":                                                  # WELL DONE, on metal
			on.draw_style_box(Ui.box(t.call("#B08A3C"), r * 0.14), Rect2(c + Vector2(-0.95, -0.50) * r, Vector2(1.90, 1.0) * r))
			for q: float in [-0.80, 0.80]:
				on.draw_circle(c + Vector2(q, 0) * r, r * 0.08, t.call("#5E4818"), true, -1.0, true)
			for y: float in [-0.14, 0.16]:
				on.draw_line(c + Vector2(-0.52, y) * r, c + Vector2(0.52 if y < 0.0 else 0.30, y) * r, t.call("#4A3810"), r * 0.13, true)
		"s2_12":                                                  # the pencil, two centimetres long
			on.draw_set_transform(c, -0.62)
			on.draw_rect(Rect2(-r * 0.55, -r * 0.20, r * 0.85, r * 0.40), t.call("#D9A032"))
			on.draw_rect(Rect2(-r * 0.55, -r * 0.06, r * 0.85, r * 0.12), t.call("#EFC45E"))
			on.draw_colored_polygon(PackedVector2Array([Vector2(r * 0.30, -r * 0.20), Vector2(r * 0.86, 0), Vector2(r * 0.30, r * 0.20)]), t.call("#EBD0A0"))
			on.draw_colored_polygon(PackedVector2Array([Vector2(r * 0.68, -r * 0.065), Vector2(r * 0.90, 0), Vector2(r * 0.68, r * 0.065)]), t.call("#2A2A2E"))
			on.draw_rect(Rect2(-r * 0.86, -r * 0.20, r * 0.32, r * 0.40), t.call("#C9CDD3"))
			on.draw_set_transform(Vector2())
