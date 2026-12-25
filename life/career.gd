class_name Career
## What the player has: coins, stars, skills, bats, goals of the day. All of it is saved in Store.

const SKILLS := ["timing", "power", "placing"]
const SKILL_TOP := 10
## Goes up when the story starts over. Coins, skills and bats stay.
const STORY := 2
static var _book := {}


static func book() -> Dictionary:
	if _book.is_empty():
		_book = JSON.parse_string(FileAccess.get_file_as_string("res://content/street.json"))
	return _book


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


## The pages Asha has written so far.
static func pages() -> Array:
	var out := []
	for b: Dictionary in book().book:
		var told: bool = seen("intro_won") or seen("intro_lost") if b.id == "intro" else seen("end") if b.id == "end" else stars(b.id) > 0
		if told:
			out.append({"title": b.title, "text": b.text if holds(b.get("alt", "")) else b.other})
	return out


## Who bowls the ball number `n` of a match (the first one is 0), and which kinds he knows. In the middle somebody else has an over.
static func bowls(m: Dictionary, n: int) -> Dictionary:
	var h: Dictionary = m.get("then", {})
	var second := not h.is_empty() and n + 1 >= int(h.from) and n + 1 <= int(h.to)
	var kinds: Array = h.kinds if second else m.kinds
	return {"who": h.who if second else m.vs, "second": second, "kinds": kinds.map(func(k: float) -> int: return int(k))}


## The street as it is in this match. It gets harder in small steps from the first part to the last.
static func ground_of(plan: Dictionary) -> Dictionary:
	var g: Dictionary = BallRule.GROUNDS.street.duplicate()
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
	g.wide = lerpf(0.92, 0.72, far)
	g.vary = lerpf(0.10, 0.15, far)
	g.soft_big = lerpf(0.70, 0.62, far)
	g.soft = lerpf(0.86, 0.80, far)
	# After a lost match the bowler goes easier on you. Nobody gets stuck in the story.
	var again := mini(int(plan.get("lost", 0)), 4)
	g.ease *= 1.0 + 0.10 * again
	g.flight_ms += 35.0 * again
	g.hands *= 1.0 - 0.12 * again
	return g


# ---- people. Listening and good choices bring them closer. Nobody ever gets less than nothing.

const HEARTS := 5
const ALSO := {"sister": "asha", "girl": "tara", "small": "chotu", "sunny": "golu", "uncle": "das", "boy": "imran"}


static func hearts(who: String) -> int:
	var n := mark(ALSO.get(who, who))
	for t: Dictionary in book().talks:
		n += int(t.who == who and seen(t.id))
	return clampi(n, 0, HEARTS)


## What the player knows about somebody by now.
static func known_of(who: String) -> Array:
	var out := []
	for w: Dictionary in book().who:
		if w.who == who:
			for l: Array in w.lines:
				if done_to(int(l[0])):
					out.append(l[1])
	return out


## The first n parts of the story are won.
static func done_to(n: int) -> bool:
	return n <= 0 or stars(matches()[n - 1].id) > 0


## Talks that are open. Fresh ones only, if asked so.
static func talks(fresh := false) -> Array:
	return book().talks.filter(func(t: Dictionary) -> bool: return done_to(int(t.after)) and (not fresh or not seen(t.id)))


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


static func matches() -> Array:
	return book().matches


static func name_of(who: String) -> String:
	return book().people.get(who, who)


static func coins() -> int:
	return int(Store.fetch("coins", 0))


static func earn(n: int) -> void:
	Store.put("coins", coins() + n)


static func stars(id: String) -> int:
	return int(Store.fetch("stars", {}).get(id, 0))


static func all_stars() -> int:
	var n := 0
	for m: Dictionary in matches():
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
	return Words.say("star_left_one") if left == 1 else Words.say("star_left") % left if left > 0 else Words.say("end_question")


static func open_to(i: int) -> bool:
	return i <= next()


## The opening is one piece: the first scene, the first ball and what they say to it.
static func opening_done() -> bool:
	return seen("intro_won") or seen("intro_lost") or all_stars() > 0 or number("matches") > 0


## A match that was left before its last ball, or nothing.
static func waiting_match() -> Dictionary:
	var was: Dictionary = Store.fetch("live", {})
	return was if not was.is_empty() and int(was.i) < matches().size() and open_to(int(was.i)) else {}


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
		return {"id": "door", "wood": "#8E9B8A", "tape": "#5B4636", "tape2": "#8E9B8A", "timing": 0.0, "power": -0.04}
	return bat()


static func owns(id: String) -> bool:
	return id == "tape" or Store.fetch("bats", []).has(id)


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


# ---- goals of the day. A missed day costs nothing.

static func goals(today := "") -> Dictionary:
	var day := today if today != "" else Time.get_date_string_from_system()
	var g: Dictionary = Store.fetch("goals", {})
	if String(g.get("day", "")) < day:                 # a clock that is set back brings no new goals
		var pick := day.hash() % 3
		g = {"day": day, "list": [
			{"what": "fours", "need": 4 + pick, "have": 0, "coins": 40, "paid": false},
			{"what": "perfect", "need": 3 + pick, "have": 0, "coins": 50, "paid": false},
			{"what": "wins", "need": 1 + pick % 2, "have": 0, "coins": 60, "paid": false}]}
		Store.put("goals", g)
	return g


static func count(what: String, n := 1) -> void:
	var g := goals()
	for x: Dictionary in g.list:
		if x.what == what:
			x.have = mini(int(x.have) + n, int(x.need))
	Store.put("goals", g)


static func collect(i: int) -> int:
	var x: Dictionary = goals().list[i]
	if x.paid or int(x.have) < int(x.need):
		return 0
	x.paid = true
	earn(int(x.coins))
	return int(x.coins)


static func waiting_goals() -> int:
	var n := 0
	for x: Dictionary in goals().list:
		n += int(not x.paid and int(x.have) >= int(x.need))
	return n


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
	return 0


static func step_part() -> float:
	var n := 0
	for m: Dictionary in matches():
		n += int(stars(m.id) > 0)
	return float(n) / matches().size()


static func rank() -> String:
	var p := step_part()
	return Words.say("rank_%d" % (3 if p >= 1.0 else 2 if p >= 0.6 else 1 if p >= 0.25 else 0))


# ---- the end of a match

static func measure(results: Array) -> Dictionary:
	var d := {"runs": 0, "outs": 0, "fours": 0, "sixes": 0, "perfect": 0, "balls": results.size()}
	for r: Dictionary in results:
		d.runs += int(r.runs)
		d.outs += int(r.out != 0)
		d.fours += int(r.four)
		d.sixes += int(r.six)
		d.perfect += int(r.contact == BallRule.Contact.PERFECT)
	return d


## One star for winning, one for never being out, one for the goal of this match.
static func judge(m: Dictionary, results: Array) -> Dictionary:
	var d := measure(results)
	var won: bool = d.runs >= int(m.need)
	d.won = won
	d.clean = won and d.outs == 0 if m.goal[0] != "clean" else won and d.balls <= int(m.balls) - 2
	d.goal = won and (d.outs == 0 if m.goal[0] == "clean" else d[m.goal[0]] >= int(m.goal[1]))
	d.stars = int(won) + int(d.clean) + int(d.goal)
	d.new_stars = maxi(0, d.stars - stars(m.id))
	var first := won and stars(m.id) == 0
	d.pay = [["win", int(m.coins) if first else int(m.coins) / 3 if won else 0], ["runs", d.runs], ["stars", d.new_stars * 25]]
	d.coins = 0
	for p: Array in d.pay:
		d.coins += p[1]
	return d
