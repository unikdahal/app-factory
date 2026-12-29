extends SceneTree
## What a batter wears: helmet with a grille, pads, gloves. Made for each body, from the places of its bones and from its own hands.
## godot --headless --path . -s look/make/world/kit_on.gd -- you bablu ...    writes look/people/<who>_helmet.res, _pads.res, _gloves.res, _cap.res

const WHITE := Color(0.90, 0.89, 0.85)
const CREAM := Color(0.84, 0.81, 0.73)
const NAVY := Color(0.105, 0.135, 0.235)
const STEEL := Color(0.40, 0.42, 0.45)
const GOLD := Color(0.86, 0.68, 0.30)
const DARK := Color(0.05, 0.05, 0.06)

var v: PackedVector3Array
var n: PackedVector3Array
var c: PackedColorArray
var bo: PackedInt32Array
var we: PackedFloat32Array
var ix: PackedInt32Array
var rest: PackedVector3Array


func _initialize() -> void:
	for who in OS.get_cmdline_user_args():
		var skin: ArrayMesh = load("res://look/people/%s_skin.res" % who)
		rest = skin.get_meta("rest")
		# How large his head is: every point of the skin that only moves with it. Hair adds a little.
		var head := AABB(rest[4] + Vector3(0, 0.06, 0), Vector3())
		for part: String in ["skin", "face"]:
			var a := (load("res://look/people/%s_%s.res" % [who, part]) as ArrayMesh).surface_get_arrays(0)
			var p: PackedVector3Array = a[Mesh.ARRAY_VERTEX]
			for i in p.size():
				if p[i].y > rest[4].y + 0.02 and absf(p[i].x) < 0.13:
					head = head.expand(p[i])
		head = AABB(head.position - Vector3(0.004, 0, 0.004), head.size + Vector3(0.008, 0.013, 0.008))
		var made := []
		for piece: String in ["helmet", "pads", "gloves", "cap"]:
			_begin()
			match piece:
				"helmet": _helmet(head)
				"pads":
					_pad(0)
					_pad(1)
				"gloves": _gloves(skin)
				"cap": _cap(head)
			var out := ArrayMesh.new()
			_end(out)
			made.append(ix.size() / 3)
			ResourceSaver.save(out, "res://look/people/%s_%s.res" % [who, piece], ResourceSaver.FLAG_COMPRESS)
		# Under a cap only the hair is left that looks out below its edge.
		var h := (load("res://look/people/%s_hair.res" % who) as ArrayMesh).surface_get_arrays(0)
		var hp: PackedVector3Array = h[Mesh.ARRAY_VERTEX]
		var hi: PackedInt32Array = h[Mesh.ARRAY_INDEX]
		var keep := PackedInt32Array()
		var edge := head.end.y - 0.086
		for t in range(0, hi.size(), 3):
			if maxf(hp[hi[t]].y, maxf(hp[hi[t + 1]].y, hp[hi[t + 2]].y)) < edge:
				keep.append_array([hi[t], hi[t + 1], hi[t + 2]])
		h[Mesh.ARRAY_INDEX] = keep
		var under := ArrayMesh.new()
		under.add_surface_from_arrays(Mesh.PRIMITIVE_TRIANGLES, h)
		ResourceSaver.save(under, "res://look/people/%s_under.res" % who, ResourceSaver.FLAG_COMPRESS)
		print(who, " helmet, pads, gloves, cap: triangles ", made)
	quit()


static func step(edge: float, x: float) -> float:
	return 1.0 if x >= edge else 0.0


func _begin() -> void:
	v = PackedVector3Array()
	n = PackedVector3Array()
	c = PackedColorArray()
	bo = PackedInt32Array()
	we = PackedFloat32Array()
	ix = PackedInt32Array()


func _end(m: ArrayMesh) -> void:
	# Normals from the faces, soft where faces share a point.
	n.resize(v.size())
	n.fill(Vector3())
	for i in range(0, ix.size(), 3):
		var q := (v[ix[i + 2]] - v[ix[i]]).cross(v[ix[i + 1]] - v[ix[i]])
		for k in 3:
			n[ix[i + k]] += q
	for i in n.size():
		n[i] = n[i].normalized() if n[i].length() > 1e-12 else Vector3.UP
	var a := []
	a.resize(Mesh.ARRAY_MAX)
	a[Mesh.ARRAY_VERTEX] = v
	a[Mesh.ARRAY_NORMAL] = n
	a[Mesh.ARRAY_COLOR] = c
	a[Mesh.ARRAY_BONES] = bo
	a[Mesh.ARRAY_WEIGHTS] = we
	a[Mesh.ARRAY_INDEX] = ix
	m.add_surface_from_arrays(Mesh.PRIMITIVE_TRIANGLES, a)


func _point(p: Vector3, col: Color, bone: int) -> int:
	v.append(p)
	c.append(col)
	bo.append_array([bone, 0, 0, 0])
	we.append_array([1.0, 0.0, 0.0, 0.0])
	return v.size() - 1


## A net of points: at(i, j) -> [place, colour]. `round_`: the last column meets the first one.
func _net(w: int, h: int, at: Callable, bone: int, flip := false, round_ := false) -> void:
	var first := v.size()
	for j in h:
		for i in w:
			var q: Array = at.call(i, j)
			_point(q[0], q[1], bone)
	for j in h - 1:
		for i in (w if round_ else w - 1):
			var a := first + j * w + i
			var b := first + j * w + (i + 1) % w
			var t := [a, b, a + w, b, b + w, a + w]
			if flip:
				t = [a, a + w, b, b, a + w, b + w]
			ix.append_array(t)


## A round bar along some points.
func _bar(points: Array, r: float, col: Color, bone: int, sides := 6) -> void:
	var at := func(i: int, j: int) -> Array:
		var way: Vector3 = (points[mini(j + 1, points.size() - 1)] - points[maxi(j - 1, 0)]).normalized()
		var side := way.cross(Vector3(0.3, 1, 0.1)).normalized()
		var up := side.cross(way)
		var a := TAU * i / sides
		return [points[j] + (side * cos(a) + up * sin(a)) * r, col]
	_net(sides, points.size(), at, bone, false, true)


func _helmet(box: AABB) -> void:
	const HEAD := 4
	var top := box.end.y
	var mid := Vector3(0, top - 0.128, (box.position.z + box.end.z) * 0.5 - 0.012)
	var rx := maxf(box.end.x, -box.position.x) + 0.019
	var ry := 0.150
	var rz_front := box.end.z - mid.z - 0.004      # the nose sticks out below the shell
	var rz_back := mid.z - box.position.z + 0.026
	# How low the shell comes: over the brows in front, down over the ears, and round the neck behind.
	var low := func(a: float) -> float:
		var f := cos(a)                                      # 1 in front, -1 behind
		var y := lerpf(-0.092, 0.030, smoothstep(0.35, 0.86, f))
		return lerpf(y, -0.075, smoothstep(-0.55, -0.95, f))
	const W := 44
	const H := 15
	var shell := func(grow: float) -> Callable:
		return func(i: int, j: int) -> Array:
			var a := TAU * i / W
			var k := float(j) / (H - 1)
			var y0: float = low.call(a)
			var y := lerpf(ry, y0, pow(k, 1.0))
			# rings go down evenly round the dome
			var t := acos(clampf(1.0 - k * (1.0 - y0 / ry), -1.0, 1.0))
			y = ry * cos(t)
			var s := sin(t)
			var rz := rz_front if cos(a) > 0.0 else rz_back
			# a real shell is not an egg: flat at the sides, a low ridge along the middle
			var side := sin(a)
			var p := Vector3(rx * signf(side) * pow(absf(side), 0.90) * pow(s, 0.80), y, rz * signf(cos(a)) * pow(absf(cos(a)), 0.95) * pow(s, 0.82))
			var ridge := 0.0045 * (1.0 - smoothstep(0.010, 0.030, absf(p.x))) * smoothstep(0.02, 0.09, y)
			var slot := smoothstep(0.016, 0.010, absf(absf(p.x) - 0.047)) * smoothstep(0.050, 0.062, y) * smoothstep(0.128, 0.116, y) * step(0.35, absf(sin(p.z * 34.0)))
			p += p.normalized() * (ridge + grow)
			var col := NAVY.lerp(DARK, slot * 0.9)
			if k > 0.94:
				col = NAVY * 0.55
			col.a = 0.9
			return [mid + p, col]
	_net(W, H, shell.call(0.0), HEAD, true, true)
	_net(W, H, shell.call(-0.011), HEAD, false, true)          # its inside
	# the edge between both
	var out_: Callable = shell.call(0.0)
	var in_: Callable = shell.call(-0.011)
	_net(W, 2, func(i: int, j: int) -> Array:
		var q: Array = (out_ if j == 0 else in_).call(i, H - 1)
		return [q[0], DARK], HEAD, true, true)
	# The peak, a little bent down at its ends.
	for face_ in 2:
		_net(19, 5, func(i: int, j: int) -> Array:
			var a := lerpf(-1.12, 1.12, i / 18.0)
			var y0: float = low.call(a)
			var from: Vector3 = (out_.call(int(round(fposmod(a, TAU) / TAU * W)) % W, H - 1) as Array)[0]
			from = Vector3(rx * sin(a) * 0.985, mid.y + 0.034, mid.z + rz_front * cos(a) * 0.985)
			var reach := 0.056 * pow(maxf(0.0, cos(a * 1.30)), 0.75)
			var k := j / 4.0
			var p := from + Vector3(sin(a) * 0.35, 0, 1.0).normalized() * reach * k
			p.y += -0.017 * k * k - 0.016 * absf(sin(a)) - 0.0035 * face_
			var col := NAVY if face_ == 0 else NAVY * 0.45
			col.a = 0.8
			return [p, col], HEAD, face_ == 1)
	# The badge: a small golden shield with a dark sun.
	_net(9, 4, func(i: int, j: int) -> Array:
		var a := TAU * i / 8.0
		var r := 0.016 * j / 3.0
		var p := Vector3(cos(a) * r, 0.078 + sin(a) * r * 1.15, 0)
		var s := sqrt(maxf(0.0, 1.0 - pow(p.y / ry, 2.0)))
		p.z = rz_front * pow(s, 0.82) + 0.0085 - r * 0.10
		return [mid + p, GOLD if j > 0 else NAVY], HEAD, false)
	# The grille: four bars from ear to ear, held by two short ones in the middle. One looks out between the peak and the first bar.
	var bar_y := [-0.022, -0.050, -0.079, -0.108]
	var front := []
	for b in 4:
		var pts := []
		for i in 25:
			var a := lerpf(-1.62, 1.62, i / 24.0)
			var y: float = mid.y + float(bar_y[b]) - 0.004 * cos(a) + 0.014 * (1.0 - cos(a)) * (1.0 if b > 1 else 0.3)
			var zz := mid.z + (rz_front + 0.040 - 0.003 * b) * cos(a) * pow(absf(cos(a)), -0.12) if absf(cos(a)) > 0.01 else mid.z
			pts.append(Vector3((rx + 0.002) * signf(a) * absf(sin(a)), y, zz))
		_bar(pts, 0.0027, STEEL, HEAD, 5)
		front.append(pts)
	for x: int in [9, 15]:
		_bar([front[0][x], front[1][x], front[2][x], front[3][x]], 0.0024, STEEL, HEAD, 5)
	for x: int in [0, 24]:
		_bar([front[0][x] + Vector3(0, 0.035, -0.01), front[0][x], front[1][x], front[2][x], front[3][x]], 0.0035, STEEL, HEAD, 5)
	# The strap under the chin.
	var strap := []
	for i in 15:
		var a := lerpf(-1.45, 1.45, i / 14.0)
		strap.append(Vector3((rx - 0.020) * sin(a), mid.y - 0.075 - 0.098 * cos(a), mid.z + 0.010 + 0.052 * cos(a)))
	_bar(strap, 0.0050, DARK, HEAD, 5)


## A school cap for the field, with the colour of the team: COLOR.r = 1 is the cloth that takes the colour, see kit.gdshader.
func _cap(box: AABB) -> void:
	const HEAD := 4
	var mid := Vector3(0, box.end.y - 0.092, (box.position.z + box.end.z) * 0.5 - 0.016)
	var rx := maxf(box.end.x, -box.position.x) + 0.007
	var rz_front := box.end.z - mid.z - 0.006
	var rz_back := mid.z - box.position.z + 0.010
	const W := 36
	const H := 9
	_net(W, H, func(i: int, j: int) -> Array:
		var a := TAU * i / W
		var k := float(j) / (H - 1)
		var t := k * PI * 0.5
		var seam := 0.0016 * (1.0 - smoothstep(0.0, 0.05, absf(fposmod(a / TAU * 6.0 + 0.5, 1.0) - 0.5))) * step(0.05, k) * step(k, 0.95)
		var rz := rz_front if cos(a) > 0.0 else rz_back
		var p := Vector3(rx * sin(a) * pow(sin(t), 0.72), 0.104 * cos(t) + 0.004 * sin(a * 2.0) * sin(t), rz * cos(a) * pow(sin(t), 0.72))
		p -= p.normalized() * seam * 2.0
		return [mid + p, Color(0.97, 0.97, 0.97, 0.0) * (0.80 if seam > 0.0008 else 1.0)], HEAD, true, true)
	_net(8, 3, func(i: int, j: int) -> Array:
		var a := TAU * i / 7.0
		return [mid + Vector3(cos(a) * 0.008 * j / 2.0, 0.1065 - 0.002 * j, sin(a) * 0.008 * j / 2.0), Color(0.8, 0.8, 0.8, 0.0)], HEAD, false)
	for face_ in 2:
		_net(15, 5, func(i: int, j: int) -> Array:
			var a := lerpf(-1.05, 1.05, i / 14.0)
			var k := j / 4.0
			var from := Vector3(rx * sin(a) * 0.99, 0.002, rz_front * cos(a) * 0.99)
			var p := from + Vector3(sin(a) * 0.25, 0, 1.0).normalized() * 0.062 * pow(maxf(0.0, cos(a * 1.35)), 0.7) * k
			p.y += -0.016 * k * k - 0.012 * absf(sin(a)) * k - 0.003 * face_
			return [mid + p, Color(0.93, 0.93, 0.93, 0.0) if face_ == 0 else Color(0.45, 0.45, 0.45, 0.0)], HEAD, face_ == 1)


func _pad(s: int) -> void:
	var shin := 12 + s * 3
	var foot := rest[13 + s * 3]
	var knee := rest[shin]
	var hip := rest[11 + s * 3]
	var side := 1.0 if s == 0 else -1.0
	var y0 := foot.y + 0.012
	var y1 := knee.y + 0.175
	const W := 29
	const H := 32
	var at := func(i: int, j: int, back: float) -> Array:
		var a := lerpf(-1.92, 1.92, i / float(W - 1))                # round the front of the leg
		var k := j / float(H - 1)
		var y := lerpf(y0, y1, k)
		var mid: Vector3
		if y < knee.y:
			mid = foot.lerp(knee, (y - foot.y) / (knee.y - foot.y))
		else:
			mid = knee + (knee - foot).normalized() * (y - knee.y) * 0.8 + (hip - knee).normalized() * (y - knee.y) * 0.2
		mid.y = y
		mid.z += 0.006 - 0.012 * smoothstep(0.3, 0.8, k)
		var r := lerpf(0.076, 0.089, smoothstep(0.0, 0.62, k)) + 0.010 * smoothstep(0.66, 0.80, k)
		var turn := 0.10 * side                                       # toes point a little outward
		# Seven long rolls below the knee, three bolsters across it, a flat wing above.
		var below := 1.0 - smoothstep(0.585, 0.605, k)
		var over_ := smoothstep(0.775, 0.795, k)
		var roll := absf(sin(a * 7.0 / 3.84 * PI + PI * 0.5))
		var h := (0.0150 * pow(roll, 0.55) + 0.005) * below * (1.0 - smoothstep(1.35, 1.9, absf(a)) * 0.55)
		var bolster := absf(sin((k - 0.595) / 0.19 * 3.0 * PI))
		h = maxf(h, (0.021 * pow(bolster, 0.5) + 0.006) * (1.0 - below) * (1.0 - over_) * (1.0 - smoothstep(1.2, 1.8, absf(a)) * 0.7))
		var wing := absf(sin(a * 5.0 / 3.84 * PI + PI * 0.5))
		h = maxf(h, (0.0085 * pow(wing, 0.6) + 0.004) * over_)
		# The top is round, and lower at the sides.
		var end := 1.0 - 0.115 * pow(absf(a) / 1.92, 2.6)
		if k > end:
			y = lerpf(y0, y1, end)
			mid.y = y
			h *= 0.4
		var rr := r + (h if back < 0.5 else -0.004)
		var p := mid + Vector3(sin(a + turn) * rr, 0, cos(a + turn) * rr * (1.0 + 0.05 * smoothstep(0.6, 0.9, k)))
		var col := WHITE
		var groove := (1.0 - smoothstep(0.0, 0.28, roll)) * below + (1.0 - smoothstep(0.0, 0.25, bolster)) * (1.0 - below) * (1.0 - over_) + (1.0 - smoothstep(0.0, 0.2, wing)) * over_ * 0.6
		col = col.lerp(CREAM * 0.55, clampf(groove, 0.0, 1.0) * 0.75)
		if absf(k - 0.60) < 0.010 or absf(k - 0.783) < 0.008 or absf(a) > 1.84:
			col = NAVY
		if back > 0.5:
			col = CREAM * 0.8
		col.a = 0.15
		return [p, col]
	_net(W, H, func(i: int, j: int) -> Array: return at.call(i, j, 0.0), shin, false)
	_net(W, H, func(i: int, j: int) -> Array: return at.call(i, j, 1.0), shin, true)
	# its edges
	for e in 2:
		_net(2, H, func(i: int, j: int) -> Array: return [(at.call(0 if e == 0 else W - 1, j, float(i)) as Array)[0], NAVY], shin, e == 0)
	_net(W, 2, func(i: int, j: int) -> Array: return [(at.call(i, H - 1, float(j)) as Array)[0], NAVY], shin, false)
	# Three straps behind.
	for q: float in [0.20, 0.47, 0.72]:
		_net(13, 3, func(i: int, j: int) -> Array:
			var a := lerpf(1.86, TAU - 1.86, i / 12.0)
			var y := lerpf(y0, y1, q) + (j - 1) * 0.016
			var mid := foot.lerp(knee, clampf((y - foot.y) / (knee.y - foot.y), 0.0, 1.25))
			var r := lerpf(0.079, 0.088, q) + 0.003 - 0.0015 * absf(j - 1.0)
			return [Vector3(mid.x + sin(a + 0.1 * side) * r, y, mid.z + cos(a + 0.1 * side) * r), CREAM if j == 1 else CREAM * 0.8], shin, false)


func _gloves(skin: ArrayMesh) -> void:
	# The glove itself is his own hand, a little thicker. So it closes round the bat exactly as the hand does.
	var a := skin.surface_get_arrays(0)
	var P: PackedVector3Array = a[Mesh.ARRAY_VERTEX]
	var N: PackedVector3Array = a[Mesh.ARRAY_NORMAL]
	var B: PackedInt32Array = a[Mesh.ARRAY_BONES]
	var X: PackedFloat32Array = a[Mesh.ARRAY_WEIGHTS]
	var I: PackedInt32Array = a[Mesh.ARRAY_INDEX]
	for s in 2:
		var hand := 7 + s * 3
		var wrist := rest[hand]
		var along := (rest[29 + s * 15] - wrist).normalized()
		var across := (rest[26 + s * 15] - rest[35 + s * 15]).normalized()
		var bend := (rest[31 + s * 15] - rest[29 + s * 15]).normalized()
		var palm := (bend - along * bend.dot(along)).normalized()
		var back := -palm
		var new_ := {}
		for t in range(0, I.size(), 3):
			var ok := true
			for k in 3:
				var p := P[I[t + k]]
				if (p - wrist).dot(along) < -0.030 or p.distance_to(wrist) > 0.24:
					ok = false
			if not ok:
				continue
			for k in 3:
				var i := I[t + k]
				if not new_.has(i):
					var d := (P[i] - wrist).dot(along)
					var thick := 0.0048 if d > 0.0 else 0.0060
					var inside := N[i].dot(palm)
					v.append(P[i] + N[i] * thick)
					c.append(Color(CREAM.r, CREAM.g, CREAM.b, 0.1) if inside > 0.2 else Color(WHITE.r, WHITE.g, WHITE.b, 0.1))
					for q in 4:
						bo.append(B[i * 4 + q])
						we.append(X[i * 4 + q])
					new_[i] = v.size() - 1
				ix.append(new_[i])
		# Sausages on the back of every finger, two for each bone but the last.
		for f in 5:
			var first := 23 + s * 15 + f * 3
			for k in 3:
				var bone := first + k
				var from := rest[bone]
				var to := rest[bone + 1] if k < 2 else rest[bone] + (rest[bone] - rest[bone - 1]) * 0.95
				var way := (to - from).normalized()
				var b := (back - way * back.dot(way)).normalized()
				if f == 0:
					b = ((rest[first] - rest[29 + s * 15]).normalized() * 0.5 + back * 0.8)
					b = (b - way * b.dot(way)).normalized()
				var w := way.cross(b).normalized()
				var parts := 2 if k == 0 else 1
				for g in parts:
					var p0 := from.lerp(to, (g + 0.04) / parts)
					var p1 := from.lerp(to, (g + 0.96) / parts)
					_sausage(p0, p1, b, w, 0.0128 if f > 0 else 0.0140, 0.0125, WHITE if (g + k) % 2 == 0 or f != 2 else WHITE, bone, 0.0065)
		# Two rolls across the back of the hand, and a band of towel round the wrist.
		for g in 3:
			var q := wrist + along * (0.022 + 0.026 * g)
			_sausage(q - across * 0.036, q + across * 0.036, back, along, 0.0135, 0.0130, WHITE if g != 1 else NAVY, hand, 0.0085)
		_net(18, 6, func(i: int, j: int) -> Array:
			var t := TAU * i / 18.0
			var fore := rest[6 + s * 3]
			var way := (wrist - fore).normalized()
			var x := way.cross(back).normalized()
			var y := x.cross(way)
			var k := j / 5.0
			var r := (0.041 + 0.0045 * sin(k * PI)) * (1.0 if j > 0 and j < 5 else 0.86)
			return [wrist + way * lerpf(-0.050, 0.008, k) + (x * cos(t) * r + y * sin(t) * r * 0.86), NAVY if j in [2, 3] else WHITE], hand, s == 1, true)


## A stuffed roll from one point to the other, lying on `up`.
func _sausage(p0: Vector3, p1: Vector3, up: Vector3, wide: Vector3, half: float, high: float, col: Color, bone: int, off: float) -> void:
	const W := 7
	const H := 5
	var way := (p1 - p0).normalized()
	var turned := way.cross(up).dot(wide) > 0.0
	_net(W, H, func(i: int, j: int) -> Array:
		var a := lerpf(-1.9, 1.9, i / float(W - 1))
		var k := j / float(H - 1)
		var s := pow(maxf(0.0, 1.0 - pow(absf(k * 2.0 - 1.0), 3.4)), 0.5)
		var p := p0.lerp(p1, k) + up * (off + cos(a) * high * s) + wide * sin(a) * half * (0.55 + 0.45 * s)
		var q := col if s > 0.35 else col * 0.62
		q.a = 0.12
		return [p, q], bone, not turned)
