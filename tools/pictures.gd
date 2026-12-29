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
	Store.put("balls", 0 if a.what == "first" or a.kind == "tour" else 20)
	Store.put("best", 17)
	Store.put("overs", 3)
	Store.put("control", int(a.mode))
	Store.put("hand", float(a.hand))
	Store.folder = "user://pictures_%s_" % a.kind
	Store.put("story", Career.STORY)
	Store.put("seen", [] if a.kind in ["intro", "tour"] else ["intro", "intro_won"])
	Store.put("chapter", 0)
	if a.has("school"):
		# Chapter 2: school=5 means five of its matches are won.
		var stars := {}
		for m: Dictionary in Career.book_of(0).matches:
			stars[m.id] = 2
		for i in int(a.school):
			stars[Career.book_of(1).matches[i].id] = 2
		Store.put("stars", stars)
		var had := ["s_open"]
		for i in int(a.school):
			var id_: String = Career.book_of(1).matches[i].id
			had.append_array([id_, id_ + "_won", id_ + "_lost", id_ + "_mid"])
		Store.put("seen", Career.book_of(0).scenes.keys() + had)
		Store.put("marks", {"took_bablu": 1} if a.get("mate", "bablu") == "bablu" else {})
		Store.put("chapter", 1)
	Store._number = int(Time.get_unix_time_from_system())          # newer than what an earlier round has left there
	Store.save()
	run.call_deferred()


## The whole-page pictures of chapter 2: what one sees and cannot hold in the hand. line=zero,run1,... They go to look/story.
func stills(o: OverPlay) -> void:
	main.hud.visible = false
	o.paused = true
	o.set_process(false)
	var v := o.view
	Clock.fixed = true
	for name_: String in String(a.line).split(","):
		var id_: String = {"zero": "s3", "run1": "s4", "run2": "s10", "sticks": "s4", "sticks2": "s10", "flat": "s12", "kite": "s3", "sky": "s6"}.get(name_, "s3")
		var m: Dictionary = Career.book_of(1).matches.filter(func(x: Dictionary) -> bool: return x.id == id_)[0]
		main.stage.leave()
		o.paused = true
		if name_ != "roofwave":
			v.cast_match(m.vs, m.runs, "", "", 9, m)
		else:
			v.go("street")
		Hours.set_to({"zero": "day", "run1": "day", "run2": "dusk", "sticks": "day", "sticks2": "dusk", "flat": "morning", "kite": "day", "sky": "day", "roofwave": "morning"}[name_])
		Hours.film(true, 1.6)
		main.home.visible = false
		main.title.visible = false
		v.ball.visible = false
		v.ball_shadow.visible = false
		v.show_mark(Vector3(), 0, 0)
		v.reset_stumps()
		Rig.cut()
		var hide := [v.batter, v.partner, v.bowler, v.umpire, v.keeper]
		for r: Variant in hide + v.fielders:
			if r != null:
				(r as Rig).visible = false
		var more: Array[Node3D] = []
		match name_:
			"zero":
				# He still stands there with his bat up. Behind him it has already happened.
				v.batter.visible = true
				v.batter.position = Vector3()
				v.pose_batter(Moves.ready(0.2), false)
				v.break_stumps(0.13, -0.4)
				v.ball.visible = true
				v.ball_shadow.visible = true
				v.place_ball(Vector3(0.30, 0.52, 2.0))
				v.draw_streak(PackedVector3Array([Vector3(0.02, 0.30, -1.6), Vector3(0.06, 0.38, 0.0), Vector3(0.12, 0.44, 1.0), Vector3(0.30, 0.52, 2.0)]), Vector3(0.6, 0.5, 4.4), 0.030, Color(1.0, 0.85, 0.75, 0.75))
				o.cam.position = Vector3(0.95, 0.42, 3.55)
				o.cam.fov = 44.0
				o.cam.look_at(Vector3(-0.20, 0.88, 0.0))
			"run1", "run2":
				# From behind you: the whole way to the other end, and him.
				v.batter.visible = true
				v.partner.visible = true
				v.batter.position = Vector3(0.75, 0, -2.6)
				StreetView.turn_to(v.batter, Vector3(0, 0, -1))
				v.pose_runner(v.batter, v.bat, Moves.run_with_bat(0.18, 5.6), true)
				var goes := name_ == "run2"
				v.partner.position = Vector3(-1.0, 0, -PITCH_ + (5.2 if goes else 0.35))
				StreetView.turn_to(v.partner, Vector3(0, 0, 1))
				v.pose_runner(v.partner, v.partner_bat, Moves.run_with_bat(0.62, 5.6) if goes else Moves.run_with_bat(0.0, 0.0), goes)
				v.partner.face(4 if goes else 3)
				for i in 3:
					v.fielders[i].visible = true
					v.fielders[i].position = [Vector3(-10, 0, -20), Vector3(11, 0, -24), Vector3(3.4, 0, -19)][i]
					StreetView.turn_to(v.fielders[i], Vector3(-4, 0, -8) - v.fielders[i].position)
					v.fielders[i].apply_now(Moves.run(0.2 + 0.3 * i, 5.0) if i < 2 else Moves.ready_to_field(0.0))
				o.cam.position = Vector3(2.15, 1.72, 1.35)
				o.cam.fov = 40.0
				o.cam.look_at(Vector3(-0.15, 0.95, -8.0))
			"sticks", "sticks2":
				# The far line from near. A bat, and how far it is away from where it should be.
				var late := name_ == "sticks"
				v.break_stumps(0.42, 0.3)
				v.partner.visible = true
				v.partner.position = Vector3(0.62, 0, (-1.35 if late else -0.05) - 0.75)
				StreetView.turn_to(v.partner, Vector3(-0.05, 0, 1))
				var p := Moves.run_with_bat(0.30, 5.0, 1.0)
				Moves.reach_in(p, 1.0, 0.6)
				v.pose_runner(v.partner, v.partner_bat, p, true, 1.0)
				v.partner.face(3 if late else 4)
				o.cam.position = Vector3(-0.75, 0.40, 4.5)
				o.cam.fov = 36.0
				o.cam.look_at(Vector3(0.34, 0.62, -1.0))
			"flat":
				# Two flat places in the wet grass, as large as your shoes.
				for s: float in [-1.0, 1.0]:
					var q := MeshInstance3D.new()
					q.mesh = _sole()
					var w := StandardMaterial3D.new()
					w.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
					w.transparency = BaseMaterial3D.TRANSPARENCY_ALPHA
					w.vertex_color_use_as_albedo = true
					w.cull_mode = BaseMaterial3D.CULL_DISABLED
					q.material_override = w
					v.add_child(q)
					q.position = Vector3(7.0 + 0.13 * s, 0.052, -4.0 + 0.03 * s)
					q.rotation.y = -0.16 * s
					more.append(q)
				o.cam.position = Vector3(7.1, 1.55, -3.05)
				o.cam.fov = 34.0
				o.cam.look_at(Vector3(7.0, 0.0, -4.05))
			"kite":
				var k := MeshInstance3D.new()
				k.mesh = _kite()
				var w2 := StandardMaterial3D.new()
				w2.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
				w2.vertex_color_use_as_albedo = true
				w2.cull_mode = BaseMaterial3D.CULL_DISABLED
				k.material_override = w2
				v.add_child(k)
				o.cam.position = Vector3(2.0, 1.45, -6.0)
				o.cam.fov = 52.0
				o.cam.look_at(Vector3(2.0 + 30.0, 21.0, -6.0 - 34.0))
				k.position = Vector3(30.0, 29.0, -36.0)
				k.look_at_from_position(k.position, o.cam.position)
				k.rotate_object_local(Vector3(0, 0, 1), 0.35)
				more.append(k)
			"sky":
				# On his back. Somebody with a cap bends over him.
				o.cam.position = Vector3(3.0, 0.16, -5.0)
				o.cam.fov = 74.0
				o.cam.look_at(Vector3(3.0 - 0.08, 1.70, -5.0 - 0.26), Vector3(-0.25, 0.0, 1.0))
				var tej := Cast.make("tej", false, true)
				v.add_child(tej)
				tej.gear(false, false, false, "river")
				tej.position = Vector3(3.20, 0, -5.88)
				StreetView.turn_to(tej, o.cam.position - tej.position)
				var tp := Moves.stand(0.0)
				tp.chest_turn.x += 0.80
				tp.hips += Vector3(0, -0.14, -0.16)
				tp.look = tej.to_local(o.cam.position)
				tp.hand_r = Vector3(-0.17, 0.62, 0.28)
				tp.hand_l = Vector3(0.17, 0.62, 0.28)
				tej.apply_now(tp)
				tej.face(3)
				more.append(tej)
			"roofwave":
				# Your own roof from the corner of the street: a blue sheet, and above it one small hand.
				var at := Vector3(-8.6, 6.3, -37.5)
				var turn := Basis(Vector3.UP, 0.18)
				var cloth := MeshInstance3D.new()
				cloth.mesh = _hung_sheet()
				cloth.material_override = Props.material("sheet_blue")
				v.add_child(cloth)
				cloth.transform = Transform3D(turn, at + turn * Vector3(0.75, 1.17, 2.2))
				more.append(cloth)
				for i in 2:
					var c2 := cloth.duplicate() as MeshInstance3D
					v.add_child(c2)
					c2.transform = Transform3D(turn, at + turn * Vector3(-1.25 + 4.0 * i, 1.20, 1.9))
					more.append(c2)
				var girl := Cast.make("sister", false, true)
				v.add_child(girl)
				girl.position = at + turn * Vector3(0.75, 0.0, 1.75)
				girl.rotation.y = 0.18
				var gp := Moves.stand(0.0)
				gp.hand_r = Vector3(-0.24, 1.95, 0.06)
				gp.point_r = Vector3(0.05, 1.0, 0.05).normalized()
				gp.grip_r = Vector3(0, 0, 1)
				gp.elbow_r = Vector3(-0.9, 0.1, 0.1)
				gp.fist = 0.0
				girl.apply_now(gp)
				girl.face(4)
				more.append(girl)
				o.cam.position = Vector3(-6.2, 5.4, -22.0)
				o.cam.fov = 15.0
				o.cam.look_at(at + turn * Vector3(0.75, 0.75, 2.0))
				for w5 in v.watchers + v.guests:
					w5.visible = false
		await _wait(8)
		await RenderingServer.frame_post_draw
		root.get_texture().get_image().save_png("res://out/still_%s.png" % name_)
		for n in more:
			n.queue_free()
		await _wait(2)


const PITCH_ := 15.0


## The sole of a shoe, pressed into grass: darker at its edge, pale where the weight was.
func _sole() -> ArrayMesh:
	var v := PackedVector3Array()
	var n := PackedVector3Array()
	var c := PackedColorArray()
	var at := func(u: float, k: float) -> Vector3:
		var y := cos(u)
		var wide := (0.050 + 0.010 * y - 0.012 * exp(-pow((y + 0.15) * 3.2, 2.0))) * k
		return Vector3(sin(u) * wide, 0.0, -y * 0.142 * k)
	for i in 40:
		var a0 := TAU * i / 40.0
		var a1 := TAU * (i + 1) / 40.0
		for ring: Array in [[0.0, 0.70, Color(0.42, 0.44, 0.16, 0.62), Color(0.36, 0.39, 0.13, 0.62)], [0.70, 1.0, Color(0.36, 0.39, 0.13, 0.62), Color(0.05, 0.09, 0.02, 0.75)], [1.0, 1.18, Color(0.05, 0.09, 0.02, 0.75), Color(0.05, 0.09, 0.02, 0.0)]]:
			var q := [at.call(a0, ring[0]), at.call(a1, ring[0]), at.call(a1, ring[1]), at.call(a0, ring[1])]
			for t: Array in [[0, 1, 2], [0, 2, 3]]:
				for e: int in t:
					v.append(q[e])
					n.append(Vector3.UP)
					c.append(ring[2] if e < 2 else ring[3])
	return Things._mesh(v, n, c)


## A blue sheet on a line, with soft folds.
func _hung_sheet() -> ArrayMesh:
	var v := PackedVector3Array()
	var n := PackedVector3Array()
	var c := PackedColorArray()
	var at := func(u: float, k: float) -> Vector3:
		return Vector3(-0.82 + 1.64 * u, 0.035 * cos(u * 12.0) * (1.0 - k) - 1.6 * k, 0.050 * sin(u * 21.0 + 1.4 * sin(k * 2.0)) * (0.25 + k) + 0.10 * k * k)
	for i in 64:
		for j in 26:
			for t: Array in [[0, 0], [1, 0], [1, 1], [0, 0], [1, 1], [0, 1]]:
				var u := (i + int(t[0])) / 64.0
				var k := (j + int(t[1])) / 26.0
				var p: Vector3 = at.call(u, k)
				v.append(p)
				n.append(((at.call(u, k + 0.01) as Vector3) - p).cross((at.call(u + 0.01, k) as Vector3) - p).normalized())
				c.append(Color("#5E93CF"))
	return Things._mesh(v, n, c)


func _kite() -> ArrayMesh:
	var m := Props.Clay.new()
	var z := Vector3(0, 0, 1)
	var red := Color("#D23A2C")
	var gold := Color("#E9A62E")
	for t: Array in [[Vector3(0, 0.75, 0), Vector3(0.55, 0.12, 0), Vector3(0, 0.12, 0), red], [Vector3(0, 0.75, 0), Vector3(0, 0.12, 0), Vector3(-0.55, 0.12, 0), gold], [Vector3(0, 0.12, 0), Vector3(0.55, 0.12, 0), Vector3(0, -0.85, 0), gold], [Vector3(-0.55, 0.12, 0), Vector3(0, 0.12, 0), Vector3(0, -0.85, 0), red]]:
		m.tri(t[0], t[1], t[2], z, z, z, t[3])
	var was := Vector3(0, -0.85, 0)
	for i in 14:
		var to := was + Vector3(0.10 * sin(i * 1.1), -0.17, 0)
		m.rod(was, to, 0.012, 0.012, Color("#3A3A46"), 5, false)
		if i % 3 == 2:
			m.egg(to, Vector3(0.10, 0.035, 0.02), red if i % 2 else gold, Basis(z, 0.4), Color(0, 0, 0, 0), 8)
		was = to
	return m.done()


## A match of chapter 2 as it is played: school=1 id=s2 times=-1.5,0.3,1.2 err=0 angle=30 size=100 seed=5. Times count from the hit.
func match_(o: OverPlay) -> void:
	var i := 0
	for q in Career.matches().size():
		if Career.matches()[q].id == a.id:
			i = q
	Career.saw(Career.matches()[i].id)
	main.play_match(i, true)
	await _wait(6)
	Clock.fixed = true
	Clock.step = 1.0 / 60.0
	Clock.now = 1000.0
	o.start_over(int(a.get("seed", "5")))
	o._intro = -1.0
	main.hud.intro = ""
	if a.has("ball"):
		var k: PackedStringArray = String(a.ball).split("/")              # kind/length/line
		o._ball = BallRule.make(o._ground, int(k[0]), int(k[1]), float(k[2]), false, int(a.get("seed", "5")))
	var times := String(a.times).split_floats(",")
	var at := 0
	var hit := false
	RenderingServer.render_loop_enabled = a.has("draw")          # only what is saved is drawn
	for f in 3000:
		Clock.now += 1000.0 / 60.0
		await process_frame
		if o.state == OverPlay.State.FLIGHT and not hit and a.get("leave", "0") == "0":
			var ideal: float = o._release + o._held + o._ball["flight"] * 1000.0 - BallRule.LEAD_MS + float(a.err)
			if a.get("held", "0") == "1" and not o.thumb.down:
				o.touch(0, Clock.ms(), Vector2(300, 900))
			if Clock.ms() >= ideal:
				hit = true
				if not o.thumb.down:
					o.touch(0, ideal - 40.0, Vector2(300, 900))
				var way := deg_to_rad(float(a.angle))
				var dir := Vector2(sin(way), -cos(way)) * o.thumb.dp
				for q in 8:
					o.touch(2, ideal + q * 7.0, Vector2(300, 900) + dir * lerpf(10.0, float(a.size), q / 7.0))
				o.touch(1, ideal + 60.0, Vector2(300, 900) + dir * float(a.size))
		if a.has("yes") and hit and o._offered > 0.2 and not o._called:
			o.call_run()
		var t := o._t(Clock.ms()) - (o._contact if o._decided else float(o._ball["flight"]))
		if o.state in [OverPlay.State.WAIT]:
			t = -99.0 + f / 60.0
		if at < times.size() and t >= times[at]:
			RenderingServer.render_loop_enabled = true
			await process_frame
			await process_frame
			await grab("%d" % at)
			if a.has("say"):
				print("SAY t %.2f state %d cam %s look %s fov %.1f batter %s seen %s intro %.2f" % [t, o.state, o.cam.position, -o.cam.basis.z, o.cam.fov, o.view.batter.global_position, o.view.batter.is_visible_in_tree(), o._intro])
			RenderingServer.render_loop_enabled = a.has("draw")
			at += 1
		if at >= times.size():
			break


func grab(name: String) -> void:
	await process_frame
	await RenderingServer.frame_post_draw
	root.get_texture().get_image().save_png("res://%s_%s.png" % [a.out, name])


func run() -> void:
	Phone.wish_scale = float(a.get("letters", "0"))
	main = load("res://main.tscn").instantiate()
	root.add_child(main)
	await process_frame
	var o: OverPlay = main.over
	if a.has("ground"):
		# Any picture can be taken on another ground, at another hour: ground=school hour=gold
		o.view.go(a.ground)
		Hours.set_to(a.get("hour", "day"))
		if o.view.green != null:
			o.view.green.fill(["student", "lady", "gopi", "mina", "driver"], o.view.green.data.crowd)
	if a.get("gear", "") == "1":
		for r: Rig in [o.view.batter, o.view.partner]:
			r.gear(true, true, true)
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
		"match":
			await match_(o)
		"stills":
			await stills(o)
		"life":
			await life(o)
		"scene":
			await scene(o)
		"film2":
			await film2(o)
		"body":
			await body_(o)
		"mouths":
			await mouths()
		"facelight":
			await facelight()
		"poses":
			await poses(o)
		"hits":
			await hits(o)
		"each":
			await each(o)
		"ends":
			await ends(o)
		"runs":
			await runs(o)
		"library":
			await library(o)
		"play":
			await play(o)
		"shots":
			await shots_(o)
		"photo":
			await photo()
		"call":
			# line = match and beat, like e2/3: the picture 1.0 and 1.5 s after the first word
			for one in String(a.line).split(","):
				var k := one.split("/")
				var m: Dictionary = Career.matches().filter(func(x: Dictionary) -> bool: return x.id == k[0])[0]
				o.view.cast_match(m.vs, "bablu", m.get("guest", ""), m.then.who)
				Hours.set_to(m.hour)
				o.opening = false
				o.plan = m.duplicate()
				o.plan.lost = 0
				o.plan.beats = [m.beats[int(k[1])]]
				var b: Dictionary = o.plan.beats[0]
				var n := int(String(b.when).trim_prefix("ball")) - 1 if String(b.when).begins_with("ball") else 0
				o.start_over(5)
				o._told.clear()
				o.view.change_bowler(Career.bowls(m, n).who)
				o.view.ball_is(int(Career.bowls(m, n).second))
				o._ready_in = 0.0
				main.hud.count_in = 0
				o._hears = 99.0
				o._tell(b.when)
				for i in 100:
					o._hears = 99.0
					await process_frame
					if i in [40, 70]:
						await grab("%s_%s_%d" % [k[0], k[1], i])
						if a.kind == "near":
							var r := o.view.somebody(b.who)
							var was := o.cam.global_transform
							var fov := o.cam.fov
							var c := r.global_position + Vector3(0, 1.0, 0)
							o.set_process(false)
							o.cam.global_position = c + (Vector3(0, 0.25, 0) - c.direction_to(c * Vector3(1, 1, 1) + (Vector3(0, 0, 0) - r.global_position)) * -2.6)
							o.cam.look_at(c)
							o.cam.fov = 38.0
							await grab("%s_%s_%dn" % [k[0], k[1], i])
							o.cam.global_transform = was
							o.cam.fov = fov
							o.set_process(true)
		"scale":
			# Does the sky survive when the picture gets lighter?
			for i in 30:
				await process_frame
			for q: float in ([0.8, 1.0, 0.8] if a.kind == "0" else [0.99, 0.8, 0.66]):
				main.over._resize(q)
				for i in 6:
					await grab("%04d_%d" % [Engine.get_process_frames(), int(q * 100)])
		"faces":
			await faces(o)
		"row":
			await row(o)
		"near":
			await near(o)
		"stance":
			await stance_(o)
		"close":
			await close_(o)
		"film":
			await film_(o)
		"action":
			await action_(o)
		"book":
			await book_(o)
		"poster":
			await poster(o)
		"people":
			await people(o)
		"icon":
			await icon(o)
	quit()


## Time stands still between two pictures: the clock of the game is moved by hand.
func strip(o: OverPlay) -> void:
	var special: String = a.get("special", "")               # bouncer, or nothing
	if a.has("plan"):
		var m: Dictionary = Career.matches().filter(func(x: Dictionary) -> bool: return x.id == a.plan)[0]
		o.view.cast_match(m.vs, "bablu", m.get("guest", ""), m.then.who, Career.field_of(m).size())
		Hours.set_to(m.hour)
		o.opening = false
		o.plan = m.duplicate()
		o.plan.lost = 0
		o.plan.beats = []
		o.balls_ever = 40
		o.start_over(5)
		o.ground = o._ground
		o._intro = -1.0
		main.hud.intro = ""
		for i in int(a.get("done", "0")):
			o.results.append({"runs": 0, "out": 0, "contact": 1, "four": false, "six": false, "shot": "push", "angle": 20.0, "far": 9.0, "leg": special == "leg", "t": 0.0, "suit": 1.0})
		main.hud.board(o)
	if special == "lesson":
		o.view.cast_match("bablu", "sunny", "")
		o.plan = {}
		o.opening = false
		o.start_lesson()
		o.drill.step = int(a.get("done", "0"))
		main.hud.show_skip(true)
	if special in ["intro", "lesson"]:
		Clock.fixed = true
		Clock.now = 100000.0
		Clock.step = 1.0 / 60.0
		o.start_over(5)
		main._show_hint()
		var at_ := 0.0
		var k := 0
		var when: Array = String(a.times).split(",")
		while k < when.size():
			Clock.now += 1000.0 / 60.0
			at_ += 1.0 / 60.0
			await process_frame
			if at_ >= float(when[k]):
				await RenderingServer.frame_post_draw
				root.get_texture().get_image().save_jpg("res://%s_%02d.jpg" % [a.out, k], 0.92)
				k += 1
		return
	o._ball = BallRule.make(o.ground, int(a.kind), int(a.length), float(a.line), false, int(a.get("seed", "5")), special == "bouncer")
	if a.has("find"):
		# A ball that ends like this: 3 caught behind, 2 caught, 1 bowled.
		for i in 3000:
			o._ball = BallRule.make(o.ground, int(a.kind), int(a.length), float(a.line), false, i)
			var touch := {"stroke": 3, "angle": float(a.angle), "start_ms": o._ball.flight * 1000.0 - BallRule.LEAD_MS + float(a.err)}
			var got := BallRule.play(o._ball, touch, o.player, o.ground, o.field, o.tune)
			if got.out == int(a.find) and (special != "leg" or got.leg) and (special != "dragged" or got.has("dragged")):
				break
	o._bowl = Motion.of("bowl/%d" % int(a.kind))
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
	var strip_ := Batting.shot(Moves.set_feet(0, 0.16), 0.11, ball, 24.0, BallRule.Stroke.BIG, false, "lofted_straight")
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
		if a.has("say"):                                          # one of the gestures of somebody who talks
			p = Moves.say(int(a.say), 1.0, 0.5)
			p.look = Vector3(float(a.get("side", "0.6")), 1.55, 6)
		Rig.cut()
		r.apply(p)
		r.face(n % 6 if a.kind == "0" else int(a.kind) - 1)
		if a.has("hide"):
			var k := 0
			for m in r.skeleton.get_children():
				if m is GeometryInstance3D:
					print("PART ", k, " ", m, " ", m.name)
					if k == int(a.hide):
						m.visible = false
					k += 1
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


## The batter from near, from four sides, to look at the hands and the clothes. err = the moment of the shot.
func near(o: OverPlay) -> void:
	main.hud.visible = false
	o.paused = true
	o.set_process(false)
	o.view.ball.visible = false
	for f in o.view.fielders + [o.view.bowler]:
		f.visible = false
	var s := Batting.shot(Moves.set_feet(0, 0.16), 0.11, Vector3(0.12, 0.5, 0.16), float(a.angle), BallRule.Stroke.BIG, false, "lofted_straight")
	o.view.pose_batter(s.at(float(a.err)), false)
	var mid: Vector3 = o.view.batter.to_global(o.view.batter.head_at) * Vector3(1, 0, 1) + Vector3(0, 0.95, 0)
	var hands: Vector3 = o.view.batter.to_global(o.view.batter.holds(0))
	for i in 4:
		var turn: float = [0.6, -0.9, 2.4, 0.9][i]
		o.cam.fov = 30.0 if i < 3 else 14.0
		var to := mid if i < 3 else hands
		o.cam.position = to + Vector3(sin(turn), 0.12, -cos(turn)) * 3.6
		o.cam.look_at(to)
		for k in 2:
			await process_frame
		await grab(str(i))


## You from behind with the bat on the shoulder, on a plain colour, to be cut out for the title picture (tools/poster.py).
func poster(o: OverPlay) -> void:
	main.hud.visible = false
	o.paused = true
	o.set_process(false)
	Hours.set_to(a.get("hour", "gold"))
	Hours.film(true)
	for c in o.view.get_children():
		if c is Node3D:
			c.visible = c == o.view.batter
		elif c is WorldEnvironment:
			c.environment.background_mode = Environment.BG_COLOR
			c.environment.background_color = Color(1, 0, 1)
	var r := o.view.batter
	r.shadow.visible = false
	for s in r._spots:
		s.visible = false
	r.transform = Transform3D(Basis(Vector3.UP, PI + 0.10), Vector3())
	var p := Moves.stand(0.0)
	p.hips = Vector3(0.02, 0.88, 0)
	p.foot_l = Vector3(0.17, 0.075, 0.06)
	p.foot_r = Vector3(-0.15, 0.075, -0.05)
	p.toe_l = Vector3(0.30, 0, 1)
	p.toe_r = Vector3(-0.22, 0, 1)
	p.hips_turn = Vector3(0.02, 0.0, -0.03)
	p.chest_turn = Vector3(-0.03, -0.06, 0.02)
	p.look = Vector3(1.6, 4.2, 9.0)
	p.hand_l = Vector3(0.33, 0.80, 0.05)
	p.elbow_l = Vector3(0.7, 0.0, -0.7)
	p.elbow_r = Vector3(-0.8, -0.5, -0.1)
	p.bat_at = Vector3(-0.225, 1.19, 0.29)
	p.bat_down = Vector3(-0.03, 0.74, -0.67).normalized()
	p.bat_face = Vector3(-0.1, 0.7, 0.7)
	Rig.cut()
	if a.line == "bat":                                                     # before the last ball
		r.transform = Transform3D(Basis(Vector3.UP, -0.35) * Basis(Vector3(0, 0, -1), Vector3.UP, Vector3(1, 0, 0)), Vector3(0.50, 0, 0.15))
		o.view.pose_batter(Moves.ready(), false)
	elif a.line == "icon":                                                  # for the icon: his face, the bat on his shoulder
		r.transform = Transform3D(Basis(Vector3.UP, 0.42 + PI), Vector3())
		p.look = Vector3(-1.2, 1.62, 9.0)
		p.chest_turn = Vector3(-0.02, 0.10, 0.0)
		p.bat_at = Vector3(-0.150, 1.215, 0.345)
		p.bat_down = Vector3(-0.10, 0.80, -0.60).normalized()
		r.face(1)
		o.view.pose_runner(r, o.view.bat, p)
	else:
		o.view.pose_runner(r, o.view.bat, p)
	for s in r._spots:
		s.visible = false
	o.cam.fov = 22.0
	o.cam.position = Vector3(0.0, 1.05, 5.3)
	o.cam.look_at(Vector3(0.0, 0.93, 0))
	if a.line == "icon":
		r._face = {"smile": 0.55, "up": 0.45}
		for i in 40:
			r._blink = 3.0
			await process_frame
		o.cam.fov = 12.4
		o.cam.position = Vector3(0.075, 1.40, -4.2)
		o.cam.look_at(Vector3(0.075, 1.475, 0))
	for i in 4:
		await process_frame
	await grab("0")


## The batter before the ball, from all sides. line = which poses, kind = 1 only the hands.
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
	var all := {"stance": Moves.stance(), "ready": Moves.ready(), "full": Moves.set_feet(0, 0.16), "short": Moves.set_feet(2, 0.16)}
	for name_: String in (all.keys() if a.line == "0.5" else a.line.split(",")):
		Rig.cut()
		o.view.pose_batter(all[name_], false)
		var mid: Vector3 = Vector3(-0.42 * o.view.hand, 0.86, 0.0)
		var hands: Vector3 = (o.view.batter.to_global(o.view.batter.holds(0)) + o.view.batter.to_global(o.view.batter.holds(1))) * 0.5
		# Point, bowler, mid-on, keeper, and as in the game.
		var from := [Vector3(1, 0.10, 0), Vector3(0.12, 0.10, -1), Vector3(-0.75, 0.10, -0.75), Vector3(0.35, 0.18, 1)]
		if a.kind == "1":
			from = [Vector3(1, 0.10, 0), Vector3(0.12, 0.10, -1), Vector3(0.7, 0.4, -0.7), Vector3(0.35, 0.18, 1), Vector3(0.7, 0.7, 0.7)]
		for i in from.size() + (0 if a.kind == "1" else 1):
			if i < from.size():
				var to := mid if a.kind != "1" else hands
				o.cam.fov = 24.0 if a.kind != "1" else 9.0
				o.cam.position = to + from[i].normalized() * 4.4 * Vector3(o.view.hand, 1, 1)
				o.cam.look_at(to)
			else:
				o._settle_camera()
			for k in 2:
				await process_frame
			await grab("%s_%d" % [name_, i])


## The pages around the matches. kind = which one.
func life(o: OverPlay) -> void:
	if a.kind != "tour":
		main.story.visible = false
	else:
		Store.data.erase("stars")
	Store.put("coins", 860)
	if a.kind != "tour":
		Store.put("stars", {"e1": 3, "e2": 2, "e3": 1})
	Store.put("skills", {"timing": 3, "power": 1})
	match a.kind:
		"intro":
			main.tell("intro", func() -> void: pass)
			await _wait(50)
			await grab("0")
			main.story._next()
			await _wait(90)
			await grab("1")
			main.story._next()
			main.story._next()
			await _wait(90)
			await grab("2")
		"tour":
			await tour(o)
		"done":
			o.plan = Career.matches()[3]
			main._match = 3
			for q in [4, 0, 6, 1, 4, 4, 6]:
				var i := o.results.size()
				o.results.append({"runs": q, "out": 0, "contact": i % 3, "four": q == 4, "six": q == 6, "shot": ["cover_drive", "pull", "lofted_on"][i % 3], "angle": [44.0, -20.0, -58.0, 100.0, 18.0, -100.0, 5.0][i], "far": [32.0, 9.0, 32.0, 15.0, 32.0, 32.0, 32.0][i]})
			main.hud.visible = false
			var d := Career.judge(o.plan, o.results)
			d.map = o.results.duplicate()
			d.miles = Career.add_and_reach(d)
			main.home.close()
			main.done.show_result(o.plan, d)
			await _wait(200)
			await grab("0")
		"back":
			main.play_match(3, true)
			for q in [4, 0, 1]:
				o.results.append({"runs": q, "out": 1 if q == 0 else 0, "contact": 1, "four": q == 4, "six": false})
			main.hud.board(o)
			await _wait(40)
			main._back_key()
			await _wait(20)
			await grab("0")
			main.ask._go.pressed.emit()
			await _wait(40)
			await grab("1")
			main.home.play_match.emit(3)
			await _wait(40)
			await grab("2")
			main.tell("e8", func() -> void: pass)
			await _wait(120)
			main._back_key()
			await _wait(20)
			await grab("3")
		"drill":
			main.home.close()
			main.over.start_drill(a.line)
			main.practice()
			await _wait(int(a.length))
			await grab("0")
		"drillend":
			main.home.close()
			main.over.start_drill("timing")
			main.practice()
			for i in 10:
				o.results.append({"runs": 1, "out": 0, "contact": 2, "four": false, "six": false, "shot": "push", "suit": 1.0, "t": -60.0 if i < 4 else 5.0, "far": 5.0})
			o.drill.points = 42
			o.state = OverPlay.State.DONE
			main._end_of_over()
			await _wait(40)
			await grab("0")
		"tryshot":
			main.home.try_shot.emit(a.line)
			await _wait(int(a.length))
			await grab("0")
		"lesson":
			main.home.close()
			main._lesson(func() -> void: pass)
			await _wait(int(a.length))
			await grab("0")
		"lost":
			main.home.close()
			main.title.open(false, true)
			Store.lost = "broken" if a.length != "1" else "newer"
			main._cannot_read()
			await _wait(30)
			await grab("0")
			Store.lost = ""
		"match":
			for m: Dictionary in Career.matches():
				Career.saw(m.id)
				Career.saw(m.id + "_won")
			main.play_match(int(a.length) if a.length != "0" else 3, true)
			for q in [4, 0, 1]:
				o.results.append({"runs": q, "out": 1 if q == 0 else 0, "contact": 1, "four": q == 4, "six": false})
			main.hud.board(o)
			await _wait(40)
			await grab("0")
		"book":
			for id in ["t_bablu", "t_golu", "intro_won"]:
				Career.saw(id)
			Career.leave_marks({"rafi": 2, "bablu": 3, "asha": 1})
			for q in ["pull", "cover_drive", "block", "helicopter", "push", "sweep"]:
				Career.learn_shot(q)
			for i in 3:
				main.home._side = i
				main._go_home("book")
				await _wait(40)
				await grab(str(i))
		"insert":
			main.story.visible = true
			main.home.close()
			for q: String in ["bat", "photo", "ticket", "letters", "letter12", "shirt", "window", "trunk", "trunk_open"]:
				if a.line != "0.5" and q not in String(a.line).split(","):
					continue
				main.stage.set_scene("roof" if q in ["bat", "shirt"] else "pitch", a.hand if a.hand is String and a.hand != "1" else "gold", ["you", "sister"])
				main.story.insert.open(q)
				await _wait(6)
				main.story.insert._t = 1.5
				await _wait(6)
				await grab(q)
		"places":
			# Every place of the story, empty, at two hours. line = which ones.
			main.home.close()
			for q: String in ["pitch", "wall", "shop", "home", "roof"]:
				if a.line != "0.5" and q not in String(a.line).split(","):
					continue
				for h: String in ["day", "night"]:
					main.stage.set_scene(q, h, ["you", "bablu"])
					await _wait(30)
					await grab("%s_%s" % [q, h])
		"title":
			main.home.close()
			main.title.open(a.length == "0", true)
			await _wait(int(a.err))
			await grab("0")
		"players":
			main.home.close()
			main.title.open(false, true)
			main.players.open()
			await _wait(20)
			await grab("0")
		"set":
			main._go_home()
			main.sheet._page = a.line if a.line != "0.5" else ""
			main.sheet.open()
			await _wait(20)
			await grab("0")
			for i in 4:
				main.sheet._scroll.scroll_vertical += 600
				await _wait(4)
				await grab(str(i + 1))
		"pages":
			# Every page of the menu, for a new player (length=0) or one who is far (length=1).
			if a.length == "2":
				for m: Dictionary in Career.matches():
					Career.set_stars(m.id, 2)
					Career.saw(m.id + "_won")
				Career.saw("end")
			if a.length == "1":
				for i in 7:
					Career.set_stars(Career.matches()[i].id, 2 + i % 2)
				for id in ["t_bablu", "t_golu", "intro_won", "t_mother"]:
					Career.saw(id)
				Career.leave_marks({"rafi": 2, "bablu": 3, "asha": 1})
				for q in ["pull", "cover_drive", "block", "helicopter", "push", "sweep"]:
					Career.learn_shot(q)
					Career.count_shot(q, {"runs": 4, "contact": 0})
				Career.earn(420, "White shoes")
				Career.earn(20, "Golu talked with you")
				Store.put("career", {"runs": 141, "balls": 98, "outs": 9, "fours": 17, "sixes": 9, "perfect": 23, "matches": 9, "wins": 7, "best": 26})
				Store.put("bests", {"e1": {"runs": 12, "balls": 5}})
				Career.count("fours", 5)
			for q: String in ["home", "map0", "map1", "map2", "train0", "train1", "train2", "train3", "goals", "coins", "stars", "sides", "book0", "book1", "book2"]:
				if a.line != "0.5" and q not in String(a.line).split(","):
					continue
				var part := int(q.right(1))
				main.home._side = part
				main.home._side_map = part
				main.home._side_train = part
				main.home._at.clear()
				main._go_home(q.rstrip("0123456789"))
				await _wait(26)
				await grab(q)
				for c in main.home._body.get_children():
					if c is ScrollContainer:
						# Nothing may be wider than the page.
						var need: float = (c.get_child(0) as Control).get_combined_minimum_size().x
						if need > c.size.x + 0.5:
							print("TOO WIDE %s: %d of %d" % [q, need, c.size.x])
							for z in c.find_children("*", "Control", true, false):
								var zw: float = z.get_combined_minimum_size().x
								if zw > 200.0 and not z is Label and z.get_child_count() > 1:
									print("   ", z.get_class(), " ", zw, " ", z.get_children().map(func(k: Node) -> String: return "%s %d %s" % [k.get_class(), k.get_combined_minimum_size().x if k is Control else 0, k.text if k is Label or k is Button else ""]))
						for j in 4:
							var was: int = c.scroll_vertical
							c.scroll_vertical += int(c.size.y * 0.92)
							await _wait(4)
							if c.scroll_vertical == was:
								break
							await grab("%s_%d" % [q, j + 1])
		"film":
			for q: String in String(a.line).split(","):
				main._go_home("book")
				main.home.film(q)
				main.stage._film_t = -0.22
				await _wait(10)
				await grab(q)
		_:
			main._go_home(a.kind)
			await _wait(50)
			await grab("0")


## Every way to stand in a scene, from the knees up. line = who.
func poses(o: OverPlay) -> void:
	main.hud.visible = false
	var st: Stage = main.stage
	var who: String = a.line if a.line != "0.5" else "you"
	for act: String in ["", "crossed", "hips", "point", "book", "bat", "show", "tea", "letters", "sit", "away", "cheer"]:
		st.set_scene("roof" if act == "sit" else "pitch", "day", [who])
		st.speak(who, 0, act)
		st._pos += Vector3(0.45, 0.1, 1.6) * (Vector3(1, 1, -1) if act == "sit" else Vector3.ONE)
		await _wait(8)
		await grab(act if act != "" else "none")


## From as near as a phone in the hand: line = which moments, angle = from where (degrees round him, 0 = the bowler), kind = body, hands, up.
func close_(o: OverPlay) -> void:
	main.hud.visible = false
	o.paused = true
	o.set_process(false)
	Hours.set_to(a.get("hour", "gold"))
	Hours.film(true)
	o.view.ball.visible = false
	o.view.ball_shadow.visible = false
	o.view.show_mark(Vector3(), 0, 0)
	for f in o.view.fielders + o.view.watchers + [o.view.bowler, o.view.partner]:
		f.visible = false
	o.set_hand(float(a.hand))
	var ball := Vector3(0.22, 0.14, 0.16)
	var r := o.view.batter
	for name_: String in a.line.split(","):
		Rig.cut()
		var at := Vector3(0, 0.9, 0.5)
		if name_.begins_with("salute"):
			r.position = Vector3(0, 0, -0.4)
			r.rotation.y = PI
			o.view.pose_runner(r, o.view.bat, Moves.salute(int(name_.right(1)), 1.3))
		else:
			o.set_hand(float(a.hand))
			var q := name_.split("@")
			var pose: Pose
			match q[0]:
				"stance": pose = Moves.stance()
				"ready": pose = Moves.ready()
				"full": pose = Moves.set_feet(0, 0.16)
				"short": pose = Moves.set_feet(2, 0.16)
				_: pose = (_a_shot(q[0])[0] as Swing).at(float(q[1]))
			if q.size() > 1:
				o.view.pose_solved(pose)
			else:
				o.view.pose_batter(pose, false)
		for i in 2:
			await process_frame
		var hands: Vector3 = (r.to_global(r.holds(0)) + r.to_global(r.holds(1))) * 0.5
		var chest: Vector3 = r.skeleton.global_transform * r.skeleton.get_bone_global_pose(2).origin
		var mid: Vector3 = {"hands": r.to_global(r.holds(1)) if name_.begins_with("salute") else hands, "up": chest + Vector3(0, 0.10, 0)}.get(a.kind, Vector3(chest.x, 0.95, chest.z))
		var far: float = {"hands": 1.0, "up": 2.0}.get(a.kind, 4.6)
		for w: String in a.angle.split(","):
			var g := deg_to_rad(float(w))
			o.cam.fov = 24.0
			o.cam.position = mid + Vector3(sin(g), 0.10, -cos(g)) * far
			o.cam.look_at(mid)
			for i in 2:
				await process_frame
			await grab("%s_%s" % [name_, w])


## A shot as a film: every moment is posed as in the game, but only those in `times` are drawn. line = names of shots, angle = one place
## round him to look from, kind = body, hands, up, or `slow` for the way the replay shows it.
func film_(o: OverPlay) -> void:
	main.hud.visible = false
	o.paused = true
	o.set_process(false)
	Hours.set_to(a.get("hour", "day"))
	for f in o.view.fielders + o.view.watchers + [o.view.bowler, o.view.partner]:
		f.visible = false
	o.view.show_mark(Vector3(), 0, 0)
	var r := o.view.batter
	var span: Array = String(a.times).split(",") if a.times != "" else ["-0.10", "0.62", "0.08"]
	Clock.fixed = true
	for name_: String in (Shots.ALL if a.line in ["", "all"] else a.line.split(",")):
		o.set_hand(float(a.hand))
		Rig.cut()
		var made := _a_shot(name_)
		var st: Swing = made[0]
		var ball: Vector3 = made[1]
		var way := deg_to_rad(Shots.way(name_))
		var next := float(span[0])
		var t := next - 0.05
		var n := 0
		RenderingServer.render_loop_enabled = false
		while next <= float(span[1]) + 0.0001:
			Clock.now += 1000.0 / 60.0
			o.view.pose_solved(st.at(t))
			await process_frame
			if t >= next - 0.0001:
				var b := ball + (Vector3(1, -0.02, 0) * -9.0 * t * -1.0 if t < 0.0 else Vector3(cos(way), 0.25, sin(way)) * 14.0 * t)
				if t < 0.0:
					b = ball + Vector3(9.0 * -t, 0.0, 0.0)
				o.view.place_ball(r.global_transform * b)
				var mid: Vector3 = (r.to_global(r.holds(0)) + r.to_global(r.holds(1))) * 0.5 if a.kind == "hands" else Vector3(0.05, 0.92, -0.10)
				var g := deg_to_rad(float(a.angle))
				var far := 1.1 if a.kind == "hands" else 5.4
				o.cam.fov = 24.0
				o.cam.position = mid + Vector3(sin(g), 0.10, -cos(g)) * far
				o.cam.look_at(mid)
				RenderingServer.render_loop_enabled = true
				await process_frame
				await grab("%s_%02d" % [name_, n])
				RenderingServer.render_loop_enabled = false
				n += 1
				next += float(span[2])
			t += 1.0 / 60.0
		RenderingServer.render_loop_enabled = true


## One small picture of every shot at its best moment, cut out for the book of shots. tools/book.py puts them on one sheet.
const BEST := {"block": 0.05, "push": 0.08, "glance": 0.05, "straight_drive": 0.17, "cover_drive": 0.17, "on_drive": 0.17, "square_drive": 0.17, "back_punch": 0.12, "flick": 0.15, "cut": 0.09, "late_cut": 0.03,
	"slash": 0.12, "pull": 0.05, "sweep": 0.03, "reverse_sweep": 0.02, "ramp": 0.05, "lofted_straight": 0.18, "lofted_on": 0.20, "inside_out": 0.18, "pick_up": 0.20, "hook": 0.12, "upper_cut": 0.07, "slog_sweep": 0.12, "scoop": 0.03, "helicopter": 0.24}
func book_(o: OverPlay) -> void:
	main.hud.visible = false
	o.paused = true
	o.set_process(false)
	Hours.set_to("gold")
	Hours.film(true)
	for c in o.view.get_children():
		if c is Node3D:
			c.visible = c == o.view.batter
		elif c is WorldEnvironment:
			c.environment.background_mode = Environment.BG_COLOR
			c.environment.background_color = Color(1, 0, 1)
	var r := o.view.batter
	r.shadow.visible = false
	Clock.fixed = true
	for name_: String in Shots.ALL:
		Rig.cut()
		var st: Swing = _a_shot(name_)[0]
		var t := -0.12
		t = -0.60
		var stops := [-0.06 if name_ in ["block", "push"] else -0.20, 0.0, maxf(0.42, float(BEST[name_]))]
		var got := 0
		while got < 3:
			Clock.now += 1000.0 / 60.0
			t += 1.0 / 60.0
			o.view.pose_solved(st.at(t))
			for s in r._spots:
				s.visible = false
			await process_frame
			if t >= stops[got]:
				var g_ := deg_to_rad(62.0)
				o.cam.fov = 24.0
				o.cam.position = Vector3(0.10, 1.10, -0.25) + Vector3(sin(g_), 0.06, -cos(g_)) * 6.0
				o.cam.look_at(Vector3(0.10, 1.10, -0.25))
				await process_frame
				await grab("%s_%d" % [name_, got])
				got += 1
		continue
		for s in r._spots:
			s.visible = false
		var g := deg_to_rad(62.0)
		o.cam.fov = 24.0
		o.cam.position = Vector3(0.10, 1.10, -0.25) + Vector3(sin(g), 0.06, -cos(g)) * 6.0
		o.cam.look_at(Vector3(0.10, 1.10, -0.25))
		await process_frame
		await grab(name_)


## One movement as a row of pictures. line = bowl, run, jog, sprint_bat, throw, catch, low, field. kind = the kind of ball,
## angle = where the eye stands around the person (0 in front, 90 at his left side), times = from,to,step.
func action_(o: OverPlay) -> void:
	main.hud.visible = false
	o.paused = true
	o.set_process(false)
	o.view.ball.visible = false
	o.view.ball_shadow.visible = false
	o.view.show_mark(Vector3(), 0, 0)
	var r: Rig = o.view.bowler
	for f in o.view.fielders + o.view.watchers + [o.view.batter, o.view.partner]:
		f.visible = false
	r.position = Vector3(0, 0, -8)
	r.rotation = Vector3.ZERO
	var line: String = a.line
	var st: Motion = {"bowl": Motion.of("bowl/%d" % int(a.kind)), "throw": Motion.of("throw"), "catch": Motion.between("catch", MoveLibrary.CATCH, 2.4), "low": Motion.between("catch", MoveLibrary.CATCH, 0.6), "dive": Motion.between("dive", MoveLibrary.DIVE, 0.7)}.get(line)
	var span: Array = String(a.times).split(",") if a.times != "" else (["-0.60", "0.96", "0.12"] if line == "bowl" else ["0", "1", "0.125"])
	var t := float(span[0])
	var way := deg_to_rad(float(a.angle))
	var i := 0
	while t <= float(span[1]) + 0.001:
		var p: Pose
		match line:
			"run": p = Moves.run(t, 6.0)
			"jog": p = Moves.run(t, 3.0)
			"field": p = Moves.ready_to_field(sin(t * TAU))
			"pick": p = Moves.pick_up()
			"cheer": p = Moves.cheer(t)
			_: p = st.at(t)
		Rig.cut()
		r.apply_now(p)
		o.cam.fov = 26.0
		var mid := r.position + Vector3(0, 1.02, p.hips.z)
		o.cam.position = mid + Vector3(sin(way), 0.12, cos(way)) * 5.4
		o.cam.look_at(mid)
		for k in 2:
			await process_frame
		await grab("%02d" % i)
		i += 1
		t += float(span[2])


## Every shot of the shot book at four moments, seen from the off side and a little from in front.
func shots_(o: OverPlay) -> void:
	main.hud.visible = false
	o.paused = true
	o.set_process(false)
	for f in o.view.fielders + o.view.watchers + [o.view.bowler, o.view.partner]:
		f.visible = false
	for name_: String in (Shots.ALL if a.line == "0.5" else a.line.split(",")):
		var made := _a_shot(name_)
		var st: Swing = made[0]
		var ball: Vector3 = made[1]
		o.cam.fov = 34.0
		o.cam.position = Vector3(3.1, 1.15, -2.3)
		o.cam.look_at(Vector3(0.0, 0.92, -0.25))
		for q: float in [-0.10, 0.0, 0.16, 0.42]:
			Rig.cut()
			o.view.pose_solved(st.at(q))
			o.view.place_ball(Vector3(-ball.z, ball.y, ball.x) if false else Vector3(ball.x, ball.y, -ball.z) if q <= 0.0 else Vector3(0, -3, 0))
			for i in 2:
				await process_frame
			await grab("%02d_%s_%d" % [Shots.ALL.find(name_), name_, int(q * 100.0 + 50.0)])


## The old newspaper picture: two boys, one bat. Written into look/story.
func photo() -> void:
	main.hud.visible = false
	var st: Stage = main.stage
	st.set_scene("pitch", "morning", ["sunny", "you"], {"you": "bat", "sunny": "hips"})
	for i in 30:
		await process_frame
	for w in ["you", "sunny"]:
		st.actors[w].face(1)
	st.set_process(false)
	var cam: Camera3D = main.over.cam
	cam.position = st.world(Vector3(0.10, 1.30, -3.1))
	cam.fov = 31.0
	cam.look_at(st.world(Vector3(0.02, 1.12, 0)))
	for i in 3:
		await process_frame
	await RenderingServer.frame_post_draw
	var img := root.get_texture().get_image()
	var n := mini(img.get_width(), img.get_height())
	img = img.get_region(Rect2i((img.get_width() - n) / 2, (img.get_height() - n) / 2, n, n))
	img.resize(512, 512, Image.INTERPOLATE_LANCZOS)
	var d := Dice.new(4)
	for y in 512:
		for x in 512:
			var c := img.get_pixel(x, y)
			var g := c.r * 0.30 + c.g * 0.55 + c.b * 0.15
			g = clampf((g - 0.5) * 1.15 + 0.5 + d.between(-0.045, 0.045), 0.0, 1.0)
			var far := Vector2(x - 256, y - 256).length() / 362.0
			g *= 1.0 - 0.35 * far * far
			img.set_pixel(x, y, Color(0.16 + 0.80 * g, 0.12 + 0.74 * g, 0.08 + 0.60 * g))
	DirAccess.make_dir_recursive_absolute("res://look/story")
	img.save_jpg("res://look/story/photo.jpg", 0.9)


## One real ball of a match with everything around it: talk, movement, running, the last shot again.
## length = which match, mode = seed, angle and size = the flick, times = from,to,step, hand -1 = left, line = move, need = runs still needed
func play(o: OverPlay) -> void:
	Clock.fixed = true
	Clock.now = 100000.0
	Clock.step = 1.0 / 60.0
	main.story.visible = false
	var i := int(a.length)
	main._match = i
	Career.book().matches[i].hour = a.get("hour", Career.matches()[i].hour)
	main.play_match(i, true)
	o._seed = int(a.get("seed", "1"))
	for k in int(a.get("done", "0")):
		o.results.append({"runs": 1, "out": 0, "contact": 1, "four": false, "six": false})
	if a.has("need"):
		o.plan.need = o.total() + int(a.need)
	if a.has("heat"):
		o.heat = float(a.heat)
	o.next_ball()
	var want: PackedStringArray = String(a.times).split(",")
	var from := float(want[0])
	var to := float(want[1])
	var every := float(want[2])
	var next := from
	var n := 0
	var sent := false
	var moved := false
	# Only the pictures that are kept are drawn. That is many times faster without a graphics card.
	RenderingServer.render_loop_enabled = false
	if a.has("near"):
		_last_eye(_near.bind(o, String(a.near)))
	while true:
		Clock.now += 1000.0 / 60.0
		await process_frame
		if o.state == OverPlay.State.RUN_UP and not moved and a.has("move"):
			moved = true
			o.touch(0, Clock.ms(), Vector2(300, 900))
			o.touch(2, Clock.ms() + 5.0, Vector2(300 + float(a.move) * 82.0 * o.thumb.dp, 900))
			o.touch(1, Clock.ms() + 9.0, Vector2(300 + float(a.move) * 82.0 * o.thumb.dp, 900))
		var ideal: float = o._release + o._ball["flight"] * 1000.0 - BallRule.LEAD_MS + float(a.err)
		if o.state == OverPlay.State.FLIGHT and not sent and Clock.ms() >= ideal:
			sent = true
			var dir := Vector2(sin(deg_to_rad(float(a.angle))), -cos(deg_to_rad(float(a.angle)))) * o.thumb.dp
			if a.angle == "auto":
				var side := deg_to_rad(float(BallRule.natural_sides(o._ball, o._move_to)[0]))
				dir = Vector2(sin(side), -cos(side)) * o.thumb.dp
			o.touch(0, ideal - 300.0, Vector2(300, 900))
			for k in 8:
				o.touch(2, ideal + k * 9.0, Vector2(300, 900) + dir * lerpf(10.0, float(a.size), k / 7.0))
			o.touch(1, ideal + 80.0, Vector2(300, 900) + dir * float(a.size))
		if o._offered > 0.0 and a.has("call") and (Clock.ms() - o._release) / 1000.0 > o._contact + float(a.call):
			o.call_run()
		var t := (Clock.ms() - o._release) / 1000.0 if o.state != OverPlay.State.WAIT else -2.0
		if o.state == OverPlay.State.REPLAY:
			t = 50.0 + o._replay
		if t >= next or (t >= 50.0 and next < 50.0 and to > 50.0):
			if next < 50.0 and t >= 50.0:
				next = 50.0
			RenderingServer.render_loop_enabled = true
			await process_frame
			await RenderingServer.frame_post_draw
			root.get_texture().get_image().save_jpg("res://%s_%02d.jpg" % [a.out, n], 0.92)
			RenderingServer.render_loop_enabled = false
			n += 1
			next += every
		if next > to or main.done.visible:
			break
	RenderingServer.render_loop_enabled = true
	if a.has("after"):
		# And what comes after it: the walk back to the next ball.
		var had := o.results.size()
		var k := 0
		while k < int(a.after):
			Clock.now += 1000.0 / 60.0
			await process_frame
			if o.results.size() > had or k > 0:
				k += 1
				if k % 5 == 1:
					await RenderingServer.frame_post_draw
					root.get_texture().get_image().save_jpg("res://%s_x%03d.jpg" % [a.out, k], 0.92)
	print("PLAY runs ", o._result.get("runs"), " out ", o._result.get("out"), " shot ", o._result.get("shot"), " offered ", o._offered)


## Runs after everything else in a picture, so it has the last word about the camera.
class Last extends Node:
	var what: Callable
	func _process(_dt: float) -> void:
		what.call()


func _last_eye(what: Callable) -> void:
	var l := Last.new()
	l.what = what
	l.process_priority = 100000
	root.add_child(l)


## Many balls of a real match, each one at the same moments around the hit. times = seconds from the hit, near = who,angle,distance
func hits(o: OverPlay) -> void:
	Clock.fixed = true
	Clock.now = 100000.0
	Clock.step = 1.0 / 60.0
	main.story.visible = false
	main.practice()
	o = main.over
	Hours.set_to(a.get("hour", "day"))
	if float(a.hand) < 0.0:
		o.set_hand(-1.0)
	o._seed = int(a.get("seed", "1"))
	var d := Dice.new(int(a.get("seed", "1")))
	o.next_ball()
	_last_eye(func() -> void: _near(main.over, String(a.get("near", "you,70"))))
	var at: Array = Array(String(a.times).split(",")).map(func(x: String) -> float: return float(x))
	RenderingServer.render_loop_enabled = false
	var sizes := [60.0, 90.0, 75.0, 40.0, 140.0]
	var ball := 0
	var sent := -1.0
	var k := 0
	while ball < int(a.get("balls", "8")):
		Clock.now += 1000.0 / 60.0
		await process_frame
		o = main.over
		if o.state == OverPlay.State.DONE:
			main.practice()
			continue
		var ideal: float = o._release + o._ball["flight"] * 1000.0 - BallRule.LEAD_MS
		if o.state == OverPlay.State.FLIGHT and sent != o._release and Clock.ms() >= ideal - 60.0:
			sent = o._release
			k = 0
			ideal += d.between(-55.0, 55.0)
			var side := deg_to_rad(float(BallRule.natural_sides(o._ball, o._move_to)[ball % BallRule.natural_sides(o._ball, o._move_to).size()]) + d.between(-25.0, 25.0))
			var dir := Vector2(sin(side) * o.view.hand, -cos(side)) * o.thumb.dp
			o.touch(0, ideal - 300.0, Vector2(300, 900))
			for j in 8:
				o.touch(2, ideal + j * 9.0, Vector2(300, 900) + dir * lerpf(10.0, sizes[ball % 5], j / 7.0))
			o.touch(1, ideal + 80.0, Vector2(300, 900) + dir * sizes[ball % 5])
		if sent == o._release and o._shot != null and k < at.size() and o._t(Clock.ms()) - o._contact >= float(at[k]):
			RenderingServer.render_loop_enabled = true
			await process_frame
			await RenderingServer.frame_post_draw
			root.get_texture().get_image().save_jpg("res://%s_%02d_%02d.jpg" % [a.out, ball, k], 0.92)
			RenderingServer.render_loop_enabled = false
			k += 1
			if k == at.size():
				print("%d %s y=%.2f z=%.2f lead=%.2f stroke=%d" % [ball, o._result.get("shot"), o._ball["to"][1], o._ball["to"][0], o._contact - o._swing_ms / 1000.0, o._result.touch.stroke])
				ball += 1
		if sent == o._release and k < at.size() and (o._run_from != null or o.state == OverPlay.State.CUT):
			if k > 0:
				ball += 1
			k = 99
	RenderingServer.render_loop_enabled = true


## Every finished shot of the library for every height, at the same moments. line = names or all, angle = where the eye stands
func library(o: OverPlay) -> void:
	main.hud.visible = false
	o.paused = true
	o.set_process(false)
	Hours.set_to("day")
	Hours.film(true, 2.0)
	o.view.show_mark(Vector3(), 0, 0)
	for r: Rig in o.view.fielders + o.view.watchers + [o.view.bowler, o.view.partner]:
		r.visible = false
	Clock.fixed = true
	if float(a.hand) < 0.0:
		o.view.set_hand(-1.0)
	RenderingServer.render_loop_enabled = false
	var at: Array = Array(String(a.times).split(",")).map(func(x: String) -> float: return float(x))
	var n := 0
	for name_: String in (Shots.ALL if a.line in ["all", "0.5"] else Array(String(a.line).split(","))):
		for h in Swing.HEIGHTS.size():
			if MoveLibrary.shot(name_, h, 1) == null or (a.has("h") and int(a.h) != h):
				continue
			var ball := Vector3(0.0, Swing.HEIGHTS[h], float(a.get("z", {"glance": -0.1, "pull": -0.1, "hook": -0.1, "sweep": -0.1, "slog_sweep": -0.1, "flick": -0.15, "pick_up": -0.15, "on_drive": -0.05, "lofted_on": -0.05}.get(name_, 0.16))))
			ball.x = Swing.meets(name_, ball)
			var sw := Swing.new()
			sw.aim(name_, ball)
			Rig.cut()
			var t := -0.9
			var k := 0
			while k < at.size():
				Clock.now += 1000.0 / 120.0
				t += 1.0 / 120.0
				await process_frame
				o.view.pose_solved(sw.at(t))
				o.view.place_ball(Vector3(ball.z * o.view.hand, ball.y, -ball.x) + Vector3(0, 0, -5.0 * maxf(0.0, -t)), t <= 0.01)
				if t < float(at[k]):
					continue
				var d := deg_to_rad(float(a.angle))
				var mid := Vector3(-0.5 * o.view.hand, 0.92, 0.15)
				o.cam.fov = 40.0
				o.cam.position = mid + Vector3(sin(d) * o.view.hand, 0.10, -cos(d)) * float(a.get("far", "3.1"))
				o.cam.look_at(mid, Vector3.UP)
				RenderingServer.render_loop_enabled = true
				await RenderingServer.frame_post_draw
				root.get_texture().get_image().save_jpg("res://%s_%02d_%s_%d_%02d.jpg" % [a.out, n, name_, roundi(Swing.HEIGHTS[h] * 100.0), k], 0.9)
				RenderingServer.render_loop_enabled = false
				k += 1
			n += 1
	RenderingServer.render_loop_enabled = true


## Plays until each wanted ending has come, and films it as the player sees it. line = bowled,caught,behind,runout,roof,six,four,dropped
## times = from,to,step in seconds after the hit
func ends(o: OverPlay) -> void:
	Clock.fixed = true
	Clock.now = 100000.0
	Clock.step = 1.0 / 60.0
	main.story.visible = false
	main.practice()
	o = main.over
	Hours.set_to(a.get("hour", "day"))
	if float(a.hand) < 0.0:
		o.set_hand(-1.0)
	var d := Dice.new(int(a.get("seed", "3")))
	var span: PackedFloat64Array = String(a.times).split_floats(",")
	if a.has("near"):
		_last_eye(func() -> void: _near(main.over, String(a.near)))
	RenderingServer.render_loop_enabled = false
	for want: String in String(a.line).split(","):
		var sent := -1.0
		var next := span[0]
		var found := false
		var n := 0
		var late := 0.0
		var tries := 0
		while tries < 400 and (n == 0 or found):
			Clock.now += 1000.0 / 60.0
			await process_frame
			o = main.over
			if o.state == OverPlay.State.DONE:
				main.hud.leave_summary()
				main.practice()
				continue
			if want == "roof":
				o._ground.rule = "roof"
			if want in ["bowled", "behind"]:
				# A hard school, or it would take hours.
				o._ground.ease = 0.42
				o._ground.hands = 3.0
				if o.state == OverPlay.State.WAIT and want == "bowled":
					o._ball = BallRule.make(o._ground, 0, 0 + tries % 2, -0.12, false, 30 + tries)
			var ideal: float = o._release + o._ball["flight"] * 1000.0 - BallRule.LEAD_MS
			if o.state == OverPlay.State.FLIGHT and sent != o._release and Clock.ms() >= ideal - 90.0:
				if late == 0.0:
					late = d.between(-85.0, 100.0) if want in ["bowled", "behind", "caught", "dropped"] else d.between(-20.0, 20.0) + 0.01
				if want == "bowled":
					sent = o._release                             # he leaves it, and it was straight
					tries += 1
				elif Clock.ms() >= ideal + late:
					sent = o._release
					tries += 1
					var side := deg_to_rad(float(BallRule.natural_sides(o._ball, o._move_to)[0]) + d.between(-45.0, 45.0))
					var dir := Vector2(sin(side) * o.view.hand, -cos(side)) * o.thumb.dp
					var size := 150.0 if want in ["caught", "six", "roof", "dropped"] else 80.0
					o.touch(0, ideal + late - 300.0, Vector2(300, 900))
					for j in 8:
						o.touch(2, ideal + late + j * 9.0, Vector2(300, 900) + dir * lerpf(10.0, size, j / 7.0))
					o.touch(1, ideal + late + 80.0, Vector2(300, 900) + dir * size)
					late = 0.0
			if want == "runout" and o._offered > 0.02 and o._offered < 0.45:
				o.call_run()
			if not o._decided or o._result.is_empty() or sent != o._release and n == 0:
				if n > 0: break
				continue
			var r: Dictionary = o._result
			found = {"bowled": r.out == 1, "caught": r.out == 2, "behind": r.out == 3, "runout": r.out == 4, "roof": r.out == 5,
				"six": r.six, "four": r.four, "dropped": r.get("dropped", false)}[want]
			var t := o._t(Clock.ms()) - o._contact
			if found and (t >= next or o.state == OverPlay.State.CUT) and o.state != OverPlay.State.WAIT:
				if t > span[1] or o.state in [OverPlay.State.REPLAY, OverPlay.State.CUT]:
					break
				RenderingServer.render_loop_enabled = true
				await process_frame
				await RenderingServer.frame_post_draw
				root.get_texture().get_image().save_jpg("res://%s_%s_%02d.jpg" % [a.out, want, n], 0.92)
				RenderingServer.render_loop_enabled = false
				n += 1
				next += span[2]
		print("END ", want, " ", n, " pictures after ", tries, " balls")
		while o.state != OverPlay.State.WAIT and o.state != OverPlay.State.DONE:
			Clock.now += 1000.0 / 60.0
			await process_frame
	RenderingServer.render_loop_enabled = true


## Every shot of the book in a real match: line = names or all, times = seconds from the hit (live), film = seconds in its replay, through
## the cameras of the game. near=... looks at the live part from close by.
func each(o: OverPlay) -> void:
	Clock.fixed = true
	Clock.now = 100000.0
	Clock.step = 1.0 / 60.0
	main.story.visible = false
	main.practice()
	o = main.over
	Hours.set_to(a.get("hour", "day"))
	if float(a.hand) < 0.0:
		o.set_hand(-1.0)
	var e: RefCounted = load("res://tests/each_shot.gd").new()
	e.both = a.get("long", "1") == "1"
	e.plan(Shots.ALL if a.line in ["", "all", "0.5"] else Array(String(a.line).split(",")), int(a.get("variants", "1")), [float(a.err)] if a.err != "0" else [0.0, -45.0, 45.0])
	if a.has("near"):
		_last_eye(func() -> void:
			if main.over.state != OverPlay.State.REPLAY or a.has("close"):
				_near(main.over, String(a.near)))
	var at: Array = Array(String(a.times).split(",", false)).map(func(x: String) -> float: return float(x))
	var film: Array = Array(String(a.get("film", "")).split(",", false)).map(func(x: String) -> float: return float(x))
	RenderingServer.render_loop_enabled = false
	var k := 0
	var j := 0
	var n := -1
	var was: Array = []
	while true:
		Clock.now += 1000.0 / 60.0
		await process_frame
		o = main.over
		if o.state == OverPlay.State.DONE:
			main.practice()
			continue
		if not e.step(o):
			break
		if e.now_ != was:
			was = e.now_
			n += 1
			k = 0
			j = 0
		var take := ""
		if o.state == OverPlay.State.REPLAY:
			if o._film.n == 0:
				j = 0 if o._film.past < 0.03 else j
			var span: Dictionary = o._film.shots[mini(o._film.n, o._film.shots.size() - 1)]
			if span.kind != "ball" and j < film.size() and o._film.s >= float(film[j]):
				take = "r%d_%02d" % [o._film.n, j]
				j += 1
			if o._film.n >= 1 and o._film.past < 0.03:
				j = 0
		elif o._shot != null and k < at.size() and o._t(Clock.ms()) - o._contact >= float(at[k]):
			take = "l_%02d" % k
			k += 1
		if take != "":
			RenderingServer.render_loop_enabled = true
			await process_frame
			await RenderingServer.frame_post_draw
			root.get_texture().get_image().save_jpg("res://%s_%02d_%s_%s.jpg" % [a.out, n, e.now_[0], take], 0.92)
			RenderingServer.render_loop_enabled = false
	RenderingServer.render_loop_enabled = true


## Looks at one person from close by, in the middle of a real match: near=who,angle,distance. who: you, partner, bowler, gather
func runs(o: OverPlay) -> void:
	# Two people run: line = how many runs, times = from,to,step, near = you or partner, angle, far; kind=1 for a close one with a slide
	Clock.fixed = true
	Clock.now = 100000.0
	Clock.step = 1.0 / 60.0
	main.story.visible = false
	main.practice()
	o = main.over
	Hours.set_to(a.get("hour", "day"))
	if float(a.hand) < 0.0:
		o.set_hand(-1.0)
	for i in 30:
		Clock.now += 1000.0 / 60.0
		await process_frame
	o.set_process(false)
	var span: PackedFloat64Array = String(a.times).split_floats(",")
	var legs := []
	for i in int(a.line):
		legs.append(0.25 + i * o._leg())
	o._result = {"legs": legs, "out": BallRule.Out.NO, "shot": "cover_drive", "four": false, "six": false, "runs": legs.size(), "spare": 0.1}
	o._called = String(a.kind) == "1"
	o._decided = true
	o._arrive = 99.0
	o.view.show_mark(Vector3(), 0, 0)
	o.view.ball.visible = false
	var s := 0.24
	var next := span[0]
	var n := 0
	RenderingServer.render_loop_enabled = false
	while s < span[1]:
		s += 1.0 / 60.0
		Clock.now += 1000.0 / 60.0
		o._run_between(s, 1.0 / 60.0)
		_near(o, String(a.get("near", "you,90,5")))
		await process_frame
		if s >= next:
			RenderingServer.render_loop_enabled = true
			await process_frame
			await RenderingServer.frame_post_draw
			root.get_texture().get_image().save_jpg("res://%s_%02d.jpg" % [a.out, n], 0.92)
			RenderingServer.render_loop_enabled = false
			n += 1
			next += span[2]
	RenderingServer.render_loop_enabled = true


func _near(o: OverPlay, how: String) -> void:
	var w := how.split(",")
	var r: Rig = {"you": o.view.batter, "partner": o.view.partner, "bowler": o.view.bowler}.get(w[0], o.view.batter)
	if w[0] == "gather" and o._result.get("fielder", -1) >= 0:
		r = o._who(o._result.fielder)
	elif w[0].begins_with("field"):
		r = o.view.fielders[int(w[0].trim_prefix("field"))]
	var at := r.transform * Vector3(r.head_at.x, 0.0, r.head_at.z)
	var d := deg_to_rad(float(w[1]))
	var far := float(w[2]) if w.size() > 2 else 3.2
	o.cam.fov = 40.0
	o.cam.position = at + Vector3(sin(d), 0, -cos(d)) * far + Vector3(0, 1.25, 0)
	o.cam.look_at(at + Vector3(0, 0.95, 0), Vector3.UP)
	main.hud.visible = false


## Whole scenes, one picture for each line. line = ids with commas, kind = which option is chosen.
func scene(_o: OverPlay) -> void:
	for id: String in String(a.line).split(","):
		main.tell(id, func() -> void: pass)
		var k := 0
		var only := String(a.get("only", "")).split_floats(",", false)
		while main.story.visible and k < 60:
			# With --fixed-fps only the saved pictures are drawn (FIXED=1 tools/pic.sh ...).
			RenderingServer.render_loop_enabled = OS.get_environment("FIXED") == ""
			await _wait(24)
			main.story._shown = 1000.0
			RenderingServer.render_loop_enabled = true
			await _wait(3)
			if only.is_empty() or only.has(float(k)):
				await grab("%s_%02d" % [id, k])
			k += 1
			if main.story._wait_choice:
				var l: Dictionary = main.story._lines[main.story._at]
				main.story._choose(l.options[mini(int(a.kind), l.options.size() - 1)])
			elif not main.story._ended:
				# A tap during the establishing shot ends its pause. Leaving
				# the timer running can advance a second time during a choice.
				main.story._quiet = 0.0
				main.story._next()


## How bright the face of each speaker is, in every line of the scenes in `line` (or in all of them): printed, no pictures.
## Every shot at the same moments, from two places at once: angle=30,100
func film2(o: OverPlay) -> void:
	main.hud.visible = false
	o.paused = true
	o.set_process(false)
	Hours.set_to("morning")
	for f in o.view.fielders + o.view.watchers + [o.view.bowler, o.view.partner]:
		f.visible = false
	o.view.show_mark(Vector3(), 0, 0)
	var r := o.view.batter
	Clock.fixed = true
	for name_: String in String(a.line).split(","):
		Rig.cut()
		var made := _a_shot(name_)
		var st: Swing = made[0]
		var ball: Vector3 = made[1]
		var way := deg_to_rad(Shots.way(name_))
		var n := 0
		for g: String in String(a.angle).split(","):
			for q: String in String(a.times).split(","):
				var t := float(q)
				o.view.pose_solved(st.at(t))
				var b := ball + Vector3(9.0 * -t, 0.0, 0.0) if t < 0.0 else ball + Vector3(cos(way), 0.25, sin(way)) * 14.0 * t
				o.view.place_ball(r.global_transform * b)
				var mid := Vector3(0.05, 0.95, -0.10)
				var w := deg_to_rad(float(g))
				o.cam.fov = 26.0
				o.cam.position = mid + Vector3(sin(w), 0.10, -cos(w)) * 5.2
				o.cam.look_at(mid)
				await _wait(1)
				await grab("%s_%02d" % [name_, n])
				n += 1


## A movement of a bowler or a fielder. line=bowl/0,dive/2 times=... angle=from where
func body_(o: OverPlay) -> void:
	main.hud.visible = false
	o.paused = true
	o.set_process(false)
	for f in o.view.fielders + o.view.watchers + [o.view.batter, o.view.partner, o.view.bowler]:
		f.visible = false
	var r := Cast.make("rafi", true, true)
	o.view.add_child(r)
	r.position = Vector3(3, 0, -6)
	r.plants = false
	Clock.fixed = true
	var n := 0
	for name_: String in a.line.split(","):
		var m := Motion.of(name_)
		var k := 0
		for t: String in String(a.times).split(","):
			var p := m.at(float(t))
			r.apply_now(p)
			o.view.place_ball(r.global_transform * r.holds(1))
			var g := deg_to_rad(float(a.angle))
			var mid := r.position + Vector3(0, 0.95, p.hips.z)
			o.cam.position = mid + Vector3(sin(g), 0.05, cos(g)) * 5.2
			o.cam.fov = 26.0
			o.cam.look_at(mid)
			await _wait(1)
			await grab("%d_%02d" % [n, k])
			k += 1
		n += 1


## People beside each other, whole or only their faces. line = who, a + behind the name puts on the kit: omi,you+   kind=face
func row(o: OverPlay) -> void:
	main.hud.visible = false
	o.paused = true
	o.set_process(false)
	Hours.film(true, float(a.get("film", "1.4")))
	for f in o.view.fielders + o.view.watchers + o.view.guests + [o.view.batter, o.view.partner, o.view.bowler]:
		f.visible = false
	o.view.ball.visible = false
	o.view.ball_shadow.visible = false
	var i := 0
	for q: String in a.line.split(","):
		var who := q.trim_suffix("+").trim_suffix("*")
		var r := Cast.make(who, true, true, a.get("outfit", ""))
		o.view.add_child(r)
		r.position = Vector3(3, 0, -6)
		r.rotation.y = 0.35
		var p := Moves.stand(0.3 + i)
		p.look = Vector3(-0.6, 1.60, 6)
		r.apply_now(p)
		r.face(int(a.get("mood", "1")))
		r.gear(q.ends_with("+"), q.ends_with("+"), q.ends_with("+"), "river" if q.ends_with("*") else "")
		await _wait(8)
		var near_: bool = a.kind == "face"
		var mid := r.global_transform * r.head_at + Vector3(0, -0.10, 0) if near_ else r.position + Vector3(0, 0.90, 0)
		o.cam.fov = 17.0 if near_ else 24.0
		o.cam.position = mid + Vector3(-0.12, 0.06, 1.0).normalized() * (2.1 if near_ else 4.9)
		o.cam.look_at(mid)
		await _wait(2)
		await grab(q.replace("+", "_kit").replace("*", "_cap"))
		r.queue_free()
		i += 1


## A face from near with each shape it can make. line=who
func mouths() -> void:
	main.over.visible = true
	var r := Cast.make(a.line, true, true)
	main.over.view.add_child(r)
	r.position = Vector3(3.0, 0, -3.0)
	main.over.paused = true
	for k: String in ["", "smile", "open", "wide", "round", "press", "bite", "sad", "up", "down", "hair"]:
		r.set_process(false)
		r.apply_now(Moves.stand())
		for part: String in ["face", "lashes"]:
			var m: MeshInstance3D = r.parts[part]
			for i in m.get_blend_shape_count():
				m.set_blend_shape_value(i, 1.0 if m.mesh.get_blend_shape_name(i) == k else 0.0)
		var head := r.global_transform * r.head_at - Vector3(0, 0.10 if k != "hair" else 0.03, 0)
		var c: Camera3D = main.over.cam
		c.position = head + (Vector3(0.18, 0.04, 0.72) if k != "hair" else Vector3(-0.75, 0.35, -0.15))
		c.fov = 22.0
		c.look_at(head + Vector3(0, 0.01, 0))
		main.over.set_process(false)
		main.over.hud.visible = false
		await _wait(3)
		await grab(k if k != "" else "calm")


func facelight() -> void:
	var ids: Array = String(a.line).split(",") if String(a.line) != "all" else Career.book().scenes.keys()
	for id: String in ids:
		main.tell(id, func() -> void: pass)
		var each := {}
		for k in 70:
			if not main.story.visible:
				break
			await _wait(9)
			var st: Stage = main.stage
			if main.story._box.visible and st.actors.has(st.talker):
				var img := root.get_texture().get_image()
				var cam: Camera3D = main.over.cam
				var at := cam.unproject_position(st._nose(st.talker)) * Vector2(img.get_size()) / root.get_visible_rect().size
				var r: float = 0.05 / (cam.global_position.distance_to(st._nose(st.talker)) * tan(deg_to_rad(cam.fov * 0.5)) * 2.0) * img.get_height()
				var sum := 0.0
				var n := 0
				for x in range(-3, 4):
					for y in range(-3, 4):
						var q := Vector2i(at + Vector2(x, y) * r / 3.0)
						if Rect2i(Vector2i(), img.get_size()).has_point(q):
							sum += img.get_pixelv(q).get_luminance()
							n += 1
				if n > 0:
					var v: float = sum / n
					var was: Array = each.get(st.talker, [9.0, 0.0])
					each[st.talker] = [minf(was[0], v), maxf(was[1], v)]
			main.story._shown = 1000.0
			if main.story._wait_choice:
				var l: Dictionary = main.story._lines[main.story._at]
				main.story._choose(l.options[0])
			elif main.story._quiet > 0.0:
				main.story.tap()
			else:
				main.story._next()
		var out := ""
		for w: String in each:
			out += "  %s %.2f-%.2f" % [w, each[w][0], each[w][1]]
		print("FACE %s %s %s%s" % [id, main.stage.place, Hours.now, out])
		main.story.visible = false


func _wait(n: int) -> void:
	for i in n:
		await process_frame


## The small round pictures of everybody for the lists. Written into look/people.
func faces(o: OverPlay) -> void:
	main.hud.visible = false
	o.paused = true
	o.set_process(false)
	Hours.set_to(a.get("hour", "gold"))
	Hours.film(true)
	for c in o.view.get_children():
		if c is Node3D:
			c.visible = false
		elif c is WorldEnvironment:
			c.environment.background_mode = Environment.BG_COLOR
			c.environment.background_color = Color(1, 0, 1)
	if "machine" in a.line.split(","):
		var i := Props.big("machine")
		o.view.add_child(i)
		i.position = Vector3(3, 0, -6)
		i.rotation.y = 0.35
		await _wait(6)
		o.cam.fov = 30.0
		o.cam.position = Vector3(3, 1.72, -6) + Vector3(0.0, 0.10, 1.9)
		o.cam.look_at(Vector3(3, 1.52, -6))
		await _wait(3)
		await RenderingServer.frame_post_draw
		_round_face(root.get_texture().get_image(), "machine")
		i.queue_free()
	for who: String in Cast.PEOPLE:
		if a.line != "0.5" and not who in a.line.split(","):
			continue
		var r := Cast.make(who, false)
		o.view.add_child(r)
		r.position = Vector3(3, 0, -6)
		var way := float(a.get("way", "2.75"))              # from where the eye looks
		r.rotation.y = way - 0.22
		var p := Moves.stand(0.3)
		p.look = Vector3(1.0, 1.60, 6)
		r.apply_now(p)
		r.face(1)
		for i in 12:
			await process_frame
		var head := r.global_transform * r.head_at
		o.cam.fov = 13.0
		o.cam.position = head + Vector3(sin(way), 0.03, cos(way)) * 1.45
		o.cam.look_at(head + Vector3(0, -0.050, 0))
		for i in 2:
			await process_frame
		await RenderingServer.frame_post_draw
		_round_face(root.get_texture().get_image(), who)
		r.queue_free()


## A head in a circle, on the colour of the team.
func _round_face(img: Image, who: String) -> void:
	var n := mini(img.get_width(), img.get_height())
	img = img.get_region(Rect2i((img.get_width() - n) / 2, (img.get_height() - n) / 2, n, n))
	img.convert(Image.FORMAT_RGBA8)
	# The team colour behind the head, lighter in the middle.
	for y in n:
		for x in n:
			var c := img.get_pixel(x, y)
			var m := clampf((minf(c.r, c.b) - c.g - 0.30) / 0.40, 0.0, 1.0)
			if m > 0.0:
				var q := Vector2(x, y) / n - Vector2(0.5, 0.42)
				var g := Color("#3E6FB8").lerp(Color("#152A58"), smoothstep(0.05, 0.62, q.length()))
				var clean := Color(maxf(0.0, c.r - m), c.g, maxf(0.0, c.b - m))
				img.set_pixel(x, y, clean.lerp(g, m) if m > 0.98 else Color(clean.r + g.r * m, clean.g + g.g * m, clean.b + g.b * m))
			else:
				img.set_pixel(x, y, Color(pow(c.r, 0.74), pow(c.g, 0.74), pow(c.b, 0.74)))          # so small a face has to be bright
	img.resize(192, 192, Image.INTERPOLATE_LANCZOS)
	for y in 192:
		for x in 192:
			var d := Vector2(x - 95.5, y - 95.5).length()
			if d > 94.0:
				img.set_pixel(x, y, Color(img.get_pixel(x, y), clampf(95.5 - d, 0.0, 1.0)))
	img.save_png("res://look/people/%s_face.png" % who)


## A whole visit with a perfect player: the story, the first ball, home, a match, its end, home again.
func tour(o: OverPlay) -> void:
	var n := 0
	var said := ""
	var played := {}
	Engine.max_fps = 0
	for i in 60 * 170:
		await process_frame
		var now := "story" if main.story.visible else "home" if main.home.visible else "done" if main.done.visible else "pitch"
		if now != said:
			said = now
			print("TOUR ", now, " coins ", Career.coins(), " stars ", Career.all_stars(), " runs ", o.total(), " plan ", o.plan.get("id", "-"))
			await _wait(26)
			await grab(str(n))
			n += 1
		if n > 8:
			break
		match now:
			"story":
				if i % 24 == 0:
					main.story._shown = 1000.0
					main.story._next()
			"home":
				await _wait(20)
				main.home.play_match.emit(Career.next())
			"done":
				await _wait(150)
				await grab(str(n))
				n += 1
				main.done.go_on.emit()
				main.done.visible = false
			"pitch":
				if o.state == OverPlay.State.FLIGHT and not played.has(o._release):
					var at: float = o._release + o._ball["flight"] * 1000.0 - BallRule.LEAD_MS
					if Phone.now_ms() >= at:
						played[o._release] = true
						var side := deg_to_rad(float(BallRule.natural_sides(o._ball)[0]))
						var dir := Vector2(sin(side), -cos(side)) * o.thumb.dp
						var p := Vector2(300, 900)
						o.touch(0, at - 300.0, p)
						for k in 8:
							o.touch(2, at + k * 9.0, p + dir * lerpf(10.0, 90.0, k / 7.0))
						o.touch(1, at + 80.0, p + dir * 90.0)
	print("TOUR end after ", n, " pictures")


## A shot as it is played to a ball that suits it, and where that ball is met.
func _a_shot(name_: String) -> Array:
	var y: float = {"helicopter": 0.14, "sweep": 0.35, "slog_sweep": 0.35, "reverse_sweep": 0.35, "hook": 1.15, "pull": 1.0, "upper_cut": 1.15, "cut": 0.85, "back_punch": 0.85, "slash": 0.75}.get(name_, 0.45)
	var ball := Vector3(0.10 if Shots.way(name_) < 0 else 0.22, y, 0.16)
	var st := Swing.new()
	ball.x = Swing.meets(name_, ball)
	st.aim(name_, ball)
	return [st, ball]
