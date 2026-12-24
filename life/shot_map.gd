class_name ShotMap
## Where your balls went, seen from above, like on television: a line for each ball, gold over the rope, teal for runs, red for out.
## The bat is in the middle, up is the bowler.

const ROPE := 32.0


static func paint(on: CanvasItem, at: Vector2, r: float, balls: Array, part := 1.0) -> void:
	on.draw_circle(at + Vector2(0, 3), r + 3.0, Color(0, 0, 0, 0.28), true, -1.0, true)
	on.draw_circle(at, r + 3.0, Color("#C9A26B"), true, -1.0, true)
	on.draw_circle(at, r, Color("#A97F4C"), true, -1.0, true)
	on.draw_circle(at, r * 0.55, Color(1, 1, 1, 0.07), true, -1.0, true)
	on.draw_rect(Rect2(at + Vector2(-r * 0.045, -r * 0.47), Vector2(r * 0.09, r * 0.50)), Color("#E3C79A"))
	var hits := balls.filter(func(b: Dictionary) -> bool: return float(b.get("far", 0.0)) > 0.5)
	# The long ones are drawn last, so they lie on top.
	hits.sort_custom(func(p: Dictionary, q: Dictionary) -> bool: return p.runs < q.runs)
	for i in hits.size():
		var b: Dictionary = hits[i]
		var k := clampf(part * hits.size() - i, 0.0, 1.0)
		if k <= 0.0:
			continue
		var u := deg_to_rad(float(b.angle))
		var far: float = 1.12 if b.six else minf(float(b.far) / ROPE, 1.0)
		var to := at + Vector2(sin(u), -cos(u)) * r * far * (1.0 - pow(1.0 - k, 3.0))
		var out: bool = b.out != BallRule.Out.NO
		var c := Color(Ui.RED) if out else Color(Ui.GOLD if b.runs >= 4 else (Color("#7DF0DC") if b.runs > 0 else Color(1, 1, 1, 0.55)))
		on.draw_line(at, to, Color(0.10, 0.06, 0.03, 0.45), 5.0 if b.runs >= 4 else 3.6, true)
		on.draw_line(at, to, c, 2.8 if b.runs >= 4 else 1.8, true)
		if b.runs >= 4 or out:
			on.draw_circle(to, 4.6, Color(0.10, 0.06, 0.03, 0.6), true, -1.0, true)
			on.draw_circle(to, 3.4, c, true, -1.0, true)
	on.draw_circle(at, 3.0, Color.WHITE, true, -1.0, true)


## A line or two about the match: fours and sixes, balls hit perfectly, the best shot.
static func lines(balls: Array) -> Array:
	var fours := 0
	var sixes := 0
	var perfect := 0
	var dots := 0
	var best := {}
	for b: Dictionary in balls:
		fours += int(b.four)
		sixes += int(b.six)
		perfect += int(b.contact == BallRule.Contact.PERFECT)
		dots += int(b.runs == 0 and b.out == BallRule.Out.NO)
		if b.get("shot", "") != "" and b.out == BallRule.Out.NO and b.runs > 0 and (best.is_empty() or b.runs > best.runs):
			best = b
	var out := []
	var big := []
	if sixes > 0:
		big.append(Words.say("map_sixes") % sixes if sixes > 1 else Words.say("map_sixes_one"))
	if fours > 0:
		big.append(Words.say("map_fours") % fours if fours > 1 else Words.say("map_fours_one"))
	if not big.is_empty():
		out.append(", ".join(big))
	if perfect > 0:
		out.append(Words.say("map_perfect") % perfect)
	if dots > 0:
		out.append(Words.say("map_dots") % dots)
	if not best.is_empty():
		out.append(Words.say("map_best") % Words.say("shot_" + best.shot))
	return out
