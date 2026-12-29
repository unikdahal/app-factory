extends SceneTree
## Plays the whole game without a picture: every scene, every talk, every match, from the first ball to the last page.
## godot --headless --fixed-fps 30 --path . -s tests/story.gd -- what=life option=0
## rough: in between the phone closes the game without a word, and the back key is pressed at the worst moments. Nothing may be lost.

var main: Node
var ear := Ear.new()
var option := 0
var log_ := []
var rough := false
var chapter := 1
var rafi := false                        # Rafi got on the bus, not Bablu


class Ear extends Logger:
	var heard: Array = []
	func _log_error(function: String, file: String, line: int, code: String, why: String, _edit: bool, _kind: int, _trace: Array[ScriptBacktrace]) -> void:
		if not "resources still in use" in why + code:
			heard.append("%s (%s:%d in %s)" % [why if why != "" else code, file, line, function])


func _initialize() -> void:
	OS.add_logger(ear)
	for s in OS.get_cmdline_user_args():
		if s.begins_with("option="):
			option = int(s.split("=")[1])
		rough = rough or s == "rough"
		if s.begins_with("chapter="):
			chapter = int(s.split("=")[1])
		rafi = rafi or s == "rafi"
	Store.folder = "user://story_test_"
	for i in 2:
		DirAccess.remove_absolute(Store.folder + "career_%d.json" % i)
	Store.data = {"balls": 0}
	if chapter > 1:
		# The street is behind him, with one star for each part.
		var stars := {}
		for m: Dictionary in Career.book_of(0).matches:
			stars[m.id] = 1
		Store.data = {"balls": 400, "story": Career.STORY, "stars": stars, "seen": Career.book_of(0).scenes.keys(), "chapter": 1, "lesson": true, "marks": {} if rafi else {"took_bablu": 1}, "skills": {"timing": 4, "power": 4, "placing": 4}, "shots": Shots.ALL.duplicate()}
	Store.save()
	Clock.fixed = true
	Clock.now = 1000.0
	Clock.step = 1.0 / 30.0
	run.call_deferred()


func run() -> void:
	main = load("res://main.tscn").instantiate()
	root.add_child(main)
	await process_frame
	var o: OverPlay = main.over
	var state := ""
	var still := 0
	var played := {}
	var called := {}
	var tries := {}
	var balls := 0
	var steps := 0
	var stats := {}
	o.ball_done.connect(func(r: Dictionary) -> void:
		if not r.is_empty():
			for k: String in ["runs %d" % r.runs, "out %d" % r.out, "shot " + r.get("shot", "none"), "called" if r.get("called", false) else "not called"]:
				stats[k] = int(stats.get(k, 0)) + 1)
	var dice := Dice.new(7)
	var closed := 0
	var backs := 0
	var lost := 0
	var pages := ["map", "book", "train", "goals"]
	while steps < 900000:
		steps += 1
		Clock.now += 1000.0 / 30.0
		await process_frame
		if rough and steps % 997 == 0 and not main.title.visible:
			if dice.unit() < 0.45:
				# The phone needs the memory. The game gets one last word and is gone.
				main._notification(Node.NOTIFICATION_APPLICATION_PAUSED)
				var had := [Career.coins(), Career.all_stars(), Career.waiting_match().get("results", []).size(), o.results.size() if not o.plan.is_empty() and not main.done.visible and not main.home.visible and not o.finished() else -1]
				main.queue_free()
				await process_frame
				await process_frame
				Store.open()
				if Career.coins() != had[0] or Career.all_stars() != had[1] or (had[3] >= 0 and Career.waiting_match().get("results", []).size() != had[3]):
					print("LOST ", had, " now ", Career.coins(), " ", Career.all_stars(), " ", Career.waiting_match().get("results", []).size())
					lost += 1
				main = load("res://main.tscn").instantiate()
				root.add_child(main)
				await process_frame
				o = main.over
				closed += 1
			else:
				main._back_key()
				backs += 1
				if main.ask.visible:
					if dice.unit() < 0.5 or main.story.visible or o.opening:
						main._back_key()
					else:
						main.ask._go.pressed.emit()
				elif main.title.visible:
					main.title.tap()
					main.title._t = 1.0
					main.title.tap()
		var now: String = ("story " + main.story._scene) if main.story.visible else "home" if main.home.visible else "done" if main.done.visible else "pitch %s %d" % [o.plan.get("id", "-"), o.results.size()]
		still = still + 1 if now == state else 0
		if now != state:
			state = now
			if not now.begins_with("pitch") or o.results.is_empty():
				log_.append(now)
		if still > 30 * 60:
			print("STUCK in ", now, " state ", o.state, " paused ", o.paused)
			break
		if main.story.visible:
			if steps % 5 == 0:
				if main.story._wait_choice:
					var l: Dictionary = main.story._lines[main.story._at]
					main.story._choose(l.options[mini(option, l.options.size() - 1)])
				else:
					main.story._shown = 1000.0
					main.story.tap()
		elif main.home.visible:
			if steps % 20 == 0:
				if chapter == 1 and Career.chapter() > 0:
					Career.turn_to(0)                       # the next chapter has opened. This test stays in the street until everything there is heard
				if not pages.is_empty():
					main.home.show_page(pages.pop_back())
				elif not Career.talks(true).is_empty():
					main.home.talk.emit(Career.talks(true)[0].id)
				elif Career.stars(Career.matches()[-1].id) > 0:
					break
				else:
					var i := Career.next()
					tries[i] = int(tries.get(i, 0)) + 1
					main.home.play_match.emit(i)
		elif main.done.visible:
			if steps % 60 == 0:
				if main.done.helps:
					stats["a friend helped"] = 1
					main.done.friend.emit()
				else:
					main.done.go_on.emit()
				main.done.visible = false
		elif o.state == OverPlay.State.FLIGHT and not played.has(o._release) and not o.driver.is_valid():
			# The first try of each match is given away, the second one is played as well as one can.
			var lose: bool = int(tries.get(main._match, 9)) <= (3 if main._match == 3 else 1) and main._match >= 0 and not o.plan.get("bablu", false)
			var at: float = o._release + o._ball["flight"] * 1000.0 - BallRule.LEAD_MS
			if Clock.ms() >= at - 40.0:
				played[o._release] = true
				balls += 1
				if not lose:
					var side := deg_to_rad(float(BallRule.natural_sides(o._ball, o._move_to)[0]))
					var dir := Vector2(sin(side), -cos(side)) * o.thumb.dp
					var p := Vector2(300, 900)
					# From the third try on every ball is hit right. Before that a bit of everything happens.
					var sure: bool = int(tries.get(main._match, 9)) > 4 and main._match >= 0
					var far: float = (70.0 if o.plan.get("rule", "") == "roof" else 100.0) if sure else [60.0, 100.0, 150.0, 80.0, 45.0][balls % 5]
					at += 0.0 if sure else [0.0, 12.0, -14.0, 30.0, -6.0, 5.0, -26.0][balls % 7]
					o.touch(0, at - 300.0, p)
					for k in 8:
						o.touch(2, at + k * 9.0, p + dir * lerpf(10.0, far, k / 7.0))
					o.touch(1, at + 80.0, p + dir * far)
		elif o.state == OverPlay.State.RUN_UP and balls % 3 == 1 and not called.has(o.results.size() * 1000 + balls):
			called[o.results.size() * 1000 + balls] = true
			o.touch(0, Clock.ms(), Vector2(300, 900))
			o.touch(2, Clock.ms() + 5.0, Vector2(300 + 40 * o.thumb.dp, 900))
			o.touch(1, Clock.ms() + 9.0, Vector2(300 + 40 * o.thumb.dp, 900))
		elif o.state == OverPlay.State.AFTER and o._offered > 0.4:
			o.call_run()
	var bad := 0
	if not rough and not stats.has("a friend helped"):
		print("NOBODY HELPED after three defeats")
		bad += 1
	for s: String in Career.book().scenes:
		if chapter > 1 and (s in ["t2_1b", "t2_5b"] if not rafi else s in ["t2_1", "t2_5"]):
			continue                                  # the other one got on the bus
		if not Career.seen(s) and s not in ["intro_won", "intro_lost"] and not (rough and s.ends_with("_lost")):
			print("NEVER SEEN ", s)
			bad += 1
	print("MATCHES ", " ".join(Career.matches().map(func(m: Dictionary) -> String: return str(Career.stars(m.id)))), "  tries ", tries)
	print("BALLS ", balls, "  minutes of play ", int(Clock.now / 60000.0), "  coins ", Career.coins(), "  shots ", Career.shots().size(), "  pages ", Career.pages().size())
	print("WHAT ", stats)
	print("HEARTS ", Career.book().who.map(func(w: Dictionary) -> String: return "%s %d" % [w.who, Career.hearts(w.who)]))
	if rough:
		print("ROUGH closed ", closed, " times, back key ", backs, " times")
	if lost > 0:
		bad += 1
	if not ear.heard.is_empty():
		print("ERRORS ", ear.heard.size(), ": ", "\n  ".join(ear.heard.slice(0, 6)))
		bad += 1
	print("STORY ", "whole" if bad == 0 else "BROKEN")
	if bad > 0:
		print("\n".join(log_.slice(-14)))
	quit(1 if bad > 0 else 0)
