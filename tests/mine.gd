extends SceneTree
## You bowl: whole overs with a real thumb that drags, taps and catches. Every over has to end, every ball has to have a result, and a thumb
## that knows what it does has to do better than one that doesn't.
## godot --headless --fixed-fps 60 --path . -s tests/mine.gd -- overs=8

var bad: Array[String] = []


func _initialize() -> void:
	go.call_deferred()


func go() -> void:
	var overs := 6
	for a in OS.get_cmdline_user_args():
		if a.begins_with("overs="):
			overs = int(a.trim_prefix("overs="))
	Store.folder = "user://mine_"
	for i in 2:
		DirAccess.remove_absolute(Store.folder + "career_%d.json" % i)
	Clock.fixed = true
	Clock.now = 1000.0
	Clock.step = 1.0 / 60.0
	var main: Node = load("res://main.tscn").instantiate()
	root.add_child(main)
	await process_frame
	main.story.visible = false
	var o: OverPlay = main.over
	var sums := []
	for how in ["knows", "random"]:
		var runs := 0
		var outs := 0
		var seen := {}
		main.bowl(["neel", "small"] as Array[String], 0.45, Callable())
		var d := Dice.new(77)
		for n in overs:
			o.start_over(Dice.mix(900, n))
			var frames := 0
			var did := -1
			var tapped := -1
			var jump := Vector3.ZERO
			while o.state != OverPlay.State.DONE:
				Clock.now += 1000.0 / 60.0
				await process_frame
				frames += 1
				if frames > 60 * 120:
					bad.append("%s over %d never ends, state %s ball %d" % [how, n, OverPlay.State.keys()[o.state], o.results.size()])
					break
				var m := o.mine
				var k: int = o.results.size() + 10 * o.wides
				if o.state == OverPlay.State.WAIT and did != k and o._since() > 0.6:
					did = k
					m.way = [0, 1, 0, 2, 0, 1][k % 6] if how == "knows" else 0
					var to: Vector2 = [Vector2(0.1, 4.9), Vector2(0.2, 4.4), Vector2(0.05, 1.4), Vector2(0.35, 4.8), Vector2(-0.1, 6.8), Vector2(0.0, 5.0)][k % 6] if how == "knows" else Vector2(0.1, 4.9)
					var by := Vector2((to.x - m.aim.x) / -0.0052 * o.view.hand, (to.y - m.aim.y) / 0.024) * o.thumb.dp
					var from := Vector2(540, 1200)
					o.touch(0, Clock.ms(), from)
					for i in 6:
						o.touch(2, Clock.ms(), from + by * (i + 1) / 6.0)
					o.touch(1, Clock.ms(), from + by)
					if m.aim.distance_to(to) > 0.02:
						bad.append("the thumb wanted %s and got %s" % [to, m.aim])
					if not m.goes:
						bad.append("he doesn't run")
				if o.state == OverPlay.State.RUN_UP and tapped != k:
					var err := d.bell() * (24.0 if how == "knows" else 150.0)
					if Clock.ms() - o._release >= err:
						tapped = k
						o.touch(0, Clock.ms(), Vector2(540, 1200))
				if o.state == OverPlay.State.AFTER and absf(m.catch_in()) < 9.0 and absf(m._caught) > 8.0:
					if m.catch_in() < (0.02 if how == "knows" else 0.35 * d.bell()):
						o.touch(0, Clock.ms(), Vector2(540, 1200))
				if m.said != "" and not seen.has(m.said):
					seen[m.said] = true
			if o.results.size() < 6 and o.outs() < 2:
				bad.append("%s over %d ended after %d balls" % [how, n, o.results.size()])
			for r: Dictionary in o.results:
				if not r.has("runs") or int(r.runs) < 0 or int(r.runs) > 6:
					bad.append("a ball without a result: %s" % r)
			runs += o.total()
			outs += o.outs()
			print("MINE %s over %d: " % [how, n], o.results.map(func(r: Dictionary) -> String: return "W" if r.out != 0 else str(r.runs)), " wides ", o.wides)
		sums.append([float(runs) / overs, float(outs) / overs])
		print("MINE %s: %.1f runs and %.1f outs an over, heard %s" % [how, sums[-1][0], sums[-1][1], seen.keys()])
	if o.mine != null:
		o.mine.end()
	if o.view.batter.who != "you" or o.mine != null:
		bad.append("he doesn't get his bat back")
	if overs >= 6 and sums[0][0] >= sums[1][0]:
		bad.append("knowing how doesn't help: %s" % [sums])
	for b in bad.slice(0, 8):
		print("::error title=Own bowling::", b)
	print("MINE ", "fine" if bad.is_empty() else "BROKEN")
	quit(int(not bad.is_empty()))
