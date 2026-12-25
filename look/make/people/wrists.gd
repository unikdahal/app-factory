extends SceneTree
## The lower arm turns with the hand, up to five sixths of half a circle. Between two bones that are turned that far a skin falls in like a
## sweet paper. This gives every body a third bone in the middle of the lower arm and lays the weights over all three, and it makes the
## wrists as thick as wrists are. It may be run again: godot --headless --path . -s look/make/people/wrists.gd

const NEW := ["half_fl", "half_fr", "half_al", "half_ar"]      # the same between shoulder and elbow
const THICK := 0.20


func _initialize() -> void:
	var dir := "res://look/people/"
	for f in DirAccess.get_files_at(dir):
		if not f.ends_with(".res"):
			continue
		var m := load(dir + f) as ArrayMesh
		if m == null:
			continue
		var a: Array = m.surface_get_arrays(0)
		if a[Mesh.ARRAY_BONES] == null:
			continue
		var who := f.get_slice("_", 0)
		var body: ArrayMesh = load(dir + who + ("_skin.res" if FileAccess.file_exists(dir + who + "_skin.res") else "_far_skin.res"))
		var names: PackedStringArray = body.get_meta("bones")
		var rest: Array = Array(body.get_meta("rest"))
		if m.has_meta("wrists") or rest.size() < 63:
			print("as it is: ", f, " ", rest.size())
			continue
		var v: PackedVector3Array = a[Mesh.ARRAY_VERTEX]
		var bones: PackedInt32Array = a[Mesh.ARRAY_BONES]
		var weights: PackedFloat32Array = a[Mesh.ARRAY_WEIGHTS]
		var per := bones.size() / v.size()
		var touched := 0
		for i in v.size():
			var w := {}
			for k in per:
				if weights[i * per + k] > 0.0:
					w[bones[i * per + k]] = float(w.get(bones[i * per + k], 0.0)) + weights[i * per + k]
			var changed := false
			for s in 2:
				var fore: float = w.get(6 + s * 3, 0.0)
				var twist: float = w.get(19 + s, 0.0)
				var hand: float = w.get(7 + s * 3, 0.0)
				if fore + twist + hand > 0.5 and "skin" in f:
					var from: Vector3 = rest[6 + s * 3]
					var to: Vector3 = rest[7 + s * 3]
					var n := (to - from).normalized()
					var h := (v[i] - from).dot(n)
					var u := h / from.distance_to(to)
					var on := from + n * h
					if (v[i] - on).length() < 0.05:
						v[i] = on + (v[i] - on) * (1.0 + THICK * smoothstep(0.45, 0.85, u) * (1.0 - smoothstep(1.0, 1.16, u)))
				if fore > 0.0 and twist > 0.0:
					var part := twist / (fore + twist)
					w[6 + s * 3] = (fore + twist) * maxf(0.0, 1.0 - 2.0 * part)
					w[19 + s] = (fore + twist) * maxf(0.0, 2.0 * part - 1.0)
					w[63 + s] = (fore + twist) * (1.0 - absf(1.0 - 2.0 * part))
					changed = true
				var swing: float = w.get(53 + s, 0.0)
				var arm: float = w.get(5 + s * 3, 0.0)
				if swing > 0.0 and arm > 0.0:
					var part := arm / (swing + arm)
					w[53 + s] = (swing + arm) * maxf(0.0, 1.0 - 2.0 * part)
					w[5 + s * 3] = (swing + arm) * maxf(0.0, 2.0 * part - 1.0)
					w[65 + s] = (swing + arm) * (1.0 - absf(1.0 - 2.0 * part))
					changed = true
			if changed:
				touched += 1
				var keys := w.keys()
				keys.sort_custom(func(x: int, y: int) -> bool: return w[x] > w[y])
				keys = keys.slice(0, per)
				var sum := 0.0
				for k: int in keys:
					sum += w[k]
				for k in per:
					bones[i * per + k] = keys[k] if k < keys.size() else 0
					weights[i * per + k] = w[keys[k]] / sum if k < keys.size() else 0.0
		if touched == 0 and not "skin" in f:
			continue
		a[Mesh.ARRAY_VERTEX] = v
		a[Mesh.ARRAY_BONES] = bones
		a[Mesh.ARRAY_WEIGHTS] = weights
		var out := ArrayMesh.new()
		for b in m.get_blend_shape_count():
			out.add_blend_shape(m.get_blend_shape_name(b))
		out.blend_shape_mode = m.blend_shape_mode
		var flags := m.surface_get_format(0) & ~((1 << Mesh.ARRAY_MAX) - 1)
		out.add_surface_from_arrays(Mesh.PRIMITIVE_TRIANGLES, a, m.surface_get_blend_shape_arrays(0), {}, flags)
		for k in m.get_meta_list():
			out.set_meta(k, m.get_meta(k))
		out.set_meta("wrists", true)
		if "skin" in f and names.size() == 63:
			names.append_array(PackedStringArray(NEW))
			var r2: Variant = body.get_meta("rest")
			r2.append(rest[6])
			r2.append(rest[9])
			r2.append(rest[53])
			r2.append(rest[54])
			out.set_meta("bones", names)
			out.set_meta("rest", r2)
		out.set_meta("changed", touched)
		ResourceSaver.save(out, "user://w_" + f, ResourceSaver.FLAG_COMPRESS)
		DirAccess.copy_absolute("user://w_" + f, dir + f)
		print("done ", f, " ", touched, " of ", v.size(), " points, shapes ", out.get_blend_shape_count())
	quit()
