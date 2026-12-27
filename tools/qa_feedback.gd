extends "res://tools/pictures.gd"
## Visual fixture for the edge of the timing message, coaching after a swing,
## and practice choices. The over is frozen to isolate the HUD from gameplay.

func run() -> void:
	RenderingServer.render_loop_enabled = false
	main = load("res://main.tscn").instantiate()
	root.add_child(main)
	await process_frame
	main.story.visible = false
	main.practice()
	main.title.visible = false
	var o: OverPlay = main.over
	var hud: Hud = main.hud
	await _wait(12)
	o.set_process(false)
	o.balls_ever = 2
	o._go(OverPlay.State.AFTER)
	o._swing = true
	main._show_hint()
	hud._hint_a = 1.0
	hud._hint_t = 0.2
	hud._word = {"text": Words.say("wrong_side_timed"), "at": Vector2(hud.size.x * 0.45, hud.size.y * 0.65), "t": -0.01, "age": 0.40, "burst": 0.0, "bar": true, "colour": Looks.CHALK}
	await _wait(4)
	RenderingServer.render_loop_enabled = true
	await grab("hit")
	RenderingServer.render_loop_enabled = false
	main.sheet.open()
	await _wait(40)
	RenderingServer.render_loop_enabled = true
	await grab("sheet")
	quit()
