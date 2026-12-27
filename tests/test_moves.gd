extends RefCounted
## The library of finished movements knows everything the game can ask for.

var t: Object


func test_every_shot_is_there() -> void:
	var asked := {}
	var far := 0.0
	var worst := ""
	for kind: int in 10:
		for length in 3:
			for line: float in [-0.30, 0.0, 0.30]:
				var b := BallRule.make(BallRule.GROUNDS.street, kind, length, line, false, 11)
				for stroke: int in [BallRule.Stroke.NORMAL, BallRule.Stroke.BIG, BallRule.Stroke.PUSH, BallRule.Stroke.BLOCK]:
					for angle in range(-180, 180, 6):
						var name_ := Shots.name_of(b, stroke, angle)
						asked[name_] = true
						var sw := Swing.new()
						var ball := Vector3(0.12, float(b.to[1]), line)
						ball.x = Swing.meets(name_, ball)      # where the match lets this ball be
						if not sw.aim(name_, ball):
							t.ok(false, "no finished movement of %s" % name_)
							return
						if sw.off() > far:
							far = sw.off()
							worst = "%s at a height of %.2f" % [name_, ball.y]
	for name_: String in Shots.ALL:
		t.ok(asked.has(name_), "%s can be played" % name_)
	t.ok(far < 0.32, "%s has to be bent by %.2f m" % [worst, far])


func test_a_swing_meets_the_ball_and_never_jumps() -> void:
	for name_: String in Shots.ALL:
		for h in Swing.HEIGHTS.size():
			if MoveLibrary.shot(name_, h, 1) == null:
				continue
			var ball := Vector3(0.0, Swing.HEIGHTS[h] + 0.05, 0.14)
			ball.x = Swing.meets(name_, ball) - 0.07
			var sw := Swing.new()
			sw.aim(name_, ball)
			var p := sw.at(0.0)
			# The ball lies before the blade: on its line, half a blade and half a ball away from the middle.
			var from := ball - p.bat_at
			var side := (from - p.bat_down.normalized() * from.dot(p.bat_down.normalized())).length()
			t.ok(side < 0.09, "%s: the ball is %.2f m beside the bat" % [name_, side])
			var was := sw.at(-0.5)
			var most := 0.0
			var hands := 0.0
			for i in range(1, 281):
				var q := sw.at(-0.5 + i * 0.005)
				most = maxf(most, maxf(was.hips.distance_to(q.hips) / 0.005, 0.0))
				hands = maxf(hands, was.bat_at.distance_to(q.bat_at) / 0.005)
				was = q
			t.ok(most < 5.0, "%s: the hips move at %.1f m/s" % [name_, most])
			t.ok(hands < 15.0, "%s: the hands move at %.1f m/s" % [name_, hands])


func test_bodies_are_there() -> void:
	for kind in 10:
		t.ok(MoveLibrary.body("bowl/%d" % kind) != null, "bowling action %d" % kind)
	for i in MoveLibrary.CATCH.size():
		t.ok(MoveLibrary.body("catch/%d" % i) != null, "catch %d" % i)
	for i in MoveLibrary.DIVE.size():
		t.ok(MoveLibrary.body("dive/%d" % i) != null, "dive %d" % i)
	t.ok(MoveLibrary.body("throw") != null, "throw")


func test_contact_uses_the_blade_and_preserves_misses() -> void:
	for shot: String in Shots.ALL:
		for h in Swing.HEIGHTS.size():
			if MoveLibrary.shot(shot, h, 1) == null:
				continue
			for line: float in Swing.LINES:
				var ball := Vector3(0, Swing.HEIGHTS[h], line)
				ball.x = Swing.meets(shot, ball)
				var sw := Swing.new()
				t.ok(sw.aim(shot, ball), shot)
				var p := sw.at(0.0)
				var frame := Solid.frame(p.bat_at, p.bat_down, p.bat_face)
				var local := frame.affine_inverse() * ball
				t.ok(local.distance_to(local.clamp(Solid.LOW, Solid.HIGH)) <= BallRule.BALL_R + 0.0001, shot)
				sw.aim(shot, ball, true)
				t.same(sw._reach, Vector3.ZERO, "no correction on a miss")


func test_late_change_reaches_the_contact_pose() -> void:
	# A back-foot punch can start with the body still set for another stroke.
	var target := Vector3(0.060473, 1.156176, 0.24)
	var swing := Swing.new()
	t.ok(swing.aim("back_punch", target), "back punch")
	var intended := swing.at(0.0)
	var other := Swing.new()
	t.ok(other.aim("pull", target), "pull")
	var ready := other.at(-0.205)
	swing.come_from(Clip.row(ready), -0.041, 0.05, 0.24)
	var start := swing.at(-0.041)
	t.near(start.bat_at.distance_to(ready.bat_at), 0.0, 0.0001)
	var hit := swing.at(0.0)
	t.near(hit.bat_at.distance_to(intended.bat_at), 0.0, 0.0001)
	t.near(hit.hand_l.distance_to(intended.hand_l), 0.0, 0.0001)
	t.near(hit.hand_r.distance_to(intended.hand_r), 0.0, 0.0001)
