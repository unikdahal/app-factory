class_name BowlRule
## The rules for the balls you bowl yourself: where the ball pitches, how clean it leaves the hand, and what the batter makes of it.
## As in BallRule nothing here knows the picture. The batter plays by the same rules as you do, he only has a computer's thumb.

enum Way { FAST, SLOW, TURN, TURN_AWAY }

## Where one may aim: metres in front of the bat, nearest and farthest, and metres to each side.
const NEAR := 1.0
const FAR := 7.4
const SIDE := 0.62
## How exact the tap has to be when the arm is on top, in ms.
const CLEAN_MS := 45.0
const FAIR_MS := 130.0
const PAR := 10                           # what an over like this costs on a normal day


## 0 is a perfect release, 1 a bad one. Nobody tapped: `late_ms` is INF.
static func miss(late_ms: float) -> float:
	var t := absf(late_ms)
	if t <= CLEAN_MS:
		return 0.0
	if t <= FAIR_MS:
		return lerpf(0.12, 0.45, (t - CLEAN_MS) / (FAIR_MS - CLEAN_MS))
	return clampf(0.45 + (t - FAIR_MS) / 420.0, 0.45, 1.0) if t < 9000.0 else 0.55


static func kind_of(way: int) -> int:
	return [BallRule.Kind.STRAIGHT, BallRule.Kind.SLOWER, BallRule.Kind.OFF_SPIN, BallRule.Kind.LEG_SPIN][way]


## `aim`: x metres to the off side, y metres in front of the bat, both where the ball touches the ground.
static func ball(ground: Dictionary, way: int, aim: Vector2, late_ms: float, ball_seed: int) -> Dictionary:
	var d := Dice.new(Dice.mix(ball_seed, 31))
	var off := miss(late_ms)
	var at := Vector2(aim.x + d.bell() * (0.05 + 0.34 * off), aim.y + d.bell() * (0.20 + 1.9 * off))
	at.y = clampf(at.y, 0.9, 7.8)
	var kind := kind_of(way)
	var length := BallRule.Length.FULL if at.y < 4.3 else BallRule.Length.GOOD if at.y < 5.9 else BallRule.Length.SHORT
	if at.y < 1.9 and way == Way.FAST:
		kind = BallRule.Kind.YORKER
	var b := BallRule.make(ground, kind, length, 0.0, false, ball_seed)
	var far := (at.y - NEAR) / (FAR - NEAR)
	var pitch: float = ground.pitch
	b.flight *= [0.92, 1.10, 1.06, 1.06][way] * (0.97 if off == 0.0 else 1.0)
	b.bounce_at = b.flight * lerpf(0.72, 0.545, far)
	var q := at.y / pitch * 0.6
	var end_x: float = (at.x + float(b.bend) * 0.28 + float(b.turn) - float(b.from[0]) * q) / (1.0 - q)
	end_x = clampf(end_x, -0.95, 1.05)
	b.bounce = [at.x, BallRule.BALL_R, -at.y]
	b.to = [end_x, lerpf(0.14, 1.28, clampf(far, 0.0, 1.0)), 0.0]
	b.line = (end_x - 0.06) / 0.36
	b.testing = BallRule.hits_stumps(b)
	b.sharp = 1.0 - off
	return b


## What the batter does with it. `before`: the balls he has seen from you, `mood` 0 careful to 1 wild, `skill` 0 to 1.
static func answer(b: Dictionary, before: Array, mood: float, skill: float) -> Dictionary:
	var d := Dice.new(Dice.mix(b["seed"], 41))
	var ideal: float = b["flight"] * 1000.0 - BallRule.LEAD_MS
	if BallRule.is_wide(b) and not d.chance(0.25):
		return {"stroke": BallRule.Stroke.NONE, "angle": 0.0, "start_ms": ideal}
	var spread := lerpf(74.0, 46.0, skill)
	var eye := lerpf(34.0, 20.0, skill)
	var bias := 0.0
	var big := lerpf(0.10, 0.50, mood)
	var block := lerpf(0.26, 0.04, mood)
	spread *= 1.0 + 0.22 * float(b.get("sharp", 0.5))
	if b["kind"] == BallRule.Kind.YORKER:
		# On his toes. Hard to get under it, easy to get out.
		spread *= 1.45
		big *= 0.35
		block += 0.22
	elif b["length"] == BallRule.Length.FULL:
		spread *= 0.88
		big += 0.08
	elif b["length"] == BallRule.Length.GOOD:
		spread *= 1.16
		block += 0.08
	if float(b["turn"]) != 0.0:
		eye += 16.0
		spread *= 1.08
	if not before.is_empty():
		var last: Dictionary = before[-1]
		# Another pace than the last time: he is too early or too late.
		bias = clampf((float(last.flight) - float(b.flight)) * 1000.0 * lerpf(0.34, 0.20, skill), -70.0, 70.0)
		var same := 0
		for o: Dictionary in before.slice(-2):
			same += int(absf(float(o.bounce[2]) - float(b.bounce[2])) < 0.9 and absf(float(o.flight) - float(b.flight)) < 0.05)
		if same >= 1:
			# The same again: he has been waiting for it.
			spread *= 0.80 if same == 1 else 0.62
			big += 0.10 * same
	var sides := BallRule.natural_sides(b)
	var aim: float = sides[d.pick(sides.size())] + eye * d.bell()
	var stroke := BallRule.Stroke.NORMAL
	var roll := d.unit()
	if roll < big:
		stroke = BallRule.Stroke.BIG
	elif roll < big + block:
		stroke = BallRule.Stroke.BLOCK
	elif roll < big + block + 0.18:
		stroke = BallRule.Stroke.PUSH
	return {"stroke": stroke, "angle": DMath.wrap_deg(aim), "start_ms": ideal + bias + spread * d.bell()}


## What the chase becomes: every run more than usual is a run more to get, but never more than four.
static func new_need(need: int, gave: int) -> int:
	return need + clampi(gave - PAR, -4, 4)
