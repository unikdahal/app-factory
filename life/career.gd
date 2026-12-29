class_name Career
## What the player has: coins, stars, skills, bats, goals of the day. All of it is saved in Store.

const SKILLS := ["timing", "power", "placing"]
const SKILL_TOP := 10
## Goes up when the story starts over. Coins, skills and bats stay.
const STORY := 2
## The chapters, in the order of the road. They share people, bats and the shop; scenes, matches, talks and pages are their own.
const BOOKS := ["street", "school"]
static var _books := {}


static func book_of(c: int) -> Dictionary:
	if not _books.has(c):
		var b: Dictionary = JSON.parse_string(FileAccess.get_file_as_string("res://content/%s.json" % BOOKS[c]))
		if c > 0:
			var first := book_of(0)
			b.people.merge(first.people)
			b.bats = first.bats
			b.shop = first.shop
		_books[c] = b
	return _books[c]


static func book() -> Dictionary:
	return book_of(chapter())


## How many chapters are open: the next one begins when the last scene of the one before has been seen.
static func opened() -> int:
	return 2 if seen("end") and BOOKS.size() > 1 else 1


## The chapter one stands in, counted from 0. One can always go back to the street.
static func chapter() -> int:
	return clampi(int(Store.fetch("chapter", opened() - 1)), 0, opened() - 1)


static func turn_to(c: int) -> void:
	Store.put("chapter", c)


## Only for test versions: the street is behind him, with two stars for each part, and the bus of the school stands at the corner.
static func jump_to_school(with_bablu := true) -> void:
	var all: Dictionary = Store.fetch("stars", {})
	for m: Dictionary in book_of(0).matches:
		all[m.id] = maxi(2, int(all.get(m.id, 0)))
	Store.put("stars", all)
	var s: Array = Store.fetch("seen", [])
	for k: String in book_of(0).scenes:
		if not s.has(k):
			s.append(k)
	Store.put("seen", s)
	var m_: Dictionary = Store.fetch("marks", {})
	m_.took_bablu = 1 if with_bablu else 0
	Store.put("marks", m_)
	Store.put("story", STORY)
	Store.put("lesson", true)
	Store.put("balls", maxi(60, int(Store.fetch("balls", 0))))
	if skill("timing") + skill("power") + skill("placing") == 0:
		Store.put("skills", {"timing": 3, "power": 3, "placing": 3})
	Store.data.erase("live")
	Store.data.erase("owed")
	Store.data.erase("scene")
	turn_to(1)
	Store.save()


## How many facts about somebody can be known by the end of this chapter.
static func facts_of(who: String) -> int:
	var n := 0
	for c in chapter() + 1:
		for w: Dictionary in book_of(c).who:
			if w.who == who:
				n += w.lines.size()
	return n


## The first scene of a chapter, and the last ones.
static func first_scene() -> String:
	return book().get("first", "intro")


static func ending() -> Array:
	return book().get("ending", ["end"])


## The part, counted through all chapters: 0 is the first match on the street, 12 the first one at the school.
static func part_of(m: Dictionary) -> int:
	for c in BOOKS.size():
		var all: Array = book_of(c).matches
		for i in all.size():
			if all[i].id == m.get("id", ""):
				return c * 12 + i
	return 0


## A game saved with an older story begins the new one. Nothing that was earned is lost.
static func renew() -> void:
	if int(Store.fetch("story", 0)) == STORY:
		return
	Store.put("story", STORY)
	for k in ["seen", "stars", "marks", "lost"]:
		Store.data.erase(k)


# ---- what the player decided. A mark is a number: 1 for "it happened", more for how close somebody is.

static func mark(name_: String) -> int:
	return int(Store.fetch("marks", {}).get(name_, 0))


static func leave_marks(d: Dictionary) -> void:
	var m: Dictionary = Store.fetch("marks", {})
	for k: String in d:
		m[k] = int(m.get(k, 0)) + int(d[k]) if d[k] is float or d[k] is int else d[k]
	Store.put("marks", m)


## "owned" or "!owned"
static func holds(condition: String) -> bool:
	if condition.begins_with("!"):
		return mark(condition.substr(1)) <= 0
	return condition == "" or mark(condition) > 0


## The pages Asha has written so far, the summer first.
static func pages() -> Array:
	var out := []
	for c in chapter() + 1:
		var all: Array = book_of(c).book
		for b: Dictionary in all:
			var told: bool = seen("intro_won") or seen("intro_lost") if b.id == "intro" else seen(book_of(c).get("ending", ["end"])[0]) if b == all[-1] else stars(b.id) > 0
			if told:
				out.append({"title": b.title, "text": b.text if holds(b.get("alt", "")) else b.other})
	return out


## Who bowls the ball number `n` of a match (the first one is 0), and which kinds he knows. In the middle somebody else has an over.
static func bowls(m: Dictionary, n: int) -> Dictionary:
	var h: Dictionary = m.get("then", {})
	var second := not h.is_empty() and n + 1 >= int(h.from) and n + 1 <= int(h.to)
	var kinds: Array = h.kinds if second else m.kinds
	return {"who": h.who if second else m.vs, "second": second, "kinds": kinds.map(func(k: float) -> int: return int(k))}


## What the bowler has in mind for this ball: a wide that slips out of his hand, one ball at the head in each over, or an answer to your hits.
## `hits`: angles of the last boundaries in a row.
static func asks(m: Dictionary, over_seed: int, n: int, hits: Array, wides := 0) -> Dictionary:
	var part := part_of(m) + 1
	var d := Dice.new(Dice.mix(over_seed, 7000 + n * 16 + wides))
	if m.get("vs", "") == "machine":
		return {}                             # it has nothing in mind
	if m.has("tell") and not bowls(m, n).second and n > 0 and Dice.new(Dice.mix(over_seed, 7600 + n * 16 + wides)).chance(0.40):
		return {"fast": true, "short": m.has("short") and n % 2 == 0}
	if m.has("short") and Dice.new(Dice.mix(over_seed, 7700 + n * 16 + wides)).chance(float(m.short)):
		return {"short": true}
	if part >= 5 and wides < 2 and n > 0 and d.chance(0.05):
		return {"wide": true}
	if part >= 9 and n % 6 == 1 + Dice.new(Dice.mix(over_seed, 7900 + n / 6)).pick(5):
		return {"bouncer": true}
	return BallRule.thinks(hits) if part >= 3 else {}


## Does Tej tie his shoe before this ball? He does it before the fast one, and nobody has ever told him. If you did, he does it before
## every ball, and it says nothing any more. With two pairs of socks he does not need to.
static func ties_shoe(m: Dictionary, fast: bool) -> bool:
	if m.get("tell", "") != "shoe":
		return false
	if part_of(m) >= 17 and mark("told_shoe") > 0:
		return true
	if part_of(m) >= 23 and mark("gave_socks") > 0:
		return false
	return fast


## Who stands where: five friends at first, seven from part 4 on.
static func field_of(m: Dictionary) -> Array:
	match world_of(m):
		"school", "hill", "river": return BallRule.FIELD_GREEN.duplicate(true)
		"yard": return BallRule.FIELD_YARD.duplicate(true)
		"garden": return BallRule.FIELD_GARDEN.duplicate(true)
	return (BallRule.FIELD_SEVEN if part_of(m) >= 3 else BallRule.FIELD_STREET).duplicate(true)


static func world_of(m: Dictionary) -> String:
	return m.get("world", "street")


## The street as it is in this match. It gets harder in small steps from the first part to the last.
static func ground_of(plan: Dictionary) -> Dictionary:
	var g: Dictionary = BallRule.GROUNDS[world_of(plan)].duplicate()
	if plan.is_empty():
		return g
	g.level = plan.level
	g.flight_ms = plan.flight
	g.rule = plan.get("rule", "")
	if g.rule == "wet":
		g.rough = 8.0                         # the ground holds the ball
	for k: String in ["ease", "hands", "nasty"]:
		g[k] = plan.get(k, g[k])
	# Direction and timing count for more and more: from a game among children to a match for a place at the school.
	var far := clampf(float(plan.level) / 0.20, 0.0, 1.0)
	g.wind = float(plan.get("wind", 0.0))
	for k: String in ["feet", "call"]:
		g[k] = plan.get(k, "")
	if g.call == "yes":
		g.run_s *= 0.95                       # whoever hears it early is there early
	g.fade = lerpf(0.42, 0.78, far)           # what bad timing costs
	g.wide = lerpf(0.92, 0.72, far)
	g.vary = lerpf(0.10, 0.15, far)
	if world_of(plan) == "street":
		g.soft_big = lerpf(0.70, 0.62, far)
		g.soft = lerpf(0.86, 0.80, far)
	if g.rule == "dew":
		g.rough = 4.6                         # the wet grass holds the ball, on its way and off the ground
	if trusts("bablu"):
		g.run_s = float(g.get("run_s", 2.1)) * 0.95
	if plan.get("hard", false):
		# All stars are won. Now he means it.
		g.level += 0.07
		g.flight_ms -= 70.0
		g.ease *= 0.92
	# After a lost match the bowler goes easier on you. Nobody gets stuck in the story.
	var again := mini(int(plan.get("lost", 0)), 4)
	g.ease *= 1.0 + 0.10 * again
	g.flight_ms += 35.0 * again
	g.hands *= 1.0 - 0.12 * again
	return g


# ---- people. Listening and good choices bring them closer. Nobody ever gets less than nothing.

const HEARTS := 5
const ALSO := {"sister": "asha", "girl": "tara", "small": "chotu", "sunny": "golu", "uncle": "das", "boy": "imran"}


## What three hearts of somebody change in the game.
const TRUST := {"bablu": "trust_bablu", "girl": "trust_girl", "father": "trust_father", "uncle": "trust_uncle"}


static func trusts(who: String) -> bool:
	return hearts(who) >= 3


static func hearts(who: String) -> int:
	var n := mark(ALSO.get(who, who))
	for c in opened():
		for t: Dictionary in book_of(c).talks:
			n += int(t.who == who and seen(t.id))
	return clampi(n, 0, HEARTS)


## What the player knows about somebody by now.
static func known_of(who: String) -> Array:
	var out := []
	for c in chapter() + 1:
		for w: Dictionary in book_of(c).who:
			if w.who == who:
				for l: Array in w.lines:
					if done_to(int(l[0]), c):
						out.append(l[1])
	return out


## Everybody one has met: those of this chapter first.
static func met() -> Array:
	var out := []
	for c in range(chapter(), -1, -1):
		for w: Dictionary in book_of(c).who:
			if not out.has(w.who):
				out.append(w.who)
	return out


## The first n parts of this chapter are won.
static func done_to(n: int, c := -1) -> bool:
	if n <= 0:
		return true
	return stars((matches() if c < 0 else book_of(c).matches as Array)[n - 1].id) > 0


## Talks that are open. Fresh ones only, if asked so.
static func talks(fresh := false) -> Array:
	return book().talks.filter(func(t: Dictionary) -> bool: return done_to(int(t.after)) and (seen(t.id) or holds(t.get("if", ""))) and (not fresh or not seen(t.id)))


# ---- the shot book

static func shots() -> Array:
	return Store.fetch("shots", [])


static func learn_shot(name_: String) -> bool:
	var s := shots()
	if s.has(name_):
		return false
	s.append(name_)
	Store.put("shots", s)
	return true


## How often, how many runs, how many perfect: for the card in the shot book.
static func count_shot(name_: String, r: Dictionary) -> void:
	var all: Dictionary = Store.fetch("shot_log", {})
	var x: Array = all.get(name_, [0, 0, 0])
	all[name_] = [int(x[0]) + 1, maxi(int(x[1]), int(r.runs)), int(x[2]) + int(r.contact == BallRule.Contact.PERFECT)]
	Store.put("shot_log", all)


static func shot_log(name_: String) -> Array:
	return Store.fetch("shot_log", {}).get(name_, [0, 0, 0])


static func matches() -> Array:
	return book().matches


static func index_of(m: Dictionary) -> int:
	var all := matches()
	for i in all.size():
		if all[i].id == m.get("id", ""):
			return i
	return 0


static func name_of(who: String) -> String:
	return book().people.get(who, who)


static func coins() -> int:
	return int(Store.fetch("coins", 0))


## Coins come in, and one can read later where from. The last ten are kept.
static func earn(n: int, why := "") -> void:
	Store.put("coins", coins() + n)
	if n <= 0 or why == "":
		return
	var l: Array = Store.fetch("earned", [])
	l.push_front([n, why, day_now()])
	if l.size() > 10:
		l.resize(10)
	Store.put("earned", l)


static func day_now() -> int:
	return int((Time.get_unix_time_from_system() + Time.get_time_zone_from_system().bias * 60) / 86400)


static func earned() -> Array:
	return Store.fetch("earned", [])


static func stars(id: String) -> int:
	return int(Store.fetch("stars", {}).get(id, 0))


static func all_stars() -> int:
	var n := 0
	for c in opened():
		n += stars_in(c)
	return n


static func stars_in(c: int) -> int:
	var n := 0
	for m: Dictionary in book_of(c).matches:
		n += stars(m.id)
	return n


static func set_stars(id: String, n: int) -> void:
	var d: Dictionary = Store.fetch("stars", {})
	d[id] = maxi(n, int(d.get(id, 0)))
	Store.put("stars", d)


## How often a match was lost before it was won.
static func lost(id: String) -> int:
	return int(Store.fetch("lost", {}).get(id, 0))


static func count_lost(id: String) -> void:
	var d: Dictionary = Store.fetch("lost", {})
	d[id] = lost(id) + 1
	Store.put("lost", d)


## The first match that isn't won yet. After the last one it stays there.
static func next() -> int:
	for i in matches().size():
		if stars(matches()[i].id) == 0:
			return i
	return matches().size() - 1


## After the last part: the first match that still hides a star, or one that changes from day to day.
static func street_match(today := "") -> int:
	for i in matches().size():
		if stars(matches()[i].id) < 3:
			return i
	var day := today if today != "" else Time.get_date_string_from_system()
	return absi(day.hash()) % matches().size()


static func street_line(i: int) -> String:
	var left := 3 - stars(matches()[i].id)
	return Words.say("star_left_one") if left == 1 else Words.say("star_left") % left if left > 0 else Words.say("end_question" if chapter() == 0 else "end_question_2")


static func open_to(i: int) -> bool:
	return i <= next()


## The opening is one piece: the first scene, the first ball and what they say to it.
static func opening_done() -> bool:
	return seen("intro_won") or seen("intro_lost") or all_stars() > 0 or number("matches") > 0


## A match that was left before its last ball, or nothing.
static func waiting_match() -> Dictionary:
	var was: Dictionary = Store.fetch("live", {})
	return was if not was.is_empty() and int(was.get("chapter", 0)) == chapter() and int(was.i) < matches().size() and open_to(int(was.i)) else {}


static func seen(scene: String) -> bool:
	return Store.fetch("seen", []).has(scene)


static func saw(scene: String) -> void:
	var s: Array = Store.fetch("seen", [])
	if not s.has(scene):
		s.append(scene)
	Store.put("seen", s)


# ---- skills

static func skill(which: String) -> int:
	return int(Store.fetch("skills", {}).get(which, 0))


static func skill_cost(which: String) -> int:
	var n := skill(which)
	return 40 + 30 * n + 6 * n * n


static func train(which: String) -> bool:
	if skill(which) >= SKILL_TOP or coins() < skill_cost(which):
		return false
	Store.put("coins", coins() - skill_cost(which))
	var d: Dictionary = Store.fetch("skills", {})
	d[which] = skill(which) + 1
	Store.put("skills", d)
	return true


## What a point gives, before and after: milliseconds to both sides that are still a good hit, the speed of a clean long hit in km/h,
## and by how many degrees a ball strays. The same numbers as in the rules.
static func skill_gives(which: String, n: int) -> Array:
	var t := BallRule.TUNING
	return [n, mini(n + 1, SKILL_TOP)].map(func(k: int) -> String:
		var x := k * 0.05
		match which:
			"timing": return "%d" % roundi(t.good * t.window_easy * (1.0 + t.window_skill * x))
			"power": return "%d" % roundi((t.big_v + t.big_q + 3.5 * x) * 3.6)
		return "%.1f" % (15.0 * (1.0 - 0.45 * x)))


# ---- bats

static func bat() -> Dictionary:
	var id: String = Store.fetch("bat", "tape")
	for b: Dictionary in book().bats:
		if b.id == id:
			return b
	return book().bats[0]


## Some matches of the story are played with something else than your own bat.
static func bat_for(plan: Dictionary) -> Dictionary:
	if plan.get("bat", "") == "door":
		return {"id": "door", "edge": 1.25, "way": 0.85, "tone": 0.80, "wood": "#8E9B8A", "tape": "#5B4636", "tape2": "#8E9B8A", "timing": 0.0, "power": -0.04}
	return bat()


static func owns(id: String) -> bool:
	for b: Dictionary in book().bats:
		if b.id == id and b.has("stars"):
			return all_stars() >= int(b.stars)
	return id == "tape" or Store.fetch("bats", []).has(id)


# ---- small things to buy. A grip and a sticker are seen on the bat, the others make somebody else happy.

static func has(id: String) -> bool:
	return Store.fetch("things", []).has(id)


static func thing(id: String) -> Dictionary:
	for t: Dictionary in book().shop:
		if t.id == id:
			return t
	return {}


static func wears(kind: String) -> Dictionary:
	return thing(Store.fetch("on_" + kind, ""))


## Buys it, or puts it on or off when it is yours already.
static func take(t: Dictionary) -> bool:
	if not has(t.id):
		if coins() < int(t.cost):
			return false
		Store.put("coins", coins() - int(t.cost))
		var all: Array = Store.fetch("things", [])
		all.append(t.id)
		Store.put("things", all)
		if t.has("who"):
			leave_marks({t.who: 1})
		else:
			Store.put("on_" + t.kind, t.id)
		return true
	if t.kind != "room":
		Store.put("on_" + t.kind, "" if Store.fetch("on_" + t.kind, "") == t.id else t.id)
	return true


## The bat as one sees it: with the grip and the sticker he has put on.
static func mesh_of(b: Dictionary) -> ArrayMesh:
	var grip := wears("grip") if b.id == bat().id else {}
	var mark := wears("mark") if b.id == bat().id else {}
	return Things.bat(Color(b.wood), Color(grip.get("colour", b.tape)), Color(b.tape2), float(b.get("edge", 1.0)), b.get("wrap", ""), mark.get("id", "own" if b.has("mark") else ""), Color(mark.get("colour", b.get("mark", "#000000"))))


static func take_bat(b: Dictionary) -> bool:
	if not owns(b.id):
		if coins() < int(b.cost):
			return false
		Store.put("coins", coins() - int(b.cost))
		var all: Array = Store.fetch("bats", [])
		all.append(b.id)
		Store.put("bats", all)
	Store.put("bat", b.id)
	return true


## What skills and bat give, on the scale of the rules: 0 a beginner, 1 the best in the country.
static func player(plan := {}) -> Dictionary:
	var b := bat_for(plan)
	return {"timing": maxf(0.0, skill("timing") * 0.05 + b.timing), "power": maxf(0.0, skill("power") * 0.05 + b.power), "placing": skill("placing") * 0.05}


# ---- goals of the day and of the week. A missed day costs nothing.

## [what, least, most, coins for each step of the way]. "early": won with balls left, "clean": won without an out, "leave": left a ball well.
const GOALS := [["fours", 4, 6, 40], ["perfect", 3, 5, 50], ["wins", 1, 2, 60], ["runs", 20, 40, 40], ["sixes", 1, 3, 50], ["ones", 3, 5, 40],
	["no_out", 1, 1, 60], ["early", 1, 1, 60], ["off", 3, 5, 40], ["leg", 3, 5, 40], ["block", 2, 3, 30], ["new_shot", 1, 1, 60]]
const WEEK := [["wins", 6, 150], ["runs", 120, 120], ["perfect", 20, 120]]
const CHEST := 60


static func goals(today := "") -> Dictionary:
	var day := today if today != "" else Time.get_date_string_from_system()
	var g: Dictionary = Store.fetch("goals", {})
	var now := Time.get_unix_time_from_system()
	# A clock that is set back brings no new goals, and one that is set forward has to run for half a day first.
	var run := now - float(g.get("since", 0.0)) >= 43200.0 or today != "" or not g.has("since") or Time.get_ticks_msec() < 0
	if String(g.get("day", "")) < day and run:
		var d := Dice.new(day.hash())
		var all := GOALS.duplicate()
		var list := []
		for i in 3:
			# One of the three is always a win, so that a match is enough for a good day.
			var k: Array = GOALS[2] if i == 2 else all[d.pick(all.size())]
			while i < 2 and k[0] == "wins":
				k = all[d.pick(all.size())]
			all.erase(k)
			var need: int = k[1] + d.pick(k[2] - k[1] + 1)
			list.append({"what": k[0], "need": need, "have": 0, "coins": int(k[3]) + 10 * (need - int(k[1])), "paid": false})
		var week := _week(day)
		var w: Dictionary = g.get("week", {})
		if String(w.get("id", "")) != week:
			w = {"id": week, "list": WEEK.map(func(x: Array) -> Dictionary: return {"what": x[0], "need": x[1], "have": 0, "coins": x[2], "paid": false})}
		g = {"day": day, "since": now, "list": list, "chest": false, "best": 0, "week": w}
		Store.put("goals", g)
	return g


## The Monday of the week, so that every week has its own name.
static func _week(day: String) -> String:
	var u := Time.get_unix_time_from_datetime_string(day + "T12:00:00")
	var back: int = (int(Time.get_datetime_dict_from_unix_time(int(u)).weekday) + 6) % 7
	return Time.get_date_string_from_unix_time(int(u) - back * 86400)


static func count(what: String, n := 1) -> void:
	var g := goals()
	for x: Dictionary in g.list + g.get("week", {}).get("list", []):
		if x.what == what:
			x.have = mini(int(x.have) + n, int(x.need))
	Store.put("goals", g)


## One ball of a match, for all goals that count balls.
static func count_ball(r: Dictionary) -> void:
	count("runs", int(r.runs))
	count("fours", int(r.four))
	count("sixes", int(r.six))
	count("perfect", int(r.contact == BallRule.Contact.PERFECT))
	count("ones", int(r.runs == 1))
	count("block", int(r.contact == BallRule.Contact.BLOCKED))
	if r.runs > 0:
		var a := DMath.wrap_deg(float(r.get("angle", 0.0)))
		count("off", int(a > 12.0 and a < 150.0))
		count("leg", int(a < -12.0 and a > -150.0))


static func count_match(d: Dictionary, m: Dictionary) -> void:
	if d.won:
		count("wins")
		count("no_out", int(d.outs == 0))
		count("early", int(int(m.balls) - d.balls >= 2))
	var g := goals()
	g.best = maxi(int(g.get("best", 0)), int(d.runs))
	Store.put("goals", g)
	# The best this match has ever seen.
	var all: Dictionary = Store.fetch("bests", {})
	var was: Dictionary = all.get(m.id, {})
	was.runs = maxi(int(was.get("runs", 0)), int(d.runs))
	if d.won:
		was.balls = mini(int(was.get("balls", 999)), int(d.balls))
	all[m.id] = was
	Store.put("bests", all)


## The coach writes every innings at the school into his book: the last ten are kept. [match, runs, balls, how often you were out]
static func keep_innings(m: Dictionary, d: Dictionary) -> void:
	if not m.has("world"):
		return
	var all: Array = Store.fetch("innings", [])
	all.push_front([m.id, int(d.runs) + int(m.get("had", 0)), int(d.balls), int(d.outs)])
	if all.size() > 10:
		all.resize(10)
	Store.put("innings", all)


static func innings() -> Array:
	return Store.fetch("innings", [])


static func best_of(id: String) -> Dictionary:
	return Store.fetch("bests", {}).get(id, {})


static func _all_goals() -> Array:
	var g := goals()
	return g.list + g.get("week", {}).get("list", [])


## `i` counts through the goals of the day and then those of the week.
static func collect(i: int) -> int:
	var x: Dictionary = _all_goals()[i]
	if x.paid or int(x.have) < int(x.need):
		return 0
	x.paid = true
	earn(int(x.coins), Words.goal(x.what, int(x.need)))
	return int(x.coins)


## All three of a day are done: a chest for it.
static func chest_ready() -> bool:
	var g := goals()
	return not g.get("chest", false) and g.list.all(func(x: Dictionary) -> bool: return int(x.have) >= int(x.need))


static func open_chest() -> int:
	if not chest_ready():
		return 0
	goals().chest = true
	earn(CHEST, Words.say("chest"))
	return CHEST


static func waiting_goals() -> int:
	var n := 0
	for x: Dictionary in _all_goals():
		n += int(not x.paid and int(x.have) >= int(x.need))
	return n + int(chest_ready())


# ---- the numbers of a whole career. They only grow, and every later chapter adds to the same ones.

static func add_match(d: Dictionary) -> void:
	var c: Dictionary = Store.fetch("career", {})
	for k: String in ["runs", "balls", "outs", "fours", "sixes", "perfect"]:
		c[k] = int(c.get(k, 0)) + int(d[k])
	c.matches = int(c.get("matches", 0)) + 1
	c.wins = int(c.get("wins", 0)) + int(d.won)
	c.best = maxi(int(c.get("best", 0)), int(d.runs))
	Store.put("career", c)


## Milestones of a whole life with the bat. They have no last day and nothing is ever taken away.
const MILES := {
	"runs": [25, 75, 200, 500, 1200, 3000, 8000, 20000],
	"fours": [3, 12, 40, 100, 300, 1000],
	"sixes": [1, 6, 20, 60, 200, 600],
	"perfect": [5, 20, 60, 200, 600, 2000],
	"wins": [1, 4, 12, 30, 80, 200],
}


static func mile_text(which: String, goal: int) -> String:
	return Words.say("mile_one_" + which) if goal == 1 else Words.say("mile_" + which) % goal


## How many milestones of one kind are behind you.
static func miles(which: String) -> int:
	var n := 0
	for goal: int in MILES[which]:
		n += int(number(which) >= goal)
	return n


## Adds a match and says which milestones it reached: [[kind, goal, coins], ...]. The coins are in `d.coins` already.
static func add_and_reach(d: Dictionary) -> Array:
	var had := {}
	for k: String in MILES:
		had[k] = miles(k)
	add_match(d)
	var new_ := []
	for k: String in MILES:
		for i in range(had[k], miles(k)):
			new_.append([k, MILES[k][i], 20 + 20 * i])
			d.coins += 20 + 20 * i
	return new_


static func number(which: String) -> int:
	var c: Dictionary = Store.fetch("career", {})
	if which == "rate":
		return roundi(100.0 * int(c.get("runs", 0)) / maxf(1.0, int(c.get("balls", 0))))
	return int(c.get(which, 0))


## How far you are on the road: the chapter, and how much of it is done.
static func step() -> int:
	return chapter()


## Where he stands on the sheet at the door of the changing room: [number, how it is written]. Nothing on the street.
static func sheet() -> Array:
	var out := []
	for x: Array in book().get("sheet", []):
		if done_to(int(x[0])):
			out = [x[1], x[2]]
	return out


static func step_part() -> float:
	var n := 0
	for m: Dictionary in matches():
		n += int(stars(m.id) > 0)
	return float(n) / matches().size()


static func rank_no() -> int:
	var p := step_part()
	return (3 if p >= 1.0 else 2 if p >= 0.6 else 1 if p >= 0.25 else 0) + 4 * chapter()


static func rank() -> String:
	return Words.say("rank_%d" % rank_no())


static func next_rank() -> String:
	return Words.say("rank_next_%d" % (rank_no() + 1))


## The gold cup of a part: for somebody who has everything else.
static func gold(id: String) -> bool:
	return Store.fetch("gold", []).has(id)


# ---- the end of a match

static func measure(results: Array) -> Dictionary:
	var d := {"runs": 0, "outs": 0, "fours": 0, "sixes": 0, "perfect": 0, "ones": 0, "short": 0, "short4": 0, "balls": results.size()}
	for r: Dictionary in results:
		d.runs += int(r.runs)
		d.outs += int(r.out != 0)
		d.fours += int(r.four)
		d.sixes += int(r.six)
		d.perfect += int(r.contact == BallRule.Contact.PERFECT)
		d.ones += int(r.runs == 1)
		d.short += int(r.get("short", false) and r.runs >= 1)
		d.short4 += int(r.get("short", false) and (r.four or r.six))
	return d


## One star for winning, one for how, one for the goal of this match. The second one is easy in the first parts: never be out.
## From part 4 on it is at most one out and four balls left.
static func clean_rule(m: Dictionary) -> String:
	if m.goal[0] == "clean":
		return "star_early"
	return "star_clean" if part_of(m) < 3 or int(m.outs) == 1 else "star_calm"


static func judge(m: Dictionary, results: Array, extras := 0) -> Dictionary:
	var d := measure(results)
	d.runs += extras
	var won: bool = d.runs >= int(m.need)
	d.won = won
	var left: int = int(m.balls) - d.balls
	match clean_rule(m):
		"star_early": d.clean = won and left >= 2
		"star_clean": d.clean = won and d.outs == 0
		_: d.clean = won and d.outs <= 1 and left >= 4
	d.goal = won and (d.outs == 0 if m.goal[0] == "clean" else int(d.get(m.goal[0], 0)) >= int(m.goal[1]))
	d.stars = int(won) + int(d.clean) + int(d.goal)
	d.new_stars = maxi(0, d.stars - stars(m.id))
	d.gold = won and stars(m.id) == 3 and not gold(m.id) and d.outs == 0 and left * 3 >= int(m.balls)
	var first := won and stars(m.id) == 0
	d.pay = [["win", int(m.coins) if first else int(m.coins) / 3 if won else 0], ["runs", d.runs], ["stars", d.new_stars * 25]]
	if d.gold:
		d.pay.append(["gold", 60])
	if won and trusts("uncle"):
		d.pay.append(["tea", 10])
	d.coins = 0
	for p: Array in d.pay:
		d.coins += p[1]
	return d
