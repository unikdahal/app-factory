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


func test_cover_drive_finishes_in_front_and_pushes_off_the_lead_foot() -> void:
	var sw := Swing.new()
	var ball := Vector3(0.0, 0.41, 0.42)
	ball.x = Swing.meets("cover_drive", ball)
	t.ok(sw.aim("cover_drive", ball), "cover drive")
	var finish := sw.at(0.30)
	t.ok(finish.bat_down.y > 0.55 and finish.bat_down.x > 0.25, "finish high and in front")
	t.ok(finish.foot_r.y > finish.foot_l.y + 0.025, "back heel raised")
	for hand: float in [1.0, -1.0]:
		var launch := finish.turned(-PI / 2.0)
		var stride := Moves.run_with_bat(0.47, 2.0)
		var start := OverPlay.Running.sprint(stride, launch, 0.47, 0.12, 0.14, 0.03, hand, 2.9)
		var foot := start.foot_l if hand > 0.0 else start.foot_r
		var home := launch.foot_l if hand > 0.0 else launch.foot_r
		t.ok((foot + Vector3(-0.03, 0.0, 0.14)).is_equal_approx(home), "no slide at push-off")


func test_stroke_finishes_and_timing() -> void:
	var tips := {}
	for name_: String in Shots.ALL:
		var balls := preload("res://tests/each_shot.gd").balls_for(BallRule.GROUNDS.street, name_)
		var to: Array = balls[0][1].to
		var ball := Vector3(0, to[1], to[0])
		ball.x = Swing.meets(name_, ball)
		var sw := Swing.new()
		sw.aim(name_, ball)
		var contact := sw.at(0.0)
		var finish := sw.at(0.34)
		var tip := finish.bat_at + finish.bat_down * 0.84
		for other: String in tips:
			t.ok(tip.distance_to(tips[other]) > 0.10, "%s and %s need distinct finishes" % [name_, other])
		tips[name_] = tip
		# A heavier bat changes follow-through time, never the impact.
		sw.way = 0.8
		t.ok(sw.at(0.0).bat_at.is_equal_approx(contact.bat_at), name_ + " grip at impact")
		t.ok(sw.at(0.425).bat_down.is_equal_approx(finish.bat_down), name_ + " heavy bat")
		# Switching away or missing must clear the previous action.
		sw.aim(name_, ball, true)
		var plain := Swing.new()
		plain.aim(name_, ball, true)
		t.ok(sw.at(0.34).bat_down.is_equal_approx(plain.at(0.272).bat_down), name_ + " miss")
	t.ok(tips.size() == 25, "all strokes covered")


func test_running_turn_and_crease_transition() -> void:
	var back := Pose.new()
	back.foot_l.y = 0.18
	t.same(OverPlay.Running.support(back, 1.0), -1.0, "push off grounded back foot")
	t.same(OverPlay.Running.support(back.mirrored(), -1.0), 1.0, "mirrored back foot")
	for step in 24:
		var phase := step / 24.0
		var run := Moves.run_with_bat(phase, 6.0)
		var p := OverPlay.Running.sprint(run.copy(), null, phase, 0.62, 2.6, 0, 1, 2.1)
		t.ok(p.bat_down.y < -0.45 and p.bat_at.y < 1.12, "low carry clear of the chest")
		var finish := OverPlay.Running.sprint(run.copy(), null, phase, 1.8, 12, 0, 1, 2.1)
		t.same(finish.bat_at, run.bat_at, "full control returned for grounding the bat")
		t.same(finish.hips, run.hips, "no change of balance at the crease")


func test_running_bat_touches_chalk() -> void:
	# Test actual mesh vertices, including the bevel around the rounded toe.
	var wood := Things.bat()
	var vertices: PackedVector3Array = wood.surface_get_arrays(0)[Mesh.ARRAY_VERTEX]
	var safe := Moves.run_with_bat(0.25, 6.0)
	Moves.reach_in(safe, 1.0)
	var dive := Moves.run_with_bat(0.75, 6.0)
	Moves.reach_in(dive, 1.0, 1.0)
	for side: float in [-1.0, 1.0]:
		var face := Vector3(side, 0, 0)
		for p: Pose in [Moves.touch_in(0.0), safe, dive]:
			var down := p.bat_down.normalized()
			t.same(StreetView.slide_bat(p.bat_at.y, down, face, 0.0), down, "normal carry")
			for lift: float in [0.0, 0.05, 0.09]:
				var grip := p.bat_at + Vector3.UP * lift
				var slide := StreetView.slide_bat(grip.y, down, face, 1.0)
				var frame := Solid.frame(grip, slide, face)
				var low := INF
				for vertex: Vector3 in vertices:
					low = minf(low, (frame * vertex).y)
				t.ok(absf(low) < 0.003, "toe at the crease %.4f" % low)


func test_cross_body_finish_releases_the_bat_in_front() -> void:
	# A leg glance can finish with the grip across the lead leg.
	var start := Moves.run_with_bat(0.25, 0.0)
	start.hips.y = 0.79
	start.bat_at = Vector3(0.24, 1.16, 0.31)
	start.bat_down = Vector3(0.57, -0.66, -0.49).normalized()
	start.bat_face = Vector3.FORWARD
	var run := Moves.run_with_bat(0.48, 3.0)
	var p := OverPlay.Running.sprint(run, start, 0.48, 0.13, 0.12, 0.04, 1.0, 3.2)
	t.ok(p.bat_down.z > 0.30, "the blade leads the knees during the handover")
	t.ok(p.foot_l.distance_to(start.foot_l + Vector3(0.04, 0, -0.12)) < 0.001, "the lead foot stays put")


func test_switching_strokes_keeps_the_contact_point() -> void:
	var rig := Rig.new().setup("you", false)
	var ball := Vector3(0, 0.38, 0.15)
	var step := Swing.new()
	step.aim("straight_drive", ball, false, true)
	var ready := step.row(-0.205)
	for name_: String in ["square_drive", "glance", "slash", "reverse_sweep", "ramp"]:
		var swing := Swing.new()
		ball.x = Swing.meets(name_, ball)
		t.ok(swing.aim(name_, ball), "available stroke " + name_)
		var hit := swing.at(0.0)
		var finish := swing.at(0.20)
		swing.come_from(ready, -0.08, 0.07, 0.24)
		swing.clear_grip(rig)
		var first := swing.at(-0.08, rig)
		t.ok(first.hips.distance_to(Clip.pose(ready).hips) < 0.0001, "no jump on selection")
		var mid := swing.at(-0.04, rig)
		for side in 2:
			var wrist := mid.hand_l if side == 0 else mid.hand_r
			var point := mid.point_l if side == 0 else mid.point_r
			var grip := wrist + rig._middle(side, point, mid.bat_down) - mid.bat_at
			t.ok(grip.cross(mid.bat_down).length() < 0.005, "centred grip on " + name_)
		var at := swing.at(0.0, rig)
		t.ok(at.bat_at.distance_to(hit.bat_at) < 0.0001, "contact height and line on " + name_)
		t.ok(at.bat_down.distance_to(hit.bat_down) < 0.0001, "contact angle on " + name_)
		t.ok(swing.at(0.20, rig).hips.distance_to(finish.hips) < 0.0001, "settled motion")
	rig.free()


func test_bat_clearance_leaves_a_planted_shoe_in_place() -> void:
	var rig := Rig.new().setup("you", false)
	var street := StreetView.new()
	for side in 2:
		var p := Moves.run_with_bat(0.25, 0.0)
		p.foot_l = Vector3(0.24, 0.075, 0.1)
		p.foot_r = Vector3(-0.24, 0.075, 0.1)
		p.toe_l = Vector3.BACK
		p.toe_r = Vector3.BACK
		rig.plant(p)
		rig.apply_now(p)
		t.ok(rig.foot_grounded(side), "shoe planted")
		var shoe := p.foot_l if side == 0 else p.foot_r
		# Start with the blade crossing the shin and no time to translate
		# the grip. The final clearance pass must respect the support leg.
		p.bat_at = shoe + Vector3(0.03, 0.78, 0)
		p.bat_down = Vector3.DOWN
		p.bat_face = Vector3.BACK
		var bat := p.bat_at
		street._apart = Vector3.ZERO
		street._apart_ms = Clock.ms()
		street._tip_was = p.bat_at + p.bat_down * 0.6
		t.ok(street._keep_apart(rig, p), "clear the blade")
		t.ok(shoe.is_equal_approx(p.foot_l if side == 0 else p.foot_r), "do not drag a planted shoe")
		t.ok(p.bat_down.distance_to(Vector3.DOWN) > 0.001 or bat.distance_to(p.bat_at) > 0.001, "move the bat")
	street.free()
	rig.free()
