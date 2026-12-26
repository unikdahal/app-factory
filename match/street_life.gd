class_name StreetLife
extends Node3D
## What goes on in a street while others play: a kite, a rickshaw, dust in the light, prints in the sand, steam over the tea, a cat at
## night. Nothing here touches the ball.

var over: OverPlay
var kite: MeshInstance3D
var _kite_down := -1.0
var _rick: MeshInstance3D
var _rick_t := -1.0
var _next_rick := 14.0
var _motes: MultiMeshInstance3D
var _prints: MultiMeshInstance3D
var _print := 0
var _things := {}
var _t := 0.0
var _steam := 0.0
var place := ""
const PRINTS := 44
## Where the kite stands in the sky: high behind the bowler, a little to the off side.
const KITE := Vector3(12.0, 21.0, -52.0)


func build(walls: Material) -> void:
	kite = _thing("kite", walls)
	kite.scale = Vector3.ONE * 2.6
	_rick = _thing("rickshaw", walls)
	_rick.visible = false
	for n: String in ["set_pitch", "cat"]:
		_things[n] = _thing(n, walls)
		_things[n].visible = false
	# The dogs of the street sleep where they like, and a cow has stood there since the morning.
	for q: Array in [["dog", -12.0, -32.6, 0.5, Color(0.92, 0.86, 0.80), 1.12], ["dog", 29.8, 9.0, 2.0, Color(0.55, 0.50, 0.48), 1.12], ["dog", 3.0, 33.0, 1.0, Color(1.25, 1.22, 1.15), 1.12], ["cow", -21.5, -27.0, 0.75, Color.WHITE, 1.0]]:
		var a := MeshInstance3D.new()
		a.mesh = load("res://look/baked/%s.res" % q[0])
		var fur := Looks.shader("fur")
		fur.set_shader_parameter("tint", Vector3(q[4].r, q[4].g, q[4].b))
		fur.set_shader_parameter("size", 1.0 if q[0] == "dog" else 2.2)
		fur.set_shader_parameter("breath", 0.007 if q[0] == "dog" else 0.012)
		a.material_override = fur
		a.transform = Transform3D(Basis(Vector3.UP, q[3]).scaled(Vector3.ONE * q[5]), Vector3(q[1], 0, q[2]))
		a.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
		add_child(a)
	_motes = MultiMeshInstance3D.new()
	var mm := MultiMesh.new()
	mm.transform_format = MultiMesh.TRANSFORM_3D
	mm.mesh = QuadMesh.new()
	mm.instance_count = 60
	for i in mm.instance_count:
		mm.set_instance_transform(i, Transform3D())
	_motes.multimesh = mm
	var m := ShaderMaterial.new()
	m.shader = load("res://look/shaders/motes.gdshader")
	_motes.material_override = m
	_motes.custom_aabb = AABB(Vector3(-8, 0, -14), Vector3(16, 4, 18))
	_motes.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	add_child(_motes)
	_prints = MultiMeshInstance3D.new()
	var pm := MultiMesh.new()
	pm.transform_format = MultiMesh.TRANSFORM_3D
	pm.use_colors = true
	var q := PlaneMesh.new()
	q.size = Vector2(0.115, 0.30)
	pm.mesh = q
	pm.instance_count = PRINTS
	for i in PRINTS:
		pm.set_instance_transform(i, Transform3D(Basis().scaled(Vector3.ZERO), Vector3()))
	_prints.multimesh = pm
	var p := ShaderMaterial.new()
	p.shader = load("res://look/shaders/print.gdshader")
	p.render_priority = -1
	_prints.material_override = p
	_prints.custom_aabb = AABB(Vector3(-4, 0, -20), Vector3(8, 0.1, 26))
	_prints.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	add_child(_prints)


func _thing(name_: String, mat: Material) -> MeshInstance3D:
	var m := MeshInstance3D.new()
	m.mesh = load("res://look/baked/%s_0.res" % name_)
	m.material_override = mat
	m.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	add_child(m)
	return m


## A shoe leaves its print where it has stood. After a while the oldest one is swept away.
func step(at: Vector3, way: Vector3, deep := 1.0) -> void:
	way.y = 0.0
	if way.length() < 0.01:
		way = Vector3.FORWARD
	var z := -way.normalized()
	_prints.multimesh.set_instance_transform(_print, Transform3D(Basis(Vector3.UP.cross(z), Vector3.UP, z), Vector3(at.x, 0.006 + 0.0001 * (_print % 9), at.z)))
	_prints.multimesh.set_instance_color(_print, Color(1, 1, 1, deep))
	_print = (_print + 1) % PRINTS


## Which place and hour one sees now. An empty place is the match.
func scene(place_: String, hour: String) -> void:
	place = place_
	_things.set_pitch.visible = place == "pitch"
	var cat: MeshInstance3D = _things.cat
	cat.visible = hour in ["night", "dusk"] and place in ["home", "shop", "wall", "roof"]
	match place:
		"home": cat.transform = Transform3D(Basis(Vector3.UP, -0.55), Vector3(11.0, 0, -36.9))
		"shop": cat.transform = Transform3D(Basis(Vector3.UP, 0.9), Vector3(-10.9, 0, -35.2))
		"wall": cat.transform = Transform3D(Basis(Vector3.UP, 0.5), Vector3(-15.6, 1.2, -35.0))
		"roof": cat.transform = Transform3D(Basis(Vector3.UP, 0.1), Vector3(-5.6, 7.05, -37.6))


## A big hit in the direction of the kite: the ball cuts its string.
func six(angle: float) -> bool:
	if _kite_down < 0.0 and absf(angle - 13.0) < 11.0:
		_kite_down = 0.0
		return true
	return false


## The window over the tea shop. One pane in each match, not more: Uncle Das has only so many.
var broken := false


func window(angle: float) -> Vector3:
	if broken or absf(angle + 13.0) > 7.0:
		return Vector3()
	broken = true
	return Vector3(-9.4, 4.6, -37.2)


func _process(dt: float) -> void:
	dt = Clock.delta(dt)
	_t += dt
	var calm: bool = (over.step_down if over != null else 0) > 0
	_motes.visible = not calm and Hours.now in ["gold", "morning", "dusk"]
	# The kite pulls at its string. When it is cut it sails away and comes down, and tomorrow there is a new one.
	if _kite_down >= 0.0:
		_kite_down += dt
		var k := _kite_down
		kite.position = KITE + Vector3(-1.4 * k + 1.8 * sin(k * 1.9), -0.55 * k * minf(k, 4.0) * 0.5, -0.6 * k)
		kite.rotation = Vector3(0.7 + 0.3 * sin(k * 2.3), 0.4 * k, 1.1 * sin(k * 1.9))
		kite.visible = k < 9.0
		if k > 60.0:
			_kite_down = -1.0
	else:
		kite.visible = true
		kite.position = KITE + Vector3(3.2 * sin(_t * 0.31) + 0.8 * sin(_t * 1.13), 1.7 * sin(_t * 0.47 + 1.0) + 0.5 * sin(_t * 1.7), 0)
		kite.rotation = Vector3(0.35, 0.0, 0.32 * sin(_t * 0.31 + 0.9) + 0.10 * sin(_t * 1.9))
	# Somebody has to go somewhere, always. It passes behind the first houses.
	if _rick_t < 0.0:
		_next_rick -= dt
		if _next_rick <= 0.0 and not calm:
			_rick_t = 0.0
	else:
		_rick_t += dt
		var x := -13.0 + _rick_t * 5.2
		_rick.visible = x < 13.0
		_rick.position = Vector3(x, 0.012 * absf(sin(_t * 17.0)), -47.2)
		_rick.rotation.z = 0.008 * sin(_t * 11.0)
		if x >= 13.0:
			_rick_t = -1.0
			_next_rick = 24.0 + 20.0 * randf()
	if place == "shop":
		_steam -= dt
		if _steam <= 0.0:
			_steam = 0.42
			over.view.puff(Vector3(-8.6, 0, -37.5) + Basis(Vector3.UP, 0.18) * Vector3(-1.55, 1.42, 0.80), 0.34, Color("#E9EDF2"))
