extends SceneTree
## Turns the shapes from figure.py and street.py into engine files.
## godot --headless --path . -s look/make/bake.gd

const Rig := preload("res://look/rig.gd")


func _init() -> void:
	var dir := DirAccess.open("res://look/baked")
	for file in dir.get_files():
		if file.ends_with(".fig"):
			figure(file)
		elif file.ends_with(".msh"):
			shape(file)
	quit()


func _v3(f: PackedFloat32Array) -> PackedVector3Array:
	var out := PackedVector3Array()
	for i in range(0, f.size(), 3):
		out.append(Vector3(f[i], f[i + 1], f[i + 2]))
	return out


func _v2(f: PackedFloat32Array) -> PackedVector2Array:
	var out := PackedVector2Array()
	for i in range(0, f.size(), 2):
		out.append(Vector2(f[i], f[i + 1]))
	return out


func figure(file: String) -> void:
	var f := FileAccess.open("res://look/baked/" + file, FileAccess.READ)
	f.get_buffer(4)
	var nv := f.get_32()
	var nt := f.get_32()
	var a := []
	a.resize(Mesh.ARRAY_MAX)
	a[Mesh.ARRAY_VERTEX] = _v3(f.get_buffer(nv * 12).to_float32_array())
	a[Mesh.ARRAY_NORMAL] = _v3(f.get_buffer(nv * 12).to_float32_array())
	a[Mesh.ARRAY_TEX_UV] = _v2(f.get_buffer(nv * 8).to_float32_array())
	a[Mesh.ARRAY_TEX_UV2] = _v2(f.get_buffer(nv * 8).to_float32_array())
	var place := f.get_buffer(nv * 4).to_float32_array()
	var open_ := f.get_buffer(nv * 4).to_float32_array()
	var cs := PackedColorArray()
	for i in nv:
		cs.append(Color(place[i] / 8.0 + 0.0625, open_[i], 0, 1))
	a[Mesh.ARRAY_COLOR] = cs
	a[Mesh.ARRAY_BONES] = f.get_buffer(nv * 16).to_int32_array()
	a[Mesh.ARRAY_WEIGHTS] = f.get_buffer(nv * 16).to_float32_array()
	a[Mesh.ARRAY_INDEX] = f.get_buffer(nt * 12).to_int32_array()
	var mesh := ArrayMesh.new()
	mesh.add_surface_from_arrays(Mesh.PRIMITIVE_TRIANGLES, a)
	ResourceSaver.save(mesh, "res://look/baked/%s.res" % file.get_basename(), ResourceSaver.FLAG_COMPRESS)


## Houses and other still things, in slices around the middle, so that only what is seen gets drawn.
func shape(file: String) -> void:
	var f := FileAccess.open("res://look/baked/" + file, FileAccess.READ)
	f.get_buffer(4)
	for part in f.get_32():
		var nv := f.get_32()
		var nt := f.get_32()
		var a := []
		a.resize(Mesh.ARRAY_MAX)
		a[Mesh.ARRAY_VERTEX] = _v3(f.get_buffer(nv * 12).to_float32_array())
		a[Mesh.ARRAY_NORMAL] = _v3(f.get_buffer(nv * 12).to_float32_array())
		var c := f.get_buffer(nv * 16).to_float32_array()
		var l := f.get_buffer(nv * 16).to_float32_array()
		var s := f.get_buffer(nv * 4).to_float32_array()
		var cs := PackedColorArray()
		var us := PackedVector2Array()
		var bytes := PackedByteArray()
		var leaf := 0
		for i in nv:
			cs.append(Color(c[i * 4], c[i * 4 + 1], c[i * 4 + 2], c[i * 4 + 3]))
			var leafy := int(l[i * 4 + 3] * 16.0 + 0.5) == 5
			if leafy:                                # a card with leaves: its four corners
				us.append([Vector2(0, 0), Vector2(1, 0), Vector2(1, 1), Vector2(0, 1)][leaf % 4])
				leaf += 1
			else:
				us.append(Vector2(s[i], 0))
			for k in 4:
				bytes.append(int(clampf(l[i * 4 + k], 0.0, 1.0) * 255.0 + 0.5))
		a[Mesh.ARRAY_COLOR] = cs
		a[Mesh.ARRAY_TEX_UV] = us
		a[Mesh.ARRAY_CUSTOM0] = bytes
		a[Mesh.ARRAY_INDEX] = f.get_buffer(nt * 12).to_int32_array()
		var mesh := ArrayMesh.new()
		mesh.add_surface_from_arrays(Mesh.PRIMITIVE_TRIANGLES, a, [], {}, Mesh.ARRAY_CUSTOM_RGBA8_UNORM << Mesh.ARRAY_FORMAT_CUSTOM0_SHIFT)
		ResourceSaver.save(mesh, "res://look/baked/%s_%d.res" % [file.get_basename(), part], ResourceSaver.FLAG_COMPRESS)
