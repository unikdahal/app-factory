extends SceneTree
## Run with --headless --fixed-fps 60 -s tests/opening.gd -- [left] [calm] [30]
## Exercise the real first ball and its tutorial hold without a match driver.

func _initialize() -> void:
	check.call_deferred()


func check() -> void:
	var args := OS.get_cmdline_user_args()
	Clock.fixed = true
	Clock.now = 100000.0
	Clock.step = 1.0 / (30.0 if "30" in args else 60.0)
	Store.folder = "user://opening_test_"
	var main: Node = load("res://main.tscn").instantiate()
	root.add_child(main)
	await process_frame
	main.story.visible = false
	main.title.visible = false
	main.home.close()
	main._first_ball()
	var o: OverPlay = main.over
	o.paused = false
	o.calm = "calm" in args
	o.set_hand(-1.0 if "left" in args else 1.0)
	o.start_over(9017)
	var held := 0
	var closeup := false
	var gap := 0.0
	var radius_error := 0.0
	var camera_drift := 0.0
	var high_bat := 0.0
	var waiting := 0
	var settled := Vector3.ZERO
	for i in 450:
		Clock.now += Clock.step * 1000.0
		await process_frame
		var ball := o.view.ball
		var r := o.view.bowler
		if o.state == OverPlay.State.RUN_UP:
			held += 1
			closeup = closeup or o.cam.position.z < -15.0
			gap = maxf(gap, ball.position.distance_to(r.global_transform * r.ball_socket()))
			var radius := ball.mesh.get_aabb().size.y * 0.5 * ball.scale.y
			radius_error = maxf(radius_error, absf(radius - BallRule.BALL_R))
		if o.state == OverPlay.State.FLIGHT:
			if settled == Vector3.ZERO:
				settled = o.cam.position
			camera_drift = maxf(camera_drift, o.cam.position.distance_to(settled))
			high_bat = maxf(high_bat, o.view.partner_bat.global_position.y)
			if o.waits:
				waiting += 1
				if waiting >= 24:
					break
	var passed := held > 30 and closeup != o.calm and waiting == 24 and gap < 0.001 and radius_error < 0.0001 and camera_drift < 0.01 and high_bat < 1.25
	print("opening ", args, " held=", held, " radius error=", radius_error, " gap=", gap, " insert=", closeup,
		" drift=", camera_drift, " partner bat height=", high_bat, " tutorial=", waiting, " pass=", passed)
	# Let the audio mixer retire active streams before closing the test.
	for player: AudioStreamPlayer in main.find_children("*", "AudioStreamPlayer", true, false):
		player.stop()
	main.queue_free()
	var deadline := Time.get_ticks_msec() + 150
	while Time.get_ticks_msec() < deadline:
		await process_frame
	quit(0 if passed else 1)
