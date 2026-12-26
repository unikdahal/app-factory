## The picture of the shut school gate: school_gate.py, bake.gd, import, then this script on a screen of 1440x640. Cut to 1088x480 and packed as look/baked/school.webp.
extends SceneTree
func _initialize() -> void: go.call_deferred()
func go() -> void:
	root.msaa_3d = Viewport.MSAA_4X
	var main: Node = load("res://main.tscn").instantiate(); root.add_child(main)
	for i in 4: await process_frame
	main.story.visible = false; main.home.close(); main.title.visible=false; main.stage.leave(); main.stage.set_process(false); main.home.set_process(false); main.hud.visible=false
	var o = main.over
	o.paused = true; o.set_process(false); main.set_process(false)
	for c in o.view.get_children():
		if c is GeometryInstance3D and c.material_override != Hours.dome and not (c.material_override == null): c.visible = false
		elif c is Node3D and not (c is GeometryInstance3D) and not (c is Camera3D): c.visible = false
	o.cam.visible = true
	var m := MeshInstance3D.new(); m.mesh = load("res://look/baked/school_gate_0.res"); 
	var sh := Looks.shader("street"); m.material_override = sh; root.add_child(m)
	for q in [["day", Vector3(1.6, 1.55, 10.5), Vector3(-0.1, 2.35, -2.0), 40.0], ["gold", Vector3(-1.4, 1.5, 9.5), Vector3(0.3, 2.3, -2.0), 40.0]]:
		Hours.set_to(q[0]); o.cam.position = q[1]; o.cam.look_at(q[2]); o.cam.fov = q[3]
		for i in 4: await process_frame
		await RenderingServer.frame_post_draw
		root.get_texture().get_image().save_png("/tmp/school_%s.png" % q[0])
	quit()
