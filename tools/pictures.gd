extends SceneTree
## Plays by itself and saves pictures. Inside a virtual screen:
## godot --path . --rendering-method gl_compatibility --audio-driver Dummy -s tools/pictures.gd -- what=ball angle=30 size=80 err=0 out=out/a
## what: ball (a strip through one ball), idle, sheet, moves

var a := {"what": "ball", "angle": "30", "size": "80", "err": "0", "out": "out/ball", "kind": "0", "length": "0", "line": "0.5", "hand": "1", "mode": "0", "times": ""}
var main: Node
var shots: Array = []
var n := 0


func _initialize() -> void:
	for s in OS.get_cmdline_user_args():
		var p := s.split("=")
		a[p[0]] = p[1]
	DirAccess.make_dir_recursive_absolute(("res://" + String(a.out)).get_base_dir())
	Store.folder = "user://pictures_"
	Store.put("balls", 0 if a.what == "first" else 20)
	Store.put("best", 17)
	Store.put("overs", 3)
	Store.put("control", int(a.mode))
	Store.put("hand", float(a.hand))
	Store.save()
	run.call_deferred()


func grab(name: String) -> void:
	await process_frame
	await RenderingServer.frame_post_draw
	root.get_texture().get_image().save_png("res://%s_%s.png" % [a.out, name])


func run() -> void:
	main = load("res://main.tscn").instantiate()
	root.add_child(main)
	await process_frame
	var o: OverPlay = main.over
	match a.what:
		"idle", "first":
			for i in 12:
				await process_frame
			await grab("0")
		"summary":
			for i in [4, 0, 6, 1, 0, 4]:
				o.results.append({"runs": i, "out": 1 if o.results.size() == 4 else 0, "contact": 1, "four": i == 4, "six": i == 6})
			o._go(OverPlay.State.DONE)
			main.hud.board(o)
			main._end_of_over()
			for i in 90:
				await process_frame
			await grab("0")
		"sheet":
			for i in 5:
				await process_frame
			main.sheet._test = a.kind == "1"
			main.sheet.open()
			for i in 40:
				await process_frame
			await grab("0")
		"ball":
			await strip(o)
		"people":
			await people(o)
		"icon":
			await icon(o)
	quit()


## Time stands still between two pictures: the clock of the game is moved by hand.
func strip(o: OverPlay) -> void:
	o._ball = BallRule.make(o.ground, int(a.kind), int(a.length), float(a.line), false, 5)
	o._bowl = Moves.bowl(int(a.kind))
	o._ground = o.ground
	var times: Array = []
	if a.times == "":
		times = [-1.5, -0.75, -0.36, -0.215, -0.1, 0.0, 0.1, 0.35, 0.55, 0.75, 0.90, 0.97, 1.01, 1.05, 1.08, 1.12, 1.2, 1.35, 1.6, 1.9, 2.3, 2.8, 3.3, 3.8]
	else:
		for s in String(a.times).split(","):
			times.append(float(s))
	Clock.fixed = true
	Clock.now = 100000.0
	o._run_up = OverPlay.RUN_UP
	o._release = Clock.now + 1900.0
	o._go(OverPlay.State.RUN_UP)
	var ideal: float = o._ball["flight"] * 1000.0 - BallRule.LEAD_MS + float(a.err)
	var dir := Vector2(sin(deg_to_rad(float(a.angle))), -cos(deg_to_rad(float(a.angle))))
	var at := Vector2(540, 1900)
	var dp := Phone.dp()
	o.thumb.dp = dp
	var t := -1.75
	var next := 0
	var sent := 0
	var step := 1.0 / 120.0
	while next < times.size():
		Clock.now = o._release + t * 1000.0
		Clock.step = step
		if t > -0.5 and sent == 0:
			o.touch(0, Clock.now, at)
			sent = 1
		if sent >= 1 and float(a.size) > 0.0 and sent < 9 and t * 1000.0 >= ideal + (sent - 1) * 8.333:
			var far := float(a.size) * minf(1.0, sent / 7.0) + (10.0 if sent == 1 else 0.0)
			o.touch(2, o._release + ideal + (sent - 1) * 8.333, at + dir * minf(far, float(a.size)) * dp)
			sent += 1
			if sent == 9:
				o.touch(1, o._release + ideal + 80.0, at + dir * float(a.size) * dp)
		await process_frame
		if t >= times[next]:
			await RenderingServer.frame_post_draw
			var img := root.get_texture().get_image()
			img.save_jpg("res://%s_%02d.jpg" % [a.out, next], 0.92)
			next += 1
		t += step


## The app icon: the batter from the front side, evening sun, the ball leaves the bat.
func icon(o: OverPlay) -> void:
	main.hud.visible = false
	o.paused = true
	o.set_process(false)
	for f in o.view.fielders + o.view.watchers + [o.view.bowler]:
		f.visible = false
	for s in o.view.stumps:
		s.visible = false
	var ball := Vector3(0.12, 0.62, 0.16)
	var strip_ := Moves.shot(Moves.set_feet(0, 0.16), 0.09, ball, 24.0, 0, BallRule.Stroke.BIG)
	o.view.pose_batter(strip_.at(float(a.err)))
	o.view.batter.face(1)
	o.view.place_ball(Vector3(0.95, 1.36, -0.42))
	o.view.ball.scale = Vector3.ONE * 2.0
	var round_ := SphereMesh.new()
	round_.radius = 0.052
	round_.height = 0.104
	o.view.ball.mesh = round_
	o.view.show_mark(Vector3(), 0, 0)
	var from := Vector3(0.42, 0.86, -0.18)
	var to := Vector3(0.95, 1.36, -0.42)
	var line := PackedVector3Array()
	for i in 12:
		line.append(from.lerp(to, i / 11.0))
	o.cam.position = Vector3(2.55, 0.95, -2.55)
	o.cam.fov = 33.0
	o.cam.look_at(Vector3(0.16, 0.94, -0.10))
	o.view.draw_streak(line, o.cam.position, 0.10, Color(1, 0.97, 0.8, 0.95))
	for i in 4:
		await process_frame
	await grab("0")


## Everybody from near, one picture for each: to look at faces, hands and clothes.
func people(o: OverPlay) -> void:
	main.hud.visible = false
	o.paused = true
	o.set_process(false)
	for f in o.view.fielders + o.view.watchers + [o.view.bowler, o.view.batter]:
		f.visible = false
	o.view.ball.visible = false
	o.view.ball_shadow.visible = false
	var n := 0
	for who: String in (Cast.PEOPLE.keys() if a.line == "0.5" else [a.line]):
		var r := Cast.make(who)
		o.view.add_child(r)
		r.position = Vector3(3, 0, -6)
		r.rotation.y = -0.5
		var p := Moves.stand(0.3)
		p.look = Vector3(0.6, 1.55, 6)
		r.apply(p)
		r.face(n % 6 if a.kind == "0" else int(a.kind) - 1)
		var head := r.global_transform * r.head_at
		for close in 2:
			o.cam.position = head + (Vector3(-0.10, 0.02, 1.05) if close == 1 else Vector3(-0.4, -0.35, 4.2))
			o.cam.fov = 26.0 if close == 1 else 30.0
			o.cam.look_at(head + (Vector3(0, -0.02, 0) if close == 1 else Vector3(0, -0.72, 0)))
			for i in 2:
				await process_frame
			await grab("%d_%d" % [n, close])
		r.queue_free()
		n += 1
