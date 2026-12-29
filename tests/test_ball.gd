extends RefCounted
## The rule for one ball.

var t: SceneTree
const P := {"timing": 0.5, "power": 0.5, "placing": 0.5}


func _street(line := 0.5, length := 0, kind := 0, seed_value := 5) -> Dictionary:
	return BallRule.make(BallRule.GROUNDS.street, kind, length, line, false, seed_value)


func _touch(b: Dictionary, err := 0.0, angle := 22.0, stroke := BallRule.Stroke.NORMAL) -> Dictionary:
	return {"stroke": stroke, "angle": angle, "start_ms": b["flight"] * 1000.0 - BallRule.LEAD_MS + err}


func _play(b: Dictionary, touch: Dictionary) -> Dictionary:
	return BallRule.play(b, touch, P, BallRule.GROUNDS.street, BallRule.FIELD_STREET)


func test_own_maths_agrees_with_the_library() -> void:
	for i in range(-720, 721, 7):
		t.near(DMath.sin_deg(i), sin(deg_to_rad(i)), 1e-6, "sin %d" % i)
		t.near(DMath.cos_deg(i), cos(deg_to_rad(i)), 1e-6, "cos %d" % i)
	for i in range(-120, 30, 3):
		t.near(DMath.exp_(i * 0.1) / exp(i * 0.1), 1.0, 1e-6, "exp %d" % i)
	t.near(DMath.angle_between(170, -170), 20, 1e-9, "around the back")


## The same number on every processor. If a rule changes on purpose, print the new one and put it here.
func test_same_balls_on_every_phone() -> void:
	var h := 17
	var d := Dice.new(99)
	for ground: String in BallRule.GROUNDS:
		var g: Dictionary = BallRule.GROUNDS[ground]
		for i in 120:
			var b := BallRule.bowl(g, g.level, range(10), Dice.mix(4, i))
			var r := BallRule.play(b, Hands.touch(Hands.KINDS["Regular player, club"], b, d), P, g, BallRule.FIELD_NINE)
			for x in [r.runs, r.out, r.contact, r.fielder, r.path.size()]:
				h = (h * 31 + int(x) + 7) & 0x7FFFFFFF
			if r.path.size() > 0:
				for x in r.path.slice(r.path.size() - 3):
					# Every bit counts.
					var bits := PackedFloat64Array([x]).to_byte_array().decode_s64(0)
					h = (h * 31 + (bits ^ (bits >> 31))) & 0x7FFFFFFF
	print("      fingerprint ", h)
	t.same(h, int(FileAccess.get_file_as_string("res://tests/fingerprint.txt").strip_edges()), "fingerprint")


func test_same_touch_same_result() -> void:
	var b := _street()
	t.same(_play(b, _touch(b, 12.0)), _play(b, _touch(b, 12.0)), "twice the same")


func test_ball_goes_through_its_three_places() -> void:
	for kind in 10:
		for length in 3:
			var b := _street(0.4, length, kind)
			for pair in [[0.0, "from"], [b["bounce_at"], "bounce"], [b["flight"], "to"]]:
				var p := BallRule.at(b, pair[0])
				for i in 3:
					t.near(p[i], b[pair[1]][i], 0.001, "%d %d %s" % [kind, length, pair[1]])
			var part: float = b["bounce_at"] / b["flight"]
			t.between(part, 0.549, 0.701, "bounce after 55 to 70 percent")


func test_timing_decides() -> void:
	var b := _street()
	t.same(_play(b, _touch(b, 0.0)).contact, BallRule.Contact.PERFECT, "on time")
	t.same(_play(b, _touch(b, 60.0)).contact, BallRule.Contact.GOOD, "a little late")
	t.same(_play(b, _touch(b, 210.0)).contact, BallRule.Contact.EDGE, "late")
	t.same(_play(b, _touch(b, 420.0)).contact, BallRule.Contact.MISSED, "far too late")
	t.ok(_play(b, _touch(b, -60.0)).angle < _play(b, _touch(b, 60.0)).angle, "early goes to the leg side")


func test_direction_follows_the_flick() -> void:
	for angle in range(-170, 180, 10):
		var worst := 0.0
		for i in 40:
			var b := _street(0.0, 0, 0, i)
			worst = maxf(worst, DMath.angle_between(BallRule.strike(b, _touch(b, 0.0, angle), P, BallRule.GROUNDS.street).angle, angle))
		t.ok(worst < 22.0, "flick %d was off by %.0f degrees" % [angle, worst])


func test_no_touch() -> void:
	var on := _street(-0.15, 1)
	var none := {"stroke": 0, "angle": 0.0, "start_ms": 0.0}
	for i in 60:
		var b := _street(-1.0 + i / 30.0, i % 3, 0, i)
		t.same(_play(b, none).out == BallRule.Out.BOWLED, BallRule.hits_stumps(b), "left alone")
	t.ok(on != null, "")


func test_block_is_nearly_safe() -> void:
	var outs := 0
	var runs := 0
	for i in 600:
		var b := BallRule.bowl(BallRule.GROUNDS.country, 0.85, range(10), i)
		var r := BallRule.play(b, {"stroke": BallRule.Stroke.BLOCK, "angle": 0.0, "start_ms": b["flight"] * 1000.0 - 150.0}, P, BallRule.GROUNDS.country, BallRule.FIELD_NINE)
		outs += int(r.out != 0)
		runs += r.runs
	t.ok(outs < 30, "%d of 600 blocks were out" % outs)
	t.ok(runs < 330, "%d runs from 600 blocks" % runs)


func test_every_result_is_cricket() -> void:
	var d := Dice.new(3)
	for i in 900:
		var g: Dictionary = BallRule.GROUNDS[["street", "club", "country"][i % 3]]
		var field: Array = BallRule.FIELD_STREET if i % 3 == 0 else BallRule.FIELD_NINE
		var b := BallRule.bowl(g, g.level, range(10), i)
		var r := BallRule.play(b, Hands.touch(Hands.KINDS["Random taps" if i % 5 == 0 else "Only big hits" if i % 2 == 0 else "Regular player, club"], b, d), P, g, field)
		t.ok(r.runs in [0, 1, 2, 3, 4, 6], "runs %d" % r.runs)
		t.ok(not (r.four and r.six), "four and six")
		if r.out != BallRule.Out.NO:
			t.same(r.runs, 0, "out and runs")
		if r.fielder >= 0 and r.fielder < field.size():
			# Nobody is faster than a person.
			var f: Array = field[r.fielder]
			var n: int = r.path.size()
			var way := Vector2(r.path[n - 3] - f[1] * DMath.sin_deg(f[0]), r.path[n - 1] + f[1] * DMath.cos_deg(f[0])).length() - BallRule.REACH
			t.ok(way <= BallRule.FIELDER_SPEED * maxf(0.0, r.end_at - BallRule.FIELDER_WAIT) + 0.2, "a fielder ran %.1f m in %.1f s" % [way, r.end_at])


func test_the_table_keeps_its_shape() -> void:
	var m := {}
	for name: String in Hands.KINDS:
		m[name] = Hands.measure(Hands.KINDS[name], 700, 21)
	t.ok(m["First over ever, in the street"].per100 > 150, "a new player scores")
	var far: float = m["First over ever, in the street"].fours + m["First over ever, in the street"].sixes
	t.ok(far > 18, "and hits fours")
	t.ok(far < 36, "but not with every second ball")
	t.between(m["First over ever, in the street"].perfect, 13, 36, "one perfect in three at most at the start")
	t.between(m["Strong player, World Cup"].perfect, 28, 48, "one in three for a strong player")
	t.ok(m["Good reader of the ball"].per_wicket > 1.5 * m["Poor reader of the ball"].per_wicket, "reading the ball has to matter")
	t.ok(m["Regular player, World Cup, trained"].per_wicket > 1.4 * m["The same without any training"].per_wicket, "training helps")
	t.ok(m["Only big hits"].until_out < 0.4 * m["Never a big hit"].until_out, "big hits are a risk")
	t.ok(m["Only big hits"].per100 > 1.4 * m["Never a big hit"].per100, "big hits are fast")
	t.ok(m["Random taps"].per100 < 45, "random taps are hopeless")


## A shot to the wrong side, even in time, must not be an easy four: rare in the street, very rare at a club.
func test_wrong_shots_do_not_pay() -> void:
	var player := {"timing": 0.0, "power": 0.0, "placing": 0.0}
	for g: Array in [["street", 0.25], ["club", 0.12]]:
		var ground: Dictionary = BallRule.GROUNDS[g[0]]
		var field: Array = BallRule.FIELD_STREET if g[0] == "street" else BallRule.FIELD_NINE
		var rope := [0, 0]
		for wrong in 2:
			for i in 1500:
				var b := BallRule.bowl(ground, ground.level, [0], i)
				var angle: float = BallRule.natural_sides(b)[0] + (0.0 if wrong == 0 else (150.0 if i % 2 else -150.0))
				var start: float = b.flight * 1000.0 - BallRule.LEAD_MS + float(i % 13 - 6) * 6.0
				var r := BallRule.play(b, {"stroke": BallRule.Stroke.BIG if i % 3 == 0 else BallRule.Stroke.NORMAL, "angle": angle, "start_ms": start}, player, ground, field)
				rope[wrong] += int(r.four) + int(r.six)
		t.ok(rope[1] < 1500 * g[1], "%s: %d of 1500 wrong shots reached the rope" % [g[0], rope[1]])
		t.ok(rope[0] > rope[1] * 3, "%s: right shots pay at least three times more" % g[0])


## Every shot of the book can be tried: there is a ball to which it belongs.
func test_every_shot_has_its_ball() -> void:
	var g := Career.ground_of(Career.matches()[0])
	for name_: String in Shots.ALL:
		for s in 5:
			t.ok(not Shots.ball_for(name_, g, s).is_empty(), name_)


func test_misdirected_hits_stay_inside_the_street() -> void:
	for m: Dictionary in Career.matches():
		var g := Career.ground_of(m)
		for i in [5, 9, 13, 28]:
			var n: int = i % int(m.balls)
			var b := BallRule.bowl(g, g.level, Career.bowls(m, n).kinds, Dice.mix(i, n), Career.asks(m, i, n, [], 0))
			for angle in [-120, -50, 30, 60, 80, 110, 130]:
				for delay in [-45, 0, 45]:
					var r := BallRule.play(b, _touch(b, delay, angle, BallRule.Stroke.BIG), P, g, Career.field_of(m))
					if r.suit < BallRule.WRONG_BELOW:
						t.ok(not r.four and not r.six and r.rope_at < 0.0, "%s %d %d %d" % [m.id, i, angle, delay])


func test_replay_explains_a_missed_scoop() -> void:
	var game := OverPlay.new()
	game._result = {"shot": "scoop", "contact": BallRule.Contact.MISSED, "stroke": BallRule.Stroke.BIG,
		"out": BallRule.Out.NO, "suit": 0.0, "t": -4.0}
	t.same(game._film_name(), Words.say("missed"))
	t.same(game._film_line(), Words.say("why_scoop"))
	game._result.suit = 0.9
	game._result.t = -210.0
	t.same(game._film_line(), Words.say("ms_early") % 210)
	game.free()


func test_deflection_shows_contact_once_and_recovers_before_bounce() -> void:
	var game := OverPlay.new()
	game._parry_time = 1.25
	game._result = {"events": [[1.25, "dropped", 2], [1.37, "bounce", -1], [2.35, "gathered", 2]]}
	for hz in [24, 30, 60, 90, 120]:
		for phase in [0.0, 0.25, 0.75, 0.99]:
			game._spill_lag = -1.0
			var last := 0.0
			var touches := 0
			for k in range(-3, hz / 3):
				var raw: float = 1.25 + (phase + k) / hz
				var sample := game._field_time(raw)
				t.ok(sample > last and sample <= raw + 0.000001, "forward along the original flight")
				if k == 0:
					t.near(sample, 1.25, 0.000001)
				if sample == 1.25:
					touches += 1
				if k < 0 or raw >= 1.37:
					t.same(sample, raw, "arrival and bounce unchanged")
				last = sample
			t.same(touches, 1, "one frame at the hands")
	game._spill_lag = -1.0
	t.same(game._field_time(1.34), 1.34, "no rewind after a long hitch")
	game._parry_time = -1.0
	t.same(game._field_time(0.03), 0.03, "ordinary strokes keep their own time")
	game.free()
