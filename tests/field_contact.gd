extends SceneTree
## godot --headless --fixed-fps 60 -s tests/field_contact.gd
## Sample real street trajectories in the hands of outfielders, bowler
## and keeper. A spill has two independent contacts. Check both of them.

const CASES := [7, 42, 109, 5, 39, 53, 209, 25, 69, 54, 19, 46, 1, 35, 34, 159, 3, 4]
var checks := 0
var worst := 0.0
var failed := false


func _initialize() -> void:
	run.call_deferred()


func run() -> void:
	Clock.fixed = true
	Clock.step = 1.0 / 60.0
	Clock.now = 100000.0
	Store.folder = "user://field_check_"
	var main: Node = load("res://main.tscn").instantiate()
	root.add_child(main)
	await process_frame
	main.story.visible = false
	main.practice()
	var o: OverPlay = main.over
	main.process_mode = Node.PROCESS_MODE_DISABLED
	o.cam.make_current()
	for at: float in [2.0, 9.0, 18.0, 38.0]:
		o._cam_pos = Vector3(0.0, 1.0, at)
		o._cam_look = Vector3(0.0, 1.0, 0.0)
		o.view.place_ball(o._cam_look)
		o._aim_camera()
		var radius := o.view.ball.mesh.get_aabb().size.y * 0.5 * o.view.ball.scale.y
		if absf(radius - BallRule.BALL_R) > 0.0001:
			print("BALL radius at ", at, " m was ", radius)
			failed = true
	for hand: float in [1.0, -1.0]:
		o.set_hand(hand)
		for i: int in CASES:
			await delivery(o, i)
	print("FIELD ", checks, " contacts, max gap %.2f mm" % [worst * 1000.0])
	for audio: AudioStreamPlayer in main.find_children("*", "AudioStreamPlayer", true, false):
		audio.stop()
	main.queue_free()
	var deadline := Time.get_ticks_msec() + 150
	while Time.get_ticks_msec() < deadline:
		await process_frame
	quit(int(failed or checks != 54))


func delivery(o: OverPlay, i: int) -> void:
	var ground := BallRule.GROUNDS.street
	o._heard.clear()
	o._path.clear()
	o._ball = BallRule.make(ground, 0, i % 3, (i % 9 - 4) * 0.25, false, i)
	var a := float(BallRule.FIELD_STREET[i % 5][0]) + (i % 11 - 5) * 2.0
	var start: float = o._ball.flight * 1000.0 - BallRule.LEAD_MS + (i % 13 - 6) * 9
	var touch := {"start_ms": start, "angle": a, "stroke": BallRule.Stroke.BIG if i % 4 else BallRule.Stroke.NORMAL}
	var skill := {"timing": 0.5, "power": 0.5, "placing": 0.5}
	var r := BallRule.play(o._ball, touch, skill, ground, BallRule.FIELD_STREET)
	o._result = r
	for j in range(0, r.path.size(), 3):
		o._path.append(o.view.world(r.path[j], r.path[j + 1], r.path[j + 2]))
	o._plan_throw()
	o._let_it_fall()
	Rig.cut()
	o._idle_people(Clock.step)
	o.view.bowler.position = Vector3(0.52, 0, OverPlay.BOWLER_Z + Bowling.AFTER)
	o.state = OverPlay.State.AFTER
	o._decided = true
	for k in o._path.size():
		Clock.now += Clock.step * 1000
		await process_frame
		var s := k * Clock.step
		var p := o._flight_at(s)
		o._chase(s, p, Clock.step)
		for e: Array in r.events:
			if e[1] not in ["dropped", "gathered", "caught"] or k != roundi(float(e[0]) / Clock.step):
				continue
			checks += 1
			if o._who(e[2]) == o.view.keeper:
				# Returning to the runners looks up the pitch while the
				# lens is still following the keeper to the side.
				o._cam_pos = Vector3(-0.24 * o.view.hand, 3.63, 6.79)
				o._cam_look = Vector3(-0.60 * o.view.hand, 0.53, -3.10)
				o._aim_camera()
				if not o.view.keeper.visible:
					print("HIDDEN keeper ", i, " ", e, " hand ", o.view.hand)
					failed = true
			var gap := o._hands_of(e[2]).distance_to(p)
			worst = maxf(worst, gap)
			if o._who(e[2]) == null or gap > 0.015:
				print("UNREACHED seed ", i, " ", e, " hand ", o.view.hand, " gap ", gap)
				failed = true
