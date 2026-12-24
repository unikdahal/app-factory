extends SceneTree
## The joints of bowlers and fielders in every finished movement. -- out=/tmp/b.csv


func _initialize() -> void:
	run.call_deferred()


func run() -> void:
	var out := "/tmp/b.csv"
	for s in OS.get_cmdline_user_args():
		if s.begins_with("out="):
			out = s.substr(4)
	var view := StreetView.new()
	root.add_child(view)
	view.build()
	Clock.fixed = true
	Clock.now = 1000.0
	var f := FileAccess.open(out, FileAccess.WRITE)
	await process_frame
	var r: Rig = view.bowler
	r.position = Vector3()
	r.rotation = Vector3()
	var names := []
	for k in BallRule.Kind.size():
		names.append(["bowl/%d" % k, -0.56, 0.95])
	names.append(["throw", 0.0, 1.25])
	for i in 5:
		names.append(["catch/%d" % i, -0.35, 0.55])
		names.append(["dive/%d" % i, -0.40, 1.6])
	for n: Array in names:
		var m := Motion.of(n[0])
		Rig.cut()
		var t: float = n[1]
		while t < n[2]:
			Clock.now += 10.0
			await process_frame
			r.apply_now(m.at(t))
			var row := PackedStringArray([n[0], "0", "%.3f" % t])
			for b in [0, 2, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 21, 22]:
				var v: Vector3 = r.skeleton.get_bone_global_pose(b).origin
				row.append("%.4f,%.4f,%.4f" % [v.x, v.y, v.z])
			for b in [2, 0, 4]:
				var v: Vector3 = r.skeleton.get_bone_global_pose(b).basis.z
				row.append("%.4f,%.4f,%.4f" % [v.x, v.y, v.z])
			f.store_line(",".join(row))
			t += 0.01
	f.close()
	quit()
