extends RefCounted
## Animation only. Run distances, calls, arrival times and outcomes are
## all controlled by the match, including during slow motion.

## Pick the front foot unless the player is still up on that toe.
static func support(p: Pose, hand: float) -> float:
	var front := p.foot_l if hand > 0.0 else p.foot_r
	var back := p.foot_r if hand > 0.0 else p.foot_l
	return -hand if front.y > back.y + 0.035 else hand


## The stride clock counts pairs of footfalls. On the first step, keep
## the lead foot in world space as the player's origin accelerates.
static func sprint(p: Pose, launch: Pose, phase: float, t: float, distance: float, lateral: float, plant: float, time: float) -> Pose:
	var weight := 1.0 - smoothstep(time - 0.82, time - 0.46, t)
	# The partner is already moving. After a turn both runners come out
	# of a low crease reach. Let that pose clear as cadence builds up.
	if launch == null:
		weight *= smoothstep(0.035, 0.31, t)
	if weight <= 0.0:
		return p
	# Lower centre of mass in the first strides. The free arm drives
	# opposite the leading knee, then settles into a short sprint action.
	var drive := 1.0 - smoothstep(0.18, 0.90, t)
	var pump := -cos(TAU * phase)
	var high := maxf(pump, 0.0)
	var tuck := maxf(-pump, 0.0)
	p.hips.y -= (0.024 + 0.040 * drive) * weight
	p.hips_turn.y *= 1.0 - 0.30 * weight
	p.chest_turn.y *= 1.0 - 0.45 * weight
	p.chest_turn.x = lerpf(p.chest_turn.x, 0.39 + 0.28 * drive, weight)
	p.hand_l = p.hand_l.lerp(Vector3(0.23 - high * 0.11, 1.06 + high * 0.36 - tuck * 0.14, 0.15 + high * 0.34 - tuck * 0.25), weight)
	p.elbow_l = p.elbow_l.lerp(Vector3(0.42, -0.42, -1.0), weight)
	p.fist = lerpf(p.fist, 0.38, weight)
	p.look = p.look.lerp(Vector3(0, 1.1, 10.0), weight)
	# Carry the blade clear of the knees and keep the hands below
	# the ribs. It tilts with the forearm, never above the waist.
	p.bat_at = p.bat_at.lerp(Vector3(-0.285, 0.95 + 0.14 * tuck, 0.18 - 0.185 * pump), weight)
	p.bat_down = p.bat_down.lerp(Vector3(-0.15, -0.83 - pump * 0.22, 0.62 - pump * 0.34).normalized(), weight)
	if launch == null or t >= 0.34:
		return p
	var first := Pose.new()
	# A kneeling sweep has farther to rise than a drive.
	var low := 1.0 - smoothstep(0.46, 0.73, launch.hips.y)
	var blend := smoothstep(0.0, 0.26 + 0.055 * low, t)
	first.mix(launch, p, blend)
	first.hips_turn.y = lerp_angle(launch.hips_turn.y, p.hips_turn.y, blend)
	first.chest_turn.y = lerp_angle(launch.chest_turn.y, p.chest_turn.y, blend)
	first.bat_down = launch.bat_down.slerp(p.bat_down, blend)
	first.bat_face = launch.bat_face.slerp(p.bat_face, blend)
	first.bat_at.x -= 0.07 * sin(PI * blend)
	# Coming out of a cross-body finish, let the blade pass in front
	# of both knees before taking it to the carrying side.
	var across := smoothstep(0.03, 0.21, launch.bat_at.x) * smoothstep(0.0, 0.45, launch.bat_down.x)
	var clear := across * sin(PI * blend)
	first.bat_at.z += 0.18 * clear
	first.bat_down = first.bat_down.slerp(Vector3(0, -0.56, 0.83).normalized(), 0.72 * clear)
	var home := launch.foot_l if plant > 0.0 else launch.foot_r
	var planted := home + Vector3(lateral, 0, -distance)
	# A back-foot stroke leaves the supporting foot behind the hips.
	# Release earlier so the leg never has to stretch across the stride.
	var early := smoothstep(0.0, 0.34, -home.z)
	var release := smoothstep(0.17 - 0.045 * early, 0.34 - 0.077 * early, t)
	if plant > 0.0:
		first.foot_l = planted.lerp(p.foot_l, release)
	else:
		first.foot_r = planted.lerp(p.foot_r, release)
	return first
