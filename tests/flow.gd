extends SceneTree
## Is the picture smooth? Plays balls of every kind and looks at everybody in every frame: nobody may jump, turn round in one
## picture or stand inside somebody else, as long as the picture isn't dark. A phone can't tell us that, but numbers can.
## godot --headless --fixed-fps 60 --path . -s tests/flow.gd -- what=life balls=200

const FASTEST := {"batter": 17.0, "partner": 14.0, "bowler": 15.5, "fielder": 15.0, "ball": 60.0, "camera": 22.0}
var worst := {}
var bad := 0
var told := {}
var o_s := 0.0                          # seconds since the hit


func _initialize() -> void:
	go.call_deferred()


## Bodies move inside their node, so we look at the head.
func head(r: Rig) -> Vector3:
	return r.transform * r.head_at


func see(name_: String, kind: String, now: Vector3, was: Dictionary, dt: float, what: String) -> void:
	if was.has(name_):
		var v: float = now.distance_to(was[name_]) / dt
		if v > worst.get(kind, [0.0])[0]:
			worst[kind] = [snappedf(v, 0.1), what]
		# A swing turns the shoulders fast, but the head stays calm over it.
		var most: float = 12.0 if kind == "batter" and (what.begins_with("FLIGHT") or absf(o_s) < 0.1) else FASTEST[kind]
		if v > most:
			bad += 1
			var k := kind + what.left(18)
			if not told.has(k) or kind in ["batter", "partner"]:
				told[k] = true
				print("JUMP %s %.1f m/s  %s  by %s" % [name_, v, what, now - was[name_]])
	was[name_] = now


func go() -> void:
	var want := 200
	var dice := 12
	for s in OS.get_cmdline_user_args():
		if s.begins_with("balls="):
			want = int(s.split("=")[1])
		if s.begins_with("seed="):
			dice = int(s.split("=")[1])
	Store.folder = "user://flow_"
	for i in 2:
		DirAccess.remove_absolute(Store.folder + "career_%d.json" % i)
	Clock.fixed = true
	Clock.now = 1000.0
	Clock.step = 1.0 / 60.0
	var main: Node = load("res://main.tscn").instantiate()
	root.add_child(main)
	await process_frame
	main.story.visible = false
	main.practice()
	var o: OverPlay = main.over
	var d := Dice.new(dice)
	var was := {}
	var balls := 0
	var played := {}
	var calls := 0
	var seconds := 0.0
	var inside := 0
	var tally := {"run out": 0}
	o.ball_done.connect(func(r: Dictionary) -> void:
		if not r.is_empty():
			var key: String = "out %d" % r.out if r.out != 0 else "runs %d" % r.runs
			tally[key] = int(tally.get(key, 0)) + 1
			tally["run out"] += int(r.out == BallRule.Out.RUN_OUT))
	while balls < want:
		Clock.now += 1000.0 / 60.0
		seconds += 1.0 / 60.0
		await process_frame
		if o.state == OverPlay.State.DONE:
			main.practice()
			was.clear()
			continue
		if o.state == OverPlay.State.FLIGHT and not played.has(o._release):
			var at: float = o._release + o._ball["flight"] * 1000.0 - BallRule.LEAD_MS
			if Clock.ms() >= at - 60.0:
				played[o._release] = true
				balls += 1
				at += d.between(-70.0, 70.0)
				var a := deg_to_rad(float(BallRule.natural_sides(o._ball, o._move_to)[0]) + d.between(-30.0, 30.0))
				var v := Vector2(sin(a) * o.view.hand, -cos(a)) * o.thumb.dp
				o.touch(0, at - 300.0, Vector2(300, 900))
				for k in 8:
					o.touch(2, at + k * 9.0, Vector2(300, 900) + v * lerpf(10.0, [60.0, 90.0, 75.0, 40.0, 140.0][balls % 5], k / 7.0))
				o.touch(1, at + 80.0, Vector2(300, 900) + v * 90.0)
		if o._offered > 0.3 and d.chance(0.04):
			o.call_run()
			calls += 1
		if main.hud.shade > 0.93 or o.state == OverPlay.State.REPLAY or o.cut_at >= Engine.get_process_frames() - 1:   # a cut is a cut
			was.clear()
			continue
		o_s = o._t(Clock.ms()) - o._contact
		var what: String = "%s ball %d %s %s" % [OverPlay.State.keys()[o.state], balls, o._result.get("shot", o._shot_name if "_shot_name" in o else ""), "s=%.2f gather=%s high=%.2f runs=%s out=%s legs=%s" % [o._t(Clock.ms()) - o._contact, o._result.get("gather_at"), o._path[-1].y if o._path.size() > 0 else 0.0, o._result.get("runs"), o._result.get("out"), o._result.get("legs", [])]]
		see("batter", "batter", head(o.view.batter), was, 1.0 / 60.0, what)
		see("partner", "partner", head(o.view.partner), was, 1.0 / 60.0, what)
		see("bowler", "bowler", head(o.view.bowler), was, 1.0 / 60.0, what)
		for i in o.view.fielders.size():
			see("fielder %d" % i, "fielder", head(o.view.fielders[i]), was, 1.0 / 60.0, what)
		if o.view.ball.visible:
			see("ball", "ball", o.view.ball.position, was, 1.0 / 60.0, what)
		else:
			was.erase("ball")
		see("camera", "camera", o.cam.position, was, 1.0 / 60.0, what)
		var all := [o.view.batter, o.view.partner, o.view.bowler]
		for i in 3:
			for j in range(i + 1, 3):
				if all[i].position.distance_to(all[j].position) < 0.38:
					inside += 1
					if not told.has("in%d%d" % [i, j]):
						told["in%d%d" % [i, j]] = true
						print("INSIDE ", i, " ", j, " ", all[i].position, " ", all[j].position, " ", what)
	print("FASTEST ", worst)
	print("BALLS ", balls, "  seconds a ball %.1f" % (seconds / balls), "  runs called ", calls, "  ", tally)
	print("FLOW ", "smooth" if bad <= balls / 150 and inside == 0 else "BROKEN: %d jumps, %d frames inside somebody" % [bad, inside])
	if bad > balls / 150 or inside > 0:           # one in 150 balls may twitch: a flick that is read in the same moment as it hits
		print("::error title=Flow::%d jumps, %d frames inside somebody" % [bad, inside])
	quit(int(bad > balls / 150 or inside > 0))
