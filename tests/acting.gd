extends SceneTree
## Nobody speaks like a photo: in every line of the story hands, head or chest of the speaker move, no box holds more than 100 letters,
## a scene begins with its place, and no picture comes twice in a row.
## godot --headless --fixed-fps 30 --path . -s tests/acting.gd -- what=life

var main: Node
var bad := {}
var lines := 0


func _initialize() -> void:
	Store.folder = "user://acting_test_"
	var a := OS.get_cmdline_user_args()
	Store.data = {"balls": 0}
	Clock.fixed = true
	Clock.now = 1000.0
	Clock.step = 1.0 / 30.0
	run.call_deferred()


func run() -> void:
	main = load("res://main.tscn").instantiate()
	root.add_child(main)
	await process_frame
	# main reads what is saved. So what the test needs comes after it.
	Store.data = {"balls": 0, "chapter": 0} if not "chapter=2" in OS.get_cmdline_user_args() else {"balls": 400, "story": Career.STORY, "lesson": true, "seen": Career.book_of(0).scenes.keys(), "chapter": 1, "marks": {} if "rafi" in OS.get_cmdline_user_args() else {"took_bablu": 1}}
	var only := ""
	for q in OS.get_cmdline_user_args():
		if q.begins_with("only="):
			only = q.trim_prefix("only=")
	for id: String in Career.book().scenes:
		if only != "" and not id in only.split(","):
			continue
		for option in 2:
			Career.turn_to(1 if "chapter=2" in OS.get_cmdline_user_args() else 0)       # the last scene of a chapter turns the page
			main.tell(id, func() -> void: pass)
			if main.story._lines.size() > 1 and main.story._lines[0] is Array and not main.story._quiet > 0.0:
				bad[id + ": no picture of the place"] = true
			var framed := ""
			for k in 90:
				if not main.story.visible:
					break
				if main.story._wait_choice:
					var l: Dictionary = main.story._lines[main.story._at]
					main.story._choose(l.options[mini(option, l.options.size() - 1)])
					continue
				if main.story._box.visible:
					lines += 1
					var text: String = main.story._text.text
					if text.length() > 100:
						bad[id + ": long: " + text] = true
					var st: Stage = main.stage
					if not st.actors.has(st.talker):                      # a machine speaks
						main.story._next()
						continue
					var r: Rig = st.actors[st.talker]
					var now := "%s %s" % [st._pos.snappedf(0.02), st._look.snappedf(0.02)]
					if now == framed:
						bad[id + ": same picture: " + text.left(30)] = true
					framed = now
					var hands := 0.0
					var head := 0.0
					var chest := 0.0
					var from := []
					for i in 66:
						Clock.now += 1000.0 / 30.0
						await process_frame
						var p: Pose = st._poses.get(st.talker, null)
						if p == null:
							continue
						var one := [p.hand_r, p.hand_l, r.skeleton.get_bone_global_pose(4).basis.z, p.chest_turn]
						if from.is_empty():
							from = one
							continue
						hands = maxf(hands, maxf(one[0].distance_to(from[0]), one[1].distance_to(from[1])))
						head = maxf(head, rad_to_deg(one[2].angle_to(from[2])))
						chest = maxf(chest, rad_to_deg((one[3] - from[3]).length()))
					if hands < 0.08 and head < 4.0 and chest < 3.4:
						bad["%s: like a photo: %s (hands %.2f m, head %.1f, chest %.1f degrees)" % [id, text.left(40), hands, head, chest]] = true
				else:
					Clock.now += 1000.0 / 30.0
					await process_frame
				main.story._shown = 1000.0
				if main.story._quiet > 0.0:
					main.story.tap()
				else:
					main.story._next()
			main.story.visible = false
	for k: String in bad:
		print("STILL ", k)
	print("ACTING ", lines, " lines, ", bad.size(), " findings")
	if bad.size() > 0:
		print("::error::", bad.size(), " lines without life")
	quit(mini(bad.size(), 1))
