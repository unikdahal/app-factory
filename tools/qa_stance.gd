extends "res://tools/pictures.gd"

func stance_(o: OverPlay) -> void:
	main.hud.visible = false
	o.paused = true
	o.set_process(false)
	o.view.ball.visible = false
	o.view.ball_shadow.visible = false
	o.view.show_mark(Vector3(), 0, 0)
	for f in o.view.fielders + o.view.watchers + [o.view.bowler, o.view.partner]:
		f.visible = false
	o.set_hand(float(a.hand))
	Hours.set_to("day")
	Rig.cut()
	o.view.pose_batter(Moves.stance(), false)
	var skeleton := o.view.batter.skeleton
	var transforms := [o.view.bat.global_transform]
	for i in skeleton.get_bone_count():
		transforms.append(skeleton.get_bone_global_pose(i))
	var file := FileAccess.open("res://%s_pose.bin" % a.out, FileAccess.WRITE)
	file.store_var(transforms)
	file.close()
	print("Stance reference: ", skeleton.get_bone_count(), " bones and bat")
	if DisplayServer.get_name() == "headless":
		return
	var mid := Vector3(-0.42 * o.view.hand, 0.88, 0.0)
	var views := {"front": Vector3.FORWARD, "back": Vector3.BACK, "left": Vector3.LEFT, "right": Vector3.RIGHT}
	for label: String in views:
		o.cam.fov = 26.0
		o.cam.position = mid + views[label] * 4.4
		o.cam.look_at(mid)
		await grab(label)
