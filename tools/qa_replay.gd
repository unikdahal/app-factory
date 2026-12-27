extends "res://tools/pictures.gd"
## Compare the actual sound events and timing during a live ball and its first replay.
## Run in a fresh XDG_DATA_HOME with --headless --fixed-fps 60 -s tools/qa_replay.gd -- what=each.

class Recorder extends Sounds:
	var current := ""
	func play(key: String, db := 0.0, pitch := 1.0) -> void:
		if key.begins_with("bat_") and db > -10.0:
			current = key
		super.play(key, db, pitch)


func run() -> void:
	Clock.fixed = true
	Clock.now = 100000.0
	Clock.step = 1.0 / 60.0
	main = load("res://main.tscn").instantiate()
	root.add_child(main)
	await process_frame
	main.story.visible = false
	main.practice()
	main.title.visible = false
	main.over.paused = false
	var o: OverPlay = main.over
	var rec := Recorder.new()
	root.add_child(rec)
	o.sounds = rec
	var e: RefCounted = load("res://tests/each_shot.gd").new()
	e.plan(["block", "cover_drive"], 3, [0.0, -70.0, 70.0])
	var live := ""
	var seen := {}
	var count := 0
	var bad := 0
	for frame in 15000:
		Clock.now += 1000.0 / 60.0
		await process_frame
		if not e.step(o):
			break
		if o.state == OverPlay.State.REPLAY and o._film.n == 0 and o._film.s >= 0.0 and not seen.has(o._release):
			seen[o._release] = true
			print(e.now_, " timing=", roundi(o._result.t), " live=", live, " replay=", rec.current)
			count += 1
			bad += int(live != rec.current or live == "")
		elif o.state == OverPlay.State.AFTER and rec.current != "":
			live = rec.current
			rec.current = ""
		elif o.state == OverPlay.State.WAIT:
			rec.current = ""
			live = ""
	print("replays=", count, " mismatches=", bad)
	quit(int(count != 6 or bad != 0))
