extends "res://tools/pictures.gd"
## Run at 60 Hz with -- what=each hand=1 or hand=-1. Each row contains
## requested shot, offset in ms, view, played shot, scored timing in ms,
## contact grade, closest frame in ms and lower bound on the gap in mm.

## Add ball_clock=1 to request precise scored timings, including on tutorial balls.

## Lower bound on separation. Test the plane of the closest box point
## against the ball's radius in that world direction, including squash.
func gap(v: StreetView) -> float:
	var local := v.bat.to_local(v.ball.global_position)
	var diff := v.ball.global_position - v.bat.to_global(local.clamp(Solid.LOW, Solid.HIGH))
	var support := (v.ball.global_basis.transposed() * diff.normalized()).length() * (v.ball.mesh.get_aabb().size.x * 0.5)
	return diff.length() - support

func run() -> void:
	Clock.fixed = true
	Clock.now = 100000.0
	Clock.step = 1.0 / 60.0
	main = load("res://main.tscn").instantiate()
	root.add_child(main)
	await process_frame
	main.story.visible = false
	main.practice()
	main.title.visible = false
	main.over.paused = false
	var o: OverPlay = main.over
	var e: RefCounted = load("res://tests/each_shot.gd").new()
	e.plan(Shots.ALL, 3, [0.0, -45.0, 45.0])
	var rows := {}
	var key := ""
	for frame in 130000:
		Clock.now += 1000.0 / 60.0
		await process_frame
		if o.state == OverPlay.State.DONE:
			main.practice()
			continue
		if not e.step(o):
			break
		if e.now_.is_empty() or not o._decided or o._shot == null:
			continue
		var replay := o.state == OverPlay.State.REPLAY
		if replay and o._film.n > 0:
			continue
		if not replay and o.state not in [OverPlay.State.FLIGHT, OverPlay.State.AFTER]:
			continue
		var s := o._film.s if replay else o._t(Clock.ms()) - o._contact
		if absf(s) > 0.04 or not o.view.ball.visible:
			continue
		key = "%s,%d,%s" % [e.now_[0],e.now_[2],"replay" if replay else "live"]
		var d := gap(o.view)
		if not rows.has(key) or d < rows[key][0]:
			rows[key] = [d, "%s,%s,%d,%s,%.2f,%.2f" % [key,o._result.shot,roundi(o._result.t),o._result.contact,s*1000,d*1000]]
	var failures := 0
	for k: String in rows:
		var record := String(rows[k][1])
		print("AUDIT ", record)
		var fields := record.split(",")
		var grade := int(fields[5])
		var hit := grade != BallRule.Contact.MISSED and grade != BallRule.Contact.LEFT
		if fields[0] != fields[3] or (hit and float(rows[k][0]) > 0.001):
			push_error("Shot or contact mismatch " + record)
			failures += 1
		if e.ball_clock and absi(int(fields[1]) - int(fields[4])) > 1:
			push_error("Timing mismatch " + record)
			failures += 1
	print("audited ",rows.size()," hand ",o.view.hand)
	quit(int(failures > 0 or rows.size() != Shots.ALL.size() * 6 or o.view.hand != float(a.hand)))
