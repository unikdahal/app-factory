extends SceneTree
## A phone that stumbles: pictures take 16 to 350 ms. The bat must stay in the hands all the same.
## godot --headless --fixed-fps 30 --path . -s tests/hitch.gd -- what=life


func _initialize() -> void:
	go.call_deferred()


func go() -> void:
	Store.folder = "user://hitch_"
	Clock.fixed = true
	Clock.now = 1000.0
	var main: Node = load("res://main.tscn").instantiate()
	root.add_child(main)
	await process_frame
	main.story.visible = false
	main.practice()
	var o: OverPlay = main.over
	var worst := 0.0
	var off := 0.0
	var when := ""
	var balls := 0
	var done := {}
	var d := Dice.new(5)
	while balls < 150:
		var step: float = [16.0, 33.0, 120.0, 350.0][d.pick(4)]
		Clock.step = minf(step / 1000.0, 0.1)
		Clock.now += step
		await process_frame
		if o.state == OverPlay.State.DONE:
			main.practice()
			continue
		var at: float = o._release + o._ball["flight"] * 1000.0 - BallRule.LEAD_MS
		if o.state == OverPlay.State.FLIGHT and not done.has(o._release) and Clock.ms() >= at:
			done[o._release] = true
			balls += 1
			at += d.between(-60.0, 60.0)
			var a := d.between(-3.1, 3.1)
			var v := Vector2(sin(a), -cos(a)) * o.thumb.dp
			o.touch(0, at - 300.0, Vector2(300, 900))
			for k in 8:
				o.touch(2, at + k * 9.0, Vector2(300, 900) + v * lerpf(10.0, [60.0, 90.0, 150.0][balls % 3], k / 7.0))
			o.touch(1, at + 80.0, Vector2(300, 900) + v * 90.0)
		if o.state in [OverPlay.State.FLIGHT, OverPlay.State.AFTER, OverPlay.State.RUN_UP]:
			# He may step away as far as he likes: the bat goes with him. His lower hand is on the handle in every picture.
			var r: Rig = o.view.batter
			var t: Transform3D = o.view.bat.transform
			var up := t.basis.y.normalized()
			var top := t.origin - up * 0.055
			var hand := r.holds(1 if o.view.hand > 0.0 else 0)
			var on := hand.distance_to(top - up * clampf((top - hand).dot(up), -0.10, 0.36))
			var far := t.origin.distance_to(r.ribs())
			if on > off:
				off = on
				when = "%s s=%.2f shot=%s step=%d" % [OverPlay.State.keys()[o.state], o._t(Clock.ms()) - o._contact, o._result.get("shot"), int(step)]
			worst = maxf(worst, far)
	print("BAT at most %.2f m from his chest, %.3f m between hand and handle  %s" % [worst, off, when])
	var bad := worst > 1.05 or off > 0.09
	if bad:
		print("::error title=Bat::%.2f m from his chest, %.3f m from his hand  %s" % [worst, off, when])
	quit(int(bad))
