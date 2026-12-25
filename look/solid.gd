class_name Solid
extends RefCounted
## A bat is wood and a body is not air. The body as it is drawn is filled with balls that go along with its bones, the blade is a box, and
## what lies in both at once is moved apart: the blade goes round him, past his head, his legs and his shoulder, never through.

## [bone, place seen from the bone, how thick, what it is: 0 leg, 1 trunk, 2 upper arm, 3 head]. `kinds` below: 1 legs, 2 trunk, 4 arms, 8 head, 16 only the left leg, 32 the right one
const BALLS := [
	[11, -0.014, -0.080, 0.009, 0.086, 0], [11, -0.014, -0.080, 0.023, 0.086, 0], [11, -0.014, -0.080, 0.038, 0.086, 0], [11, -0.007, -0.140, 0.027, 0.093, 0], [11, 0.001, -0.200, 0.033, 0.091, 0],
	[11, 0.008, -0.260, 0.034, 0.090, 0], [11, 0.015, -0.320, 0.035, 0.084, 0], [11, 0.025, -0.380, 0.033, 0.077, 0], [12, -0.003, -0.010, -0.013, 0.072, 0], [12, 0.012, -0.070, -0.026, 0.073, 0],
	[12, 0.020, -0.130, -0.033, 0.073, 0], [12, 0.024, -0.190, -0.047, 0.070, 0], [12, 0.024, -0.190, -0.035, 0.070, 0], [12, 0.024, -0.190, -0.023, 0.070, 0], [12, 0.030, -0.250, -0.035, 0.065, 0],
	[12, 0.036, -0.310, -0.045, 0.057, 0], [12, 0.036, -0.310, -0.032, 0.057, 0], [12, 0.036, -0.310, -0.019, 0.057, 0], [12, 0.042, -0.370, -0.044, 0.050, 0], [12, 0.042, -0.370, -0.029, 0.050, 0],
	[12, 0.042, -0.370, -0.014, 0.050, 0], [13, -0.001, -0.027, -0.036, 0.042, 0], [13, -0.001, -0.027, 0.034, 0.042, 0], [13, -0.001, -0.027, 0.105, 0.042, 0], [13, -0.001, -0.027, 0.176, 0.042, 0],
	[14, 0.013, -0.080, 0.026, 0.086, 0], [14, 0.007, -0.140, 0.028, 0.093, 0], [14, -0.001, -0.200, 0.033, 0.092, 0], [14, -0.008, -0.260, 0.035, 0.090, 0], [14, -0.015, -0.320, 0.035, 0.084, 0],
	[14, -0.025, -0.380, 0.033, 0.077, 0], [15, 0.003, -0.010, -0.012, 0.072, 0], [15, -0.011, -0.070, -0.025, 0.073, 0], [15, -0.020, -0.130, -0.033, 0.073, 0], [15, -0.025, -0.190, -0.048, 0.069, 0],
	[15, -0.025, -0.190, -0.035, 0.069, 0], [15, -0.025, -0.190, -0.022, 0.069, 0], [15, -0.030, -0.250, -0.034, 0.065, 0], [15, -0.035, -0.310, -0.031, 0.058, 0], [15, -0.042, -0.370, -0.043, 0.050, 0],
	[15, -0.042, -0.370, -0.029, 0.050, 0], [15, -0.042, -0.370, -0.014, 0.050, 0], [16, 0.002, -0.027, -0.036, 0.042, 0], [16, 0.002, -0.027, 0.034, 0.042, 0], [16, 0.002, -0.027, 0.105, 0.042, 0],
	[16, 0.002, -0.027, 0.176, 0.042, 0], [0, -0.043, -0.014, 0.015, 0.117, 1], [0, 0.000, -0.014, 0.015, 0.117, 1], [0, 0.043, -0.014, 0.015, 0.117, 1], [0, -0.043, 0.041, 0.018, 0.108, 1],
	[0, 0.000, 0.041, 0.018, 0.108, 1], [0, 0.043, 0.041, 0.018, 0.108, 1], [1, -0.052, 0.010, 0.050, 0.105, 1], [1, 0.000, 0.010, 0.050, 0.105, 1], [1, 0.052, 0.010, 0.050, 0.105, 1],
	[2, -0.068, -0.000, 0.044, 0.106, 1], [2, 0.000, -0.000, 0.044, 0.106, 1], [2, 0.068, -0.000, 0.044, 0.106, 1], [2, -0.084, 0.055, 0.045, 0.106, 1], [2, -0.028, 0.055, 0.045, 0.106, 1],
	[2, 0.028, 0.055, 0.045, 0.106, 1], [2, 0.084, 0.055, 0.045, 0.106, 1], [2, -0.099, 0.110, 0.048, 0.113, 1], [2, -0.033, 0.110, 0.048, 0.113, 1], [2, 0.033, 0.110, 0.048, 0.113, 1],
	[2, 0.099, 0.110, 0.048, 0.113, 1], [2, -0.110, 0.165, 0.049, 0.118, 1], [2, -0.055, 0.165, 0.049, 0.118, 1], [2, 0.000, 0.165, 0.049, 0.118, 1], [2, 0.055, 0.165, 0.049, 0.118, 1],
	[2, 0.110, 0.165, 0.049, 0.118, 1], [2, -0.075, 0.220, 0.049, 0.119, 1], [2, -0.025, 0.220, 0.049, 0.119, 1], [2, 0.025, 0.220, 0.049, 0.119, 1], [2, 0.075, 0.220, 0.049, 0.119, 1],
	[2, -0.067, 0.275, 0.044, 0.111, 1], [2, 0.000, 0.275, 0.044, 0.111, 1], [2, 0.067, 0.275, 0.044, 0.111, 1], [2, -0.054, 0.330, 0.030, 0.088, 1], [2, 0.000, 0.330, 0.030, 0.088, 1],
	[2, 0.054, 0.330, 0.030, 0.088, 1], [5, 0.000, 0.000, 0.000, 0.079, 2], [5, 0.034, -0.038, -0.000, 0.078, 2], [5, 0.067, -0.076, -0.000, 0.069, 2], [5, 0.101, -0.114, -0.000, 0.069, 2],
	[5, 0.134, -0.152, -0.001, 0.048, 2], [5, 0.167, -0.191, -0.001, 0.056, 2], [8, 0.000, 0.000, 0.000, 0.080, 2], [8, -0.034, -0.038, -0.000, 0.080, 2], [8, -0.067, -0.076, -0.000, 0.069, 2],
	[8, -0.101, -0.114, -0.000, 0.067, 2], [8, -0.134, -0.152, -0.001, 0.047, 2], [8, -0.167, -0.191, -0.001, 0.056, 2], [3, 0.000, 0.030, 0.002, 0.062, 3], [4, 0.000, -0.005, 0.010, 0.082, 3],
	[4, 0.000, -0.005, 0.032, 0.082, 3], [4, 0.000, -0.005, 0.053, 0.082, 3], [4, 0.000, 0.040, -0.000, 0.087, 3], [4, 0.000, 0.040, 0.012, 0.087, 3], [4, 0.000, 0.040, 0.024, 0.087, 3],
	[4, 0.000, 0.090, -0.011, 0.085, 3], [4, 0.000, 0.090, 0.007, 0.085, 3], [4, 0.000, 0.090, 0.025, 0.085, 3], [4, 0.000, 0.130, -0.006, 0.079, 3], [4, 0.000, 0.130, 0.013, 0.079, 3],
	[4, 0.000, 0.130, 0.032, 0.079, 3],
]
const LOW := Vector3(-0.055, -0.885, -0.046)      # the blade, seen from the place where the bat hangs
const HIGH := Vector3(0.055, -0.300, 0.015)


## Where all the balls are now, for a body that has been posed.
static func body(r: Rig) -> PackedVector3Array:
	var out := PackedVector3Array()
	out.resize(BALLS.size())
	var bone := -1
	var t := Transform3D()
	for i in BALLS.size():
		var b: Array = BALLS[i]
		if b[0] != bone:
			bone = b[0]
			t = r.skeleton.get_bone_global_pose(bone)
		out[i] = t * Vector3(b[1], b[2], b[3])
	return out


## The bat as it is drawn for these hands.
static func frame(at: Vector3, down: Vector3, face: Vector3) -> Transform3D:
	var y := -down.normalized()
	var z := face - y * face.dot(y)
	z = z.normalized() if z.length_squared() > 0.0001 else (Vector3(0.3, 0.1, 1) - y * y.dot(Vector3(0.3, 0.1, 1))).normalized()
	return Transform3D(Basis(y.cross(z), y, z), at + y * 0.055)


## What lies deepest in the blade: [how deep, which way the blade has to go, how far down the blade, which ball]
static func deepest(balls: PackedVector3Array, bat: Transform3D, room := 0.0, kinds := 15) -> Array:
	var back := bat.affine_inverse()
	var most := 0.0
	var way := Vector3()
	var far := 0.0
	var which := -1
	for i in balls.size():
		var b: Array = BALLS[i]
		if kinds & (1 << int(b[5])) == 0 and (int(b[5]) != 0 or kinds & (16 if int(b[0]) in [11, 12, 13] else 32) == 0):
			continue
		var q := back * balls[i]
		var r: float = b[4] + room
		if q.y < LOW.y - r or q.y > HIGH.y + r or absf(q.x) > HIGH.x + r or q.z < LOW.z - r or q.z > HIGH.z + r:
			continue
		var on := q.clamp(LOW, HIGH)
		var d := on - q
		var long := d.length()
		var deep := r - long
		if long < 0.0001:
			# The middle of it is in the wood: out by the nearest flat side.
			var up := q.z - LOW.z
			var low := HIGH.z - q.z
			d = Vector3(0, 0, -1) if low < up else Vector3(0, 0, 1)
			deep = r + minf(up, low)
			long = 1.0
		if deep > most:
			most = deep
			way = bat.basis * (d / long)
			far = -on.y - 0.055
			which = i
	return [most, way, far, which]


## The bat goes aside by v where it touched, `far` down the blade: a part with the arms, the rest with the wrists.
static func aside(p: Pose, v: Vector3, far: float, wrists := 0.6) -> void:
	var down := p.bat_down.normalized()
	var flat := v - down * v.dot(down)
	var turn := down.cross(flat)
	var by := v
	if turn.length() > 0.0001 and far > 0.12:
		var a := minf(atan(flat.length() * wrists / far), 0.5)
		var b := Basis(turn.normalized(), a)
		by = v - (b * down - down) * far
		for k: String in ["hand_l", "hand_r"]:
			p.set(k, p.bat_at + b * ((p.get(k) as Vector3) - p.bat_at))
		for k: String in ["bat_down", "bat_face", "point_l", "point_r", "grip_l", "grip_r"]:
			p.set(k, b * (p.get(k) as Vector3))
	for k: String in ["bat_at", "hand_l", "hand_r"]:
		p.set(k, (p.get(k) as Vector3) + by)
