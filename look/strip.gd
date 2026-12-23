class_name Strip
extends RefCounted
## Key poses on a line of time, with a smooth way through all of them.

var times := PackedFloat32Array()
var poses: Array[Pose] = []
var _out := Pose.new()


func key(t: float, p: Pose) -> Strip:
	times.append(t)
	poses.append(p)
	return self


func ends_at() -> float:
	return times[times.size() - 1]


func at(t: float) -> Pose:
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
	# The path between two keys may dip under the ground. Feet may not.
	_out.foot_l.y = maxf(_out.foot_l.y, 0.075)
	_out.foot_r.y = maxf(_out.foot_r.y, 0.075)
	return _out
