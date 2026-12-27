extends RefCounted
## Plays every shot of the book in a real match: a ball that fits it, a flick that means it, and afterwards its replay.
## tests/glitch.gd measures it, tools/pictures.gd films it (what=each).

const SIZE := {0: 60.0, BallRule.Stroke.PUSH: 40.0, BallRule.Stroke.NORMAL: 80.0, BallRule.Stroke.BIG: 140.0}

var todo: Array = []                      # [name, variant, how many ms late]
var now_: Array = []
var o: OverPlay
var _given := -1
var _sent := -1.0
var _angle := 0.0
var _stroke := 0
var ball_clock := OS.get_cmdline_user_args().has("ball_clock=1")
var both := true                          # a long replay, as after a won match, or a short one
static var _known := {}


static func balls_for(ground: Dictionary, name_: String) -> Array:
	if _known.has(name_):
		return _known[name_]
	var out := []
	for stroke: int in [BallRule.Stroke.BLOCK, BallRule.Stroke.PUSH, BallRule.Stroke.NORMAL, BallRule.Stroke.BIG]:
		for kind: int in [BallRule.Kind.STRAIGHT, BallRule.Kind.YORKER]:
			for length in 3:
				if kind == BallRule.Kind.YORKER and length != BallRule.Length.FULL:
					continue
				for i in 9:
					var b := BallRule.make(ground, kind, length, -1.0 + i * 0.25, false, 40 + i)
					var a := Shots.way(name_)
					if Shots.name_of(b, stroke, a) != name_:
						continue
					var near := 180.0
					for side: float in BallRule.natural_sides(b, 0.0):
						near = minf(near, DMath.angle_between(a, side))
					if kind == BallRule.Kind.YORKER and name_ != "helicopter":
						continue
					out.append([near, b, stroke, a])
	out.sort_custom(func(p: Array, q: Array) -> bool: return p[0] < q[0])
	_known[name_] = out.slice(0, 8)
	return _known[name_]


func plan(names: Array, variants: int, late: Array) -> void:
	for n: String in names:
		for v in variants:
			todo.append([n, v, late[v % late.size()]])


## Once in every picture, before it is made. Returns false when everything was played.
func step(over: OverPlay) -> bool:
	o = over
	if o.state == OverPlay.State.WAIT and _given != o.get_instance_id() + o.balls_ever * 7919:
		if todo.is_empty():
			return false
		_given = o.get_instance_id() + o.balls_ever * 7919
		now_ = todo.pop_front()
		o.results.clear()
		var all := balls_for(o._ground, now_[0])
		if all.is_empty():
			print("NO BALL for ", now_[0])
			return true
		var c: Array = all[(int(now_[1]) * 3) % all.size()]
		o._ball = c[1]
		_stroke = c[2]
		_angle = c[3]
		o._bowl = Motion.of("bowl/%d" % o._ball["kind"])
	if o.state == OverPlay.State.FLIGHT and _sent != o._release:
		var ideal: float = o._release + o._ball["flight"] * 1000.0 - BallRule.LEAD_MS + float(now_[2])
		# Supplemental exact timings. Keep the original wall-clock sweep too.
		if ball_clock:
			ideal += o._held + o.fit.used()
			# A block starts on release. A flick starts 10 dp past the first
			# sample, since the initial 300 ms hold has expired from the trail.
			var ramp := 7.0 * 9.0
			ideal -= 2.0 if _stroke == BallRule.Stroke.BLOCK else ramp * Thumb.START_DP / (float(SIZE[_stroke]) - 10.0)
		if Clock.ms() >= ideal:
			_sent = o._release
			o.touch(0, ideal - 300.0, Vector2(300, 900))
			if _stroke == BallRule.Stroke.BLOCK:
				o.touch(0, ideal - 1.0, Vector2(300, 900))
				o.touch(1, ideal + 2.0, Vector2(300, 900))
				return true
			var a := deg_to_rad(_angle)
			var v := Vector2(sin(a) * o.view.hand, -cos(a)) * o.thumb.dp
			for k in 8:
				o.touch(2, ideal + k * 9.0, Vector2(300, 900) + v * lerpf(10.0, SIZE[_stroke], k / 7.0))
			o.touch(1, ideal + 80.0, Vector2(300, 900) + v * SIZE[_stroke])
	if o.state == OverPlay.State.CUT and o._replay < 0.0 and o._shot != null and not o._wants_replay:
		o._wants_replay = true
		o._film_this = not both
	return true
