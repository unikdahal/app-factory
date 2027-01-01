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
var umpire: Rig                        # from part 4 on: the tailor stands behind the far sticks
var keeper: Rig                        # crouches behind the stumps. He is only there while the eye looks that way
var ball: MeshInstance3D
var ball_shadow: MeshInstance3D
var mark: MeshInstance3D
var streak: MeshInstance3D
var stumps: Array[MeshInstance3D] = []
var bails: Array[MeshInstance3D] = []      # two small twigs across the top
var life: StreetLife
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
	Hours.dome = sm
	sm.set_shader_parameter("dome", load("res://look/baked/sky_%s.webp" % Hours.SKIES.get(Hours.now, "day")))
	sky.sky_material = sm
	sky.radiance_size = Sky.RADIANCE_SIZE_32
	sky.process_mode = Sky.PROCESS_MODE_QUALITY
	env.sky = sky
	env.ambient_light_source = Environment.AMBIENT_SOURCE_DISABLED
	env.reflected_light_source = Environment.REFLECTION_SOURCE_DISABLED
	var we := WorldEnvironment.new()
	we.environment = env
	add_child(we)

	var before := get_child_count()
	var plane := PlaneMesh.new()
	plane.size = Vector2(190, 190)
	_still(plane, Looks.shader("ground"))
	var walls := Looks.shader("street")
	for i in 8:
		_still(load("res://look/baked/street_%d.res" % i), walls)
	life = StreetLife.new()
	add_child(life)
	life.build(walls)
	var sway := _still(load("res://look/baked/street_sway_0.res"), walls)
	sway.extra_cull_margin = 1.0
	for i in range(before, get_child_count()):
		_street.append(get_child(i))

	batter = _person("you", true)
	_you = batter
	_you_street = batter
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
	# People of the street who only look on. Each of them exists once.
	for c: Array in [["student", Vector3(17.2, 0, -30.4)], ["mina", Vector3(18.2, 0, -29.8)], ["lady", Vector3(10.8, 0, -32.6)], ["driver", Vector3(26.0, 0, -21.4)],
			["aunt", Vector3(28.35, 0, -20.2)], ["gopi", Vector3(-25.2, 0, -22.4)], ["grandpa", Vector3(-31.0, 0, 13.0)], ["tailor", Vector3(33.4, 0, 5.0)],
			["mother", Vector3(-10.9, 6.3, -37.7)], ["sister", Vector3(-9.9, 6.3, -37.9)]]:
		var w := _person(c[0])
		w.position = c[1]
		watchers.append(w)

	for i in 3:
		var s := _still(Things.stump(), Things.material())
		stumps.append(s)
		_sticks.append(s)
	for i in 3:                                              # and three at the other end, in a tin
		var s := _still(Things.stump(), Things.material())
		s.position = Vector3((i - 1) * 0.105, 0.0, -15.0)
		_sticks.append(s)
	for i in 2:
		bails.append(_still(Things.stick(0.10, 0.007, Color("#8A6238"), Color("#6E4A28")), Things.material()))
		_sticks.append(bails[i])
	reset_stumps()

	_felt = Looks.shader("felt")
	ball = _still(Things.tennis_ball(BallRule.BALL_R), _felt)
	var disc := CylinderMesh.new()
	disc.top_radius = BallRule.BALL_R
	disc.bottom_radius = BallRule.BALL_R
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


# ---- the grounds. The street is one of them; the others are made when somebody goes there, and only one stands at a time.

var _street: Array[Node] = []
var _sticks: Array[MeshInstance3D] = []
var place := "street"
var green: GroundSet
var room: RoomSet
var kit := false                          # whites, helmet, pads and gloves


func go(to: String) -> void:
	if to == place:
		return
	place = to
	var street := to == "street"
	var inside: bool = to.begins_with("room:")
	for n in _street:
		(n as Node3D).visible = street
	life.process_mode = Node.PROCESS_MODE_INHERIT if street else Node.PROCESS_MODE_DISABLED
	for w in watchers:
		w.visible = street
	show_roof_line(false)
	fill_roofs(false)
	if green != null:
		green.queue_free()
		remove_child(green)
		green = null
	if room != null:
		room.queue_free()
		remove_child(room)
		room = null
	Hours.floor_tint = Vector3.ONE
	# Decode the two wide strips while the pitch maps load. Join every
	# request before building so the normal load() calls hit the cache.
	var pending: Array[String] = []
	var strips: Array[Resource] = []
	if not street and not inside and DisplayServer.get_name() != "headless":
		for strip: String in ["ring_" + to, "far_" + ("school" if to == "yard" else to)]:
			var path := "res://look/baked/%s.webp" % strip
			if ResourceLoader.exists(path) and ResourceLoader.load_threaded_request(path) == OK:
				pending.append(path)
	Looks.stand_on(to if not inside else "room")
	for path in pending:
		strips.append(ResourceLoader.load_threaded_get(path))
	for s: MeshInstance3D in _sticks:
		s.visible = not inside
	if inside:
		room = RoomSet.new()
		add_child(room)
		room.build(to.trim_prefix("room:"))
	elif not street:
		green = GroundSet.new()
		add_child(green)
		green.build(to)
		Hours.floor_tint = green.data.back
	Hours.set_to(Hours.now)
	_felt.set_shader_parameter("leather", 0.0 if street or match_.get("kit", "") == "" else 1.0)


## Everything is drawn once, unseen, so that the first six does not stutter.
## A string with red rags across the street. What goes over it is out: that is Uncle Das's rule.
var _line: MeshInstance3D


func show_roof_line(on: bool) -> void:
	if on and _line == null:
		var v := PackedVector3Array()
		var n := PackedVector3Array()
		var c := PackedColorArray()
		var at := func(a: float) -> Vector3: return Vector3(sin(a) * 31.0, 6.9 - 0.35 * absf(sin(a * 6.0)), -cos(a) * 31.0)
		var a := -1.25
		while a < 1.25:
			var p: Vector3 = at.call(a)
			var q: Vector3 = at.call(a + 0.035)
			var up := Vector3(0, 0.035, 0)
			for t: Array in [[p, q, q + up, Color("#F4E9D8")], [p, q + up, p + up, Color("#F4E9D8")], [p, p.lerp(q, 0.45), p.lerp(q, 0.22) - Vector3(0, 0.55, 0), Color("#D8332B")]]:
				for k in 3:
					v.append(t[k])
					n.append(-Vector3(p.x, 0, p.z).normalized())
					c.append(t[3])
			a += 0.035
		var arr := []
		arr.resize(Mesh.ARRAY_MAX)
		arr[Mesh.ARRAY_VERTEX] = v
		arr[Mesh.ARRAY_NORMAL] = n
		arr[Mesh.ARRAY_COLOR] = c
		var m := ArrayMesh.new()
		m.add_surface_from_arrays(Mesh.PRIMITIVE_TRIANGLES, arr)
		var mat := StandardMaterial3D.new()
		mat.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
		mat.vertex_color_use_as_albedo = true
		mat.cull_mode = BaseMaterial3D.CULL_DISABLED
		_line = _still(m, mat)
	if _line != null:
		_line.visible = on


var preparation_ms := 0


## The street already draws behind the title. Spread the other first uses over
## the next frames and keep input live, even on a slow graphics driver.
func prepare_title(cover: Control = null) -> int:
	var begin := Time.get_ticks_msec()
	await RenderingServer.frame_post_draw
	var shown := Time.get_ticks_msec()
	print("CC: title visible at %d ms, first draw %d ms" % [shown, shown - begin])
	if cover == null or not cover.visible:
		return shown
	var preview := preload("res://look/title_materials.gd").new()
	add_child(preview)
	cover.visibility_changed.connect(preview.hide, CONNECT_ONE_SHOT)
	await preview.prepare()
	preview.queue_free()
	preparation_ms = Time.get_ticks_msec() - shown
	print("CC: title material preparation %d ms" % preparation_ms)
	return shown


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
## `no`: another boy with the same build. From far away nobody asks.
func _from_pool(who: String, near: bool, outfit := "", no := 0) -> Rig:
	var key := who + ("+" if near else "") + ("/" + outfit if outfit != "" else "") + ("#%d" % no if no > 0 else "")
	if not _pool.has(key):
		_pool[key] = _person(who, near, outfit)
		if no > 0:
			_pool[key].material.set_shader_parameter("tone", Vector3.ONE * [1.0, 0.80, 1.14][no % 3])
	return _pool[key]


const UMPIRE_AT := Vector3(-0.86, 0, -18.9)


## Is he already somewhere on the ground today?
func _elsewhere(who: String) -> bool:
	return (fielders + guests + [bowler, partner, umpire]).any(func(g: Rig) -> bool: return g != null and g.who == who)


const KEEPER_AT := Vector3(0.12, 0, 5.9)

## Who plays for whom at the school. Whoever bowls, bats or runs is left out, and the next one comes in.
const SIDES := {
	"school": ["p1", "neel", "p5", "p2", "p3", "omi", "p4", "p1", "p5", "p2", "p3", "p4"],
	"river": ["p5", "p1", "p4", "p2", "p3", "p5", "p1", "p4", "p2", "p3", "p5"],
	"hill": ["p4", "p5", "p1", "p3", "p2", "p4", "p5", "p1", "p3", "p2", "p4"],
	"station": ["p2", "p1", "p5", "p3", "p4", "p2", "p1", "p5", "p3", "p4", "p2"],
	"yard": ["driver", "p5", "tailor", "p2", "gopi", "p4", "p1"],
	"garden": ["omi", "p3", "p1"],
}
const LOOK_ON := ["student", "lady", "mina", "gopi", "aunt"]
## Where one's own people stand on a green ground: at the rope, to the left of the white screen.
const ROPE_AT := {"father": Vector3(-9.6, 0, -40.6), "mother": Vector3(-10.9, 0, -40.0), "sister": Vector3(-8.5, 0, -40.2), "uncle": Vector3(-12.4, 0, -39.6), "coach": Vector3(8.6, 0, -40.8), "kanta": Vector3(10.0, 0, -40.4),
	"gray": Vector3(12.6, 0, -39.8), "bablu": Vector3(-13.6, 0, -38.8), "rafi": Vector3(-14.8, 0, -38.2), "girl": Vector3(-15.8, 0, -37.7), "small": Vector3(-7.4, 0, -40.4)}
var match_ := {}                          # the match that is cast
var machine: Node3D                       # it bowls in Neel's garden. The boy behind it is never seen
var _you_street: Rig


## Seat fifteen: Bablu or Rafi, whoever got on the bus.
static func real(who: String) -> String:
	return who if who != "seat15" else "bablu" if Career.holds("took_bablu") else "rafi"


## Everybody for one match of chapter 2, on its own ground.
func _cast_green(m: Dictionary) -> void:
	var white: bool = m.world in ["school", "hill", "river", "garden"] and m.get("kit", "") != ""
	var w := "w" if white else ""
	var full: bool = m.get("kit", "") == "wk"
	var side: String = m.get("team", "")
	var runs := real(m.runs)
	var vs: String = m.vs
	_you.visible = false
	_you = _from_pool("you", true, "w") if white else _you_street
	who_bats("you")
	_you.visible = true
	_you.gear(full, full, full)
	bowler = _bowls(vs)
	partner = _from_pool(runs, true, w)
	partner.gear(full, full, full)
	if partner_bat.get_parent() != null:
		partner_bat.get_parent().remove_child(partner_bat)
	partner.add_child(partner_bat)
	var second: String = m.get("then", {}).get("who", "")
	var near := {}
	near[vs] = 1
	near[runs] = 1
	near["you"] = 1
	fielders.clear()
	var need := Career.field_of(m).size()
	var list: Array = SIDES.get(side if side != "" else m.world, SIDES.school)
	var used := {}
	if second != "":
		# He stands in the field until it is his turn.
		fielders.append(_far(second, 0, side, w))
		used[second] = 1
	for who: String in list + list:
		if fielders.size() >= need:
			break
		if near.has(who):
			continue
		fielders.append(_far(who, int(used.get(who, 0)), side, w))
		used[who] = int(used.get(who, 0)) + 1
	umpire = null
	if m.world in ["school", "hill", "river"] and Cast.here("driver"):
		umpire = _from_pool("driver", false)       # the driver of the bus. He has a white coat for it, and it is too long
		umpire.position = UMPIRE_AT
	guests.clear()
	var here: Array = []
	match str(m.get("guest", "")):
		"all": here = ["father", "mother", "sister", "uncle", "coach", "kanta", "gray", "bablu", "rafi", "small", "girl"]
		"": here = ["coach"] if m.world in ["school", "hill", "river"] else []
		_: here = [m.guest, "coach"]
	for who: String in here:
		if who != runs and Cast.here(who):
			var g := _from_pool(who, false)
			g.position = ROPE_AT.get(who, Vector3(-9, 0, -40)) * (float(green.data.rope) / 42.0)
			guests.append(g)
	var kq := "p3" if vs != "p3" else "p1"
	keeper = _from_pool(kq, true, "", 1)
	keeper.gear(false, true, true, side)
	keeper.position = KEEPER_AT
	keeper.rotation.y = PI
	if second != "":
		_bowls(second).visible = false
	green.fill(LOOK_ON, int(green.data.crowd) * (2 if m.get("guest", "") == "all" else 1))
	green.wet(1.0 if m.get("rule", "") == "dew" else 0.0)
	if m.world == "garden":
		Hours.lamp(Vector3(5.2, 6.4, -4.5), Vector3(74, 52, 27))         # the big lamp on the terrace


func _far(who: String, no: int, side: String, w: String) -> Rig:
	var r := _from_pool(who, false, w, no)
	r.gear(false, false, false, side)
	return r


func _bowls(who: String) -> Rig:
	var side: String = match_.get("team", "")
	var r := _from_pool(who if who != "machine" else "boy", true, "w" if match_.get("kit", "") != "" and match_.get("world", "street") != "street" else "")
	r.gear(false, false, false, side if who in ["tej", "p2", "p4", "p5", "p1"] and side != "school" and side != "" else "")
	return r


const GUEST_AT := {"coach": Vector3(-10.4, 0, -32.4), "father": Vector3(7.4, 0, -33.0), "mother": Vector3(8.3, 0, -33.3), "sister": Vector3(6.6, 0, -32.6), "uncle": Vector3(-8.7, 0, -33.6)}


## Who bowls, who runs with you, and who has come to watch.
func cast_match(vs: String, runs: String, guest: String, second := "", count := 5, m := {}) -> void:
	match_ = m
	if _ends:
		changes_ends(false)
	go(m.get("world", "street"))
	for r: Rig in _pool.values():
		r.visible = false
	if machine != null:
		machine.visible = false
	if place != "street":
		_cast_green(m)
		for r: Rig in fielders + guests + [bowler, partner] + ([umpire] if umpire != null else []):
			r.visible = true
			r.plants = true
		if vs == "machine":
			bowler.visible = false
			_show_machine(true)
		for q: Rig in watchers:
			q.visible = false
		return
	if _you != _you_street:
		_you.visible = false
		_you = _you_street
		who_bats("you")
	_you.visible = true
	_you.gear(false, false, false)
	runs = real(runs)
	bowler = _from_pool(vs, true)
	partner = _from_pool(runs, true)
	if partner_bat.get_parent() != null:
		partner_bat.get_parent().remove_child(partner_bat)
	partner.add_child(partner_bat)
	fielders.clear()
	for who: String in ["rafi", "girl", "small", "sunny", "boy", "gopi", "mina", "neel"]:
		if who != vs and who != runs and fielders.size() < count and (count > 5 or Cast.PLAYS.has(who)):
			fielders.append(_from_pool(who, false))
	umpire = null
	if count > 5 and Cast.here("tailor"):
		umpire = _from_pool("tailor", false)
		umpire.position = UMPIRE_AT
	guests.clear()
	var here: Array = GUEST_AT.keys() if guest == "all" else [guest]
	for who: String in here:
		if GUEST_AT.has(who):
			var g := _from_pool(who, false)
			g.position = GUEST_AT[who]
			guests.append(g)
	# Uncle Das is always at home, and he sees everything.
	if guest != "uncle" and guest != "all" and vs != "uncle" and Cast.here("uncle"):
		var das := _from_pool("uncle", false)
		das.position = GUEST_AT.uncle
		guests.append(das)
	fill_roofs(guest == "all")
	# Everybody who may bowl is made now, never during a match.
	if second != "":
		_from_pool(second, true).visible = false
		_from_pool(vs, false).visible = false
	# The one who stands far behind the eye whenever it looks back at the stumps.
	for r: Rig in _pool.values():
		r.gear(false, false, false)
	var last := (fielders[0].who if fielders[0].who != second else fielders[1].who) + "#"
	if not _pool.has(last):
		_pool[last] = _person(last.trim_suffix("#"), true)
	keeper = _pool[last]
	keeper.position = KEEPER_AT
	keeper.rotation.y = PI
	for r: Rig in fielders + guests + [bowler, partner] + ([umpire] if umpire != null else []):
		r.visible = true
		r.plants = true
	# Nobody stands twice on the street.
	for w in watchers:
		w.visible = not _elsewhere(w.who)


## The last match: people on all the roofs, thirty of them. They are pictures of three bodies in two poses, so they cost next to nothing.
var _roofs: Array[MultiMeshInstance3D] = []
const ROOFS := [[-8.6, -37.5, 0.18, 6.3], [9.2, -38.5, -0.22, 9.45], [-7.6, -52.0, 0.55, 9.45], [7.0, -54.0, -0.55, 6.3]]


var _roofs_full := false


func fill_roofs(on: bool) -> void:
	_roofs_full = on
	if on and _roofs.is_empty():
		_build_roofs()
	for m in _roofs:
		m.visible = on and int(m.get_meta("pose")) == 0


## `up`: they jump, all of them.
func roofs_cheer(up: bool) -> void:
	for m in _roofs:
		m.visible = _roofs_full and (int(m.get_meta("pose")) == 1) == up


func _build_roofs() -> void:
	if DisplayServer.get_name() == "headless":
		return                                    # a machine without a picture can't press people into a mould
	var places: Array[Transform3D] = []
	var d := Dice.new(12)
	for h: Array in ROOFS + _ring_roofs():
		var turn := Basis(Vector3.UP, float(h[2]))
		for i in 3:
			var at := Vector3(float(h[0]), float(h[3]), float(h[1])) + turn * Vector3(-2.4 + 2.2 * i + d.between(-0.5, 0.5), 0.0, 3.0 + d.between(-0.4, 0.2))
			places.append(Transform3D(Basis(Vector3.UP, atan2(-at.x, -7.0 - at.z) + d.between(-0.3, 0.3)).scaled(Vector3.ONE * d.between(0.92, 1.04)), at))
	var who := ["student", "lady", "gopi"]
	for n in who.size():
		if not Cast.here(who[n]):
			continue
		var r := Cast.make(who[n], false, false)
		add_child(r)
		for pose in 2:
			r.apply_now(Moves.cheer(0.0) if pose == 0 else Moves.cheer(0.22))
			for part: String in ["skin", "cloth", "hair"]:
				var p: MeshInstance3D = r.parts[part]
				var mm := MultiMesh.new()
				mm.transform_format = MultiMesh.TRANSFORM_3D
				mm.mesh = p.bake_mesh_from_current_skeleton_pose()
				var mine_ := []
				for i in range(n, places.size(), who.size()):
					mine_.append(places[i])
				mm.instance_count = mine_.size()
				for i in mine_.size():
					mm.set_instance_transform(i, (mine_[i] as Transform3D) * Transform3D(Basis().scaled(r.scale), Vector3()))
				var node := MultiMeshInstance3D.new()
				node.multimesh = mm
				node.material_override = p.material_override
				node.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
				node.set_meta("pose", pose)
				add_child(node)
				_roofs.append(node)
		r.queue_free()


## The houses of the ring, as look/make/street.py puts them there. Only those one sees from the bat.
static func _ring_roofs() -> Array:
	var out := []
	var k := 0
	for deg: int in range(36, 172, 19) + range(190, 330, 19):
		if deg < 100 or deg > 250:
			var a := deg_to_rad(deg)
			var far := 36.5 + 1.8 * sin(float(deg))
			var x := far * sin(a)
			var z := -far * cos(a)
			out.append([x, z, atan2(-x, -z), 3.15 * (1 + (k * 7 + 1) % 3)])
		k += 1
	return out


## You bowl: your friends stand in the field, and two of the others have the bats.
func cast_mine(bats: Array[String]) -> void:
	cast_match("bablu", bats[1], "", "", 7)
	bowler.visible = false
	who_bats(bats[0])
	bowler = _you
	_you.visible = true
	_you.plants = true
	if umpire != null:
		umpire.visible = false                 # he would stand in the picture
		umpire = null
	fielders.clear()
	for who: String in ["bablu", "sunny", "girl", "boy", "rafi", "gopi", "mina", "small", "neel"]:
		if not bats.has(who) and fielders.size() < 7:
			var r := _from_pool(who, false)
			r.visible = true
			r.plants = true
			fielders.append(r)
	for r: Rig in _pool.values():
		if r != batter and r != partner and r != bowler and r != keeper and not fielders.has(r):
			r.visible = false
	for w in watchers:
		w.visible = not _elsewhere(w.who)


var ball_second := false
var _felt: ShaderMaterial


## The place where a short ball lands is marked in another colour, when that is what this match is about.
func mark_short(yes: bool) -> void:
	_mark_mat.set_shader_parameter("tint", Vector3(1.0, 0.34, 0.10) if yes else Vector3(1.0, 0.985, 0.93))
var _you: Rig


## 0 is the street's old tennis ball, 1 the same with white tape around it: the second bowler brings his own.
func ball_is(which: int) -> void:
	ball_second = which == 1
	if place != "street":
		_felt.set_shader_parameter("tape", 0.0)
		return
	_felt.set_shader_parameter("tape", 1.0 if which == 1 else 0.0)


# ---- tins in the sand, for the small game

var _tin_nodes: Array[MeshInstance3D] = []
var _tin_down: Array[float] = []


func show_tins(where: Array[float], far: float) -> void:
	for i in maxi(where.size(), _tin_nodes.size()):
		if i >= _tin_nodes.size():
			_tin_nodes.append(_still(Things.tin(), Things.material()))
			_tin_down.append(-1.0)
		_tin_nodes[i].visible = i < where.size()
		_tin_down[i] = -1.0
		if i < where.size():
			var a := deg_to_rad(where[i])
			_tin_nodes[i].transform = Transform3D(Basis().scaled(Vector3.ONE * 2.9), Vector3(sin(a) * hand, 0, -cos(a)) * far)


func tin_stands(i: int) -> bool:
	return _tin_down[i] < 0.0


func tin_at(i: int) -> Vector2:
	return Vector2(_tin_nodes[i].position.x, _tin_nodes[i].position.z)


func knock_tin(i: int, from: Vector3) -> void:
	_tin_down[i] = 0.0
	puff(_tin_nodes[i].position + Vector3(0, 0.1, 0), 0.8)
	var way := (Vector3(from.x, 0, from.z)).normalized()
	var t := create_tween().set_parallel()
	var at := _tin_nodes[i].position
	var axis := Vector3.UP.cross(way).normalized()
	t.tween_method(func(k: float) -> void:
		_tin_nodes[i].transform = Transform3D(Basis(axis, minf(k * 9.0, PI * 0.5 + k * 5.0)).scaled(Vector3.ONE * 2.9), at + way * k * 2.4 + Vector3(0, 0.16 * minf(k * 6.0, 1.0) + maxf(0.0, 1.2 * k - 3.4 * k * k), 0)), 0.0, 1.0, 0.7).set_ease(Tween.EASE_OUT).set_trans(Tween.TRANS_QUAD)


## The one on the ground who has this name: who plays, who is a guest, who watches. Null: not here.
func somebody(who: String) -> Rig:
	for r: Rig in [bowler, partner, umpire] + guests + fielders + watchers:
		if r != null and r.who == who and r.visible:
			return r
	return null


## Somebody else has the bat for a while: "you" is always the way back.
func who_bats(who: String) -> void:
	var to := _you if who == "you" else _from_pool(who, true)
	if to == null or to == batter:
		return
	if batter != bowler:
		batter.visible = false
	batter.remove_child(bat)
	batter = to
	batter.visible = true
	batter.plants = false
	batter.soft = Rig.SOFT
	batter.add_child(bat)
	set_hand(hand)
	Rig.cut()


## The two at the sticks change places: your partner has the ball now, and you stand at the other end.
var _ends := false


func changes_ends(on := true) -> void:
	if on == _ends:
		return
	_ends = on
	var a := batter
	batter = partner
	partner = a
	partner.remove_child(bat)
	batter.remove_child(partner_bat)
	batter.add_child(bat)
	partner.add_child(partner_bat)
	batter.plants = false
	batter.soft = Rig.SOFT
	partner.plants = true
	set_hand(hand)
	Rig.cut()


## Another one bowls now. Whoever bowled goes to the place in the field where the new one stood.
func change_bowler(who: String) -> void:
	if bowler.who == who or who == "machine":
		return
	var old := bowler
	bowler = _from_pool(who, true) if place == "street" else _bowls(who)
	bowler.visible = true
	bowler.plants = true
	old.visible = false
	for i in fielders.size():
		if fielders[i].who == who:
			var there := fielders[i]
			there.visible = false
			var r := _from_pool(old.who, false) if place == "street" else _far(old.who, 0, match_.get("team", ""), "w" if match_.get("kit", "") != "" else "")
			r.transform = there.transform
			r.visible = true
			r.plants = true
			fielders[i] = r
			break                       # nine in the field and five faces: only one of them is the one who bowled before
	if place == "street":
		for w in watchers:
			w.visible = not _elsewhere(w.who)


## Neel's machine: a barrel on three legs with two rubber wheels that spit the ball out, and a lamp that turns green.
func _show_machine(on: bool) -> void:
	if on and machine == null:
		machine = Node3D.new()
		add_child(machine)
		machine.add_child(Props.big("machine"))
	if machine != null:
		machine.visible = on
		machine.position = Vector3(0.24 * hand, 0, -14.75)


func _person(who: String, near := false, outfit := "") -> Rig:
	var r := Cast.make(who, true, near, outfit)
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
				# The hands go out. At the ball the bat has its place, there he makes himself taller and stays away from it.
				q.bat_at -= by * 0.9 * q.loose if side == 0 and q.open > 0.58 else by * 0.8
				if side == 0 and q.open > 0.58 and q.loose < 1.0:
					var away := by.limit_length(0.16) * 0.9 * (1.0 - q.loose)
					need += away
					_reach_out(q, away)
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
	var free := dt >= 0.3 or dt < 0.0 or Engine.get_process_frames() <= Rig.hard_until
	if still.length() > need.length() + 0.001:
		_reach_out(q, still * (1.0 - need.length() / still.length()))
		_lean = still
	elif not free and (need - _lean).length() > 0.02 + 4.2 * dt:
		# Quick, but not in one picture. What the body can't do yet, the arms and the bat do.
		var now_ := _lean + (need - _lean).limit_length(0.02 + 4.2 * dt)
		_reach_out(q, now_ - need)
		_lean = now_
	else:
		_lean = need
	# A trunk is heavy. However late the swing is, it doesn't jump: the arms and the bat are the quick ones.
	q.hips = Vector3(batter.steady("hx", q.hips.x, 7.5), batter.steady("hy", q.hips.y, 7.5), batter.steady("hz", q.hips.z, 7.5))
	q.chest_turn = Vector3(batter.steady("cx_", q.chest_turn.x, 17.0), batter.steady("cy_", q.chest_turn.y, 20.0), batter.steady("cz_", q.chest_turn.z, 17.0))
	batter.plant(q, hand)
	batter.stand(q)
	# What is still too far comes to him.
	for again in 3:
		var a := _strain(batter, q, down, 0)
		var b := _strain(batter, q, down, 1)
		q.bat_at -= a if a.length() > b.length() else b
	for again in 2:
		_hold(batter, q, down)
		var a := _short(batter, q, 0)
		var b := _short(batter, q, 1)
		if again == 1 or (a == Vector3() and b == Vector3()):
			break
		q.bat_at -= a if a.length() > b.length() else b
	_present(q)


## A finished pose: hands, elbows and bat are already worked out. Only the feet stand on this ground, and what a hand lacks to the
## handle comes from the body.
func pose_solved(q: Pose, carry := 1.0, target := Vector3.ZERO) -> void:
	batter.careful = true
	batter.watch_ball()
	batter.plant(q, hand)
	batter.stand(q)
	# He leans after his hands, but only so far that nobody is torn off his feet. The rest the bat gives up.
	var was := q.hips
	# With a knee down the base is wider. The last centimetre of
	# reach on a low sweep comes from the lean, not a detached grip.
	var lean := 0.085 + 0.010 * (1.0 - smoothstep(0.58, 0.78, was.y))
	for again in 3:
		for side in 2:
			var e := _short(batter, q, side)
			if e != Vector3():
				q.hips = was + (q.hips + e * Vector3(1.0, 0.6, 1.0) - was).limit_length(lean)
	# A late stroke can find the feet and hips still turning. Let the
	# wrists change the angle of the bat around the impact point instead
	# of pulling the entire blade away from the ball.
	if carry < 1.0:
		for side in 2:
			if _short(batter, q, side) != Vector3.ZERO:
				_turn_grip(q, side, target, 1.0 - carry)
		# A final small lean accommodates the second hand after rotation.
		var extra := _short(batter, q, 0) + _short(batter, q, 1)
		q.hips += extra.limit_length(0.035) * (1.0 - carry)
	for side in 2:
		var e := _short(batter, q, side)
		if e != Vector3():
			q.bat_at -= e
			q.hand_l -= e
			q.hand_r -= e
	_present(q, carry, target)


func _turn_grip(q: Pose, side: int, target: Vector3, weight: float) -> void:
	var shoulder := batter.shoulder(q, 1.0 if side == 0 else -1.0) - target
	var wrist := (q.hand_l if side == 0 else q.hand_r) - target
	var axis := wrist.cross(shoulder)
	if axis.length_squared() < 0.000001:
		return
	var reach := (batter.upper + batter.fore) * 0.98
	var cosine := (wrist.length_squared() + shoulder.length_squared() - reach * reach) / (2.0 * wrist.length() * shoulder.length())
	var angle := wrist.angle_to(shoulder) - acos(clampf(cosine, -1.0, 1.0))
	_pivot(q, target, Basis(axis.normalized(), clampf(angle, 0.0, 0.80) * weight))


func _pivot(q: Pose, target: Vector3, turn: Basis) -> void:
	for key: String in ["hand_l", "hand_r", "bat_at"]:
		q.set(key, target + turn * ((q.get(key) as Vector3) - target))
	for key: String in ["bat_down", "bat_face", "point_l", "point_r", "grip_l", "grip_r"]:
		q.set(key, turn * (q.get(key) as Vector3))


var batter_solved: Pose                   # what one sees, as for a right-hander


func _present(q: Pose, carry := 1.0, target := Vector3.ZERO) -> void:
	batter_solved = q
	if hand < 0.0:
		q = q.mirrored()
	else:
		q = q.copy()
	batter.ease_arms(q)
	batter_shown = q
	batter.on_bat = true
	batter.apply_now(q)
	if _keep_apart(batter, q, carry, target * Vector3(hand, 1, 1)):
		if carry < 1.0:
			# Resolve the elbows against the final grip, after clearance.
			batter.ease_arms(q)
		batter.apply_now(q)
	batter.on_bat = false
	var y := -q.bat_down.normalized()
	var z := q.bat_face - y * q.bat_face.dot(y)
	if z.length_squared() < 0.0001:
		z = Vector3(0.3, 0.1, 1) - y * y.dot(Vector3(0.3, 0.1, 1))
	z = z.normalized()
	bat.transform = Transform3D(Basis(y.cross(z), y, z), q.bat_at + y * 0.055)


var _from_shoulder := Vector3()


## By how much an arm may be stretched. The workshop sets it to nothing.
var slack := 0.045


## How far the place of a hand on the handle lies outside of what its arm can do: away from the shoulder if it is too far, toward it if
## it is too near.
func _strain(r: Rig, q: Pose, down: Vector3, side: int) -> Vector3:
	var at := q.bat_at + down * BETWEEN_HANDS * side
	_put(q, side, at)
	_from_shoulder = at - r.shoulder(q, 1.0 if side == 0 else -1.0)
	var far := _from_shoulder.length()
	var arm := r.upper + r.fore
	if far > arm + slack:
		return _from_shoulder * (1.0 - (arm + slack) / far)
	var least := arm * (0.58 if side == 1 else maxf(0.58, q.open))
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


## How everybody learns to hold a bat: lay it on its face and pick it up like an axe. Both thumbs lie nearer to the blade than the small
## fingers do, the hands touch each other, and the two Vs between thumb and first finger lie in one line down the back of the bat.
## So the back of the top hand looks to the off side, the back of the bottom hand to the keeper. The hands never change that. What
## changes is the wrist, the forearm and the elbow, and, away from the ball, how far the bat has rolled over.
## Here stands for each hand where the fingers point, as an angle from the face of the bat to its off side.
const HOLD := [0.56, -0.56]


func _hold(r: Rig, q: Pose, down: Vector3) -> void:
	var face := (q.bat_face - down * q.bat_face.dot(down)).normalized()
	var known := r.has_held("roll")
	var v := PackedFloat32Array([r.held("roll"), r.held("lx"), r.held("la"), r.held("rx"), r.held("ra")])
	var was := v.duplicate()
	var from: Array[Vector3] = []
	var at: Array[Vector3] = []
	for side in 2:
		at.append(q.bat_at + down * BETWEEN_HANDS * side)
		_put(q, side, at[side] - down * 0.05)
		from.append(r.shoulder(q, 1.0 if side == 0 else -1.0))
	var poles: Array[Vector3] = [q.elbow_l, q.elbow_r]
	var stiff := lerpf(5.0, 0.12, q.loose)
	var cost := PackedFloat32Array([1e9, 1e9])
	var arms := func(roll: float, side: int, x: float, a: float) -> float:
		var stay := 0.05 * ((x - was[1 + side * 2]) * (x - was[1 + side * 2]) + (a - was[2 + side * 2]) * (a - was[2 + side * 2])) if known else 0.0
		return stay + _arm_cost(r, side, from[side], at[side], down, face, roll + HOLD[side] + x, poles[side].rotated((at[side] - from[side]).normalized(), a)) + 1.4 * x * x + 0.16 * a * a
	if not known:
		# After a cut: everything is tried once.
		var least := 1e9
		for i in (5 if q.loose > 0.2 else 1):
			var roll := (i - 2) * 0.55 if q.loose > 0.2 else 0.0
			var u := v.duplicate()
			u[0] = roll
			var c := stiff * roll * roll
			for side in 2:
				var best := 1e9
				for n in 9:
					var a := (n - 4) * 0.4
					var k: float = arms.call(roll, side, 0.0, a)
					if k < best:
						best = k
						u[2 + side * 2] = a
				c += best
			if c < least:
				least = c
				v = u
	for side in 2:
		cost[side] = arms.call(v[0], side, v[1 + side * 2], v[2 + side * 2])
	var step := 0.20
	for again in 3:
		for side in 2:
			for n in 2:
				for d: float in [step, -step]:
					var w := v[1 + side * 2 + n] + d
					if n == 0 and absf(w) > 0.5:
						continue
					var k: float = arms.call(v[0], side, w if n == 0 else v[1 + side * 2], w if n == 1 else v[2 + side * 2])
					if k < cost[side]:
						cost[side] = k
						v[1 + side * 2 + n] = w
						break
		for d: float in [step, -step]:
			var w := v[0] + d
			var a: float = arms.call(w, 0, v[1], v[2])
			var b: float = arms.call(w, 1, v[3], v[4])
			var more := stiff * (w * w - v[0] * v[0]) + (0.05 * ((w - was[0]) * (w - was[0]) - (v[0] - was[0]) * (v[0] - was[0])) if known else 0.0)
			if a + b + more < cost[0] + cost[1]:
				cost[0] = a
				cost[1] = b
				v[0] = w
				break
		step *= 0.5
	if cost[0] + cost[1] > 5.0 and known:
		# Caught in a bad place: look further around, the hands go there as quickly as hands can.
		var least := (cost[0] + cost[1]) * 0.7 + stiff * v[0] * v[0]
		var near := v.duplicate()
		for i in 7:
			var roll := near[0] + (i - 3) * 0.45
			if q.loose < 0.5 and i != 3:
				continue
			var u := near.duplicate()
			u[0] = roll
			var c := stiff * roll * roll
			for side in 2:
				var best := 1e9
				for n in 9:
					var a := (n - 4) * 0.35
					var k: float = arms.call(roll, side, 0.0, a)
					if k < best:
						best = k
						u[1 + side * 2] = 0.0
						u[2 + side * 2] = a
				c += best
			if c < least:
				least = c
				v = u
	var wanted := v[0]
	v[0] = r.steady("roll", v[0], 36.0)
	if absf(wanted - v[0]) > 0.06:
		# The bat is still on its way round: the arms go with where it is now, not with where it will be.
		for side in 2:
			var best := 1e9
			var mid := v[2 + side * 2]
			for n in 13:
				var a := mid + (n - 6) * 0.18
				var k: float = arms.call(v[0], side, v[1 + side * 2], a)
				if k < best:
					best = k
					v[2 + side * 2] = a
	q.bat_face = face.rotated(down, v[0])
	for side in 2:
		var k: String = "lr"[side]
		var x := r.steady(k + "x", v[1 + side * 2], 8.0)
		var a := r.steady(k + "a", v[2 + side * 2], 45.0)
		_set_hand(r, q, side, from[side], at[side], down, face, v[0] + HOLD[side] + x, poles[side].rotated((at[side] - from[side]).normalized(), a))


func _set_hand(r: Rig, q: Pose, side: int, from: Vector3, at: Vector3, down: Vector3, face: Vector3, turn: float, pole: Vector3) -> void:
	_arm_cost(r, side, from, at, down, face, turn, pole)
	_put(q, side, _wrist)
	if side == 0:
		q.elbow_l = pole
		q.grip_l = down
		q.point_l = _dir
	else:
		q.elbow_r = pole
		q.grip_r = down
		q.point_r = _dir


var _wrist := Vector3()
var _dir := Vector3()
var _bends := Vector3()                 # the wrist to the palm, the wrist to the small finger, the turn of the forearm


## What it costs an arm to hold like this. A wrist bends to the palm and back by some 60 degrees, to the small finger by 35, to the thumb
## by 20, and a forearm turns by some 80 to each side. Nothing goes through the ribs.
func _arm_cost(r: Rig, side: int, from: Vector3, at: Vector3, down: Vector3, face: Vector3, turn: float, pole: Vector3) -> float:
	var flat := face.rotated(down, turn)
	var lean := 0.40
	var arm := Vector3()
	var j: Array[Vector3]
	for again in 2:
		_dir = flat * cos(lean) + down * sin(lean)
		_wrist = Rig.wrist_for(at, _dir, down, side)
		j = Rig.bend(from, _wrist, r.upper, r.fore, pole)
		arm = (_wrist - j[0]).normalized()
		if again == 0:
			lean = clampf(0.40 + 0.5 * (asin(clampf(arm.dot(down), -1.0, 1.0)) - 0.55), Rig.GRIP_TILTS[0], Rig.GRIP_TILTS[4])
	var thumb := (down - _dir * down.dot(_dir)).normalized()
	var palm := _dir.cross(thumb) if side == 0 else thumb.cross(_dir)
	var bend_ := asin(clampf(-arm.dot(palm), -1.0, 1.0))
	var tip := atan2(arm.dot(thumb), arm.dot(_dir))
	var up := (from + _wrist) * 0.5 - j[0]
	up = (up - arm * up.dot(arm))
	var twist := 0.0
	if up.length_squared() > 0.0001:
		twist = up.signed_angle_to(thumb - arm * thumb.dot(arm), arm)
	_bends = Vector3(bend_, tip, twist)
	var a := maxf(0.0, absf(bend_) - 0.70)
	var b := maxf(0.0, tip - 0.55) + maxf(0.0, -tip - 0.35)
	var c := maxf(0.0, absf(twist) - 1.25) * smoothstep(0.02, 0.07, up.length())
	var deep := maxf(0.0, r.in_ribs(from, _wrist, pole))
	# An upper arm hangs outside of the chest. It comes across it only a little, and it likes to be low.
	var high := r.chest_turned((j[0] - from).normalized())
	var over := maxf(0.0, (-high.x if side == 0 else high.x) + 0.10)
	var lift := maxf(0.0, high.y + 0.25)
	# An elbow doesn't stand over both the shoulder and the hand: that is what a tired actor does, not a batter.
	var stands := maxf(0.0, j[0].y - maxf(from.y, (from.y + _wrist.y) * 0.5) - 0.01) / r.upper
	deep += 0.25 * over * over + 0.05 * lift * lift + 0.9 * stands * stands
	if side == 1:
		# With low hands the back elbow stays at his side. It never points forward out of a folded arm.
		var fold := 1.0 - smoothstep(0.75, 0.97, from.distance_to(_wrist) / (r.upper + r.fore))
		var out := maxf(0.0, high.z - 0.10) * fold * smoothstep(0.0, 0.14, from.y - _wrist.y)
		deep += 0.35 * out * out
	return 5.0 * a * a + 0.14 * bend_ * bend_ + 6.0 * b * b + 0.2 * tip * tip + 2.0 * c * c + 0.03 * twist * twist + 120.0 * deep * deep + 4.0 * deep


static func _put(q: Pose, side: int, wrist: Vector3) -> void:
	if side == 0:
		q.hand_l = wrist
	else:
		q.hand_r = wrist


## One hand carries a bat: it holds the handle as it likes.
func _carry(r: Rig, q: Pose, down: Vector3) -> void:
	var face := (q.bat_face - down * q.bat_face.dot(down)).normalized()
	_put(q, 1, q.bat_at)
	var from := r.shoulder(q, -1.0)
	var known := r.has_held("cx")
	var was := r.held("cx")
	var best := was
	var least := 1e9
	for i in 17:
		var x := (i - 8) * PI / 8.0 if not known else was + (i - 8) * 0.05
		var c := _arm_cost(r, 1, from, q.bat_at, down, face, x, q.elbow_r) + (0.02 * absf(x - was) if known else 0.0)
		if c < least:
			least = c
			best = x
	_set_hand(r, q, 1, from, q.bat_at, down, face, r.steady("cx", best, 12.0), q.elbow_r)


## A runner slides the edge of the rounded toe across the chalk. Pitch
## about the grip, preserving the direction along the ground. Things.bat
## ends 0.885 below its origin, which sits 0.055 above the grip.
static func slide_bat(height: float, down: Vector3, face: Vector3, weight: float) -> Vector3:
	var flat := Vector3(down.x, 0, down.z)
	if weight <= 0.0 or flat.length_squared() < 0.0001:
		return down
	flat = flat.normalized()
	var target := down
	for i in 2:
		var edge := target.cross(face).normalized()
		# Half-width at the very tip and the small bevel on the edge.
		var radius := 0.046 * absf(edge.y) + 0.010 * absf(edge.cross(target).y)
		var dip := clampf((height - radius) / 0.830, 0.0, 0.985)
		target = flat * sqrt(1.0 - dip * dip) + Vector3.DOWN * dip
	return down.slerp(target, weight)


## A batter between the wickets: a runner with the bat in one hand. `side` 0 is you, 1 the partner.
func pose_runner(r: Rig, stick: MeshInstance3D, p: Pose, runs := false, slide := 0.0) -> void:
	r.careful = true
	p = r.soften(p).copy()
	var down := p.bat_down.normalized()
	if r.speech != null:
		r._speaks(p, false)               # he has a bat in his hands: only the head and the back say it
	r.plant(p)
	if r != batter or runs:
		_past_trunk(r, p, down)               # after a shot the whole body is looked at below, see _keep_apart
	# The bat may touch the ground, but it doesn't go in: then it lies flatter.
	var steep := (0.03 - p.bat_at.y / r.scale.y) / 0.90
	if down.y < steep and steep > -1.0:
		var flat := Vector3(down.x, 0, down.z) + r.ahead() * Vector3(1, 0, 1) * 0.12
		steep = minf(steep, 0.0)
		down = flat.normalized() * sqrt(1.0 - steep * steep) + Vector3(0, steep, 0)
	var weight := smoothstep(0.35, 0.98, slide)
	if weight > 0.0:
		down = slide_bat(p.bat_at.y, down, p.bat_face, weight)
	_carry(r, p, down)
	r.apply_now(p)
	p.bat_at = _to_hand(r, p.bat_at, down)
	if r == batter:
		p.bat_down = down
		if _keep_apart(r, p):
			down = p.bat_down.normalized()
			r.apply_now(p)
			p.bat_at = _to_hand(r, p.bat_at, down)
	# The reach solver can move the grip up after the arm extends.
	if weight > 0.0:
		down = slide_bat(p.bat_at.y, down, p.bat_face, weight)
	var y := -down
	var z := (p.bat_face - y * p.bat_face.dot(y)).normalized()
	var top := p.bat_at
	stick.transform = Transform3D(Basis(y.cross(z), y, z), top + y * 0.055)


## If the arm was too short for this moment, the bat comes to the hand and not the other way round.
func _to_hand(r: Rig, top: Vector3, down: Vector3) -> Vector3:
	var held_ := r.holds(1)
	var off := held_ - (top + down * clampf((held_ - top).dot(down), -0.10, 0.36))
	return top + off * (1.0 - 0.010 / off.length()) if off.length() > 0.010 else top


## A bat that is carried goes round him, not through him.
func _past_trunk(r: Rig, p: Pose, down: Vector3) -> void:
	var neck := (r.shoulder(p, 1.0) + r.shoulder(p, -1.0)) * 0.5
	var low := p.hips + Vector3(0, 0.06, 0)
	var top := neck + (neck - low).normalized() * 0.24
	var d := top - low
	var push := Vector3()
	var deepest := 0.0
	for i in 12:
		var at := p.bat_at + down * (0.14 + 0.065 * i)
		var on := low + d * clampf((at - low).dot(d) / d.length_squared(), 0.0, 1.0)
		var off := at - on
		var deep := 0.150 - off.length()
		if deep > deepest:
			deepest = deep
			# Where it already is outside, there it stays: in front of him if in doubt.
			push = (off + r.ahead() * 0.09).normalized() * deep
	push = Vector3(r.steady("ox", push.x, 5.0), r.steady("oy", push.y, 5.0), r.steady("oz", push.z, 5.0))
	p.bat_at += push
	p.hand_r += push


var _apart := Vector3()               # how far the bat goes aside so that it doesn't touch him
var _apart_ms := 0.0
var _tip_was := Vector3()
var _leg_apart := Vector3()
var _leg_side := 0


## Movements are made so that the bat never goes through him. Between two of them, and with a ball no movement was made for, it could still
## happen: then the blade goes round him, softly, and comes back softly. True if the pose has changed.
func _keep_apart(r: Rig, p: Pose, carry := 1.0, target := Vector3.ZERO) -> bool:
	var now := Clock.ms()
	var dt := (now - _apart_ms) / 1000.0
	_apart_ms = now
	var new_ := dt < 0.0 or dt > 0.3 or Engine.get_process_frames() <= Rig.hard_until
	var tip := p.bat_at + p.bat_down.normalized() * 0.6
	var quick := 3.0 if new_ else maxf(6.0, 0.45 * tip.distance_to(_tip_was) / maxf(dt, 0.004))      # a bat that flies may also turn aside fast
	_tip_was = tip
	var balls := Solid.body(r)
	# Clear residual clearance from the backlift as the blade reaches
	# the ball. A current collision is still resolved in full.
	var was := Vector3() if new_ else _apart * exp(-dt * 6.0) * carry
	var far := 0.55
	# Rotate about contact before translating the blade away from the body.
	# Fade out the turn with the swing. The normal separation below handles any remainder.
	var turned := false
	if carry < 1.0:
		var room := 0.35 * (1.0 - carry)
		for i in 4:
			var d := Solid.deepest(balls, Solid.frame(p.bat_at, p.bat_down, p.bat_face), 0.004)
			if d[0] <= 0.0005:
				break
			var arm := p.bat_at + p.bat_down * float(d[2]) - target
			var axis := arm.cross(d[1] as Vector3)
			if axis.length() < 0.08:
				break
			var angle := minf(room, float(d[0]) / axis.length())
			# A clearance turn that takes the handle beyond arm's reach
			# would leave a hand behind. Keep both wrists on the handle.
			var left_from := r.shoulder(p, 1.0)
			var right_from := r.shoulder(p, -1.0)
			var reach := (r.upper + r.fore) * 0.997
			var turn := Basis(axis.normalized(), angle)
			while angle > 0.001:
				var left_hand := target + turn * (p.hand_l - target)
				var right_hand := target + turn * (p.hand_r - target)
				if left_from.distance_to(left_hand) <= reach and right_from.distance_to(right_hand) <= reach:
					break
				angle *= 0.5
				turn = Basis(axis.normalized(), angle)
			if angle <= 0.001:
				break
			_pivot(p, target, turn)
			turned = true
			room -= angle
			if room < 0.001:
				break
	var at := p.bat_at
	var sum := was
	var own := false
	for again in 9:
		var d := Solid.deepest(balls, Solid.frame(at + sum, p.bat_down, p.bat_face), 0.004)
		if d[0] <= 0.0005:
			break
		sum += (d[1] as Vector3) * float(d[0]) * (1.0 if again < 3 else 1.25)
		far = d[2]
		own = int(Solid.BALLS[d[3]][5]) == 2
	if not new_:
		sum = was + (sum - was).limit_length(quick * dt)
	_apart = sum.limit_length(0.26)
	# A leg that is still on its way gives way itself: it lands on the side of the bat where it is.
	var left := Solid.deepest(balls, Solid.frame(at + _apart, p.bat_down, p.bat_face), 0.004, 1)
	_leg_apart = Vector3() if new_ else _leg_apart * exp(-dt * 5.0)
	if left[0] > 0.004:
		var side := 0 if int(Solid.BALLS[left[3]][0]) in [11, 12, 13] else 1
		if side != _leg_side:
			_leg_apart = Vector3.ZERO
			_leg_side = side
		if r.foot_grounded(side):
			# The support foot is locked in world space. Steer the blade
			# around that leg so the shoe stays where plant() put it.
			_apart = (_apart + (left[1] as Vector3) * float(left[0])).limit_length(0.26)
			far = left[2]
		else:
			_leg_apart = (_leg_apart - (left[1] as Vector3) * Vector3(1, 0, 1) * float(left[0]) * 1.2).limit_length(0.12)
	if r.foot_grounded(_leg_side):
		_leg_apart = Vector3.ZERO
	var moved := _leg_apart.length() > 0.002
	if moved:
		if _leg_side == 0:
			p.foot_l += _leg_apart
		else:
			p.foot_r += _leg_apart
		p.hips += _leg_apart * 0.5
	if _apart.length() < 0.0008:
		_apart = Vector3()
		return moved or turned
	Solid.aside(p, _apart, maxf(far, 0.3), 0.45 if not own else 1.0)       # his own arm goes along with the hand: only the wrist helps
	return true


var spin := 0.0                       # turns a metre, plus to the off side
var squash := 0.0
var _ball_was := Vector3()
var _ball_turn := Basis()


## The camera never changes the ball or its shadow. At distance we rely
## on contrast and the short trace of the actual flight.
func place_ball(at: Vector3, seen := true, held := Basis.IDENTITY) -> void:
	ball.visible = seen
	ball_shadow.visible = seen
	ball.position = at
	# It turns the way it flies: over its front on the ground, sideways when it is a spinner. One sees the seam go round.
	var way := at - _ball_was
	_felt.set_shader_parameter("in_hand", 1.0 if held != Basis.IDENTITY else 0.0)
	if held != Basis.IDENTITY:
		_ball_turn = held.orthonormalized()
	elif way.length() < 1.5:
		var flat := Vector3(way.z, 0, -way.x)
		if flat.length() > 0.0005:
			_ball_turn = (Basis(flat.normalized(), way.length() * lerpf(1.0 / BallRule.BALL_R, 6.0, smoothstep(BallRule.BALL_R, 0.14, at.y))) * _ball_turn).orthonormalized()
		if spin != 0.0:
			_ball_turn = (Basis(Vector3(0, 0.35, 1).normalized(), spin * way.length() * 9.0) * _ball_turn).orthonormalized()
	_ball_was = at
	# Far away a real ball would be two points of light. It is drawn so large that the eye never loses it.
	var big := 1.0
	var eye := get_viewport().get_camera_3d()
	if eye != null and held == Basis.IDENTITY:
		big = clampf(0.0046 * at.distance_to(eye.global_position) * 2.0 * tan(deg_to_rad(eye.fov * 0.5)) / BallRule.BALL_R, 1.0, 3.6)
	ball.basis = _ball_turn.scaled(Vector3.ONE * big)
	if squash > 0.0:
		# For two pictures the bat presses it flat.
		ball.basis = Basis().scaled(Vector3(1.0 + 0.16 * squash, 1.0 + 0.16 * squash, 1.0 - 0.24 * squash)) * ball.basis
	# Its shadow is the ball pressed flat along the sun, like everyone's.
	ball_shadow.position = at
	ball_shadow.scale = Vector3.ONE * big


## The two loose ends are only large enough to see in the insert. The
## stitched crossings below them are part of the shoe itself.
var _laces: Array[MeshInstance3D] = []


func show_laces(on: bool) -> void:
	if on and _laces.is_empty():
		var cord := CylinderMesh.new()
		cord.radial_segments = 6
		cord.rings = 0
		cord.top_radius = 0.0032
		cord.bottom_radius = cord.top_radius
		cord.height = 1.0
		var cotton := StandardMaterial3D.new()
		cotton.albedo_color = Color("#F4EBDC")
		cotton.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
		for i in 2:
			_laces.append(_still(cord, cotton))
	for i in _laces.size():
		var end := _laces[i]
		end.visible = on
		if on:
			var knot := Vector3(0.12, 0.118, 0.358)
			var thread := bowler.holds(i) - knot
			var align := Basis(Quaternion(Vector3.UP, thread.normalized()))
			end.transform = bowler.transform * Transform3D(align.scaled_local(Vector3(1, thread.length(), 1)), knot + thread * 0.5)


func show_mark(at: Vector3, grow: float, fade: float, size := 0.62) -> void:
	mark.scale = Vector3(size, 1.0, size)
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
	for i in bails.size():
		bails[i].position = Vector3(0.104 if i == 0 else 0.0, 0.752, BallRule.STUMPS_Z)
		bails[i].rotation = Vector3(0, 0.06 if i == 0 else -0.05, PI * 0.5)
	for i in 3:
		stumps[i].position = Vector3((i - 1) * 0.105, 0.0, BallRule.STUMPS_Z)
		stumps[i].rotation = Vector3()


## Bowled: the sticks fly. `t` seconds after the ball got there.
func break_stumps(t: float, x: float) -> void:
	for i in bails.size():
		var far := 1.0 if i == 0 else -1.0
		var y0 := 0.752 + 2.9 * t - 4.9 * t * t
		var k := minf(t, 0.76)
		bails[i].position = Vector3(far * (0.05 + 0.55 * k) - x * hand * k, maxf(0.012, y0), BallRule.STUMPS_Z + 1.1 * k)
		bails[i].rotation = Vector3(7.0 * k, 9.0 * k * far, PI * 0.5 + 5.0 * k)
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
