class_name Clip
extends RefCounted
## A finished movement: every joint worked out beforehand by look/make/library.gd, smoothed and checked, then only played.
## The hands are kept as the bat sees them. So they stay on the handle whatever is done with the bat afterwards.

## Three numbers each. bat_*: as the body stands; w_* and p_*: wrist and fingers as the bat sees them; e_*: to which side the elbow points.
const FIELDS := ["hips", "hips_turn", "chest_turn", "look", "foot_l", "foot_r", "toe_l", "toe_r", "knee_l", "knee_r",
	"bat_at", "bat_down", "bat_face", "w_l", "w_r", "p_l", "p_r", "elbow_l", "elbow_r"]
const WIDE := 19 * 3 + 2 + 7             # and more: how far the shoulders go along, and the shoulder blades of a film

var ball := Vector3()                    # where the bat meets the ball in this movement
var _low := PackedFloat32Array()
var _span := PackedFloat32Array()
var _data := PackedByteArray()
var _times := PackedFloat32Array()
var _wide := WIDE


## The moments that are kept: close together around the hit, further apart where little happens.
static var times := PackedFloat32Array()


static func moments() -> PackedFloat32Array:
	if times.is_empty():
		var t := -1.5
		while t < 0.901:
			times.append(t)
			t += 1.0 / 30.0 if t < -0.4001 else (1.0 / 60.0 if t < -0.2201 or t > 0.3799 else 1.0 / 120.0)
	return times


static func frame_of(down: Vector3, face: Vector3) -> Basis:
	var y := -down.normalized()
	var z := face - y * face.dot(y)
	if z.length_squared() < 0.0001:
		z = Vector3(0.3, 0.1, 1) - y * y.dot(Vector3(0.3, 0.1, 1))
	z = z.normalized()
	return Basis(y.cross(z), y, z)


## A solved pose as a row of numbers, and back.
static func row(p: Pose) -> PackedFloat32Array:
	var out := PackedFloat32Array()
	out.resize(WIDE)
	var b := frame_of(p.bat_down, p.bat_face).inverse()
	var v := [p.hips, p.hips_turn, p.chest_turn, p.look, p.foot_l, p.foot_r, p.toe_l, p.toe_r, p.knee_l, p.knee_r,
		p.bat_at, p.bat_down, p.bat_face, b * (p.hand_l - p.bat_at), b * (p.hand_r - p.bat_at), b * p.point_l, b * p.point_r, p.elbow_l.normalized(), p.elbow_r.normalized()]
	for i in v.size():
		out[i * 3] = v[i].x
		out[i * 3 + 1] = v[i].y
		out[i * 3 + 2] = v[i].z
	out[57] = p.reach_l
	out[58] = p.reach_r
	for c in 3:
		out[59 + c] = p.blade_l[c]
		out[62 + c] = p.blade_r[c]
	out[65] = p.blades
	return out


static func pose(r: PackedFloat32Array) -> Pose:
	var p := Pose.new()
	var g := func(i: int) -> Vector3: return Vector3(r[i * 3], r[i * 3 + 1], r[i * 3 + 2])
	for i in 13:
		p.set(FIELDS[i], g.call(i))
	p.bat_down = p.bat_down.normalized()
	var b := frame_of(p.bat_down, p.bat_face)
	p.bat_face = b.z
	p.hand_l = p.bat_at + b * (g.call(13) as Vector3)
	p.hand_r = p.bat_at + b * (g.call(14) as Vector3)
	p.point_l = (b * (g.call(15) as Vector3)).normalized()
	p.point_r = (b * (g.call(16) as Vector3)).normalized()
	p.elbow_l = g.call(17)
	p.elbow_r = g.call(18)
	p.grip_l = p.bat_down
	p.grip_r = p.bat_down
	p.reach_l = r[57]
	p.reach_r = r[58]
	p.blade_l = Vector3(r[59], r[60], r[61])
	p.blade_r = Vector3(r[62], r[63], r[64])
	p.blades = clampf(r[65], 0.0, 1.0)
	p.level = 1.0
	return p


static func pack(rows: Array, ball_: Vector3, times_ := PackedFloat32Array()) -> Dictionary:
	var wide: int = rows[0].size()
	var low := PackedFloat32Array()
	var span := PackedFloat32Array()
	low.resize(wide)
	span.resize(wide)
	for c in wide:
		var a := 1e9
		var b := -1e9
		for r: PackedFloat32Array in rows:
			a = minf(a, r[c])
			b = maxf(b, r[c])
		low[c] = a
		span[c] = maxf(b - a, 0.00001)
	var data := PackedByteArray()
	data.resize(rows.size() * wide * 2)
	for i in rows.size():
		for c in wide:
			data.encode_u16((i * wide + c) * 2, clampi(roundi((rows[i][c] - low[c]) / span[c] * 65535.0), 0, 65535))
	return {"ball": ball_, "low": low, "span": span, "data": data, "times": times_}


static func from(d: Dictionary) -> Clip:
	var c := Clip.new()
	c.ball = d.ball
	c._low = d.low
	c._span = d.span
	c._data = d.data
	c._wide = c._low.size()
	c._times = d.get("times", PackedFloat32Array())
	if c._times.is_empty():
		c._times = moments()
	return c


## The row at this moment, between two kept ones.
func at(t: float) -> PackedFloat32Array:
	var all := _times
	var n := all.size()
	t = clampf(t, all[0], all[n - 1])
	var i := clampi(all.bsearch(t) - 1, 0, n - 2)
	var k := clampf((t - all[i]) / (all[i + 1] - all[i]), 0.0, 1.0)
	var out := PackedFloat32Array()
	out.resize(maxi(_wide, WIDE))         # movements made without a film have no shoulder blades of their own
	var a := i * _wide * 2
	var b := a + _wide * 2
	for c in _wide:
		out[c] = _low[c] + _span[c] * lerpf(_data.decode_u16(a + c * 2), _data.decode_u16(b + c * 2), k) / 65535.0
	return out


static func between(a: PackedFloat32Array, b: PackedFloat32Array, k: float) -> PackedFloat32Array:
	if k <= 0.0:
		return a
	var out := PackedFloat32Array()
	out.resize(a.size())
	for c in a.size():
		out[c] = lerpf(a[c], b[c], k)
	return out


# ---- people without a bat: bowler and fielders

const BODY := ["hips", "hips_turn", "chest_turn", "look", "hand_l", "hand_r", "elbow_l", "elbow_r", "grip_l", "grip_r", "point_l", "point_r",
	"foot_l", "foot_r", "toe_l", "toe_r", "knee_l", "knee_r"]


static func body_row(p: Pose) -> PackedFloat32Array:
	var out := PackedFloat32Array()
	for f: String in BODY:
		var v: Vector3 = p.get(f)
		out.append_array([v.x, v.y, v.z])
	out.append_array([p.fist, p.reach_l, p.reach_r, p.head_tilt, p.level])
	return out


static func body_pose(r: PackedFloat32Array) -> Pose:
	var p := Pose.new()
	for i in BODY.size():
		p.set(BODY[i], Vector3(r[i * 3], r[i * 3 + 1], r[i * 3 + 2]))
	p.fist = r[54]
	p.reach_l = r[55]
	p.reach_r = r[56]
	p.head_tilt = r[57]
	p.level = r[58]
	return p
