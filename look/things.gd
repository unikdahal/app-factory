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
static func bat() -> ArrayMesh:
	var v := PackedVector3Array()
	var n := PackedVector3Array()
	var c := PackedColorArray()
	var tape := Color("#3E3557")
	var tape2 := Color("#D9CDBE")
	_loft([[0.035, circle(0.014, 8)], [0.02, circle(0.022, 8)], [-0.06, circle(0.020, 8)], [-0.12, circle(0.020, 8)], [-0.20, circle(0.020, 8)], [-0.27, circle(0.021, 8)], [-0.31, circle(0.026, 8)]],
		[tape, tape, tape2, tape, tape2, Looks.WOOD * 0.86], v, n, c)
	var wide := func(w: float, back: float, edge: float) -> PackedVector2Array:
		return PackedVector2Array([Vector2(-w, 0.012), Vector2(w, 0.012), Vector2(w, 0.012 - edge), Vector2(w * 0.35, 0.012 - back), Vector2(-w * 0.35, 0.012 - back), Vector2(-w, 0.012 - edge)])
	_loft([[-0.285, wide.call(0.026, 0.030, 0.024)], [-0.345, wide.call(0.060, 0.044, 0.030)], [-0.60, wide.call(0.066, 0.066, 0.036)], [-0.72, wide.call(0.066, 0.068, 0.036)], [-0.755, wide.call(0.066, 0.066, 0.036)], [-0.84, wide.call(0.064, 0.044, 0.030)], [-0.862, wide.call(0.050, 0.030, 0.024)]],
		[Looks.WOOD * 0.95, Looks.WOOD, Looks.WOOD * 1.03, Color("#C9BFB2"), Looks.WOOD * 0.98, Looks.WOOD * 0.85], v, n, c)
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


static func material() -> ShaderMaterial:
	return Looks.shader("plain")
