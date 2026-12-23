extends SceneTree
## Turns the files that look/make/people/export.py writes into meshes of the game.
## godot --headless --path . -s look/make/people.gd -- /folder/with/man/files

func _initialize() -> void:
	var from := OS.get_cmdline_user_args()[0]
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
		m.add_surface_from_arrays(Mesh.PRIMITIVE_TRIANGLES, a, shapes, lods)
		if part.name == "skin":
			m.set_meta("bones", PackedStringArray(head.bones))
			var rest := PackedVector3Array()
			for r: Array in head.rest:
				rest.append(Vector3(r[0], r[1], r[2]))
			m.set_meta("rest", rest)
			m.set_meta("sole", head.sole)
			m.set_meta("top", head.top)
		ResourceSaver.save(m, "res://look/people/%s_%s.res" % [who, part.name], ResourceSaver.FLAG_COMPRESS)
	print("%s: %d parts, %d bytes left" % [who, head.parts.size(), b.size() - at[0]])


func _v3(f: PackedFloat32Array) -> PackedVector3Array:
	var r := PackedVector3Array()
	r.resize(f.size() / 3)
	for i in r.size():
		r[i] = Vector3(f[i * 3], f[i * 3 + 1], f[i * 3 + 2])
	return r
