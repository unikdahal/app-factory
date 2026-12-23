class_name StreetView
extends Node3D
## The street, the people in it and the things they use. Only shows. Decides nothing.

const PLUM := Color("#7B4A62")
const ROSE := Color("#D9786A")
const MUSTARD := Color("#E3A93F")
const CREAM := Color("#F3E7CF")
const SLATE := Color("#8C93AD")
const DENIM := Color("#4C557F")
const KHAKI := Color("#A98A66")

var batter: Rig
var bat: MeshInstance3D
var bowler: Rig
var fielders: Array[Rig] = []
var watchers: Array[Rig] = []
var ball: MeshInstance3D
var ball_shadow: MeshInstance3D
var mark: MeshInstance3D
var streak: MeshInstance3D
var stumps: Array[MeshInstance3D] = []
var puffs: Array[MeshInstance3D] = []
var hand := 1.0                       # 1 right handed, -1 left handed
var _puff := 0
var _mark_mat: ShaderMaterial
var _streak_mesh := ImmediateMesh.new()
var _puff_age: Array[float] = []


func build() -> void:
	var env := Environment.new()
	env.background_mode = Environment.BG_SKY
	var sky := Sky.new()
	var sm := ShaderMaterial.new()
	sm.shader = load("res://look/shaders/sky.gdshader")
	sm.set_shader_parameter("dome", load("res://look/baked/sky.png"))
	sky.sky_material = sm
	sky.radiance_size = Sky.RADIANCE_SIZE_32
	sky.process_mode = Sky.PROCESS_MODE_QUALITY
	env.sky = sky
	env.ambient_light_source = Environment.AMBIENT_SOURCE_DISABLED
	env.reflected_light_source = Environment.REFLECTION_SOURCE_DISABLED
	var we := WorldEnvironment.new()
	we.environment = env
	add_child(we)

	var plane := PlaneMesh.new()
	plane.size = Vector2(190, 190)
	_still(plane, Looks.shader("ground"))
	var walls := Looks.shader("street")
	for i in 8:
		_still(load("res://look/baked/street_%d.res" % i), walls)
	var sway := _still(load("res://look/baked/street_sway_0.res"), walls)
	sway.extra_cull_margin = 1.0

	batter = _person("batter", Looks.wear(0, Looks.TEAM, DENIM, Color("#F2ECE0"), Color("#2A1E2B")), 1.0)
	bat = MeshInstance3D.new()
	bat.mesh = Things.bat()
	bat.material_override = Things.material()
	batter.add_child(bat)
	bowler = _person("bowler", Looks.wear(1, CREAM, PLUM, Color("#D9CDBE"), Color("#251B2A")), 0.98)
	var clothes := [
		["kid_a", Looks.wear(2, MUSTARD, DENIM), 0.93], ["kid_b", Looks.wear(0, ROSE, DENIM, Color("#EFE6D6"), Color("#2B1C22")), 0.95],
		["kid_c", Looks.wear(1, SLATE, KHAKI, Color("#EFE6D6"), Color("#2B2030"), Looks.BRICK), 0.90], ["kid_a", Looks.wear(3, CREAM, Looks.BRICK), 0.92],
		["kid_c", Looks.wear(2, PLUM, CREAM * 0.9, Color("#D9CDBE"), Color("#2B2030"), MUSTARD), 0.94]]
	for c: Array in clothes:
		fielders.append(_person(c[0], c[1], c[2]))
	for c: Array in [["kid_b", Looks.wear(1, MUSTARD, PLUM), 0.80, Vector3(-4.7, 0, -33.4)], ["kid_a", Looks.wear(0, SLATE, DENIM), 0.78, Vector3(-3.7, 0, -33.9)],
			["kid_c", Looks.wear(2, ROSE, DENIM, Color("#EFE6D6"), Color("#2B2030"), CREAM), 0.82, Vector3(4.4, 0, -33.6)],
			["kid_c", Looks.wear(3, MUSTARD, PLUM, Color("#EFE6D6"), Color("#2B2030"), ROSE), 0.84, Vector3(26.0, 0, -21.4)], ["kid_b", Looks.wear(2, CREAM, SLATE), 0.80, Vector3(27.0, 0, -20.0)],
			["kid_a", Looks.wear(1, ROSE, KHAKI), 0.83, Vector3(-25.2, 0, -22.4)], ["kid_a", Looks.wear(4, PLUM, CREAM * 0.9), 0.80, Vector3(-31.0, 0, 13.0)], ["kid_b", Looks.wear(0, SLATE, Looks.BRICK), 0.82, Vector3(33.4, 0, 5.0)]]:
		var w := _person(c[0], c[1], c[2])
		w.position = c[3]
		watchers.append(w)

	var tip := Color("#F2E7D0")
	for i in 3:
		var s := _still(Things.stick(0.74, 0.016, Color("#B98A5C"), tip), Things.material())
		stumps.append(s)
	for i in 3:                                              # and three at the other end, in a tin
		var s := _still(Things.stick(0.74, 0.016, Color("#B98A5C"), tip), Things.material())
		s.position = Vector3((i - 1) * 0.105, 0.0, -15.0)
	reset_stumps()

	var round_ := SphereMesh.new()
	round_.radius = 0.052
	round_.height = 0.104
	round_.radial_segments = 14
	round_.rings = 7
	var bm := Things.material()
	bm.set_shader_parameter("colour", Vector3(0.90, 0.95, 0.30))
	bm.set_shader_parameter("layer", 4.0)
	bm.set_shader_parameter("grain_size", Vector2(30, 30))
	bm.set_shader_parameter("gloss", 0.03)
	ball = _still(round_, bm)
	var disc := CylinderMesh.new()
	disc.top_radius = 0.062
	disc.bottom_radius = 0.062
	disc.height = 0.004
	disc.radial_segments = 14
	disc.rings = 1
	ball_shadow = _still(disc, _flat_shadow())

	var q := PlaneMesh.new()
	q.size = Vector2(1, 1)
	_mark_mat = Looks.shader("mark")
	mark = _still(q, _mark_mat)
	mark.position.y = 0.03
	mark.scale = Vector3(0.62, 1, 0.62)
	streak = _still(_streak_mesh, Looks.shader("streak"))
	streak.custom_aabb = AABB(Vector3(-80, -10, -80), Vector3(160, 80, 160))
	for i in 4:
		var quad := QuadMesh.new()
		quad.size = Vector2(1, 1)
		var pm := Looks.shader("puff")
		pm.set_shader_parameter("seed", float(i) * 0.31)
		var p := _still(quad, pm)
		p.custom_aabb = AABB(Vector3(-2, -2, -2), Vector3(4, 4, 4))
		p.visible = false
		puffs.append(p)
		_puff_age.append(1.0)


## Everything is drawn once, unseen, so that the first six does not stutter.
func warm_up() -> void:
	mark.visible = true
	_mark_mat.set_shader_parameter("fade", 0.004)
	for p in puffs:
		p.position = Vector3(0, 0.2, -4)
		p.material_override.set_shader_parameter("age", 0.999)
		p.visible = true
	draw_streak(PackedVector3Array([Vector3(0, 0.05, -5), Vector3(0, 0.05, -5.1)]), Vector3(0, 2, 6), 0.001, Color(1, 1, 1, 0.01))
	await get_tree().process_frame
	await get_tree().process_frame
	await get_tree().process_frame
	for i in puffs.size():
		if _puff_age[i] >= 1.0:
			puffs[i].visible = false


func _flat_shadow() -> ShaderMaterial:
	return Looks.shadow_material()


func _still(mesh: Mesh, mat: Material) -> MeshInstance3D:
	var m := MeshInstance3D.new()
	m.mesh = mesh
	m.material_override = mat
	m.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	add_child(m)
	return m


func _person(mesh: String, wear: Array, size: float) -> Rig:
	var r := Rig.new().setup(mesh, wear)
	r.scale = Vector3.ONE * size
	add_child(r)
	return r


func set_hand(h: float) -> void:
	hand = h
	if h > 0.0:
		batter.transform = Transform3D(Basis(Vector3(0, 0, -1), Vector3.UP, Vector3(1, 0, 0)), Vector3())
	else:
		batter.transform = Transform3D(Basis(Vector3(0, 0, 1), Vector3.UP, Vector3(-1, 0, 0)), Vector3())


## A place of the rules (x to the off side, z behind) as a place in the world.
func world(x: float, y: float, z: float) -> Vector3:
	return Vector3(x * hand, y, z)


## Bat first, then the hands go where the handle is, then the body.
func pose_batter(p: Pose, fix := Vector3.ZERO) -> void:
	var q := p.copy()
	q.bat_at += fix
	var down := q.bat_down.normalized()
	var back := q.hips + Vector3(0.0, 0.40, 0.10)
	for side in 2:
		var at := q.bat_at + down * (0.00 if side == 0 else 0.125)
		var to := back - at
		to -= down * to.dot(down)
		to = to.normalized()
		var wrist := at + to * 0.080
		if side == 0:
			q.hand_l = wrist
			q.grip_l = -down
			q.point_l = -to
		else:
			q.hand_r = wrist
			q.grip_r = -down
			q.point_r = -to
	# Arms have a length. If the bat is farther away, the whole body goes along.
	for turn in 2:
		var short_ := Vector3()
		var a := Rig.shoulder(q, 1.0)
		var b := Rig.shoulder(q, -1.0)
		var most := (Rig.UPPER + Rig.FORE) * 0.985
		var da := q.hand_l - a
		var db := q.hand_r - b
		if da.length() > most:
			short_ = da * (1.0 - most / da.length())
		if db.length() > most:
			var more := db * (1.0 - most / db.length())
			short_ = more if more.length() > short_.length() else short_
		if short_ == Vector3():
			break
		short_ = short_.limit_length(0.22)
		q.hips += short_ * Vector3(0.75, 0.55, 0.75)
		q.chest_turn += Vector3(short_.z * 0.7, 0, -short_.x * 0.5)
	if hand < 0.0:
		q = q.mirrored()
	batter.apply(q)
	var y := -q.bat_down.normalized()
	var z := q.bat_face - y * q.bat_face.dot(y)
	if z.length_squared() < 0.0001:
		z = Vector3(0.3, 0.1, 1) - y * y.dot(Vector3(0.3, 0.1, 1))
	z = z.normalized()
	bat.transform = Transform3D(Basis(y.cross(z), y, z), q.bat_at + y * 0.055)


func place_ball(at: Vector3, seen := true) -> void:
	ball.visible = seen
	ball_shadow.visible = seen
	ball.position = at
	# Far away the ball is drawn larger, so that the eye never loses it.
	var eye := get_viewport().get_camera_3d()
	if eye != null:
		var far := eye.global_position.distance_to(at) * tan(deg_to_rad(eye.fov * 0.5))
		ball.scale = Vector3.ONE * clampf(far / 5.4, 0.85, 2.6)
		ball_shadow.scale = ball.scale
	ball.rotation = Vector3(at.z * 3.0, 0, at.x * 3.0)
	# Its shadow is the ball pressed flat along the sun, like everyone's.
	ball_shadow.position = at


func show_mark(at: Vector3, grow: float, fade: float) -> void:
	mark.visible = fade > 0.01
	mark.position = Vector3(at.x, 0.03, at.z)
	_mark_mat.set_shader_parameter("grow", grow)
	_mark_mat.set_shader_parameter("fade", fade)


## The thin line of light behind a ball that was hit well.
func draw_streak(points: PackedVector3Array, eye: Vector3, width: float, colour: Color) -> void:
	_streak_mesh.clear_surfaces()
	if points.size() < 2:
		return
	_streak_mesh.surface_begin(Mesh.PRIMITIVE_TRIANGLE_STRIP)
	for i in points.size():
		var a := points[maxi(i - 1, 0)]
		var b := points[mini(i + 1, points.size() - 1)]
		var side := (b - a).cross(eye - points[i])
		if side.length_squared() < 0.0000001:
			side = Vector3.RIGHT
		var k := float(i) / (points.size() - 1)
		side = side.normalized() * width * k
		_streak_mesh.surface_set_color(Color(colour, k * colour.a))
		_streak_mesh.surface_add_vertex(points[i] + side)
		_streak_mesh.surface_set_color(Color(colour, k * colour.a))
		_streak_mesh.surface_add_vertex(points[i] - side)
	_streak_mesh.surface_end()


func puff(at: Vector3, size: float, colour := Color("#F0CDA0")) -> void:
	var p := puffs[_puff]
	_puff_age[_puff] = 0.0
	_puff = (_puff + 1) % puffs.size()
	p.position = at
	p.scale = Vector3.ONE * size
	p.visible = true
	p.material_override.set_shader_parameter("colour", Vector3(colour.r, colour.g, colour.b))


func breathe(dt: float) -> void:
	for i in puffs.size():
		if puffs[i].visible:
			_puff_age[i] += dt / 0.55
			puffs[i].material_override.set_shader_parameter("age", minf(_puff_age[i], 1.0))
			if _puff_age[i] >= 1.0:
				puffs[i].visible = false


func reset_stumps() -> void:
	for i in 3:
		stumps[i].position = Vector3((i - 1) * 0.105, 0.0, BallRule.STUMPS_Z)
		stumps[i].rotation = Vector3()


## Bowled: the sticks fly. `t` seconds after the ball got there.
func break_stumps(t: float, x: float) -> void:
	for i in 3:
		var side := (i - 1) - x * 2.0 * hand
		var up := 2.6 + 0.7 * i
		var y := maxf(0.02, up * t - 4.9 * t * t)
		var land := (up + sqrt(up * up + 0.98)) / 9.8
		var k := minf(t, land)
		stumps[i].position = Vector3((i - 1) * 0.105 + side * 0.75 * k, y, BallRule.STUMPS_Z + (1.5 + 0.4 * i) * k)
		stumps[i].rotation = Vector3(minf(1.0, k / land) * (PI * 1.5), side * 0.8 * k, side * 1.4 * k)


## Turn a person so that it looks along `dir`.
static func turn_to(r: Rig, dir: Vector3) -> void:
	r.rotation.y = atan2(dir.x, dir.z)
