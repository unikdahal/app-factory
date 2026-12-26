extends SceneTree
## Turns the files that look/make/people/export.py writes into meshes of the game.
## godot --headless --path . -s look/make/people.gd -- /folder/with/man/files [cloth]
## With a name behind the folder only that part is written.

var only := ""
var _bones: ArrayMesh                     # carries the joints; a person who is only seen from far away has them in his light body

func _initialize() -> void:
	var from := OS.get_cmdline_user_args()[0]
	if OS.get_cmdline_user_args().size() > 1:
		only = OS.get_cmdline_user_args()[1]
	DirAccess.make_dir_recursive_absolute("res://look/people")
	for f in DirAccess.get_files_at(from):
		if f.ends_with(".man"):
			_one(from.path_join(f), f.get_basename())
	quit()


func _one(path: String, who: String) -> void:
	var b := FileAccess.get_file_as_bytes(path)
	var n := b.decode_u32(0)
	var head: Dictionary = JSON.parse_string(b.slice(4, 4 + n).get_string_from_utf8())
	var at := [4 + n]
	var floats := func(count: int) -> PackedFloat32Array:
		var r := b.slice(at[0], at[0] + count * 4).to_float32_array()
		at[0] += count * 4
		return r
	var ints := func(count: int) -> PackedInt32Array:
		var r := b.slice(at[0], at[0] + count * 4).to_int32_array()
		at[0] += count * 4
		return r
	var far := FileAccess.get_file_as_bytes(path.get_basename() + ".lod")
	var fat := 0
	for part: Dictionary in head.parts:
		var lods := {}
		var levels := far.decode_u32(fat)
		fat += 4
		for i in levels:
			var size := far.decode_u32(fat + 4)
			lods[far.decode_float(fat)] = far.slice(fat + 8, fat + 8 + size * 4).to_int32_array()
			fat += 8 + size * 4
		var c := int(part.points)
		var a := []
		a.resize(Mesh.ARRAY_MAX)
		a[Mesh.ARRAY_VERTEX] = _v3(floats.call(c * 3))
		a[Mesh.ARRAY_NORMAL] = _v3(floats.call(c * 3))
		a[Mesh.ARRAY_TANGENT] = floats.call(c * 4)
		var uv: PackedFloat32Array = floats.call(c * 2)
		var u := PackedVector2Array()
		for i in c:
			u.append(Vector2(uv[i * 2], uv[i * 2 + 1]))
		a[Mesh.ARRAY_TEX_UV] = u
		var col: PackedFloat32Array = floats.call(c * 4)
		if part.name == "hair":
			var cc := PackedColorArray()
			for i in c:
				cc.append(Color(col[i * 4], col[i * 4 + 1], col[i * 4 + 2], 1))
			a[Mesh.ARRAY_COLOR] = cc
		a[Mesh.ARRAY_BONES] = ints.call(c * 4)
		a[Mesh.ARRAY_WEIGHTS] = floats.call(c * 4)
		a[Mesh.ARRAY_INDEX] = ints.call(int(part.tris) * 3)
		var m := ArrayMesh.new()
		var shapes: Array = []
		if not part.shapes.is_empty():
			m.blend_shape_mode = Mesh.BLEND_SHAPE_MODE_NORMALIZED
			for s: String in part.shapes:
				m.add_blend_shape(s)
				var d := []
				d.resize(3)
				# Whole places, not differences: directions are packed small, and a difference of zero cannot be packed.
				var moved := _v3(floats.call(c * 3))
				for i in c:
					moved[i] += a[Mesh.ARRAY_VERTEX][i]
				d[0] = moved
				d[1] = a[Mesh.ARRAY_NORMAL]
				d[2] = a[Mesh.ARRAY_TANGENT]
				shapes.append(d)
		if not only.is_empty() and part.name != only or part.name == "lashes":        # the lashes are a line on the lid (skinfix.py)
			continue
		var whole := a.duplicate()                            # the light body is cut from all of it
		if part.name == "skin" and not shapes.is_empty():
			_face(a, shapes, part.shapes, who)
			shapes = []
			m = ArrayMesh.new()
		var flags := 0
		if part.name == "cloth":
			# Where each point of the cloth lies on a person who stands still: folds are drawn there (see cloth.gdshader).
			var lies := PackedFloat32Array()
			for v: Vector3 in a[Mesh.ARRAY_VERTEX]:
				lies.append_array([v.x, v.y, v.z])
			a[Mesh.ARRAY_CUSTOM0] = lies
			flags = Mesh.ARRAY_CUSTOM_RGB_FLOAT << Mesh.ARRAY_FORMAT_CUSTOM0_SHIFT
		m.add_surface_from_arrays(Mesh.PRIMITIVE_TRIANGLES, a, shapes, {} if part.name == "skin" else lods, flags)      # a face stays whole: far people have a body of their own
		if part.name == "skin":
			m.set_meta("bones", PackedStringArray(head.bones))
			var rest := PackedVector3Array()
			for r: Array in head.rest:
				rest.append(Vector3(r[0], r[1], r[2]))
			m.set_meta("rest", rest)
			m.set_meta("grip", GripMaker.table(rest))
			m.set_meta("sole", head.sole)
			m.set_meta("top", head.top)
			_bones = m
		ResourceSaver.save(m, "res://look/people/%s_%s.res" % [who, part.name], ResourceSaver.FLAG_COMPRESS)
		a[Mesh.ARRAY_CUSTOM0] = null
		if part.name == "hair" and lods.is_empty():
			lods = {1.0: a[Mesh.ARRAY_INDEX]}
		if not lods.is_empty() and part.name != "eyes":
			whole[Mesh.ARRAY_CUSTOM0] = null
			_far(whole, lods.values()[mini({"skin": 0, "cloth": 0, "hair": 1}[part.name], lods.size() - 1)], who, part.name)
	print("%s: %d parts, %d bytes left" % [who, head.parts.size(), b.size() - at[0]])


## Only the face moves when he speaks. So only the face carries the ten shapes, and the rest of the skin is a plain mesh.
func _face(a: Array, shapes: Array, names: Array, who: String) -> void:
	var v: PackedVector3Array = a[Mesh.ARRAY_VERTEX]
	var moves := PackedByteArray()
	moves.resize(v.size())
	for d: Array in shapes:
		var w: PackedVector3Array = d[0]
		for i in v.size():
			if v[i].distance_squared_to(w[i]) > 1.2e-7:             # a third of a millimetre
				moves[i] = 1
	var face := PackedInt32Array()
	var other := PackedInt32Array()
	var index: PackedInt32Array = a[Mesh.ARRAY_INDEX]
	# The two pieces are counted in different ways, and a hair of light came through where they meet.
	# So the face also takes one still row behind the border, and the rest keeps that row too.
	var near := {}
	for t in range(0, index.size(), 3):
		if moves[index[t]] + moves[index[t + 1]] + moves[index[t + 2]] > 0:
			for q in 3: near[v[index[t + q]]] = true
	for t in range(0, index.size(), 3):
		if moves[index[t]] + moves[index[t + 1]] + moves[index[t + 2]] == 0 and (near.has(v[index[t]]) or near.has(v[index[t + 1]]) or near.has(v[index[t + 2]])):
			face.append_array(index.slice(t, t + 3))
	for t in range(0, index.size(), 3):
		(face if moves[index[t]] + moves[index[t + 1]] + moves[index[t + 2]] > 0 else other).append_array(index.slice(t, t + 3))
	var place := {}
	var order := PackedInt32Array()
	var idx := PackedInt32Array()
	for i in face:
		if not place.has(i):
			place[i] = order.size()
			order.append(i)
		idx.append(place[i])
	var pick := func(from: Array) -> Array:
		var b := []
		b.resize(from.size())
		for k in from.size():
			if from[k] == null or k == Mesh.ARRAY_INDEX and from.size() == Mesh.ARRAY_MAX:
				continue
			var each: int = from[k].size() / v.size()
			var out: Variant = from[k].duplicate()
			out.resize(order.size() * each)
			for i in order.size():
				for q in each:
					out[i * each + q] = from[k][order[i] * each + q]
			b[k] = out
		return b
	var f: Array = pick.call(a)
	f[Mesh.ARRAY_INDEX] = idx
	var m := ArrayMesh.new()
	m.blend_shape_mode = Mesh.BLEND_SHAPE_MODE_NORMALIZED
	for s: String in names:
		m.add_blend_shape(s)
	m.add_surface_from_arrays(Mesh.PRIMITIVE_TRIANGLES, f, shapes.map(func(d: Array) -> Array: return pick.call(d)))
	ResourceSaver.save(m, "res://look/people/%s_face.res" % who, ResourceSaver.FLAG_COMPRESS)
	# What is left loses the points that only the face has used.
	place.clear()
	order.clear()
	idx.clear()
	for i in other:
		if not place.has(i):
			place[i] = order.size()
			order.append(i)
		idx.append(place[i])
	var g: Array = pick.call(a)
	for k in g.size():
		a[k] = g[k]
	a[Mesh.ARRAY_INDEX] = idx


func _v3(f: PackedFloat32Array) -> PackedVector3Array:
	var r := PackedVector3Array()
	r.resize(f.size() / 3)
	for i in r.size():
		r[i] = Vector3(f[i * 3], f[i * 3 + 1], f[i * 3 + 2])
	return r


## The body for people in the distance: only the points that its lighter version needs, and a face that doesn't move.
func _far(a: Array, index: PackedInt32Array, who: String, part: String) -> void:
	var place := {}
	var order := PackedInt32Array()
	var idx := PackedInt32Array()
	for i in index:
		if not place.has(i):
			place[i] = order.size()
			order.append(i)
		idx.append(place[i])
	var b := []
	b.resize(Mesh.ARRAY_MAX)
	for k in Mesh.ARRAY_MAX:
		if a[k] == null or k == Mesh.ARRAY_INDEX:
			continue
		var each: int = a[k].size() / a[Mesh.ARRAY_VERTEX].size()
		var out: Variant = a[k].duplicate()
		out.resize(order.size() * each)
		for i in order.size():
			for q in each:
				out[i * each + q] = a[k][order[i] * each + q]
		b[k] = out
	b[Mesh.ARRAY_INDEX] = idx
	var m := ArrayMesh.new()
	m.add_surface_from_arrays(Mesh.PRIMITIVE_TRIANGLES, b)
	if part == "skin" and _bones != null:
		for k in _bones.get_meta_list():
			m.set_meta(k, _bones.get_meta(k))
	ResourceSaver.save(m, "res://look/people/%s_far_%s.res" % [who, part], ResourceSaver.FLAG_COMPRESS)
	if who == "you":
		print("  far %s: %d points, %d triangles" % [part, order.size(), idx.size() / 3])
