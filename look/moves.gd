class_name Moves
## All movements as key poses. Batting space: +x to the bowler, +z to the off side, y up.
## The batter is right handed here. A left hander is the mirrored pose.

const SWEET := 0.63        # from the top hand to the best place of the bat
const DOWNSWING := 0.090


# ---------------------------------------------------------------- batting

## Side on. The feet stand a little wider than the shoulders, both sets of toes point to the off side. Knees soft, weight on the balls of the
## feet, the back straight and leaning from the hips. The bat stands between the feet, close to the back toe. The eyes are level.
## `tap`: 0 the bat rests, 1 its toe is lifted off the ground.
static func stance(breath := 0.0, tap := 0.0) -> Pose:
	var p := Pose.new()
	p.hips = Vector3(-0.005, 0.785 + breath * 0.005, -0.625)
	p.hips_turn = Vector3(0.42, 0.05, 0.0)
	p.chest_turn = Vector3(0.58 - breath * 0.012, 0.13, -0.03)
	p.look = Vector3(15, 1.55, 0.2)
	p.foot_l = Vector3(0.255, 0.075, -0.52)
	p.foot_r = Vector3(-0.245, 0.075, -0.52)
	p.toe_l = Vector3(0.24, 0, 1)
	p.toe_r = Vector3(-0.03, 0, 1)
	p.knee_l = Vector3(0.26, 0, 1)
	p.knee_r = Vector3(-0.12, 0, 1)
	p.bat_at = Vector3(0.035, 0.790 + breath * 0.004, -0.215)
	p.bat_down = Vector3(-0.17 - 0.12 * tap, -0.80 + 0.03 * tap, 0.03).normalized()
	p.bat_face = Vector3(1, -0.2, 0.22)
	p.elbow_l = Vector3(0.8, -0.35, 0.45)
	p.elbow_r = Vector3(-0.8, -0.35, -0.35)
	p.reach_l = 0.6
	p.reach_r = 0.2
	return p


## The bowler comes: the hands go up to the back hip, the bat points over the slips with its face open to the off side, the front elbow
## stays relaxed, the front shoulder and the chin point to the bowler, the weight goes onto the balls of the feet.
static func ready(breath := 0.0) -> Pose:
	var p := stance(breath)
	p.hips = Vector3(-0.045, 0.765 + breath * 0.005, -0.625)
	p.hips_turn = Vector3(0.40, 0.0, 0.0)
	p.chest_turn = Vector3(0.50, -0.07 + breath * 0.012, -0.04)
	p.bat_at = Vector3(-0.150, 0.955 + breath * 0.008, -0.265)
	p.bat_down = Vector3(-0.62, 0.70, 0.34).normalized()
	p.bat_face = Vector3(0.05, -0.40, 1.0)
	p.elbow_l = Vector3(0.62, -0.75, 0.75)
	p.elbow_r = Vector3(-0.70, -0.62, -0.60)
	p.reach_l = 0.7
	p.reach_r = 0.2
	return p


## Before the shot the feet already go where the ball will be: forward to a full ball, back to a short one.
static func set_feet(length: int, ball_z: float) -> Pose:
	var p := ready(1.0)
	if length == BallRule.Length.SHORT:
		# Back and across, tall on the back foot, the hands go up with the ball.
		p.hips += Vector3(-0.22, 0.045, 0.06)
		p.hips_turn = Vector3(0.24, 0.02, 0.0)
		p.chest_turn = Vector3(0.34, -0.04, 0.02)
		p.foot_r = Vector3(-0.52, 0.075, -0.42)
		p.foot_l = Vector3(-0.06, 0.11, -0.50)
		p.toe_l = Vector3(0.25, -0.35, 1)
		p.bat_at += Vector3(-0.17, 0.10, 0.04)
	else:
		var step := 0.60 if length == BallRule.Length.FULL else 0.46
		# A long step to the ball: the head and the front shoulder lead, the front knee bends, the back heel comes up.
		p.hips += Vector3(0.22, -0.075, 0.04)
		p.hips_turn = Vector3(0.30, 0.10, 0.0)
		p.foot_l = Vector3(step, 0.10, clampf(ball_z - 0.30, -0.6, -0.12))
		p.toe_l = Vector3(0.75, 0.12, 0.7)
		p.toe_r = Vector3(0.10, -0.18, 1)
		p.foot_r.y = 0.09
		p.knee_l = Vector3(1.0, 0, 0.6)
		p.chest_turn = Vector3(0.44, 0.02, -0.10)
		p.bat_at += Vector3(0.11, 0.01, 0.10)
		p.elbow_l = Vector3(0.5, -0.5, 0.9)
	return p


enum Family { DRIVE, FLICK, PULL, CUT, LATE, SWEEP, SCOOP, BLOCK }


static func family(angle: float, length: int, stroke: int, height: float) -> int:
	if stroke == BallRule.Stroke.BLOCK:
		return Family.BLOCK
	if absf(angle) > 152.0:
		return Family.SCOOP
	if angle > 104.0:
		return Family.LATE
	if angle > 56.0:
		return Family.CUT
	if angle < -44.0:
		if length == BallRule.Length.SHORT or height > 0.62:
			return Family.PULL
		return Family.SWEEP if angle < -78.0 else Family.FLICK
	return Family.DRIVE


## The whole shot. `from` is the pose at the start of the flick, time 0 is the moment the bat meets the ball.
## `ball` is the place of the ball at that moment, in batting space.
static func shot(from: Pose, lead: float, ball: Vector3, angle: float, length: int, stroke: int, missed := false, name_ := "") -> Strip:
	var fam := family(angle, length, stroke, ball.y)
	if name_ == "reverse_sweep":
		fam = Family.SWEEP
	elif name_ in ["upper_cut", "slash"]:
		fam = Family.CUT
	elif name_ == "helicopter":
		fam = Family.DRIVE
	elif name_ == "glance":
		fam = Family.FLICK
	var a := deg_to_rad(angle)
	var d := Vector3(cos(a), 0, sin(a))                 # where the ball should go
	var flat := Vector3(-d.z, 0, d.x)                    # along a level bat that hits there
	var big := stroke == BallRule.Stroke.BIG
	var soft := stroke == BallRule.Stroke.PUSH or stroke == BallRule.Stroke.BLOCK
	var hit := set_feet(length, ball.z)
	hit.look = ball
	var level := 0.0                                     # 0 bat upright, 1 bat level
	match fam:
		Family.DRIVE:
			level = 0.16 + 0.10 * absf(sin(a))
			hit.hips = Vector3(ball.x * 0.35 + 0.13, 0.80, -0.44)
			hit.hips_turn = Vector3(0.24, 0.55 - a * 0.35, 0.06)
			hit.chest_turn = Vector3(0.50, 0.46 - a * 0.40, 0.16)
			hit.foot_r = Vector3(-0.27, 0.10, -0.53)
			hit.toe_r = Vector3(0.35, -0.35, 1)
		Family.FLICK:
			level = 0.42
			hit.hips = Vector3(0.10, 0.80, -0.47)
			hit.hips_turn = Vector3(0.20, 0.85, 0.02)
			hit.chest_turn = Vector3(0.48, 0.85, 0.08)
			hit.foot_l = Vector3(0.40, 0.075, -0.40)
		Family.PULL:
			level = 1.0
			hit.hips = Vector3(-0.16, 0.84, -0.60)
			hit.hips_turn = Vector3(0.08, 1.05, 0.0)
			hit.chest_turn = Vector3(0.20, 0.86, 0.05)
			hit.foot_r = Vector3(-0.42, 0.075, -0.48)
			hit.foot_l = Vector3(0.02, 0.075, -0.86)
			hit.toe_l = Vector3(1, 0, 0.1)
		Family.CUT:
			level = 0.86
			hit.hips = Vector3(-0.20, 0.79, -0.50)
			hit.hips_turn = Vector3(0.26, -0.10, 0.0)
			hit.chest_turn = Vector3(0.52, -0.08, -0.06)
			hit.foot_r = Vector3(-0.44, 0.075, -0.34)
			hit.foot_l = Vector3(0.10, 0.075, -0.56)
			hit.toe_r = Vector3(-0.2, 0, 1)
		Family.LATE:
			level = 0.80
			hit.hips = Vector3(-0.18, 0.76, -0.50)
			hit.hips_turn = Vector3(0.28, -0.22, 0.0)
			hit.chest_turn = Vector3(0.62, -0.28, -0.05)
			hit.foot_r = Vector3(-0.42, 0.075, -0.36)
		Family.SWEEP:
			level = 0.95
			hit.hips = Vector3(0.05, 0.50, -0.50)
			hit.hips_turn = Vector3(0.18, 0.95, 0.0)
			hit.chest_turn = Vector3(0.50, 0.90, 0.10)
			hit.foot_l = Vector3(0.58, 0.075, -0.44)
			hit.toe_l = Vector3(1, 0, 0.25)
			hit.knee_l = Vector3(1, 0.4, 0.1)
			hit.foot_r = Vector3(-0.42, 0.12, -0.50)
			hit.toe_r = Vector3(0.4, -1.0, 0.1)
			hit.knee_r = Vector3(0.8, -1, 0.1)
		Family.SCOOP:
			level = 0.9
			hit.hips = Vector3(0.12, 0.62, -0.40)
			hit.hips_turn = Vector3(0.2, 1.2, 0.0)
			hit.chest_turn = Vector3(0.55, 1.2, 0.0)
			hit.foot_l = Vector3(0.52, 0.075, -0.42)
		Family.BLOCK:
			level = 0.0
			hit.hips = Vector3(0.24, 0.76, -0.40)
			hit.hips_turn = Vector3(0.32, 0.42, 0.05)
			hit.chest_turn = Vector3(0.62, 0.30, 0.14)
			hit.foot_l = Vector3(0.56, 0.075, clampf(ball.z - 0.24, -0.55, -0.10))
	match name_:
		"hook":                                           # tall on the back foot, eyes at the ball beside the face
			hit.hips += Vector3(-0.08, 0.06, 0.0)
			hit.chest_turn += Vector3(-0.16, 0.10, 0.05)
			hit.foot_l = Vector3(0.10, 0.30, -0.92)
			hit.toe_l = Vector3(0.9, -0.5, 0.2)
		"slog_sweep":                                     # the front leg clears, the back knee is on the ground
			hit.hips = Vector3(0.02, 0.46, -0.50)
			hit.foot_l = Vector3(0.46, 0.075, -0.78)
			hit.toe_l = Vector3(1, 0, -0.2)
			hit.chest_turn = Vector3(0.36, 0.70, 0.14)
		"reverse_sweep":
			hit.hips = Vector3(0.10, 0.50, -0.42)
			hit.hips_turn = Vector3(0.20, 0.35, 0.0)
			hit.chest_turn = Vector3(0.56, 0.10, -0.12)
			hit.foot_l = Vector3(0.60, 0.075, -0.22)
		"upper_cut":                                      # leaning away, the bat goes under the ball
			hit.hips += Vector3(-0.06, 0.05, -0.05)
			hit.chest_turn = Vector3(0.12, -0.05, -0.24)
		"slash":
			hit.hips += Vector3(0.04, 0.02, 0.0)
			hit.foot_l = Vector3(0.34, 0.09, -0.40)
		"inside_out":                                     # a step to the legs makes room, the chest opens
			hit.foot_l = Vector3(0.44, 0.075, -0.72)
			hit.foot_r += Vector3(0, 0, -0.16)
			hit.hips += Vector3(0.0, 0.0, -0.14)
			hit.chest_turn += Vector3(-0.08, 0.16, 0.10)
		"helicopter":                                     # deep in the crease, all wrists
			hit.hips = Vector3(-0.10, 0.70, -0.48)
			hit.chest_turn = Vector3(0.62, 0.40, 0.10)
			hit.foot_l = Vector3(0.30, 0.075, -0.62)
			hit.foot_r = Vector3(-0.36, 0.075, -0.50)
		"back_punch":
			hit.hips += Vector3(-0.30, 0.06, 0.0)
			hit.foot_r = Vector3(-0.52, 0.12, -0.46)
			hit.toe_r = Vector3(0.1, -0.4, 1)
			hit.foot_l = Vector3(-0.12, 0.075, -0.52)
		"glance":                                         # an upright bat in front of the pads, only the wrists turn
			level = 0.10
			hit.hips = Vector3(0.12, 0.79, -0.50)
			hit.hips_turn = Vector3(0.28, 0.45, 0.0)
			hit.chest_turn = Vector3(0.46, 0.42, 0.02)
			hit.foot_l = Vector3(0.40, 0.075, -0.42)
	# A ball at the legs: the batter makes room for his arms.
	var room := minf(0.0, ball.z - 0.05) * 0.85
	hit.hips.z += room
	hit.foot_l.z += room
	hit.foot_r.z += room * 0.6
	# The bat at the ball.
	var down := (Vector3(-0.10, -1.0, 0.0) * (1.0 - level) + (flat + Vector3(0, -0.22, 0)) * level).normalized()
	var face := d
	if fam == Family.CUT or fam == Family.LATE:
		# The bat reaches out to the off side, the wrists turn its face. The hands stay near the body.
		down = down.lerp(Vector3(-0.42, -0.34, 0.84), 0.75 if fam == Family.CUT else 1.0).normalized()
	if fam == Family.SCOOP:
		down = Vector3(0.90, -0.42, 0.10).normalized()
		face = Vector3(0.35, 1.0, 0.0)
	elif fam == Family.BLOCK:
		down = Vector3(-0.30, -1.0, 0.05).normalized()
		face = Vector3(1, -0.3, 0)
	elif big:
		face = d + Vector3(0, 0.45, 0)
	if name_ == "upper_cut":
		face = Vector3(0.1, 0.95, 0.5)
	elif name_ == "slog_sweep":
		face = d + Vector3(0, 0.55, 0)
	if name_ == "glance":
		face = Vector3(0.45, -0.05, -0.9)
	hit.bat_down = down
	hit.bat_face = face
	hit.bat_at = ball - down * SWEET - face.normalized() * 0.045
	hit.elbow_l = Vector3(0.75, 0.35, 0.3) if level < 0.5 else Vector3(0.2, -0.3, 0.6)
	hit.elbow_r = Vector3(-0.5, -0.8, 0.0)
	hit.reach_l = 1.0
	hit.reach_r = 1.0

	# Halfway down: hands lead, the toe of the bat still hangs back.
	var mid := Pose.new()
	mid.mix(from, hit, 0.55)
	mid.bat_at = from.bat_at.lerp(hit.bat_at, 0.62)
	if level < 0.5:
		mid.bat_down = Vector3(-0.92, -0.45, 0.06).normalized()
	else:
		mid.bat_down = (down.rotated(Vector3.UP, 0.95 * (-1.0 if angle > 0.0 else 1.0)) + Vector3(-0.25, 0.10, 0)).normalized()
	mid.look = ball

	# After the ball.
	var after := hit.copy()
	var finish := hit.copy()
	var far := d * 12.0 + Vector3(0, 1.0 if not big else 5.0, 0)
	if fam == Family.BLOCK:
		after.bat_at += Vector3(0.03, -0.01, 0)
		finish = after.copy()
	elif level < 0.5:
		var carry := 0.35 if soft else 1.0
		after.bat_down = (d * 0.80 + Vector3(0, -0.62, 0)).normalized().lerp(down, 1.0 - carry * 0.9).normalized()
		after.bat_at = hit.bat_at + d * 0.20 * carry + Vector3(0, 0.06, 0)
		after.hips += Vector3(0.06, 0.02, 0)
		if soft:
			finish.bat_down = (d * 0.62 + Vector3(0, -0.80, 0)).normalized()
			finish.bat_at = hit.bat_at + d * 0.20 + Vector3(0, 0.10, 0)
		elif big:
			# All the way round, hands above the front shoulder, the bat falls behind the back.
			finish.bat_at = finish.hips + Vector3(0.16, 0.74, -0.16)
			finish.bat_down = Vector3(-0.62, 0.05, -0.75).normalized()
			finish.hips += Vector3(0.10, 0.07, 0.0)
			finish.hips_turn = Vector3(0.0, 1.10 - a * 0.4, 0.0)
			finish.chest_turn = Vector3(-0.10, 1.45 - a * 0.5, 0.0)
			finish.foot_r = Vector3(-0.16, 0.14, -0.50)
			finish.toe_r = Vector3(0.7, -0.9, 0.5)
		else:
			# High hands, the bat points where the ball went.
			finish.bat_at = finish.hips + Vector3(0.36, 0.60, 0.16) + d * 0.06
			finish.bat_down = (d * 0.62 + Vector3(-0.10, 0.80, -0.22)).normalized()
			finish.hips += Vector3(0.10, 0.03, 0.0)
			finish.chest_turn += Vector3(-0.22, 0.40, 0.0)
			finish.foot_r = Vector3(-0.22, 0.12, -0.52)
			finish.toe_r = Vector3(0.6, -0.7, 0.7)
	elif fam == Family.SCOOP:
		after.bat_down = Vector3(0.55, 0.65, 0.05).normalized()
		after.bat_at += Vector3(-0.05, 0.16, 0)
		finish.bat_down = Vector3(-0.25, 0.95, 0.05).normalized()
		finish.bat_at = finish.hips + Vector3(0.10, 0.66, 0.24)
		finish.hips += Vector3(0, 0.10, 0)
	else:
		var turn := -1.0 if angle > 0.0 else 1.0
		var carry2 := 0.45 if soft or fam == Family.LATE else 1.0
		# The level bat goes on round the body.
		after.bat_down = (down.rotated(Vector3.UP, 0.95 * turn * -carry2) + Vector3(0, 0.12, 0)).normalized()
		if fam == Family.LATE:
			after.bat_down = Vector3(-0.62, -0.20, 0.72).normalized()
		after.bat_at = hit.bat_at + d * 0.14 * carry2
		finish.bat_down = (down.rotated(Vector3.UP, 2.05 * turn * -carry2) + Vector3(0, 0.45 * carry2, 0)).normalized()
		if fam == Family.CUT:
			finish.bat_at = finish.hips + Vector3(0.26, 0.56, 0.24)
			finish.bat_down = Vector3(0.55, 0.62, 0.42).lerp(after.bat_down, 1.0 - carry2).normalized()
			finish.chest_turn += Vector3(-0.10, 0.45 * carry2, 0)
		elif fam == Family.LATE:
			finish.bat_at = hit.bat_at + Vector3(-0.06, 0.03, 0.02)
			finish.bat_down = Vector3(-0.80, 0.02, 0.55).normalized()
		else:
			finish.bat_at = finish.hips + Vector3(0.10, 0.62 if fam == Family.PULL else 0.58, -0.22)
			finish.bat_down = Vector3(-0.45, 0.25, -0.85).lerp(after.bat_down, 1.0 - carry2).normalized()
			finish.hips_turn += Vector3(0, 0.35 * carry2, 0)
			finish.chest_turn += Vector3(-0.06, 0.70 * carry2, 0)
			finish.foot_r += Vector3(0.05, 0.04, -0.06)
			finish.toe_r = Vector3(0.9, -0.5, 0.2)
	match name_:
		"helicopter":
			# The bat goes on in a circle over the head.
			after.bat_at = hit.hips + Vector3(0.30, 0.42, 0.22)
			after.bat_down = Vector3(0.62, 0.70, 0.30).normalized()
			finish.hips = Vector3(0.0, 0.84, -0.50)
			finish.chest_turn = Vector3(-0.05, 1.05, 0.0)
			finish.hips_turn = Vector3(0.0, 0.85, 0.0)
			finish.bat_at = finish.hips + Vector3(0.10, 0.92, -0.02)
			finish.bat_down = Vector3(-0.42, 0.42, -0.80).normalized()
		"slog_sweep", "hook", "pick_up":
			finish.bat_at = finish.hips + Vector3(0.10, 0.80 if name_ != "slog_sweep" else 0.72, -0.18)
			finish.bat_down = Vector3(-0.55, 0.32, -0.76).normalized()
		"reverse_sweep":
			after.bat_down = Vector3(0.10, -0.10, 0.98).normalized()
			after.bat_at = hit.bat_at + Vector3(-0.02, 0.04, 0.12)
			finish.bat_at = finish.hips + Vector3(0.16, 0.50, 0.30)
			finish.bat_down = Vector3(-0.55, 0.30, 0.78).normalized()
			finish.chest_turn += Vector3(-0.10, -0.75, 0.0)
			finish.hips_turn.y = 0.2
		"upper_cut":
			after.bat_down = Vector3(-0.10, 0.55, 0.82).normalized()
			after.bat_at = hit.bat_at + Vector3(-0.02, 0.16, 0.06)
			finish.bat_at = finish.hips + Vector3(0.06, 0.74, 0.26)
			finish.bat_down = Vector3(-0.35, 0.90, 0.25).normalized()
			finish.hips += Vector3(-0.04, 0.04, 0.0)
		"glance":
			after.bat_down = Vector3(0.10, -0.95, -0.22).normalized()
			after.bat_at = hit.bat_at + Vector3(0.03, 0.03, -0.02)
			after.bat_face = Vector3(0.0, -0.1, -1.0)
			finish.bat_down = Vector3(0.22, -0.86, -0.40).normalized()
			finish.bat_at = hit.bat_at + Vector3(0.05, 0.10, 0.0)
			finish.bat_face = Vector3(-0.4, -0.1, -0.9)
			finish.chest_turn = hit.chest_turn + Vector3(-0.08, 0.28, 0.0)
	after.look = far if not missed else ball + Vector3(-1.5, 0, 0)
	finish.look = far * 1.5 if not missed else Vector3(-3.0, 0.4, 0.4)
	var rest := finish.copy()
	rest.bat_at = rest.hips + Vector3(0.22, 0.30, 0.30)
	rest.bat_down = Vector3(0.30, -0.80, 0.35).normalized()
	rest.hips = Vector3(rest.hips.x, 0.85, -0.52)
	rest.hips_turn = Vector3(0.02, 0.9, 0)
	rest.chest_turn = Vector3(0.08, 1.0, 0)
	rest.foot_l.y = 0.075
	rest.foot_r = Vector3(-0.20, 0.075, -0.52)
	rest.toe_r = Vector3(0.7, 0, 0.7)
	rest.toe_l = Vector3(0.9, 0, 0.4)
	rest.knee_r = Vector3(0.8, 0, 0.5)
	rest.knee_l = Vector3(0.9, 0, 0.3)
	var s := Strip.new()
	s.key(-lead, from.copy())
	s.key(-lead * 0.42, mid)
	s.key(0.0, hit)
	s.key(0.075, after)
	if name_ == "helicopter":
		var top := finish.copy()
		top.bat_at = finish.hips + Vector3(0.16, 0.96, 0.10)
		top.bat_down = Vector3(0.25, 0.80, -0.50).normalized()
		s.key(0.16, top)
	s.key(0.27, finish)
	s.key(0.62, finish.copy())
	s.key(1.05, rest)
	return s


# ---------------------------------------------------------------- running, for everyone

## Where one foot goes in one round of running, from the moment it touches the ground: place in the round, z, y, how the shoe points.
## It lands a little in front of the hips, rolls off far behind them, the heel comes up to the seat, the knee drives forward.
const SPRINT := [[0.0, 0.34, 0.075, 0.16], [0.14, -0.08, 0.075, 0.0], [0.30, -0.56, 0.165, -1.0], [0.42, -0.64, 0.42, -2.2], [0.55, -0.30, 0.58, -1.6], [0.70, 0.18, 0.47, -0.45], [0.86, 0.50, 0.26, 0.12]]
const JOG := [[0.0, 0.17, 0.075, 0.14], [0.17, -0.06, 0.075, 0.0], [0.38, -0.32, 0.145, -0.8], [0.50, -0.33, 0.25, -1.3], [0.62, -0.14, 0.29, -0.9], [0.76, 0.12, 0.22, -0.25], [0.89, 0.24, 0.13, 0.12]]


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
	var a := run(0.12, 6.0)                                # last running step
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


static func stand(sway := 0.0) -> Pose:
	var p := Pose.new()
	p.hips = Vector3(sway * 0.02, 0.86, 0)
	p.hips_turn = Vector3(0, 0, sway * 0.03)
	p.chest_turn = Vector3(0.06, sway * 0.03, -sway * 0.03)
	p.hand_l = Vector3(0.26, 0.82, 0.10)
	p.hand_r = Vector3(-0.26, 0.82, 0.10)
	p.look = Vector3(0, 1.4, 12)
	p.fist = 0.22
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
	p.grip_r = -p.bat_down
	p.hand_r = Rig.wrist_for(p.bat_at + p.bat_down * 0.06, p.point_r, -p.bat_down, 1)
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
		var way := Vector3(-0.55 * side, -0.05, 0.80).normalized()
		var at := p.bat_at + p.bat_down * (0.02 if i == 0 else 0.13)
		var wrist := Rig.wrist_for(at, way, -p.bat_down, i)
		if i == 0:
			p.point_l = way
			p.grip_l = -p.bat_down
			p.hand_l = wrist
			p.elbow_l = Vector3(0.9, -0.5, -0.2)
		else:
			p.point_r = way
			p.grip_r = -p.bat_down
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
