class_name GripMaker
## Closes the fingers of a hand around a handle, joint by joint, until each one touches it. Done once for each person when the
## game is made, because every hand is a little different. The result is a list of angles that Rig only has to look up.
##
## Which way round a hand holds a bat: the thumb and the first finger are nearer to the blade, the small finger is nearer to the top.
## A handle doesn't lie straight across a hand. It goes from the middle of the first finger down to the heel of the hand, so the hand
## leans toward the blade. `TILTS` says by how much.

const TILTS := [-0.30, 0.0, 0.25, 0.50, 0.75]
const THICK := [0.0092, 0.0085, 0.0088, 0.0082, 0.0072]
const GROW := 1.03
const WRAP := 0.0185                                     # half of the thickness of a bat handle
static var miss := 0.0
const ROW := 20                                          # thumb over the palm, 3 joints for each of 5 fingers, 4 fingers sideways

## `rest`: the joints as they were made. Returns ROW angles for each side and tilt, then ROW for the fist of each side.
static func table(rest: PackedVector3Array) -> PackedFloat32Array:
	var r := PackedVector3Array()
	for p in rest:
		r.append(p * GROW)
	var out := PackedFloat32Array()
	for side in 2:
		for tilt: float in TILTS:
			out.append_array(_solve(r, side, tilt, WRAP, Rig.HANDLE))
	for side in 2:
		out.append_array(_solve(r, side, 0.0, 0.0065, Vector2(0.080, 0.024)))
	return out


static func _solve(r: PackedVector3Array, side: int, tilt: float, radius: float, place: Vector2) -> PackedFloat32Array:
	var wrist := r[7 + side * 3]
	var f := 23 + side * 15
	var way := (r[f + 6] - wrist).normalized()
	var palm := (r[f + 3] - wrist).cross(r[f + 12] - wrist).normalized()
	if ((r[f + 8] - r[f + 7]).normalized() - (r[f + 7] - r[f + 6]).normalized()).dot(palm) < 0.0:
		palm = -palm
	palm = (palm - way * palm.dot(way)).normalized()
	var up := palm.cross(way) if side == 0 else way.cross(palm)      # to the side of the thumb
	var line := (up * cos(tilt) + way * sin(tilt)).normalized()      # to the blade
	var mid := way * place.x + palm * place.y
	var off := func(p: Vector3) -> float: return ((p - mid) - line * (p - mid).dot(line)).length()
	var out := PackedFloat32Array()
	out.resize(ROW)
	# The four fingers lie side by side, without gaps, and go round the handle as straight as a hand can.
	var lean := clampf(tilt, -0.2, 0.32)
	var go := (way * cos(lean) - up * sin(lean)).normalized()
	for k in range(1, 5):
		var d := (r[f + k * 3 + 1] - r[f + k * 3]).normalized()
		var flat := (d - palm * d.dot(palm)).normalized()
		var aside := clampf(flat.signed_angle_to(go, palm), -0.38, 0.38)
		out[15 + k] = aside
		var turn := Basis(palm, aside)
		var j := [r[f + k * 3] - wrist, r[f + k * 3 + 1] - wrist, r[f + k * 3 + 2] - wrist]
		var bones := [turn * (j[1] - j[0]), turn * (j[2] - j[1]), turn * (j[2] - j[1]) * 0.82]
		var axis: Vector3 = (bones[0] as Vector3).normalized().cross(palm).normalized()
		var from: Vector3 = j[0]
		var sum := 0.0
		for q in 3:
			var most: float = [1.55, 1.80, 1.20][q]
			var a: float = [-0.10, 0.05, 0.05][q]
			while a < most:
				var to: Vector3 = from + (Basis(axis, sum + a + 0.02) * (bones[q] as Vector3))
				var near := 9.0
				for z: float in [0.35, 0.6, 0.85, 1.0]:
					near = minf(near, off.call(from.lerp(to, z)))
				if near < radius + THICK[k] * (1.0 if q < 2 else 0.92):
					break
				a += 0.02
			out[1 + k * 3 + q] = a
			sum += a
			from += Basis(axis, sum) * (bones[q] as Vector3)
	# The thumb comes from the other side and lies on the handle next to the first finger.
	var th := [r[f] - wrist, r[f + 1] - wrist, r[f + 2] - wrist]
	var tb := [th[1] - th[0], th[2] - th[1], (th[2] - th[1]) * 0.80]
	var taxis: Vector3 = (r[f + 3] - r[f]).cross(palm).normalized()
	var beside: float = (r[f + 3] - wrist - mid).dot(line) + (0.004 if radius > 0.01 else -0.022)
	var bat := radius > 0.01
	# Its last part lies flat on the handle, bent round it as far as it comes.
	var goal: Vector3 = mid + line * (beside + (0.010 if bat else 0.0)) + ((palm * 0.80 - way * 0.60) if bat else (palm * 0.95 - way * 0.30)).normalized() * (radius + THICK[0] + (0.0 if bat else 0.016))
	var turn := 1.0 if side == 0 else -1.0
	var dice := RandomNumberGenerator.new()
	dice.seed = 5
	var best := [0.6, 0.1, 0.1, 0.1]
	var cost := 1.0e9
	for n in 9000:
		var wide := 1.0 if n < 3000 else 0.25 if n < 6000 else 0.06
		var t := [clampf((0.6 if n < 3000 else best[0]) + dice.randf_range(-0.9, 0.9) * wide, -0.4, 1.5), clampf((0.1 if n < 3000 else best[1]) + dice.randf_range(-0.9, 0.9) * wide, -0.8, 0.8),
			clampf((0.3 if n < 3000 else best[2]) + dice.randf_range(-0.7, 0.7) * wide, -0.1, 0.9), clampf((0.4 if n < 3000 else best[3]) + dice.randf_range(-0.8, 0.8) * wide, -0.1, 1.1)]
		var base := Basis(way, turn * t[0])
		var p: Vector3 = th[0]
		var sum := 0.0
		var c := 0.0
		for q in 3:
			sum += t[q + 1]
			var to: Vector3 = p + base * Basis(taxis, sum) * (tb[q] as Vector3)
			for z: float in [0.3, 0.65, 1.0]:
				var into: float = radius + THICK[0] - off.call(p.lerp(to, z))
				if into > 0.0 and (q > 0 or z > 0.5):
					c += into * into * 60.0
			p = to
			if bat and q == 2:
				for z: float in [-0.8, -0.35, 0.0]:
					var gap_: float = off.call(p + base * Basis(taxis, sum) * (tb[q] as Vector3) * z) - radius - THICK[0]
					c += gap_ * gap_ * 9.0
		c += p.distance_squared_to(goal) * (1.6 if bat else 4.0) + (t[0] * t[0] + t[1] * t[1] + t[2] * t[2] + t[3] * t[3]) * 0.00003
		if c < cost:
			cost = c
			miss = p.distance_to(goal)
			best = t
	for q in 4:
		out[q] = best[q]
	return out
