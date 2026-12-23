class_name Things
## Bat, ball, stumps and other small shapes, built once from a few points.


static func _mesh(v: PackedVector3Array, n: PackedVector3Array, c: PackedColorArray) -> ArrayMesh:
	var a := []
	a.resize(Mesh.ARRAY_MAX)
	a[Mesh.ARRAY_VERTEX] = v
	a[Mesh.ARRAY_NORMAL] = n
	a[Mesh.ARRAY_COLOR] = c
	var m := ArrayMesh.new()
	m.add_surface_from_arrays(Mesh.PRIMITIVE_TRIANGLES, a)
	return m


## A closed tube through rings of points. Each ring: [y, points as Vector2(x, z)...], one colour for each ring gap.
static func _loft(rings: Array, colours: Array, v: PackedVector3Array, n: PackedVector3Array, c: PackedColorArray) -> void:
	for r in rings.size() - 1:
		var a: Array = rings[r]
		var b: Array = rings[r + 1]
		var pa: PackedVector2Array = a[1]
		var pb: PackedVector2Array = b[1]
		for i in pa.size():
			var j := (i + 1) % pa.size()
			var p0 := Vector3(pa[i].x, a[0], pa[i].y)
			var p1 := Vector3(pa[j].x, a[0], pa[j].y)
			var p2 := Vector3(pb[j].x, b[0], pb[j].y)
			var p3 := Vector3(pb[i].x, b[0], pb[i].y)
			_quad(p0, p1, p2, p3, colours[r], v, n, c)
	for end in [0, rings.size() - 1]:
		var e: Array = rings[end]
		var pts: PackedVector2Array = e[1]
		for i in range(1, pts.size() - 1):
			var q := [Vector3(pts[0].x, e[0], pts[0].y), Vector3(pts[i].x, e[0], pts[i].y), Vector3(pts[i + 1].x, e[0], pts[i + 1].y)]
			if end != 0:
				q.reverse()
			var up := Vector3(0, 1 if e[0] > rings[rings.size() - 1 if end == 0 else 0][0] else -1, 0)
			for p: Vector3 in q:
				v.append(p)
				n.append(up)
				c.append(colours[0 if end == 0 else rings.size() - 2])


static func _quad(p0: Vector3, p1: Vector3, p2: Vector3, p3: Vector3, col: Color, v: PackedVector3Array, n: PackedVector3Array, c: PackedColorArray) -> void:
	var nn := (p1 - p0).cross(p3 - p0).normalized()
	if nn.length_squared() < 0.5:
		nn = (p2 - p1).cross(p3 - p1).normalized()
	var mid := (p0 + p2) * 0.5
	if nn.dot(Vector3(mid.x, 0, mid.z)) < 0.0:
		nn = -nn
		for p in [p0, p1, p2, p0, p2, p3]:
			v.append(p)
			n.append(nn)
			c.append(col)
	else:
		for p in [p0, p2, p1, p0, p3, p2]:
			v.append(p)
			n.append(nn)
			c.append(col)


static func circle(r: float, count: int, squash := 1.0) -> PackedVector2Array:
	var p := PackedVector2Array()
	for i in count:
		var a := TAU * i / count
		p.append(Vector2(cos(a) * r, sin(a) * r * squash))
	return p


## A bat of willow: a rubber grip with ridges, round shoulders, a bowed face, a spine on the back, a round toe with tape.
## The handle ends at -0.01, the toe is at -0.885, the flat side looks along +z.
static func bat(wood := Color("#F0D2A0"), tape := Color("#3E3557"), tape2 := Color("#D9CDBE")) -> ArrayMesh:
	const N := 28
	var rings: Array = []             # [y, points, colours]
	# The handle.
	for i in 5:
		var a := PI * 0.5 * i / 4.0
		rings.append(_grip_ring(-0.010 - 0.009 * (1.0 - cos(a)), 0.0185 * maxf(0.25, sin(a)), N, tape * 0.9))
	var y := -0.021
	var k := 0
	while y > -0.245:
		var ridge := 0.0008 if k % 2 == 0 else -0.0006
		var ring_ := tape2 if y > -0.030 or y < -0.232 else (tape if k % 2 == 0 else tape * 0.78)
		rings.append(_grip_ring(y, 0.0182 + ridge, N, ring_))
		y -= 0.0055
		k += 1
	rings.append(_grip_ring(-0.246, 0.0168, N, wood * 0.80))
	rings.append(_grip_ring(-0.262, 0.0178, N, wood * 0.84))
	# The blade.
	for i in 41:
		var u := i / 40.0
		var at := -0.268 - 0.617 * u
		var s := clampf(u / 0.115, 0.0, 1.0)
		var shoulder := sqrt(1.0 - (1.0 - s) * (1.0 - s))
		var w := lerpf(0.019, 0.0555, shoulder)
		var toe := clampf((u - 0.955) / 0.045, 0.0, 1.0)
		var close := sqrt(maxf(0.0, 1.0 - toe * toe * 0.88))
		w *= lerpf(0.72, 1.0, close)
		var edge := lerpf(0.020, 0.030 + 0.006 * sin(clampf((u - 0.3) / 0.6, 0.0, 1.0) * PI), shoulder) * lerpf(0.55, 1.0, close)
		var spine := lerpf(0.032, 0.046 + 0.018 * exp(-pow((u - 0.66) / 0.24, 2.0)), shoulder) * lerpf(0.45, 1.0, close)
		var pts := PackedVector2Array()
		var cols: Array[Color] = []
		for q in N:
			var x := 0.0
			var z := 0.0
			if q < 12:                           # the face, from one edge to the other
				var f := q / 11.0 * 2.0 - 1.0
				x = f * w
				z = 0.012 + 0.0035 * (1.0 - f * f) - 0.0045 * pow(absf(f), 10.0)
			else:                                # round the edge and over the spine
				var f := 1.0 - (q - 12) / 15.0 * 2.0
				x = w * signf(f) * (1.0 - pow(1.0 - absf(f), 1.35)) * (1.0 if absf(f) < 0.99 else 0.985)
				z = 0.012 - edge - (spine - edge) * pow(1.0 - absf(x) / w, 1.25)
				if absf(f) > 0.99:
					z = 0.012 - edge * 0.45
			pts.append(Vector2(x, z))
			# Willow has straight lines along the blade, and a used one has marks of the ball.
			var grain := 1.0 + 0.035 * sin(x * 720.0) + 0.02 * sin(x * 310.0 + 1.3)
			var c := wood * grain
			if q < 12:
				var depth := u / 0.24
				if absf(x) < 0.0155 * (1.0 - depth):
					c = wood * 0.80               # the end of the handle, let into the blade
				var hit := exp(-pow((u - 0.66) / 0.11, 2.0) - pow(x / 0.034, 2.0))
				c = c.lerp(Color("#A65B48"), 0.26 * hit * (0.6 + 0.4 * sin(q * 5.3 + i * 2.9)))
			else:
				c = c * 0.94
			if u > 0.885 and u < 0.945:
				c = tape.lerp(wood, 0.12)
			elif u > 0.30 and u < 0.335 and q >= 12:
				c = tape2
			cols.append(Color(c.r, c.g, c.b))
		rings.append([at, pts, cols])
	return _smooth(rings, N)


static func _grip_ring(y: float, r: float, count: int, col: Color) -> Array:
	var p := PackedVector2Array()
	var c: Array[Color] = []
	for q in count:
		# The same order of points as on the blade: the first twelve look along +z.
		var a := PI - PI * q / 11.0 if q < 12 else -PI * (q - 11) / 17.0
		p.append(Vector2(cos(a) * r, sin(a) * r * 1.06 - 0.004))
		c.append(col)
	return [y, p, c]


## A closed skin over rings with the same number of points, with soft light over the bends.
static func _smooth(rings: Array, count: int) -> ArrayMesh:
	var v := PackedVector3Array()
	var n := PackedVector3Array()
	var c := PackedColorArray()
	for r in rings.size():
		var pts: PackedVector2Array = rings[r][1]
		var up: Array = rings[maxi(r - 1, 0)]
		var low: Array = rings[mini(r + 1, rings.size() - 1)]
		for i in count:
			var a := pts[(i + count - 1) % count]
			var b := pts[(i + 1) % count]
			var along := Vector3(low[1][i].x - up[1][i].x, low[0] - up[0], low[1][i].y - up[1][i].y)
			var nn := Vector3(b.x - a.x, 0, b.y - a.y).cross(along)
			if nn.length_squared() < 1.0e-14:
				nn = Vector3(pts[i].x, 0, pts[i].y)
			nn = nn.normalized()
			if nn.dot(Vector3(pts[i].x, 0, pts[i].y + 0.012)) < 0.0:
				nn = -nn
			v.append(Vector3(pts[i].x, rings[r][0], pts[i].y))
			n.append(nn)
			c.append(rings[r][2][i])
	var index := PackedInt32Array()
	for r in rings.size() - 1:
		for i in count:
			var j := (i + 1) % count
			var o := r * count
			index.append_array([o + i, o + j, o + count + i, o + j, o + count + j, o + count + i])
	for end in 2:
		var r := 0 if end == 0 else rings.size() - 1
		var first := v.size()
		var middle := Vector2()
		for q: Vector2 in rings[r][1]:
			middle += q / count
		v.append(Vector3(middle.x, rings[r][0], middle.y))
		n.append(Vector3(0, 1 if end == 0 else -1, 0))
		c.append(rings[r][2][0])
		for i in count:
			v.append(Vector3(rings[r][1][i].x, rings[r][0], rings[r][1][i].y))
			n.append(Vector3(0, 1 if end == 0 else -1, 0))
			c.append(rings[r][2][i])
		for i in count:
			var j := (i + 1) % count
			index.append_array([first, first + 1 + j, first + 1 + i] if end == 0 else [first, first + 1 + i, first + 1 + j])
	var a := []
	a.resize(Mesh.ARRAY_MAX)
	a[Mesh.ARRAY_VERTEX] = v
	a[Mesh.ARRAY_NORMAL] = n
	a[Mesh.ARRAY_COLOR] = c
	a[Mesh.ARRAY_INDEX] = index
	var m := ArrayMesh.new()
	m.add_surface_from_arrays(Mesh.PRIMITIVE_TRIANGLES, a)
	return m


## One of the three sticks: turned round, a groove at the top, a point in the earth, chalk at the head.
static func stump() -> ArrayMesh:
	var rings: Array = []
	var wood := Color("#A8743F")
	for r: Array in [[0.740, 0.006, 1], [0.737, 0.0125, 1], [0.728, 0.0165, 1], [0.716, 0.0168, 1], [0.712, 0.0145, 1], [0.704, 0.0145, 1], [0.700, 0.0170, 1], [0.590, 0.0175, 1], [0.586, 0.0175, 0], [0.300, 0.0182, 0], [0.030, 0.0182, 2], [0.0, 0.0176, 2]]:
		var c: Color = [wood, Color("#EFE5D0"), wood * 0.74][r[2]]
		var ring := _grip_ring(r[0], r[1], 16, Color(c.r, c.g, c.b))
		rings.append([ring[0], circle(r[1], 16), ring[2]])
	return _smooth(rings, 16)


static func stick(height: float, r: float, col: Color, tip: Color) -> ArrayMesh:
	var v := PackedVector3Array()
	var n := PackedVector3Array()
	var c := PackedColorArray()
	_loft([[0.0, circle(r, 7)], [height * 0.82, circle(r * 0.95, 7)], [height, circle(r * 0.85, 7)]], [col, tip], v, n, c)
	return _mesh(v, n, c)


static func brick() -> ArrayMesh:
	var v := PackedVector3Array()
	var n := PackedVector3Array()
	var c := PackedColorArray()
	var q := PackedVector2Array([Vector2(-0.12, -0.055), Vector2(0.12, -0.055), Vector2(0.12, 0.055), Vector2(-0.12, 0.055)])
	_loft([[0.0, q], [0.075, q]], [Looks.BRICK], v, n, c)
	return _mesh(v, n, c)


## A box between two corners, for books and paper.
static func _box(a: Vector3, b: Vector3, col: Color, top: Color, v: PackedVector3Array, n: PackedVector3Array, c: PackedColorArray, turn := Basis()) -> void:
	for side: Array in [[Vector3(1, 0, 0), Vector3(0, 1, 0), Vector3(0, 0, 1)], [Vector3(0, 1, 0), Vector3(0, 0, 1), Vector3(1, 0, 0)], [Vector3(0, 0, 1), Vector3(1, 0, 0), Vector3(0, 1, 0)]]:
		for end in 2:
			var w: Vector3 = side[0]
			var o: Vector3 = b * w if end == 1 else a * w
			var u0: Vector3 = a * side[1]
			var u1: Vector3 = b * side[1]
			var w0: Vector3 = a * side[2]
			var w1: Vector3 = b * side[2]
			var q := [o + u0 + w0, o + u1 + w0, o + u1 + w1, o + u0 + w1]
			if end == 1:
				q.reverse()
			var nn := turn * (w if end == 1 else -w)
			for i: int in [0, 1, 2, 0, 2, 3]:
				v.append(turn * (q[i] as Vector3))
				n.append(nn)
				c.append(top if w.y > 0.5 and end == 1 else col)


## Asha's open book: two halves, paper on top, a red back. It lies in the xz plane, the reader is at -z.
static func book() -> ArrayMesh:
	var v := PackedVector3Array()
	var n := PackedVector3Array()
	var c := PackedColorArray()
	var red := Color("#A83A34")
	var paper := Color("#F1EAD6")
	for s: float in [-1.0, 1.0]:
		var t := Basis(Vector3(0, 0, 1), 0.16 * s)
		var x0 := minf(0.0, s * 0.105)
		_box(Vector3(x0, -0.006, -0.075), Vector3(x0 + 0.105, 0.0, 0.075), red, red, v, n, c, t)
		_box(Vector3(x0 + 0.003, 0.0, -0.071), Vector3(x0 + 0.102, 0.008, 0.071), paper * 0.9, paper, v, n, c, t)
		for i in 6:
			var z := -0.055 + i * 0.020
			_box(Vector3(x0 + 0.012, 0.008, z), Vector3(x0 + 0.012 + (0.080 if i % 3 != 2 else 0.05), 0.0084, z + 0.004), Color("#5A6C9C"), Color("#5A6C9C"), v, n, c, t)
	return _mesh(v, n, c)


static func pen() -> ArrayMesh:
	return stick(0.14, 0.004, Color("#2A56A8"), Color("#F0F0F0"))


## A small glass of milk tea.
static func tea() -> ArrayMesh:
	var v := PackedVector3Array()
	var n := PackedVector3Array()
	var c := PackedColorArray()
	var glass := Color("#C9D6D8")
	_loft([[-0.045, circle(0.022, 10)], [-0.035, circle(0.023, 10)], [0.022, circle(0.028, 10)], [0.045, circle(0.030, 10)]], [glass, Color("#B9793F"), glass], v, n, c)
	return _mesh(v, n, c)


## Eleven letters with a string around them.
static func letters() -> ArrayMesh:
	var v := PackedVector3Array()
	var n := PackedVector3Array()
	var c := PackedColorArray()
	for i in 6:
		var t := Basis(Vector3.UP, sin(i * 2.3) * 0.07)
		var col := Color("#EFE3C4") if i % 2 == 0 else Color("#DCCDA8")
		_box(Vector3(-0.085, -0.018 + i * 0.006, -0.055), Vector3(0.085, -0.0128 + i * 0.006, 0.055), col * 0.88, col, v, n, c, t)
	var string := Color("#B23A30")
	_box(Vector3(-0.0035, -0.021, -0.059), Vector3(0.0035, 0.0200, 0.059), string, string, v, n, c)
	_box(Vector3(-0.090, -0.021, -0.0035), Vector3(0.090, 0.0200, 0.0035), string, string, v, n, c)
	return _mesh(v, n, c)


static func material() -> ShaderMaterial:
	return Looks.shader("plain")
