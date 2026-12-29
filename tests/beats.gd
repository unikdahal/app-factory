extends SceneTree
## Everybody who calls something during a match says it with his body and moves his mouth. And the second bowler bowls his over.
## godot --headless --fixed-fps 60 --path . -s tests/beats.gd

var bad := 0
var over: OverPlay


func _init() -> void:
	go()


func wrong(text: String) -> void:
	bad += 1
	print("  WRONG  ", text)


func go() -> void:
	Store.folder = "user://beats_"
	for i in 2:
		DirAccess.remove_absolute(Store.folder + "career_%d.json" % i)
	var two := "chapter=2" in OS.get_cmdline_user_args()
	Store.data = {"balls": 0}
	Clock.fixed = true
	Clock.now = 1000.0
	Clock.step = 1.0 / 60.0
	var main: Node = load("res://main.tscn").instantiate()
	root.add_child(main)
	await process_frame
	# main reads what is saved. So what the test needs comes after it.
	Store.data = {"balls": 0, "chapter": 0} if not two else {"balls": 400, "story": Career.STORY, "lesson": true, "seen": Career.book_of(0).scenes.keys(), "chapter": 1, "marks": {"took_bablu": 1}}
	main.story.visible = false
	main.practice()
	for i in 90:
		await tick()
	var o: OverPlay = main.over
	over = o
	var lines := 0
	for m: Dictionary in Career.matches():
		if OS.get_environment("ONLY") != "" and m.id != OS.get_environment("ONLY"):
			continue
		if two:
			o.view.cast_match(m.vs, m.get("runs", "bablu"), m.get("guest", ""), m.get("then", {}).get("who", ""), Career.field_of(m).size(), m)
		else:
			o.view.cast_match(m.vs, "bablu", m.get("guest", ""), m.then.who)
		o.opening = false
		o.plan = m.duplicate()
		o.plan.lost = 0
		if m.get("tell", "") == "shoe":
			await _check_shoe(o, m.id)
		o.plan.beats = []
		o.start_over(5)
		for i in 20:
			await tick()
		for b: Dictionary in m.beats:
			var n := int(String(b.when).trim_prefix("ball")) - 1 if String(b.when).begins_with("ball") else 0
			o.view.change_bowler(Career.bowls(m, n).who)
			o._ready_in = 99.0
			for i in 30:
				await tick()
			var r := o.view.somebody(b.who)
			lines += 1
			if r == null and two and b.who in ["you", "machine", "omi", "neel", "kanta", "bablu", "rafi", "tej"]:
				continue                                             # at the school they also call from behind the rope
			if r == null:
				wrong("%s: %s says \"%s\" but isn't here" % [m.id, b.who, b.text])
				continue
			o.plan.beats = [b]
			o._told.clear()
			o._ready_in = 99.0
			o._tell(b.when)
			var from := _marks(r)
			var far := [0.0, 0.0, 0.0]
			var fast := 0.0
			var mouth := 0.0
			var was := from
			var before := from                       # who stands far away moves in every second picture only
			for i in 150:
				await tick()
				var now := _marks(r)
				for k in 3:
					far[k] = maxf(far[k], (now[k] as Vector3).distance_to(from[k]))
					if k > 0:
						fast = maxf(fast, (now[k] as Vector3).distance_to(before[k]) * 30.0)
				mouth = maxf(mouth, 1.0 if r.talk else 0.0)
				before = was
				was = now
			if r != o.view.partner and maxf(far[1], far[2]) < 0.12:
				wrong("%s: %s says \"%s\" and no hand goes up (%.2f m)" % [m.id, b.who, b.text, maxf(far[1], far[2])])
			if far[0] < 0.012:
				wrong("%s: %s says \"%s\" with a still head (%.3f)" % [m.id, b.who, b.text, far[0]])
			if fast > 6.5:
				wrong("%s: %s throws his hand with %.1f m/s at \"%s\"" % [m.id, b.who, fast, b.text])
			if mouth < 1.0:
				wrong("%s: %s says \"%s\" with a shut mouth" % [m.id, b.who, b.text])
			for i in 130:
				await tick()
			if r.speech != null or r.talk:
				wrong("%s: %s never stops talking" % [m.id, b.who])
		# The second bowler: nobody is on the ground twice.
		for n in int(m.balls):
			var w := Career.bowls(m, n)
			o.view.change_bowler(w.who)
			if w.who == "machine":
				continue
			if o.view.bowler.who != w.who or not o.view.bowler.visible:
				wrong("%s ball %d: %s doesn't bowl" % [m.id, n + 1, w.who])
			var here := {}
			for r: Rig in o.view.fielders + [o.view.bowler, o.view.partner]:
				# A school has nine in the field and five faces for the ones without a name.
				if here.has(r.who) and not (two and r.who in ["p1", "p2", "p3", "p4", "p5"]) or not r.visible:
					wrong("%s ball %d: %s is there twice, or not at all (%s)" % [m.id, n + 1, r.who, (o.view.fielders + [o.view.bowler, o.view.partner]).map(func(f: Rig) -> String: return f.who if f.visible else f.who + "-")])
				here[r.who] = true
	print("BEATS  %d lines, %d wrong" % [lines, bad])
	quit(1 if bad > 0 else 0)


func tick() -> void:
	if over != null:
		over._ready_in = 99.0
	Clock.now += 1000.0 / 60.0
	await process_frame


func _marks(r: Rig) -> Array:
	var t := r.global_transform
	return [t * (r.head_at + r._g[4].z * 0.12), t * r.hand_l.origin, t * r.hand_r.origin]


## A speaking bowler still needs both hands. After a miss he must also
## receive the return before starting the same uninterrupted close-up.
func _check_shoe(o: OverPlay, id: String) -> void:
	o.start_over(5)
	o._intro = -1.0
	o._ties = true
	o._back = 0.0 if id == "s12" else -1.0
	var r := o.view.bowler
	var frames := 0
	var narrow := INF
	var wide := 0.0
	var size := root.get_visible_rect().size
	for i in 210:
		Clock.now += 1000.0 / 60.0
		await process_frame
		if o.state == OverPlay.State.RUN_UP:
			break
		if not o.shoe_close:
			continue
		frames += 1
		var a := o.cam.unproject_position(r.global_transform * r.holds(0)) / size
		var b := o.cam.unproject_position(r.global_transform * r.holds(1)) / size
		var toe := o.cam.unproject_position(r.global_transform * r.skeleton.get_bone_global_pose(21).origin) / size
		for point: Vector2 in [a, b, toe]:
			if not Rect2(0.05, 0.36, 0.90, 0.51).has_point(point):
				wrong("%s: hand or shoe outside the clear part of the picture %s" % [id, point])
				return
		narrow = minf(narrow, absf(a.x - b.x))
		wide = maxf(wide, absf(a.x - b.x))
	print("SHOE  %s  %d close frames, pull %.3f of the width" % [id, frames, wide - narrow])
	if frames < 55 or wide - narrow < 0.18:
		wrong("%s: knot hidden or too small, %d frames, pull %.3f" % [id, frames, wide - narrow])
	if o.state != OverPlay.State.RUN_UP or o.shoe_close or o.cam.position.z < 0.0:
		wrong("%s: return to the crease before the run-up" % id)
