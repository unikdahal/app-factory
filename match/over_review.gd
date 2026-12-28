extends RefCounted
## Practice scorecard. All bearings are already in screen space, including
## for a left-hander. The length scale is shared across the over.

const MINT := Color("#73F1D2")
const PAPER := Color("#F5FAFF")
const MUTED := Color("#B3C9DB")
const INK := Color("#0B1F32")
const CORAL := Color("#FF927F")
const GOLD := Color("#FFD16A")
const HEIGHT := 416.0
const ROW := 221.0

var selected := 0
var balls: Array = []
var can_repeat := false
var longest := 1.0
var age := 0.0


func begin(results: Array, retry: bool) -> void:
	balls = results.duplicate()
	selected = balls.size() - 1
	can_repeat = retry
	longest = 1.0
	age = 0.0
	for r: Dictionary in balls:
		if _hit(r):
			longest = maxf(longest, r.far)


func height() -> float:
	return HEIGHT


func retry_button(width: float) -> Rect2:
	if not can_repeat:
		return Rect2()
	var x := 18.0 + replay_button(width).size.x + 8.0
	return Rect2(x, ROW + 58, width - x - 18.0, 48)


func replay_button(width: float) -> Rect2:
	return Rect2(18, ROW + 58, (width - 44.0) * 0.40 if can_repeat else width - 36.0, 48)


func cell(width: float, i: int) -> Rect2:
	var stride := (width - 28.0) / balls.size()
	return Rect2(14 + stride * i, ROW, stride, 48)


func choose(p: Vector2, width: float) -> bool:
	for i in balls.size():
		if cell(width, i).has_point(p):
			selected = i
			age = 0.0
			return true
	return false


static func _hit(r: Dictionary) -> bool:
	return r.contact not in [BallRule.Contact.LEFT, BallRule.Contact.MISSED] and r.get("far", 0.0) > 0.0


static func _colour(r: Dictionary) -> Color:
	if r.out != BallRule.Out.NO:
		return CORAL
	if r.four or r.six:
		return GOLD
	return MINT if r.runs > 0 else MUTED


static func _text(c: Control, s: String, at: Vector2, width: float, px: int, colour: Color, bold := false, centre := false) -> void:
	var f := Ui.font(bold)
	var fit := Ui.fit(f, s, width, px)
	if centre:
		at.x += (width - f.get_string_size(s, HORIZONTAL_ALIGNMENT_LEFT, -1, fit).x) * 0.5
	c.draw_string(f, at, s, HORIZONTAL_ALIGNMENT_LEFT, -1, fit, colour)


static func _result(r: Dictionary) -> String:
	if r.out != BallRule.Out.NO:
		return Words.say(["", "out_bowled", "out_caught", "out_caught", "out_run", "out_roof", "out_leg"][r.out])
	if r.contact == BallRule.Contact.MISSED:
		return Words.say("missed")
	if r.contact == BallRule.Contact.LEFT:
		return Words.say("review_held")
	if r.get("dropped", false):
		return Words.say("dropped") if r.runs == 0 else Words.say("drop_one") if r.runs == 1 else Words.say("drop_many") % r.runs
	var runs: String = Words.say("runs_one" if r.runs == 1 else "runs") % int(r.runs)
	return runs + ("   ·   %d m" % roundi(r.far) if _hit(r) else "")


static func _timing(r: Dictionary) -> String:
	if r.contact == BallRule.Contact.LEFT:
		return ""
	if r.contact == BallRule.Contact.BLOCKED:
		return Words.say("blocked")
	var ms := roundi(r.t)
	if absi(ms) < 5:
		return Words.say("review_exact")
	return Words.say("ms_early" if ms < 0 else "ms_late") % absi(ms)


func _wheel(c: Control, at: Vector2, radius: float, calm: bool) -> void:
	c.draw_circle(at, radius, Color("#144349"), true, -1, true)
	c.draw_circle(at, radius * 0.63, Color("#175350"), true, -1, true)
	for fraction: float in [0.63, 1.0]:
		c.draw_arc(at, radius * fraction, 0, TAU, 80, Color("#5A9B94"), 1.2, true)
	for i in 4:
		var spoke := Vector2.from_angle(i * PI / 4.0) * radius
		c.draw_line(at - spoke, at + spoke, Color(1, 1, 1, 0.12), 1, true)
	c.draw_rect(Rect2(at - Vector2(4, 13), Vector2(8, 26)), Color("#D5C99D"))
	# Map from the striker's crease. A boundary lands on the ring.
	var start := at + Vector2(0, 10)
	# Only show the field for this delivery. The other lines give context.
	var chosen: Dictionary = balls[selected]
	var rope := maxf(chosen.get("rope", longest), 1.0)
	for f: Vector3 in chosen.get("field", []):
		var spot := Vector2(f.x, f.z)
		var line := spot.normalized()
		var b := line.dot(start - at)
		var extent := sqrt(radius * radius - 100.0 + b * b) - b
		var dot := start + line * extent * minf(1.0, spot.length() / rope)
		c.draw_circle(dot, 4.2, INK, true, -1, true)
		c.draw_circle(dot, 3.0, CORAL, true, -1, true)
	for j in balls.size() + 1:
		if j == selected:
			continue
		var focus := j == balls.size()
		var r: Dictionary = balls[selected if focus else j]
		if not _hit(r):
			continue
		var line := Vector2.UP.rotated(deg_to_rad(r.angle))
		var b := line.dot(start - at)
		var extent := sqrt(radius * radius - 100.0 + b * b) - b
		var fraction := 1.0 if r.four or r.six else clampf(r.far / rope, 0.04, 0.99)
		var travel := smoothstep(0.0, 0.24, age) if focus and not calm else 1.0
		var end := start + line * extent * fraction * travel
		var colour := Color(_colour(r), 1.0 if focus else 0.37)
		c.draw_line(start, end, colour, 3.2 if focus else 1.6, true)
		if focus:
			c.draw_circle(end, 6, INK, true, -1, true)
		c.draw_circle(end, 4 if focus else 2.3, colour, true, -1, true)
	c.draw_circle(start, 3.2, PAPER, true, -1, true)


func meter(c: Control, mid: Vector2, width: float, t: float, tune: Dictionary, alpha: float) -> void:
	var half := width * 0.5 - 6.0
	var good: float = half * tune.good / tune.edge
	var perfect: float = half * tune.perfect / tune.edge
	c.draw_style_box(Ui.box(Color(INK, 0.85 * alpha), 6), Rect2(mid - Vector2(width * 0.5, 6), Vector2(width, 12)))
	for band: Array in [[half, Color("#915F5C")], [good, Color("#5585A4")], [perfect, MINT]]:
		var span: float = band[0]
		c.draw_line(mid - Vector2(span, 0), mid + Vector2(span, 0), Color(band[1], alpha), 6)
	var point := mid + Vector2(clampf(t, -1, 1) * half, 0)
	c.draw_circle(point, 6, Color(INK, alpha), true, -1, true)
	c.draw_circle(point, 4, Color(PAPER, alpha), true, -1, true)


func draw(c: Control, width: float, y: float, summary: Dictionary, calm: bool, tune: Dictionary) -> void:
	c.draw_set_transform(Vector2(0, y))
	var r: Dictionary = balls[selected]
	var half := width * 0.5
	_text(c, summary.title, Vector2(20, 41), half - 20, 33, PAPER, true)
	_text(c, summary.line, Vector2(half + 6, 39), half - 26, 17, GOLD, true)
	c.draw_line(Vector2(18, 56), Vector2(width - 18, 56), Color("#314C62"), 1)
	var radius := minf(60.0, width * 0.17)
	_wheel(c, Vector2(18 + radius, 127), radius, calm)
	var x := 36.0 + radius * 2.0
	var w := width - x - 18.0
	_text(c, Words.say("drill_of") % [selected + 1, balls.size()], Vector2(x, 82), w, 15, MUTED)
	var shot: String = Words.say("shot_" + r.shot) if r.shot != "" else Words.say("review_held")
	_text(c, shot, Vector2(x, 111), w, 25, PAPER, true)
	_text(c, _result(r), Vector2(x, 135), w, 17, _colour(r), true)
	var timing := _timing(r)
	if timing != "":
		var grade := ""
		if r.contact == BallRule.Contact.EDGE:
			grade = Words.say("review_edge")
		elif r.contact <= BallRule.Contact.GOOD:
			grade = Words.say("wrong_side") if r.suit < BallRule.WRONG_BELOW else Words.say("perfect" if r.contact == BallRule.Contact.PERFECT else "good")
		var label := timing if grade == "" else grade + " · " + timing
		if r.contact == BallRule.Contact.PERFECT:
			label = Words.say("wrong_side_timed") if r.suit < BallRule.WRONG_BELOW else Words.say("perfect")
		_text(c, label, Vector2(x, 160), w, 15, PAPER)
		if r.contact != BallRule.Contact.BLOCKED:
			var window := maxf(r.get("window", 1.0), 0.001)
			meter(c, Vector2(x + w * 0.5, 176), w, r.t / (tune.edge * window), tune, 1.0)
	_text(c, Words.say("review_select"), Vector2(18, 213), width - 36, 15, MUTED)
	for i in balls.size():
		var ball: Dictionary = balls[i]
		var rect := cell(width, i).grow(-3)
		var col := _colour(ball)
		c.draw_style_box(Ui.box(col if selected == i else Color("#233A50"), 10), rect)
		_text(c, "W" if ball.out != BallRule.Out.NO else str(ball.runs), Vector2(rect.position.x, rect.get_center().y + 7), rect.size.x, 22, INK if selected == i else col, true, true)
	var play := replay_button(width)
	c.draw_style_box(Ui.box(Color("#254664"), 12), play)
	_text(c, Words.say("review_replay"), play.position + Vector2(6, 31), play.size.x - 12, 19, PAPER, true, true)
	if can_repeat:
		var rect := retry_button(width)
		c.draw_style_box(Ui.box(Color("#19494E"), 12), rect)
		_text(c, Words.say("review_repeat"), rect.position + Vector2(6, 31), rect.size.x - 12, 19, MINT, true, true)
	c.draw_set_transform(Vector2.ZERO)
