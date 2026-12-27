extends "res://tools/pictures.gd"
## Play the late cross-body pick-up after the tutorial. Check the blade
## against the posed skeleton through the first 150 ms of follow-through.
## Use --headless --fixed-fps 60 and -- what=each hand=1 (or hand=-1).

func run() -> void:
	Clock.fixed = true
	Clock.now = 100000.0
	Clock.step = 1.0 / 60.0
	main = load("res://main.tscn").instantiate()
	root.add_child(main)
	await process_frame
	main.story.visible = false
	main.practice()
	var o: OverPlay = main.over
	var each: RefCounted = load("res://tests/each_shot.gd").new()
	each.todo = [["pick_up", 2, 45.0]]
	var count := 0
	var worst := 0.0
	for frame in 800:
		Clock.now += 1000.0 / 60.0
		await process_frame
		if not each.step(o):
			break
		if o._shot == null:
			continue
		var s := o._t(Clock.ms()) - o._contact
		if s > 0.15:
			break
		if s < 0.0:
			continue
		var d := Solid.deepest(Solid.body(o.view.batter), o.view.bat.transform)
		worst = maxf(worst, d[0])
		count += 1
	print("pick_up hand=", o.view.hand, " seed=", o._ball.seed, " frames=", count, " deepest_m=", worst)
	quit(int(count < 8 or o._ball.seed != 46 or o.view.hand != float(a.hand) or worst > 0.015))
