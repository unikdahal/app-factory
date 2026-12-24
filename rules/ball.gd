class_name BallRule
## The rule for one ball: how it is bowled, what the touch makes of it, where it goes.
## No node, no scene, no engine physics. The picture only shows what is decided here.
##
## Ground plan, in metres, seen by the batter: x to the off side, y up, minus z to the bowler.
## The bat waits at z = 0, the stumps stand at z = 1.1. Angles are in degrees:
## 0 is straight over the bowler, plus is the off side, minus the leg side, 180 is behind.
## A left hander uses the same numbers. The picture mirrors x.

enum Kind { STRAIGHT, IN, AWAY, SLOWER, YORKER, SHORT, OFF_SPIN, LEG_SPIN, WRONG_ONE, KNUCKLE }
enum Length { FULL, GOOD, SHORT }
enum Contact { PERFECT, GOOD, EDGE, MISSED, LEFT, BLOCKED }
enum Stroke { NONE, BLOCK, PUSH, NORMAL, BIG }
enum Out { NO, BOWLED, CAUGHT, CAUGHT_BEHIND, RUN_OUT, OVER_ROOF }

const STEP := 1.0 / 240.0
const GRAVITY := 9.8
const BALL_R := 0.036
const STUMPS_Z := 1.1
const STUMPS_HALF := 0.115
const STUMPS_TOP := 0.74

## The bat needs this long to come down, so the ideal flick starts this much before the ball is there.
const LEAD_MS := 90.0
const READ_MS := 70.0
const PUSH_BELOW_DP := 48.0
const BIG_FROM_DP := 110.0

## A shot that suits the ball less than this is a wrong shot. The two costs are parts of the speed.
const WRONG_BELOW := 0.72
const WRONG_COST := 0.58
const EDGE_COST := 0.34

## The batter may stand up to this far (in lines of the ball) to one side. The ball then suits other shots,
## but the stumps are open and the swing is a little harder.
const MOVE_LINE := 1.15
const MOVE_COST := 0.12

const REACH := 1.0
const FIELDER_SPEED := 6.2
const FIELDER_WAIT := 0.35
## Nobody is at full speed at once: after this many seconds half of it is reached.
const FIELDER_PULL := 0.70
const GRASS := 2.6
const THROW_SPEED := 24.0

## Running. Both set off this long after the hit, and one run takes `ground.run_s`.
const GO := 0.30
## Runs that leave this much time to spare are run without asking.
const SPARE := 0.35
## A throw is never perfect: up to this much later than it could be. That is the luck of one more run.
const FUMBLE := 0.90
## From this chance on a run is safe, and the button says so. A promise is a promise.
const SURE := 0.85

## Everything a slider on the hidden page can change. A copy lives in each match.
const TUNING := {
	"perfect": 20.0, "good": 84.0, "edge": 142.0,
	"window_easy": 1.30, "window_level": 0.65, "window_skill": 0.35,
	"testing_window": 0.78, "big_window": 0.72,
	"suit_floor": 0.42, "suit_width": 50.0, "turn": 0.22,
	"push_v": 8.0, "push_q": 5.0, "normal_v": 9.5, "normal_q": 14.6, "big_v": 11.0, "big_q": 21.6,
	"drag": 0.0075, "flight_ms": 0.0,
}

const GROUNDS := {
	"street": {"rope": 32.0, "pitch": 15.0, "flight_ms": 1200.0, "run_s": 1.60, "level": 0.0, "strict": 0.85, "rough": 6.2, "soft": 0.90, "soft_big": 0.72, "fade": 0.50, "ease": 1.45, "hands": 0.60, "nasty": 0.50},
	"school": {"rope": 48.0, "pitch": 16.5, "flight_ms": 950.0, "run_s": 2.8, "level": 0.12, "strict": 0.8},
	"club": {"rope": 62.0, "pitch": 17.7, "flight_ms": 880.0, "run_s": 2.75, "level": 0.35, "strict": 1.0},
	"league": {"rope": 62.0, "pitch": 17.7, "flight_ms": 760.0, "run_s": 2.75, "level": 0.6, "strict": 1.0},
	"country": {"rope": 62.0, "pitch": 17.7, "flight_ms": 700.0, "run_s": 2.75, "level": 0.85, "strict": 1.0},
}

## Fielders as [angle, distance]. The street has five friends, the others nine besides bowler and keeper.
const FIELD_STREET := [[-8.0, 23.0], [44.0, 19.0], [100.0, 15.0], [-62.0, 20.0], [-128.0, 17.0]]
const FIELD_NINE := [
	[-24.0, 57.0], [35.0, 25.0], [66.0, 56.0], [98.0, 24.0], [150.0, 22.0],
	[-40.0, 26.0], [-74.0, 57.0], [-122.0, 24.0], [12.0, 28.0]]


## What the bowler sends. `kinds` is the list this bowler knows.
static func bowl(ground: Dictionary, level: float, kinds: Array, ball_seed: int) -> Dictionary:
	var d := Dice.new(Dice.mix(ball_seed, 11))
	var kind: int = kinds[d.pick(kinds.size())]
	# `nasty`: how often this bowler goes for the sticks.
	var testing := d.chance((0.15 + 0.4 * level) * float(ground.get("nasty", 1.0)))
	var roll := d.unit()
	var length := Length.GOOD
	if roll < 0.40:
		length = Length.FULL
	elif roll > 0.80:
		length = Length.SHORT
	if kind == Kind.YORKER:
		length = Length.FULL
	elif kind == Kind.SHORT:
		length = Length.SHORT
	var line := d.between(-1.0, 1.0)
	if ground.get("nasty", 1.0) < 1.0 and absf(line) < 0.30:
		line = signf(line + 0.001) * lerpf(0.30, absf(line), float(ground.nasty))
	if testing:
		line = d.between(-0.45, 0.35)
	return make(ground, kind, length, line, testing, ball_seed)


## The path of a ball from its plan. Everything in it can be worked out for any time.
static func make(ground: Dictionary, kind: int, length: int, line: float, testing: bool, ball_seed: int) -> Dictionary:
	var d := Dice.new(Dice.mix(ball_seed, 12))
	var flight: float = ground.flight_ms
	if kind == Kind.SLOWER:
		flight *= 1.17
	elif kind == Kind.KNUCKLE:
		flight *= 1.12
	var pitch: float = ground.pitch
	var part := 0.63
	var bounce := pitch * 0.33
	var height := 0.70
	match length:
		Length.FULL:
			part = 0.70
			bounce = pitch * 0.235
			height = 0.40
		Length.SHORT:
			part = 0.555
			bounce = pitch * 0.435
			height = 1.18
	if kind == Kind.YORKER:
		part = 0.70
		bounce = 1.1
		height = 0.16
	bounce *= d.between(0.94, 1.06)
	height *= d.between(0.94, 1.06)
	var end_x := 0.06 + 0.36 * line
	var from_x := 0.24
	# How far the ball is pushed sideways by swing (in the air) or by spin (off the ground).
	var bend := 0.0
	var turn := 0.0
	match kind:
		Kind.IN: bend = -0.42
		Kind.AWAY: bend = 0.42
		Kind.OFF_SPIN: turn = -0.34
		Kind.LEG_SPIN: turn = 0.38
		Kind.WRONG_ONE: turn = -0.36
	var bounce_x := end_x - (end_x - from_x) * (bounce / pitch) * 0.6 - bend * 0.28 - turn
	return {
		"kind": kind, "length": length, "line": line, "testing": testing, "seed": ball_seed,
		"flight": flight / 1000.0, "bounce_at": flight * part / 1000.0,
		"from": [from_x, 1.92, -pitch + 0.6], "bounce": [bounce_x, BALL_R, -bounce], "to": [end_x, height, 0.0],
		"bend": bend,
	}


## Where the ball is, `t` seconds after it left the hand, if nobody touches it. [x, y, z]
static func at(b: Dictionary, t: float) -> Array:
	var f: Array = b["from"]
	var m: Array = b["bounce"]
	var e: Array = b["to"]
	var t1: float = b["bounce_at"]
	var t2: float = b["flight"] - t1
	if t <= t1:
		var u := t / t1
		var up: float = (m[1] - f[1] + 0.5 * GRAVITY * t1 * t1) / t1
		# Swing: starts on one side and comes back late.
		var side: float = -b["bend"] * 1.5 * u * (1.0 - u) * (0.4 + u)
		return [f[0] + (m[0] - f[0]) * u + side, f[1] + up * t - 0.5 * GRAVITY * t * t, f[2] + (m[2] - f[2]) * u]
	var s := t - t1
	var v := s / t2
	var up2: float = (e[1] - m[1] + 0.5 * GRAVITY * t2 * t2) / t2
	var y: float = m[1] + up2 * s - 0.5 * GRAVITY * s * s
	return [m[0] + (e[0] - m[0]) * v, maxf(y, BALL_R), m[2] + (e[2] - m[2]) * v]


## Time from the hand to the stumps, in seconds.
static func time_at_stumps(b: Dictionary) -> float:
	var t2: float = b["flight"] - b["bounce_at"]
	return b["flight"] + STUMPS_Z / (-b["bounce"][2]) * t2


static func hits_stumps(b: Dictionary) -> bool:
	var p := at(b, time_at_stumps(b))
	return absf(p[0]) < STUMPS_HALF + BALL_R and p[1] < STUMPS_TOP + BALL_R


## The directions this ball likes to go. A short ball has two.
## `move`: where the batter stands, 1 is a full step to the off side, minus 1 to the leg side.
static func natural_sides(b: Dictionary, move := 0.0) -> Array:
	if b["length"] == Length.SHORT:
		return [70.0 - 22.0 * move, -95.0 - 14.0 * move]
	return [45.0 * (b["line"] - MOVE_LINE * move)]


## `wide`: how much a ground forgives a direction that isn't quite right.
static func suit_of(b: Dictionary, angle: float, tune: Dictionary, move := 0.0, wide := 1.0) -> float:
	var best := 0.0
	var width: float = tune.suit_width * wide
	for side: float in natural_sides(b, move):
		var off := DMath.angle_between(angle, side)
		best = maxf(best, DMath.exp_(-(off * off) / (2.0 * width * width)))
	return best


static func stroke_of(size_dp: float) -> int:
	if size_dp < PUSH_BELOW_DP:
		return Stroke.PUSH
	return Stroke.BIG if size_dp > BIG_FROM_DP else Stroke.NORMAL


## The width of the timing windows for this ball and stroke. 1.0 is 20, 84 and 142 ms.
static func window(b: Dictionary, stroke: int, suit: float, player: Dictionary, level: float, tune: Dictionary) -> float:
	var w: float = (1.0 + tune.window_skill * player.timing) * (tune.window_easy - tune.window_level * level)
	if b["testing"]:
		w *= tune.testing_window
	if stroke == Stroke.BIG:
		w *= tune.big_window
	w *= tune.suit_floor + (1.0 - tune.suit_floor) * suit
	return w * player.get("help", 1.0)


## What the touch makes of the ball.
## touch: {"stroke": Stroke, "angle": degrees, "start_ms": start of the flick after the ball left the hand}
static func strike(b: Dictionary, touch: Dictionary, player: Dictionary, ground: Dictionary, tune: Dictionary = TUNING) -> Dictionary:
	var d := Dice.new(Dice.mix(b["seed"], 21))
	var stroke: int = touch.stroke
	var r := {"stroke": stroke, "t": 0.0, "suit": 0.0, "window": 1.0, "quality": 0.0, "out": Out.NO,
		"angle": 0.0, "speed": 0.0, "rise": 0.0, "wrong": 0.0, "contact": Contact.LEFT}
	if stroke == Stroke.NONE:
		if hits_stumps(b):
			r.out = Out.BOWLED
		return r
	var level: float = ground.level
	var t: float = touch.start_ms - (b["flight"] * 1000.0 - LEAD_MS) - player.get("fit_ms", 0.0)
	r.t = t
	if stroke == Stroke.BLOCK:
		r.window = 2.6
		if t < -420.0 or t > 150.0:
			return _missed(b, r, d)
		r.contact = Contact.BLOCKED
		r.quality = 0.5
		r.angle = 26.0 * b["line"] + 14.0 * d.bell()
		r.speed = d.between(2.6, 5.0)
		r.rise = -4.0
		if d.chance(0.012 + 0.02 * level):
			r.contact = Contact.EDGE
			r.out = Out.CAUGHT_BEHIND
		return r
	var move: float = touch.get("move", 0.0)
	var suit := suit_of(b, touch.angle, tune, move, float(ground.get("wide", 1.0)))
	var w := window(b, stroke, suit, player, level, tune) * (1.0 - MOVE_COST * absf(move)) * float(ground.get("ease", 1.0))
	r.suit = suit
	r.window = w
	var late := absf(t)
	if late > tune.edge * w:
		return _missed(b, r, d)
	var q := 0.30
	r.contact = Contact.EDGE
	if late <= tune.perfect * w:
		q = 1.0
		r.contact = Contact.PERFECT
	elif late <= tune.good * w:
		q = 0.95 - float(ground.get("fade", 0.33)) * (late - tune.perfect * w) / ((tune.good - tune.perfect) * w)
		r.contact = Contact.GOOD
	q *= 0.30 + 0.70 * suit
	if b["testing"]:
		q *= 0.90
	r.quality = q
	var spread := 2.0 + 3.0 * (1.0 - q)
	match stroke:
		Stroke.PUSH:
			r.speed = tune.push_v + tune.push_q * q
			r.rise = 3.0
		Stroke.NORMAL:
			r.speed = tune.normal_v + tune.normal_q * q + 3.0 * player.power
			r.rise = 5.0
			spread = 2.0 + 11.0 * (1.0 - q)
		Stroke.BIG:
			r.speed = tune.big_v + tune.big_q * q + 3.5 * player.power
			r.rise = 35.0
			spread = 4.0 + 16.0 * (1.0 - q)
	# The wrong shot for this ball, or a thick edge: little of the swing gets into the ball,
	# and a big swing sends it up instead of far. Grounds are more and more strict about it.
	var strict: float = ground.get("strict", 1.0)
	var wrong := strict * clampf((WRONG_BELOW - suit) / WRONG_BELOW, 0.0, 1.0)
	var thin := strict * (1.0 if r.contact == Contact.EDGE else 0.0)
	r.wrong = wrong
	r.speed *= (1.0 - WRONG_COST * wrong) * (1.0 - EDGE_COST * thin)
	# An old ball on a street doesn't jump off the bat like a new one in a stadium.
	r.speed *= ground.get("soft_big" if stroke == Stroke.BIG else "soft", 1.0)
	# No two hits are the same: a little nearer to the middle of the bat, a little further from it.
	r.speed *= 1.0 + float(ground.get("vary", 0.0)) * d.bell()
	spread *= 1.0 - 0.45 * player.placing
	# Early goes to the leg side, late to the off side.
	r.angle = DMath.wrap_deg(touch.angle + tune.turn * t + 0.5 * spread * d.bell())
	if stroke == Stroke.BIG:
		r.rise = minf(35.0 + 5.0 * (1.0 - q) * d.bell() + 20.0 * maxf(wrong, thin), 68.0)
	if r.contact == Contact.EDGE and d.chance(float(ground.get("hands", 1.0)) * (0.10 + 0.07 * minf(1.0, level + (0.5 if stroke == Stroke.BIG else 0.0)))):
		r.out = Out.CAUGHT_BEHIND
	return r


static func _missed(b: Dictionary, r: Dictionary, d: Dice) -> Dictionary:
	r.contact = Contact.MISSED
	if hits_stumps(b) and b["length"] != Length.SHORT and d.chance(0.75):
		r.out = Out.BOWLED
	return r


## The way of the ball after the bat, second by second, and what the fielders make of it.
## fielder is the place in `field`. One more is the bowler, two more the one behind the stumps.
## Returns {path, step, events, runs, four, six, out, fielder, gather_at, end_at, moves}
static func flight(b: Dictionary, r: Dictionary, field: Array, ground: Dictionary, tune: Dictionary = TUNING) -> Dictionary:
	var res := {"path": PackedFloat64Array(), "step": 1.0 / 60.0, "events": [], "runs": 0, "four": false, "six": false,
		"out": r.out, "fielder": -1, "gather_at": -1.0, "end_at": 1.0, "landed_at": -1.0, "rope_at": -1.0,
		"catch_chance": 0.0, "dropped": false, "carry": 0.0}
	if r.out == Out.BOWLED or r.out == Out.CAUGHT_BEHIND or r.speed <= 0.0:
		return res
	var d := Dice.new(Dice.mix(b["seed"], 31))
	var rope: float = ground.rope
	var x: float = b["to"][0]
	var y: float = b["to"][1]
	var z := 0.0
	var side := DMath.sin_deg(r.angle)
	var ahead := -DMath.cos_deg(r.angle)
	var flat: float = r.speed * DMath.cos_deg(r.rise)
	var up: float = r.speed * DMath.sin_deg(r.rise)
	var drag: float = tune.drag
	var rough: float = ground.get("rough", GRASS)
	var n := field.size()
	var fx := PackedFloat64Array()
	var fz := PackedFloat64Array()
	for f: Array in field:
		fx.append(f[1] * DMath.sin_deg(f[0]))
		fz.append(-f[1] * DMath.cos_deg(f[0]))
	# The bowler after his last step, and whoever stands behind the stumps. Both only reach slow balls.
	fx.append(0.45)
	fz.append(-ground.pitch + 2.2)
	fx.append(0.15)
	fz.append(3.4)
	var path: PackedFloat64Array = res.path
	var t := 0.0
	var tick := 0
	var landed := false
	var rolling := false
	var busy_until := 0.0
	var beaten: Array[int] = []
	while tick < 2400:
		if tick % 4 == 0:
			var free := maxf(0.0, t - FIELDER_WAIT)
			var can := REACH + FIELDER_SPEED * free * free / (free + FIELDER_PULL)
			path.append(x)
			path.append(y)
			path.append(z)
			# Who can be there?
			if t >= busy_until and y < 2.35 and (y < 1.2 or not landed):
				var who := -1
				var spare := -1.0
				var slow := flat < 13.0 and t > 0.25
				for i in n + 2 if slow else n:
					var dx := x - fx[i]
					var dz := z - fz[i]
					var need := sqrt(dx * dx + dz * dz)
					if need <= can and can - need > spare and not beaten.has(i):
						spare = can - need
						who = i
				if who >= 0:
					if not landed and t > 0.12:
						# A catch. Easy when the fielder had time, hard at full stretch or when the ball is fast.
						var speed := sqrt(flat * flat + up * up)
						var ease := clampf(spare / 4.0, 0.0, 1.0) * clampf(1.35 - speed / 40.0, 0.3, 1.0)
						var p: float = (0.58 + 0.35 * ease) * float(ground.get("hands", 1.0))      # kids drop many
						res.catch_chance = p
						res.fielder = who
						if d.chance(p):
							res.out = Out.CAUGHT
							res.gather_at = t
							res.events.append([t, "caught", who])
							break
						res.dropped = true
						res.events.append([t, "dropped", who])
						busy_until = t + 1.1
						flat *= 0.16
						up = 0.8
						landed = true
					elif spare < 0.9 and flat > 15.0 and d.chance(0.42):
						beaten.append(who)                # a fast ball past the dive
						res.events.append([t, "beaten", who])
					else:
						res.fielder = who
						res.gather_at = t
						res.events.append([t, "gathered", who])
						break
		# Over the rope?
		if sqrt(x * x + z * z) >= rope:
			res.rope_at = t
			if landed:
				res.four = true
				res.runs = 4
				res.events.append([t, "four", -1])
			else:
				res.six = true
				res.runs = 6
				res.events.append([t, "six", -1])
			break
		# Move.
		if rolling:
			flat = maxf(0.0, flat - rough * STEP)
			if flat <= 0.0 and tick % 4 == 0 and t > busy_until and n == 0:
				break
		else:
			var v := sqrt(flat * flat + up * up)
			flat -= drag * v * flat * STEP
			up -= (GRAVITY + drag * v * up) * STEP
			y += up * STEP
			if y <= BALL_R and up < 0.0:
				y = BALL_R
				if not landed:
					landed = true
					res.landed_at = t
					res.carry = sqrt(x * x + z * z)
				res.events.append([t, "bounce", -1])
				var hit := -up
				flat *= 1.0 - 0.28 * minf(1.0, hit / (flat + 0.1))
				up = hit * 0.46
				if up < 0.55:
					up = 0.0
					rolling = true
		x += side * flat * STEP
		z += ahead * flat * STEP
		tick += 1
		t = tick * STEP
	res.end_at = t
	# The batter's own runs: go as long as it is safe, never more than three.
	if res.out == Out.NO and not res.four and not res.six:
		var back := t + 0.55 + sqrt(x * x + (z - STUMPS_Z) * (z - STUMPS_Z)) / THROW_SPEED
		res.runs = clampi(int(floorf((back - GO - SPARE) / ground.run_s)), 0, 3)
		res.back_at = back
		res.fumble = FUMBLE * Dice.new(Dice.mix(b["seed"], 41)).unit()
		res.legs = []
		for i in res.runs:
			res.legs.append(GO + i * float(ground.run_s))
	return res


## One whole ball: strike, then flight.
static func play(b: Dictionary, touch: Dictionary, player: Dictionary, ground: Dictionary, field: Array, tune: Dictionary = TUNING) -> Dictionary:
	var r := strike(b, touch, player, ground, tune)
	r.merge(flight(b, r, field, ground, tune), true)
	r.shot = Shots.name_of(b, r.stroke, touch.angle)
	if r.six and ground.get("rule", "") == "roof":
		# The house rule of the street: over a roof is out.
		r.six = false
		r.runs = 0
		r.out = Out.OVER_ROOF
	return r


## When the next run would begin, if somebody calls for it `s` seconds after the hit.
static func next_leg(r: Dictionary, ground: Dictionary, s: float) -> float:
	var free: float = GO if r.legs.is_empty() else float(r.legs[-1]) + float(ground.run_s)
	return maxf(s, free)


## Can one more run be tried now, and how good is the chance? Below zero: no.
static func chance_of_one_more(r: Dictionary, ground: Dictionary, s := 0.0) -> float:
	if r.out != Out.NO or r.four or r.six or not r.has("back_at") or r.runs >= 3 or r.gather_at < 0.0:
		return -1.0
	var spare: float = r.back_at - next_leg(r, ground, s) - ground.run_s
	return clampf(1.0 + spare / FUMBLE, 0.0, 1.0)


## The batter calls for one more, `s` seconds after the hit. The throw is good or not, and that was decided with the ball.
static func one_more(_b: Dictionary, r: Dictionary, ground: Dictionary, s := 0.0) -> bool:
	var c := chance_of_one_more(r, ground, s)
	if c < 0.0:
		return false
	var start := next_leg(r, ground, s)
	r.legs.append(start)
	r.spare = r.back_at + r.fumble - start - float(ground.run_s)
	if c >= SURE or r.spare >= 0.0:
		r.spare = maxf(r.spare, 0.05)
		r.runs += 1
		return true
	r.out = Out.RUN_OUT
	return false
