extends "res://tools/pictures.gd"
## Run at 60 Hz with -- what=each hand=1 out=out/review
## Play six balls in practice, pick an earlier one and repeat it three times.

func run() -> void:
	Clock.fixed = true
	Clock.now = 100000.0
	Clock.step = 1.0 / 60.0
	RenderingServer.render_loop_enabled = false
	main = load("res://main.tscn").instantiate()
	root.add_child(main)
	await process_frame
	main.story.visible = false
	main.practice()
	main.title.visible = false
	var o: OverPlay = main.over
	o.paused = false
	var h: Hud = main.hud
	o.start_over(9017)
	var played := {}
	var saved := {}
	var best := -1
	var number := 0
	var attempts := {}
	for frame in 15000:
		Clock.now += 1000.0 / 60.0
		await process_frame
		if o.state == OverPlay.State.DONE:
			if o._since() < 0.85:
				continue
			if not h._summary.get("review", false):
				break
			var at := Vector2(0, h.size.y - h.review.height())
			if saved.is_empty():
				if o.results.size() != 6 or o.practice_balls.size() != 6:
					break
				best = o.best
				number = o.over_no
				saved = o.practice_balls[1].duplicate(true)
				await review_photo("over")
				tap(o, at + h.review.cell(h.size.x, 1).get_center())
				if h.review.selected != 1 or o.state != OverPlay.State.DONE:
					break
				h.review.age = 0.5
				await review_photo("selected")
				var points := o.total()
				var history := o.results.duplicate(true)
				tap(o, at + h.review.replay_button(h.size.x).get_center())
				if o.state != OverPlay.State.REPLAY or o._ball != saved.ball:
					break
				for j in 960:
					Clock.now += Clock.step * 1000.0
					await process_frame
					if j == 32:
						await review_photo("playback")
					if o.state == OverPlay.State.DONE and o._since() > 0.85:
						break
				if o.state != OverPlay.State.DONE or h.review.selected != 1 or o.total() != points or o.results != history or o.best != best:
					break
				print("REVIEW replay returned to ball 2 with score and history intact")
				tap(o, at + h.review.retry_button(h.size.x).get_center())
				if o.drill.get("kind", "") != "repeat":
					break
			else:
				if o.results.size() != 3 or h.review.can_repeat or o.best != best or o.over_no != number:
					break
				await review_photo("repeated")
				tap(o, Vector2(h.size.x * 0.75, h.size.y - 48))
				if not o.drill.is_empty() or o.needed() != 6 or o.over_no != number + 1 or not o.results.is_empty() or attempts.size() != 3:
					break
				print("REVIEW 6 balls, selected 2, matched 3 deliveries, best unchanged, new over ready")
				quit()
				return
		if saved.is_empty():
			if o.state != OverPlay.State.FLIGHT or played.has(o._release):
				continue
			var index := o.results.size()
			var when: float = o._release + o._ball.flight * 1000 - BallRule.LEAD_MS + [0, 34, -70, 0, 55, -9][index]
			if Clock.ms() >= when:
				played[o._release] = true
				var from := Vector2(180, 420)
				var angle := deg_to_rad(float(BallRule.natural_sides(o._ball, 0.0)[0]) * o.view.hand)
				o.touch(0, when - 100, from)
				o.touch(2, when, from)
				o.touch(1, when + 20, from + Vector2.UP.rotated(angle) * 80.0 * o.thumb.dp)
		elif o.state == OverPlay.State.FLIGHT and not attempts.has(o._release):
			if o._ball != saved.ball or o._ground != saved.ground:
				push_error("Delivery changed")
				break
			var when: float = o._release + o._ball.flight * 1000 - BallRule.LEAD_MS
			if Clock.ms() >= when:
				attempts[o._release] = true
				var from := Vector2(160, 440)
				o.touch(0, when - 100, from)
				o.touch(2, when, from)
				o.touch(1, when + 20, from + Vector2(70 * o.view.hand, -40) * o.thumb.dp)
	push_error("Practice retry failed at %s, results %d attempts %d" % [OverPlay.State.keys()[o.state], o.results.size(), attempts.size()])
	quit(1)


func tap(o: OverPlay, at: Vector2) -> void:
	var p := at * DisplayServer.window_get_size().x / o.hud.size.x
	o.touch(0, Clock.ms(), p)
	o.touch(1, Clock.ms() + 10.0, p)


func review_photo(label: String) -> void:
	if DisplayServer.get_name() != "headless":
		RenderingServer.render_loop_enabled = true
		await grab(label)
		RenderingServer.render_loop_enabled = false
