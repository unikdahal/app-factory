class_name Career
## What the player has: coins, stars, skills, bats, goals of the day. All of it is saved in Store.

const SKILLS := ["timing", "power", "placing"]
const SKILL_TOP := 10
static var _book := {}


static func book() -> Dictionary:
	if _book.is_empty():
		_book = JSON.parse_string(FileAccess.get_file_as_string("res://content/street.json"))
	return _book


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


## The first match that isn't won yet. After the last one it stays there.
static func next() -> int:
	for i in matches().size():
		if stars(matches()[i].id) == 0:
			return i
	return matches().size() - 1


static func open_to(i: int) -> bool:
	return i <= next()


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
static func player() -> Dictionary:
	var b := bat()
	return {"timing": maxf(0.0, skill("timing") * 0.05 + b.timing), "power": maxf(0.0, skill("power") * 0.05 + b.power), "placing": skill("placing") * 0.05}


# ---- goals of the day. A missed day costs nothing.

static func goals(today := "") -> Dictionary:
	var day := today if today != "" else Time.get_date_string_from_system()
	var g: Dictionary = Store.fetch("goals", {})
	if g.get("day", "") != day:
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
	d.clean = won and d.outs == 0
	d.goal = won and d[m.goal[0]] >= int(m.goal[1])
	d.stars = int(won) + int(d.clean) + int(d.goal)
	d.new_stars = maxi(0, d.stars - stars(m.id))
	var first := won and stars(m.id) == 0
	d.pay = [["win", int(m.coins) if first else int(m.coins) / 3 if won else 0], ["runs", d.runs], ["stars", d.new_stars * 25]]
	d.coins = 0
	for p: Array in d.pay:
		d.coins += p[1]
	return d
