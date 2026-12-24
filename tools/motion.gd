extends SceneTree
## Shows a movement of all bones, as look/make/film writes it. -- file=… out=… times=… sides=angle/far/height,… [size=WxH]

var a := {"file": "", "out": "/tmp/m", "times": "0", "sides": "0/3/1.2"}


func _initialize() -> void:
	for s in OS.get_cmdline_user_args():
		a[s.get_slice("=", 0)] = s.get_slice("=", 1)
	run.call_deferred()


func run() -> void:
	var f := FileAccess.open(a.file, FileAccess.READ)
	var n := f.get_32()
	var w := f.get_32()
	var d := f.get_buffer(n * w * 4).to_float32_array()
	var view := StreetView.new()
	root.add_child(view)
	view.build()
	var cam := Camera3D.new()
	root.add_child(cam)
	cam.current = true
	Clock.fixed = true
	Hours.set_to("day")
	Hours.film(true, 1.4)
	for r: Rig in view.fielders + view.watchers + [view.bowler, view.partner]:
		r.visible = false
	view.show_mark(Vector3(), 0, 0)
	view.ball.visible = false
	var b := view.batter
	b.set_process(false)
	for i in 3:
		await process_frame
	var count := 0
	for side: String in String(a.sides).split(","):
		var q := side.split_floats("/")
		for t: String in String(a.times).split(","):
			var best := 0
			for i in n:
				if absf(d[i * w] - float(t)) < absf(d[best * w] - float(t)):
					best = i
			var o := best * w
			var at := Vector3(d[o + 1], d[o + 2], d[o + 3])
			var down := Vector3(d[o + 4], d[o + 5], d[o + 6])
			var face := Vector3(d[o + 7], d[o + 8], d[o + 9])
			var g: Array[Transform3D] = []
			for i in 63:
				var k := o + 10 + i * 12
				g.append(Transform3D(Basis(Vector3(d[k], d[k + 3], d[k + 6]), Vector3(d[k + 1], d[k + 4], d[k + 7]), Vector3(d[k + 2], d[k + 5], d[k + 8])).orthonormalized(), Vector3(d[k + 9], d[k + 10], d[k + 11])))
			for i in 63:
				var p := Rig.parent_of(i)
				var m := g[i] if p < 0 else g[p].affine_inverse() * g[i]
				b.skeleton.set_bone_pose_position(i, m.origin)
				b.skeleton.set_bone_pose_rotation(i, m.basis.get_rotation_quaternion())
			var y := -down
			view.bat.transform = Transform3D(Basis(y.cross(face), y, face), at + y * 0.055)
			for s: Node3D in b._spots:
				s.visible = false
			var mid := b.global_transform * Vector3(0.1, 0.92, 0.05)
			var from := b.global_transform.basis * (Vector3(cos(deg_to_rad(q[0])), 0, sin(deg_to_rad(q[0]))) * q[1])
			cam.position = mid + from + Vector3(0, q[2] - 0.92, 0)
			cam.fov = rad_to_deg(2.0 * atan(1.02 / q[1]))
			cam.look_at(mid)
			for i in 2:
				await process_frame
			await RenderingServer.frame_post_draw
			root.get_texture().get_image().save_jpg("%s_%03d.jpg" % [a.out, count], 0.92)
			count += 1
	quit()
