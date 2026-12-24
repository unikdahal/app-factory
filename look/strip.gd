class_name Strip
extends RefCounted
## Key poses on a line of time, with a smooth way through all of them.

var times := PackedFloat32Array()
var poses: Array[Pose] = []
var _out := Pose.new()
## A hit goes from the ground up: the hips are a little ahead of the chest, the chest is a little ahead of the arms.
var chain := false
var _early := Pose.new()


func key(t: float, p: Pose) -> Strip:
	times.append(t)
	poses.append(p)
	return self


func ends_at() -> float:
	return times[times.size() - 1]


func at(t: float) -> Pose:
	if not chain:
		return _at(t, _out)
	# With `chain` the body is asked for a moment later than the bat. Around the hit all are together.
	var ahead := 1.0 - 0.6 * exp(-t * t * 900.0)
	var e := _at(t + 0.022 * ahead, _early)
	var hips := e.hips
	var turn := e.hips_turn
	var c := _at(t + 0.010 * ahead, _early).chest_turn
	var p := _at(t, _out)
	if p == poses[0]:
		return p
	if p != _out:
		_out.mix(p, p, 0.0)
	_out.hips = hips
	_out.hips_turn = turn
	_out.chest_turn = c
	return _out


func _at(t: float, _out: Pose) -> Pose:
	var n := times.size()
	if n == 1 or t <= times[0]:
		return poses[0]
	if t >= times[n - 1]:
		return poses[n - 1]
	var i := 0
	while t > times[i + 1]:
		i += 1
	var a := poses[i]
	var b := poses[i + 1]
	var pre := poses[maxi(i - 1, 0)]
	var post := poses[mini(i + 2, n - 1)]
	var dt := times[i + 1] - times[i]
	var k := (t - times[i]) / dt
	var t0 := times[maxi(i - 1, 0)] - times[i]
	var t3 := times[mini(i + 2, n - 1)] - times[i]
	if i == 0:
		t0 = -dt
	if i + 2 >= n:
		t3 = dt * 2.0
	for f: String in Pose.PLACES:
		var va: Vector3 = a.get(f)
		_out.set(f, va.cubic_interpolate_in_time(b.get(f), pre.get(f), post.get(f), k, dt, t0, t3))
	_out.head_tilt = lerpf(a.head_tilt, b.head_tilt, k)
	_out.reach_l = lerpf(a.reach_l, b.reach_l, k)
	_out.reach_r = lerpf(a.reach_r, b.reach_r, k)
	_out.fist = lerpf(a.fist, b.fist, k)
	_out.loose = lerpf(a.loose, b.loose, k)
	_out.open = lerpf(a.open, b.open, k)
	# The path between two keys may dip under the ground. Feet may not.
	_out.foot_l.y = maxf(_out.foot_l.y, 0.075)
	_out.foot_r.y = maxf(_out.foot_r.y, 0.075)
	return _out
