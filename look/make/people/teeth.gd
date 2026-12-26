extends SceneTree
## Fifteen of twenty-one people had no teeth to be seen when they smiled: the upper lip hid them. teeth.py has worked out how much
## longer they have to be behind the lip. godot --headless --path . -s look/make/people/teeth.gd -- teeth.json


func _initialize() -> void:
	var far: Dictionary = JSON.parse_string(FileAccess.get_file_as_string(OS.get_cmdline_user_args()[0]))
	for who: String in far:
		var path := "res://look/people/%s_face.res" % who
		if not FileAccess.file_exists(path):
			continue
		var m: ArrayMesh = load(path)
		if m.has_meta("teeth"):
			print(who, " was done before")
			continue
		var a := m.surface_get_arrays(0)
		var shapes := m.surface_get_blend_shape_arrays(0)
		var v: PackedVector3Array = a[Mesh.ARRAY_VERTEX]
		var uv: PackedVector2Array = a[Mesh.ARRAY_TEX_UV]
		var tooth := PackedInt32Array()
		var hi := -9.0
		var lo := 9.0
		for i in v.size():
			if uv[i].x > 0.64 and uv[i].x < 0.86 and uv[i].y > 0.93:
				tooth.append(i)
				hi = maxf(hi, v[i].y)
				lo = minf(lo, v[i].y)
		for i in tooth:
			var by := Vector3(0, -(hi - v[i].y) / maxf(hi - lo, 0.001) * float(far[who][0]), float(far[who][1]))
			v[i] += by
			for s: Array in shapes:
				s[Mesh.ARRAY_VERTEX][i] += by
		a[Mesh.ARRAY_VERTEX] = v
		var out := ArrayMesh.new()
		out.blend_shape_mode = m.blend_shape_mode
		for i in m.get_blend_shape_count():
			out.add_blend_shape(m.get_blend_shape_name(i))
		out.add_surface_from_arrays(Mesh.PRIMITIVE_TRIANGLES, a, shapes, {}, 0)
		for k in m.get_meta_list():
			out.set_meta(k, m.get_meta(k))
		out.set_meta("teeth", true)
		out.resource_path = ""
		ResourceSaver.save(out, path, ResourceSaver.FLAG_COMPRESS)
		print(who, " ", tooth.size(), " points, ", snappedf(float(far[who][0]) * 1000.0, 0.1), " mm longer")
	quit()
