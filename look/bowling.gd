class_name Bowling
## The run through the crease of a right-arm bowler (+z to the batter), built as the body does it: it runs in at an even speed, takes off
## from the left foot, lands side on, plants the front leg, and only then the shoulder brings a long arm over the top.
## Time 0 is the moment the ball leaves the hand.

const START := -0.56
const END := 0.95
const FROM := -2.55                    # where the hips are when it begins, before the line
const AFTER := 1.24                    # and where he comes to a stand
const ARM := 0.545                     # shoulder to wrist


## A smooth way through [time, value] pairs. The values are floats or places.
static func way(k: Array, t: float) -> Variant:
	var n := k.size()
	if t <= k[0][0]:
		return k[0][1]
	if t >= k[n - 1][0]:
		return k[n - 1][1]
	var i := 0
	while t > k[i + 1][0]:
		i += 1
	var a: Array = k[i]
	var b: Array = k[i + 1]
	var p: Array = k[maxi(i - 1, 0)]
	var q: Array = k[mini(i + 2, n - 1)]
	var dt: float = b[0] - a[0]
	var u: float = (t - a[0]) / dt
	var tp: float = p[0] - a[0] if i > 0 else -dt
	var tq: float = q[0] - a[0] if i + 2 < n else dt * 2.0
	if a[1] is Vector3:
		return (a[1] as Vector3).cubic_interpolate_in_time(b[1], p[1], q[1], u, dt, tp, tq)
	return cubic_interpolate_in_time(a[1], b[1], p[1], q[1], u, dt, tp, tq)


## A foot stands where it stands, and swings from there to the next place. `steps`: [from, to, place, toe] while it stands.
static func _foot(steps: Array, t: float, lift: Array) -> Array:
	for i in steps.size():
		var s: Array = steps[i]
		if t <= s[1]:
			if t >= s[0]:
				return [s[2], s[3]]
			if i == 0:
				return [s[2], s[3]]
			var was: Array = steps[i - 1]
			var u: float = (t - was[1]) / (s[0] - was[1])
			var e := u * u * u * (u * (u * 6.0 - 15.0) + 10.0)
			e = lerpf(u, e, 0.62)
			var p: Vector3 = (was[2] as Vector3).lerp(s[2], e)
			p.y += float(lift[i - 1]) * pow(sin(PI * pow(u, 0.85)), 1.25)
			# The toes leave last and come up before the foot lands.
			var toe: Vector3 = (was[3] as Vector3).lerp(s[3], smoothstep(0.25, 0.85, u))
			toe.y += -1.25 * sin(PI * minf(1.0, u * 1.5)) * minf(1.0, float(lift[i - 1]) * 4.0) + 0.42 * sin(PI * clampf((u - 0.60) / 0.40, 0.0, 1.0)) * minf(1.0, float(lift[i - 1]) * 4.0)
			return [p, toe]
	var last: Array = steps[-1]
	return [last[2], last[3]]


## kind: BallRule.Kind. What is coming can be seen: the arm goes wider or closer, the wrist turns, the last step is long or short.
static func action(kind: int) -> Strip:
	var spin: bool = kind in [BallRule.Kind.OFF_SPIN, BallRule.Kind.LEG_SPIN, BallRule.Kind.WRONG_ONE]
	var wide := 0.0                    # how round the arm comes: plus is away from the head
	match kind:
		BallRule.Kind.IN: wide = 1.0
		BallRule.Kind.AWAY: wide = -1.0
		BallRule.Kind.LEG_SPIN, BallRule.Kind.WRONG_ONE: wide = 0.8
		BallRule.Kind.OFF_SPIN: wide = -0.3
	var long := 1.02 if spin else 1.28             # the last step
	var lean := 0.36 - 0.10 * maxf(0.0, wide)
	var early := 0.045 if kind == BallRule.Kind.SLOWER else 0.0
	# Every ball has its own body. A batter who looks closely can read it, as in real cricket: how high he jumps, how far he turns his side to
	# you, how far he leans back, and whether he falls over his front leg or stays behind it.
	var jump := 0.0                    # higher in the air before the last two steps
	var side := 1.0                    # how far the chest turns away
	var back := 0.0                    # he leans back before the arm comes
	var fall := 1.0                    # how far he goes down behind the ball
	var drop := 0.0                    # the hips lower at the release
	var lead := Vector3()              # where the front arm goes
	match kind:
		BallRule.Kind.IN:
			side = 0.45
			lean = 0.12
			lead = Vector3(0.24, -0.16, -0.04)
		BallRule.Kind.AWAY:
			side = 1.34
			lean = 0.50
			lead = Vector3(-0.06, 0.05, 0.02)
		BallRule.Kind.SLOWER:
			side = 0.74
			fall = 0.42
			back = 0.09
			lead = Vector3(0.08, -0.34, -0.06)
		BallRule.Kind.YORKER:
			fall = 1.42
			drop = 0.060
			back = -0.12
			lead = Vector3(0.0, 0.07, 0.08)
		BallRule.Kind.SHORT:
			jump = 0.075
			back = 0.27
			fall = 1.20
			lead = Vector3(0.06, 0.13, -0.10)
		BallRule.Kind.OFF_SPIN:
			jump = -0.030
			side = 0.70
			fall = 0.45
			lead = Vector3(0.14, 0.06, 0.0)
		BallRule.Kind.LEG_SPIN:
			jump = -0.045
			side = 1.30
			fall = 0.35
			lean = 0.08
			lead = Vector3(0.22, -0.14, 0.0)
		BallRule.Kind.WRONG_ONE:
			jump = -0.045
			side = 1.05
			fall = 0.60
			lean = 0.56
			lead = Vector3(-0.04, 0.10, 0.0)
		BallRule.Kind.KNUCKLE:
			side = 0.88
			fall = 0.72
			back = -0.05
			lead = Vector3(0.18, -0.42, -0.08)
	var hips := [[-0.56, -2.55], [-0.46, -2.085], [-0.36, -1.62], [-0.27, -1.20], [-0.18, -0.80], [-0.10, -0.47], [-0.05, -0.305], [0.0, -0.165], [0.06, -0.005], [0.13, 0.175],
		[0.25, 0.46], [0.42, 0.80], [0.60, 1.045], [0.78, 1.165], [0.95, AFTER - 0.06]]
	var high := [[-0.56, 0.845], [-0.46, 0.838], [-0.36, 0.862 + jump * 0.45], [-0.31, 0.880 + jump * 0.8], [-0.25, 0.862 + jump * 0.8], [-0.17, 0.815 + jump * 0.25], [-0.10, 0.795], [-0.05, 0.822 - drop * 0.5], [0.0, 0.853 - drop], [0.06, 0.858 - drop], [0.13, 0.835],
		[0.25, 0.79], [0.42, 0.80], [0.60, 0.805], [0.78, 0.755], [0.95, 0.70]]
	var turn := [[-0.56, -0.12], [-0.42, -0.30], [-0.27, -0.88 * (0.5 + 0.5 * side)], [-0.16, -0.82 * (0.5 + 0.5 * side)], [-0.10, -0.52], [-0.04, -0.12], [0.0, 0.10], [0.08, 0.40], [0.18, 0.52], [0.34, 0.32], [0.55, 0.06], [0.95, 0.0]]
	var chest := [[-0.56, 0.24], [-0.42, -0.20], [-0.27, -1.02 * side], [-0.17, -1.10 * side], [-0.10, -0.92 * side], [-0.05, -0.45 * side], [0.0, 0.08], [0.07, 0.58], [0.16, 0.74], [0.32, 0.46], [0.55, 0.10], [0.95, 0.0]]
	var bend := back
	var bow := [[-0.56, 0.24], [-0.42, 0.10], [-0.27, -0.16 - bend], [-0.16, -0.24 - bend], [-0.10, -0.20 - bend], [-0.04, 0.02], [0.0, 0.20], [0.07, 0.52 * fall], [0.16, 0.80 * fall], [0.28, 0.82 * fall], [0.50, 0.50], [0.75, 0.62], [0.95, 0.78]]
	var tilt := [[-0.56, 0.0], [-0.30, 0.10], [-0.16, 0.13], [-0.08, -0.05], [0.0, -lean], [0.06, -lean * 0.85], [0.16, -0.12], [0.32, 0.0], [0.95, 0.0]]
	# The bowling arm. 0 is straight up, 90 to the batter, and it goes round backwards: down past the hip, up behind him, over.
	var arm := [[-0.42, 78.0], [-0.33, 104.0], [-0.25, 146.0], [-0.18, 200.0], [-0.12, 250.0], [-0.07, 294.0 + 300.0 * early], [-0.03, 334.0 + 250.0 * early], [0.0, 366.0], [0.04, 418.0], [0.085, 470.0], [0.14, 508.0], [0.22, 530.0]]
	var reach := [[-0.42, 0.30], [-0.33, 0.34], [-0.25, 0.46], [-0.18, ARM * 1.03], [-0.10, ARM * 1.06], [0.05, ARM * 1.06], [0.10, ARM * 0.99], [0.16, ARM * 0.90], [0.24, ARM * 0.82]]
	var out := [[-0.42, -0.30], [-0.34, 0.34], [-0.26, 0.62], [-0.20, 0.40], [-0.15, 0.14 + 0.08 * wide], [-0.05, 0.10 + 0.20 * wide], [0.0, 0.12 + 0.24 * wide], [0.05, 0.02 + 0.14 * wide], [0.12, -0.42], [0.22, -0.72]]
	var fly: float = 0.10 if kind == BallRule.Kind.SHORT else 0.0
	var front := [[-0.42, Vector3(0.10, 0.44, 0.34)], [-0.33, Vector3(0.10, 0.72 + fly, 0.42)], [-0.25, Vector3(0.09, 0.92 + fly, 0.46)], [-0.16, Vector3(0.10, 0.93 + fly, 0.48)], [-0.11, Vector3(0.14, 0.80, 0.50)], [-0.05, Vector3(0.26, 0.42, 0.34)],
		[0.0, Vector3(0.31, 0.16, 0.05)], [0.08, Vector3(0.35, 0.20, -0.20)], [0.18, Vector3(0.40, 0.32, -0.26)], [0.32, Vector3(0.40, 0.24, 0.0)], [0.55, Vector3(0.34, 0.12, 0.22)]]
	for q: Array in front.slice(1, 5):
		q[1] += lead
	var y := 0.075
	var left := [[-0.47, -0.36, Vector3(0.05, y, -1.75), Vector3(0.05, 0, 1)], [-0.085, 0.13, Vector3(0.06, y, 0.0), Vector3(0.06, 0, 1)], [0.42, 0.70, Vector3(0.20, y, 1.12), Vector3(0.2, 0, 1)], [0.92, 2.0, Vector3(0.24, y, AFTER + 0.02), Vector3(0.35, 0, 1)]]
	var right := [[-0.83, -0.68, Vector3(-0.07, y, -3.46), Vector3(0, 0, 1)], [-0.27, -0.17, Vector3(-0.09, y, -long), Vector3(-1, 0, 0.35)], [0.235, 0.45, Vector3(-0.07, y, 0.66), Vector3(0.05, 0, 1)], [0.70, 2.0, Vector3(-0.24, y, AFTER - 0.02), Vector3(-0.35, 0, 1)]]
	var run_ := Moves.run(0.12, Moves.RUN_IN)
	var ready := Moves.ready_to_field()
	var s := Strip.new()
	var n := roundi((END - START) * 60.0)
	for i in n + 1:
		var t := lerpf(START, END, float(i) / n)
		var p := Pose.new()
		var z: float = way(hips, t)
		p.hips = Vector3(way([[-0.56, 0.0], [-0.27, -0.02], [0.0, 0.02], [0.25, 0.08], [0.55, 0.06], [0.95, 0.0]], t), way(high, t), z)
		p.hips_turn = Vector3(way([[-0.56, 0.12], [-0.27, -0.03], [-0.10, -0.05], [0.0, 0.10], [0.14, 0.34], [0.30, 0.36], [0.55, 0.20], [0.95, 0.45]], t), way(turn, t), 0.0)
		p.chest_turn = Vector3(way(bow, t), way(chest, t), way(tilt, t))
		p.look = Vector3(0, 1.4 if kind != BallRule.Kind.YORKER else 0.25, 14)
		p.head_tilt = way([[-0.2, 0.0], [0.0, -0.16], [0.2, -0.04], [0.5, 0.0]], t)
		var fl := _foot(left, t, [0.24, 0.30, 0.05])
		var fr := _foot(right, t, [0.44, 0.24, 0.10])
		p.foot_l = fl[0]
		p.toe_l = fl[1]
		p.foot_r = fr[0]
		p.toe_r = fr[1]
		p.knee_l = Vector3(0.10, 0.0, 1.0)
		p.knee_r = Vector3(lerpf(-0.15, -0.75, smoothstep(-0.38, -0.28, t) * (1.0 - smoothstep(-0.12, 0.02, t))), 0, 1)
		# The arms hang on the shoulders, so their way is told from there.
		var c := Basis.from_euler(p.chest_turn, EULER_ORDER_YXZ)
		var h := Basis.from_euler(p.hips_turn, EULER_ORDER_YXZ)
		var root := p.hips + h.slerp(c, 0.5).orthonormalized() * Vector3(0, 0.37, -0.01)
		var sr := root + c * Vector3(-0.185, 0.09, 0)
		var a := deg_to_rad(way(arm, t))
		var o: float = way(out, t)
		p.hand_r = sr + Vector3(-sin(o), cos(a) * cos(o), sin(a) * cos(o)) * float(way(reach, t))
		p.reach_r = smoothstep(-0.10, -0.02, t) * (1.0 - smoothstep(0.03, 0.14, t))
		p.elbow_r = Vector3(-1.0, 0.25, -0.35).lerp(Vector3(-0.8, -0.3, -0.7), smoothstep(0.03, 0.25, t))
		p.hand_l = Vector3(0, p.hips.y, z) + (way(front, t) as Vector3)
		p.elbow_l = Vector3(0.7, -0.35, 0.3).lerp(Vector3(0.6, 0.0, -1.0), smoothstep(-0.12, 0.0, t))
		p.fist = 0.2
		_wrist(p, kind, t)
		# He comes out of the run, and he ends as somebody who fields.
		var from := smoothstep(-0.56, -0.40, t)
		if from < 1.0:
			var r0 := run_.copy()
			for k in ["hand_l", "hand_r", "foot_l", "foot_r"]:
				r0.set(k, (r0.get(k) as Vector3) + Vector3(0, 0, z))
			for k in ["hand_l", "hand_r", "elbow_l", "elbow_r", "knee_l", "knee_r"]:
				p.set(k, (r0.get(k) as Vector3).lerp(p.get(k), from))
			for k in ["foot_l", "toe_l"]:
				p.set(k, (r0.get(k) as Vector3).lerp(p.get(k), smoothstep(-0.56, -0.47, t)))
			for k in ["foot_r", "toe_r"]:
				p.set(k, (r0.get(k) as Vector3).lerp(p.get(k), from))
			p.fist = lerpf(run_.fist, p.fist, from)
		var to := smoothstep(0.30, 0.92, t)
		if to > 0.0:
			for k in ["hand_l", "hand_r"]:
				p.set(k, (p.get(k) as Vector3).lerp((ready.get(k) as Vector3) + Vector3(0, 0, z + 0.06), to))
			for k in ["elbow_l", "elbow_r", "knee_l", "knee_r", "look"]:
				p.set(k, (p.get(k) as Vector3).lerp(ready.get(k), to))
			p.hips_turn = p.hips_turn.lerp(ready.hips_turn, smoothstep(0.55, 0.95, t))
			p.fist = lerpf(p.fist, ready.fist, to)
		s.key(t, p)
	return s


## Where the back of the hand looks. That is the last sign before the ball is in the air.
static func _wrist(p: Pose, kind: int, t: float) -> void:
	var k := smoothstep(-0.22, -0.10, t) * (1.0 - smoothstep(0.06, 0.16, t))
	if k <= 0.0:
		return
	var g := Vector3(0, 0, 1)                                      # straight behind the ball
	match kind:
		BallRule.Kind.IN: g = Vector3(0.45, 0, 1)
		BallRule.Kind.AWAY: g = Vector3(-0.45, 0, 1)
		BallRule.Kind.SLOWER: g = Vector3(1.0, 0, 0.2)               # the edge of the hand first
		BallRule.Kind.OFF_SPIN: g = Vector3(0.9, 0, 0.55).lerp(Vector3(-0.5, 0, 0.9), smoothstep(-0.05, 0.05, t))
		BallRule.Kind.LEG_SPIN: g = Vector3(-0.9, 0, 0.5).lerp(Vector3(-0.2, 0, 1.0), smoothstep(-0.05, 0.05, t))
		BallRule.Kind.WRONG_ONE: g = Vector3(-0.8, 0, -0.6)
		BallRule.Kind.KNUCKLE:
			p.fist = lerpf(p.fist, 0.55, k)
	p.grip_r = g.normalized() * k
