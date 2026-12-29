extends SceneTree
## A short film of the game with its sound, for whoever wants to see it without a phone.
## xvfb-run godot --path . --write-movie out/film.avi --fixed-fps 30 --resolution 720x1600 -s tools/film.gd -- line=s_open/5/3.2,six,...
## A scene: id/line/seconds. A ball: match:seed:kind/length/line:angle:size:from:to[:yes][:held]. The takes are written to out/film.txt:
## first and last picture of each. tools/film.sh cuts them together.

const FPS := 30.0
var a := {"line": "", "marks": "took_bablu"}
var main: Node
var takes: Array[String] = []


func _init() -> void:
	for q in OS.get_cmdline_user_args():
		if q.contains("="):
			a[q.get_slice("=", 0)] = q.substr(q.find("=") + 1)
	go()


func tick(n := 1) -> void:
	for i in n:
		Clock.now += 1000.0 / FPS
		await process_frame


func go() -> void:
	Store.folder = "user://film_"
	for i in 2:
		DirAccess.remove_absolute(Store.folder + "career_%d.json" % i)
	Clock.fixed = true
	Clock.step = 1.0 / FPS
	Clock.now = 1000.0
	RenderingServer.render_loop_enabled = false
	main = load("res://main.tscn").instantiate()
	root.add_child(main)
	await process_frame
	Career.jump_to_school()
	var marks: Dictionary = Store.fetch("marks", {})
	for m: String in String(a.marks).split(","):
		marks[m] = 1
	Store.put("marks", marks)
	Store.put("learned_calls", true)
	main.title.visible = false
	main.home.close()
	await tick(10)
	for q: String in String(a.line).split(","):
		if q.contains(":"):
			await ball(q.split(":"))
		else:
			await scene(q.split("/"))
	var f := FileAccess.open("res://out/film.txt", FileAccess.WRITE)
	f.store_string("\n".join(takes) + "\n")
	f.close()
	quit()


## From here on every picture counts, until cut().
var _from := 0


func roll() -> void:
	RenderingServer.render_loop_enabled = true
	await tick(2)
	_from = Engine.get_process_frames()


func cut(name_: String) -> void:
	takes.append("%d %d %s" % [_from, Engine.get_process_frames(), name_])
	RenderingServer.render_loop_enabled = false


## id/line/seconds[/answer]
func scene(q: PackedStringArray) -> void:
	main.over.paused = true
	for m: Dictionary in Career.matches():
		if q[0].begins_with(m.id):
			for k: Dictionary in Career.matches():
				if k == m:
					break
				Career.set_stars(k.id, 2)
	var had: Array = Store.fetch("seen", [])
	Store.put("seen", had.filter(func(x: String) -> bool: return x != q[0]))
	main.tell(q[0], func() -> void: pass)
	var st: Node = main.story
	await tick(6)
	var guard := 0
	while st.visible and st._at < int(q[1]) and guard < 90:
		guard += 1
		st._shown = 1000.0
		if st._wait_choice:
			var l: Dictionary = st._lines[st._at]
			st._choose(l.options[mini(int(q[3]) if q.size() > 3 else 0, l.options.size() - 1)])
		elif not st._ended:
			st._quiet = 0.0
			st._next()
		await tick(3)
	st._black = 0.0
	await roll()
	await tick(int(float(q[2]) * FPS))
	cut(q[0])
	st.visible = false
	main.stage.leave()
	await tick(3)


## match:seed:kind/length/line:angle:size:from:to and then what else: yes, held, shoe
func ball(q: PackedStringArray) -> void:
	var i := 0
	for k in Career.matches().size():
		if Career.matches()[k].id == q[0]:
			i = k
			break
		Career.set_stars(Career.matches()[k].id, 2)
	for s: String in Career.book().scenes:                # nobody talks before the ball
		if s != "s_end" and s != "s_end2":
			Career.saw(s)
	main.play_match(i, true)
	var o: OverPlay = main.over
	await tick(6)
	o.paused = false
	o.start_over(int(q[1]))
	o._intro = -1.0
	main.hud.intro = ""
	main.hud.visible = true
	var b := q[2].split("/")
	if b.size() == 3:
		o._ball = BallRule.make(o._ground, int(b[0]), int(b[1]), float(b[2]), false, int(q[1]))
	if "shoe" in q:
		o._ties = true
	var from := float(q[5])
	var to := float(q[6])
	var hit := false
	var on := false
	for f in 1500:
		await tick()
		if o.state == OverPlay.State.FLIGHT and not hit:
			var ideal: float = o._release + o._held + o._ball["flight"] * 1000.0 - BallRule.LEAD_MS
			if "held" in q and not o.thumb.down:
				o.touch(0, Clock.ms(), Vector2(300, 900))
			if Clock.ms() >= ideal:
				hit = true
				if not o.thumb.down:
					o.touch(0, ideal - 40.0, Vector2(300, 900))
				var way := deg_to_rad(float(q[3]))
				var dir := Vector2(sin(way), -cos(way)) * o.thumb.dp
				for k in 8:
					o.touch(2, ideal + k * 7.0, Vector2(300, 900) + dir * lerpf(10.0, float(q[4]), k / 7.0))
				o.touch(1, ideal + 60.0, Vector2(300, 900) + dir * float(q[4]))
		if "yes" in q and hit and o._offered > 0.2 and not o._called:
			o.call_run()
		var t := o._t(Clock.ms()) - (o._contact if o._decided else float(o._ball["flight"]))
		if o.state == OverPlay.State.WAIT:
			t = -99.0 if not hit else 99.0
		if from < -50.0:
			on = on or f < 0                      # from the moment he waits
			if not on and f > 12:
				on = true
				await roll()
		if not on and t >= from and t < 50.0:
			on = true
			await roll()
		if on and t >= to or not on and not o.results.is_empty():
			break
	if on:
		cut(q[0])
	print("BALL ", q[0], " hit ", hit, " runs ", o.results.slice(0, 1))
	RenderingServer.render_loop_enabled = false
	main.hud.visible = false
	await tick(3)
