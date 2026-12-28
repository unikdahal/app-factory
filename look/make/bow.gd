extends SceneTree
## Tries out for every shot which way the bat comes down best when the shot is over: godot --headless --fixed-fps 60 --path . -s look/make/bow.gd
## Prints the lines for BOWS in match/over.gd.

const WAYS := [Vector3(0, 0, 1), Vector3(0.7, 0, 0.7), Vector3(1, 0, 0), Vector3(0.7, 0, -0.7), Vector3(-0.7, 0, 0.7), Vector3(-1, 0, 0), Vector3(0, 0.7, 0.7),
	Vector3(0.7, 0.7, 0), Vector3(-0.7, 0.7, 0), Vector3(0.6, 0.6, 0.6), Vector3(-0.6, 0.6, 0.6), Vector3(0, 0, 0.01), Vector3(0.6, -0.5, 0.6), Vector3(0, 1, 0), Vector3(0, 0, 2), Vector3(1.4, 0, 1.4), Vector3(2, 0, 0), Vector3(-1.4, 0, 1.4), Vector3(0, 1.5, 0), Vector3(0, 1.5, 1.5), Vector3(-1.2, 1.5, 0.6), Vector3(1.2, 1.5, 0.6), Vector3(-2, 0.6, 0), Vector3(-1.5, 1, -1), Vector3(1.5, 1, -1), Vector3(0, 1.2, -1.2), Vector3(-2, 1, 2), Vector3(0, 0, 3), Vector3(0, 0.6, -2), Vector3(-1, 0, -1), Vector3(2, 0, -1)]


func _initialize() -> void:
	go.call_deferred()


func go() -> void:
	var view := StreetView.new()
	root.add_child(view)
	view.build()
	Clock.fixed = true
	Clock.now = 1000.0
	Clock.step = 1.0 / 60.0
	await process_frame
	var lib := load("res://look/library/shots.res") as MoveLibrary
	var swings := {}
	var only := ""
	for s in OS.get_cmdline_user_args():
		if s.begins_with("only="): only = s.substr(5)
	for key: String in lib.clips:
		# Check both sides of the crease too. A central delivery can miss
		# a collision when the hands finish further across the body.
		if only == "" or key.get_slice("/", 0) in only.split(","):
			var ball := Clip.from(lib.clips[key]).ball
			var swing := Swing.new()
			swing.aim(key.get_slice("/", 0), ball)
			swings[key] = swing
	var sums := {}
	var r := view.batter
	for h in 2:
		view.set_hand(1.0 if h == 0 else -1.0)
		for key: String in swings:
			var name_ := key.get_slice("/", 0)
			var action: Swing = swings[key]
			for w in WAYS.size():
				Rig.cut()
				await process_frame
				await process_frame
				for i in 6:
					Clock.now += 1000.0 / 60.0
					view.pose_solved(action.at(0.70 + i / 60.0))
					await process_frame
				r.hold(view.batter_shown)
				r.soft = 0.46
				var from := view.batter_shown.hips
				var a := 1.15 if h == 0 else -1.15
				var all := 0.0
				for i in 50:
					Clock.now += 1000.0 / 60.0
					var u := i / 60.0
					var p := Moves.at_ease(u, 0.0).turned(a).shifted(-Vector3(clampf(from.x, -0.45, 0.45), 0, clampf(from.z, -0.9, -0.2)))
					OverPlay.bow(p, a, u, name_, view.hand, WAYS[w])
					view.pose_runner(r, view.bat, p)
					var d := Solid.deepest(Solid.body(r), view.bat.transform)
					all += maxf(0.0, float(d[0]) - 0.008) + (0.05 if d[0] > 0.015 else 0.0)
					await process_frame
				var k := [name_, h]
				if not sums.has(k):
					sums[k] = PackedFloat32Array()
					sums[k].resize(WAYS.size())
				sums[k][w] += all
	var names := {}
	for k: Array in sums:
		names[k[0]] = true
	for n: String in names:
		var line := []
		for h in 2:
			var s: PackedFloat32Array = sums[[n, h]]
			var best := 0
			for w in WAYS.size():
				if s[w] < s[best] - 0.0005:
					best = w
			line.append("Vector3%s" % str(WAYS[best]))
			print("  %-16s %d first %.2f best %.2f" % [n, h, s[0], s[best]])
		print("BOW \t\"%s\": [%s]," % [n, ", ".join(line)])
	quit()
