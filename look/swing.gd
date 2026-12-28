class_name Swing
extends RefCounted
## One stroke of the bat, played from the library of finished shots. The nearest finished movements are blended for the line of this
## ball, and the last centimetres are made up so that the bat really meets it. Strokes adds the loading step and finish.

const Strokes := preload("res://look/strokes.gd")
var _action := ""
var _inside := 0.0

const LEAD := 0.21                       # the way down of the bat in the library
const LINES := [-0.30, 0.0, 0.32]        # as in look/make/library.gd
const HEIGHTS := [0.16, 0.40, 0.70, 1.18]

var lead := LEAD
var way := 1.0                           # how fast it goes round after the hit: a heavy bat is slower
var _a: Clip
var _b: Clip
var _k := 0.0
var _by := Vector3()                     # from the ball of the library to this one
var _reach := Vector3.ZERO             # fine correction at contact, in batting space
var _arc := 0.0
var _gap := PackedFloat32Array()         # what he was doing when it began
var _gap_from := 0.0
var _gap_time := 0.1
var _gap_body := 0.1
var _key := ""


## False when the library doesn't know the shot.
func aim(name_: String, ball: Vector3, missed := false, preparing := false) -> bool:
	var h := 0
	for i in HEIGHTS.size():
		if absf(HEIGHTS[i] - ball.y) < absf(HEIGHTS[h] - ball.y):
			h = i
	var found := -1
	for d: int in [0, 1, -1, 2, -2, 3, -3]:
		if found < 0 and h + d >= 0 and h + d < HEIGHTS.size() and MoveLibrary.shot(name_, h + d, 1) != null:
			found = h + d
	if found < 0:
		return false
	var i := 0 if ball.z < LINES[1] else 1
	_a = MoveLibrary.shot(name_, found, i)
	_b = MoveLibrary.shot(name_, found, i + 1)
	_k = clampf((ball.z - LINES[i]) / (LINES[i + 1] - LINES[i]), 0.0, 1.0)
	_by = ball - _a.ball.lerp(_b.ball, _k)
	# The recorded target is sometimes a few millimetres off the actual face.
	# Measure against the blended blade, since a blend also changes its angle.
	# Leave misses alone. Clip.pose derives both grips from the corrected bat.
	_reach = Vector3.ZERO
	if not missed:
		var pose := Clip.pose(Clip.between(_a.at(0.0), _b.at(0.0), _k))
		var frame := Solid.frame(pose.bat_at + _by, pose.bat_down, pose.bat_face)
		var local := frame.affine_inverse() * ball
		var delta := local - local.clamp(Solid.LOW, Solid.HIGH)
		_reach = frame.basis * (delta - delta.limit_length(BallRule.BALL_R))
	# With a late pick-up across the body the hands have to clear the front
	# hip before the wrists turn over. Keep the contact point unchanged.
	_arc = 0.0
	if name_ == "pick_up":
		_arc = 0.21 * smoothstep(0.0, 0.21, ball.z) * smoothstep(-0.04, 0.09, -_by.x)
	# The first step anticipates length. Do not commit the wrists to a
	# particular stroke until the flick has picked it.
	_room.clear()
	_action = "" if missed or preparing else name_
	_inside = 1.0 - smoothstep(0.16, 0.32, ball.z) if _action == "cover_drive" else 0.0
	_key = "%s/%d/%s" % [name_, found, missed]
	return true


## How far in front of the crease this shot meets its ball: a drive far in front of him, a cut beside his hips.
static func meets(name_: String, ball: Vector3) -> float:
	var sw := Swing.new()
	return sw._a.ball.lerp(sw._b.ball, sw._k).x if sw.aim(name_, ball) else 0.12


## How far the ball of the library is from this one.
func off() -> float:
	return _by.length()


## He comes from this pose, `s` seconds from the ball (negative), and has `time` to be in the movement.
## The bat must be ready by contact. Keep the weight transfer slower so the feet stay under the hips.
func come_from(was: PackedFloat32Array, s: float, time: float, body := 0.0) -> void:
	_room.clear()
	_gap = PackedFloat32Array()
	var to := _row(s)
	for i in to.size():
		_gap.append(angle_difference(to[i], was[i]) if i == 4 or i == 7 else was[i] - to[i])
	_gap_from = s
	_gap_time = maxf(minf(time, -s), 0.02) if s < 0.0 else maxf(time, 0.02)
	_gap_body = maxf(body, _gap_time)


func row(s: float, preview := false) -> PackedFloat32Array:
	var r := _row(s)
	if not _gap.is_empty():
		var left := clampf(1.0 - (s - _gap_from) / _gap_time, 0.0, 1.0)
		var body := clampf(1.0 - (s - _gap_from) / _gap_body, 0.0, 1.0)
		if body <= 0.0:
			if not preview:
				_gap = PackedFloat32Array()
		else:
			left = left * left * (3.0 - 2.0 * left)
			body = body * body * (3.0 - 2.0 * body)
			for i in r.size():
				r[i] += _gap[i] * (body if i < 30 or i > 58 else left)
			# As the knee drops for a reverse sweep, take the handle
			# around the front elbow. Finish this arc exactly at contact.
			if _action == "reverse_sweep" and _gap_from < 0.0 and s < 0.0:
				var arc := sin(PI * clampf(1.0 - s / _gap_from, 0.0, 1.0))
				var by := Vector3(-0.04, 0.0, 0.15) * arc * smoothstep(0.0, 0.16, _gap[1])
				for axis in 3:
					r[axis] -= 0.35 * by[axis]
					r[30 + axis] += 0.65 * by[axis]
			# A late switch from straight to cover needs clearance for
			# the front elbow before the slower footwork can catch up.
			if _inside > 0.0 and _gap_from < 0.0:
				var room := _inside * (1.0 - left * left) * body
				r[2] -= 0.11 * room
				r[32] += 0.14 * room * (1.0 - smoothstep(-0.040, 0.0, s))
	return r


func at(s: float, rig: Rig = null) -> Pose:
	var pose := Clip.pose(row(s))
	if rig != null and not _gap.is_empty():
		var u := clampf((s - _gap_from) / _gap_time, 0.0, 1.0)
		if u > 0.0 and u < 1.0:
			rig.seat_grip(pose, 4.0 * u * (1.0 - u))
	var frame := (s - _gap_from) / SAMPLE
	var i := floori(frame)
	if i >= 0 and i + 1 < _room.size():
		var by := lerpf(_room[i], _room[i + 1], frame - i)
		pose.hips -= Basis.from_euler(pose.chest_turn).z * by
	return pose


func _row(s: float) -> PackedFloat32Array:
	var u := s * LEAD / lead if s < 0.0 else s * way
	var sample := Strokes.clock(_action, u)
	var r := Clip.between(_a.at(sample), _b.at(sample), _k)
	# The body goes most of the way to the ball and stays there, the bat does the rest and only around the hit.
	var body := Vector3(_by.x * 0.55, _by.y * 0.22, _by.z * 0.85) * smoothstep(-0.30, -0.02, u)
	var w := exp(-pow(u / (0.13 if u < 0.0 else 0.17), 2.0))
	var bat := body + (_by + _reach - body) * w
	bat.x += _arc * smoothstep(0.0, 0.034, u) * (1.0 - smoothstep(0.046, 0.15, u))
	var feet := body * Vector3(1, 0, 1)
	for c in 3:
		r[c] += body[c]
		r[9 + c] += body[c]
		r[12 + c] += feet[c]
		r[15 + c] += feet[c]
		r[30 + c] += bat[c]
	Strokes.shape(_action, r, u)
	return r


## The flick can select a different swing from the one he stepped for.
## The hands have to arrive on time while the feet are still planted.
## Read the next part of their arc and give them space at the waist.
const SAMPLE := 1.0 / 90.0
var _room := PackedFloat32Array()


func clear_grip(rig: Rig) -> void:
	_room.clear()
	# Long preparations have time to settle. Sweeps use a planted
	# knee. A late cut already takes the hands past the side of the body.
	if _gap_from < -0.15 or _gap.is_empty() or _action.is_empty() or _action in ["sweep", "slog_sweep", "reverse_sweep", "late_cut"]:
		return
	var count := ceili(_gap_body / SAMPLE) + 1
	_room.resize(count)
	for i in count:
		var t := i * SAMPLE
		var p := Clip.pose(row(_gap_from + t, true))
		rig.shoulder(p, 1.0)
		var depth := 0.0
		for wrist: Vector3 in [p.hand_l, p.hand_r]:
			var v := rig.in_chest(wrist)
			var across := 1.0 - smoothstep(rig._wide - 0.02, rig._wide + 0.15, absf(v.x))
			var high := smoothstep(-0.48, -0.22, v.y) * (1.0 - smoothstep(0.13, 0.32, v.y))
			depth = maxf(depth, (0.226 - v.z) * across * high)
		if depth < 0.001:
			continue
		# Start the movement before the closest approach. A fast grip
		# change must not give the head a one-frame jolt.
		for j in range(maxi(0, i - 5), mini(count, i + 8)):
			var span := 0.060 if j < i else 0.075
			var weight := 1.0 - smoothstep(0.0, span, absf(j - i) * SAMPLE)
			_room[j] = maxf(_room[j], minf(depth, 0.24) * weight)
	for i in count:
		var t := i * SAMPLE
		_room[i] *= smoothstep(0.0, 0.026, t) * smoothstep(0.0, 0.060, _gap_body - t)
