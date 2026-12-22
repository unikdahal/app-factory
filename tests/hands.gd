class_name Hands
extends RefCounted
## Computer players for batting. A thumb is a timing error with a spread,
## an eye is an error in the direction the ball wants to go.

## spread: ms, eye: degrees, big / push: share of those strokes, slip: chance to be far off,
## skill: Timing, Power and Placing from 0 to 1.
const KINDS := {
	"First over ever, in the street": {"ground": "street", "spread": 72.0, "eye": 50.0, "big": 0.30, "push": 0.05, "slip": 0.04, "skill": 0.0},
	"Regular player, club": {"ground": "club", "spread": 56.0, "eye": 36.0, "big": 0.20, "push": 0.22, "slip": 0.02, "skill": 0.35},
	"Regular player, league": {"ground": "league", "spread": 50.0, "eye": 32.0, "big": 0.24, "push": 0.20, "slip": 0.02, "skill": 0.62},
	"Regular player, World Cup, trained": {"ground": "country", "spread": 46.0, "eye": 30.0, "big": 0.26, "push": 0.18, "slip": 0.02, "skill": 0.9},
	"The same without any training": {"ground": "country", "spread": 46.0, "eye": 30.0, "big": 0.26, "push": 0.18, "slip": 0.02, "skill": 0.0},
	"Strong player, World Cup": {"ground": "country", "spread": 32.0, "eye": 18.0, "big": 0.32, "push": 0.14, "slip": 0.01, "skill": 0.9},
	"Only big hits": {"ground": "country", "spread": 46.0, "eye": 30.0, "big": 1.0, "push": 0.0, "slip": 0.02, "skill": 0.9},
	"Never a big hit": {"ground": "country", "spread": 46.0, "eye": 30.0, "big": 0.0, "push": 0.24, "slip": 0.02, "skill": 0.9},
	"Random taps": {"ground": "country", "spread": 0.0, "eye": 0.0, "big": 0.0, "push": 0.0, "slip": 0.0, "skill": 0.0, "random": true},
	"Poor reader of the ball": {"ground": "country", "spread": 46.0, "eye": 75.0, "big": 0.26, "push": 0.18, "slip": 0.02, "skill": 0.9},
	"Good reader of the ball": {"ground": "country", "spread": 46.0, "eye": 14.0, "big": 0.26, "push": 0.18, "slip": 0.02, "skill": 0.9},
}


static func touch(who: Dictionary, b: Dictionary, d: Dice) -> Dictionary:
	var ideal: float = b["flight"] * 1000.0 - BallRule.LEAD_MS
	if who.get("random", false):
		return {"stroke": BallRule.stroke_of(d.between(0.0, 170.0)), "angle": d.between(-180.0, 180.0),
			"start_ms": ideal + d.between(-700.0, 300.0)}
	var sides := BallRule.natural_sides(b)
	var aim: float = sides[d.pick(sides.size())] + who.eye * d.bell()
	var stroke := BallRule.Stroke.NORMAL
	var roll := d.unit()
	if roll < who.big:
		stroke = BallRule.Stroke.BIG
	elif roll < who.big + who.push:
		stroke = BallRule.Stroke.PUSH
	var t: float = who.spread * d.bell()
	if d.chance(who.slip):
		t *= 3.5
	return {"stroke": stroke, "angle": aim, "start_ms": ideal + t}


## Runs per 100 balls, balls until out, share of fours and sixes, runs for each wicket.
static func measure(who: Dictionary, balls: int, seed_value: int, tune: Dictionary = BallRule.TUNING) -> Dictionary:
	var ground: Dictionary = BallRule.GROUNDS[who.ground]
	var field: Array = BallRule.FIELD_STREET if who.ground == "street" else BallRule.FIELD_NINE
	var player := {"timing": who.skill, "power": who.skill, "placing": who.skill}
	var kinds := [BallRule.Kind.STRAIGHT, BallRule.Kind.IN, BallRule.Kind.AWAY, BallRule.Kind.SLOWER]
	var d := Dice.new(seed_value)
	var m := {"runs": 0, "outs": 0, "fours": 0, "sixes": 0, "perfect": 0, "good": 0, "edge": 0, "missed": 0, "caught": 0, "dots": 0}
	for i in balls:
		var b := BallRule.bowl(ground, ground.level, kinds, Dice.mix(seed_value, i))
		var r := BallRule.play(b, touch(who, b, d), player, ground, field, tune)
		if r.out != BallRule.Out.NO:
			m.outs += 1
			if r.out == BallRule.Out.CAUGHT:
				m.caught += 1
		else:
			m.runs += r.runs
			if r.runs == 0:
				m.dots += 1
		m.fours += int(r.four)
		m.sixes += int(r.six)
		match r.contact:
			BallRule.Contact.PERFECT: m.perfect += 1
			BallRule.Contact.GOOD: m.good += 1
			BallRule.Contact.EDGE: m.edge += 1
			BallRule.Contact.MISSED: m.missed += 1
	var n := float(balls)
	return {"per100": 100.0 * m.runs / n, "until_out": n / maxf(1.0, m.outs), "fours": 100.0 * m.fours / n,
		"sixes": 100.0 * m.sixes / n, "per_wicket": m.runs / maxf(1.0, m.outs), "perfect": 100.0 * m.perfect / n,
		"good": 100.0 * m.good / n, "edge": 100.0 * m.edge / n, "missed": 100.0 * m.missed / n,
		"caught": 100.0 * m.caught / n, "dots": 100.0 * m.dots / n}


static func table(balls: int, tune: Dictionary = BallRule.TUNING) -> String:
	var out := "| Player | Runs per 100 balls | Balls until out | Fours | Sixes | Runs a wicket | Perfect | Missed |\n|---|---|---|---|---|---|---|---|\n"
	for name: String in KINDS:
		var m := measure(KINDS[name], balls, 7, tune)
		out += "| %s | %.0f | %.1f | %.0f%% | %.0f%% | %.0f | %.0f%% | %.0f%% |\n" % [name, m.per100, m.until_out, m.fours, m.sixes, m.per_wicket, m.perfect, m.missed]
	return out
