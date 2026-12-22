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


func figure(file: String) -> void:
	var f := FileAccess.open("res://look/baked/" + file, FileAccess.READ)
	f.get_buffer(4)
	var nv := f.get_32()
	var nt := f.get_32()
	var v := f.get_buffer(nv * 12).to_float32_array()
	var n := f.get_buffer(nv * 12).to_float32_array()
	var u := f.get_buffer(nv * 8).to_float32_array()
	var c := f.get_buffer(nv * 4).to_float32_array()
	var b := f.get_buffer(nv * 16).to_int32_array()
	var w := f.get_buffer(nv * 16).to_float32_array()
	var t := f.get_buffer(nt * 12).to_int32_array()
	var vs := PackedVector3Array()
	var ns := PackedVector3Array()
	var us := PackedVector2Array()
	var cs := PackedColorArray()
	for i in nv:
		vs.append(Vector3(v[i * 3], v[i * 3 + 1], v[i * 3 + 2]))
		ns.append(Vector3(n[i * 3], n[i * 3 + 1], n[i * 3 + 2]))
		us.append(Vector2(u[i * 2], u[i * 2 + 1]))
		cs.append(Color(c[i] / 8.0 + 0.0625, 0, 0, 1))
	var a := []
	a.resize(Mesh.ARRAY_MAX)
	a[Mesh.ARRAY_VERTEX] = vs
	a[Mesh.ARRAY_NORMAL] = ns
	a[Mesh.ARRAY_TEX_UV] = us
	a[Mesh.ARRAY_COLOR] = cs
	a[Mesh.ARRAY_BONES] = b
	a[Mesh.ARRAY_WEIGHTS] = w
	a[Mesh.ARRAY_INDEX] = t
	var mesh := ArrayMesh.new()
	mesh.add_surface_from_arrays(Mesh.PRIMITIVE_TRIANGLES, a)
	ResourceSaver.save(mesh, "res://look/baked/%s.res" % file.get_basename(), ResourceSaver.FLAG_COMPRESS)
	print(file, " ", nv, " points")


func shape(file: String) -> void:
	var f := FileAccess.open("res://look/baked/" + file, FileAccess.READ)
	f.get_buffer(4)
	var nv := f.get_32()
	var nt := f.get_32()
	var v := f.get_buffer(nv * 12).to_float32_array()
	var c := f.get_buffer(nv * 16).to_float32_array()
	var t := f.get_buffer(nt * 12).to_int32_array()
	var vs := PackedVector3Array()
	var cs := PackedColorArray()
	var us := PackedVector2Array()
	for i in nv:
		vs.append(Vector3(v[i * 3], v[i * 3 + 1], v[i * 3 + 2]))
		cs.append(Color(c[i * 4], c[i * 4 + 1], c[i * 4 + 2], 1))
		us.append(Vector2(maxf(0.0, c[i * 4 + 3]), 0.0 if c[i * 4 + 3] < 0.0 else 1.0))
	var a := []
	a.resize(Mesh.ARRAY_MAX)
	a[Mesh.ARRAY_VERTEX] = vs
	a[Mesh.ARRAY_COLOR] = cs
	a[Mesh.ARRAY_TEX_UV] = us
	a[Mesh.ARRAY_INDEX] = t
	var mesh := ArrayMesh.new()
	mesh.add_surface_from_arrays(Mesh.PRIMITIVE_TRIANGLES, a)
	ResourceSaver.save(mesh, "res://look/baked/%s.res" % file.get_basename(), ResourceSaver.FLAG_COMPRESS)
	print(file, " ", nv, " points")
