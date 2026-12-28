extends RefCounted
## Batting space is right-handed. X points down the pitch and Z to cover.
## Each action keeps the measured impact in the library. Shape the loading
## step and follow-through around it, before the grip and leg solvers run.

const Cover := preload("res://look/cover.gd")

# For checked strokes let the arms run out of speed before the very long
# wrap in the source clip. Never retime the approach or the impact.
const CHECK := {
	"block": 0.145, "push": 0.235, "straight_drive": 0.174,
	"on_drive": 0.158, "square_drive": 0.149, "back_punch": 0.215,
	"glance": 0.183, "late_cut": 0.133, "ramp": 0.173,
	"pull": 0.143, "sweep": 0.172, "pick_up": 0.194,
	"lofted_straight": 0.213, "lofted_on": 0.217, "inside_out": 0.185,
}


static func clock(shot: String, t: float) -> float:
	if shot == "cover_drive":
		return Cover.clock(t)
	if t <= 0.075 or not CHECK.has(shot):
		return t
	var span := float(CHECK[shot]) - 0.075
	return 0.075 + span * (1.0 - exp(-(t - 0.075) / span))


# Ease the blade into its finish. Rotate the face with the blade to avoid
# a roll when the two would otherwise point in nearly the same direction.
static func _finish(r: PackedFloat32Array, towards: Vector3, weight: float) -> void:
	if weight <= 0.0:
		return
	var blade := Vector3(r[33], r[34], r[35]).normalized()
	var face := Vector3(r[36], r[37], r[38])
	var turn := Quaternion.IDENTITY.slerp(Quaternion(blade, towards.normalized()), weight)
	var down := turn * blade
	face = turn * face
	for i in 3:
		r[33 + i] = down[i]
		r[36 + i] = face[i]


static func _heel(r: PackedFloat32Array, lift: float, front := false) -> void:
	var foot := 13 if front else 16
	r[foot] += lift
	r[foot + 6] -= lift * 7.2


static func shape(shot: String, r: PackedFloat32Array, t: float) -> void:
	if t <= -0.45 or shot.is_empty():
		return
	if shot == "cover_drive":
		Cover.shape(r, t)
		return
	var set_up := smoothstep(-0.45, -0.205, t)
	var load := set_up * (1.0 - smoothstep(-0.18, -0.012, t))
	var transfer := smoothstep(-0.12, 0.10, t)
	var through := smoothstep(0.012, 0.16, t)
	var end := smoothstep(0.105, 0.315, t)
	var relax := smoothstep(0.33, 0.68, t)
	var brace := set_up * (1.0 - relax)
	var lift := transfer * (1.0 - 0.45 * relax)
	var line := Vector3.ZERO
	var grip := Vector3.ZERO
	var finish := 0.0
	match shot:
		"block":
			# Soft hands behind the front pad. Let the wrists absorb the pace.
			r[1] -= 0.042 * brace
			r[6] += 0.105 * brace
			r[24] += 0.23 * brace
			r[31] -= 0.069 * load
			grip = Vector3(-0.062, -0.027, 0.015)
			line = Vector3(-0.12, -1, 0)
			finish = 0.85
		"push":
			r[0] += 0.055 * brace
			r[1] -= 0.021 * brace
			r[34] -= 0.19 * load
			_heel(r, 0.026 * lift)
			grip = Vector3(0.025, -0.033, 0.043)
			line = Vector3(0.66, -0.74, 0.24)
			finish = 0.8
		"glance":
			# Hold the head inside the ball while it slides past the hip.
			r[2] += 0.041 * brace
			r[4] -= 0.16 * load
			r[8] += 0.105 * brace
			r[32] -= 0.044 * load
			_heel(r, 0.033 * lift)
			grip = Vector3(0.015, 0.06, -0.048)
			line = Vector3(-0.56, -0.53, -0.65)
			finish = 0.75
		"straight_drive":
			# Present the full face over the bowler. Stay tall after extension.
			r[0] += 0.075 * load + 0.028 * brace
			r[1] -= 0.032 * brace
			r[6] += 0.065 * brace - 0.13 * through
			r[31] += 0.095 * load
			r[32] += 0.085 * load
			r[34] += 0.12 * load
			_heel(r, 0.049 * lift)
			grip = Vector3(0.016, -0.035, 0.0)
			line = Vector3(0.16, 1, -0.04)
			finish = 0.94
		"on_drive":
			r[0] += 0.046 * brace
			r[4] += 0.16 * transfer
			r[7] -= 0.17 * load
			r[24] += 0.22 * brace
			r[31] += 0.052 * load
			r[32] += 0.078 * load
			_heel(r, 0.055 * lift)
			grip = Vector3(0, -0.078, -0.04)
			line = Vector3(0.54, 0.61, -0.58)
			finish = 0.89
		"square_drive":
			# Open the lead knee and reach across the line with a low finish.
			r[1] -= 0.055 * brace
			r[6] += 0.09 * brace
			r[26] += 0.31 * brace
			r[32] += 0.076 * load
			r[7] -= 0.12 * through
			_heel(r, 0.037 * lift)
			grip = Vector3(-0.04, -0.13, 0.054)
			line = Vector3(0.21, 0.33, 0.92)
			finish = 0.87
		"back_punch":
			r[0] -= 0.071 * load
			r[6] -= 0.14 * load
			r[31] += 0.073 * load
			_heel(r, 0.034 * lift, true)
			grip = Vector3(-0.036, 0.025, 0.04)
			line = Vector3(1, -0.14, 0.22)
			finish = 0.85
		"flick":
			r[2] -= 0.056 * load
			r[4] += 0.19 * lift
			r[8] += 0.09 * brace
			r[31] -= 0.04 * load
			_heel(r, 0.04 * lift)
			grip = Vector3(0, 0.065, -0.028)
			line = Vector3(0.1, 0.54, -0.84)
			finish = 0.83
		"cut", "late_cut", "slash", "upper_cut":
			# Create room on the back foot. The late cut is a deflection,
			# the upper cut lets the bounce take the hands up.
			r[0] -= 0.055 * load
			r[2] -= 0.039 * load
			r[32] += 0.048 * load
			match shot:
				"cut":
					r[1] -= 0.036 * brace
					r[7] += 0.16 * lift
					_heel(r, 0.035 * lift, true)
					grip = Vector3(0, -0.088, 0.024)
					line = Vector3(0.59, -0.14, -0.8)
					finish = 0.75
				"late_cut":
					r[7] -= 0.14 * brace
					r[6] += 0.11 * brace
					grip = Vector3(-0.09, -0.07, 0.034)
					line = Vector3(-0.37, -0.19, 0.91)
					finish = 0.8
				"slash":
					r[1] -= 0.061 * load
					r[31] += 0.11 * load
					r[4] += 0.22 * lift
					_heel(r, 0.058 * lift, true)
					line = Vector3(-0.15, 0.81, -0.56)
					finish = 0.82
				"upper_cut":
					r[6] -= 0.17 * brace
					r[8] -= 0.14 * lift
					_heel(r, 0.049 * lift, true)
					grip = Vector3(-0.045, 0.067, 0.018)
					line = Vector3(0.23, 0.86, 0.45)
					finish = 0.79
		"pull", "hook":
			var high := shot == "hook"
			r[0] -= 0.07 * load
			r[4] += 0.20 * lift
			r[7] -= 0.20 * load
			r[31] += (0.115 if high else 0.058) * load
			r[6] += (-0.115 if high else 0.089) * brace
			_heel(r, (0.085 if high else 0.046) * lift, true)
			grip = Vector3(0, 0.044 if high else -0.094, 0)
			line = Vector3(-0.75, 0.25, 0.61) if high else Vector3(-0.54, 0.06, -0.84)
			finish = 0.76 if high else 0.81
		"sweep", "reverse_sweep", "slog_sweep":
			# Settle onto the rear knee. The slog opens the hips early,
			# while the reverse keeps the shoulders closed until the turn.
			r[1] -= 0.072 * load
			r[6] += 0.085 * load
			r[24] += 0.21 * brace
			r[22] -= 0.21 * brace
			if shot == "sweep":
				r[7] += 0.14 * lift
				grip = Vector3(0, -0.12, 0)
				line = Vector3(-0.12, 0.24, -0.96)
				finish = 0.85
			elif shot == "reverse_sweep":
				r[7] -= 0.12 * lift
				r[32] += 0.045 * load
				grip = Vector3(0, -0.071, 0.025)
				line = Vector3(-0.42, 0.24, 0.88)
				finish = 0.73
			else:
				r[4] += 0.22 * through
				r[31] += 0.085 * load
				r[6] -= 0.14 * through
				line = Vector3(-0.67, 0.67, -0.32)
				finish = 0.76
		"ramp", "scoop":
			r[1] -= 0.064 * load
			r[31] -= 0.043 * load
			r[26] += 0.24 * brace
			if shot == "ramp":
				r[8] -= 0.14 * brace
				grip = Vector3(-0.045, -0.056, 0.03)
				line = Vector3(0.86, 0.36, 0.33)
				finish = 0.88
			else:
				r[6] -= 0.18 * lift
				_heel(r, 0.042 * lift)
				grip = Vector3(-0.031, 0.064, -0.026)
				line = Vector3(-0.26, 0.96, -0.14)
				finish = 0.8
		"lofted_straight", "lofted_on", "inside_out", "pick_up":
			r[1] -= 0.059 * load
			r[34] += 0.18 * load
			r[31] += 0.07 * load
			if shot == "lofted_straight" or shot == "lofted_on":
				r[32] += 0.09 * load
			r[6] -= 0.12 * lift
			_heel(r, 0.053 * lift)
			if shot == "lofted_straight":
				r[0] += 0.057 * brace
				line = Vector3(-0.51, 0.86, 0.0)
			elif shot == "lofted_on":
				r[4] += 0.18 * lift
				grip = Vector3(0, 0.008, -0.056)
				line = Vector3(-0.29, 0.71, -0.65)
			elif shot == "inside_out":
				r[2] -= 0.078 * load
				r[26] += 0.18 * brace
				grip = Vector3(-0.023, -0.021, 0.069)
				line = Vector3(0.45, 0.68, 0.58)
			else:
				r[4] += 0.19 * transfer
				grip = Vector3(0, -0.04, -0.076)
				line = Vector3(0.1, 0.79, -0.61)
			finish = 0.92
		"helicopter":
			# The wrists continue around the shoulder after the hips stop.
			r[1] -= 0.066 * load
			r[4] += 0.23 * lift
			r[31] += 0.09 * load
			_heel(r, 0.066 * lift)
			grip = Vector3(0.0, 0.046, 0.016)
			line = Vector3(-0.65, 0.46, 0.60)
			finish = 0.69 * (1.0 - smoothstep(0.33, 0.55, t))
	# Keep both hands fixed in bat space. Soften the elbows and lower the
	# hands as the player picks up the line of the outgoing ball.
	_finish(r, line, end * finish)
	for i in 3:
		r[30 + i] += grip[i] * end
	r[31] -= 0.065 * relax * smoothstep(1.02, 1.46, r[31])
	r[10] -= 0.70 * through * (1.0 - smoothstep(0.165, 0.38, t))
