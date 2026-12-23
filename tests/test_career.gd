extends RefCounted
## Coins, stars, skills and the story: what the player has must always add up.

var t: SceneTree


func _fresh() -> void:
	Store.folder = "user://test_career_"
	Store.data = {}


func test_every_match_can_be_told_and_played() -> void:
	var known: Dictionary = Career.book().people
	for m: Dictionary in Career.matches():
		t.ok(Career.book().scenes.has(m.id), "a scene before " + m.id)
		t.ok(known.has(m.vs), "a name for " + m.vs)
		t.ok(int(m.need) > 0 and int(m.balls) >= 6 and int(m.need) <= int(m.balls) * 3, "a fair target in " + m.id)
	for s: String in Career.book().scenes:
		for l: Array in Career.book().scenes[s]:
			t.ok(known.has(l[0]) and Cast.PEOPLE.has(l[0]), "%s speaks in %s" % [l[0], s])
			t.ok(String(l[2]).length() < 110, "a line that fits: " + String(l[2]))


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
	Career.count("fours", 50)
	t.ok(Career.collect(0) > 0, "a full goal pays")
	t.same(Career.collect(0), 0, "only once")
	t.same(g.list.size(), 3)
