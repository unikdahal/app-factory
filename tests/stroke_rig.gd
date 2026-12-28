extends "res://tests/glitch.gd"
## A controlled pass through the batter's solved poses. No camera cuts,
## interruptions or other actors. Complements the live and replay check.
## godot --headless --fixed-fps 60 --path . -s tests/stroke_rig.gd

func go() -> void:
	Clock.fixed = true
	Clock.now = 1000.0
	Clock.step = 1.0 / 60.0
	var main: Node = load("res://main.tscn").instantiate()
	root.add_child(main)
	await process_frame
	o = main.over
	main.process_mode = Node.PROCESS_MODE_DISABLED
	var sw := Swing.new()
	for hand: float in [1.0, -1.0]:
		o.set_hand(hand)
		for shot: String in Shots.ALL:
			var choices := preload("res://tests/each_shot.gd").balls_for(BallRule.GROUNDS.street, shot)
			for variant in 3:
				var target: Array = choices[(3 * variant) % choices.size()][1].to
				var ball := Vector3(0, target[1], target[0])
				ball.x = Swing.meets(shot, ball) + [0.0, 0.13, -0.09][variant]
				if not sw.aim(shot, ball):
					push_error("No action for " + shot)
					quit(1)
					return
				mem.clear()
				Rig.cut()
				for f in range(-24, 44):
					Clock.now += Clock.step * 1000.0
					await process_frame
					var t := f / 60.0
					what = "%s hand %d variant %d at %.3f" % [shot, hand, variant, t]
					o.view.pose_solved(sw.at(t))
					look(o.view.batter, "batter", "bat " + shot, Clock.step)
					frames += 1
	for key: String in count:
		print("STROKE ", key, " ", count[key], " ", worst[key])
	print("STROKE frames ", frames, " issues ", count.size())
	for player: AudioStreamPlayer in main.find_children("*", "AudioStreamPlayer", true, false):
		player.stop()
	main.queue_free()
	var deadline := Time.get_ticks_msec() + 150
	while Time.get_ticks_msec() < deadline:
		await process_frame
	quit(int(not count.is_empty() or frames != 25 * 2 * 3 * 68))
