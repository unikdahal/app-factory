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
var batter_shown: Pose                 # with everything the body did to reach the bat
var partner: Rig                       # stands at the other end and runs
var partner_bat: MeshInstance3D
var guests: Array[Rig] = []
var _pool := {}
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

	batter = _person("you", true)
	bat = MeshInstance3D.new()
	bat.mesh = Things.bat()
	bat.material_override = Things.material()
	batter.add_child(bat)
	partner_bat = MeshInstance3D.new()
	partner_bat.mesh = Things.bat(Color("#E3C08C"), Color("#7A2F2A"), Color("#D9CDBE"))
	partner_bat.material_override = Things.material()
	for who: String in ["rafi", "girl", "small", "sunny", "boy"]:
		fielders.append(_from_pool(who, false))
	cast_match("bablu", "sunny", "")
	for c: Array in [["boy", Vector3(-4.7, 0, -33.4)], ["small", Vector3(-3.7, 0, -33.9)], ["girl", Vector3(4.4, 0, -33.6)], ["uncle", Vector3(26.0, 0, -21.4)],
			["boy", Vector3(27.0, 0, -20.0)], ["rafi", Vector3(-25.2, 0, -22.4)], ["uncle", Vector3(-31.0, 0, 13.0)], ["sunny", Vector3(33.4, 0, 5.0)]]:
		var w := _person(c[0])
		w.position = c[1]
		watchers.append(w)

	for i in 3:
		var s := _still(Things.stump(), Things.material())
		stumps.append(s)
	for i in 3:                                              # and three at the other end, in a tin
		var s := _still(Things.stump(), Things.material())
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


## The same person is made once and used again: "rafi" may bowl today and stand in the field tomorrow.
func _from_pool(who: String, near: bool) -> Rig:
	var key := who + ("+" if near else "")
	if not _pool.has(key):
		_pool[key] = _person(who, near)
	return _pool[key]


const GUEST_AT := {"coach": Vector3(-10.4, 0, -32.4), "father": Vector3(7.4, 0, -33.0), "mother": Vector3(8.3, 0, -33.3), "sister": Vector3(6.6, 0, -32.6), "uncle": Vector3(-8.7, 0, -33.6)}


## Who bowls, who runs with you, and who has come to watch.
func cast_match(vs: String, runs: String, guest: String) -> void:
	for r: Rig in _pool.values():
		r.visible = false
	bowler = _from_pool(vs, true)
	partner = _from_pool(runs, true)
	if partner_bat.get_parent() != null:
		partner_bat.get_parent().remove_child(partner_bat)
	partner.add_child(partner_bat)
	fielders.clear()
	for who: String in ["rafi", "girl", "small", "sunny", "boy", "neel"]:
		if who != vs and who != runs and fielders.size() < 5:
			fielders.append(_from_pool(who, false))
	guests.clear()
	var here: Array = GUEST_AT.keys() if guest == "all" else [guest]
	for who: String in here:
		if GUEST_AT.has(who):
			var g := _from_pool(who, false)
			g.position = GUEST_AT[who]
			guests.append(g)
	for r: Rig in fielders + guests + [bowler, partner]:
		r.visible = true
	# Nobody stands twice on the street.
	for w in watchers:
		w.visible = not (w.who == vs or w.who == runs)


func _person(who: String, near := false) -> Rig:
	var r := Cast.make(who, true, near)
	add_child(r)
	return r


func set_hand(h: float) -> void:
	hand = h
	batter._turn_ms = 0.0
	if h > 0.0:
		batter.transform = Transform3D(Basis(Vector3(0, 0, -1), Vector3.UP, Vector3(1, 0, 0)), Vector3())
	else:
		batter.transform = Transform3D(Basis(Vector3(0, 0, 1), Vector3.UP, Vector3(-1, 0, 0)), Vector3())


## A place of the rules (x to the off side, z behind) as a place in the world.
func world(x: float, y: float, z: float) -> Vector3:
	return Vector3(x * hand, y, z)


## Bat first, then the hands go where the handle is, then the body.
var _lean := Vector3()
var _lean_ms := 0.0


static func _reach_out(q: Pose, by: Vector3) -> void:
	q.hips += by * Vector3(0.75, 0.55, 0.75)
	q.chest_turn += Vector3(by.z * 0.7, 0, -by.x * 0.5)


## The two hands touch each other on the handle.
const BETWEEN_HANDS := 0.094


func pose_batter(p: Pose, soft := true, fix := Vector3.ZERO) -> void:
	batter.careful = true
	var q := (batter.soften(p) if soft else p).copy()
	if not soft:
		batter.hold(p)
	q.bat_at += fix
	q.level = 1.0
	var down := q.bat_down.normalized()
	# How everybody learns it: lay the bat on its face and pick it up. The two Vs between thumb and finger lie in one line down the
	# back of the bat. So the hands stand a quarter turn apart: the top hand comes from the off side with its back to the bowler,
	# the bottom hand comes from behind with its back to the keeper.
	var out_face := (q.bat_face - down * q.bat_face.dot(down)).normalized()
	var off := down.cross(out_face)
	_face_hands(batter, q, down)
	# Arms have a length, and they don't fold flat. If the bat is too far away, the whole body goes along: it leans, and the shoulder
	# that is behind comes round. Hands that would lie on a shoulder stay a little before it.
	var need := Vector3()
	for again in 3:
		var turn := 0.0
		var lean := Vector3()
		for side in 2:
			var by := _strain(batter, q, down, side)
			if by.length_squared() < 0.000001:
				continue
			if by.dot(_from_shoulder) < 0.0:
				q.bat_at -= by * 0.8
				continue
			var arm := batter.shoulder(q, 1.0 if side == 0 else -1.0) - batter.ribs()
			turn += (arm.z * by.x - arm.x * by.z) / maxf(arm.x * arm.x + arm.z * arm.z, 0.02)
			if by.length() > lean.length():
				lean = by
		q.chest_turn.y += clampf(turn, -0.45, 0.45) * 0.8
		lean = lean.limit_length(0.16) * (0.75 if again == 0 else 0.6)
		need += lean
		_reach_out(q, lean)
	# Leaning out is quick, coming back is not: a body has weight.
	var now := Clock.ms()
	var dt := (now - _lean_ms) / 1000.0
	_lean_ms = now
	var still := _lean * exp(-dt * 7.0) if dt < 0.3 and dt >= 0.0 and Engine.get_process_frames() > Rig.hard_until else Vector3()
	if still.length() > need.length() + 0.001:
		_reach_out(q, still * (1.0 - need.length() / still.length()))
		_lean = still
	else:
		_lean = need
	# What is still too far comes to him.
	for again in 3:
		var a := _strain(batter, q, down, 0)
		var b := _strain(batter, q, down, 1)
		q.bat_at -= a if a.length() > b.length() else b
	var ways: Array[Vector3] = [(-0.94 * out_face - 0.35 * off).normalized(), (0.94 * off - 0.35 * out_face).normalized()]
	for again in 2:
		_take(batter, q, 0, q.bat_at, down, ways[0], 1.0)
		_take(batter, q, 1, q.bat_at + down * BETWEEN_HANDS, down, ways[1], 1.0)
		var a := _short(batter, q, 0)
		var b := _short(batter, q, 1)
		if again == 1 or (a == Vector3() and b == Vector3()):
			break
		q.bat_at -= a if a.length() > b.length() else b
	if hand < 0.0:
		q = q.mirrored()
	batter_shown = q
	batter.apply_now(q)
	var y := -q.bat_down.normalized()
	var z := q.bat_face - y * q.bat_face.dot(y)
	if z.length_squared() < 0.0001:
		z = Vector3(0.3, 0.1, 1) - y * y.dot(Vector3(0.3, 0.1, 1))
	z = z.normalized()
	bat.transform = Transform3D(Basis(y.cross(z), y, z), q.bat_at + y * 0.055)


var _from_shoulder := Vector3()


## How far the place of a hand on the handle lies outside of what its arm can do: away from the shoulder if it is too far, toward it if
## it is too near.
func _strain(r: Rig, q: Pose, down: Vector3, side: int) -> Vector3:
	var at := q.bat_at + down * BETWEEN_HANDS * side
	_put(q, side, at)
	_from_shoulder = at - r.shoulder(q, 1.0 if side == 0 else -1.0)
	var far := _from_shoulder.length()
	var arm := r.upper + r.fore
	if far > arm + 0.02:
		return _from_shoulder * (1.0 - (arm + 0.02) / far)
	var least := arm * 0.58
	if far < least:
		var out := (_from_shoulder / maxf(far, 0.01) + r.ahead() * 0.7).normalized()
		var by := -out * (least - far)
		return by if by.dot(_from_shoulder) < 0.0 else -_from_shoulder.normalized() * (least - far)
	return Vector3()


## By how much an arm is too short for the place where its hand should be.
func _short(r: Rig, q: Pose, side: int) -> Vector3:
	var d := (q.hand_l if side == 0 else q.hand_r) - r.shoulder(q, 1.0 if side == 0 else -1.0)
	var most := (r.upper + r.fore) * 0.985
	return d * (1.0 - most / d.length()) if d.length() > most + 0.002 else Vector3()


## A batter always has his hands before his chest. Where a swing goes round him, the chest turns with it and the hands stay outside
## the ribs, so no arm has to go through the body.
func _face_hands(r: Rig, q: Pose, down: Vector3) -> void:
	r.shoulder(q, 1.0)
	var l := r.in_chest(q.bat_at + down * BETWEEN_HANDS * 0.5)
	var near := smoothstep(-0.85, -0.60, l.y) * (1.0 - smoothstep(0.30, 0.46, l.y)) * (1.0 - smoothstep(0.95, 1.2, Vector2(l.x, l.z).length()))
	var way := atan2(l.x, l.z)
	# Hands that are behind him don't say which way round.
	var turn := clampf(way - clampf(way, -0.78, 0.78), -1.3, 1.3) * near * (1.0 - smoothstep(2.0, 3.0, absf(way)))
	turn = r.steady("chest", turn, 9.0)
	if absf(turn) > 0.001:
		q.chest_turn.y += turn
		q.hips_turn.y += turn * 0.35
	r.shoulder(q, 1.0)
	var most := Vector3()
	for k: float in [0.0, 1.0]:
		var push := r.out_of_chest(q.bat_at + down * BETWEEN_HANDS * k)
		if push.length() > most.length():
			most = push
	q.bat_at += Vector3(r.steady("px", most.x, 3.0), r.steady("py", most.y, 3.0), r.steady("pz", most.z, 3.0))


## A hand takes a handle. `way` is where its fingers should point. A wrist only bends so far, so the hand slides round the handle and
## lies across it a little, and the elbow goes where the forearm comes out right. Among all these it takes what costs least and lies
## near what it did in the picture before, so that nothing jumps. `strict` is how much the grip matters; with one
## hand the grip is free and the elbow stays where the pose wants it.
func _take(r: Rig, q: Pose, side: int, at: Vector3, down: Vector3, way: Vector3, strict: float) -> void:
	var pole := q.elbow_l if side == 0 else q.elbow_r
	var ka: String = "lr"[side] + "a"
	var kx: String = "lr"[side] + "x"
	var known := r.has_held(kx)
	var was := Vector2(r.held(ka), r.held(kx))
	_put(q, side, Rig.wrist_for(at, _lay(way, down, Vector2(was.y, 0)), -down, side))
	var from := r.shoulder(q, 1.0 if side == 0 else -1.0)
	var best := was
	var least := 1e9
	var stay := 0.10 if known else 0.0
	# First near the last one. All ways round only when that is not good.
	for i in 10:
		if i == 1 and known and least < 0.22:
			break
		var a := was.x if i == 0 else (i - 5) * 0.4
		var x := was.y
		# Where the forearm would like the hand to be, and that again from there.
		for again in 2:
			var arm := _forearm(r, from, at, down, way, pole, side, Vector2(a, x))
			var flat := arm - down * arm.dot(down)
			var want := way.signed_angle_to(flat, down) if flat.length() > 0.05 else x
			if known and absf(want - was.y) > PI:
				want += TAU * signf(was.y - want)
			x = clampf(want - clampf(want * 0.35, -0.6, 0.6), -3.4, 3.4)
		var c := _cost(r, from, at, down, way, pole, side, Vector2(a, x), strict) + stay * (Vector2(a, x) - was).length_squared()
		if c < least:
			least = c
			best = Vector2(a, x)
	# And a little finer around it.
	var step := 0.2
	for again in 3:
		for d: Vector2 in [Vector2(step, 0), Vector2(-step, 0), Vector2(0, step), Vector2(0, -step)]:
			var c := _cost(r, from, at, down, way, pole, side, best + d, strict) + stay * (best + d - was).length_squared()
			if c < least:
				least = c
				best += d
		step *= 0.5
	best = Vector2(r.steady(ka, best.x, 22.0), r.steady(kx, best.y, 26.0))
	var line := (at - from).normalized()
	pole = pole.rotated(line, best.x)
	var last := _forearm(r, from, at, down, way, pole, side, Vector2(0, best.y))
	var dir := _lay(way, down, Vector2(best.y, _tilt(last, down)))
	_put(q, side, Rig.wrist_for(at, dir, -down, side))
	if side == 0:
		q.elbow_l = pole
		q.grip_l = -down
		q.point_l = dir
	else:
		q.elbow_r = pole
		q.grip_r = -down
		q.point_r = dir


func _forearm(r: Rig, from: Vector3, at: Vector3, down: Vector3, way: Vector3, pole: Vector3, side: int, how: Vector2) -> Vector3:
	var wrist := Rig.wrist_for(at, _lay(way, down, Vector2(how.y, 0)), -down, side)
	var p := pole.rotated((at - from).normalized(), how.x)
	var j := Rig.bend(from, wrist, r.upper, r.fore, p)
	_deep = r.in_ribs(from, wrist, p)
	return (j[1] - j[0]).normalized()


var _deep := 0.0


## What it costs an arm to hold like this: a bent wrist most of all, then an arm in the ribs, then an unusual grip or elbow.
func _cost(r: Rig, from: Vector3, at: Vector3, down: Vector3, way: Vector3, pole: Vector3, side: int, how: Vector2, strict: float) -> float:
	var arm := _forearm(r, from, at, down, way, pole, side, how)
	var kink := maxf(0.0, arm.angle_to(_lay(way, down, Vector2(how.y, _tilt(arm, down)))) - 0.45)
	var deep := maxf(0.0, _deep)
	return 3.0 * kink * kink + 120.0 * deep * deep + 4.0 * deep + strict * 0.10 * how.y * how.y + (0.14 if strict > 0.5 else 0.9) * how.x * how.x


static func _put(q: Pose, side: int, wrist: Vector3) -> void:
	if side == 0:
		q.hand_l = wrist
	else:
		q.hand_r = wrist


static func _tilt(arm: Vector3, down: Vector3) -> float:
	return 0.42 * tanh(asin(clampf(arm.dot(down), -1.0, 1.0)) / 0.7)


static func _lay(way: Vector3, down: Vector3, fit: Vector2) -> Vector3:
	return (way.rotated(down, fit.x) * cos(fit.y) + down * sin(fit.y)).normalized()


## A batter between the wickets: a runner with the bat in one hand. `side` 0 is you, 1 the partner.
func pose_runner(r: Rig, stick: MeshInstance3D, p: Pose) -> void:
	r.careful = true
	p = r.soften(p).copy()
	var down := p.bat_down.normalized()
	var way := Vector3(0.1, -0.4, 0.6)
	way = (way - down * way.dot(down)).normalized()
	_take(r, p, 1, p.bat_at, down, way, 0.3)
	r.apply_now(p)
	var y := -down
	var z := (p.bat_face - y * p.bat_face.dot(y)).normalized()
	stick.transform = Transform3D(Basis(y.cross(z), y, z), p.bat_at + y * 0.055)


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
	r.turn(dir)
