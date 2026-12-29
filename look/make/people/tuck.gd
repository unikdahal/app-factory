extends SceneTree
## Pushes the skin that lies under a shirt a few millimetres further in, so that it never looks through when the neck turns.
## godot --headless --path . -s look/make/people/tuck.gd -- out   (writes the points)   python3 look/make/people/tuck.py   then: -- in
const DIR := "/tmp/tuck/"

func _init() -> void:
	var back := OS.get_cmdline_user_args().has("in")
	for f in DirAccess.get_files_at("res://look/people"):
		if not (f.ends_with("_skin.res") or f.ends_with("_face.res")) or f.contains("_far_"):
			continue
		var who := f.trim_suffix("_skin.res").trim_suffix("_face.res")
		var part := f.trim_suffix(".res").trim_prefix(who)          # the neck belongs to the face
		var m: ArrayMesh = load("res://look/people/" + f)
		if back:
			if not FileAccess.file_exists(DIR + who + part + ".new"):
				continue
			var s: Array = m.get("_surfaces")
			var v: PackedByteArray = s[0].vertex_data
			var n: PackedByteArray = FileAccess.get_file_as_bytes(DIR + who + part + ".new")
			assert(n.size() == int(s[0].vertex_count) * 12)
			for i in n.size():
				v[i] = n[i]
			s[0].vertex_data = v
			if s[0].has("blend_shapes"):
				# Every shape of the face holds whole places, so each of them goes in by the same bit.
				var was: PackedFloat32Array = FileAccess.get_file_as_bytes(DIR + who + part + ".skin").to_float32_array()
				var now: PackedFloat32Array = n.to_float32_array()
				var b: PackedByteArray = s[0].blend_shapes
				var each := v.size()
				assert(b.size() % each == 0)
				for k in b.size() / each:
					for i in now.size():
						if now[i] != was[i]:
							b.encode_float(k * each + i * 4, b.decode_float(k * each + i * 4) + now[i] - was[i])
				s[0].blend_shapes = b
			var sk: PackedByteArray = FileAccess.get_file_as_bytes(DIR + who + part + ".hold")
			assert(sk.size() == (s[0].skin_data as PackedByteArray).size())
			s[0].skin_data = sk
			m.set("_surfaces", s)
			ResourceSaver.save(m, "res://look/people/" + f, ResourceSaver.FLAG_COMPRESS)
			print("tucked ", who, part)
			continue
		var s: Array = m.get("_surfaces")
		_put(who + part + ".skin", (s[0].vertex_data as PackedByteArray).slice(0, int(s[0].vertex_count) * 12))
		_put(who + part + ".bones", s[0].skin_data)
		assert((m.surface_get_arrays(0)[0] as PackedVector3Array).to_byte_array() == (s[0].vertex_data as PackedByteArray).slice(0, int(s[0].vertex_count) * 12))
		for c: String in ["", "_w"]:
			var p := "res://look/people/%s%s_cloth.res" % [who, c]
			if ResourceLoader.exists(p):
				var a: Array = (load(p) as ArrayMesh).surface_get_arrays(0)
				_put(who + c + ".cloth", (a[0] as PackedVector3Array).to_byte_array())
				_put(who + c + ".cbones", ((load(p) as ArrayMesh).get("_surfaces") as Array)[0].skin_data)
				_put(who + c + ".tris", (a[ArrayMesh.ARRAY_INDEX] as PackedInt32Array).to_byte_array())
	quit()

func _put(name_: String, b: PackedByteArray) -> void:
	var f := FileAccess.open(DIR + name_, FileAccess.WRITE)
	f.store_buffer(b)
	f.close()
