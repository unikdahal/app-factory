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

## The last steps and the arm. Time 0 is the moment the ball leaves the hand. See look/bowling.gd.
static func bowl(kind: int) -> Strip:
	return Bowling.action(kind)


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
	# The back leg swings through, he takes the step and looks where the ball goes.
	var e := d.copy()
	e.hips = Vector3(0.04, 0.80, 0.62)
	e.hips_turn = Vector3(0.12, 0.25, 0)
	e.chest_turn = Vector3(0.52, 0.45, 0)
	e.foot_l = Vector3(0.10, 0.11, 0.48)
	e.toe_l = Vector3(0.1, -0.5, 1)
	e.foot_r = Vector3(-0.12, 0.075, 0.86)
	e.toe_r = Vector3(-0.2, 0, 1)
	e.hand_r = Vector3(0.10, 0.80, 0.98)
	e.hand_l = Vector3(0.36, 0.96, 0.42)
	e.look = Vector3(0, 1.2, 10)
	var f := stand()
	f.hips.z += 0.82
	for k in ["foot_l", "foot_r"]:
		f.set(k, (f.get(k) as Vector3) + Vector3(0, 0, 0.80))
	f.foot_r = Vector3(-0.14, 0.075, 0.86)
	f.hand_l.z += 0.82
	f.hand_r.z += 0.82
	var up := Pose.new()                                    # the eyes come up first, then the arm goes back
	up.mix(a, b, 0.45)
	up.look = Vector3(0, 0.75, 3.0)
	var s := Strip.new()
	var m := Pose.new()                                     # the foot in the air on its way through
	m.mix(d, e, 0.5)
	m.foot_r = Vector3(-0.12, 0.23, 0.30)
	m.toe_r = Vector3(-0.1, -0.5, 1)
	var q := Pose.new()
	q.mix(e, f, 0.5)
	q.foot_l = Vector3(0.11, 0.19, 0.66)
	s.key(0.0, a).key(0.17, up).key(0.37, b).key(0.55, c).key(0.72, d).key(0.87, m).key(1.02, e).key(1.17, q).key(1.33, f)
	return s


## A slow ball: one knee on the ground behind it, both hands in front. Nothing gets past.
static func barrier() -> Pose:
	var p := Pose.new()
	p.hips = Vector3(0.02, 0.42, -0.06)
	p.hips_turn = Vector3(0.45, -0.55, 0)
	p.chest_turn = Vector3(1.02, -0.20, 0)
	p.look = Vector3(0, 0.0, 1.0)
	p.foot_l = Vector3(0.20, 0.075, 0.22)
	p.toe_l = Vector3(-0.5, 0, 1)
	p.foot_r = Vector3(-0.10, 0.20, -0.42)
	p.toe_r = Vector3(-0.8, -0.9, 0.4)
	p.knee_l = Vector3(0.5, 0.2, 1)
	p.knee_r = Vector3(-0.6, -0.8, 0.8)
	p.hand_l = Vector3(0.08, 0.16, 0.48)
	p.hand_r = Vector3(-0.06, 0.14, 0.50)
	p.elbow_l = Vector3(0.8, 0.1, -0.4)
	p.elbow_r = Vector3(-0.8, 0.1, -0.4)
	return p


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
	b.hand_l = Vector3(0.055, high - 0.06, 0.36 + 0.10 * low)          # in front of the face, never behind the head
	b.hand_r = Vector3(-0.055, high - 0.06, 0.36 + 0.10 * low)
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
	c.look = Vector3(0, 0.95, 1.4)
	# He gives with the ball, holds it to his chest, and is already on the way up again.
	var give := Pose.new()
	give.mix(b, c, 0.45)
	give.look = Vector3(0, lerpf(high, 1.1, 0.25), 1.3)
	var d := c.copy()
	d.hips = Vector3(0, 0.84, 0)
	d.hips_turn = Vector3(0.04, 0, 0)
	d.chest_turn = Vector3(0.08, 0.10, 0)
	d.look = Vector3(0, 1.4, 5)
	d.hand_l = Vector3(0.14, 1.16, 0.28)
	d.hand_r = Vector3(-0.10, 1.26, 0.28)
	var s := Strip.new()
	s.key(-0.35, a).key(-0.02, b).key(0.11, give).key(0.29, c).key(0.55, d)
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
	b.foot_l = Vector3(0.17, b.hips.y - 0.32, -0.80)
	b.foot_r = Vector3(-0.22, b.hips.y - 0.06, -0.86)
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
	c.foot_l = Vector3(0.22, maxf(0.14, c.hips.y - 0.10), -0.52)          # one leg trails, the other is bent: a body, not a board
	c.foot_r = Vector3(-0.26, c.hips.y + 0.22, -0.44)
	c.hips_turn.z = 0.24
	c.hand_l = Vector3(0.05, high, REACH)
	c.hand_r = Vector3(-0.05, high, REACH)
	c.reach_l = 0.8
	c.reach_r = 0.8
	c.grip_l = Vector3(0, 0.2, 1)
	c.grip_r = Vector3(0, 0.2, 1)
	var d := c.copy()                                       # down on the chest, the hands stay under the ball
	d.hips = Vector3(0, 0.25, 0.50)                          # the chest is down first, the hips follow
	d.hips_turn = Vector3(1.78, 0, 0.18)
	d.chest_turn = Vector3(1.60, 0, 0.12)
	d.foot_l = Vector3(0.20, 0.42, -0.22)
	d.foot_r = Vector3(-0.26, 0.56, -0.12)
	d.hand_l = Vector3(0.06, 0.24, 1.36)
	d.hand_r = Vector3(-0.06, 0.24, 1.36)
	d.look = Vector3(0, 0.4, 4)
	var e := d.copy()                                       # it slides on
	e.hips = Vector3(0, 0.14, 0.86)
	e.hips_turn = Vector3(1.52, 0, 0.28)
	e.chest_turn = Vector3(1.38, 0, 0.30)                    # and he rolls a little onto his side
	e.toe_l = Vector3(0, -1, 0.25)
	e.toe_r = Vector3(0, -1, 0.25)
	e.foot_l = Vector3(0.18, 0.13, 0.12)
	e.foot_r = Vector3(-0.22, 0.14, 0.26)
	e.hand_l = Vector3(0.07, 0.22, 1.62)
	e.hand_r = Vector3(-0.07, 0.24, 1.62)
	var f := e.copy()                                       # both fists on the ground, he pushes himself up
	f.hips = Vector3(0, 0.30, 0.92)
	f.hips_turn = Vector3(1.10, 0, 0.0)
	f.chest_turn = Vector3(0.95, 0, 0.0)
	f.foot_l = e.foot_l                                     # his toes stay where they came to rest
	f.foot_r = e.foot_r
	f.toe_l = e.toe_l
	f.toe_r = e.toe_r
	f.knee_l = Vector3(0.1, -0.6, 1)
	f.knee_r = Vector3(-0.1, -0.6, 1)
	f.hand_l = Vector3(0.22, 0.10, 1.34)
	f.hand_r = Vector3(-0.20, 0.10, 1.36)
	f.elbow_l = Vector3(1, 0.3, -0.3)
	f.elbow_r = Vector3(-1, 0.3, -0.3)
	f.grip_l = Vector3()
	f.grip_r = Vector3()
	f.look = Vector3(0, 0.9, 5)
	var g := f.copy()                                       # a knee comes under him
	g.hips = Vector3(0, 0.50, 0.82)
	g.hips_turn = Vector3(0.45, 0, 0)
	g.chest_turn = Vector3(0.52, 0, 0)
	g.foot_l = Vector3(0.14, 0.075, 1.12)
	g.toe_l = Vector3(0.1, 0, 1)
	g.knee_l = Vector3(0.15, 0.3, 1)
	g.foot_r = f.foot_r
	g.hand_l = Vector3(0.22, 0.62, 1.24)
	g.hand_r = Vector3(-0.22, 0.92, 1.30)
	g.look = Vector3(0, 1.4, 8)
	var h := g.copy()                                       # look, I have it
	h.hips = Vector3(0, 0.60, 0.82)
	h.hips_turn = Vector3(0.10, 0, 0)
	h.chest_turn = Vector3(0.02, 0, 0.08)
	h.hand_l = Vector3(0.24, 0.72, 1.14)
	h.hand_r = Vector3(-0.24, 1.72, 1.10)
	h.elbow_r = Vector3(-1, 0.0, 0.3)
	h.look = Vector3(0, 1.6, 8)
	var s := Strip.new()
	var m := Pose.new()                                     # the foot comes through under him, off the ground
	m.mix(f, g, 0.5)
	m.foot_l = Vector3(0.17, 0.27, 0.72)
	s.key(-0.40, a).key(-0.17, b).key(0.0, c).key(0.15, d).key(0.38, e).key(0.62, e.copy()).key(0.92, f).key(1.07, m).key(1.22, g).key(1.6, h)
	return s


## Joy: a small bend in the knees, then up with both fists. `phase` 0 to 1 is one jump.
static func cheer(phase: float) -> Pose:
	var p := Pose.new()
	var up := maxf(0.0, sin(phase * TAU))
	var load_ := maxf(0.0, -sin(phase * TAU))
	p.hips = Vector3(0, 0.86 + up * 0.26 - load_ * load_ * 0.24, 0)
	p.hips_turn = Vector3(0.34 * load_, 0, 0)
	p.chest_turn = Vector3(-0.16 * up + load_ * 0.30, sin(phase * TAU) * 0.10, sin(phase * TAU * 0.5) * 0.08)
	p.look = Vector3(0, 2.0, 8)
	p.fist = 0.95
	p.foot_l = Vector3(0.14, 0.075 + up * 0.28, 0.02 - up * 0.06)
	p.foot_r = Vector3(-0.14, 0.075 + up * 0.34, 0.02 - up * 0.24)
	p.toe_l = Vector3(0.2, -0.9 * up, 1)
	p.toe_r = Vector3(-0.2, -1.3 * up, 1)
	# From the chest straight up over the head.
	p.hand_l = Vector3(0.24, 1.36, 0.30).lerp(Vector3(0.46, 2.16, 0.04), smoothstep(0.0, 0.8, up))
	p.hand_r = Vector3(-0.24, 1.40, 0.30).lerp(Vector3(-0.40, 2.24, 0.08), smoothstep(0.0, 0.7, up))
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


## The umpire. 0 looks on, 1 four, 2 six, 3 out, 4 wide, 5 leg, 6 not out. `u`: seconds since he began.
static func umpire(what: int, u: float, sway := 0.0) -> Pose:
	var p := stand(sway, 0)
	p.hand_l = Vector3(0.05, 0.86, -0.15)                                 # hands on his back
	p.hand_r = Vector3(-0.05, 0.90, -0.15)
	p.elbow_l = Vector3(0.9, 0.0, -0.5)
	p.elbow_r = Vector3(-0.9, 0.0, -0.5)
	if what == 0:
		return p
	var q := stand(sway, 0)
	match what:
		1:
			var w := sin(u * 6.2)
			q.hand_r = Vector3(-0.18 + 0.30 * w, 1.08 + 0.05 * absf(w), 0.42)
			q.elbow_r = Vector3(-0.8, -0.3, 0.2)
		2:
			q.hand_l = Vector3(0.24, 2.02, 0.04)
			q.hand_r = Vector3(-0.24, 2.02, 0.04)
			q.elbow_l = Vector3(1, 0.2, 0)
			q.elbow_r = Vector3(-1, 0.2, 0)
		3:
			q.hand_r = Vector3(-0.20, 1.92, 0.22)
			q.elbow_r = Vector3(-0.9, 0.1, 0.1)
			q.fist = 0.6
		4:
			q.hand_l = Vector3(0.74, 1.42, 0.05)
			q.hand_r = Vector3(-0.74, 1.42, 0.05)
		5:
			q.hand_r = Vector3(-0.12, 0.62 + 0.04 * sin(u * 9.0), 0.36)
			q.chest_turn.x += 0.35
			q.knee_r = q.knee_r
		6:
			q.look = q.look + Vector3(0.5 * sin(u * 7.0), 0, 0)
	var k := smoothstep(0.0, 0.30, u) * (1.0 - smoothstep(1.35, 1.75, u))
	var o := Pose.new()
	o.mix(p, q, k)
	return o


## Down on one knee, both hands at the left shoe.
static func tie_shoe(t: float) -> Pose:
	var p := stand(0.0)
	p.hips += Vector3(0.0, -0.53, -0.02)
	p.foot_l = Vector3(0.10, p.foot_l.y, 0.24)
	p.foot_r = Vector3(-0.13, p.foot_r.y + 0.07, -0.34)
	p.chest_turn = Vector3(1.30, 0.05, 0.0)
	p.hips_turn = Vector3(0.74, 0.0, 0.0)
	p.reach_l = 0.65
	p.reach_r = 0.65
	p.fist = 0.66
	# Round and round, then both ends apart, and between two knots he looks up at whoever he talks to.
	var pull := smoothstep(0.55, 0.70, fmod(t * 0.62, 1.0)) * (1.0 - smoothstep(0.86, 1.0, fmod(t * 0.62, 1.0)))
	var tug := 0.012 * sin(t * 12.0) * (1.0 - pull) + 0.126 * pull
	p.hand_l = Vector3(0.207 + tug, 0.194 + 0.062 * pull + 0.012 * cos(t * 7.0) * (1.0 - pull), 0.375)
	p.hand_r = Vector3(0.026 - tug, 0.194 + 0.062 * pull - 0.012 * cos(t * 7.0) * (1.0 - pull), 0.375)
	p.point_l = Vector3(-0.55, -0.80, -0.25).normalized()
	p.point_r = Vector3(0.55, -0.80, -0.25).normalized()
	p.elbow_l = Vector3(0.8, 0.2, -0.2)
	p.elbow_r = Vector3(-0.8, 0.2, -0.2)
	p.look = Vector3(0.10, 0.10, 0.40).lerp(Vector3(0.35, 0.95, 1.30), smoothstep(0.62, 0.80, fmod(t * 0.62, 1.0)) * (1.0 - smoothstep(0.90, 1.0, fmod(t * 0.62, 1.0))))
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


## The back of the hand goes over the eyes, once, quickly, so that nobody sees it.
static func wipe(t: float, sway := 0.0) -> Pose:
	var p := stand(sway)
	var k := smoothstep(0.15, 0.55, t) * (1.0 - smoothstep(1.45, 1.95, t))
	var over := smoothstep(0.6, 1.4, t)
	var q := p.copy()
	q.hand_r = Vector3(lerpf(0.010, -0.085, over), 1.490, 0.185)
	q.point_r = Vector3(0.80, 0.50, 0.10).normalized()
	q.grip_r = Vector3(0.1, -0.2, 1.0).normalized()
	q.elbow_r = Vector3(-0.90, -0.45, 0.30)
	q.chest_turn += Vector3(0.10, 0.10, 0.0)
	p.mix(p.copy(), q, k)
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
static func run_with_bat(phase: float, speed: float, low := 0.0) -> Pose:
	# How the quick ones run between the sticks: he shoots out low and comes up over the first metres, the knees high, the heels up behind,
	# the elbows bent. The bat goes with the arm: forward its toe comes up, back it points to the ground.
	var p := run(phase, speed)
	var fast := smoothstep(1.2, 5.5, speed)
	p.hips_turn.x += (0.06 + 0.20 * low) * fast
	p.chest_turn.x += (0.07 + 0.42 * low) * fast
	p.hips.y -= 0.075 * low * fast
	p.look = Vector3(0, lerpf(1.35, 0.55, low * fast), 9)
	var arm := -sin((phase + 0.5) * TAU + 0.15) * fast                # against the right leg
	var ahead := maxf(0.0, arm)
	var behind := maxf(0.0, -arm)
	var still := Vector3(-0.30, 0.86, 0.13)
	p.bat_at = still.lerp(Vector3(-0.27 + 0.07 * ahead, 1.00 + 0.17 * ahead + 0.02 * behind - 0.10 * low, 0.15 + 0.25 * ahead - 0.24 * behind), fast)
	var dip := lerpf(1.12, 0.62 - 0.55 * ahead + 0.52 * behind, fast)  # how far the blade points down
	p.bat_down = Vector3(-0.13, -sin(dip), cos(dip)).normalized()
	p.bat_face = Vector3(1, 0, 0)
	p.elbow_r = Vector3(-0.45, -0.35, -1)
	return p


## The last metres: he goes down while he runs, the arm gets long, the toe of the bat runs along the ground over the line, and the legs
## never stop. `k` 0..1 is how far he is down, `deep` more of it when it is close.
static func reach_in(p: Pose, k: float, deep := 0.0) -> void:
	if k <= 0.0:
		return
	p.hips.y -= (0.085 + 0.09 * deep) * k
	p.hips.z -= 0.05 * k
	p.hips_turn += Vector3(0.20 + 0.12 * deep, 0.16, 0.0) * k
	p.chest_turn += Vector3(0.34 + 0.26 * deep, 0.42, -0.05) * k
	p.look = p.look.lerp(Vector3(0.0, 0.45, 5.0), k)
	p.bat_at = p.bat_at.lerp(Vector3(-0.13, 0.56 - 0.06 * deep, 0.70 + 0.04 * deep), k)
	p.bat_down = p.bat_down.lerp(Vector3(0.02, -0.56 + 0.06 * deep, 0.82), k).normalized()
	p.elbow_r = p.elbow_r.lerp(Vector3(-0.5, 0.1, -0.6), k)
	p.reach_r = k
	p.hand_l = p.hand_l.lerp(Vector3(0.42, 0.98, -0.28), 0.65 * k)


## He is in. The steps get shorter, he comes up, the bat hangs at his side and he gets his breath back.
static func ran_in(t: float) -> Pose:
	var breath := sin(t * 5.2)
	var p := at_ease(9.0, 0.0)
	p.chest_turn.x += 0.16 + 0.025 * breath
	p.hips_turn.x += 0.05
	p.hand_l = Vector3(0.235, 0.985, 0.075)           # on the hip
	p.elbow_l = Vector3(1.0, 0.0, -0.35)
	p.hips.y += 0.004 * breath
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
			p.bat_at = low.lerp(Vector3(-0.25, 1.26, 0.27), up) + Vector3(-0.05, 0, 0.14) * sin(PI * up)
			p.bat_down = (low_way.lerp(Vector3(-0.06, 0.72, -0.70), up) + Vector3(0.10, 0.0, 0.75) * sin(PI * up)).normalized()      # up in front of him, then back on the shoulder
			p.elbow_r = Vector3(-0.8, -0.6, -0.1)
			p.hand_l = Vector3(0.27, 0.84, 0.05)
			p.elbow_l = Vector3(0.8, 0.0, -0.8)
	return p


## Between two runs. He comes in side on and low, on wide feet, the bat reaches over the line at the end of a long arm, and from the front
## foot he pushes himself back.
static func touch_in(phase: float) -> Pose:
	var p := run_with_bat(phase, 0.0)
	p.hips = Vector3(0.0, 0.60, -0.06)
	p.hips_turn = Vector3(0.30, 1.00, 0.0)
	p.chest_turn = Vector3(0.72, 0.92, 0.0)
	p.look = Vector3(3.5, 0.9, -5.0)                  # over his shoulder: is there one more?
	p.foot_l = Vector3(0.16, 0.075, -0.46)
	p.foot_r = Vector3(-0.02, 0.075, 0.40)
	p.toe_l = Vector3(1, 0, 0.10)
	p.toe_r = Vector3(1, 0, 0.55)
	p.knee_l = Vector3(1, 0, -0.35)
	p.knee_r = Vector3(1, 0, 0.55)
	p.bat_at = Vector3(-0.04, 0.50, 0.74)
	p.bat_down = Vector3(0.05, -0.50, 0.86).normalized()
	p.bat_face = Vector3(1, 0, 0)
	p.reach_r = 1.0
	p.elbow_r = Vector3(-0.4, 0.4, -0.6)
	p.hand_l = Vector3(0.52, 0.62, -0.10)
	p.elbow_l = Vector3(0.5, 0.2, -0.9)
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
