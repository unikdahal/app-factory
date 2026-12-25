extends RefCounted
## The balls you bowl yourself.

var t: SceneTree


func _ground() -> Dictionary:
	var g: Dictionary = BallRule.GROUNDS.street.duplicate()
	g.merge({"flight_ms": 1150.0, "ease": 1.0, "soft": 1.0, "soft_big": 0.9, "hands": 9.0}, true)
	return g


func _off(way: int, aim: Vector2, late: float) -> float:
	var sum := 0.0
	for i in 200:
		var b := BowlRule.ball(_ground(), way, aim, late, i)
		sum += Vector2(float(b.bounce[0]), -float(b.bounce[2])).distance_to(aim)
	return sum / 200.0


func test_a_clean_release_goes_where_he_aims() -> void:
	for way in 3:
		var clean := _off(way, Vector2(0.1, 4.8), 10.0)
		var fair := _off(way, Vector2(0.1, 4.8), 110.0)
		var bad := _off(way, Vector2(0.1, 4.8), 400.0)
		t.ok(clean < 0.30, "clean is near: %.2f m" % clean)
		t.ok(fair > clean + 0.1, "fair is further off")
		t.ok(bad > fair + 0.2, "bad is far off")


func test_the_same_ball_twice() -> void:
	var a := BowlRule.ball(_ground(), 2, Vector2(0.2, 5.0), 30.0, 11)
	t.same(a, BowlRule.ball(_ground(), 2, Vector2(0.2, 5.0), 30.0, 11), "same seed, same ball")
	t.same(BowlRule.answer(a, [], 0.5, 0.5), BowlRule.answer(a, [], 0.5, 0.5), "and the same answer")


func test_every_ball_can_be_flown() -> void:
	for way in 3:
		for i in 60:
			var b := BowlRule.ball(_ground(), way, Vector2(-0.62 + i * 0.02, 1.0 + i * 0.107), i * 11.0, i)
			t.ok(float(b.bounce_at) > 0.2 and float(b.bounce_at) < float(b.flight), "it bounces on its way")
			for k in 20:
				t.ok(float(BallRule.at(b, float(b.flight) * k / 19.0)[1]) >= BallRule.BALL_R - 0.001, "never in the ground")


func test_mixing_helps() -> void:
	var g := _ground()
	var got := [0, 0]
	for mix_ in 2:
		for over_ in 400:
			var before := []
			for n in 6:
				var way: int = [0, 1, 0, 2, 0, 1][n] if mix_ == 1 else 0
				var aim: Vector2 = [Vector2(0.1, 4.9), Vector2(0.2, 4.4), Vector2(0.05, 1.4), Vector2(0.35, 4.8), Vector2(-0.1, 6.8), Vector2(0.0, 5.0)][n] if mix_ == 1 else Vector2(0.1, 4.9)
				var b := BowlRule.ball(g, way, aim, 20.0, Dice.mix(over_, n))
				var r := BallRule.play(b, BowlRule.answer(b, before, 0.45, 0.45), {"timing": 0.0, "power": 0.0, "placing": 0.0}, g, BallRule.FIELD_SEVEN)
				got[mix_] += int(r.runs) if r.out == BallRule.Out.NO else 0
				before.append(b)
	t.ok(got[1] < got[0] * 0.8, "a mixed over costs less: %s" % [got])


func test_the_chase_moves_a_little_only() -> void:
	t.same(BowlRule.new_need(20, BowlRule.PAR), 20, "a normal over changes nothing")
	t.same(BowlRule.new_need(20, 0), 16, "never more than four fewer")
	t.same(BowlRule.new_need(20, 30), 24, "never more than four more")
