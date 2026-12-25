extends SceneTree
## Looks for what an eye calls a glitch, in every picture of a real match, on the bones as they are drawn: a foot that slides while it stands,
## a foot or a bat in the ground, a hand that isn't on the bat, a bat in a body, a wrist or an elbow that can't be, a joint that pops.
## Small findings are counted and may be there, less than one in two hundred pictures. A bad one, or too many small ones, breaks the build.
## godot --headless --fixed-fps 60 --path . -s tests/glitch.gd -- balls=120 [hand=-1] [seed=5] [verbose]
## each=all plays every shot of the book three times, with its replay. each=pull,cut only these.

const LIMIT := {"slide": 0.035, "under": 0.030, "hand off": 0.020, "bat in body": 0.015, "bat in ground": 0.03, "arm in body": 0.035, "wrist": 0.35, "pop": 11.0, "knee pop": 11.0, "stretch": 0.025}
## What nobody could overlook.
const BAD := {"slide": 0.30, "under": 0.09, "hand off": 0.13, "bat in body": 0.09, "bat in ground": 0.10, "arm in body": 0.155, "pop": 34.0, "knee pop": 34.0, "stretch": 0.16}
var bad := {}
var sum := {}
var worst := {}
var count := {}
var frames := 0
var mem := {}
var o: OverPlay
var what := ""
var verbose := false


func _initialize() -> void:
	go.call_deferred()


func tell(kind: String, who: String, phase: String, by: float) -> void:
	if by <= LIMIT[kind]:
		return
	var k := "%-13s %-8s %s" % [kind, who, phase]
	count[k] = int(count.get(k, 0)) + 1
	if by > float(worst.get(k, [0.0])[0]):
		worst[k] = [snappedf(by, 0.001), what]
	if by > float(BAD.get(kind, 1.0e9)):
		bad[k] = "%.2f %s" % [by, what]
	if verbose:
		print("  ", k, " %.3f  " % by, what)


static func to_line(p: Vector3, a: Vector3, b: Vector3) -> float:
	var d := b - a
	return p.distance_to(a + d * clampf((p - a).dot(d) / maxf(d.length_squared(), 0.00001), 0.0, 1.0))


func look(r: Rig, who: String, phase: String, dt: float) -> void:
	if r == null or not r.is_visible_in_tree():
		mem.erase(who)
		return
	var at := func(i: int) -> Vector3: return r.transform * r.skeleton.get_bone_global_pose(i).origin
	var m: Dictionary = mem.get(who, {})
	var now := {}
	var grow := r.scale.x
	# Feet. The sole is known from the rest of the body.
	for s in 2:
		var ankle: Vector3 = at.call(13 + s * 3)
		var toe: Vector3 = at.call(21 + s)
		var shoe := r.lift + 0.075 - r.rest[13].y                 # the body stands a little higher than it was made: its soles
		var sole := ankle.y - (r.rest[13].y + shoe) * grow
		var tip := toe.y - (r.rest[21].y + shoe) * grow
		var low := minf(sole, tip)
		tell("under", who, phase, -low)
		var name_ := "f%d" % s
		now[name_] = [toe, low, ankle]
		if m.has(name_):
			var was: Vector3 = m[name_][0]
			var step := Vector2(toe.x - was.x, toe.z - was.z).length()
			var step2 := Vector2(ankle.x - m[name_][2].x, ankle.z - m[name_][2].z).length()
			# It stands when toe and heel hardly move up or down and it is on the ground. A foot may turn on its toes.
			if tip < 0.018 and m[name_][3] < 0.018 and absf(toe.y - was.y) / dt < 0.12:
				var slid: float = m[name_][4] + minf(step, step2 + 0.002)
				now[name_] = [toe, low, ankle, tip, slid]
				tell("slide", who, phase, slid)
				if verbose and (step > 0.0015) and OS.has_environment("FEET") and who.begins_with(OS.get_environment("FEET")):
					print("FOOT ", who, " ", "LR"[s], " slid %.3f toe %.4f ankle %.4f tip %.3f sole %.3f  " % [slid, step, step2, tip, sole], phase, " ", what.split("shot=")[0])
				sum[who + " slid"] = float(sum.get(who + " slid", 0.0)) + minf(step, step2 + 0.002)
			else:
				now[name_] = [toe, low, ankle, tip, 0.0]
		else:
			now[name_] = [toe, low, ankle, tip, 0.0]
	# Joints that pop: how fast elbows and knees go, seen from the hips, more than what is at their two ends.
	var ends := [[6, 5, 7], [9, 8, 10], [12, 11, 13], [15, 14, 16]]
	for e in 4:
		var q: Vector3 = at.call(ends[e][0])
		var a: Vector3 = at.call(ends[e][1])
		var b: Vector3 = at.call(ends[e][2])
		var name_ := "j%d" % e
		now[name_] = [q, a, b]
		if m.has(name_):
			var v := q.distance_to(m[name_][0]) / dt
			var u := maxf(a.distance_to(m[name_][1]), b.distance_to(m[name_][2])) / dt
			tell("pop" if e < 2 else "knee pop", who, phase, v - u)
	mem[who] = now
	if not (who in ["batter", "partner"]):
		return
	var stick: MeshInstance3D = o.view.bat if who == "batter" else o.view.partner_bat
	var tr := r.transform * stick.transform
	var up := tr.basis.y.normalized()
	var top := tr.origin - up * 0.055 * grow
	tell("bat in ground", who, phase, -(top - up * 0.84 * grow).y)
	# Each closed hand lies on the handle.
	var two := phase.begins_with("bat")
	for s in 2:
		if s == 0 and not two:
			continue
		var h := (r.transform * r.holds(s))
		tell("hand off", who, phase, to_line(h, top + up * 0.10, top - up * 0.36))
	# The blade against the body as it is drawn: a box against the balls that fill him.
	if who == "batter":
		var d := Solid.deepest(Solid.body(r), stick.transform)
		if d[0] > 0.0:
			tell("bat in body", who + " " + ["leg", "body", "arm", "head"][Solid.BALLS[d[3]][5]], phase, d[0])
	# The blade against legs, body and head.
	var parts := [[11, 12, 0.070, "thigh"], [14, 15, 0.070, "thigh"], [12, 13, 0.050, "shin"], [15, 16, 0.050, "shin"], [1, 3, 0.115, "body"], [4, 4, 0.085, "head"]]
	for p: Array in parts if who != "batter" else []:
		var a: Vector3 = at.call(p[0])
		var b: Vector3 = at.call(p[1])
		if p[3] == "head":
			a = r.transform * r.head_at
			b = a
		var deep := 0.0
		for i in 10:
			deep = maxf(deep, float(p[2]) * grow - to_line(top - up * (0.26 + 0.06 * i) * grow, a, b))
		tell("bat in body", who + " " + p[3], phase, deep)
	if two:
		var c := r.skeleton.get_bone_global_pose(2)
		for s in 2:
			var f := 5 + s * 3
			var a: Vector3 = r.skeleton.get_bone_global_pose(f).origin
			var j: Vector3 = r.skeleton.get_bone_global_pose(f + 1).origin
			var w: Vector3 = r.skeleton.get_bone_global_pose(f + 2).origin
			for k in 4:
				var p := j.lerp(w, k / 3.0)
				var l := c.basis.inverse() * (p - r._ribs)
				if l.y > -0.28 and l.y < 0.16:
					tell("arm in body", who, phase, (1.0 - Vector2(l.x / (r._wide + 0.02), (l.z - r._ribs_z) / 0.135).length()) * 0.135)
			# Wrist: the angle between forearm and hand.
			var hand := r._g[f + 2] * (r._way[s])
			tell("wrist", who, phase + " LR"[s + 1], (w - j).normalized().angle_to(hand) - 1.05)
			var want: Vector3 = o.view.batter_shown.hand_l if s == 0 else o.view.batter_shown.hand_r
			tell("stretch", who, phase, w.distance_to(want))


func go() -> void:
	var want := 120
	var start := 12
	var hand := 1.0
	for s in OS.get_cmdline_user_args():
		if s.begins_with("balls="): want = int(s.split("=")[1])
		if s.begins_with("seed="): start = int(s.split("=")[1])
		if s.begins_with("hand="): hand = float(s.split("=")[1])
		if s == "verbose": verbose = true
	Store.folder = "user://glitch_"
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
	o = main.over
	var d := Dice.new(start)
	var balls := 0
	var played := {}
	var each: RefCounted = null
	for a in OS.get_cmdline_user_args():
		if a.begins_with("each="):
			each = load("res://tests/each_shot.gd").new()
			var names := a.split("=")[1]
			each.plan(Shots.ALL if names == "all" else Array(names.split(",")), 3, [0.0, -45.0, 45.0])
	while balls < want or each != null:
		if hand < 0.0 and o.view.hand > 0.0:
			o.set_hand(-1.0)
		Clock.now += 1000.0 / 60.0
		await process_frame
		if o.state == OverPlay.State.DONE:
			main.practice()
			mem.clear()
			continue
		if each != null:
			if not each.step(o):
				break
		elif o.state == OverPlay.State.FLIGHT and not played.has(o._release):
			var at: float = o._release + o._ball["flight"] * 1000.0 - BallRule.LEAD_MS
			if Clock.ms() >= at - 60.0:
				played[o._release] = true
				balls += 1
				if balls % 9 == 0:
					continue                                          # he leaves this one
				at += d.between(-70.0, 70.0)
				var a := deg_to_rad(float(BallRule.natural_sides(o._ball, o._move_to)[0]) + d.between(-30.0, 30.0))
				var v := Vector2(sin(a) * o.view.hand, -cos(a)) * o.thumb.dp
				o.touch(0, at - 300.0, Vector2(300, 900))
				for k in 8:
					o.touch(2, at + k * 9.0, Vector2(300, 900) + v * lerpf(10.0, [60.0, 90.0, 75.0, 40.0, 140.0][balls % 5], k / 7.0))
				o.touch(1, at + 80.0, Vector2(300, 900) + v * 90.0)
		if o._offered > 0.3 and each == null and d.chance(0.04):
			o.call_run()
		if main.hud.shade > 0.93 or o.cut_at >= Engine.get_process_frames() - 1 or Engine.get_process_frames() <= Rig.hard_until + 1:
			mem.clear()
			continue
		frames += 1
		var s := o._t(Clock.ms()) - o._contact
		if o.state == OverPlay.State.REPLAY:
			s = o._film.s
		var hit: bool = o._shot != null
		var phase := "bat wait"
		if o.state == OverPlay.State.REPLAY:
			phase = "bat replay" if not o._heard.has("lets_go") else "replay ease"
		elif o.on_him:
			phase = "salute"
		elif o._run_from != null:
			phase = "run"
		elif o._heard.has("lets_go"):
			phase = "ease"
		elif hit:
			phase = "bat swing" if s < 0.12 else ("bat after" if s < 0.9 else "bat late")
		elif o._feet > 0.0:
			phase = "bat feet"
		if each != null:
			phase += " " + String(each.now_[0])
		what = "%s ball %d seed %s s=%.2f shot=%s len=%s to=(%.2f %.2f) lead=%.2f out=%s fielder=%s gather=%s" % [OverPlay.State.keys()[o.state], balls, o._ball.get("seed"), s, o._result.get("shot", ""), o._ball.get("length"), o._ball.get("to", [0, 0])[0], o._ball.get("to", [0, 0])[1],
			o._contact - o._swing_ms / 1000.0 if hit else 0.0, o._result.get("out"), o._result.get("fielder"), o._result.get("gather_at")]
		look(o.view.batter, "batter", phase, 1.0 / 60.0)
		look(o.view.partner, "partner", "run" if o._run_from != null else "waits", 1.0 / 60.0)
		look(o.view.bowler, "bowler", OverPlay.State.keys()[o.state] + ("" if o._t(Clock.ms()) < -0.56 else " bowls" if o._t(Clock.ms()) < 0.95 else " after"), 1.0 / 60.0)
		for i in o.view.fielders.size():
			var busy: bool = o.state in [OverPlay.State.AFTER, OverPlay.State.CUT] and i == o._result.get("fielder", -1)
			look(o.view.fielders[i], "field%d" % i, ("busy " + ("before" if s < float(o._result.get("gather_at", 0.0)) else "after")) if busy else OverPlay.State.keys()[o.state], 1.0 / 60.0)
	var keys := count.keys()
	keys.sort_custom(func(a: String, b: String) -> bool: return count[a] > count[b])
	var total := 0
	for k: String in keys:
		total += count[k]
		print("GLITCH %5d x  %-46s worst %-7s %s" % [count[k], k, worst[k][0], worst[k][1]])
	print("SLID ", sum)
	var part := 100.0 * total / maxf(1.0, frames)
	print("GLITCHES %d in %d pictures (%.1f in 100), %d bad" % [total, frames, part, bad.size()])
	for k: String in bad:
		print("::error title=Glitch::%s %s" % [k, bad[k]])
	if part > 0.5:
		print("::error title=Glitch::%.1f findings in 100 pictures" % part)
	quit(int(part > 0.5 or not bad.is_empty()))
