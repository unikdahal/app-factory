class_name Moves
## All movements as key poses. Batting space: +x to the bowler, +z to the off side, y up.
## The batter is right handed here. A left hander is the mirrored pose.



# ---------------------------------------------------------------- batting

## Side on. The feet stand as wide as the shoulders, both sets of toes point to the off side. Knees soft, weight on the balls of the feet,
## the back straight and leaning a little from the hips, the head over the toes, the eyes level. The arms hang down without any effort:
## the top hand rests at the inside of the front thigh, and the bat stands behind the small toe of the back foot.
## `tap`: 0 the bat rests, 1 its toe is lifted off the ground.
static func stance(breath := 0.0, tap := 0.0) -> Pose:
	var p := Pose.new()
	p.hips = Vector3(-0.005, 0.815 + breath * 0.005, -0.600)
	p.hips_turn = Vector3(0.30, 0.06, 0.0)
	p.chest_turn = Vector3(0.43 - breath * 0.012, 0.14, -0.03)
	p.look = Vector3(15, 1.55, 0.2)
	p.foot_l = Vector3(0.215, 0.075, -0.52)
	p.foot_r = Vector3(-0.215, 0.075, -0.52)
	p.toe_l = Vector3(0.24, 0, 1)
	p.toe_r = Vector3(-0.03, 0, 1)
	p.knee_l = Vector3(0.24, 0, 1)
	p.knee_r = Vector3(-0.10, 0, 1)
	p.bat_at = Vector3(0.060 - 0.02 * tap, 0.795 + breath * 0.004, -0.330)
	p.bat_down = Vector3(-0.31 - 0.16 * tap, -0.76 + 0.05 * tap, 0.045).normalized()
	p.bat_face = Vector3(1, -0.2, 0.12)
	p.elbow_l = Vector3(0.75, -0.30, 0.30)
	p.elbow_r = Vector3(-0.75, -0.30, -0.45)
	p.reach_l = 0.3
	p.reach_r = 0.1
	return p


## The bowler comes: the hands go up beside the back hip, close to the body, and the wrists cock the bat. It points over the slips with its
## face open to the off side. The front elbow stays relaxed, the front shoulder and the chin point to the bowler.
static func ready(breath := 0.0) -> Pose:
	var p := stance(breath)
	p.hips = Vector3(-0.035, 0.800 + breath * 0.005, -0.600)
	p.hips_turn = Vector3(0.28, 0.0, 0.0)
	p.chest_turn = Vector3(0.36, -0.10 + breath * 0.012, -0.04)
	p.bat_at = Vector3(-0.130, 0.985 + breath * 0.008, -0.300)
	p.bat_down = Vector3(-0.60, 0.74, 0.26).normalized()
	p.bat_face = Vector3(0.05, -0.40, 1.0)
	p.elbow_l = Vector3(0.62, -0.75, 0.55)
	p.elbow_r = Vector3(-0.70, -0.62, -0.60)
	p.reach_l = 0.6
	p.reach_r = 0.1
	p.loose = 0.6
	return p


## Before the shot the feet already go where the ball will be: forward to a full ball, back to a short one.
static func set_feet(length: int, ball_z: float) -> Pose:
	var p := ready(1.0)
	# He makes room for a ball on his legs, and goes over to one that is wide.
	var over_ := clampf(ball_z - 0.05, -0.45, 0.40) * 0.42
	p.hips.z += over_
	p.foot_l.z += over_
	p.foot_r.z += over_ * 0.8
	p.bat_at.z += over_
	if length == BallRule.Length.SHORT:
		# Back and across, tall on the back foot, the hands go up with the ball.
		p.hips += Vector3(-0.20, 0.045, 0.04)
		p.hips_turn = Vector3(0.24, 0.02, 0.0)
		p.chest_turn = Vector3(0.34, -0.04, 0.02)
		p.foot_r = Vector3(-0.45, 0.075, -0.45 + over_)
		p.foot_l = Vector3(-0.05, 0.10, -0.53 + over_)
		p.toe_l = Vector3(0.25, -0.35, 1)
		p.bat_at += Vector3(-0.17, 0.10, 0.04)
	else:
		var step := 0.60 if length == BallRule.Length.FULL else 0.46
		# A long step to the ball: the head and the front shoulder lead, the front knee bends, the back heel comes up.
		p.hips += Vector3(0.22, -0.075, 0.04)
		p.hips_turn = Vector3(0.30, 0.10, 0.0)
		p.foot_l = Vector3(step, 0.10, clampf(ball_z - 0.30, -0.72, -0.12))
		p.toe_l = Vector3(0.75, 0.12, 0.7)
		p.toe_r = Vector3(0.10, -0.18, 1)
		p.foot_r.y = 0.09
		p.knee_l = Vector3(1.0, 0, 0.6)
		p.chest_turn = Vector3(0.44, 0.02, -0.10)
		p.bat_at += Vector3(0.11, 0.01, 0.10)
		p.elbow_l = Vector3(0.5, -0.5, 0.9)
	return p


# ---------------------------------------------------------------- running, for everyone

## Where one foot goes in one round of running, from the moment it touches the ground: place in the round, z, y, how the shoe points.
## It lands a little in front of the hips, rolls off far behind them, the heel comes up to the seat, the knee drives forward.
const SPRINT := [[0.0, 0.36, 0.075, 0.16], [0.115, -0.08, 0.075, 0.0], [0.25, -0.60, 0.165, -1.0], [0.38, -0.68, 0.42, -2.2], [0.52, -0.32, 0.58, -1.6], [0.68, 0.18, 0.47, -0.45], [0.86, 0.52, 0.26, 0.12]]
const JOG := [[0.0, 0.22, 0.075, 0.14], [0.165, -0.09, 0.075, 0.0], [0.34, -0.42, 0.145, -0.8], [0.47, -0.42, 0.25, -1.3], [0.60, -0.17, 0.29, -0.9], [0.76, 0.14, 0.22, -0.25], [0.89, 0.30, 0.13, 0.12]]


## How many metres of ground one round of running covers at this speed. Whoever moves a runner by `v` metres a second lets `phase` go up by
## v / stride(v) a second. Then his feet stand still on the ground while they carry him.
static func stride(speed: float) -> float:
	var k := clampf(speed / 6.5, 0.0, 1.0)
	return lerpf(0.31 / 0.165, 0.44 / 0.115, smoothstep(0.30, 0.90, k)) * maxf(minf(1.0, k / 0.35), 0.12)


static func _step(path: Array, u: float) -> Vector3:
	var n := path.size()
	u = fposmod(u, 1.0)
	var i := n - 1
	while i > 0 and u < path[i][0]:
		i -= 1
	var a: Array = path[i]
	var b: Array = path[(i + 1) % n]
	var pre: Array = path[(i - 1 + n) % n]
	var post: Array = path[(i + 2) % n]
	var ta: float = a[0]
	var tb: float = b[0] + (1.0 if i + 1 >= n else 0.0) - ta
	var tp: float = pre[0] - (1.0 if i == 0 else 0.0) - ta
	var tq: float = post[0] + (1.0 if i + 2 >= n else 0.0) - ta
	var k := (u - ta) / tb
	return Vector3(a[1], a[2], a[3]).cubic_interpolate_in_time(Vector3(b[1], b[2], b[3]), Vector3(pre[1], pre[2], pre[3]), Vector3(post[1], post[2], post[3]), k, tb, tp, tq)


## A running body. `phase` goes up by 1 for each two steps, `speed` in m/s.
static func run(phase: float, speed: float, lean := 0.0) -> Pose:
	var p := Pose.new()
	var k := clampf(speed / 6.5, 0.0, 1.0)
	var fast := smoothstep(0.30, 0.90, k)
	var small := minf(1.0, k / 0.35)                       # below a jog the steps get shorter and lower
	var w := phase * TAU
	# Lowest when a foot takes the weight, highest in the air between two steps.
	var bob := -cos(2.0 * (w - (0.25 + 0.12) * TAU)) * lerpf(0.012, 0.034, fast) * small
	p.hips = Vector3(cos(w - 0.12 * TAU - PI * 0.5) * 0.018, lerpf(0.835, 0.845, fast) + bob, 0)
	p.hips_turn = Vector3(0.05 + 0.10 * fast, sin(w) * -0.20 * k, cos(w - 0.12 * TAU - PI * 0.5) * 0.05 * k)
	p.chest_turn = Vector3(0.10 + 0.19 * fast + lean, sin(w) * 0.36 * k, 0)
	p.look = Vector3(0, 1.35, 12)
	p.fist = 0.55
	for side in [1.0, -1.0]:
		var u: float = phase - 0.25 + (0.0 if side > 0.0 else 0.5)
		var f := _step(JOG, u).lerp(_step(SPRINT, u), fast)
		var foot := Vector3(lerpf(0.085, 0.055, fast) * side, maxf(0.075, 0.075 + (f.y - 0.075) * small), f.x * small)
		var toe := Vector3(0.05 * side, f.z * small, 1)
		# The arms go against the legs, elbows bent: the hand up to the chin in front, back to the hip pocket.
		var arm := -sin((u + 0.25) * TAU + 0.15) * small
		var ahead := maxf(0.0, arm)
		var behind := maxf(0.0, -arm)
		var hand := Vector3((0.25 - 0.11 * ahead + 0.03 * behind) * side, 1.03 + (0.10 + 0.17 * fast) * ahead - 0.01 * behind, 0.16 + (0.16 + 0.10 * fast) * ahead - (0.16 + 0.18 * fast) * behind)
		if side > 0.0:
			p.foot_l = foot
			p.toe_l = toe
			p.hand_l = hand
			p.elbow_l = Vector3(0.28, -0.35, -1)
		else:
			p.foot_r = foot
			p.toe_r = toe
			p.hand_r = hand
			p.elbow_r = Vector3(-0.28, -0.35, -1)
	return p


# ---------------------------------------------------------------- bowling (right arm, +z to the batter)

const RUN_IN := 4.7                      # metres a second

## The last steps and the arm. Time 0 is the moment the ball leaves the hand.
## style: how the arm shows what is coming. See SPEC.md, "signs".
static func bowl(kind: int) -> Strip:
	var wide := 0.0
	var early := 0.0
	match kind:
		BallRule.Kind.IN: wide = 1.0
		BallRule.Kind.AWAY: wide = -1.0
		BallRule.Kind.SLOWER: early = 1.0
	var s := Strip.new()
	var a := run(0.12, RUN_IN)                             # last running step
	a.hips.z = -2.55
	a.foot_l += Vector3(0, 0, -2.55)
	a.foot_r += Vector3(0, 0, -2.55)
	a.hand_l += Vector3(0, 0, -2.55)
	a.hand_r += Vector3(0, 0, -2.55)
	a.look = Vector3(0, 1.4, 14)
	var o := Pose.new()                                    # off the left foot, the other knee drives up, both hands to the chest
	o.hips = Vector3(0, 0.855, -2.03)
	o.hips_turn = Vector3(0.0, -0.25, 0)
	o.chest_turn = Vector3(0.06, -0.35, 0.03)
	o.look = Vector3(0, 1.4, 14)
	o.foot_l = Vector3(0.05, 0.13, -2.18)
	o.toe_l = Vector3(0.05, -0.65, 1)
	o.foot_r = Vector3(-0.09, 0.42, -1.92)
	o.toe_r = Vector3(-0.2, -0.35, 1)
	o.hand_l = Vector3(0.10, 1.32, -1.68)
	o.hand_r = Vector3(-0.10, 1.22, -1.70)
	o.elbow_l = Vector3(0.6, -0.4, -0.4)
	o.elbow_r = Vector3(-0.7, -0.4, -0.5)
	var b := Pose.new()                                    # the jump, side on, front arm climbs
	b.hips = Vector3(0, 1.00, -1.70)
	b.hips_turn = Vector3(0, -0.75, 0)
	b.chest_turn = Vector3(-0.10, -0.95, 0.10)
	b.look = Vector3(0, 1.4, 14)
	b.foot_r = Vector3(-0.10, 0.34, -1.72)
	b.foot_l = Vector3(0.08, 0.50, -1.42)
	b.toe_r = Vector3(-0.5, -0.4, 0.7)
	b.knee_l = Vector3(0, 0.6, 1)
	b.hand_l = Vector3(0.06, 1.72, -1.22)
	b.hand_r = Vector3(-0.10, 1.30, -1.42)
	b.elbow_l = Vector3(0.6, 0, 0.6)
	b.elbow_r = Vector3(-0.8, -0.4, -0.4)
	var c := b.copy()                                       # back foot down, arm falls behind
	c.hips = Vector3(-0.02, 0.86, -1.12)
	c.hips_turn = Vector3(-0.05, -0.90, 0.0)
	c.chest_turn = Vector3(-0.22, -1.10, 0.16)
	c.foot_r = Vector3(-0.10, 0.075, -1.22)
	c.toe_r = Vector3(-1, 0, 0.25)
	c.foot_l = Vector3(0.07, 0.36, -0.52)
	c.toe_l = Vector3(0, 0.35, 1)
	c.hand_l = Vector3(0.10, 1.80, -0.66)
	c.hand_r = Vector3(-0.32, 0.86, -1.40)
	c.elbow_r = Vector3(-0.6, 0, -1)
	var e := c.copy()                                       # front leg like a post
	e.hips = Vector3(0.0, 0.86, -0.50)
	e.hips_turn = Vector3(0.0, -0.45, 0.0)
	e.chest_turn = Vector3(-0.12, -0.78, 0.12 - 0.10 * wide)
	e.foot_r = Vector3(-0.12, 0.13, -1.12)
	e.toe_r = Vector3(-0.6, -0.8, 0.6)
	e.foot_l = Vector3(0.06, 0.075, 0.12)
	e.toe_l = Vector3(0.05, 0, 1)
	e.hand_l = Vector3(0.24, 1.36, -0.02)
	e.hand_r = Vector3(-0.42 - 0.12 * wide, 1.30, -1.02)
	e.elbow_r = Vector3(-0.5, 0.5, -1)
	e.reach_r = -1.0
	var r := e.copy()                                       # the ball leaves
	r.hips = Vector3(0.02, 0.89, -0.10)
	r.hips_turn = Vector3(0.12, 0.10, 0.0)
	r.chest_turn = Vector3(0.20, 0.10, -0.24 + 0.20 * wide)
	r.head_tilt = -0.15
	r.foot_r = Vector3(-0.14, 0.32, -0.72)
	r.toe_r = Vector3(-0.2, -1.0, 0.5)
	r.foot_l = Vector3(0.06, 0.075, 0.12)
	r.hand_l = Vector3(0.36, 1.02, -0.18)
	r.elbow_l = Vector3(0.6, 0, -1)
	r.hand_r = Vector3(-0.32 - 0.26 * wide, 2.02 - 0.12 * maxf(0.0, wide), 0.13)
	r.elbow_r = Vector3(-1.0, 0.1, -0.2)
	r.reach_r = 1.0
	var up := Pose.new()                                    # the arm comes over, long and straight
	up.mix(e, r, 0.55)
	up.hand_r = Vector3(-0.44 - 0.20 * wide, 1.92, -0.78)
	up.reach_r = 0.4
	var f := r.copy()                                       # the arm comes through
	f.hips = Vector3(0.05, 0.84, 0.28)
	f.hips_turn = Vector3(0.30, 0.55, 0.0)
	f.chest_turn = Vector3(0.62, 0.62, -0.10)
	f.hand_r = Vector3(0.02, 1.04, 0.84)
	f.hand_l = Vector3(0.44, 1.10, -0.24)
	f.foot_r = Vector3(-0.12, 0.42, 0.06)
	f.toe_r = Vector3(0, -0.7, 0.8)
	f.foot_l = Vector3(0.06, 0.12, 0.14)
	f.toe_l = Vector3(0.1, -0.5, 1)
	var over_ := Pose.new()
	over_.mix(r, f, 0.5)
	over_.hand_r = Vector3(-0.18 - 0.10 * wide, 1.74, 0.86)
	var g := f.copy()                                       # and across the body
	g.hips = Vector3(0.12, 0.79, 0.95)
	g.hips_turn = Vector3(0.35, 0.55, 0.0)
	g.chest_turn = Vector3(0.86, 0.75, 0.0)
	g.hand_r = Vector3(0.34, 0.66, 1.12)
	g.hand_l = Vector3(0.46, 1.16, 0.55)
	g.foot_r = Vector3(-0.02, 0.075, 1.06)
	g.toe_r = Vector3(0.1, 0, 1)
	g.foot_l = Vector3(0.14, 0.34, 0.42)
	g.toe_l = Vector3(0, -0.9, 0.6)
	var h := g.copy()                                       # one more step, he looks up
	h.hips = Vector3(0.16, 0.84, 1.70)
	h.hips_turn = Vector3(0.16, 0.1, 0.0)
	h.chest_turn = Vector3(0.42, 0.1, 0.0)
	h.foot_l = Vector3(0.28, 0.075, 1.86)
	h.foot_r = Vector3(0.02, 0.10, 1.34)
	h.toe_l = Vector3(0.1, 0, 1)
	h.toe_r = Vector3(0, -0.4, 1)
	h.hand_r = Vector3(-0.10, 0.98, 1.98)
	h.hand_l = Vector3(0.42, 0.98, 1.96)
	h.elbow_l = Vector3(0.5, -0.2, -1)
	h.elbow_r = Vector3(-0.5, -0.2, -1)
	var i := ready_to_field()
	i.hips += Vector3(0.14, 0, 1.95)
	for n in ["foot_l", "foot_r", "hand_l", "hand_r"]:
		i.set(n, i.get(n) + Vector3(0.14, 0, 1.95))
	i.look = Vector3(0, 1.0, 14)
	s.key(-0.56, a).key(-0.455, o).key(-0.345, b).key(-0.215, c).key(-0.095 - 0.03 * early, e)
	if early > 0.0:
		# The slower ball: the arm is up early, and the back of the hand turns to the batter.
		var t := r.copy()
		t.hips.z = -0.28
		t.hand_r = Vector3(-0.36, 2.02, -0.24)
		t.grip_r = Vector3(1, 0, 0.2)
		s.key(-0.045, t)
		r.grip_r = Vector3(1, 0, 0.2)
	else:
		s.key(-0.045, up)
	s.key(0.0, r).key(0.045, over_).key(0.095, f).key(0.24, g).key(0.52, h).key(0.95, i)
	return s


# ---------------------------------------------------------------- fielding and joy

static func ready_to_field(sway := 0.0) -> Pose:
	var p := Pose.new()
	p.hips = Vector3(sway * 0.03, 0.70, -0.06)
	p.hips_turn = Vector3(0.45, 0, sway * 0.03)
	p.chest_turn = Vector3(0.78, sway * 0.04, 0)
	p.look = Vector3(0, 0.8, 12)
	p.foot_l = Vector3(0.24, 0.075, 0.02)
	p.foot_r = Vector3(-0.24, 0.075, -0.02)
	p.toe_l = Vector3(0.35, 0, 1)
	p.toe_r = Vector3(-0.35, 0, 1)
	p.knee_l = Vector3(0.35, 0, 1)
	p.knee_r = Vector3(-0.35, 0, 1)
	p.hand_l = Vector3(0.17, 0.62, 0.42)
	p.hand_r = Vector3(-0.17, 0.62, 0.42)
	p.elbow_l = Vector3(0.8, -0.1, -0.4)
	p.elbow_r = Vector3(-0.8, -0.1, -0.4)
	return p


## Nobody stands like a soldier. The weight is on one leg, the hip goes out over it, the shoulders tip the other way, and the arms do four
## different things. `way`: 0 arms loose, 1 a thumb in the pocket, 2 the hands behind the back, 3 the hands together in front.
static func stand(sway := 0.0, way := 0) -> Pose:
	var p := Pose.new()
	var s := -1.0 if way % 2 == 1 else 1.0            # on which leg
	p.hips = Vector3(s * 0.045 + sway * 0.015, 0.868, 0.0)
	p.hips_turn = Vector3(0.01, s * -0.10, s * -0.065 + sway * 0.012)
	p.chest_turn = Vector3(0.05, s * 0.05 + sway * 0.03, s * 0.050 - sway * 0.018)
	p.head_tilt = s * -0.05
	p.foot_l = Vector3(0.105, 0.075, 0.0) if s > 0.0 else Vector3(0.185, 0.075, 0.10)
	p.foot_r = Vector3(-0.185, 0.075, 0.10) if s > 0.0 else Vector3(-0.105, 0.075, 0.0)
	p.toe_l = Vector3(0.20, 0, 1) if s > 0.0 else Vector3(0.52, 0, 1)
	p.toe_r = Vector3(-0.52, 0, 1) if s > 0.0 else Vector3(-0.20, 0, 1)
	p.knee_l = Vector3(0.12, 0, 1) if s > 0.0 else Vector3(0.40, 0, 1)
	p.knee_r = Vector3(-0.40, 0, 1) if s > 0.0 else Vector3(-0.12, 0, 1)
	p.hand_l = Vector3(0.275, 0.835, 0.07)
	p.hand_r = Vector3(-0.265, 0.825, 0.10)
	p.elbow_l = Vector3(0.35, -0.1, -1)
	p.elbow_r = Vector3(-0.35, -0.1, -1)
	p.look = Vector3(0, 1.4, 12)
	p.fist = 0.30
	match way:
		1:
			p.hand_r = Vector3(-0.205, 0.905, 0.085)
			p.elbow_r = Vector3(-0.85, 0.0, -0.6)
			p.point_r = Vector3(0.10, -0.95, 0.20)
			p.fist = 0.45
		2:
			p.hand_l = Vector3(0.055, 0.90, -0.175)
			p.hand_r = Vector3(-0.045, 0.94, -0.190)
			p.elbow_l = Vector3(0.9, 0.0, -0.5)
			p.elbow_r = Vector3(-0.9, 0.0, -0.5)
			p.chest_turn.x = -0.02
		3:
			p.hand_l = Vector3(0.035, 0.885, 0.215)
			p.hand_r = Vector3(-0.045, 0.865, 0.235)
			p.elbow_l = Vector3(0.9, -0.2, -0.35)
			p.elbow_r = Vector3(-0.9, -0.2, -0.35)
			p.fist = 0.40
	return p


static func pick_up() -> Pose:
	var p := Pose.new()
	p.hips = Vector3(0, 0.56, -0.10)
	p.hips_turn = Vector3(0.7, 0, 0)
	p.chest_turn = Vector3(1.25, -0.25, 0)
	p.look = Vector3(0, 0.0, 0.7)
	p.foot_l = Vector3(0.16, 0.075, 0.26)
	p.foot_r = Vector3(-0.16, 0.12, -0.34)
	p.toe_r = Vector3(-0.2, -0.7, 1)
	p.hand_l = Vector3(0.10, 0.18, 0.52)
	p.hand_r = Vector3(-0.08, 0.14, 0.54)
	p.elbow_l = Vector3(0.8, 0.2, -0.4)
	p.elbow_r = Vector3(-0.8, 0.2, -0.4)
	return p


## Time 0: the ball is in the hand. It leaves at 0.55.
static func throw_in() -> Strip:
	var a := pick_up()
	var b := Pose.new()
	b.hips = Vector3(0, 0.80, -0.10)
	b.hips_turn = Vector3(-0.05, -0.9, 0)
	b.chest_turn = Vector3(-0.18, -1.15, 0.1)
	b.look = Vector3(0, 1.3, 10)
	b.foot_l = Vector3(0.05, 0.20, 0.42)
	b.foot_r = Vector3(-0.08, 0.075, -0.30)
	b.toe_r = Vector3(-1, 0, 0.3)
	b.hand_l = Vector3(0.10, 1.38, 0.50)
	b.hand_r = Vector3(-0.30, 1.46, -0.46)
	b.elbow_r = Vector3(-1, 0.1, -0.3)
	var c := b.copy()
	c.hips = Vector3(0, 0.82, 0.16)
	c.hips_turn = Vector3(0.1, 0.2, 0)
	c.chest_turn = Vector3(0.30, 0.25, -0.15)
	c.foot_l = Vector3(0.10, 0.075, 0.48)
	c.foot_r = Vector3(-0.10, 0.18, -0.34)
	c.toe_r = Vector3(0, -0.9, 0.5)
	c.hand_r = Vector3(-0.22, 1.70, 0.44)
	c.hand_l = Vector3(0.32, 1.02, 0.0)
	var d := c.copy()
	d.hips = Vector3(0.05, 0.80, 0.34)
	d.chest_turn = Vector3(0.70, 0.60, 0)
	d.hand_r = Vector3(0.18, 0.78, 0.74)
	var s := Strip.new()
	s.key(0.0, a).key(0.36, b).key(0.55, c).key(0.72, d).key(1.25, stand())
	return s


## Time 0: the ball is in the hands, `high` metres up. The hands wait early, give way with the ball and take it to the chest.
static func catch_ball(high: float) -> Strip:
	var low := smoothstep(1.35, 0.45, high)                # a low ball: down to it, the knees do the work
	var up := maxf(0.0, high - 1.95)
	var a := ready_to_field()
	a.hips.y = lerpf(0.80, 0.68, low)
	a.chest_turn = Vector3(0.12 + 0.5 * low, 0, 0)
	a.look = Vector3(0, 6.0 - 5.0 * low, 6)
	a.hand_l = Vector3(0.13, lerpf(1.42, 0.80, low), 0.38)
	a.hand_r = Vector3(-0.13, lerpf(1.42, 0.80, low), 0.38)
	var b := a.copy()
	b.hips = Vector3(0, lerpf(0.86, 0.50, low) + up * 0.8, -0.10 * low)
	b.hips_turn = Vector3(0.05 + 0.35 * low, 0, 0)
	b.chest_turn = Vector3(0.05 + 0.72 * low, 0, 0)
	b.foot_l = Vector3(0.20, 0.075 + up, 0.10 * low)
	b.foot_r = Vector3(-0.20, 0.075 + up + 0.05 * low, -0.16 * low)
	b.toe_r = Vector3(-0.3, -0.5 * low, 1)
	b.hand_l = Vector3(0.05, high - 0.06, 0.30 + 0.14 * low)
	b.hand_r = Vector3(-0.05, high - 0.06, 0.30 + 0.14 * low)
	b.look = Vector3(0, high + 0.5 * (1.0 - low), 1.2)
	b.grip_l = Vector3(0, 0.2, 1)
	b.grip_r = Vector3(0, 0.2, 1)
	var c := b.copy()
	c.hips = Vector3(0, 0.74, 0)
	c.foot_l.y = 0.075
	c.foot_r.y = 0.075
	c.hips_turn = Vector3(0.12, 0, 0)
	c.chest_turn = Vector3(0.38, 0, 0)
	c.hand_l = Vector3(0.05, 1.04, 0.26)
	c.hand_r = Vector3(-0.05, 1.04, 0.26)
	c.look = Vector3(0, 0.8, 0.8)
	var s := Strip.new()
	s.key(-0.35, a).key(0.0, b).key(0.17, c).key(0.55, c.copy())
	return s


## A catch at full stretch. He runs along +z, his hands meet the ball `REACH` metres in front of him, `high` metres up. Time 0 is the catch.
const REACH := 1.02

static func dive(high: float) -> Strip:
	high = clampf(high, 0.16, 1.5)
	var a := run(0.30, 6.0, 0.45)                          # the last step, low
	a.hips = Vector3(0, 0.70, -0.42)
	a.foot_l = Vector3(0.07, 0.13, -0.40)
	a.toe_l = Vector3(0.05, -0.7, 1)
	a.foot_r = Vector3(-0.10, 0.34, -0.82)
	a.toe_r = Vector3(0, -1.6, 0.6)
	a.hand_l = Vector3(0.20, 0.86, 0.16)
	a.hand_r = Vector3(-0.20, 0.80, 0.10)
	a.look = Vector3(0, 1.0, 6)
	var b := a.copy()                                       # off the ground, long and flat
	b.hips = Vector3(0, clampf(high * 0.6 + 0.30, 0.45, 0.85), -0.16)
	b.hips_turn = Vector3(1.05, 0, 0.10)
	b.chest_turn = Vector3(1.10, 0, 0.12)
	b.foot_l = Vector3(0.09, b.hips.y - 0.30, -0.88)
	b.foot_r = Vector3(-0.10, b.hips.y - 0.16, -0.90)
	b.toe_l = Vector3(0, -1, 0.1)
	b.toe_r = Vector3(0, -1, -0.2)
	b.hand_l = Vector3(0.12, high + 0.10, 0.72)
	b.hand_r = Vector3(-0.12, high + 0.08, 0.72)
	b.elbow_l = Vector3(1, -0.3, 0)
	b.elbow_r = Vector3(-1, -0.3, 0)
	b.look = Vector3(0, high, 2.4)
	b.knee_l = Vector3(0.1, -1, 0.25)
	b.knee_r = Vector3(-0.1, -1, 0.25)
	b.fist = 0.0
	var c := b.copy()                                       # the ball
	c.hips = Vector3(0, clampf(high * 0.72, 0.26, 0.80), 0.18)
	c.hips_turn = Vector3(1.38, 0, 0.12)
	c.chest_turn = Vector3(1.42 - 0.35 * smoothstep(0.6, 1.4, high), 0, 0.15)
	c.foot_l = Vector3(0.10, c.hips.y + 0.02, -0.62)
	c.foot_r = Vector3(-0.12, c.hips.y + 0.14, -0.58)
	c.hand_l = Vector3(0.05, high, REACH)
	c.hand_r = Vector3(-0.05, high, REACH)
	c.reach_l = 0.8
	c.reach_r = 0.8
	c.grip_l = Vector3(0, 0.2, 1)
	c.grip_r = Vector3(0, 0.2, 1)
	var d := c.copy()                                       # down on the chest, the hands stay under the ball
	d.hips = Vector3(0, 0.15, 0.52)
	d.hips_turn = Vector3(1.55, 0, 0.05)
	d.chest_turn = Vector3(1.40, 0, 0.05)
	d.foot_l = Vector3(0.12, 0.26, -0.24)
	d.foot_r = Vector3(-0.14, 0.34, -0.20)
	d.hand_l = Vector3(0.06, 0.24, 1.36)
	d.hand_r = Vector3(-0.06, 0.24, 1.36)
	d.look = Vector3(0, 0.4, 4)
	var e := d.copy()                                       # it slides on
	e.hips = Vector3(0, 0.14, 0.86)
	e.foot_l = Vector3(0.13, 0.12, 0.06)
	e.foot_r = Vector3(-0.15, 0.13, 0.08)
	e.hand_l = Vector3(0.07, 0.22, 1.62)
	e.hand_r = Vector3(-0.07, 0.24, 1.62)
	var f := e.copy()                                       # up on one arm: look, I have it
	f.hips = Vector3(0, 0.16, 0.88)
	f.chest_turn = Vector3(0.82, -0.15, 0.0)
	f.hand_l = Vector3(0.24, 0.10, 1.42)
	f.elbow_l = Vector3(1, 0.3, -0.3)
	f.grip_l = Vector3()
	f.hand_r = Vector3(-0.22, 1.10, 1.44)
	f.elbow_r = Vector3(-1, 0.0, 0.3)
	f.look = Vector3(0, 1.4, 8)
	var s := Strip.new()
	s.key(-0.40, a).key(-0.17, b).key(0.0, c).key(0.15, d).key(0.38, e).key(0.60, e.copy()).key(0.92, f).key(1.6, f.copy())
	return s


## Joy: a small bend in the knees, then up with both fists. `phase` 0 to 1 is one jump.
static func cheer(phase: float) -> Pose:
	var p := Pose.new()
	var up := maxf(0.0, sin(phase * TAU))
	var load_ := maxf(0.0, -sin(phase * TAU))
	p.hips = Vector3(0, 0.86 + up * 0.26 - load_ * 0.13, 0)
	p.hips_turn = Vector3(0.18 * load_, 0, 0)
	p.chest_turn = Vector3(-0.16 * up + load_ * 0.30, sin(phase * TAU) * 0.10, sin(phase * TAU * 0.5) * 0.08)
	p.look = Vector3(0, 2.0, 8)
	p.fist = 0.95
	p.foot_l = Vector3(0.14, 0.075 + up * 0.28, 0.02 - up * 0.06)
	p.foot_r = Vector3(-0.14, 0.075 + up * 0.34, 0.02 - up * 0.24)
	p.toe_l = Vector3(0.2, -0.9 * up, 1)
	p.toe_r = Vector3(-0.2, -1.3 * up, 1)
	# From the chest straight up over the head.
	p.hand_l = Vector3(0.24, 1.36, 0.30).lerp(Vector3(0.30, 2.26, 0.06), smoothstep(0.0, 0.8, up))
	p.hand_r = Vector3(-0.24, 1.40, 0.30).lerp(Vector3(-0.27, 2.32, 0.10), smoothstep(0.0, 0.7, up))
	p.reach_l = up
	p.reach_r = up
	p.elbow_l = Vector3(0.9, -0.5, 0.1)
	p.elbow_r = Vector3(-0.9, -0.5, 0.1)
	return p


## Hands on the head: that was close, or that is out.
static func oh_no(sway := 0.0) -> Pose:
	var p := stand(sway)
	p.chest_turn = Vector3(-0.10, 0.0, 0.0)
	p.look = Vector3(sway * 2.0, 2.2, 6)
	p.hand_l = Vector3(0.13, 1.60, 0.05)
	p.hand_r = Vector3(-0.13, 1.60, 0.05)
	p.elbow_l = Vector3(1, 0.1, 0.35)
	p.elbow_r = Vector3(-1, 0.1, 0.35)
	return p


static func clap(phase: float) -> Pose:
	var p := stand(sin(phase * TAU) * 0.6)
	var gap := 0.03 + 0.13 * absf(sin(phase * TAU))
	p.hand_l = Vector3(gap, 1.24, 0.34)
	p.hand_r = Vector3(-gap, 1.24, 0.34)
	p.elbow_l = Vector3(0.8, -0.6, -0.2)
	p.elbow_r = Vector3(-0.8, -0.6, -0.2)
	return p


static func sit(sway := 0.0) -> Pose:
	var p := Pose.new()
	p.hips = Vector3(0, 0.12, 0)
	p.hips_turn = Vector3(0.1, 0, 0)
	p.chest_turn = Vector3(0.28, sway * 0.12, sway * 0.05)
	p.look = Vector3(sway, -1.0, 12)
	p.foot_l = Vector3(0.12, -0.34, 0.42)
	p.foot_r = Vector3(-0.12, -0.34, 0.40)
	p.toe_l = Vector3(0.1, -0.5, 1)
	p.toe_r = Vector3(-0.1, -0.5, 1)
	p.knee_l = Vector3(0.1, 1, 1)
	p.knee_r = Vector3(-0.1, 1, 1)
	p.hand_l = Vector3(0.20, 0.22, 0.28)
	p.hand_r = Vector3(-0.20, 0.22, 0.28)
	return p


# ---------------------------------------------------------------- how people stand when they talk

static func crossed(sway := 0.0) -> Pose:
	var p := stand(sway)
	p.chest_turn = Vector3(-0.03, sway * 0.03, -sway * 0.02)
	# The left forearm lies over the right one; the hands disappear at the upper arms.
	p.hand_l = Vector3(-0.085, 1.175, 0.215)
	p.point_l = Vector3(-0.72, 0.16, -0.68)
	p.hand_r = Vector3(0.075, 1.120, 0.180)
	p.point_r = Vector3(0.70, 0.26, -0.66)
	p.elbow_l = Vector3(0.75, -0.9, -0.05)
	p.elbow_r = Vector3(-0.75, -0.9, -0.05)
	return p


static func on_hips(sway := 0.0) -> Pose:
	var p := stand(sway)
	p.hand_l = Vector3(0.185, 0.99, 0.06)
	p.hand_r = Vector3(-0.185, 0.99, 0.06)
	p.elbow_l = Vector3(1, 0, -0.35)
	p.elbow_r = Vector3(-1, 0, -0.35)
	p.foot_l.x = 0.17
	p.foot_r.x = -0.17
	return p


static func point(sway := 0.0, down := 0.0) -> Pose:
	var p := stand(sway)
	p.chest_turn = Vector3(0.10, 0.28 * (1.0 - down), 0)
	p.hand_r = Vector3(-0.10, 1.36, 0.50).lerp(Vector3(-0.18, 1.08, 0.32), down)
	p.elbow_r = Vector3(-0.7, -0.6, 0.0)
	p.reach_r = 0.7 * (1.0 - down)
	p.hand_l = Vector3(0.20, 0.99, 0.05)
	p.elbow_l = Vector3(1, 0, -0.4)
	return p


## What the hands say while somebody talks. `k` is how far the gesture has come (0 to 1), `beat` goes up and down with the words.
## 1 an open hand, 2 both hands show something, 3 a hand on the chest, 4 what do I know, 5 a hand at the chin, 6 counting it out,
## 7 back there, 8 a flat hand: no, 9 a hand up, for a loud word
static func say(kind: int, k: float, beat: float, sway := 0.0) -> Pose:
	var a := stand(sway)
	var p := stand(sway)
	var b := beat * 0.022
	p.fist = 0.16
	match kind:
		1:
			p.hand_r = Vector3(-0.205, 1.075 + b, 0.330)
			p.point_r = Vector3(0.10, 0.22, 1.0)
			p.grip_r = Vector3(-0.92, 0.38, 0.0)
			p.elbow_r = Vector3(-0.55, -0.9, -0.3)
		2:
			for s: float in [1.0, -1.0]:
				var at := Vector3(0.195 * s, 1.090 + b, 0.320)
				if s > 0.0:
					p.hand_l = at
					p.point_l = Vector3(-0.12, 0.18, 1.0)
					p.grip_l = Vector3(0.55, 0.80, 0.0)
					p.elbow_l = Vector3(0.6, -0.9, -0.3)
				else:
					p.hand_r = at
					p.point_r = Vector3(0.12, 0.18, 1.0)
					p.grip_r = Vector3(-0.55, 0.80, 0.0)
					p.elbow_r = Vector3(-0.6, -0.9, -0.3)
			p.chest_turn.x += 0.05
		3:
			p.hand_r = Vector3(-0.055, 1.205 + b * 0.4, 0.185)
			p.point_r = Vector3(0.95, 0.28, 0.05)
			p.grip_r = Vector3(-0.25, 0.95, 0.10)
			p.elbow_r = Vector3(-0.9, -0.5, 0.1)
			p.head_tilt += 0.05
		4:
			for s: float in [1.0, -1.0]:
				var at := Vector3(0.290 * s, 1.030 + b * 0.5, 0.215)
				if s > 0.0:
					p.hand_l = at
					p.point_l = Vector3(0.45, 0.25, 0.85)
					p.grip_l = Vector3(0.90, 0.10, -0.42)
					p.elbow_l = Vector3(0.35, -0.9, -0.5)
				else:
					p.hand_r = at
					p.point_r = Vector3(-0.45, 0.25, 0.85)
					p.grip_r = Vector3(-0.90, 0.10, -0.42)
					p.elbow_r = Vector3(-0.35, -0.9, -0.5)
			p.reach_l = 0.35
			p.reach_r = 0.35
			p.head_tilt += 0.13
		5:
			p.hand_r = Vector3(-0.085, 1.355 + b * 0.3, 0.205)
			p.point_r = Vector3(0.42, 0.90, -0.10)
			p.grip_r = Vector3(-0.30, 0.10, -0.95)
			p.elbow_r = Vector3(-0.35, -1.0, 0.15)
			# The other arm lies under the elbow.
			p.hand_l = Vector3(-0.075, 1.075, 0.215)
			p.point_l = Vector3(-0.98, 0.05, 0.15)
			p.grip_l = Vector3(0.10, 0.95, 0.20)
			p.elbow_l = Vector3(0.85, -0.6, -0.1)
			p.head_tilt -= 0.06
			p.fist = 0.55
		6:
			p.hand_r = Vector3(-0.165, 1.155 + b * 1.6, 0.310)
			p.point_r = Vector3(0.25, 0.75, 0.62)
			p.grip_r = Vector3(-0.50, 0.55, -0.60)
			p.elbow_r = Vector3(-0.5, -1.0, -0.2)
			p.fist = 0.42
		7:
			p.hand_r = Vector3(-0.315, 1.215 + b, 0.145)
			p.point_r = Vector3(-0.60, 0.62, -0.30)
			p.grip_r = Vector3(-0.45, 0.10, -0.90)
			p.elbow_r = Vector3(-0.6, -0.9, 0.2)
			p.chest_turn.y -= 0.12
			p.fist = 0.50
		8:
			p.hand_r = Vector3(-0.235 - 0.030 * beat, 1.165, 0.300)
			p.point_r = Vector3(-0.10, 0.96, 0.24)
			p.grip_r = Vector3(0.98, 0.10, 0.12)
			p.elbow_r = Vector3(-0.65, -0.9, -0.2)
			p.fist = 0.05
		9:
			p.hand_r = Vector3(-0.300, 1.500 + b, 0.260)
			p.point_r = Vector3(-0.12, 0.98, 0.10)
			p.grip_r = Vector3(0.75, 0.05, -0.62)
			p.elbow_r = Vector3(-0.9, -0.45, 0.05)
			p.chest_turn.x += 0.06
			p.reach_r = 0.25
			p.fist = 0.10
	p.grip_l *= 0.45
	p.grip_r *= 0.45
	a.mix(a, p, smoothstep(0.0, 1.0, k))
	return a


## Reading and writing in a book that lies on the left hand.
static func book(sway := 0.0) -> Pose:
	var p := stand(sway)
	p.chest_turn = Vector3(0.08, 0, 0)
	p.hand_l = Vector3(0.105, 1.085, 0.265)
	p.point_l = Vector3(-0.55, 0.05, 0.80)
	p.elbow_l = Vector3(0.6, -0.9, -0.2)
	p.hand_r = Vector3(-0.125 + 0.012 * sway, 1.170, 0.245)
	p.point_r = Vector3(0.62, -0.42, 0.62)
	p.elbow_r = Vector3(-0.8, -0.6, -0.3)
	return p


## The bat lies across both hands, for somebody to look at.
static func show_bat(sway := 0.0) -> Pose:
	var p := stand(sway)
	p.chest_turn = Vector3(0.06, 0, 0)
	p.bat_at = Vector3(-0.235, 1.135 + 0.004 * sway, 0.330)
	p.bat_down = Vector3(0.90, -0.10, 0.10).normalized()
	p.bat_face = Vector3(-0.05, 0.55, 0.85)
	p.point_r = Vector3(0.15, 0.10, 1.0).normalized()
	p.grip_r = p.bat_down
	p.hand_r = Rig.wrist_for(p.bat_at + p.bat_down * 0.06, p.point_r, p.bat_down, 1)
	p.elbow_r = Vector3(-0.6, -0.9, -0.2)
	var at := p.bat_at + p.bat_down * 0.46
	p.point_l = Vector3(-0.25, 0.12, 0.95).normalized()
	p.hand_l = at - p.point_l * 0.085 + Vector3(0, -0.085, 0)
	p.elbow_l = Vector3(0.6, -0.9, -0.2)
	return p


## Both hands around the handle, the bat hangs in front of the body. So one shows how to hold it.
static func hold_bat(sway := 0.0) -> Pose:
	var p := stand(sway)
	p.chest_turn = Vector3(0.05, 0, 0)
	p.bat_at = Vector3(0.0, 1.16 + 0.004 * sway, 0.330)
	p.bat_down = Vector3(0.05, -0.97, 0.22).normalized()
	p.bat_face = Vector3(0, 0.2, 1)
	for i in 2:
		var side := 1.0 if i == 0 else -1.0
		var way := Vector3(-0.50 * side, -0.42, 0.78).normalized()
		var at := p.bat_at + p.bat_down * (0.02 if i == 0 else 0.114)
		var wrist := Rig.wrist_for(at, way, p.bat_down, i)
		if i == 0:
			p.point_l = way
			p.grip_l = p.bat_down
			p.hand_l = wrist
			p.elbow_l = Vector3(0.9, -0.5, -0.2)
		else:
			p.point_r = way
			p.grip_r = p.bat_down
			p.hand_r = wrist
			p.elbow_r = Vector3(-0.9, -0.5, -0.2)
	return p


## A glass of tea in one hand.
static func tea(sway := 0.0) -> Pose:
	var p := stand(sway)
	p.point_r = Vector3(0.45, 0.05, 0.85).normalized()
	p.grip_r = Vector3.UP
	p.hand_r = Vector3(-0.185, 1.135 + 0.006 * sway, 0.235)
	p.elbow_r = Vector3(-0.7, -0.8, -0.2)
	return p


## Holds something out with both hands.
static func offer(sway := 0.0) -> Pose:
	var p := stand(sway)
	p.chest_turn = Vector3(0.12, 0, 0)
	p.hand_l = Vector3(0.135, 1.070, 0.300)
	p.hand_r = Vector3(-0.135, 1.070, 0.300)
	p.point_l = Vector3(-0.62, 0.10, 0.78)
	p.point_r = Vector3(0.62, 0.10, 0.78)
	p.elbow_l = Vector3(0.6, -0.8, -0.2)
	p.elbow_r = Vector3(-0.6, -0.8, -0.2)
	return p


## Running with a bat in one hand. Returns the pose; the bat lies along `bat_down` from `bat_at`.
static func run_with_bat(phase: float, speed: float) -> Pose:
	var p := run(phase, speed, 0.08)
	var swing := sin(phase * TAU) * 0.10
	p.bat_at = Vector3(-0.27, 1.00 + 0.03 * absf(swing), 0.22 + swing)
	p.bat_down = Vector3(-0.10, -0.28 - swing, 0.95).normalized()
	p.bat_face = Vector3(1, 0, 0)
	p.elbow_r = Vector3(-0.5, -0.5, -1)
	return p


## Four or six: he shows the bat to the street. kind 0 raises it high, 1 beats the air with his fist, 2 lays it on his shoulder and grins.
static func salute(kind: int, t: float) -> Pose:
	var up := smoothstep(0.0, 0.34, t)
	var beat := sin(clampf((t - 0.30) / 0.42, 0.0, 1.0) * TAU) * (1.0 - smoothstep(0.55, 1.2, t))
	var p := stand(0.0)
	p.hips = Vector3(0.02, 0.87 + 0.012 * beat, 0)
	p.hips_turn = Vector3(0, 0.10, -0.03)
	p.chest_turn = Vector3(-0.09 * up, 0.06, 0.03)
	p.foot_l = Vector3(0.17, 0.075, 0.05)
	p.foot_r = Vector3(-0.16, 0.075, -0.05)
	p.toe_l = Vector3(0.30, 0, 1)
	p.toe_r = Vector3(-0.30, 0, 1)
	p.look = Vector3(0.10, 1.62, 6)
	p.fist = 0.9
	p.bat_face = Vector3(0.2, 0.0, 1)
	var low := Vector3(-0.30, 0.98, 0.20)
	var low_way := Vector3(-0.10, -0.75, 0.55)
	match kind:
		0:
			p.bat_at = low.lerp(Vector3(-0.33, 1.72 + 0.05 * beat, 0.12), up)
			p.bat_down = low_way.lerp(Vector3(-0.12, 1.0, 0.10), up).normalized()
			p.elbow_r = Vector3(-0.9, -0.5, 0.1)
			p.reach_r = up
			p.hand_l = Vector3(0.25, 0.86, 0.10)
			p.elbow_l = Vector3(0.6, -0.1, -1)
		1:
			p.bat_at = low
			p.bat_down = low_way.normalized()
			p.hand_l = Vector3(0.26, 0.90, 0.16).lerp(Vector3(0.33, 2.12 + 0.12 * beat, 0.10), up)
			p.reach_l = up
			p.elbow_l = Vector3(0.9, -0.5, 0.1)
			p.chest_turn += Vector3(0.08 * beat, 0.14 * up, 0)
			p.hips.y -= 0.03 * maxf(0.0, -beat)
		2:
			p.bat_at = low.lerp(Vector3(-0.24, 1.18, 0.26), up)
			p.bat_down = low_way.lerp(Vector3(-0.06, 0.72, -0.70), up).normalized()
			p.elbow_r = Vector3(-0.8, -0.6, -0.1)
			p.hand_l = Vector3(0.27, 0.84, 0.05)
			p.elbow_l = Vector3(0.8, 0.0, -0.8)
	return p


## The last stretch: low, arm and bat along the ground.
static func slide_in(phase: float) -> Pose:
	var p := run(phase, 5.0, 0.4)
	p.hips.y = 0.62
	p.chest_turn = Vector3(0.95, 0.35, 0)
	p.bat_at = Vector3(-0.16, 0.42, 0.62)
	p.bat_down = Vector3(0.0, -0.30, 0.95).normalized()
	p.bat_face = Vector3(1, 0, 0)
	return p


## Between two runs: low, the bat reaches over the line.
static func touch_in(phase: float) -> Pose:
	var p := run_with_bat(phase, 1.2)
	p.hips.y = 0.70
	p.hips_turn = Vector3(0.42, 0.30, 0.0)
	p.chest_turn = Vector3(0.78, 0.52, 0)
	p.look = Vector3(0.4, 0.6, 6)
	p.bat_at = Vector3(-0.12, 0.66, 0.56)
	p.bat_down = Vector3(-0.02, -0.62, 0.86).normalized()
	p.bat_face = Vector3(1, 0, 0)
	p.hand_l = Vector3(0.36, 0.92, -0.02)
	p.elbow_l = Vector3(0.7, 0.0, -0.7)
	return p


## After the shot: the lower hand keeps the bat, the other one lets go. The bat comes round before him and then hangs at his side, he
## stands up, the weight on one leg, and looks after the ball. `t` is the time since he let go.
static func at_ease(t: float, breath := 0.0) -> Pose:
	var p := stand(breath)
	var down := smoothstep(0.10, 0.62, t)
	p.bat_at = Vector3(-0.17, 1.10, 0.33).lerp(Vector3(-0.285, 0.845, 0.11), down)
	p.bat_at.z += 0.07 * sin(PI * down)
	p.bat_down = (Vector3(-0.22, 0.62, 0.74).lerp(Vector3(-0.30, -0.12, 0.95), smoothstep(0.10, 0.36, t))).lerp(Vector3(-0.13, -0.93, 0.30), smoothstep(0.30, 0.70, t)).normalized()
	p.bat_face = Vector3(1, 0, 0.1)
	p.elbow_r = Vector3(-0.55, -0.45, -0.9)
	p.hand_l = Vector3(0.24, 1.04, 0.24).lerp(Vector3(0.275, 0.835, 0.08), smoothstep(0.0, 0.55, t))
	p.hips.y += 0.004 * breath
	return p


## Beaten, bowled, caught: the shoulders fall, one hand goes to the head (0) or to the hip (1). `t` counts from the moment he let the bat go.
static func let_down(t: float, kind: int, breath := 0.0) -> Pose:
	var p := at_ease(t, breath)
	var k := smoothstep(0.18, 0.72, t)
	var sad := smoothstep(0.7, 1.4, t)
	p.hips.y -= 0.018 * k
	p.chest_turn.x += 0.10 * k + 0.12 * sad
	if kind == 0:
		p.hand_l = p.hand_l.lerp(Vector3(0.105, 1.575 - 0.03 * sad, 0.085 + 0.06 * sad), k)
		p.elbow_l = p.elbow_l.lerp(Vector3(1.0, 0.0, 0.45), k)
	else:
		p.hand_l = p.hand_l.lerp(Vector3(0.205, 0.985, 0.01), k)
		p.elbow_l = p.elbow_l.lerp(Vector3(1.0, 0.0, -0.35), k)
	return p
