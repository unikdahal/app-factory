class_name Batting
## The shots as movements. Batting space: +x to the bowler, +z to the off side, y up. The batter is right handed; a left hander is mirrored.
##
## Each shot is built around the place where bat and ball meet. From there it follows where the hands are, from the hands where the hips
## are, from the hips where the feet are. In time it is the other way round: the hips turn first, then the chest, then the arms come, and the
## bat comes last and is the fastest. That chain is what makes a hit look strong.
##
## Key moments: `from` (feet set, bat up), slot (the hands drop close to the body, the bat still lags behind), hit, long (both arms straight
## after the ball), round (the bat comes up or goes round the body), finish, settle (the body lets go, nobody stands like a statue), rest.

const SLOT_ROLL := -0.3
const SWEET := 0.63                     # from the top hand to the best place of the bat

enum Kind { DRIVE, LOFT, PUNCH, FLICK, PULL, CUT, LATE, UPPER, SWEEP, REVERSE, SCOOP, BLOCK, GLANCE, HELI }

const KIND := {"block": Kind.BLOCK, "push": Kind.DRIVE, "glance": Kind.GLANCE, "straight_drive": Kind.DRIVE, "cover_drive": Kind.DRIVE, "on_drive": Kind.DRIVE,
	"square_drive": Kind.DRIVE, "back_punch": Kind.PUNCH, "flick": Kind.FLICK, "cut": Kind.CUT, "late_cut": Kind.LATE, "slash": Kind.CUT, "pull": Kind.PULL,
	"sweep": Kind.SWEEP, "reverse_sweep": Kind.REVERSE, "ramp": Kind.SCOOP, "lofted_straight": Kind.LOFT, "lofted_on": Kind.LOFT, "inside_out": Kind.LOFT,
	"pick_up": Kind.FLICK, "hook": Kind.PULL, "upper_cut": Kind.UPPER, "slog_sweep": Kind.SWEEP, "scoop": Kind.SCOOP, "helicopter": Kind.HELI}


static func _dir(a: float) -> Vector3:
	return Vector3(cos(a), 0, sin(a))


## As near to `want` as a foot comes in this short time.
static func _step(was: Vector3, want: Vector3, most: float) -> Vector3:
	var v := want - was
	v.y = 0.0
	var p := was + v.limit_length(most)
	p.y = want.y
	return p


static func shot(from: Pose, lead: float, ball: Vector3, angle: float, stroke: int, missed: bool, name_: String) -> Strip:
	var kind: int = KIND.get(name_, Kind.DRIVE)
	var a := deg_to_rad(angle)
	var d := _dir(a)
	var big := stroke == BallRule.Stroke.BIG
	var soft := stroke == BallRule.Stroke.PUSH or stroke == BallRule.Stroke.BLOCK
	var x := clampf(ball.x, -0.25, 0.45)
	var y := ball.y
	var z := clampf(ball.z, -0.35, 0.75)
	var hit := from.copy()
	hit.look = ball
	hit.loose = 0.0
	hit.reach_l = 1.0
	hit.reach_r = 1.0
	hit.elbow_l = Vector3(0.75, 0.10, 0.35)
	hit.elbow_r = Vector3(-0.45, -0.85, 0.05)
	hit.toe_l = Vector3(0.80, 0, 0.60)
	hit.toe_r = Vector3(0.25, -0.30, 1)
	hit.knee_l = Vector3(0.9, 0, 0.6)
	hit.knee_r = Vector3(0.45, 0, 1)
	var sweet := SWEET
	var down := Vector3(-0.14, -1, 0)
	var face := _dir(a * 0.85)
	var foot_l := Vector3()
	var foot_r := Vector3()
	var slot := Pose.new()
	var slot_down := Vector3(-0.90, 0.02, 0.10)
	var slot_at := Vector3(-0.08, 0.17, 0.25)          # from the hips
	# Where everything goes after the ball, all places seen from the hips.
	var long_at := Vector3()                             # from the hands at the hit
	var long_down := Vector3()
	var round_at := Vector3()
	var round_down := Vector3()
	var end_at := Vector3()
	var end_down := Vector3()
	var end_hips := Vector3()                            # how far the hips go on
	var end_turn := Vector2()                            # hips, chest: how far they go on turning
	var end_lean := 0.0
	var end_foot_r := Vector3()
	var end_toe_r := Vector3(0.65, -0.8, 0.6)
	match kind:
		Kind.DRIVE, Kind.LOFT, Kind.HELI:
			var side := absf(sin(a))
			down = Vector3(-0.16, -1.0, 0.0).lerp(Vector3(-d.z, -0.34, d.x), 0.10 + 0.22 * side * side)
			if name_ == "square_drive":
				down = Vector3(-0.46, -0.70, 0.52)
			foot_l = Vector3(x + 0.25, 0.075, z - (0.24 if a > -0.2 else 0.40))
			foot_r = Vector3(-0.27, 0.095, -0.52)
			hit.hips = Vector3(x - 0.07, 0.755 if name_ != "square_drive" else 0.68, z - 0.56)
			hit.hips_turn = Vector3(0.26, 0.52 - a * 0.36, 0.06)
			hit.chest_turn = Vector3(0.50, 0.30 - a * 0.42, 0.14)
			long_at = d * 0.21 + Vector3(0, 0.08, 0)
			long_down = d * 0.86 + Vector3(0, -0.50, 0)
			round_at = Vector3(0.40, 0.56, 0.14) + d * 0.10
			round_down = d * 0.80 + Vector3(0, 0.58, 0)
			if a > 0.30:
				# Over the front shoulder.
				end_at = Vector3(0.36, 0.56, 0.06)
				end_down = Vector3(-0.42, 0.74, -0.52)
			else:
				# The full face to the bowler, the front elbow high.
				end_at = Vector3(0.33, 0.62, 0.05)
				end_down = Vector3(0.12, 0.97, -0.20)
			end_hips = Vector3(0.10, 0.035, 0.02)
			end_turn = Vector2(0.28, 0.42)
			end_lean = -0.26
			end_foot_r = Vector3(0.07, 0.05, 0.0)
			if soft:
				long_at = d * 0.12 + Vector3(0, 0.03, 0)
				long_down = d * 0.42 + Vector3(0, -0.90, 0)
				round_at = Vector3()
				end_turn = Vector2(0.05, 0.10)
				end_lean = -0.04
				end_hips = Vector3(0.04, 0.0, 0.0)
				end_foot_r = Vector3(0.0, 0.02, 0.0)
				end_toe_r = Vector3(0.35, -0.45, 1)
			elif kind != Kind.DRIVE:
				# All the way through: hands high over the front shoulder, the bat falls down behind the back, he stands tall on the front leg.
				face = (_dir(a * 0.85) + Vector3(0, 0.40, 0))
				hit.chest_turn += Vector3(-0.10, 0.0, 0.06)
				hit.hips.y += 0.03
				long_at = d * 0.24 + Vector3(0, 0.17, 0)
				long_down = d * 0.92 + Vector3(0, -0.10, 0)
				round_at = Vector3(0.38, 0.68, 0.04)
				round_down = d * 0.35 + Vector3(-0.10, 0.92, -0.20)
				end_at = Vector3(0.25, 0.68, -0.05)
				end_down = Vector3(-0.72, -0.10, -0.55)
				end_hips = Vector3(0.12, 0.10, 0.02)
				end_turn = Vector2(0.62, 1.05)
				end_lean = -0.52
				end_foot_r = Vector3(0.13, 0.10, 0.03)
				end_toe_r = Vector3(0.8, -1.0, 0.4)
				if name_ == "inside_out":
					foot_l.z -= 0.30
					foot_r.z -= 0.14
					hit.hips.z -= 0.16
					end_turn = Vector2(0.45, 0.75)
				if kind == Kind.HELI:
					# Deep in the crease, all wrists: the bat goes on in a circle over the head.
					foot_l = Vector3(x + 0.12, 0.075, z - 0.66)
					foot_r = Vector3(-0.36, 0.075, -0.52)
					hit.hips = Vector3(x - 0.20, 0.72, z - 0.62)
					hit.chest_turn = Vector3(0.62, 0.34, 0.08)
					round_at = Vector3(0.30, 0.86, 0.12)
					round_down = Vector3(0.55, 0.80, -0.10)
					end_at = Vector3(0.10, 0.90, 0.02)
					end_down = Vector3(-0.62, 0.26, -0.62)
		Kind.PUNCH:
			sweet = 0.50
			down = Vector3(-0.30, -0.95, 0.04)
			foot_r = Vector3(x - 0.52, 0.085, -0.44)
			foot_l = Vector3(x - 0.20, 0.10, -0.52)
			hit.hips = Vector3(x - 0.30, 0.865, z - 0.56)
			hit.hips_turn = Vector3(0.14, 0.28, 0.02)
			hit.chest_turn = Vector3(0.26, 0.22 - a * 0.30, 0.10)
			hit.toe_r = Vector3(0.05, -0.12, 1)
			hit.toe_l = Vector3(0.45, -0.28, 0.9)
			hit.knee_l = Vector3(0.5, 0, 1)
			long_at = d * 0.18 + Vector3(0, 0.05, 0)
			long_down = d * 0.74 + Vector3(0, -0.66, 0)
			round_at = Vector3(0.44, 0.50, 0.24)
			round_down = d * 0.95 + Vector3(0, 0.15, 0)
			end_at = Vector3(0.40, 0.54, 0.18)
			end_down = d * 0.62 + Vector3(0, 0.78, -0.05)
			end_hips = Vector3(0.05, 0.015, 0.0)
			end_turn = Vector2(0.12, 0.26)
			end_lean = -0.14
			end_foot_r = Vector3(0.02, 0.03, 0)
			end_toe_r = Vector3(0.25, -0.35, 1)
		Kind.FLICK, Kind.GLANCE:
			down = Vector3(-0.16, -1.0, -0.06)
			face = _dir(a * 0.50)
			foot_l = Vector3(x + 0.22, 0.075, z - 0.44)
			foot_r = Vector3(-0.27, 0.085, -0.56)
			hit.hips = Vector3(x - 0.08, 0.80, z - 0.63)
			hit.hips_turn = Vector3(0.20, 0.70, 0.02)
			hit.chest_turn = Vector3(0.46, 0.52, 0.04)
			hit.toe_l = Vector3(0.95, 0, 0.40)
			long_at = Vector3(0.10, 0.07, -0.03)
			long_down = Vector3(0.62, -0.62, -0.42)
			round_at = Vector3(0.32, 0.44, 0.10)
			round_down = Vector3(0.45, 0.45, -0.75)
			end_at = Vector3(0.27, 0.56, 0.02)
			end_down = Vector3(-0.10, 0.88, -0.45)
			end_hips = Vector3(0.06, 0.03, -0.02)
			end_turn = Vector2(0.40, 0.72)
			end_lean = -0.26
			end_foot_r = Vector3(0.05, 0.04, 0.0)
			if name_ == "pick_up":
				face += Vector3(0, 0.35, 0)
				long_at = Vector3(0.12, 0.16, -0.06)
				long_down = Vector3(0.62, 0.05, -0.75)
				round_at = Vector3(0.24, 0.70, -0.06)
				round_down = Vector3(0.05, 0.75, -0.65)
				end_at = Vector3(0.10, 0.74, -0.14)
				end_down = Vector3(-0.80, -0.05, -0.30)
				end_turn = Vector2(0.70, 1.15)
				end_lean = -0.45
				end_hips = Vector3(0.08, 0.07, -0.03)
				end_foot_r = Vector3(0.10, 0.08, 0.02)
			elif kind == Kind.GLANCE:
				# An upright bat before the legs. Only the wrists turn.
				face = Vector3(0.55, -0.05, -0.80)
				hit.hips_turn.y = 0.56
				hit.chest_turn.y = 0.52
				hit.elbow_l = Vector3(0.75, -0.55, -0.35)
				hit.elbow_r = Vector3(-0.75, -0.75, 0.10)
				long_at = Vector3(0.03, 0.04, -0.01)
				long_down = Vector3(0.05, -0.95, -0.24)
				round_at = Vector3()
				end_turn = Vector2(0.10, 0.24)
				end_lean = -0.05
				end_hips = Vector3(0.02, 0.01, 0.0)
				end_foot_r = Vector3(0.0, 0.02, 0.0)
				end_toe_r = Vector3(0.35, -0.45, 1)
		Kind.PULL:
			# Back in the crease, the chest opens to the bowler, the arms are long, the bat comes from high to low and goes round him.
			var up := y > 1.05
			down = Vector3(0.76, -0.12 if not up else 0.02, 0.60)
			face = _dir(a * 0.52)
			if big:
				face += Vector3(0, 0.30, 0)
			foot_r = Vector3(x - 0.78, 0.085, z - 0.71)
			foot_l = Vector3(x - 0.36, 0.10, z - 1.07)
			hit.hips = Vector3(x - 0.74, 0.86, z - 0.84)
			hit.hips_turn = Vector3(0.10, 1.05, 0.0)
			hit.chest_turn = Vector3(0.16, 0.92, 0.04)
			hit.toe_l = Vector3(1, -0.15, 0.0)
			hit.toe_r = Vector3(0.65, -0.35, 0.8)
			hit.knee_l = Vector3(1, 0, 0)
			hit.elbow_l = Vector3(0.1, -0.35, -0.6)
			hit.elbow_r = Vector3(-0.35, -0.8, 0.30)
			slot_at = Vector3(-0.02, 0.44, 0.30)
			slot_down = Vector3(-0.35, 0.45, 0.80)
			long_at = Vector3(0.08, 0.0, -0.15)
			long_down = Vector3(0.62, -0.04, -0.74)
			round_at = Vector3(0.20, 0.52, -0.26)
			round_down = Vector3(-0.45, 0.22, -0.85)
			end_at = Vector3(-0.02, 0.66, -0.26)
			end_down = Vector3(-0.86, 0.20, 0.30)
			end_hips = Vector3(0.04, 0.0, -0.05)
			end_turn = Vector2(0.62, 1.02)
			end_lean = -0.14
			end_foot_r = Vector3(0.06, 0.05, -0.05)
			end_toe_r = Vector3(0.9, -0.75, -0.1)
			if name_ == "hook":
				hit.chest_turn.x = 0.02
				foot_l.y = 0.24
				hit.toe_l = Vector3(0.9, -0.45, -0.1)
				end_at = Vector3(-0.04, 0.78, -0.24)
				end_down = Vector3(-0.80, -0.10, 0.30)
				end_lean = -0.20
		Kind.CUT, Kind.LATE, Kind.UPPER:
			# The weight goes on the back leg toward the ball, the arms go out and down on top of it.
			down = Vector3(-0.30, -0.30, 0.90)
			face = _dir(a * 0.60)
			if big:
				face += Vector3(0, 0.35, 0)
			foot_r = Vector3(x - 0.42, 0.075, z - 0.68)
			foot_l = Vector3(x + 0.04, 0.085, z - 0.98)
			hit.hips = Vector3(x - 0.24, 0.79, z - 0.88)
			hit.hips_turn = Vector3(0.24, 0.02, 0.0)
			hit.chest_turn = Vector3(0.50, 0.05, -0.04)
			hit.toe_r = Vector3(-0.15, 0, 1)
			hit.toe_l = Vector3(0.30, -0.20, 1)
			hit.knee_r = Vector3(-0.1, 0, 1)
			hit.knee_l = Vector3(0.3, 0, 1)
			hit.elbow_l = Vector3(0.55, -0.35, 0.10)
			hit.elbow_r = Vector3(-0.60, -0.6, 0.0)
			slot_at = Vector3(-0.06, 0.40, 0.28)
			slot_down = Vector3(-0.80, 0.50, 0.25)
			long_at = Vector3(0.05, -0.01, 0.06)
			long_down = Vector3(0.42, -0.22, 0.86)
			round_at = Vector3(0.34, 0.44, 0.24)
			round_down = Vector3(0.80, 0.40, 0.20)
			end_at = Vector3(0.36, 0.50, 0.16)
			end_down = Vector3(-0.05, 0.75, -0.62)
			end_hips = Vector3(0.05, 0.03, 0.03)
			end_turn = Vector2(0.18, 0.62)
			end_lean = -0.28
			end_foot_r = Vector3(0, 0.0, 0)
			end_toe_r = Vector3(0.0, 0, 1)
			if name_ == "slash":
				hit.hips.x += 0.08
				foot_l = Vector3(x + 0.20, 0.08, z - 0.80)
			if kind == Kind.LATE:
				down = Vector3(-0.62, -0.42, 0.66)
				face = Vector3(0.10, 0.10, 1.0)
				hit.hips = Vector3(x - 0.10, 0.76, z - 0.80)
				hit.chest_turn = Vector3(0.62, -0.10, -0.05)
				foot_l.x += 0.06
				long_at = Vector3(-0.02, 0.0, 0.03)
				long_down = Vector3(-0.86, -0.22, 0.46)
				round_at = Vector3()
				end_turn = Vector2(0.0, -0.10)
				end_lean = -0.08
				end_hips = Vector3(0.0, 0.01, 0.0)
			elif kind == Kind.UPPER:
				# He leans away and lets the ball come under the bat.
				down = Vector3(-0.36, 0.02, 0.93)
				face = Vector3(0.05, 0.92, 0.40)
				hit.hips = Vector3(x - 0.30, 0.86, z - 0.94)
				hit.chest_turn = Vector3(0.12, 0.0, -0.10)
				slot_at = Vector3(-0.10, 0.34, 0.26)
				slot_down = Vector3(-0.85, 0.20, 0.45)
				long_at = Vector3(-0.02, 0.15, 0.03)
				long_down = Vector3(-0.42, 0.55, 0.72)
				round_at = Vector3(0.14, 0.74, 0.22)
				round_down = Vector3(-0.40, 0.90, 0.15)
				end_at = Vector3(0.26, 0.64, 0.20)
				end_down = Vector3(-0.45, 0.80, -0.38)
				end_turn = Vector2(0.10, 0.25)
				end_lean = -0.20
		Kind.SWEEP:
			# Down on the back knee, the front leg bent before him, the bat flat along the ground.
			down = Vector3(0.74, -0.26, 0.62)
			face = _dir(a * 0.52)
			hit.hips = Vector3(x - 0.55, 0.47, z - 0.74)
			hit.hips_turn = Vector3(0.18, 0.95, 0.0)
			hit.chest_turn = Vector3(0.50, 0.85, 0.08)
			foot_l = Vector3(x - 0.06, 0.075, z - 0.62)
			foot_r = Vector3(x - 0.98, 0.12, z - 0.72)
			hit.toe_l = Vector3(1, 0, 0.15)
			hit.knee_l = Vector3(1, 0.4, 0.05)
			hit.toe_r = Vector3(0.4, -1.0, 0.1)
			hit.knee_r = Vector3(0.8, -1, 0.1)
			hit.elbow_l = Vector3(0.1, -0.35, -0.6)
			slot_at = Vector3(-0.02, 0.36, 0.30)
			slot_down = Vector3(-0.40, 0.30, 0.86)
			long_at = Vector3(0.08, 0.02, -0.15)
			long_down = Vector3(0.62, -0.12, -0.76)
			round_at = Vector3(0.20, 0.48, -0.26)
			round_down = Vector3(-0.45, 0.24, -0.84)
			end_at = Vector3(0.00, 0.62, -0.26)
			end_down = Vector3(-0.86, 0.25, 0.25)
			end_hips = Vector3(0.05, 0.03, -0.03)
			end_turn = Vector2(0.35, 0.90)
			end_lean = -0.24
			end_foot_r = Vector3()
			end_toe_r = hit.toe_r
			if name_ == "slog_sweep":
				# The front leg makes room, everything goes up.
				face += Vector3(0, 0.42, 0)
				foot_l = Vector3(x - 0.14, 0.075, z - 0.98)
				hit.toe_l = Vector3(1, 0, -0.35)
				hit.chest_turn = Vector3(0.32, 0.80, 0.12)
				long_at.y += 0.12
				long_down.y = 0.18
				end_at = Vector3(0.0, 0.72, -0.24)
				end_down = Vector3(-0.80, -0.05, 0.25)
				end_lean = -0.34
				end_hips.y = 0.10
		Kind.REVERSE:
			down = Vector3(0.90, -0.28, -0.10)
			face = _dir(a * 0.75)
			hit.hips = Vector3(x - 0.66, 0.48, z - 0.42)
			hit.hips_turn = Vector3(0.18, 0.95, 0.0)
			hit.chest_turn = Vector3(0.52, 0.95, -0.05)
			foot_l = Vector3(x - 0.16, 0.075, z - 0.42)
			foot_r = Vector3(x - 1.06, 0.12, z - 0.60)
			hit.toe_l = Vector3(1, 0, 0.25)
			hit.knee_l = Vector3(1, 0.4, 0.15)
			hit.toe_r = Vector3(0.4, -1.0, 0.1)
			hit.knee_r = Vector3(0.8, -1, 0.1)
			slot_at = Vector3(0.18, 0.36, -0.02)
			slot_down = Vector3(0.35, 0.35, -0.85)
			long_at = Vector3(0.05, 0.03, 0.12)
			long_down = Vector3(0.55, -0.05, 0.82)
			round_at = Vector3(0.22, 0.48, 0.32)
			round_down = Vector3(-0.20, 0.50, 0.84)
			end_at = Vector3(0.12, 0.58, 0.34)
			end_down = Vector3(-0.66, 0.60, 0.30)
			end_turn = Vector2(-0.35, -0.75)
			end_lean = -0.22
			end_hips = Vector3(0.03, 0.03, 0.02)
			end_toe_r = hit.toe_r
		Kind.SCOOP:
			# Low in front of the ball, the face looks to the sky, the ball is helped on over his shoulder.
			down = Vector3(0.90, -0.40, 0.16)
			face = Vector3(0.38, 1.0, 0.0)
			sweet = 0.60
			hit.hips = Vector3(x - 0.68, 0.60, z - 0.44)
			hit.hips_turn = Vector3(0.20, 1.10, 0.0)
			hit.chest_turn = Vector3(0.50, 1.05, 0.0)
			foot_l = Vector3(x - 0.20, 0.075, z - 0.52)
			foot_r = Vector3(x - 0.92, 0.10, z - 0.48)
			hit.toe_l = Vector3(1, 0, 0.1)
			hit.toe_r = Vector3(0.7, -0.6, 0.5)
			slot_at = Vector3(0.26, 0.24, 0.16)
			slot_down = Vector3(0.85, -0.30, 0.35)
			long_at = Vector3(-0.02, 0.14, 0.0)
			long_down = Vector3(0.72, 0.52, 0.10)
			round_at = Vector3(0.24, 0.62, 0.06)
			round_down = Vector3(0.10, 0.98, 0.0)
			end_at = Vector3(0.22, 0.68, 0.02)
			end_down = Vector3(-0.38, 0.88, -0.10)
			end_turn = Vector2(0.0, 0.10)
			end_lean = -0.30
			end_hips = Vector3(0.0, 0.08, 0.0)
			end_toe_r = Vector3(0.7, -0.6, 0.5)
		Kind.BLOCK:
			# The head over the ball, soft hands, the bat before the front leg and leaning over the ball.
			down = Vector3(-0.32, -1.0, 0.04)
			face = Vector3(1, -0.3, 0)
			foot_l = Vector3(x + 0.22, 0.075, z - 0.24)
			foot_r = Vector3(-0.27, 0.095, -0.52)
			hit.hips = Vector3(x - 0.10, 0.745, z - 0.55)
			hit.hips_turn = Vector3(0.28, 0.42, 0.05)
			hit.chest_turn = Vector3(0.56, 0.26, 0.12)
			long_at = Vector3(0.02, -0.01, 0)
			long_down = down
			end_turn = Vector2(0.0, 0.04)
			end_lean = 0.0
			end_foot_r = Vector3()
			end_toe_r = hit.toe_r
	if kind in [Kind.DRIVE, Kind.LOFT, Kind.HELI, Kind.PUNCH, Kind.FLICK, Kind.GLANCE, Kind.BLOCK]:
		# A ball that comes high: with a bat that hangs straight down his hands would be before his eyes. He meets it higher up on the
		# blade and lets the bat lie across, so that the hands stay before his chest.
		sweet -= clampf(0.42 * (y - 0.42), 0.0, 0.20 if kind != Kind.PUNCH else 0.06)
		var upright := down.normalized()
		var top := 1.07 if kind != Kind.PUNCH else 1.24
		if soft or kind == Kind.BLOCK:
			top = maxf(top, minf(y + 0.30, 1.32))                  # a dead bat stays upright, the elbow is high
			# To a ball at his chest he stands up tall in the crease, on his toes, and drops the bat before his eyes.
			var tall := smoothstep(0.86, 1.14, y)
			top = lerpf(top, 1.47, tall)
			sweet = lerpf(sweet, 0.35, tall)
			hit.hips.y += 0.10 * tall
			hit.hips.x -= 0.10 * tall
			hit.chest_turn.x -= 0.26 * tall
			foot_l.x -= 0.34 * tall
			foot_l.y += 0.03 * tall
			foot_r.x -= 0.10 * tall
			hit.elbow_l = hit.elbow_l.lerp(Vector3(0.75, 0.35, 0.45), tall)
		var least := clampf((top - y) / sweet, 0.30, 1.0)
		if -upright.y > least:
			var wide := smoothstep(-0.20, 0.15, z)                  # to the off side there is room for it, on his legs the hands go ahead
			var ahead := -1.0 if kind == Kind.LOFT or kind == Kind.HELI else 1.0
			var out := Vector3(-ahead * (1.0 - wide) + upright.x * 0.6, 0.0, 0.25 + 0.75 * wide).normalized()
			down = out * sqrt(1.0 - least * least) - Vector3(0, least, 0)
			var by := (down - upright) * sweet
			by.y = 0.0
			hit.hips -= by * 0.72
			foot_l -= by * 0.62
			foot_r -= by * 0.45
			hit.chest_turn.x -= 0.10 * smoothstep(0.55, 0.95, y)
	if kind in [Kind.CUT, Kind.LATE, Kind.UPPER, Kind.SCOOP]:
		# Flat to a high ball, chopping down on a low one: the hands stay below the shoulders.
		var high := clampf((y - 1.13) / sweet, -0.62, 0.22)
		var flat := Vector3(down.x, 0, down.z).normalized() * sqrt(1.0 - high * high)
		down = flat + Vector3(0, high, 0)
	down = down.normalized()
	face = (face - down * face.dot(down)).normalized()
	hit.bat_down = down
	hit.bat_face = face
	hit.bat_at = ball - down * sweet - face * 0.045
	# The toe of the bat stays above the ground, also under a ball at his feet: he meets it nearer to the toe.
	hit.bat_at.y = maxf(hit.bat_at.y, 0.03 - down.y * 0.85)
	# Whoever swings late has no time to move his feet: he plays from where he stands, and the arms do the rest.
	var room := clampf(0.06 + 3.2 * lead, 0.16, 0.42)
	hit.foot_l = _step(from.foot_l, foot_l, room)
	hit.foot_r = _step(from.foot_r, foot_r, room)
	# Through the ball the front arm is nearly straight. It folds only when the hands have come up.
	var open_ := {Kind.DRIVE: Vector3(0.78, 0.98, 0.92), Kind.LOFT: Vector3(0.80, 1.0, 0.92), Kind.HELI: Vector3(0.78, 0.98, 0.84), Kind.PUNCH: Vector3(0.80, 0.98, 0.94),
		Kind.FLICK: Vector3(0.84, 0.96, 0.86), Kind.CUT: Vector3(0.84, 1.0, 0.90), Kind.UPPER: Vector3(0.84, 0.96, 0.80)}.get(kind, Vector3.ZERO) as Vector3
	hit.open = open_.x
	# The hips stay over the feet they have.
	var over := (hit.foot_l - foot_l) * 0.55 + (hit.foot_r - foot_r) * 0.45
	hit.hips += Vector3(over.x, 0, over.z) * 0.7
	var go := Vector3(hit.hips.x - from.hips.x, 0, hit.hips.z - from.hips.z)
	hit.hips -= go - go.limit_length(room * 0.80)

	if kind in [Kind.PULL, Kind.SWEEP, Kind.REVERSE, Kind.CUT, Kind.LATE, Kind.UPPER, Kind.SCOOP]:
		# With a bat that lies across, the arms need room. Too near to the ball he steps away from it, as far as he still can.
		var chest_way := Vector3(sin(hit.chest_turn.y), 0, cos(hit.chest_turn.y))
		var ahead := (hit.bat_at - hit.hips).dot(chest_way)
		var need := 0.50 + 0.10 * hit.chest_turn.x
		var by := -chest_way * clampf(need - ahead, 0.0, 0.34)
		hit.hips += by
		hit.foot_l += by * 0.85
		hit.foot_r += by * 0.85

	# The slot: legs and hips are nearly there, the chest follows, the hands drop close to the body and the bat still lags behind them.
	slot.mix(from, hit, 0.62)
	slot.chest_turn = from.chest_turn.lerp(hit.chest_turn, 0.42)
	slot.hips_turn = from.hips_turn.lerp(hit.hips_turn, 0.78)
	slot.bat_at = from.bat_at.lerp(slot.hips + slot_at, 0.75)
	slot.bat_down = slot_down.normalized()
	slot.bat_face = (Vector3(0.1, 0.2, 1.0)).lerp(face, 0.5).rotated(slot.bat_down, SLOT_ROLL)
	slot.loose = 1.0
	slot.look = ball
	for s in 2:
		var w: Vector3 = (hit.foot_l - from.foot_l) if s == 0 else (hit.foot_r - from.foot_r)
		var lift := 0.35 * minf(0.20, Vector2(w.x, w.z).length())
		if s == 0:
			slot.foot_l.y += lift
		else:
			slot.foot_r.y += lift

	var gone := d * 12.0 + Vector3(0, 1.0 if not big else 5.0, 0)
	if missed:
		gone = Vector3(-3.0, 0.4, 0.4)
	var calm_end := round_at == Vector3()                 # blocks and soft pushes just stop
	if calm_end and kind != Kind.LATE:
		# A dead bat stays the way it met the ball.
		long_down = hit.bat_down.lerp(long_down.normalized(), 0.30)
	var long := hit.copy()
	long.bat_at = hit.bat_at + long_at
	long.bat_down = long_down.normalized()
	long.bat_face = face
	long.loose = 0.55
	long.open = open_.y
	long.hips += end_hips * 0.35
	long.hips_turn.y += end_turn.x * 0.30
	long.chest_turn += Vector3(end_lean * 0.15, end_turn.y * 0.22, 0)
	if kind == Kind.PULL or kind == Kind.SWEEP or kind == Kind.REVERSE:
		# The hands go round him in a bow, the arms stay long.
		var out := (hit.bat_at - hit.hips) * Vector3(1, 0, 1)
		var bow := (-0.62 if kind != Kind.REVERSE else 0.45)
		var on := out.normalized().rotated(Vector3.UP, -bow) * maxf(out.length(), 0.50)
		long.bat_at = Vector3(long.hips.x + on.x, hit.bat_at.y + long_at.y, long.hips.z + on.z)
	long.look = ball if not missed else ball + Vector3(-1.5, 0, 0)
	var turn_ := hit.copy()
	turn_.hips += end_hips * 0.75
	turn_.hips_turn += Vector3(-hit.hips_turn.x * 0.25, end_turn.x * 0.75, 0)
	turn_.chest_turn += Vector3(end_lean * 0.62, end_turn.y * 0.66, -hit.chest_turn.z * 0.4)
	turn_.bat_at = turn_.hips + round_at
	turn_.bat_down = round_down.normalized()
	turn_.loose = 1.0
	turn_.open = open_.z
	turn_.look = gone
	turn_.foot_r += end_foot_r * 0.5
	turn_.toe_r = hit.toe_r.lerp(end_toe_r, 0.6)
	var end := hit.copy()
	end.hips += end_hips
	end.hips_turn += Vector3(-hit.hips_turn.x * 0.5, end_turn.x, 0)
	end.chest_turn += Vector3(end_lean, end_turn.y, -hit.chest_turn.z * 0.8)
	end.bat_at = end.hips + end_at
	end.bat_down = end_down.normalized()
	end.loose = 1.0
	end.open = 0.0
	end.look = gone * 1.5
	end.foot_r += end_foot_r
	end.toe_r = end_toe_r
	end.knee_r = Vector3(0.8, 0, 0.5) if not end_toe_r == hit.toe_r else hit.knee_r
	if calm_end:
		end.bat_at = hit.bat_at + long_at * 1.6
		end.bat_down = hit.bat_down.lerp(long.bat_down, 1.35).normalized()
		end.bat_face = face
		end.loose = 0.2
		end.open = open_.z
	# He lets go: the weight comes to rest, the hands sink, the head stays with the ball.
	var settle := end.copy()
	settle.hips += Vector3(0.02, 0.012, 0.01)
	settle.chest_turn += Vector3(-0.05 if not calm_end else 0.0, 0.08 * signf(end_turn.y), 0)
	settle.bat_at += Vector3(-0.01, -0.055 if not calm_end else 0.0, -0.01)
	settle.bat_down = (end.bat_down + Vector3(-0.10, -0.10, -0.06)).normalized() if not calm_end else end.bat_down
	settle.foot_r += end_foot_r * 0.25
	var rest := end.copy()
	rest.hips = Vector3(clampf(end.hips.x, -0.35, 0.2), 0.855, clampf(end.hips.z, -0.75, -0.45))
	rest.hips_turn = Vector3(0.02, 0.9, 0)
	rest.chest_turn = Vector3(0.08, 1.0, 0)
	rest.bat_at = rest.hips + Vector3(0.24, 0.13, 0.10)
	rest.bat_down = Vector3(0.30, -0.86, 0.22).normalized()
	rest.bat_face = Vector3(1, 0.2, 0.2)
	rest.elbow_l = Vector3(0.45, -0.35, -0.90)
	rest.elbow_r = Vector3(-0.75, -0.45, 0.45)
	rest.reach_l = 0.1
	rest.reach_r = 0.1
	rest.foot_l = Vector3(rest.hips.x + 0.14, 0.075, rest.hips.z - 0.08)
	rest.foot_r = Vector3(rest.hips.x - 0.16, 0.075, rest.hips.z + 0.08)
	rest.toe_r = Vector3(0.7, 0, 0.7)
	rest.toe_l = Vector3(0.9, 0, 0.4)
	rest.knee_r = Vector3(0.8, 0, 0.5)
	rest.knee_l = Vector3(0.9, 0, 0.3)
	# On the way down the bat comes round before him, not through him.
	var lower := Pose.new()
	lower.mix(settle, rest, 0.45)
	lower.bat_at = lower.hips + Vector3(0.38, 0.44, 0.02)
	lower.bat_down = (Vector3(0.45, 0.50, -0.70) if end_down.x < -0.5 and end_down.z > 0.0 else Vector3(0.80, 0.35, 0.05)).normalized()
	lower.loose = 1.0
	var s := Strip.new()
	s.chain = true
	s.key(-lead, from.copy())
	s.key(-lead * 0.44, slot)
	s.key(0.0, hit)
	s.key(0.065, long)
	if not calm_end:
		s.key(0.165, turn_)
	s.key(0.31, end)
	s.key(0.76, settle)
	if not calm_end:
		s.key(1.04, lower)
	s.key(1.36, rest)
	return s


## The whole movement as a film shows it: the bat taps, goes up, the front foot steps, the hands reach their highest place, and then the
## shot. In the game the thumb decides at the last moment and half of this has no time. Here it has.
static func whole(ball: Vector3, angle: float, stroke: int, name_: String, length: int) -> Strip:
	var up := Moves.ready()
	var top := Moves.set_feet(length, ball.z)
	top.bat_at += Vector3(-0.03, 0.11, 0.0)
	top.bat_down = Vector3(-0.44, 0.84, 0.24).normalized()
	top.look = ball + Vector3(1.8, 0.1, 0)
	var move := Pose.new()
	move.mix(up, top, 0.55)
	var foot := "foot_r" if length == BallRule.Length.SHORT else "foot_l"
	move.set(foot, (move.get(foot) as Vector3) + Vector3(0, 0.075, 0))
	move.look = top.look + Vector3(4.0, 0.3, 0)
	var s := Strip.new()
	s.chain = true
	s.key(-1.50, Moves.stance())
	s.key(-1.15, Moves.stance(0.0, 1.0))
	s.key(-0.95, Moves.stance(0.5))
	s.key(-0.66, up)
	s.key(-0.40, move)
	var hit := shot(top, 0.21, ball, angle, stroke, false, name_)
	for i in hit.times.size():
		s.key(hit.times[i], hit.poses[i])
	return s
