extends RefCounted
## Timing fit, help and saving.

var t: SceneTree


func test_fit_finds_a_slow_phone() -> void:
	var f := Fit.new()
	var d := Dice.new(4)
	for i in 60:
		f.add_error(28.0 + 25.0 * d.bell())
	t.near(f.used(), 28.0, 12.0, "finds 28 ms")
	for i in 200:
		f.add_error(90.0)
	t.near(f.used(), 40.0, 0.01, "never more than 40 ms")
	f.on = false
	t.same(f.used(), 0.0, "off is off")


func test_fit_moves_slowly() -> void:
	var f := Fit.new()
	var before := 0.0
	for i in 50:
		f.add_error(100.0)
		t.ok(absf(f.ms - before) <= 2.0001, "2 ms a ball")
		before = f.ms


func test_help_stays_inside_its_limits() -> void:
	var f := Fit.new()
	for round_ in 20:
		for i in 6:
			f.add_ball(0, i % 2 == 0)
		f.settle(20.0)
	t.near(f.help, 1.25, 0.001, "most help")
	for round_ in 40:
		for i in 6:
			f.add_ball(6, false)
		f.settle(20.0)
	t.near(f.help, 0.90, 0.001, "least help")
	f.help_mode = 1
	f.settle(20.0)
	t.same(f.help, 1.0, "normal is normal")


func test_saving_survives_a_broken_file() -> void:
	Store.folder = "user://test_"
	for i in 2:
		DirAccess.remove_absolute(ProjectSettings.globalize_path("user://test_career_%d.json" % i))
	Store.open()
	Store._turn = 0
	for i in 5:
		Store.put("best", i)
		t.ok(Store.save(), "saved")
	Store.open()
	t.same(int(Store.fetch("best", -1)), 4, "newest")
	# The newest file is cut in the middle, as if the phone had died.
	var last := "user://test_career_%d.json" % (1 - Store._turn)
	var text := FileAccess.get_file_as_string(last)
	var f := FileAccess.open(last, FileAccess.WRITE)
	f.store_string(text.substr(0, text.length() / 2))
	f.close()
	Store.open()
	t.same(int(Store.fetch("best", -1)), 3, "the one before")
	Store.folder = "user://"


## Three broken copies, or a save of a newer game: nothing is written over them, and the game says so.
func test_nothing_is_written_over_what_cannot_be_read() -> void:
	Store.folder = "user://test_"
	Store.place = 0
	for name_: String in ["career_0", "career_1", "career_day0"]:
		var f := FileAccess.open("user://test_%s.json" % name_, FileAccess.WRITE)
		f.store_string("broken")
		f.close()
	Store._load()
	t.same(Store.lost, "broken", "it knows")
	t.ok(not Store.save(), "and keeps its hands off")
	Store.begin_again()
	t.same(Store.lost, "", "begins new")
	t.ok(Store.save(), "and saves again")
	var body := JSON.stringify({"version": Store.VERSION + 1, "number": 9, "data": {"best": 7}})
	Store._write("user://test_career_0.json", body)
	Store._load()
	t.same(Store.lost, "newer", "a newer save")
	t.ok(not Store.save(), "is left alone")
	for i in 2:
		DirAccess.remove_absolute(ProjectSettings.globalize_path("user://test_career_%d.json" % i))
	Store._load()
	Store.folder = "user://"


## The folders with tools stay at home. A script of the game that asks for something from there works here and not on a phone.
func test_the_game_needs_no_tools() -> void:
	var home: Array[String] = []
	for c in ProjectSettings.get_global_class_list():
		for folder in ["res://tools/", "res://tests/", "res://look/make/"]:
			if String(c.path).begins_with(folder):
				home.append(c.class)
	t.ok(home.size() > 0, "knows some tools")
	for folder in ["", "look", "life", "match", "rules", "sound"]:
		if folder != "" and not DirAccess.dir_exists_absolute("res://" + folder):
			continue
		for file in DirAccess.get_files_at("res://" + folder):
			if file.ends_with(".gd"):
				var text := FileAccess.get_file_as_string(("res://" + folder).path_join(file))
				text = RegEx.create_from_string("\"[^\"\\n]*\"|#[^\\n]*").sub(text, "", true)      # not what is only said
				for c in home:
					t.ok(RegEx.create_from_string("\\b%s\\b" % c).search(text) == null, "%s needs %s" % [file, c])


func test_every_text_exists() -> void:
	var all: Dictionary = JSON.parse_string(FileAccess.get_file_as_string("res://content/en.json"))
	var finder := RegEx.create_from_string("Words\\.say\\(\"([a-z_0-9]+)\"\\)")
	for folder in ["match", "life", ""]:
		for file in DirAccess.get_files_at("res://" + folder):
			if file.ends_with(".gd"):
				for m in finder.search_all(FileAccess.get_file_as_string("res://" + folder + "/" + file)):
					t.ok(all.has(m.get_string(1)), "%s has no text %s" % [file, m.get_string(1)])
	for key: String in all:
		# No sentence has more than 14 words. Only texts that stand in a box of several lines may have two or three sentences.
		var text := String(all[key]).replace("...", " ").replace("!", ".").replace("?", ".").replace(":", ".")
		for one in text.split(".", false):
			t.ok(one.strip_edges().split(" ", false).size() <= 14, "%s: a sentence is too long" % key)
		var wide := key.ends_with("_what") or key.ends_with("_line") or key.begins_with("advice_") or key.begins_with("star_rule")
		t.ok(text.split(" ", false).size() <= (32 if wide else 14), "%s is too long" % key)


func test_coaching_stops_when_batting_ends() -> void:
	var h := Hud.new()
	var g := OverPlay.new()
	h.game = g
	h.hint("Flick")
	g.state = OverPlay.State.FLIGHT
	t.ok(h._hint_on(), "help before the shot")
	g._swing = true
	t.ok(not h._hint_on(), "no second instruction after a flick")
	g._swing = false
	for state: int in [OverPlay.State.AFTER, OverPlay.State.CUT, OverPlay.State.REPLAY, OverPlay.State.DONE]:
		g.state = state as OverPlay.State
		t.ok(not h._hint_on(), "even a left ball ends the lesson for this delivery")
	g.state = OverPlay.State.WAIT
	t.ok(h._hint_on(), "help can return for the next ball")
	h.free()
	g.free()


func test_practice_buttons_share_one_selection() -> void:
	var names := ["Any", "Straight", "In", "Away", "Slow"]
	var selected := []
	var group := Ui.choice(names, 0, func(i: int) -> void: selected.append(i))
	var buttons := []
	for row in group.get_children():
		buttons.append_array(row.get_children())
	t.same(buttons.size(), names.size())
	for i in [4, 1, 2, 3, 0]:
		buttons[i].pressed.emit()
		t.same(selected.back(), i)
		for k in names.size():
			t.same(buttons[k].text, ("✓ " if k == i else "") + names[k])
	group.free()


func test_practice_review_targets_and_misses() -> void:
	var review := preload("res://match/over_review.gd").new()
	var hit := {"contact": BallRule.Contact.GOOD, "far": 12.0}
	var miss := {"contact": BallRule.Contact.MISSED, "far": 99.0}
	review.begin([hit, hit, miss, hit, hit, hit], true)
	t.same(review.longest, 12.0, "a missed ball has no shot line")
	t.same(review.selected, 5)
	for width: float in [320.0, 360.0, 432.0, 540.0]:
		for i in 6:
			var box := review.cell(width, i)
			t.ok(box.size.x >= 44.0 and box.size.y >= 44.0, "finger-sized target")
			t.ok(review.choose(box.get_center(), width), "every delivery is selectable")
			t.same(review.selected, i)
		t.ok(not review.choose(review.retry_button(width).get_center(), width), "retry has its own target")
		t.ok(review.retry_button(width).end.y < review.height() - 80, "clear of home and next over")
	review.begin([hit, miss, hit], false)
	t.same(review.selected, 2)
	t.ok(not review.can_repeat, "no nested retries")


func test_match_cannot_repeat_practice_balls() -> void:
	var g := OverPlay.new()
	g.state = OverPlay.State.DONE
	g.practice_balls.append({"ball": {}, "ground": {}})
	g.results.append({})
	g.plan = {"balls": 6}
	t.ok(not g.repeat_delivery(0), "career balls count once")
	g.plan = {}
	g.opening = true
	t.ok(not g.repeat_delivery(0), "opening has its own retry")
	g.opening = false
	g.drill = {"kind": "power"}
	t.ok(not g.repeat_delivery(0), "points cannot be farmed by selecting a delivery")
	g.drill = {}
	t.ok(not g.repeat_delivery(-1) and not g.repeat_delivery(1), "invalid delivery indices")
	g.state = OverPlay.State.FLIGHT
	t.ok(not g.repeat_delivery(0), "an over in play cannot restart")
	g.free()


func test_selecting_replay_cannot_start_a_retry() -> void:
	var review := preload("res://match/over_review.gd").new()
	for width: float in [320, 360, 432, 520]:
		review.can_repeat = false
		t.same(review.retry_button(width), Rect2(), "no retry target on three tries")
		review.can_repeat = true
		var play := review.replay_button(width)
		t.ok(play.size.x >= 100 and play.size.y >= 44, "replay can be tapped")
		t.ok(not play.intersects(review.retry_button(width)), "separate replay and practice")
		t.ok(play.end.y < review.height() - 80, "navigation is separate")


func test_fours_keep_bouncing_past_the_line() -> void:
	var g := OverPlay.new()
	g._ground = BallRule.GROUNDS.street
	g._result = {"step": 1.0 / 60.0, "six": false, "out": BallRule.Out.NO}
	g._path = PackedVector3Array([Vector3(31.5, 0.21, 0), Vector3(31.8, 0.18, 0)])
	var last := g._path[-1]
	for i in 50:
		var p := g._past_rope((i + 1) / 60.0)
		t.ok(p.y >= BallRule.BALL_R - 0.0001, "above ground")
		t.ok(p.x >= last.x, "forward after crossing")
		if i == 2:
			t.ok(p.y < last.y, "falls while moving")
		last = p
	t.ok(absf(last.y - BallRule.BALL_R) < 0.001, "rolling on the ground")
	g.free()


## The bakery dot ball (s7, seed 2, 22 dp push) left a black frame
## under the score as CUT became WAIT. Check the actual layer every tick.
func test_the_pitch_stays_visible_between_balls() -> void:
	var g := OverPlay.new()
	g.hud = Hud.new()
	g.hud._shade = ColorRect.new()
	g.hud.add_child(g.hud._shade)
	g.add_child(g.hud)
	for result: Dictionary in [{"runs": 0}, {"runs": 1}, {"out": BallRule.Out.BOWLED}, {"runs": 6}]:
		g._result = result
		g._wants_replay = result.get("runs", 0) == 6
		for dt: float in [1.0 / 60.0, 1.0 / 30.0, 0.10, 0.35]:
			g._cut = 0.0
			g.hud.shade = 0.0
			g.state = OverPlay.State.CUT
			var darkest := 0.0
			for i in ceili(g._dark()[0] / dt) + 1:
				g._dim(dt)
				darkest = maxf(darkest, g.hud._shade.color.a)
			t.ok(darkest <= 0.30, "pitch hidden at the cut (%s, %.3f s, alpha %.2f)" % [result, dt, darkest])
			g.state = OverPlay.State.REPLAY if g._wants_replay else OverPlay.State.WAIT
			for i in ceili(0.40 / dt):
				g._dim(dt)
			t.ok(not g.hud._shade.visible, "clear again for the next ball")
	g.free()
