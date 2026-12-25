class_name Road
extends Control
## The road of a whole career, from the street at the bottom to the cup at the top. The same drawing on every page that shows it.

## One step for each chapter. `icon` is drawn by Draw, the texts are road_1, road_1_line and so on.
const STEPS := ["bat", "book", "stumps", "train", "goals", "star", "cup"]
## How many of these chapters are in the game now.
const BUILT := 1

var at := 0                               # the step you are on
var grown := 1.0                          # 0 only the street is lit, 1 the whole way to the cup
var gap := 74.0
var _t := 0.0
var _me: Texture2D


static func text(i: int) -> String:
	return Words.say("road_%d" % (i + 1))


func _ready() -> void:
	mouse_filter = MOUSE_FILTER_IGNORE
	custom_minimum_size.y = gap * STEPS.size() + 14.0


func _process(dt: float) -> void:
	if is_visible_in_tree():
		_t += dt
		queue_redraw()


## Where a step stands: the way swings from side to side as it climbs.
func place(i: float) -> Vector2:
	return Vector2(62.0 + 20.0 * sin(i * 1.75 + 0.4), size.y - 40.0 - i * gap)


func _draw() -> void:
	var n := STEPS.size()
	var reach := grown * (n - 1)
	var way := PackedVector2Array()
	for k in 97:
		way.append(place(k / 96.0 * (n - 1)))
	for k in range(0, 96, 2):
		var i := k / 96.0 * (n - 1)
		var lit := i <= reach
		var done_ := i < at
		draw_line(way[k], way[k + 1], Color(Ui.GOLD, 1.0 if done_ else 0.75) if lit else Color(1, 1, 1, 0.16), 5.0 if done_ else 3.5, true)
	_ground(way)
	var f := Ui.font(true)
	var g := Ui.font()
	for i in n:
		var p := place(i)
		var lit := i <= reach + 0.02
		var last := i == n - 1
		var here := i == at
		var r := 30.0 if last else (27.0 if here else 22.0)
		if (last and lit) or here:
			for q in 4:
				draw_circle(p, r + 7.0 + q * 6.0 + 2.5 * sin(_t * 2.6), Color(Ui.GOLD, 0.10 - q * 0.02), true, -1.0, true)
		var ground := Ui.GOLD if here or i < at or (last and lit) else (Color("#2A427A") if lit else Color("#1A2A50"))
		draw_circle(p + Vector2(0, 3), r, ground.darkened(0.45), true, -1.0, true)
		draw_circle(p, r, ground, true, -1.0, true)
		if not here and not (last and lit):
			draw_arc(p, r - 1.5, 0, TAU, 40, Color(Ui.GOLD, 0.8) if lit else Color(1, 1, 1, 0.18), 1.8, true)
		if here:
			# You yourself walk on it.
			if _me == null:
				_me = load("res://look/people/you_face.png")
			draw_circle(p, r - 3.0, Color("#22396B"), true, -1.0, true)
			draw_texture_rect(_me, Rect2(p - Vector2.ONE * (r - 3.0), Vector2.ONE * (r - 3.0) * 2.0), false)
		if not here:
			Draw.paint(self, STEPS[i], p, r * 0.56, Color("#3A2300") if here or i < at or (last and lit) else Color(1, 1, 1, 0.92 if lit else 0.45))
		var x := 122.0
		var a := 1.0 if lit else 0.45
		var name_ := text(i)
		draw_string_outline(f, Vector2(x, p.y - 1), name_, HORIZONTAL_ALIGNMENT_LEFT, -1, 22 if last or here else 19, 6, Color(0.01, 0.02, 0.06, 0.6 * a))
		draw_string(f, Vector2(x, p.y - 1), name_, HORIZONTAL_ALIGNMENT_LEFT, -1, 22 if last or here else 19, Color(Ui.GOLD if last or here else Color.WHITE, a))
		var line: String = Words.say("road_%d_line" % (i + 1))
		var px := Ui.fit(g, line, size.x - x - 10, 15)
		draw_string_outline(g, Vector2(x, p.y + 19), line, HORIZONTAL_ALIGNMENT_LEFT, -1, px, 5, Color(0.01, 0.02, 0.06, 0.6 * a))
		draw_string(g, Vector2(x, p.y + 19), line, HORIZONTAL_ALIGNMENT_LEFT, -1, px, Color(Ui.SOFT.lightened(0.25), a))
		if here:
			var w := f.get_string_size(name_, HORIZONTAL_ALIGNMENT_LEFT, -1, 22).x
			var t: String = Words.say("you_are_here")
			var tw := f.get_string_size(t, HORIZONTAL_ALIGNMENT_LEFT, -1, 16).x
			draw_style_box(Ui.box(Ui.TEAL, 9, Vector4()), Rect2(x + w + 10, p.y - 21, tw + 16, 23))
			draw_string(f, Vector2(x + w + 18, p.y - 4), t, HORIZONTAL_ALIGNMENT_LEFT, -1, 16, Color("#04211E"))


## What stands beside the way: houses at the bottom, then a gate, trees, lights, and stands at the top.
func _ground(way: PackedVector2Array) -> void:
	var c := Color(1, 1, 1, 0.07)
	var at_ := func(i: float) -> Vector2: return way[clampi(roundi(i / (STEPS.size() - 1) * 96.0), 0, 96)]
	var p: Vector2 = at_.call(0.45)
	for q: Array in [[-58, 8, 24, 26], [-34, 14, 18, 20]]:
		draw_rect(Rect2(p.x + q[0], p.y - q[3] + q[1], q[2], q[3]), c)
		draw_colored_polygon(PackedVector2Array([Vector2(p.x + q[0] - 3, p.y - q[3] + q[1]), Vector2(p.x + q[0] + q[2] * 0.5, p.y - q[3] + q[1] - 11), Vector2(p.x + q[0] + q[2] + 3, p.y - q[3] + q[1])]), c)
	p = at_.call(1.5)
	for i in 5:
		draw_line(Vector2(p.x + 22 + i * 6, p.y + 10), Vector2(p.x + 22 + i * 6, p.y - 8 - 6.0 * sin(PI * i / 4.0)), c, 2.0, true)
	for i: float in [2.45, 2.62, 3.5]:
		p = at_.call(i)
		draw_circle(p + Vector2(-44, -6), 11, c, true, -1.0, true)
		draw_line(p + Vector2(-44, 4), p + Vector2(-44, 16), c, 3.0, true)
	p = at_.call(4.5)
	for m: float in [-46.0, 34.0]:
		draw_line(p + Vector2(m, 22), p + Vector2(m, -14), c, 2.4, true)
		draw_rect(Rect2(p + Vector2(m - 8, -22), Vector2(16, 9)), Color(1, 0.93, 0.6, 0.20))
	p = at_.call(5.5)
	for i in 4:
		draw_arc(p + Vector2(0, 20), 40.0 + i * 7.0, PI * 1.05, PI * 1.32, 12, c, 3.0, true)


## A thin strip for small places: seven points, the cup at the end.
static func strip(on: CanvasItem, r: Rect2, at_: int, part: float) -> void:
	var n := STEPS.size()
	var step := (r.size.x - 24.0) / (n - 1)
	var y := r.position.y + r.size.y * 0.5
	var x0 := r.position.x + 9.0
	on.draw_line(Vector2(x0, y), Vector2(x0 + step * (n - 1), y), Color(1, 1, 1, 0.20), 4.0, true)
	on.draw_line(Vector2(x0, y), Vector2(x0 + step * (at_ + part), y), Ui.GOLD, 4.0, true)
	for i in range(1, 12):
		# Twelve parts in the step you are on: one small mark for each.
		var x := x0 + step * (at_ + i / 12.0)
		on.draw_line(Vector2(x, y - 5.0), Vector2(x, y + 5.0), Ui.GOLD if i <= roundi(part * 12.0) else Color(1, 1, 1, 0.30), 1.4, true)
	for i in n:
		var p := Vector2(x0 + step * i, y)
		if i == n - 1:
			on.draw_circle(p, 14.0, Color("#2A427A"), true, -1.0, true)
			Draw.paint(on, "cup", p, 9.0, Ui.GOLD)
			continue
		on.draw_circle(p, 7.5 if i == at_ else 6.0, Ui.GOLD if i <= at_ else Color("#3A5490"), true, -1.0, true)
