extends SceneTree
## godot --headless --fixed-fps 60 -s tests/field_contact.gd
## Sample real street trajectories in the hands of outfielders, bowler
## and keeper. A spill has two independent contacts. Check both of them.

const CASES := [7, 42, 109, 5, 39, 53, 209, 25, 69, 54, 19, 46, 1, 35, 34, 159, 3, 4]
var checks := 0
var worst := 0.0
var failed := false
var frames := 0
var contacts := 0
var pan := 0.0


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
	o.hud.size = Vector2(360, 800)
	for at: float in [2.0, 9.0, 18.0, 38.0]:
		o._cam_pos = Vector3(0.0, 1.0, at)
		o._cam_look = Vector3(0.0, 1.0, 0.0)
		o.view.place_ball(o._cam_look)
		o._aim_camera()
		var radius := o.view.ball.mesh.get_aabb().size.y * 0.5 * o.view.ball.scale.y
		# Near him it has its true size. Far away it may look up to a third larger, or nobody finds it on a phone.
		if absf(radius - BallRule.BALL_R) > 0.0001 and (at < 20.0 or radius > BallRule.BALL_R * 1.34 or radius < BallRule.BALL_R):
			print("BALL radius at ", at, " m was ", radius)
			failed = true
	for hand: float in [1.0, -1.0]:
		o.set_hand(hand)
		for i: int in CASES:
			await delivery(o, i)
	print("FIELD ", checks, " contacts, max gap %.2f mm" % [worst * 1000.0])
	if OS.get_cmdline_user_args().has("wide"):
		for hand: float in [1.0, -1.0]:
			o.set_hand(hand)
			for i in 500:
				sweep(o, i)
		print("FRAMING ", contacts, " contacts in ", frames, " frames, peak pan %.1f deg/s" % pan)
		if contacts < 500:
			failed = true
	for audio: AudioStreamPlayer in main.find_children("*", "AudioStreamPlayer", true, false):
		audio.stop()
	main.queue_free()
	var deadline := Time.get_ticks_msec() + 150
	while Time.get_ticks_msec() < deadline:
		await process_frame
	quit(int(failed or checks != 54))


func set_up(o: OverPlay, i: int) -> Dictionary:
	var ground := BallRule.GROUNDS.street
	o._heard.clear()
	o._path.clear()
	o._ball = BallRule.make(ground, 0, i % 3, (i % 9 - 4) * 0.25, false, i)
	var a := float(BallRule.FIELD_STREET[i % 5][0]) + (i % 11 - 5) * 2.0
	var start: float = o._ball.flight * 1000.0 - BallRule.LEAD_MS + (i % 13 - 6) * 9
	var touch := {"start_ms": start, "angle": a, "stroke": BallRule.Stroke.BIG if i % 4 else BallRule.Stroke.NORMAL}
	var skill := {"timing": 0.5, "power": 0.5, "placing": 0.5}
	var r := BallRule.play(o._ball, touch, skill, ground, BallRule.FIELD_STREET)
	return r


func prepare(o: OverPlay, r: Dictionary) -> void:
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
	o._settle_camera()


func delivery(o: OverPlay, i: int) -> void:
	var r := set_up(o, i)
	prepare(o, r)
	var touch_at := o._parry_time if o._parry_time >= 0.0 else float(r.gather_at)
	for k in o._path.size():
		Clock.now += Clock.step * 1000
		await process_frame
		var s := k * Clock.step
		var p := o._flight_at(s)
		o._chase(s, p, Clock.step)
		var margin := track(o, i, s, p, s >= touch_at - 0.4)
		for e: Array in r.events:
			if e[1] not in ["dropped", "gathered", "caught"] or k != roundi(float(e[0]) / Clock.step):
				continue
			checks += 1
			if margin < 0.20:
				print("EDGE seed ", i, " at ", s, " hand ", o.view.hand)
				failed = true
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


## Smallest distance to an edge, as a fraction of the phone picture.
func track(o: OverPlay, i: int, s: float, ball: Vector3, receiving: bool) -> float:
	var before := -o.cam.basis.z
	o._follow(ball, s, Clock.step)
	var speed := rad_to_deg(before.angle_to(-o.cam.basis.z)) / Clock.step
	pan = maxf(pan, speed)
	if speed > 180.1:
		print("PAN seed ", i, " at ", s, " degrees/s ", speed)
		failed = true
	var eye := o.cam.to_local(ball)
	var height := -eye.z * tan(deg_to_rad(o.cam.fov * 0.5))
	var margin := -1.0
	if height > 0.001:
		margin = 0.5 - maxf(absf(eye.x) / o.hud.size.aspect(), absf(eye.y)) / (2.0 * height)
	if receiving and margin < 0.0:
		print("LOST seed ", i, " at ", s, " hand ", o.view.hand)
		failed = true
	return margin


## Camera-only sweep. Leave the ball at pickup for half a second to
## check the turn back to the crease without animating a throw.
func sweep(o: OverPlay, i: int) -> void:
	var r := set_up(o, i)
	if r.gather_at < 0.0 or r.out in [BallRule.Out.BOWLED, BallRule.Out.CAUGHT_BEHIND] or r.contact in [BallRule.Contact.MISSED, BallRule.Contact.LEFT]:
		return
	prepare(o, r)
	var first := o._parry_time if o._parry_time >= 0.0 else float(r.gather_at)
	for k in o._path.size() + 30:
		Clock.now += Clock.step * 1000.0
		var s := k * Clock.step
		var receiving := s >= first - 0.4 and s <= maxf(first, r.gather_at)
		var margin := track(o, i, s, o._flight_at(s), receiving)
		if receiving:
			frames += 1
		if k == roundi(first / Clock.step) or (o._parry_time >= 0.0 and k == o._path.size() - 1):
			contacts += 1
			if margin < 0.20:
				print("EDGE seed ", i, " at ", s, " hand ", o.view.hand)
				failed = true
