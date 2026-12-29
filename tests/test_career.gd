extends RefCounted
## Coins, stars, skills and the story: what the player has must always add up.

var t: SceneTree


func _fresh() -> void:
	Store.folder = "user://test_career_"
	Store.data = {}


const HOURS := ["day", "morning", "gold", "dusk", "night", "rain"]
const MUSIC := ["warm", "soft", "tense", "sad", "hope", "final", ""]
const THINGS := ["bat", "photo", "ticket", "letters", "letter12", "window", "shirt", "dream", "trunk", "trunk_open", "timer", "timer2", "bottle14"]


## The second chapter is open, and one stands in it.
func _school() -> void:
	_fresh()
	Store.data = {"seen": ["end"], "chapter": 1, "marks": {"took_bablu": 1}}
	for m: Dictionary in Career.book_of(0).matches:
		Career.set_stars(m.id, 1)


## Every mark a choice can leave.
func _marks() -> Dictionary:
	var out := {}
	for s: String in Career.book().scenes:
		for l: Variant in Career.book().scenes[s].lines:
			if l is Dictionary and l.has("options"):
				for o: Dictionary in l.options:
					for k: String in o.does:
						out[k] = true
	return out


func _check_lines(s: String, lines: Array, marks: Dictionary) -> void:
	var known: Dictionary = Career.book().people
	for l: Variant in lines:
		var c := ""
		if l is Array:
			t.ok(known.has(l[0]) and (Cast.PEOPLE.has(l[0]) or l[0] == "machine"), "%s speaks in %s" % [l[0], s])
			t.ok(int(l[1]) >= 0 and int(l[1]) <= 5, "a face in " + s)
			t.ok(String(l[2]).length() <= 118, "a line that fits: " + String(l[2]))
			c = l[3].get("if", "") if l.size() > 3 else ""
		else:
			c = l.get("if", "")
			if l.has("show"):
				t.ok(THINGS.has(l.show) or PaperArt.SIZE.has(l.show) or l.show in Insert.PICTURES, "a thing to show: " + String(l.show))
				t.ok(String(l.text).length() <= 150, "a note that fits: " + String(l.text))
			elif l.has("note"):
				t.ok(String(l.note).length() <= 150, "a note that fits: " + String(l.note))
			elif l.has("ask"):
				t.ok(l.options.size() in [2, 3], "two or three ways in " + s)
				for o: Dictionary in l.options:
					t.ok(not o.does.is_empty(), "a choice that counts: " + String(o.say))
					t.ok(String(o.say).length() <= 60, "a short choice: " + String(o.say))
					_check_lines(s, o.then, marks)
			else:
				t.ok(false, "an unknown line in " + s)
		if c != "":
			t.ok(marks.has(c.trim_prefix("!")) or c.ends_with("took_bablu"), "%s asks for %s and nobody ever decides it" % [s, c])


func test_every_match_can_be_told_and_played() -> void:
	_fresh()
	var known: Dictionary = Career.book().people
	var marks := _marks()
	var scenes: Dictionary = Career.book().scenes
	for m: Dictionary in Career.matches():
		for s: String in [m.id, m.id + "_won", m.id + "_lost"]:
			t.ok(scenes.has(s), "a scene " + s)
		t.ok(known.has(m.vs), "a name for " + m.vs)
		var h: Dictionary = m.then
		t.ok(known.has(h.who) and h.who != m.vs and h.who != "bablu" and int(h.to) <= int(m.balls) and int(h.to) - int(h.from) <= 5, "a second bowler with one over in " + m.id)
		t.ok(m.beats.any(func(b: Dictionary) -> bool: return b.when == "ball%d" % int(h.from) and b.who == "bablu"), "Bablu says who bowls now in " + m.id)
		t.ok(HOURS.has(m.hour) and m.tease != "", "an hour and an open question for " + m.id)
		t.ok(int(m.need) > 0 and int(m.balls) >= 6 and int(m.need) <= int(m.balls) * 3, "a fair target in " + m.id)
		t.ok(m.goal[0] in ["clean", "fours", "sixes", "perfect", "runs"], "a known goal in " + m.id)
		for b: Dictionary in m.beats:
			t.ok(known.has(b.who) and String(b.text).length() <= 70, "a call that fits on two lines in %s: %s" % [m.id, b.text])
			t.ok(b.get("if", "") == "" or marks.has(String(b["if"]).trim_prefix("!")), "a mark that exists in " + m.id)
	for s: String in scenes:
		t.ok(HOURS.has(scenes[s].hour) and Stage.PLACES.has(scenes[s].place) and MUSIC.has(scenes[s].get("music", "")), "place, hour and music of " + s)
		_check_lines(s, scenes[s].lines, marks)


## Every talk can be opened, every break in a match has its scene, and closeness never goes below nothing.
func test_talks_and_people() -> void:
	_fresh()
	t.same(Career.talks().size(), 0, "nobody talks before the first win")
	t.same(Career.hearts("rafi"), 0)
	Career.leave_marks({"rafi": -1})
	t.same(Career.hearts("rafi"), 0, "never less than nothing")
	for m: Dictionary in Career.matches():
		Career.set_stars(m.id, 1)
		if m.has("mid"):
			t.ok(Career.book().scenes.has(m.mid.scene) and int(m.mid.ball) < int(m.balls), "a break in " + m.id)
	t.same(Career.talks(true).size(), Career.book().talks.size(), "all talks are open at the end")
	for k: Dictionary in Career.book().talks:
		t.ok(Career.book().scenes.has(k.id) and Career.book().people.has(k.who), "a scene for " + k.id)
		Career.saw(k.id)
	t.same(Career.talks(true).size(), 0)
	t.ok(Career.hearts("rafi") >= 0 and Career.hearts("sister") == 3, "a talk brings people closer")
	for w: Dictionary in Career.book().who:
		t.same(Career.known_of(w.who).size(), w.lines.size(), "everything is known at the end")


## The notebook has a page for each part, and knows both ways where the player decided.
func test_the_notebook_is_whole() -> void:
	_fresh()
	t.same(Career.pages().size(), 0, "nothing is written before anything happened")
	Career.saw("intro_won")
	Career.saw("end")
	Career.turn_to(0)
	for m: Dictionary in Career.matches():
		Career.set_stars(m.id, 1)
	t.same(Career.pages().size(), Career.book().book.size(), "every page can be reached")
	var marks := _marks()
	for b: Dictionary in Career.book().book:
		if b.has("alt"):
			t.ok(marks.has(String(b.alt).trim_prefix("!")) and b.has("other"), "both sides of the page " + b.title)


## Chapter 2: every scene stands somewhere, every match has a ground, people to play it and numbers that make sense.
func test_the_school_is_whole() -> void:
	_school()
	t.same(Career.chapter(), 1)
	t.same(Career.step(), 1)
	var b := Career.book()
	var marks := _marks()
	Career.turn_to(0)
	marks.merge(_marks())                      # what was decided in summer still counts
	Career.turn_to(1)
	for m: Dictionary in Career.matches():
		for s: String in [m.id, m.id + "_won", m.id + "_lost"] + ([m.mid.scene] if m.has("mid") else []):
			t.ok(b.scenes.has(s), "a scene " + s)
		t.ok(BallRule.GROUNDS.has(m.world) and b.people.has(m.vs) and HOURS.has(m.hour) and m.tease != "" and m.line != "", "ground, bowler and question of " + m.id)
		t.ok(m.goal[0] in ["clean", "fours", "sixes", "perfect", "ones", "short", "short4"] and Words.goal(m.goal[0], int(m.goal[1])) != "", "a known goal in " + m.id)
		t.ok(m.runs == "seat15" or Cast.PEOPLE.has(m.runs), "a partner in " + m.id)
		t.ok(int(m.need) > 0 and int(m.need) <= int(m.balls) * 2, "a fair target in " + m.id)
		if not m.then.is_empty():
			t.ok(b.people.has(m.then.who) and m.then.who != m.vs and m.then.who != m.runs and int(m.then.to) <= int(m.balls), "a second bowler in " + m.id)
		for x: Dictionary in m.beats:
			t.ok(b.people.has(x.who) and String(x.text).length() <= 76, "a call that fits in %s: %s" % [m.id, x.text])
	for s: String in b.scenes:
		t.ok(HOURS.has(b.scenes[s].hour) and Stage.PLACES.has(b.scenes[s].place) and MUSIC.has(b.scenes[s].get("music", "")), "place, hour and music of " + s)
		_check_lines(s, b.scenes[s].lines, marks)
	t.same(Career.sheet(), [], "nobody has a number before the first sheet")
	for m: Dictionary in Career.matches():
		Career.set_stars(m.id, 1)
	t.same(Career.sheet()[1], "ink", "in the end the name stands there in ink")
	Career.saw("s_end")
	t.same(Career.pages().size(), b.book.size() + Career.book_of(0).book.size() - 1, "every page can be reached, and the summer is still there")
	for x: Dictionary in b.book:
		if x.has("alt"):
			t.ok((marks.has(String(x.alt).trim_prefix("!")) or x.alt == "took_bablu") and x.has("other"), "both sides of the page " + x.title)
	# One of the two got on the bus, so two talks are never there.
	t.same(Career.talks().size(), b.talks.size() - 2, "all talks of one way are open")
	for who: String in Career.met():
		t.same(Career.known_of(who).size(), Career.facts_of(who), "everything is known at the end: " + who)


func test_one_can_go_back_to_the_street() -> void:
	_school()
	Store.put("live", {"i": 3, "chapter": 1, "results": []})
	for i in 3:
		Career.set_stars(Career.matches()[i].id, 1)
	t.ok(not Career.waiting_match().is_empty(), "a match at the school waits")
	Career.turn_to(0)
	t.same(Career.chapter(), 0)
	t.same(Career.matches()[0].id, "e1")
	t.ok(Career.waiting_match().is_empty(), "but not on the street")
	t.same(Career.all_stars(), 15, "all stars count")
	_fresh()
	Career.turn_to(1)
	t.same(Career.chapter(), 0, "the bus does not leave before the street is told")


## An old game starts the new story and loses nothing it has earned.
func test_a_new_story_keeps_the_coins() -> void:
	_fresh()
	Store.data = {"coins": 777, "stars": {"m1": 3}, "seen": ["intro"], "skills": {"power": 4}, "bat": "tape"}
	Career.renew()
	t.same(Career.coins(), 777)
	t.same(Career.skill("power"), 4)
	t.same(Career.next(), 0)
	t.ok(not Career.seen("intro"), "the new story begins at the start")
	Career.set_stars(Career.matches()[0].id, 2)
	Career.renew()
	t.same(Career.next(), 1, "and it only starts over once")


func test_choices_are_remembered() -> void:
	_fresh()
	t.ok(Career.holds("") and Career.holds("!told") and not Career.holds("told"), "nothing decided yet")
	Career.leave_marks({"told": 1, "rafi": 1})
	Career.leave_marks({"rafi": 1})
	t.ok(Career.holds("told") and not Career.holds("!told"), "decided")
	t.same(Career.mark("rafi"), 2)


func test_the_shot_book() -> void:
	_fresh()
	var words: Dictionary = JSON.parse_string(FileAccess.get_file_as_string("res://content/en.json"))
	for s: String in Shots.ALL:
		t.ok(words.has("shot_" + s) and words.has("shot_%s_how" % s), "words for " + s)
		t.ok(Shots.worth(s) > 0, "a price for " + s)
	t.ok(Career.learn_shot("pull") and not Career.learn_shot("pull"), "each shot is new once")


## One more run: either it is safe or somebody is out, and the runs always add up.
func test_one_more_run() -> void:
	var g: Dictionary = BallRule.GROUNDS.street.duplicate()
	var d := Dice.new(3)
	var tried := 0
	var fine := 0
	for i in 3000:
		var b := BallRule.bowl(g, 2, [0, 1, 2], Dice.mix(77, i))
		var r := BallRule.play(b, Hands.touch(Hands.KINDS["First over ever, in the street"], b, d), {"timing": 0.0, "power": 0.0, "placing": 0.0}, g, BallRule.FIELD_STREET)
		var c := BallRule.chance_of_one_more(r, g)
		if c < 0.15:
			continue
		var before: int = r.runs
		BallRule.one_more(b, r, g)
		tried += 1
		if r.out == BallRule.Out.NO:
			fine += 1
			t.same(r.runs, before + 1, "one more")
		else:
			t.ok(r.out == BallRule.Out.RUN_OUT and r.runs == before, "run out keeps the runs before")
	t.ok(tried > 200 and fine > tried / 4 and fine < tried * 9 / 10, "worth a thought: %d of %d" % [fine, tried])


func test_stars_and_coins() -> void:
	_fresh()
	var m: Dictionary = Career.matches()[0]
	var ball := func(runs: int, out := 0) -> Dictionary: return {"runs": runs, "out": out, "contact": 1, "four": runs == 4, "six": runs == 6}
	var d := Career.judge(m, [ball.call(4), ball.call(4)])
	t.same(d.stars, 3, "won, never out, one four")
	t.same(d.coins, int(m.coins) + 8 + 75, "coins of a first win")
	Career.set_stars(m.id, d.stars)
	d = Career.judge(m, [ball.call(4), ball.call(4)])
	t.same(d.new_stars, 0, "stars are paid once")
	d = Career.judge(m, [ball.call(4), ball.call(0, 1), ball.call(1)])
	t.same(d.stars, 0, "a lost match has no star")
	t.same(Career.next(), 1, "the next match is open")
	t.ok(not Career.open_to(2), "the one after is not")


func test_buying_never_goes_below_zero() -> void:
	_fresh()
	t.ok(not Career.train("timing"), "no coins, no training")
	Career.earn(100)
	t.ok(Career.train("timing"), "the first step costs 40")
	t.same(Career.coins(), 60)
	t.ok(not Career.take_bat(Career.book().bats[2]), "too expensive")
	t.same(Career.bat().id, "tape")
	Career.earn(1000)
	t.ok(Career.take_bat(Career.book().bats[1]), "enough coins")
	t.same(Career.coins(), 1060 - 350)
	t.ok(Career.take_bat(Career.book().bats[0]) and Career.take_bat(Career.book().bats[1]), "changing is free")
	t.same(Career.coins(), 710)


func test_goals_pay_once() -> void:
	_fresh()
	var g: Dictionary = Career.goals()
	Career.count(g.list[0].what, 500)
	t.ok(Career.collect(0) > 0, "a full goal pays")
	t.same(Career.collect(0), 0, "only once")
	t.same(g.list.size(), 3)
	t.same(Career.open_chest(), 0, "the chest waits for all three")
	for x: Dictionary in g.list:
		Career.count(x.what, 500)
	t.same(Career.open_chest(), Career.CHEST, "all three open it")
	t.same(Career.open_chest(), 0, "once")
	t.same(g.week.list.size(), 3, "a week has its own goals")
	# The clock set forward, without half a day of real time: nothing new. A new day later: new goals, the same week keeps its numbers.
	Career.goals().day = "2000-01-01"
	t.same(Career.goals().chest, true, "no goals from a turned clock")
	var a := Career.goals("2099-05-05")
	t.ok(not a.chest and a.list.size() == 3, "a new day")
	a.week.list[0].have = 2
	t.same(int(Career.goals("2099-05-06").week.list[0].have), 2, "Wednesday is the same week as Tuesday")
	t.same(int(Career.goals("2099-05-11").week.list[0].have), 0, "Monday begins a new one")
	for day in 40:
		var seen_ := {}
		for x: Dictionary in Career.goals("2101-%02d-%02d" % [1 + day / 28, 1 + day % 28]).list:
			t.ok(not seen_.has(x.what) and int(x.need) > 0, "three different goals")
			seen_[x.what] = true


func test_small_things_and_stars() -> void:
	_fresh()
	var t0: Dictionary = Career.book().shop[0]
	t.ok(not Career.take(t0), "no coins, no grip")
	Career.earn(1000, "test")
	t.ok(Career.take(t0) and Career.wears("grip").id == t0.id, "bought and put on")
	t.ok(Career.take(t0) and Career.wears("grip").is_empty(), "taken off")
	t.same(Career.earned().size(), 1)
	for b: Dictionary in Career.book().bats:
		if b.has("stars"):
			t.ok(not Career.owns(b.id) and int(b.stars) <= Career.matches().size() * 3, "stars open it, not coins")
	var before := Career.hearts("sister")
	for x: Dictionary in Career.book().shop:
		if x.get("who", "") == "asha" and before == Career.hearts("sister"):
			Career.take(x)
	t.ok(Career.hearts("sister") > before, "a present brings her closer")
	t.same(Career.book().shelf.size(), Career.matches().size(), "every part leaves something")
	for m: Dictionary in Career.matches():
		t.ok(Words.say(Career.clean_rule(m)) != "", "a second star for " + m.id)


func test_the_numbers_of_a_career_only_grow() -> void:
	_fresh()
	var ball := func(runs: int, out := 0) -> Dictionary: return {"runs": runs, "out": out, "contact": 1, "four": runs == 4, "six": runs == 6}
	Career.add_match(Career.judge(Career.matches()[0], [ball.call(4), ball.call(6)]))
	Career.add_match(Career.judge(Career.matches()[1], [ball.call(1), ball.call(0, 1)]))
	t.same(Career.number("matches"), 2)
	t.same(Career.number("wins"), 1)
	t.same(Career.number("runs"), 11)
	t.same(Career.number("best"), 10, "the best match")
	t.same(Career.number("rate"), 275, "11 runs from 4 balls")
	t.same(Career.number("sixes"), 1)


func test_milestones_pay_once() -> void:
	_fresh()
	var ball := func(runs: int) -> Dictionary: return {"runs": runs, "out": 0, "contact": 1, "four": runs == 4, "six": runs == 6}
	var d := Career.judge(Career.matches()[0], [ball.call(6), ball.call(4)])
	var coins: int = d.coins
	var new_ := Career.add_and_reach(d)
	t.same(new_.size(), 2, "the first six and the first win")
	t.same(d.coins, coins + 40, "each pays 20")
	t.same(Career.add_and_reach(Career.judge(Career.matches()[0], [ball.call(6)])).size(), 0, "not again")
	t.same(Career.miles("sixes"), 1)
	for k: String in Career.MILES:
		for goal: int in Career.MILES[k]:
			t.ok(Career.mile_text(k, goal) != "", "a text for %s %d" % [k, goal])


func test_the_road_goes_from_the_street_to_the_cup() -> void:
	_fresh()
	t.same(Road.STEPS.size(), 7)
	t.same(Career.step(), 0)
	t.same(Career.step_part(), 0.0)
	for i in Road.STEPS.size():
		t.ok(Road.text(i) != "" and Words.say("road_%d_line" % (i + 1)) != "", "step %d has its texts" % (i + 1))
	for m: Dictionary in Career.matches():
		Career.set_stars(m.id, 1)
	t.same(Career.step_part(), 1.0, "all matches won: the whole step is done")


## The page with the sliders is for test phones. The store build has the word "store", and behind that word nobody gets in.
func test_the_test_page_stays_out_of_the_store() -> void:
	var c := ConfigFile.new()
	t.same(c.load("res://export_presets.cfg"), OK, "the export settings can be read")
	var found := false
	for s in c.get_sections():
		if c.get_value(s, "name", "") == "Store":
			found = true
			t.same(c.get_value(s, "custom_features", ""), "store", "the store build knows what it is")
	t.ok(found, "there is a store build")
	t.ok(FileAccess.get_file_as_string("res://life/sheet.gd").contains("if _taps >= 5 and not OS.has_feature(\"store\")"), "five taps open nothing there")
