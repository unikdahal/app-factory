extends SceneTree
## Sample the final blade transform after the actual rig and grip solver.
## Use all library heights of each shot, both hands and the three lines.
## The offsets cover the bounds of OverPlay._build_shot, not touch timings.
func _initialize() -> void:
	run.call_deferred()


func run() -> void:
	var view := StreetView.new()
	root.add_child(view)
	view.build()
	Clock.fixed = true
	Clock.now = 1000.0
	await process_frame
	var radius := view.ball.mesh.get_aabb().size.x * 0.5
	print("ball mesh radius ", radius)
	var failed := false
	# With -- wide, also test the interpolated lines and both sides of
	# the recorded height. Include every original target in both modes.
	var wide := OS.get_cmdline_user_args().has("wide")
	var lines := [-0.30, -0.225, -0.15, -0.075, 0.0, 0.08, 0.16, 0.24, 0.32] if wide else Swing.LINES
	var offsets := [-0.05, 0.0, 0.05] if wide else [0.0]
	for hand: float in [1.0, -1.0]:
		view.set_hand(hand)
		var cases := 0
		var gaps := 0
		var maximum := 0.0
		var worst := ""
		for shot: String in Shots.ALL:
			for h in Swing.HEIGHTS.size():
				if MoveLibrary.shot(shot, h, 1) == null:
					continue
				for line: float in lines:
					for dy: float in offsets:
						for offset: float in [-0.09, 0.0, 0.13]:
							var ball := Vector3(0, Swing.HEIGHTS[h] + dy, line)
							ball.x = Swing.meets(shot, ball) + offset
							var swing := Swing.new()
							if not swing.aim(shot, ball):
								push_error("Missing swing " + shot)
								quit(1)
								return
							Clock.now += 500.0
							await process_frame
							Rig.cut()
							view.pose_solved(swing.at(0.0))
							var local := view.bat.to_local(view.world(line, ball.y, -ball.x))
							var gap := local.distance_to(local.clamp(Solid.LOW, Solid.HIGH)) - radius
							cases += 1
							if gap > 0.001:
								gaps += 1
							if gap > maximum:
								maximum = gap
								worst = "%s %s %s" % [shot, ball, local]
		failed = failed or cases == 0 or gaps > 0
		print("hand=", hand, " targets=", cases, " gaps_over_1mm=", gaps, " largest_m=", maximum, " worst=", worst)
	quit(int(failed))
