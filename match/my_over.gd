class_name MyOver
extends RefCounted
## You bowl. The same street and the same rules as when you bat, only the other way round: your thumb chooses the place and lets the ball
## go, and a boy of the other side has the bat. It sits on an OverPlay and takes the places in it where a bowler decides something.

const BALLS := 6
const OUTS := 2

var o: OverPlay
var way: int = BowlRule.Way.FAST
var aim := Vector2(0.12, 4.9)
var goes := false                         # he has let go of the place: the run begins
var late := INF                           # ms after the top of the arm at which he tapped
var said := ""                            # what the release was like
var said_at := -1.0
var balls: Array = []                     # what he has bowled
var skill := 0.45
var mood := 0.45
var auto := false                         # pictures and tests bowl by themselves
var _bats: Array[String] = ["neel", "small"]
var _was_player := {}
var _was_fit: Fit
var _answer := {}
var _from := Vector2()
var _base := Vector2()
var _drags := false
var _n := 0
var _turned := false                      # the eye has gone to the other end


func _init(over: OverPlay, bats: Array[String], how_good := 0.45) -> void:
	o = over
	_bats = bats
	skill = how_good


## In front of the first ball. The street changes sides.
func begin() -> void:
	_was_player = o.player
	_was_fit = o.fit
	o.player = {"timing": 0.0, "power": 0.0, "placing": 0.0}
	o.fit = Fit.new()
	o.mine = self
	o.drill = {"kind": "mine", "balls": BALLS, "points": 0}
	o.view.cast_mine(_bats)


func end() -> void:
	o.mine = null
	o.player = _was_player
	o.fit = _was_fit
	o.end_drill()
	o.view.who_bats("you")


func ground() -> Dictionary:
	var g: Dictionary = BallRule.GROUNDS.street.duplicate()
	g.flight_ms = 1150.0
	g.ease = 1.0
	g.soft = 1.0
	g.soft_big = 0.9
	g.hands = 9.0                          # whoever gets there has a hand on it. The rest is up to your thumb
	return g


## The ball as it would be if nothing went wrong. It is only a plan until it leaves the hand.
func plan(seed_value: int) -> Dictionary:
	goes = false
	late = INF
	said = ""
	_answer = {}
	_turned = false
	_caught = 9.0
	_judged = false
	_n = seed_value
	return BowlRule.ball(ground(), way, aim, 0.0, _n)


## The top of the arm.
func lets_go() -> Dictionary:
	if auto:
		late = 10.0
		_says("release_clean")
	var b := BowlRule.ball(ground(), way, aim, late, _n)
	mood = clampf(0.40 + 0.06 * balls.size() - 0.10 * o.outs(), 0.2, 0.8)
	_answer = BowlRule.answer(b, balls, mood, skill)
	balls.append(b)
	if late == INF:
		_says("release_none")
	return b


func _says(key: String) -> void:
	said = key
	said_at = o._seen_ms


## A finger on the glass, in pixels.
func touch(kind: int, at_ms: float, p: Vector2) -> void:
	match o.state:
		OverPlay.State.WAIT:
			if kind == 0:
				_drags = true
				_from = p
				_base = aim
			elif kind == 2 and _drags:
				var by := (p - _from) / o.thumb.dp
				aim = Vector2(clampf(_base.x + by.x * 0.0052 * o.view.hand * -1.0, -BowlRule.SIDE, BowlRule.SIDE), clampf(_base.y + by.y * 0.024, BowlRule.NEAR, BowlRule.FAR))
			elif kind == 1 and _drags:
				_drags = false
				if o._since() > 0.25:
					goes = true
		OverPlay.State.RUN_UP:
			if kind == 0 and late == INF:
				late = at_ms - o._release
				if late < -520.0:
					late = INF                       # much too early: that was not meant
					return
				o.sounds.play("tap", -4.0)
				Phone.tick(1)
				_says("release_clean" if BowlRule.miss(late) == 0.0 else "release_early" if late < 0.0 else "release_late")


## Just after the arm was on top a tap still counts: a thumb is never earlier than the eye.
func still(t: float) -> bool:
	return late == INF and t < 0.055 and not auto


# ---- the catch. A friend runs under the ball, and you close his hands.

var _caught := 9.0                        # seconds between the tap and the ball in his hands
var _judged := false


## Seconds until the ball is in his hands, or INF when nobody can catch this one.
func catch_in() -> float:
	if _judged or o.state != OverPlay.State.AFTER or o._result.get("out", 0) != BallRule.Out.CAUGHT:
		return INF
	return float(o._result.gather_at) - (o._t(o._seen_ms) - o._contact)


func tap_catch(at_ms: float) -> void:
	var early := float(o._result.gather_at) - (o._t(at_ms) - o._contact)
	if absf(_caught) < 8.0 or early > 0.60:
		return                                # one try, but a tap long before it was not meant
	_caught = early
	o.sounds.play("tap", -4.0)
	Phone.tick(1)


## How late or early he may be: more time for an easy one.
func catch_window() -> float:
	return 0.10 + 0.10 * clampf(float(o._result.get("catch_chance", 9.0)) / 9.0 - 0.55, 0.0, 0.40) / 0.40


## Just after the ball is there it is clear who was in time.
func judge_catch(s: float) -> void:
	if _judged or o._result.get("out", 0) != BallRule.Out.CAUGHT or s < float(o._result.gather_at) + 0.07:
		return
	_judged = true
	if auto or absf(_caught) <= catch_window():
		_says("catch_clean" if absf(_caught) < 0.05 else "catch_held")
		return
	_says("catch_none" if absf(_caught) > 8.0 else "catch_early" if _caught > 0.0 else "catch_late")
	o._drops()


## The batter, once in every picture while the ball flies.
func batter(now: float) -> void:
	if o._swing or _answer.is_empty() or int(_answer.stroke) == BallRule.Stroke.NONE:
		return
	if o._rel(now) >= float(_answer.start_ms):
		o._begin_swing(o._release + o._held + float(_answer.start_ms))
		o._decide({"stroke": _answer.stroke, "angle": float(_answer.angle) * o.view.hand, "size": 90.0})


func by_itself() -> void:
	if auto and o.state == OverPlay.State.WAIT and o._since() > 0.6 and not goes:
		way = [0, 1, 0, 2, 0, 1][balls.size() % 6]
		aim = [Vector2(0.1, 4.9), Vector2(0.2, 4.4), Vector2(0.05, 1.4), Vector2(0.35, 4.8), Vector2(-0.1, 6.8), Vector2(0.0, 5.0)][balls.size() % 6]
		goes = true


## Where the eye is while he bowls: behind him and a little beside him, and nearer to the batter as soon as the ball is gone.
func eye(t: float) -> Array:
	# All of him from the first step on, with the ball in his hand on the free side of his body.
	var k := smoothstep(0.0, 0.75, t)
	var back := smoothstep(-0.9, -0.1, t)
	var side := o.view.hand
	var him := o.view.bowler
	var there := him.position.z + (him.shown().hips.z if t > -0.6 and t < 0.95 else 0.0)
	if o.state == OverPlay.State.WAIT:
		there = o.his_mark()
	return [Vector3(0.02 * side, lerpf(2.42, 2.12, back), lerpf(there - 6.1, lerpf(-20.6, -18.2, k), back)), Vector3(0.10 * side, lerpf(0.56, 0.70, k), -2.0), lerpf(27.0, 20.0, k)]


## After the hit. A ball to the side or behind is followed from here. A straight one flies over us: then the other end sees it better.
func follows(ball: Vector3, s: float, dt: float) -> bool:
	if _turned:
		return false
	var straight: bool = absf(DMath.wrap_deg(float(o._result.angle))) < 62.0 and o._result.contact != BallRule.Contact.MISSED and o._result.contact != BallRule.Contact.LEFT and int(o._result.stroke) > BallRule.Stroke.PUSH
	if straight and s > 0.26:
		_turned = true
		o.cut_at = Engine.get_process_frames()
		o._settle_camera()
		return false
	var h := eye(9.0)
	var far := Vector2(ball.x, ball.z).length()
	if s < 0.14:
		o._glide(h[0], h[1], h[2], 0.4, 0.4, dt)
		return true
	var up := smoothstep(0.14, 1.3, s)
	o._glide(Vector3(h[0].x - ball.x * 0.10, lerpf(2.25, 5.2, smoothstep(0.10, 0.75, s)), lerpf(-18.4, -17.0, up)), Vector3(ball.x, maxf(0.5, ball.y * 0.85), ball.z), lerpf(26.0, 21.0, clampf(far / 34.0, 0.0, 1.0)), 0.75, 0.32, dt)
	return true


## What the others have now.
func gave() -> int:
	return o.total()
