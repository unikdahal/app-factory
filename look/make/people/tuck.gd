extends SceneTree
## Pushes the skin that lies under a shirt a few millimetres further in, so that it never looks through when the neck turns.
## godot --headless --path . -s look/make/people/tuck.gd -- out   (writes the points)   python3 look/make/people/tuck.py   then: -- in
const DIR := "/tmp/tuck/"

func _init() -> void:
	var back := OS.get_cmdline_user_args().has("in")
	for f in DirAccess.get_files_at("res://look/people"):
		if not f.ends_with("_skin.res") or f.contains("_far_"):
			continue
		var who := f.trim_suffix("_skin.res")
		var m: ArrayMesh = load("res://look/people/" + f)
		if back:
			if not FileAccess.file_exists(DIR + who + ".new"):
				continue
			var s: Array = m.get("_surfaces")
			var v: PackedByteArray = s[0].vertex_data
			var n: PackedByteArray = FileAccess.get_file_as_bytes(DIR + who + ".new")
			assert(n.size() == int(s[0].vertex_count) * 12)
			for i in n.size():
				v[i] = n[i]
			s[0].vertex_data = v
			m.set("_surfaces", s)
			ResourceSaver.save(m, "res://look/people/" + f, ResourceSaver.FLAG_COMPRESS)
			print("tucked ", who)
			continue
		var s: Array = m.get("_surfaces")
		_put(who + ".skin", (s[0].vertex_data as PackedByteArray).slice(0, int(s[0].vertex_count) * 12))
		assert((m.surface_get_arrays(0)[0] as PackedVector3Array).to_byte_array() == (s[0].vertex_data as PackedByteArray).slice(0, int(s[0].vertex_count) * 12))
		for c: String in ["", "_w"]:
			var p := "res://look/people/%s%s_cloth.res" % [who, c]
			if ResourceLoader.exists(p):
				var a: Array = (load(p) as ArrayMesh).surface_get_arrays(0)
				_put(who + c + ".cloth", (a[0] as PackedVector3Array).to_byte_array())
				_put(who + c + ".tris", (a[ArrayMesh.ARRAY_INDEX] as PackedInt32Array).to_byte_array())
	quit()

func _put(name_: String, b: PackedByteArray) -> void:
	var f := FileAccess.open(DIR + name_, FileAccess.WRITE)
	f.store_buffer(b)
	f.close()
