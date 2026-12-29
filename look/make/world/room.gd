extends SceneTree
## Turns the meshes of rooms.py and props.py into game files.
## godot --headless --path . -s look/make/world/room.gd -- [name...]

var FROM := (OS.get_environment("WORLD_WORK") if OS.has_environment("WORLD_WORK") else "/home/claude/work/world").path_join("")


func _init() -> void:
	for file in DirAccess.get_files_at(FROM):
		if not file.begins_with("room_") or not file.ends_with(".bin"):
			continue
		var name_ := file.trim_prefix("room_").trim_suffix(".bin")
		var args := OS.get_cmdline_user_args()
		if not args.is_empty() and not args.has(name_):
			continue
		var f := FileAccess.open(FROM + file, FileAccess.READ)
		var n := f.get_32()
		var m := f.get_32()
		var arr := []
		arr.resize(Mesh.ARRAY_MAX)
		arr[Mesh.ARRAY_VERTEX] = _v3(f.get_buffer(n * 12).to_float32_array())
		arr[Mesh.ARRAY_NORMAL] = _v3(f.get_buffer(n * 12).to_float32_array())
		var u := f.get_buffer(n * 8).to_float32_array()
		var uv := PackedVector2Array()
		for i in range(0, u.size(), 2):
			uv.append(Vector2(u[i], u[i + 1]))
		arr[Mesh.ARRAY_TEX_UV] = uv
		arr[Mesh.ARRAY_INDEX] = f.get_buffer(m * 12).to_int32_array()
		var mesh := ArrayMesh.new()
		mesh.add_surface_from_arrays(Mesh.PRIMITIVE_TRIANGLES, arr)
		ResourceSaver.save(mesh, "res://look/baked/room_%s.res" % name_, ResourceSaver.FLAG_COMPRESS)
		print("ROOM ", name_, " ", n, " points ", m, " triangles ", mesh.get_aabb())
	quit()


func _v3(f: PackedFloat32Array) -> PackedVector3Array:
	var out := PackedVector3Array()
	for i in range(0, f.size(), 3):
		out.append(Vector3(f[i], f[i + 1], f[i + 2]))
	return out
