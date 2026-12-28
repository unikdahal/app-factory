extends RefCounted
## Front-foot cover drive. Coordinates are in batting space (+X down
## the pitch, +Z towards cover). The other hand is mirrored after solving.

# Finish out in front of the shoulder. Ease the blade into the high V,
# leaving room to bring it down on the running side without crossing the head.
static func clock(t: float) -> float:
	if t < 0.085:
		return t
	return 0.085 + 0.084 * (1.0 - exp(-(t - 0.085) / 0.084))


static func shape(row: PackedFloat32Array, t: float) -> void:
	var load := smoothstep(-0.45, -0.20, t)
	if load <= 0.0:
		return
	var push := smoothstep(-0.10, 0.095, t)
	var recover := smoothstep(0.16, 0.46, t)
	var coil := load * (1.0 - smoothstep(-0.16, 0.0, t))
	var forward := load * (1.0 - recover)
	# Load into the front knee before the hands start down. The pelvis
	# leads, then the front shoulder uncoils while the chin stays low.
	row[0] += 0.066 * coil + 0.046 * forward
	row[1] -= 0.034 * forward + 0.024 * push * (1.0 - recover)
	row[3] -= 0.24 * coil
	row[6] += 0.072 * forward - 0.14 * coil
	row[7] -= 0.10 * coil
	row[8] -= 0.075 * forward
	# Let the ankle roll up on the toe instead of dragging the heel.
	row[16] += 0.056 * push
	row[22] -= 0.42 * push
	row[24] += 0.30 * forward
	# High pickup. The grip remains in the blade's coordinate frame.
	# The exact solved face and position at t=0 belong to the ball.
	row[31] += 0.08 * coil
	row[32] += 0.067 * coil
	row[33] += 0.11 * coil
	row[34] += 0.155 * coil
	var extend := smoothstep(0.0, 0.105, t)
	row[35] += (0.075 + 0.19 * smoothstep(0.14, 0.235, t)) * extend
	row[32] += 0.014 * extend
	row[31] -= 0.053 * extend
	row[30] -= 0.073 * recover
	row[34] -= 0.15 * recover
	row[49] -= 0.18 * forward
	row[50] += 0.21 * forward * smoothstep(-0.10, 0.0, t)
	# Follow the ball through contact before looking up along the drive.
	row[10] -= 1.23 * smoothstep(0.0, 0.13, t) * (1.0 - smoothstep(0.15, 0.42, t))
