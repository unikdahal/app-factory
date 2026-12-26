extends SceneTree
## Turns the parts from animals.py into engine files. godot --headless --path . -s look/make/animals.gd


func _init() -> void:
	for file in DirAccess.get_files_at("res://look/baked"):
		if not file.ends_with(".ani"):
			continue
		var f := FileAccess.open("res://look/baked/" + file, FileAccess.READ)
		var nv := f.get_32()
		var nt := f.get_32()
		var a := []
		a.resize(Mesh.ARRAY_MAX)
		for slot: int in [Mesh.ARRAY_VERTEX, Mesh.ARRAY_NORMAL]:
			var q := f.get_buffer(nv * 12).to_float32_array()
			var out := PackedVector3Array()
			for i in range(0, q.size(), 3):
				out.append(Vector3(q[i], q[i + 1], q[i + 2]))
			a[slot] = out
		var c := f.get_buffer(nv * 16).to_float32_array()
		var cs := PackedColorArray()
		for i in range(0, c.size(), 4):
			cs.append(Color(c[i], c[i + 1], c[i + 2], c[i + 3]))
		a[Mesh.ARRAY_COLOR] = cs
		a[Mesh.ARRAY_INDEX] = f.get_buffer(nt * 12).to_int32_array()
		var mesh := ArrayMesh.new()
		mesh.add_surface_from_arrays(Mesh.PRIMITIVE_TRIANGLES, a)
		ResourceSaver.save(mesh, "res://look/baked/%s.res" % file.get_basename(), ResourceSaver.FLAG_COMPRESS)
		DirAccess.remove_absolute(ProjectSettings.globalize_path("res://look/baked/" + file))
	quit()
