class_name GroundSet
extends Node3D
## One ground of chapter 2: the grass with its pitch, the rope, the people behind it, and around all that a picture of the country.
## The street stays what it was; StreetView.go() takes the one away and brings the other.

## rope: how far it is. The light that comes back from the ground is green on a lawn. `sky`: how the sky differs from that of the street.
const ALL := {
	"school": {"rope": 42.0, "far": true, "ring": 54.0, "green": Vector3(0.98, 1.02, 0.95), "dry": 0.0, "stripes": 1.0, "blades": 1.0, "crowd": 46, "back": Vector3(0.62, 0.86, 0.40)},
	"hill": {"rope": 40.0, "far": true, "ring": 52.0, "green": Vector3(0.90, 0.98, 0.98), "dry": 0.10, "stripes": 0.55, "blades": 1.35, "crowd": 24, "back": Vector3(0.60, 0.84, 0.46)},
	"river": {"rope": 41.0, "far": true, "ring": 53.0, "green": Vector3(1.10, 0.96, 0.80), "dry": 0.62, "stripes": 0.0, "blades": 1.1, "crowd": 22, "back": Vector3(0.96, 0.92, 0.72)},
	"garden": {"own_light": 2.15, "rope": 24.0, "far": false, "ring": 24.0, "green": Vector3(0.86, 1.0, 0.96), "dry": 0.0, "stripes": 0.8, "blades": 0.8, "crowd": 0, "back": Vector3(0.6, 0.8, 0.5)},
	"yard": {"rope": 22.0, "far": false, "ring": 21.0, "green": Vector3(1, 1, 1), "dry": 0.4, "stripes": 0.0, "blades": 0.0, "crowd": 0, "bare": 1.0, "back": Vector3(1.0, 0.9, 0.8)},
}

const HORIZONS = preload("res://look/baked/horizons.gd")

var what := ""
var data := {}
var turf: ShaderMaterial
var blades: MultiMeshInstance3D
var _crowd: Array[MultiMeshInstance3D] = []
var _pictures: Array[ShaderMaterial] = []


func build(name_: String) -> GroundSet:
	what = name_
	data = ALL[name_]
	var plane := PlaneMesh.new()
	plane.size = Vector2(300, 300)
	turf = Looks.shader("turf")
	for m: ShaderMaterial in [turf, Looks.shadow_material()]:
		_tell_turf(m)
	_still(plane, turf)
	if data.far:
		_around("far_%s" % what, 330.0, -4.0, 20.0, 2 if what == "hill" else 1, 0.0)
	elif what == "yard":
		_around("far_school", 48.0, -4.0, 20.0, 1, 0.0)          # between the houses one sees the same hills as from the school
	if ResourceLoader.exists("res://look/baked/ring_%s.webp" % what):
		_around("ring_%s" % what, data.ring, -4.0, 26.0, 3, 1.0)
	if what == "river":
		_water()
	_rope()
	if data.blades > 0.0:
		_blades()
	return self


## On one side the ground of River School ends at the water. A six over there is gone.
func _water() -> void:
	var m := PlaneMesh.new()
	m.size = Vector2(150.0, 560.0)
	var mat := Looks.shader("water")
	mat.set_shader_parameter("bank", 55.0)
	mat.set_shader_parameter("other_bank", 200.0)
	mat.render_priority = -18
	_still(m, mat).position = Vector3(125.0, 0.10, 0.0)


## Only the country far away, for a window.
static func country(name_: String) -> GroundSet:
	var g := GroundSet.new()
	g.what = name_
	g.data = ALL[name_]
	g._around("far_%s" % name_, 330.0, -4.0, 20.0, 1, 0.0)
	return g


func _tell_turf(m: ShaderMaterial) -> void:
	m.set_shader_parameter("rope", data.rope)
	m.set_shader_parameter("green", data.green)
	m.set_shader_parameter("dry", data.dry)
	m.set_shader_parameter("stripes", data.stripes)
	m.set_shader_parameter("bare", data.get("bare", 0.0))


## In the first match of the morning water still hangs on every blade.
func wet(dew: float) -> void:
	for m: ShaderMaterial in [turf, Looks.shadow_material()] + ([blades.material_override] if blades != null else []):
		m.set_shader_parameter("dew", dew)


func _still(mesh: Mesh, mat: Material) -> MeshInstance3D:
	var m := MeshInstance3D.new()
	m.mesh = mesh
	m.material_override = mat
	m.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	add_child(m)
	return m


## A wall all around with a picture on it, from `low` to `high` degrees as seen from the middle.
func _around(pic: String, far: float, low: float, high: float, order: int, wind: float) -> void:
	var path := "res://look/baked/%s.webp" % pic
	if not ResourceLoader.exists(path):
		return
	var t: TextureLayered = load(path)
	# Empty rows are absent on disk. Clip the wall as well, so those pixels never blend.
	var heights: Vector2 = HORIZONS.LIMITS[pic]
	low = maxf(low, heights.x)
	high = minf(high, heights.y)
	var v := PackedVector3Array()
	var idx := PackedInt32Array()
	var n := 72
	for i in n + 1:
		var a := TAU * i / n
		for y: float in [1.8 + far * tan(deg_to_rad(low)), 1.8 + far * tan(deg_to_rad(high))]:
			v.append(Vector3(sin(a) * far, y, -cos(a) * far))
		if i < n:
			var k := i * 2
			idx.append_array([k, k + 2, k + 1, k + 1, k + 2, k + 3])
	var arr := []
	arr.resize(Mesh.ARRAY_MAX)
	arr[Mesh.ARRAY_VERTEX] = v
	arr[Mesh.ARRAY_INDEX] = idx
	var m := ArrayMesh.new()
	m.add_surface_from_arrays(Mesh.PRIMITIVE_TRIANGLES, arr)
	var mat := ShaderMaterial.new()
	mat.shader = load("res://look/shaders/around.gdshader")
	mat.set_shader_parameter("picture", t)
	mat.set_shader_parameter("pieces", float(t.get_layers()))
	mat.set_shader_parameter("heights", heights)
	mat.set_shader_parameter("wind", wind)
	mat.set_shader_parameter("own_light", float(data.get("own_light", 0.0)))
	mat.render_priority = -20 + order
	_pictures.append(mat)
	_still(m, mat)


## The rope: thick, white, twisted.
func _rope() -> void:
	if what in ["garden", "yard"]:
		return
	var v := PackedVector3Array()
	var nor := PackedVector3Array()
	var col := PackedColorArray()
	var idx := PackedInt32Array()
	var n := 220
	var sides := 6
	for i in n + 1:
		var a := TAU * i / n
		var out := Vector3(sin(a), 0, -cos(a))
		var sag := 0.05 * sin(a * 31.0) + 0.09 * sin(a * 7.0)
		for k in sides:
			var b := TAU * k / sides
			var way := out * cos(b) + Vector3.UP * sin(b)
			v.append(out * (float(data.rope) + sag) + Vector3(0, 0.045, 0) + way * 0.045)
			nor.append(way)
			col.append(Color("#EDE9DF") if (i + k) % 3 != 0 else Color("#C9C2B2"))
			if i < n:
				var p := i * sides + k
				var q := i * sides + (k + 1) % sides
				idx.append_array([p, q, p + sides, q, q + sides, p + sides])
	var arr := []
	arr.resize(Mesh.ARRAY_MAX)
	arr[Mesh.ARRAY_VERTEX] = v
	arr[Mesh.ARRAY_NORMAL] = nor
	arr[Mesh.ARRAY_COLOR] = col
	arr[Mesh.ARRAY_INDEX] = idx
	var m := ArrayMesh.new()
	m.add_surface_from_arrays(Mesh.PRIMITIVE_TRIANGLES, arr)
	_still(m, Things.material())


func _blades() -> void:
	var d := Dice.new(77)
	var v := PackedVector3Array()
	var c := PackedColorArray()
	for i in 84:
		var at := Vector3(d.between(-0.5, 0.5), 0, d.between(-0.5, 0.5))
		var a := d.between(0.0, TAU)
		var across := Vector3(cos(a), 0, sin(a)) * d.between(0.0022, 0.0040)
		var lean := Vector3(d.between(-0.022, 0.022), d.between(0.026, 0.052), d.between(-0.022, 0.022))
		var turned := d.unit()
		for p: Array in [[at - across, 0.0], [at + across, 0.0], [at + lean, 1.0]]:
			v.append(p[0])
			c.append(Color(p[1], turned, 0))
	var arr := []
	arr.resize(Mesh.ARRAY_MAX)
	arr[Mesh.ARRAY_VERTEX] = v
	arr[Mesh.ARRAY_COLOR] = c
	var m := ArrayMesh.new()
	m.add_surface_from_arrays(Mesh.PRIMITIVE_TRIANGLES, arr)
	var mm := MultiMesh.new()
	mm.transform_format = MultiMesh.TRANSFORM_3D
	mm.mesh = m
	# At reduced 3D resolution individual blades disappear earlier. Keep the same
	# density beside the player and fade the patch out over a shorter distance.
	var side := 12 if get_viewport().scaling_3d_scale < 0.85 else 16
	mm.instance_count = side * side
	for i in mm.instance_count:
		mm.set_instance_transform(i, Transform3D(Basis(Vector3.UP, (i % 4) * PI * 0.5), Vector3(i % side, 0, i / side)))
	blades = MultiMeshInstance3D.new()
	blades.multimesh = mm
	var mat := Looks.shader("blades")
	mat.set_shader_parameter("field", float(side))
	mat.set_shader_parameter("tall", float(data.blades))
	mat.set_shader_parameter("green", data.green)
	mat.set_shader_parameter("dry", data.dry)
	blades.material_override = mat
	blades.custom_aabb = AABB(Vector3(-200, -5, -200), Vector3(400, 20, 400))
	blades.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	add_child(blades)


## Those who came to watch. They sit and stand behind the rope, and when the ball comes over it they jump up.
## Pictures of a few bodies in three poses, so sixty people cost next to nothing.
func fill(people: Array, count: int) -> void:
	_there = count > 0
	if DisplayServer.get_name() == "headless" or count <= 0 or not _crowd.is_empty():
		_mood = -1
		feel(0)
		return
	var d := Dice.new(what.hash() % 1000)
	var places: Array[Transform3D] = []
	for i in count:
		# In groups, as people stand. Nobody stands before the white screen behind the bowler.
		var group := i / 4
		var a := d.between(-0.02, 0.02) + TAU * fmod(group * 0.381966 + 0.11, 1.0) + (i % 4 - 1.5) * 0.019
		if absf(wrapf(a, -PI, PI)) < 0.17 or absf(absf(wrapf(a, -PI, PI)) - PI) < 0.10:
			a += 0.40
		var far := float(data.rope) + 1.6 + d.between(0.0, 1.3)
		var at := Vector3(sin(a), 0, -cos(a)) * far
		places.append(Transform3D(Basis(Vector3.UP, atan2(-at.x, -7.0 - at.z) + d.between(-0.35, 0.35)).scaled(Vector3.ONE * d.between(0.93, 1.04)), at))
	for n in people.size():
		if not Cast.here(people[n]):
			continue
		var mine: Array[Transform3D] = []
		var size_ := Transform3D(Basis.from_scale(Vector3.ONE * Cast.PEOPLE[people[n]]), Vector3.ZERO)
		for i in range(n, places.size(), people.size()):
			mine.append(places[i] * size_)
		for pose in 3:
			for part: Array in _spectator(people[n], n)[pose]:
				var mm := MultiMesh.new()
				mm.transform_format = MultiMesh.TRANSFORM_3D
				mm.mesh = part[0]
				mm.instance_count = mine.size()
				for i in mine.size():
					mm.set_instance_transform(i, mine[i])
				var node := MultiMeshInstance3D.new()
				node.multimesh = mm
				node.material_override = part[1]
				node.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
				node.set_meta("pose", pose)
				node.set_meta("who", n)
				add_child(node)
				_crowd.append(node)
	feel(0)


# The same five neighbours follow the team. Keep just their baked poses and
# materials, never a live skeleton or a reference to a previous ground.
static var _poses := {}


func _spectator(person: String, index: int) -> Array:
	var key := person + str(index)
	if _poses.has(key):
		return _poses[key]
	var r := Cast.make(person, false, false)
	add_child(r)
	var clothes := {}
	var poses := []
	for part: String in ["skin", "cloth", "hair"]:
		var p: MeshInstance3D = r.parts[part]
		var mat := Looks.shader("spectator")
		var original: ShaderMaterial = p.material_override
		mat.set_shader_parameter("colours", original.get_shader_parameter("strands" if part == "hair" else "colours"))
		if part == "hair":
			mat.set_shader_parameter("hair", original.get_shader_parameter("colour"))
		clothes[part] = mat
	for pose: Pose in [Moves.stand(0.3 + index), Moves.clap(0.3 * index), Moves.cheer(0.22)]:
		r.apply_now(pose)
		r.skeleton.force_update_all_bone_transforms()
		r.skeleton.notification(Skeleton3D.NOTIFICATION_UPDATE_SKELETON)
		var still := []
		for part: String in clothes:
			var p: MeshInstance3D = r.parts[part]
			still.append([p.bake_mesh_from_current_skeleton_pose(), clothes[part]])
		poses.append(still)
	r.queue_free()
	_poses[key] = poses
	return poses


var _mood := -1
var _there := true                       # on a morning with the roller nobody comes to watch


## 0 they watch, 1 they clap, 2 they are on their feet.
func feel(mood: int) -> void:
	if mood == _mood:
		return
	_mood = mood
	for m in _crowd:
		# Never all of them at once: some only clap when the others jump.
		var own := mood if mood == 0 or int(m.get_meta("who")) % 3 != 0 else 1
		m.visible = _there and int(m.get_meta("pose")) == own
