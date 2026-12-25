extends SceneTree
## Writes the joints of the batter for every finished shot, 100 pictures a second, so that numbers can be looked at.
## godot --headless --path . -s tools/measure.gd -- out=/tmp/m.csv

var out := "/tmp/m.csv"
var only := PackedStringArray()


func _initialize() -> void:
	for s in OS.get_cmdline_user_args():
		if s.begins_with("out="):
			out = s.substr(4)
		if s.begins_with("only="):
			only = s.substr(5).split(",")
	run.call_deferred()


func run() -> void:
	var view := StreetView.new()
	root.add_child(view)
	view.build()
	Clock.fixed = true
	Clock.now = 1000.0
	var f := FileAccess.open(out, FileAccess.WRITE)
	await process_frame
	var r: Rig = view.batter
	if out.contains("bodies"):
		await bodies(view, f)
		return
	for name_: String in Shots.ALL:
		if not only.is_empty() and not name_ in only:
			continue
		for h in Swing.HEIGHTS.size():
			if MoveLibrary.shot(name_, h, 1) == null:
				continue
			for z in 3:
				var ball := Vector3(0.12, Swing.HEIGHTS[h], float(Swing.LINES[z]))
				ball.x = Swing.meets(name_, ball)
				var sw := Swing.new()
				sw.aim(name_, ball)
				Rig.cut()
				for i in 111:
					var t := -0.5 + i * 0.01
					Clock.now += 10.0
					await process_frame
					var p := sw.at(t)
					view.pose_solved(p)
					await process_frame
					var row := PackedStringArray([name_, str(h) + "/" + str(z), "%.3f" % t])
					for b in [0, 2, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 21, 22]:
						var v: Vector3 = r.transform * r.skeleton.get_bone_global_pose(b).origin
						row.append("%.4f,%.4f,%.4f" % [v.x, v.y, v.z])
					for v: Vector3 in [r.transform * p.bat_at, r.transform.basis * p.bat_down, r.transform.basis * p.bat_face, r.transform.basis * p.point_l, r.transform.basis * p.point_r]:
						row.append("%.4f,%.4f,%.4f" % [v.x, v.y, v.z])
					var c := r.skeleton.get_bone_global_pose(2).basis.z
					var q := r.skeleton.get_bone_global_pose(0).basis.z
					var hd := r.skeleton.get_bone_global_pose(4).basis.z
					for v: Vector3 in [c, q, hd]:
						v = r.transform.basis * v
						row.append("%.4f,%.4f,%.4f" % [v.x, v.y, v.z])
					f.store_line(",".join(row))
	f.close()
	quit()


## The same for the people without a bat: bowling, throw, catches, dives. When `out` has "bodies" in its name.
func bodies(view: StreetView, f: FileAccess) -> void:
	var r := view.bowler
	r.transform = Transform3D()
	r.plants = false
	for name_: String in MoveLibrary.bodies():
		if not only.is_empty() and not name_.get_slice("/", 0) in only:
			continue
		var m := Motion.of(name_)
		var span := m.span()
		Rig.cut()
		var t := span.x
		while t < span.y:
			Clock.now += 10.0
			var p := m.at(t).copy()
			r.apply_now(p)
			await process_frame
			var row := PackedStringArray([name_, "0", "%.3f" % t])
			for b in [0, 2, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 21, 22]:
				var v: Vector3 = r.skeleton.get_bone_global_pose(b).origin
				row.append("%.4f,%.4f,%.4f" % [v.x, v.y, v.z])
			for b in [2, 0, 4]:
				var v := r.skeleton.get_bone_global_pose(b).basis.z
				row.append("%.4f,%.4f,%.4f" % [v.x, v.y, v.z])
			f.store_line(",".join(row))
			t += 0.01
	f.close()
	quit()
