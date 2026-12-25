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
	# A foot goes from one place to the next and stays there. It never swings past the place and comes back.
	for f: String in FEET:
		_out.set(f, _straight(pre.get(f), a.get(f), b.get(f), post.get(f), k, dt, -t0, t3 - dt))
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


const FEET := ["foot_l", "foot_r", "toe_l", "toe_r"]


static func _straight(p: Vector3, a: Vector3, b: Vector3, q: Vector3, k: float, dt: float, before: float, after: float) -> Vector3:
	var out := Vector3()
	var k2 := k * k
	var k3 := k2 * k
	for c in 3:
		var d0 := (a[c] - p[c]) / maxf(before, 0.001)
		var d := (b[c] - a[c]) / dt
		var d1 := (q[c] - b[c]) / maxf(after, 0.001)
		var m0 := 0.0 if d0 * d <= 0.0 else signf(d) * minf(absf(d0 + d) * 0.5, 3.0 * minf(absf(d0), absf(d)))
		var m1 := 0.0 if d1 * d <= 0.0 else signf(d) * minf(absf(d1 + d) * 0.5, 3.0 * minf(absf(d1), absf(d)))
		out[c] = a[c] * (2.0 * k3 - 3.0 * k2 + 1.0) + m0 * dt * (k3 - 2.0 * k2 + k) + b[c] * (3.0 * k2 - 2.0 * k3) + m1 * dt * (k3 - k2)
	return out
