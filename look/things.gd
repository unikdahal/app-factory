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


## An old bat with tape around the handle. The handle top is at 0, the toe at -0.86, the flat side looks along +z.
static func bat(wood := Color("#F0D2A0"), tape := Color("#3E3557"), tape2 := Color("#D9CDBE")) -> ArrayMesh:
	var v := PackedVector3Array()
	var n := PackedVector3Array()
	var c := PackedColorArray()
	_loft([[0.035, circle(0.014, 8)], [0.02, circle(0.022, 8)], [-0.06, circle(0.020, 8)], [-0.12, circle(0.020, 8)], [-0.20, circle(0.020, 8)], [-0.27, circle(0.021, 8)], [-0.31, circle(0.026, 8)]],
		[tape, tape, tape2, tape, tape2, wood * 0.86], v, n, c)
	var wide := func(w: float, back: float, edge: float) -> PackedVector2Array:
		return PackedVector2Array([Vector2(-w, 0.012), Vector2(w, 0.012), Vector2(w, 0.012 - edge), Vector2(w * 0.35, 0.012 - back), Vector2(-w * 0.35, 0.012 - back), Vector2(-w, 0.012 - edge)])
	_loft([[-0.285, wide.call(0.026, 0.030, 0.024)], [-0.345, wide.call(0.060, 0.044, 0.030)], [-0.60, wide.call(0.066, 0.066, 0.036)], [-0.72, wide.call(0.066, 0.068, 0.036)], [-0.755, wide.call(0.066, 0.066, 0.036)], [-0.84, wide.call(0.064, 0.044, 0.030)], [-0.862, wide.call(0.050, 0.030, 0.024)]],
		[wood * 0.95, wood, wood * 1.03, tape.lerp(wood, 0.25), wood * 0.98, wood * 0.85], v, n, c)
	return _mesh(v, n, c)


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
