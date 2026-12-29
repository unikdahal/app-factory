class_name Stage
extends Node3D
## The places where people of the story stand and sit, and the eye that watches them.

## Each place is a small frame on the street: where it is, how it is turned, where people stand and sit,
## from which side the eye looks, and where a lamp hangs. Local x is along the house, z away from it.
## A phone is a narrow window, so people stand close together and half turned to the eye, as on a theatre stage.
const PLACES := {
	"pitch": {"at": Vector3(3.0, 0, -6.0), "yaw": 0.0, "eye": Vector3(0, 0, -1),
		"stand": [[-0.60, 0.0], [0.66, 0.10], [0.10, 1.12], [-1.12, 0.86], [1.18, 0.98]], "middle": [0.0, 0.32],
		"sit": [], "seat": 0.0, "wide": [Vector3(-0.9, 1.50, -4.3), Vector3(0, 0.98, 0.3), 42.0], "lamp": Vector3(-1.2, 2.6, -1.6)},
	"roof": {"at": Vector3(-8.6, 6.3, -37.5), "yaw": 0.18, "eye": Vector3(0, 0, 1),
		"stand": [[0.22, -1.80], [1.24, -1.90], [-0.48, -2.45], [1.95, -2.45], [-1.05, -1.75]], "middle": [0.75, -2.1],
		"sit": [[0.50, -2.75], [1.25, -2.75], [0.9, -2.72]], "seat": 0.40, "wide": [Vector3(-1.3, 1.65, 1.6), Vector3(0.75, 0.95, -2.5), 42.0], "lamp": Vector3(-0.55, 2.05, -1.2)},
	"shop": {"at": Vector3(-8.6, 0, -37.5), "yaw": 0.18, "eye": Vector3(0, 0, 1),
		"stand": [[-0.86, 1.72], [0.12, 1.62], [0.92, 1.80], [-1.62, 1.80], [1.62, 1.72]], "middle": [-0.2, 1.75],
		"sit": [[-1.5, 2.38], [1.2, 1.78], [1.92, 1.78]], "seat": 0.45, "wide": [Vector3(0.9, 1.62, 6.3), Vector3(-0.15, 1.02, 1.4), 40.0], "lamp": Vector3(0.55, 2.1, 2.5)},
	"home": {"at": Vector3(9.2, 0, -38.5), "yaw": -0.22, "eye": Vector3(0, 0, 1),
		"stand": [[-0.52, 1.30], [0.52, 1.42], [-1.25, 1.75], [1.25, 1.75], [0.0, 0.70]], "middle": [0.0, 1.55],
		"sit": [[-1.6, 0.6], [-2.3, 0.6]], "seat": 0.45, "wide": [Vector3(-1.1, 1.55, 5.9), Vector3(0.0, 1.0, 0.9), 38.0], "lamp": Vector3(0.7, 2.4, 2.3)},
	"wall": {"at": Vector3(-13.9, 0, -34.9), "yaw": 0.12, "eye": Vector3(0, 0, 1),
		"stand": [[-0.52, 1.10], [0.54, 1.20], [1.30, 0.90], [-1.30, 1.10], [0.0, 0.60]], "middle": [0.0, 1.25],
		"sit": [[-0.40, 0.06], [0.45, 0.06], [1.2, 0.06]], "seat": 1.17, "wide": [Vector3(1.3, 1.55, 5.3), Vector3(0.0, 1.02, 0.8), 42.0], "lamp": Vector3(0.8, 2.6, 2.4)},
	# ---- chapter 2. On the grounds the frame turns so that something stands behind the people: the pavilion, the river, the crooked tree.
	"school": {"world": "school", "at": Vector3(3.0, 0, -9.0), "yaw": -0.80, "eye": Vector3(0, 0, 1),
		"stand": [[-0.56, 0.0], [0.60, 0.12], [0.02, -1.05], [-1.22, -0.80], [1.28, -0.86]], "middle": [0.0, 0.25],
		"sit": [[0.62, -0.35]], "seat": 0.64, "wide": [Vector3(0.7, 1.45, 4.4), Vector3(0, 1.02, -0.2), 42.0], "lamp": Vector3(-1.4, 2.8, 1.8)},
	"school_pav": {"world": "school", "at": Vector3(21.0, 0, -18.4), "yaw": -0.86, "eye": Vector3(0, 0, 1),
		"stand": [[-0.56, 0.0], [0.60, 0.12], [0.02, -1.05], [-1.22, -0.80], [1.28, -0.86]], "middle": [0.0, 0.25],
		"sit": [], "seat": 0.0, "wide": [Vector3(-0.7, 1.45, 4.6), Vector3(0, 1.05, -0.2), 42.0], "lamp": Vector3(-1.4, 2.8, 1.8)},
	"river": {"world": "river", "at": Vector3(35.0, 0, -5.0), "yaw": -1.38, "eye": Vector3(0, 0, 1),
		"stand": [[-0.56, 0.0], [0.60, 0.12], [0.02, -1.05], [-1.22, -0.80], [1.28, -0.86]], "middle": [0.0, 0.25],
		"sit": [], "seat": 0.0, "wide": [Vector3(0.7, 1.45, 4.4), Vector3(0, 1.02, -0.2), 42.0], "lamp": Vector3(-1.4, 2.8, 1.8)},
	"hill": {"world": "hill", "at": Vector3(4.0, 0, -9.0), "yaw": -0.70, "eye": Vector3(0, 0, 1),
		"stand": [[-0.56, 0.0], [0.60, 0.12], [0.02, -1.05], [-1.22, -0.80], [1.28, -0.86]], "middle": [0.0, 0.25],
		"sit": [], "seat": 0.0, "wide": [Vector3(0.7, 1.45, 4.4), Vector3(0, 1.02, -0.2), 42.0], "lamp": Vector3(-1.4, 2.8, 1.8)},
	"yard": {"world": "yard", "at": Vector3(2.0, 0, -9.0), "yaw": -0.45, "eye": Vector3(0, 0, 1),
		"stand": [[-0.56, 0.0], [0.60, 0.12], [0.02, -1.05], [-1.22, -0.80], [1.28, -0.86]], "middle": [0.0, 0.25],
		"sit": [], "seat": 0.0, "wide": [Vector3(-0.6, 1.45, 4.4), Vector3(0, 1.02, -0.2), 42.0], "lamp": Vector3(-1.4, 2.8, 1.8)},
	"garden": {"world": "garden", "at": Vector3(2.0, 0, -8.0), "yaw": 0.30, "eye": Vector3(0, 0, 1),
		"stand": [[-0.56, 0.0], [0.60, 0.12], [0.02, -1.05], [-1.22, -0.80], [1.28, -0.86]], "middle": [0.0, 0.25],
		"sit": [], "seat": 0.0, "wide": [Vector3(-0.6, 1.45, 4.2), Vector3(0, 1.02, -0.2), 42.0], "lamp": Vector3(-1.2, 2.4, 2.0)},
	# ---- and inside. The rooms are measured from their own middle: x to the right, z toward the eye.
	# `room`: the eye never leaves it.
	"door": {"world": "room:door", "room": AABB(Vector3(-4.1, 0.25, 0.35), Vector3(8.2, 2.45, 5.6)), "at": Vector3(), "yaw": 0.0, "eye": Vector3(0, 0, 1),
		"stand": [[-0.54, 0.95], [0.50, 1.05], [1.22, 0.72], [-1.40, 0.80], [2.0, 1.1]], "middle": [0.05, 1.3],
		"sit": [], "seat": 0.0, "wide": [Vector3(-0.55, 1.50, 4.7), Vector3(0.0, 1.18, 0.3), 40.0], "lamp": Vector3(-1.2, 2.4, 2.0)},
	"dorm": {"world": "room:dorm", "room": AABB(Vector3(-3.6, 0.25, -13.5), Vector3(7.2, 2.95, 16.5)), "at": Vector3(), "yaw": 0.0, "eye": Vector3(0, 0, 1),
		"stand": [[-0.88, 0.72], [-1.80, 0.90], [-1.05, -0.15], [-0.45, -0.55], [0.25, -0.75]], "middle": [-1.3, 0.9],
		"sit": [[-2.72, 0.10], [-2.12, 0.12], [-3.25, 0.08]], "seat": 0.58, "wide": [Vector3(-0.55, 1.45, 3.05), Vector3(-1.75, 1.02, -0.2), 46.0], "lamp": Vector3(-1.45, 1.75, 1.35)},
	"corridor": {"world": "room:corridor", "room": AABB(Vector3(-1.62, 0.25, -14.0), Vector3(3.22, 2.75, 17.8)), "at": Vector3(), "yaw": 0.0, "eye": Vector3(0, 0, 1),
		"stand": [[1.12, -1.95], [0.32, -2.05], [-0.42, -2.55], [0.62, -2.95], [-0.15, -3.30]], "middle": [0.5, -1.6],
		"sit": [], "seat": 0.0, "wide": [Vector3(-0.55, 1.50, 1.9), Vector3(0.62, 1.12, -2.4), 42.0], "lamp": Vector3(1.38, 2.36, -2.0)},
	"kitchen": {"world": "room:kitchen", "room": AABB(Vector3(-1.38, 0.25, -1.62), Vector3(2.76, 2.10, 4.05)), "at": Vector3(), "yaw": 0.0, "eye": Vector3(0, 0, 1),
		"stand": [[0.40, -1.04], [-0.60, 0.10], [0.75, 0.15], [-0.9, -0.1], [1.0, -0.2]], "middle": [-0.10, -0.52],
		"sit": [[0.80, -0.60, -0.95], [-0.96, -0.62, 0.95]], "seat": 0.45, "wide": [Vector3(0.05, 1.42, 2.35), Vector3(-0.05, 0.98, -0.6), 44.0], "lamp": Vector3(-0.10, 1.70, -0.50)},
	"bus": {"world": "room:bus", "racks": 0.60, "room": AABB(Vector3(-0.94, 0.30, -5.8), Vector3(1.88, 1.58, 7.9)), "at": Vector3(), "yaw": 0.0, "eye": Vector3(0, 0, 1),
		"stand": [[-0.02, -0.72], [0.0, -1.2], [0.0, -1.7], [0.0, -2.6], [0.0, 1.2]], "middle": [0.1, 0.5],
		"sit": [[-0.66, -0.30], [0.86, -0.30], [0.46, -0.30], [-0.66, -1.32], [0.66, -1.32]], "seat": 0.47, "wide": [Vector3(-0.28, 1.42, 2.0), Vector3(0.16, 0.98, -0.6), 50.0], "lamp": Vector3(0, 1.9, 1.0)},
}


static func world_of(place_: String) -> String:
	return PLACES[place_].get("world", "street")

var over: OverPlay
var actors := {}
var talker := ""
var quiet_mouth := false
var on := false
var place := "pitch"
var _p: Dictionary = PLACES.pitch
var _slots := {}
var _acts := {}
var _act_at := {}
var _heard_by := ""
var _same := 0
var _shot := 0
var _t := 0.0
var _since := 0.0
var _pos := Vector3()
var _look := Vector3()
var _fov := 30.0
var _push := Vector3()
var _aim := ""              # whose face the eye follows, and how far below it looks
var _aim_down := 0.0
var _aim_side := Vector3()               # so much room before his eyes
var _bat: MeshInstance3D
var _poses := {}
var _props := {}            # who -> the thing in his hands
var _holds := {}            # who -> what he holds for the whole scene, until the story says something else
var _set: Node3D            # what stands beside them in this scene
var _goat: Node3D
var _is_home := false
var _says_at := 0.0
var _speech := Speech.new()
var near_ := false                       # a picture of one thing or of two faces, not of the whole place
var shows: Array = []                    # whose faces this picture is about
var _framed := ""           # who was in the last picture, and how near
var _after := []            # the picture that follows after a moment with the listener


func world(v: Vector3) -> Vector3:
	return _p.at + Basis(Vector3.UP, _p.yaw) * v


func enter(who: Array) -> void:
	_film_of = ""
	_after_ = 0
	on = true
	over.paused = true
	var v := over.view
	v.ball.visible = false
	v.ball_shadow.visible = false
	v.show_mark(Vector3(), 0, 0)
	v.batter.visible = false
	v.bowler.visible = false
	v.partner.visible = false
	for f in v.fielders:
		f.visible = false
	for a: String in actors:
		actors[a].visible = false
	for w: String in who:
		_dress(w)
		actors[w].visible = true
	for w in v.watchers + v.guests:
		# Nobody stands in the background of a scene as his own double.
		w.visible = v.place == "street" and not w.who in who and over.step_down < 2


## What everybody wears in this scene: "w" the whites of the school, "wk" pads and gloves too, nothing: what he wears at home.
var _kit := ""
var _wardrobe := {}


func _dress(w: String) -> void:
	var white: bool = _kit != "" and w in ["you", "bablu", "rafi"]
	var key := w + ("/w" if white else "")
	if not _wardrobe.has(key):
		_wardrobe[key] = Cast.make(w, true, true, "w" if white else "")
		add_child(_wardrobe[key])
	if actors.has(w) and actors[w] != _wardrobe[key]:
		actors[w].visible = false
		if _props.has(w):
			_props[w].queue_free()
			_props.erase(w)
	actors[w] = _wardrobe[key]
	if not _is_home:
		(actors[w] as Rig).gear(false, w == "you" and _kit == "wk", false)


## Somebody puts the helmet on. All one still sees of him are two eyes.
func helmet(who: String) -> void:
	if actors.has(who):
		(actors[who] as Rig).gear(true, _kit == "wk", _kit == "wk")


# ---- a call: one end of the line is here, the other one at home

var _hour := "day"
var _here := "pitch"
var _at_home_ones: Array = []
var _far_place := "home"
var _far_end := false


func other_end(yes: bool) -> void:
	if yes == _far_end or _at_home_ones.is_empty():
		return
	_far_end = yes
	_stepped.clear()                              # or the next picture brings them back at the wrong end
	place = _far_place if yes else _here
	_p = PLACES[place]
	over.view.go(world_of(place))
	light(_hour)
	for w in over.view.watchers + over.view.guests:
		w.visible = yes and not w.who in _slots and over.step_down < 2
	for a: String in _slots:
		var there: bool = a in _at_home_ones
		actors[a].visible = there == yes
		_put(a, _acts.get(a, ""))
		_poses.erase(a)
	if _set != null:
		_set.visible = not yes
	_heard_by = ""
	talker = ""
	_framed = ""
	_shot = 1
	Rig.cut()
	wide()
	_wide_at = 1


func leave() -> void:
	on = false
	_kit = ""
	_far_end = false
	_at_home_ones = []
	for a: String in _near_ones:
		_near_ones[a].visible = false
	_near_ones.clear()
	Sounds.room(0.0)
	_film_of = ""
	_after_ = 0
	_is_home = false
	for a: String in actors:
		actors[a].visible = false
	var v := over.view
	v.batter.visible = true
	v.bowler.visible = true
	v.partner.visible = true
	for f in v.fielders:
		f.visible = true
	for w in v.watchers + v.guests:
		w.visible = v.place == "street" and over.step_down < 2
	v.ball.visible = true
	v.ball_shadow.visible = true
	_things([])
	_extras([])
	_dark = false
	Hours.power = true
	_holds.clear()
	Hours.lamp(Vector3(0, 3, 0))
	Hours.film(false)
	over.view.life.scene("", Hours.now)
	over.paused = false
	over._settle_camera(1.0)


func light(hour: String) -> void:
	Hours.set_to(hour)
	over.view.life.scene(place, hour)
	var dark: float = {"night": 1.0, "dusk": 0.55}.get(hour, 0.0)
	# Move the bedside lamp away from the standing player and soften its orange cast.
	if place == "dorm":
		Hours.lamp(world(_p.lamp + Vector3(0, 0.55, 0.40)), Vector3(2.85, 2.05, 1.26) * dark)
	else:
		Hours.lamp(world(_p.lamp), Vector3(5.6, 3.3, 1.35) * dark)
	# Under an awning and beside a wall less light comes from the sky than on the open ground.
	Sounds.room({"shop": 1.0, "home": 0.8, "dorm": 0.8, "corridor": 1.0, "kitchen": 0.7, "bus": 0.5}.get(place, 0.0))
	Hours.film(true, {"shop": 4.2, "wall": 3.2, "home": 3.8, "pitch": 2.7, "roof": 1.9, "door": 4.4, "dorm": 1.7, "corridor": 1.7, "kitchen": 2.0, "bus": 3.2}.get(place, 2.5) * (1.0 if dark < 0.5 else 0.72))
	if over.view.room != null:
		over.view.room.set_hour(hour)
	# Faces near the eye: in full sun they must not turn to paper, at night they must not drown.
	var k := lerpf(0.86, 1.14, clampf(dark * 1.6, 0.0, 1.0))
	for a: String in actors:
		actors[a].material.set_shader_parameter("tone", Vector3(k, k * 0.985, k * 0.97))
		actors[a].material.set_shader_parameter("card", 0.165 if dark < 0.5 else 0.140)


## The player alone, leaning on the bat, looking at you. The hour is the one of the next match.
func portrait(hour := "day") -> void:
	place = "pitch"
	_p = PLACES.pitch
	_kit = ""
	if Career.chapter() > 0:
		# At the school: before the pavilion, and in white from the second match on.
		place = "school"
		_p = PLACES.school
		_kit = "wk" if Career.done_to(2) else "w" if Career.done_to(1) else ""
		if hour == "night":
			hour = "dusk"
	over.view.go(world_of(place))
	enter(["you"])
	_is_home = true
	talker = ""
	light(hour)
	if place == "school":
		over.view.green.fill([], 0)
	var r: Rig = actors["you"]
	r.position = _p.at
	r.rotation.y = 2.55 if place == "pitch" else float(_p.yaw) + 2.55 - PI
	r.face(1)
	_need_bat(r)
	fresh_bat()
	_bat.visible = true
	_pos = Vector3(-0.35, 1.14, -4.25) if place == "pitch" else Vector3(0.35, 1.14, 4.25)
	_look = Vector3(0.05, 1.11, 0)              # he stands higher in the picture: the card below hides neither his legs nor the bat
	var win := Vector2(over.get_viewport().get_visible_rect().size)
	_look.y += 0.13 * clampf((2.15 - win.y / win.x) / 0.37, 0.0, 1.0)      # on a short phone a little lower, so nothing touches his hair
	_fov = 42.0
	_touched = -9.0
	_push = Vector3()


func _need_bat(r: Rig) -> void:
	if _bat == null:
		_bat = MeshInstance3D.new()
		_bat.material_override = Things.material()
	if _bat.get_parent() != null:
		_bat.get_parent().remove_child(_bat)
	r.add_child(_bat)


func fresh_bat() -> void:
	if _bat != null:
		_bat.mesh = Career.mesh_of(Career.bat())


# ---- on the home page: he stands there, and when he is touched he answers with the bat

var _touched := -9.0
var _answer := 0


func touched() -> void:
	if _t - _touched > 1.4:
		_touched = _t
		_answer += 1
		(actors["you"] as Rig).face(4 if _answer % 2 == 0 else 1)


func _at_home(r: Rig, dt: float) -> void:
	var u := _t - _touched
	var rest_ := _lean(sin(_t * 1.1))                 # it also puts the bat to its place on the ground
	if u > 2.6:
		r.apply(rest_)
		return
	var ground := _bat.transform
	var up := smoothstep(0.0, 0.35, u) * (1.0 - smoothstep(1.7, 2.25, u))
	var p := Moves.salute(_answer % 3, minf(u, 1.6))
	p.look = r.to_local(over.cam.global_position)
	var y := -p.bat_down.normalized()
	var z := (p.bat_face - y * p.bat_face.dot(y)).normalized()
	var high := Transform3D(Basis(y.cross(z), y, z), p.bat_at + y * 0.055)
	var now := Transform3D(Basis(ground.basis.get_rotation_quaternion().slerp(high.basis.get_rotation_quaternion(), up)), ground.origin.lerp(high.origin, up))
	_bat.transform = now
	# The hand holds the handle wherever it is.
	var q := Pose.new()
	q.mix(rest_, p, up)
	var way := q.point_r.normalized() if q.point_r.length() > 0.1 else Vector3(-0.2, -0.3, 1.0).normalized()
	q.point_r = way
	q.grip_r = now.basis.y
	q.hand_r = Rig.wrist_for(now.origin - now.basis.y * lerpf(0.07, 0.055, up), way, now.basis.y, 1)
	r.apply(q)


# ---- after a match: you and Bablu, glad or tired

var _after_ := 0                          # 0 nothing, 1 won, -1 lost


func after_match(won: Variant) -> void:
	if won == null:
		_after_ = 0
		return
	place = "pitch"
	_p = PLACES.pitch
	_is_home = false
	over.view.go("street" if Career.chapter() == 0 else "school")
	_kit = "wk" if Career.chapter() > 0 else ""
	var mate := _mate()
	enter(["you", mate])
	_acts.clear()
	_slots = {"you": 0, mate: 1}
	talker = ""
	_after_ = 1 if won else -1
	light(Hours.now)
	var y: Rig = actors["you"]
	var b: Rig = actors[_mate()]
	y.position = _p.at + Vector3(0.36, 0, 0)
	b.position = _p.at + Vector3(-0.42, 0, 0.16)
	y.rotation.y = PI - 0.16
	b.rotation.y = PI + 0.24
	y.face(4 if won else 2)
	b.face(4 if won else 2)
	_need_bat(y)
	fresh_bat()
	_bat.visible = true
	_t = 0.0
	Rig.cut()


func _after_match(dt: float) -> void:
	var y: Rig = actors["you"]
	var b: Rig = actors[_mate()]
	_touched = -9.0
	if _after_ > 0:
		# He lifts the bat again and again; Bablu cannot stand still.
		var u := fmod(_t, 5.2)
		if u < 2.7 and _t > 0.2:
			_touched = _t - u
			_answer = int(_t / 5.2) % 2
		_at_home(y, dt)
		b.apply(b.fit(Moves.cheer(fmod(_t * 0.9, 1.0)) if fmod(_t, 4.0) < 2.4 else Moves.clap(_t * 0.7)))
	else:
		var p := _lean(sin(_t * 1.6))
		p.look = Vector3(0.10, 0.2, 1.6)
		p.chest_turn.x += 0.14
		y.apply(p)
		var q := Moves.on_hips(sin(_t * 1.5))
		q.look = b.to_local(y.global_position + Vector3(0, 1.4, 0)) if fmod(_t, 6.0) > 2.5 else Vector3(0.1, 0.5, 2.0)
		q.chest_turn.x += 0.10
		b.apply(b.fit(q))
	# Heads and shoulders fill the free place between the way on top and the card.
	var tall := clampf(1.22 / maxf(free.y - free.x, 0.12), 3.0, 3.8)
	var mid := 1.90 - (0.5 - free.x) * tall
	over.cam.position = _p.at + Vector3(0.05 * sin(_t * 0.4), 1.30, -3.6)
	over.cam.fov = 2.0 * rad_to_deg(atan(tall * 0.5 / 3.6))
	over.cam.look_at(_p.at + Vector3(0, mid, 0))


## Who is glad with you after a match: Bablu on the street, whoever got on the bus at the school.
static func _mate() -> String:
	return "bablu" if Career.chapter() == 0 else StreetView.real("seat15")


var free := Vector2(0.12, 0.34)            # which part of the picture is free for them


# ---- one shot from the book, on the real ground

var _film_of := ""
var _swing: Swing
var _film_t := 0.0
var _film_ball := Vector3()
var _round := 0.0
const WHERE := {"helicopter": 0.14, "sweep": 0.35, "slog_sweep": 0.35, "reverse_sweep": 0.35, "hook": 1.15, "pull": 1.0, "upper_cut": 1.15, "cut": 0.85, "back_punch": 0.85, "slash": 0.75}


func show_shot(name_: String) -> void:
	over.view.go("street")
	enter([])
	_is_home = false
	place = "pitch"
	_p = PLACES.pitch
	light("gold" if Hours.now == "night" else Hours.now)
	var v := over.view
	v.batter.visible = true
	v.batter.face(5)
	v.ball.visible = true
	v.ball_shadow.visible = true
	v.set_hand(v.hand)
	v.batter.position = Vector3()
	v.reset_stumps()
	_film_of = name_
	_film_ball = Vector3(0.10 if Shots.way(name_) < 0.0 else 0.22, WHERE.get(name_, 0.45), 0.16)
	_swing = Swing.new()
	_film_ball.x = Swing.meets(name_, _film_ball)
	_swing.aim(name_, _film_ball)
	_film_t = -1.0
	_round = 0.0
	Rig.cut()


## A finger goes round him.
func go_round(px: float) -> void:
	_round = clampf(_round - px * 0.010, -2.6, 2.6)


func _play_shot(dt: float) -> void:
	var v := over.view
	var near := lerpf(0.16, 0.75, smoothstep(0.02, 0.30, absf(_film_t)))
	_film_t += dt * near
	if _film_t > 1.25:
		_film_t = -0.95
		Rig.cut()
	v.batter.pace = near
	v.pose_solved(_swing.at(minf(_film_t, 0.95)))
	# The ball: it comes, bounces, meets the bat and goes its way.
	var p: Vector3
	var s := _film_t
	var full := _film_ball.y < 0.6
	var jump := -0.16 if full else -0.42
	if s < 0.0:
		p = _film_ball + Vector3(-s * 13.0, 0, 0)
		var k := clampf((s - jump) / -jump, 0.0, 1.0)
		p.y = lerpf(0.05, _film_ball.y, sin(k * PI * 0.5)) if s > jump else 0.05 + (jump - s) * 2.0 + 0.9 * sin(clampf((jump - s) / 0.55, 0.0, 1.0) * PI * 0.6)
	else:
		var a := deg_to_rad(Shots.way(_film_of))
		var air := _film_of in ["lofted_straight", "lofted_on", "inside_out", "pick_up", "slash", "hook", "slog_sweep", "ramp", "scoop", "upper_cut", "helicopter"]
		var fast := 3.0 if _film_of == "block" else 7.0 if _film_of in ["push", "glance", "late_cut"] else 19.0
		p = _film_ball + Vector3(cos(a), 0, sin(a)) * fast * s
		p.y = maxf(0.05, _film_ball.y + (11.0 * s - 4.9 * s * s if air else -1.6 * s))
	v.place_ball(v.batter.transform * p)
	# The eye: from the side where his face and his hands are, a little nearer at the hit.
	var way := Shots.way(_film_of)
	var from := deg_to_rad((28.0 if way > 12.0 and way < 140.0 else 50.0)) + _round
	var mid := v.batter.transform * Vector3(0.12, 0.72, 0.0)
	var far := lerpf(4.9, 4.2, smoothstep(-0.5, 0.0, s) * (1.0 - smoothstep(0.3, 0.9, s)))
	over.cam.position = mid + Vector3(sin(from) * v.hand, 0.10, -cos(from)) * far + Vector3(0, 0.25, 0)
	over.cam.fov = 40.0
	over.cam.look_at(mid - Vector3(0, 0.42, 0))


## Puts everybody in place for a scene.
func set_scene(where: String, hour: String, who: Array, acts := {}, late := [], more := {}) -> void:
	place = where if PLACES.has(where) else "pitch"
	_p = PLACES[place]
	over.view.go(world_of(place))
	_kit = more.get("kit", "")
	_hour = hour
	_here = place
	_far_end = false
	_at_home_ones = more.get("home", [])
	_far_place = more.get("far", "home")            # where the other end of the telephone is, or who wrote the letter
	_holds = more.get("holds", {}).duplicate()
	_holds.merge(more.get("home_holds", {}))
	_things(more.get("set", []))
	_dark = more.get("dark", 0) > 0
	Hours.power = not _dark
	_extras(more.get("extras", []))
	_is_home = false
	enter(who)
	if _bat != null:
		_bat.visible = false
	light(hour)
	_acts.clear()
	_act_at.clear()
	_hears.clear()
	_poses.clear()
	_slots.clear()
	_heard_by = ""
	_same = 0
	talker = ""
	_shot = 0
	_wide_at = 1
	_side_was = 0.0
	_kinds.clear()
	_framed = ""
	_after = []
	for i in who.size():
		_slots[who[i]] = i % 5
	_different()
	for i in who.size():
		var act: String = acts.get(who[i], "")
		if act != "":
			_acts[who[i]] = act
			_act_at[who[i]] = _t
		_put(who[i], act)
		# Some people come later. Until they say something, nobody sees them.
		actors[who[i]].visible = not who[i] in late and not who[i] in _at_home_ones
	var n_ := 0
	for w: String in _at_home_ones:
		_slots[w] = n_                       # at home there is room for everybody
		n_ += 1
	_extras_near(more.get("extras_near", []))
	if over.view.green != null:
		over.view.green.fill(StreetView.LOOK_ON, int(over.view.green.data.crowd) if more.get("crowd", 0) > 0 else 0)
	Rig.cut()                                # nobody gets into his seat while one looks
	wide()


## Somebody who stands behind them and belongs to nobody: [who, x, z, what he does].
var _near_ones := {}


func _extras_near(all: Array) -> void:
	for a: String in _near_ones:
		_near_ones[a].visible = false
	_near_ones.clear()
	for q: Array in all:
		if not _wardrobe.has(q[0]):
			_wardrobe[q[0]] = Cast.make(q[0])
			add_child(_wardrobe[q[0]])
		var r: Rig = _wardrobe[q[0]]
		r.visible = true
		r.position = world(Vector3(q[1], 0, q[2]))
		var d := world(Vector3(0, 0, 0.4)) - r.position
		r.rotation.y = atan2(d.x, d.z)
		_near_ones[q[0]] = r
		if q[3] == "book":
			_holds[q[0]] = "notebook"


## People who are only seen from far away in this scene: [who, x, z, how he holds his hands, turn], measured on the street.
func _extras(all: Array) -> void:
	for w: String in _far_ones:
		if actors.has(w):
			actors[w].visible = false
	_far_ones.clear()
	for q: Array in all:
		if not actors.has(q[0]):
			actors[q[0]] = Cast.make(q[0])
			add_child(actors[q[0]])
		_far_ones[q[0]] = q


var _far_ones := {}
var _dark := false


## What the story needs beside the people: [thing, along the house, away from it, height, turn, size].
func _things(all: Array) -> void:
	if _set != null:
		_set.queue_free()
		_set = null
	_goat = null
	if all.is_empty():
		return
	_set = Node3D.new()
	add_child(_set)
	_set.transform = Transform3D(Basis(Vector3.UP, _p.yaw), _p.at)
	for q: Array in all:
		var m := Props.big(q[0]) if q[0] in Props.BIG else MeshInstance3D.new()
		m.name = q[0]
		if not q[0] in Props.BIG:
			m.mesh = Props.thing(q[0])
			m.material_override = Props.material(q[0])
		_set.add_child(m)
		var big: float = q[5] if q.size() > 5 else 1.0
		m.position = Vector3(q[1], q[3] if q.size() > 3 else 0.0, q[2])
		m.rotation.y = q[4] if q.size() > 4 else 0.0
		m.scale = Vector3.ONE * big
		m.set_meta("home", m.position)
		match String(q[0]):
			"candle":
				m.position.y += 0.055 * big
				_flame(m)
			"goat":
				_goat = m
				m.visible = false
				m.material_override = Looks.shader("fur")
				var part := func(of: String, at: Vector3, to: Node3D, called: String) -> Node3D:
					var x := MeshInstance3D.new()
					x.mesh = Props.thing(of)
					x.name = called
					x.material_override = m.material_override
					x.position = at
					to.add_child(x)
					return x
				part.call("goat_head", Vector3(0, 0.66, 0.30), m, "head")
				for i in 4:
					var leg: Node3D = part.call("goat_leg", Vector3(0.066 if i % 2 == 0 else -0.066, 0.425, 0.185 if i < 2 else -0.262), m, "leg%d" % i)
					part.call("goat_shin", Vector3(0, -0.205, 0.008), leg, "shin")


## A small light that never stands still.
func _flame(at: Node3D) -> void:
	var f := MeshInstance3D.new()
	f.name = "flame"
	f.mesh = Props.thing("flame")
	var w := StandardMaterial3D.new()
	w.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	w.vertex_color_use_as_albedo = true
	f.material_override = w
	f.position = Vector3(0, 0.052, 0)
	at.add_child(f)


## The eye goes near to one thing: something that stands there, or what somebody has in his hands ("hands:father").
func see(what: String) -> void:
	talker = ""
	near_ = true
	shows = Array(what.get_slice(":", 1).split(",")) if what.begins_with("shake:") or what.begins_with("faces:") else []
	_after = []
	var inv := Basis(Vector3.UP, _p.yaw).inverse()
	var eye: Vector3 = _p.eye
	if what.begins_with("hands:"):
		var who := StreetView.real(what.substr(6))
		if not actors.has(who) or not _slots.has(who):
			wide()
			return
		var r: Rig = actors[who]
		r.visible = true
		# At once, not softly: the eye looks for his hands now.
		Rig.cut()
		_poses[who] = _pose_of(who, r)
		r.apply(_poses[who])
		_carry(who, _poses[who])
		var how: String = HOW.get(_holds.get(who, ""), "two")
		var two: bool = not how in ["one", "palm"] and _holds.get(who, "") != ""        # an empty hand: the right one
		var mid: Vector3 = inv * (r.global_transform * ((r.holds(0) + r.holds(1)) * 0.5 if two else r.holds(1)) - _p.at)
		var gaze: Vector3 = inv * r.global_transform.basis.z
		var side := (gaze * 0.8 + eye * 0.9 + Vector3(0, 0.62, 0)).normalized()
		_framed = "hands"
		var gap := 1.30 if _holds.get(who, "") in ["box", "door", "shirt_arm", "cable"] else 0.92
		if _holds.get(who, "") == "box":
			mid.y += 0.08
		_cut(mid + side * gap, mid, 32.0 if gap < 1.0 else 36.0, -side * 0.08)
		return
	if what.begins_with("feet") or what == "tie":
		# His shoes, and the grass around them.
		var who_: String = what.get_slice(":", 1) if what.contains(":") else "tej" if what == "tie" else "you"
		if not actors.has(who_):
			wide()
			return
		var fr: Rig = actors[who_]
		fr.visible = true
		if what == "tie":
			does(who_, "tie")
		Rig.cut()
		_poses[who_] = _pose_of(who_, fr)
		fr.apply(_poses[who_])
		var low: Vector3 = inv * (fr.global_position - _p.at) + Vector3(0, 0.10 if what != "tie" else 0.16, 0)
		var out_f := (inv * fr.global_transform.basis.z * 0.7 + eye * 0.7 + Vector3(0.25, 0.55, 0)).normalized()
		if what == "tie":                                  # the shoe, the hands and the face over them
			out_f = (inv * (fr.global_transform.basis.z * 1.0 + fr.global_transform.basis.x * 0.45) + Vector3(0, 0.22, 0)).normalized()
		_framed = "feet"
		_cut(low + out_f * (1.35 if what != "tie" else 3.1), low, 34.0, -out_f * 0.10)
		return
	if _near_ones.has(what):
		var nr: Rig = _near_ones[what]
		var nh: Vector3 = inv * (nr.global_position - _p.at) + Vector3(0, 1.44 * nr.scale.y, 0)
		_framed = "near"
		_cut(nh + eye * 2.6 + Vector3(-0.35, 0.05, 0), nh, 34.0, -eye * 0.12)
		for a: String in _slots:
			if actors[a].visible and Vector2(actors[a].position.x - nr.position.x, actors[a].position.z - nr.position.z).length() < 3.6:
				actors[a].visible = false
				_stepped.append(a)
		return
	if what.begins_with("shake:"):
		# Two hands meet: near enough to see them, far enough to see whose they are.
		var pair := what.substr(6).split(",")
		if actors.has(pair[0]) and actors.has(pair[1]):
			var a0: Vector3 = inv * ((actors[pair[0]] as Rig).global_position - _p.at)
			var a1: Vector3 = inv * ((actors[pair[1]] as Rig).global_position - _p.at)
			var m0 := (a0 + a1) * 0.5 + Vector3(0, 1.10, 0)
			var out0 := (a1 - a0).cross(Vector3.UP).normalized()
			out0 = (out0 if out0.dot(eye) > 0.0 else -out0).lerp(eye, 0.25).normalized()
			_framed = "shake"
			_cut(m0 + out0 * 2.0 + Vector3(0, 0.35, 0), m0 + Vector3(0, 0.12, 0), 44.0, -out0 * 0.12)
			for w0 in pair:
				_step_out(w0, inv, pair)
			return
	if what.begins_with("faces:"):
		# Two people beside each other, near enough to read both faces.
		var two := what.substr(6).split(",")
		if not (actors.has(two[0]) and actors.has(two[1])):
			wide()
			return
		# They step beside each other, and look at the one who has to choose.
		var a2: Vector3 = inv * ((actors[two[0]] as Rig).global_position - _p.at)
		var b2: Vector3 = inv * ((actors[two[1]] as Rig).global_position - _p.at)
		var here := (a2 + b2) * 0.5
		var beside := eye.cross(Vector3.UP).normalized() * (1.0 if (b2 - a2).dot(eye.cross(Vector3.UP)) > 0.0 else -1.0)
		Rig.cut()
		for i in 2:
			var w: String = two[i]
			var rig: Rig = actors[w]
			rig.visible = true
			rig.position = world(here + beside * (0.36 if i == 1 else -0.36))
			var way_ := Basis(Vector3.UP, _p.yaw) * (eye + beside * (-0.25 if i == 1 else 0.25))
			rig.rotation.y = atan2(way_.x, way_.z)
			_poses[w] = _pose_of(w, rig)
			rig.apply(_poses[w])
		var f0: Vector3 = inv * (_face_of(two[0]) - _p.at)
		var f1: Vector3 = inv * (_face_of(two[1]) - _p.at)
		var see_ := get_viewport().get_visible_rect().size
		var m2 := (f0 + f1) * 0.5
		var across := (f1 - f0) * Vector3(1, 0, 1)
		var out_ := across.cross(Vector3.UP).normalized()
		out_ = (out_ if out_.dot(eye) > 0.0 else -out_).lerp(eye, 0.35).normalized()
		var dist := (across.length() * 0.5 + 0.34) / tan(deg_to_rad(20.0)) * see_.y / see_.x + 0.10
		_framed = "faces"
		_cut(m2 + out_ * dist + Vector3(0, 0.03, 0), m2 + Vector3(0, -0.14, 0), 40.0, -out_ * 0.10)
		# Who stands in between steps out of this picture.
		for a: String in _slots:
			if a in two or not actors[a].visible:
				continue
			var f3: Vector3 = inv * (_face_of(a) - _p.at)
			var line := Geometry3D.get_closest_point_to_segment(f3, m2 - out_ * 0.2, m2 + out_ * (dist + 0.4))
			if line.distance_to(f3) < across.length() * 0.5 + 1.1 and (f3 - m2).dot(out_) > -1.8:
				actors[a].visible = false
				_stepped.append(a)
		return
	if what == "far":
		# From the roof over the whole street: two men and one ball in the last light.
		_framed = "far"
		var from: Vector3 = inv * (Vector3(-5.6, 7.6, -34.0) - _p.at)
		var to_: Vector3 = inv * (Vector3(0.3, 0.6, -7.5) - _p.at)
		_cut(from, to_, 24.0, (to_ - from).normalized() * 0.5)
		return
	if what == "goat" and _goat != null:
		_goat.visible = true
		_goat.set_meta("since", _t)
		wide()
		return
	var m := _set.get_node_or_null(what) as MeshInstance3D if _set != null else null
	if m == null:
		wide()
		return
	var box := m.mesh.get_aabb()
	var mid_ := m.position + m.basis * box.get_center() if what != "hole" else m.position
	var far := maxf(0.85, box.size.length() * m.scale.x * 1.75)
	var side_ := (eye + Vector3(0.35, 0.42 if box.size.length() * m.scale.x > 0.35 else 0.85, 0)).normalized()
	_framed = "thing"
	_cut(mid_ + side_ * far, mid_, 34.0, -side_ * 0.08 * far)


func _put(who: String, act: String) -> void:
	var r: Rig = actors[who]
	var i: int = _slots[who]
	var seats: Array = _p.sit
	if act == "sit" and not seats.is_empty():
		var q: Array = seats[i % seats.size()]
		r.position = world(Vector3(q[0], _p.seat, q[1]))
		r.rotation.y = _p.yaw + (float(q[2]) if q.size() > 2 else 0.0)
		return
	var s: Array = _p.stand[i]
	r.position = world(Vector3(s[0], 0, s[1]))
	var m: Array = _p.middle
	var d := world(Vector3(m[0], 0, m[1])) - r.position
	var open_ := Basis(Vector3.UP, _p.yaw) * _p.eye as Vector3
	d = open_ if _slots.size() == 1 or d.length() < 0.2 else d.normalized() * 0.80 + open_ * 0.75
	r.rotation.y = atan2(d.x, d.z)


## The whole place, as wide as it must be for everybody to be in the picture.
func wide(corner := false) -> bool:
	var w: Array = _p.wide
	var way: Vector3 = (w[1] - w[0]).normalized()
	var across := way.cross(Vector3.UP).normalized()
	var inv := Basis(Vector3.UP, _p.yaw).inverse()
	var least := 9.0
	var most := -9.0
	var top := 0.0
	var faces: Array[Vector3] = []
	for a: String in _slots:
		if not actors[a].visible:
			continue
		var x: float = (inv * (actors[a].position - _p.at) - w[1]).dot(across)
		least = minf(least, x)
		most = maxf(most, x)
		if not _poses.has(a):
			_poses[a] = _pose_of(a, actors[a])
			actors[a].apply(_poses[a])
		var f: Vector3 = inv * (_face_of(a) - _p.at)
		faces.append(f)
		top = maxf(top, f.y)
	var look: Vector3 = w[1] + across * (least + most) * 0.5
	var from: Vector3 = w[0] + across * (least + most) * 0.5
	var see := get_viewport().get_visible_rect().size
	var need := (most - least) * 0.5 + 0.50
	var far: float = (w[1] - w[0]).length()
	var fov := rad_to_deg(2.0 * atan(need / far * see.y / see.x))
	fov = clampf(fov, w[2], 60.0)
	# Somebody who sits high up belongs into the picture too: the eye looks a little higher.
	var over_ := top + 0.30 - (look.y + far * tan(deg_to_rad(fov * 0.5)) * 0.86)
	if over_ > 0.0:
		look.y += over_ * 0.75
		from.y += over_ * 0.30
	# If one head hides another one, the eye goes a step to the side.
	var found := false
	var most_ := -1.0
	var best_ := from
	var steps: Array = [1.3, -1.3, 0.9, -0.9, 0.5, -0.5, 1.9, -1.9, 0.0] if corner else [0.0, 0.5, -0.5, 0.9, -0.9, 1.4, -1.4, 1.9, -1.9]
	for try_ in steps.size() * 3:
		# If no place at eye level is free, it goes higher and looks over them.
		var eye: Vector3 = from + across * float(steps[try_ % steps.size()]) + Vector3(0, 0.40 * (try_ / steps.size()), 0)
		var free := true
		var least_ := 9.0                          # how near two heads come to each other in this picture
		for f in faces:
			for g in faces:
				if f == g:
					continue
				var q := Geometry3D.get_closest_point_to_segment(g, eye, f)
				if q.distance_to(f) > 0.2:
					least_ = minf(least_, Vector2(q.x - g.x, q.z - g.z).length())
				if q.distance_to(f) > 0.2 and Vector2(q.x - g.x, q.z - g.z).length() < 0.27 and absf(q.y - g.y) < 0.27 + (0.05 if corner else 0.0):
					free = false
		if free and _p.has("room"):
			# Between walls the eye can't go wherever it likes. From where it really stands everybody has to be in the picture.
			var there := eye.clamp((_p.room as AABB).position, (_p.room as AABB).end)
			var ahead := look - there
			for f in faces:
				var off := Vector2(ahead.x, ahead.z).angle_to(Vector2(f.x - there.x, f.z - there.z))
				if absf(off) > atan(tan(deg_to_rad(fov * 0.5)) * see.x / see.y) * 0.80:
					free = false
		if free:
			from = eye
			found = true
			break
		if least_ > most_:
			most_ = least_
			best_ = eye
	if corner and not found:
		return false
	if not found:
		from = best_
	near_ = false
	_wide_at = _shot
	_side_was = 0.0
	_kinds.clear()
	_cut(from, look, fov, way * 0.09)
	return true


var _stepped := []                       # who is only out of the picture for the picture of two others


func _cut(pos: Vector3, look: Vector3, fov: float, push := Vector3()) -> void:
	for a: String in _stepped:
		if actors.has(a) and _slots.has(a):
			actors[a].visible = true
	_stepped.clear()
	_pos = pos
	_look = look
	_fov = fov
	_push = push
	_since = 0.0
	_aim = ""
	_aim_side = Vector3()


## The middle of a face, also when somebody has turned far to the side.
func _nose(who: String) -> Vector3:
	var r: Rig = actors[who]
	var way: Vector3 = (r.global_transform.basis * r.skeleton.get_bone_global_pose(4).basis.z).normalized()
	return _face_of(who) + way * 0.075


func _follow(who: String, down: float) -> void:
	_aim = who
	_aim_down = down


## The eye goes to the one who speaks. The first line shows the whole place; then near, nearer, and over the
## shoulder of the one who listens, so that a long talk never looks at the same picture twice in a row.
var strong := false                      # the next line is the strongest one of its scene
var _wide_at := 1
var _side_was := 0.0
var _kinds: Array[int] = []


func speak(who: String, mood: int, act := "", text := "") -> void:
	near_ = false
	var r: Rig = actors[who]
	r.visible = true
	var before := talker if talker != "" else _heard_by
	if talker != "" and talker != who:
		_heard_by = talker
	talker = who
	# Who sits stays seated until he does something else.
	if act == "" and _acts.get(who, "") == "sit":
		act = "sit"
	if act != _acts.get(who, ""):
		_acts[who] = act
		_act_at[who] = _t
		_put(who, "sit" if act.begins_with("sit") else act)
	# The picture jumps anyway, so the speaker is in his new pose at once and his head is where we look for it.
	Rig.cut()
	_poses[who] = _pose_of(who, r)
	r.apply(_poses[who])
	_carry(who, _poses[who])
	r.face(mood)
	# Whoever listens hears it, each in his own moment.
	_hears.clear()
	for a: String in _slots:
		if a != who and actors[a].visible:
			_hears[a] = [0.45 + 0.22 * ((a.length() * 3 + _shot) % 4), ON_FACES[clampi(mood, 0, 5)][(a.length() + _shot) % 2]]
	_shot += 1
	# Nobody holds his arms up for the whole talk.
	for a: String in _slots:
		if a != who and actors[a].visible and _acts.get(a, "") == "cheer" and _t - float(_act_at.get(a, 0.0)) > 1.5:
			does(a, "")
	_says_at = _t
	_after = []
	_speech.reads(mood, text, _shot)
	_same = _same + 1 if before == who else 0
	var strong_ := strong
	strong = false
	if _shot == 1:
		wide()
		return
	if _shot - _wide_at >= 7 and not strong_ and not act in ["away", "cheer"]:
		# In the middle of a long talk the whole place once more, from another corner. One forgets who stands where.
		if wide(true):
			return
		_wide_at = _shot - 5                          # here somebody hides somebody: later
	var inv := Basis(Vector3.UP, _p.yaw).inverse()
	# The nose is in front of the neck: look at the middle of the face.
	var gaze := r.global_transform.basis * _eyes(who, r)
	gaze.y = 0.0
	var head: Vector3 = inv * (_face_of(who) + gaze.normalized() * 0.055 - _p.at)
	var eye: Vector3 = _p.eye
	var other := _heard_by if _heard_by != who else ""
	# A receiver hides half a face. So the eye goes to the other side of it.
	var bare_: Vector3 = inv * r.global_transform.basis.x if _holds.get(who, "") == "receiver" else Vector3()
	if other == "":
		for a: String in _slots:
			if a != who and actors[a].visible:
				other = a
				break
	if other == "" or not actors.has(other):
		var gap: float = [1.45, 1.05][_shot % 2]
		_framed = who + str(_shot % 2)
		var from_ := (eye + bare_ * 0.75).normalized() * gap + (Vector3(0.12, 0.02, 0) if bare_ == Vector3() else Vector3(0, 0.02, 0))
		_cut(head + from_, head + Vector3(0, -0.10, 0), 36.0, -eye * 0.08)
		return
	var ear: Vector3 = inv * (_face_of(other) - _p.at)
	var way := ear - head
	way.y = 0.0
	way = way.normalized()
	var kind := (_same + (_shot if _same == 0 else 1)) % 3
	if act == "away" or absf(ear.y - head.y) > 0.35:
		kind = 0
	if strong_:
		kind = 1
	elif _kinds.size() >= 2 and _kinds[-1] == kind and _kinds[-2] == kind:
		kind = (kind + 1) % 3 if act != "away" and absf(ear.y - head.y) <= 0.35 else 1 - mini(kind, 1)      # not a third picture of the same size
	if kind == 2:
		# Over the shoulder, if nobody else is in the way.
		# The one who listens is a narrow edge of the picture, never half of it.
		var from := ear + way * 0.55 + eye * 0.60 + Vector3(0, 0.06, 0)
		for k in 8:
			if (head - from).angle_to(ear - from) > 0.275:
				break
			from += eye * 0.10 + way * 0.03
		if (head - from).angle_to(ear - from) > 0.245 and (head - from).angle_to(inv * (_face_of(other) - _p.at) - from) > 0.20 and head.distance_to(from) > 1.30 and _framed != who + "2" and _clear(who, head, from, inv, other):
			_framed = who + "2"
			_kinds.append(2)
			_side_was = 0.0
			_cut(from, head.lerp(ear, 0.04) + Vector3(0, -0.12, 0), 31.0, (head - from).normalized() * 0.06)
			_follow(who, 0.12)
			_step_out(who, inv, [other])
			return
		kind = 0
	if act == "cheer":
		# He jumps: give him room.
		_cut(head + eye * 2.6 + Vector3(0, -0.15, 0), head + Vector3(0, -0.20, 0), 40.0, -eye * 0.10)
		_follow(who, 0.22)
		return
	# Never the same picture twice in a row. Who goes on talking comes nearer.
	if _framed == who + str(kind) and not strong_:
		kind = 1 - kind
	_framed = who + str(kind)
	_kinds.append(kind)
	# In the wider picture one sees his hands, too.
	var near := (2.05 if kind == 0 else 1.30) * (0.87 if _same >= 2 else 1.0)
	if strong_:
		near = 1.02                                 # the strongest sentence: only the face, and the eye comes slowly nearer
	var side := eye
	# Whoever turns his back to the usual side of the eye is seen from where he looks to, not as a profile.
	var turned := (inv * gaze).normalized().dot(eye)
	var best := -1.0
	var from_near := near
	var looks := (inv * gaze).normalized()
	var faces_ := 0.0                         # to which side of the screen he looks: -1 left, 1 right
	var talks_back: bool = before != "" and before != who and before == other and _side_was != 0.0
	for shorter: float in [1.0, 0.76, 0.58, 0.46]:
		var open_ := 0.0
		for lean: float in [lerpf(1.7, 0.50, smoothstep(0.0, 0.75, turned)), 0.50, 0.15, -0.35, 1.0, -0.8, 1.4, -1.3, 0.75, -0.55]:
			var to := (way * lean + eye).normalized()
			var free := _room(who, head, head + to * from_near * shorter, inv)
			var across_ := looks.dot((-to).cross(Vector3.UP).normalized())
			var off := rad_to_deg(looks.angle_to(to))
			var good := minf(free, 0.37) + 0.45 * minf(0.0, to.dot(bare_) - 0.15)
			# Two who talk look at each other: one to the left, one to the right.
			if talks_back and signf(across_) == -signf(_side_was):
				good += 0.10
			# He looks past the eye, not into it, and not away from it.
			good += 0.08 * smoothstep(5.0, 14.0, off) * (1.0 - smoothstep(48.0, 75.0, off))
			if good > best + 0.01:
				best = good
				open_ = free
				side = to
				near = from_near * shorter
				faces_ = across_
		if open_ >= 0.37:
			break
	if strong_ and near < 0.80:
		near = 0.80
	_side_was = faces_ if absf(faces_) > 0.10 else 0.0
	# More room before the eyes than behind the head.
	var give := (-side).cross(Vector3.UP).normalized() * clampf(faces_ * 1.6, -1.0, 1.0) * near * 0.035
	head += give
	_cut(head + side * near + Vector3(0, 0.02 if head.y < 1.3 else -0.02, 0), head + Vector3(0, -0.14 if near > 1.2 else -0.08, 0), 40.0 if near > 1.6 else 36.0 if near > 1.2 else 33.0, -side * (0.13 if strong_ else 0.09))
	_follow(who, 0.30 if near > 1.6 else 0.14 if near > 1.3 else 0.09)
	_aim_side = give
	_step_out(who, inv)
	if _same == 2:
		_listener_first(other, inv)


## Somebody talks and talks. For a moment we see what his words do to the one who listens, then him again, nearer.
func _listener_first(other: String, inv: Basis) -> void:
	var r: Rig = actors[other]
	var way := r.global_transform.basis * _eyes(other, r)
	way.y = 0.0
	var head: Vector3 = inv * (_face_of(other) + way.normalized() * 0.055 - _p.at)
	var side: Vector3 = ((inv * way).normalized() * 0.6 + _p.eye).normalized()
	if not _clear(other, head, head + side * 1.3, inv):
		return
	_after = [_pos, _look, _fov, _push, _aim, _aim_down, _aim_side]
	_cut(head + side * 1.3 + Vector3(0, 0.01, 0), head + Vector3(0, -0.12, 0), 36.0, -side * 0.05)
	_follow(other, 0.12)


## So many stand here that one is in the way from every side: for this picture he takes a step out of it.
func _step_out(who: String, inv: Basis, but: Array = []) -> void:
	var head: Vector3 = inv * (_face_of(who) - _p.at)
	for a: String in _slots:
		if a == who or a in but or not actors[a].visible:
			continue
		var q: Vector3 = inv * (_face_of(a) - _p.at)
		var on_line := Geometry3D.get_closest_point_to_segment(q, head, _pos)
		if on_line.distance_to(head) > 0.02 and Vector2(q.x - on_line.x, q.z - on_line.z).length() < 0.33:
			actors[a].visible = false
			_stepped.append(a)


## Nobody else stands between the eye and the face.
func _clear(who: String, head: Vector3, from: Vector3, inv: Basis, but := "") -> bool:
	for a: String in _slots:
		if a == who or a == but or not actors[a].visible:
			continue
		var q: Vector3 = inv * (_face_of(a) - _p.at)
		var on_line := Geometry3D.get_closest_point_to_segment(q, head, from)
		if Vector2(q.x - on_line.x, q.z - on_line.z).length() < 0.30:
			return false
	return true


## How far the nearest other person stands from the line between the eye and a face.
func _room(who: String, head: Vector3, from: Vector3, inv: Basis) -> float:
	var least := 9.0
	for a: String in _slots:
		if a == who or not actors[a].visible:
			continue
		var q: Vector3 = inv * (_face_of(a) - _p.at)
		var on_line := Geometry3D.get_closest_point_to_segment(q, head, from)
		if on_line.distance_to(head) > 0.02:                          # somebody behind him doesn't matter
			least = minf(least, Vector2(q.x - on_line.x, q.z - on_line.z).length())
	return least


## How a thing is held: in one hand, in two, like a bat, across like a bat one shows, or over the arm.
const GLASS := Vector3(1.32, 1.45, 1.32)            # a real glass looks out of the hand at both ends
const HOW := {"biscuit_tea": "one", "empty_glass": "one", "spoon_tea": "one", "wiped_glass": "rub", "water": "one", "candle": "one", "orange": "one", "ticket": "one", "lens": "one", "tea": "one", "chalk": "palm", "stone": "palm", "candle_sheet": "both",
	"bottle": "one", "helmet": "two", "redball": "palm", "crate": "two", "banana": "one", "potato": "one", "roll": "palm", "socks": "one", "gloves": "two", "pencil": "one", "notebook": "book", "receiver": "ear", "torch": "one", "pan": "two",
	"box": "two", "letters": "two", "bowls": "two", "bowl": "two", "sewing": "two", "sheet": "two", "paper": "two", "book": "book", "broom": "long", "door": "long", "bat": "long", "bat_show": "across", "shirt_arm": "arm", "cable": "arm"}


## The hands that belong to it. Whoever sits holds it in the same way, only lower.
func _hands_for(p: Pose, how: String, sway: float, sits: bool) -> void:
	var q: Pose
	match how:
		"one", "rub", "both": q = Moves.tea(sway)
		"palm":
			q = Moves.offer(sway)
			q.hand_r = Vector3(-0.150, 1.100, 0.330)
			q.point_r = Vector3(0.20, 0.06, 0.97).normalized()
			q.grip_r = Vector3(-1.0, 0.1, 0.2).normalized()
			p.fist = 0.0
		"two": q = Moves.offer(sway)
		"long": q = Moves.hold_bat(sway)
		"across": q = Moves.show_bat(sway)
		"book": q = Moves.book(sway)
		"ear":
			# The receiver at his right ear, the elbow close to the body, and he bends his head to it.
			q = Moves.stand(sway)
			q.hand_r = Vector3(-0.150, 1.395, 0.075)
			q.point_r = Vector3(0.20, 0.95, 0.10).normalized()
			q.grip_r = Vector3(0.1, 0.0, 1.0).normalized()
			q.elbow_r = Vector3(-0.55, -0.9, 0.35)
			p.chest_turn.z += 0.05
		"arm":
			q = Moves.stand(sway)
			q.hand_l = Vector3(0.085, 1.085, 0.265)
			q.point_l = Vector3(-0.75, 0.05, 0.55).normalized()
			q.elbow_l = Vector3(0.7, -0.8, -0.2)
		_: return
	if how == "both":
		q.hand_l = Vector3(0.155, 1.090, 0.290)
		q.point_l = Vector3(-0.45, 0.10, 0.85).normalized()
		q.elbow_l = Vector3(0.7, -0.8, -0.2)
	if how == "rub":
		var u := _t * 5.0
		q.hand_l = Vector3(-0.060 + 0.016 * cos(u), 1.130 + 0.020 * sin(u), 0.300 + 0.012 * sin(u))
		q.point_l = Vector3(-0.85, 0.10, 0.45).normalized()
		q.elbow_l = Vector3(0.6, -0.9, 0.0)
	var down := Vector3(0, p.hips.y - q.hips.y + 0.10, 0.05) if sits else Vector3()
	for k: String in (["hand_r", "point_r", "grip_r", "elbow_r"] if how in ["one", "palm", "ear"] else ["hand_l", "point_l", "grip_l", "elbow_l"] if how == "arm" else ["hand_l", "point_l", "grip_l", "elbow_l", "hand_r", "point_r", "grip_r", "elbow_r", "bat_at", "bat_down", "bat_face"]):
		var v: Variant = q.get(k)
		p.set(k, v + down if k in ["hand_l", "hand_r", "bat_at"] else v)


## The receiver stays at the ear, wherever he turns his head.
func _to_ear(p: Pose, r: Rig) -> void:
	var h: Basis = r._g[4]
	p.point_r = (h * Vector3(0.20, 0.90, -0.36)).normalized()
	p.grip_r = (h * Vector3(0.35, 0.0, 0.94)).normalized()
	var palm := r.head_at + h * Vector3(-0.112, -0.090, 0.012)
	var wrist := palm - p.point_r * 0.11247
	var k := (r.upper + r.fore) / 0.4967                           # see Rig.fit
	p.hand_r = Vector3(wrist.x / k, 1.347 + (wrist.y - r.rest[5].y) / k, wrist.z / k)


## What somebody holds moves with his hands.
func _carry(who: String, p: Pose) -> void:
	var act: String = _acts.get(who, "")
	var kind: String = {"book": "book", "bat": "bat", "show": "bat", "tea": "tea", "letters": "letters"}.get(act, "")
	var held: String = _holds.get(who, "")
	if held != "" and (kind == "" or act == "show" and held in ["broom", "door"]) and act in ["", "sit", "show"]:
		kind = held.trim_suffix("_show")
	var m: MeshInstance3D = _props.get(who, null)
	if kind == "":
		if m != null:
			m.visible = false
		return
	if m == null:
		m = MeshInstance3D.new()
		m.material_override = Things.material()
		actors[who].add_child(m)
		_props[who] = m
	if m.get_meta("kind", "") != kind:
		m.set_meta("kind", kind)
		if kind in Props.BIG:
			var big_ := Props.big(kind)
			m.mesh = big_.mesh
			m.material_override = big_.material_override
			big_.free()
		else:
			m.mesh = Props.thing(kind.trim_suffix("_sheet"))
			m.material_override = Props.material(kind.trim_suffix("_sheet"))
		for c in m.get_children():
			c.queue_free()
		if kind.begins_with("candle"):
			_flame(m)
		if kind == "candle_sheet":
			var letter := MeshInstance3D.new()
			letter.name = "letter"
			letter.mesh = Props.thing("sheet")
			letter.material_override = Props.material("sheet")
			m.add_child(letter)
	m.visible = true
	var r: Rig = actors[who]
	var how: String = HOW.get(kind, "one")
	if act == "tea" or act == "letters":
		how = "one" if act == "tea" else "two"
	match kind:
		"bat", "broom", "door":
			var y := -p.bat_down.normalized()
			var z := (p.bat_face - y * p.bat_face.dot(y)).normalized()
			m.transform = Transform3D(Basis(y.cross(z), y, z), p.bat_at + y * 0.055)
		"tea":
			m.transform = Transform3D(Basis().scaled(GLASS), r.holds(1) + Vector3(0, 0.030, 0))
		"crate":
			m.transform = Transform3D(Basis(), (r.holds(0) + r.holds(1)) * 0.5 + Vector3(0, -0.035, 0.135))
		"helmet":
			m.transform = Transform3D(Basis(Vector3.RIGHT, 0.25), (r.holds(0) + r.holds(1)) * 0.5 + Vector3(0, 0.120, 0.055))
		"gloves":
			m.transform = Transform3D(Basis(Vector3.RIGHT, 0.55), (r.holds(0) + r.holds(1)) * 0.5 + Vector3(0, 0.050, 0.020))
		"pan":
			m.transform = Transform3D(Basis(Vector3.UP, 0.4), (r.holds(0) + r.holds(1)) * 0.5 + Vector3(0, 0.045, 0.045))
		"redball", "roll":
			m.transform = Transform3D(Basis(Vector3(0, 0, 1), 0.5), r.holds(1) + Vector3(0, 0.040, 0.015))
		"receiver":
			m.transform = Transform3D(r._g[4] * Basis(Vector3.RIGHT, -0.42) * Basis(Vector3.UP, PI * 0.5) * Basis(Vector3.RIGHT, -0.12), r.holds(1) + r._g[4] * Vector3(0.012, 0.0, 0.0))
		"bottle":
			m.transform = Transform3D(Basis(), r.holds(1) + Vector3(0, 0.010, 0))
		"torch":
			m.transform = Transform3D(Basis(Vector3.RIGHT, 0.9), r.holds(1))
		"pencil":
			# It is short by now, so it looks out of his fist at the top.
			m.transform = Transform3D(Basis(Vector3(0, 0, 1), -0.30 + 0.25 * sin(_t * 2.1)) * Basis().scaled(Vector3(1.7, 1.45, 1.7)), r.holds(1) + Vector3(0.0, 0.052, 0.012))
		"notebook":
			m.transform = Transform3D(Basis(Vector3.RIGHT, 0.55), r.holds(0) + Vector3(-0.03, 0.020, 0.045))
		"book":
			m.transform = Transform3D(Basis(Vector3.RIGHT, -0.42), r.holds(0) + Vector3(-0.02, 0.040, 0.02))
		"letters":
			m.transform = Transform3D(Basis(Vector3.RIGHT, 0.30), (r.holds(0) + r.holds(1)) * 0.5 + Vector3(0, 0.028, 0.0))
		"box":
			# It is tilted a little to hear what is inside.
			m.transform = Transform3D(Basis(Vector3(0, 0, 1), 0.10 * sin(_t * 1.7)), (r.holds(0) + r.holds(1)) * 0.5 + Vector3(0, 0.085, 0.045))
		"sheet", "paper":
			var shake := 0.012 * sin(_t * 31.0) * (1.0 if who in ["coach", "father"] else 0.0)
			m.transform = Transform3D(Basis(Vector3.RIGHT, 0.55 + shake), (r.holds(0) + r.holds(1)) * 0.5 + Vector3(0, 0.034, 0.010))
		"chalk", "stone":
			m.transform = Transform3D(Basis(), r.holds(1) + Vector3(0, 0.012, 0.015))
		"bowls", "bowl", "sewing":
			m.transform = Transform3D(Basis(), (r.holds(0) + r.holds(1)) * 0.5 + Vector3(0, 0.040, 0.0))
		"shirt_arm", "cable":
			m.transform = Transform3D(Basis(Vector3.UP, 0.15), r.holds(0) + (Vector3(0.150, 0.020, -0.060) if kind == "shirt_arm" else Vector3(0.105, 0.0, -0.045)))
		"candle_sheet":
			m.transform = Transform3D(Basis(), r.holds(1))
			(m.get_node("letter") as Node3D).transform = Transform3D(Basis(Vector3.RIGHT, 0.70), r.holds(0) - r.holds(1) + Vector3(-0.02, 0.036, 0.02))
		"empty_glass", "spoon_tea":
			m.transform = Transform3D(Basis(Vector3.UP, _t * (0.9 if kind == "empty_glass" else 3.4)).scaled(GLASS), r.holds(1) + Vector3(0, 0.030, 0))
		"orange":
			m.transform = Transform3D(Basis().scaled(Vector3.ONE * 1.25), r.holds(1) + Vector3(0.0, 0.052, 0.012))
		"ticket":
			m.transform = Transform3D(Basis(Vector3.UP, 0.9 * sin(_t * 1.3)) * Basis(Vector3.RIGHT, PI * 0.42).scaled(Vector3.ONE * 1.3), r.holds(1) + Vector3(0.0, 0.075, 0.010))
		"biscuit_tea", "wiped_glass", "water":
			m.transform = Transform3D(Basis().scaled(GLASS), r.holds(1) + Vector3(0, 0.030, 0))
		_:
			m.transform = Transform3D(Basis(), r.holds(1))


## Somebody does something while nobody speaks.
func does(who: String, act: String) -> void:
	if not actors.has(who) or not _slots.has(who):
		return
	actors[who].visible = true
	_acts[who] = act
	_act_at[who] = _t
	_put(who, "sit" if act.begins_with("sit") else act)
	_poses.erase(who)


## What a word does to the one who hears it: [first way, second way] for each mood of the speaker.
const ON_FACES := [[0, 0], [1, 0], [2, 3], [3, 0], [1, 4], [3, 2]]
var _hears := {}


func _process(dt: float) -> void:
	if not on:
		return
	_t += dt
	_since += dt
	if _film_of != "":
		_play_shot(dt)
		return
	if _after_ != 0:
		_after_match(dt)
		return
	for a: String in _hears.keys():
		if _t - _says_at > float(_hears[a][0]):
			actors[a].face(int(_hears[a][1]))
			_hears.erase(a)
	_things_live(dt)
	for w: String in _near_ones:
		var nq := Moves.stand(sin(_t * 1.1), 1)
		_hands_for(nq, HOW.get(_holds.get(w, ""), ""), sin(_t), false)
		var nr: Rig = _near_ones[w]
		nq.look = nr.to_local(world(Vector3(0, 1.4, 0.2))) if fmod(_t, 7.0) < 4.0 else Vector3(0.0, 0.9, 0.7)
		nr.apply(nr.fit(nq))
		if _holds.has(w):
			actors[w] = nr
			_carry(w, nq)
			actors.erase(w)
	for w: String in _far_ones:
		var q: Array = _far_ones[w]
		var far: Rig = actors[w]
		far.visible = _framed == "far"
		if far.visible:
			far.position = Vector3(q[1], 0, q[2])
			far.rotation.y = q[4]
			var fp := Moves.hold_bat(sin(_t)) if q[3] == "long" else Moves.cheer(fmod(_t * 0.4, 1.0)) if q[3] == "cheer" else Moves.stand(sin(_t * 1.3), 1)
			far.apply(far.fit(fp))
			_carry(w, fp)
	if _dark:
		# The power is gone: no window and no lamp is lit. One candle. Its light breathes.
		var c := _set.get_node_or_null("candle") as Node3D if _set != null else null
		if c != null:
			Hours.lamp(c.global_position + Vector3(0, 0.42, 0), Vector3(3.6, 1.9, 0.62) * (1.0 + 0.06 * sin(_t * 11.0) + 0.05 * sin(_t * 23.0)))
	for a: String in actors:
		var r: Rig = actors[a]
		if not r.visible:
			continue
		r.talk = a == talker and not quiet_mouth
		if _is_home:
			_at_home(r, dt)
			continue
		var goal := _pose_of(a, r)
		# People move into a new gesture, they never jump.
		var now: Pose = _poses.get(a, null)
		if now == null:
			_poses[a] = goal
			now = goal
		else:
			var p := Pose.new()
			p.mix(now, goal, 1.0 - exp(-dt * 6.0))
			_poses[a] = p
			now = p
		r.apply(now)
		_carry(a, now)
	for i in over.view.watchers.size():
		if (Engine.get_process_frames() + i) % 4 == 0:
			over.view.watchers[i].apply(Moves.stand(sin(_t + i), (i * 3 + 1) % 4))
	var drift := Vector3(sin(_t * 0.23) * 0.05, sin(_t * 0.31) * 0.015, 0) + _push * minf(_since / 3.0, 1.6)
	if _after.size() > 0 and _since > 1.15:
		var q := _after
		_after = []
		_cut(q[0], q[1], q[2], q[3])
		_follow(q[4], q[5])
		_aim_side = q[6]
		_step_out(q[4], Basis(Vector3.UP, _p.yaw).inverse())
	if _aim != "":
		var at: Vector3 = Basis(Vector3.UP, _p.yaw).inverse() * (_nose(_aim) - _p.at) + Vector3(0, -_aim_down, 0) + _aim_side
		_look = at if _since < 0.20 else _look.lerp(at, 1.0 - exp(-dt * 2.5))
	var at_ := _pos + drift
	if _p.has("room"):
		at_ = at_.clamp((_p.room as AABB).position, (_p.room as AABB).end)
		if _p.has("racks") and at_.y > 1.56:
			at_.x = clampf(at_.x, -float(_p.racks), float(_p.racks))        # the bags hang there
	over.cam.position = world(at_)
	over.cam.fov = _fov
	over.cam.look_at(world(_look))


## Flames flicker, and the goat goes its own way: in, a look at everybody, and out again.
func _things_live(dt: float) -> void:
	var f := 1.0 + 0.10 * sin(_t * 13.0) + 0.06 * sin(_t * 29.0)
	for m: Node in (_set.get_children() if _set != null else []) + _props.values():
		var fl := m.get_node_or_null("flame") as Node3D
		if fl != null:
			fl.scale = Vector3(1.0 / f, f * 1.1, 1.0 / f)
			fl.rotation.z = 0.10 * sin(_t * 7.0)
	if _goat == null or not _goat.visible:
		return
	var u: float = _t - float(_goat.get_meta("since", _t))
	var home: Vector3 = _goat.get_meta("home")
	# 2.4 m in, 2 s of looking, and on.
	var way := 0.9 * minf(u, 2.6) + 0.9 * maxf(0.0, u - 4.8)
	var goes := u < 2.6 or u > 4.8
	# One step is 0.44 m long, so the feet do not slide. Front left goes with back right.
	var turn := way / 0.44 * TAU
	var soft := 1.0 - exp(-dt * 12.0)
	_goat.position = home + _goat.basis.z.normalized() * way + Vector3(0, 0.006 * absf(sin(turn)) if goes else 0.0, 0)
	for i in 4:
		var leg := _goat.get_node("leg%d" % i) as Node3D
		var a := turn + PI * float(i in [1, 2])
		var shin := leg.get_node("shin") as Node3D
		leg.rotation.x = lerpf(leg.rotation.x, -0.30 * sin(a) if goes else 0.0, soft)
		shin.rotation.x = lerpf(shin.rotation.x, 0.75 * maxf(0.0, cos(a)) if goes else 0.0, soft)
	# The head nods with the steps. When it stands it chews, and looks at one and then at the other.
	var head := _goat.get_node("head") as Node3D
	var look := 0.0 if goes else (0.75 if fmod(u, 2.4) < 1.2 else -0.35)
	head.rotation.y = lerpf(head.rotation.y, look, 1.0 - exp(-dt * 7.0))
	head.rotation.x = lerpf(head.rotation.x, 0.10 + (0.05 * sin(turn * 2.0) if goes else 0.02 * sin(_t * 9.0)), soft)
	head.rotation.z = lerpf(head.rotation.z, 0.0 if goes else 0.05 * sin(_t * 4.5), soft)
	if way > 7.5:
		_goat.visible = false


## How each of them stands when there is nothing to do.
const WAYS := {"omi": 3, "tej": 1, "kanta": 5, "neel": 2, "you": 1, "rafi": 2, "bablu": 0, "sister": 3, "mother": 3, "father": 2, "coach": 2, "sunny": 1, "uncle": 0}


var _ways := {}


## No two people of a scene stand alike. The one who speaks has his weight on one leg and his hands free, so nobody who listens stands so.
func _different() -> void:
	_ways.clear()
	var used := []
	for a: String in _slots:
		var w: int = WAYS.get(a, 1 + a.length() % 3)
		var tries := 0
		while (w == 0 or used.has(w)) and tries < 6:
			w = 1 + (w + (2 if tries == 0 else 1)) % 5
			tries += 1
		used.append(w)
		_ways[a] = w


func _stands(way: int, sway: float) -> Pose:
	match way:
		4: return Moves.crossed(sway)
		5: return Moves.on_hips(sway)
	return Moves.stand(sway, way)


func _pose_of(a: String, r: Rig) -> Pose:
	var act: String = _acts.get(a, "")
	var sway := sin(_t * 1.1 + a.length())
	var p := _stands(int(_ways.get(a, WAYS.get(a, a.length() % 4))) if a != talker else 0, sway)
	match act:
		"sit": p = Moves.sit(sway)
		"crossed": p = Moves.crossed(sway)
		"hips": p = Moves.on_hips(sway)
		"fist":
			p = Moves.stand(sway)
			p.fist = 1.0                         # he holds on to nothing, very hard
			p.hand_r = Vector3(-0.27, 0.98, 0.20)
			p.elbow_r = Vector3(-0.8, -0.2, -0.8)
		"cheer": p = Moves.cheer(fmod((_t - _act_at[a]) * 0.95, 1.0)) if _t - _act_at[a] < 2.4 else Moves.on_hips(sway)
		"point": p = Moves.point(sway, clampf((_t - _act_at[a]) * 0.5, 0.0, 1.0))
		"book": p = Moves.book(sway)
		"bat": p = Moves.show_bat(sway)
		"show": p = Moves.hold_bat(sway)
		"tea": p = Moves.tea(sway)
		"letters": p = Moves.offer(sway)
		"shake":
			# Two right hands meet in the middle, go down once and up again.
			var other := "you" if a != "you" else _heard_by if _acts.get(_heard_by, "") == "shake" else ""
			for b: String in _acts:
				if b != a and _acts[b] == "shake":
					other = b
			if actors.has(other):
				var u := clampf((_t - float(_act_at.get(a, _t))) / 0.9, 0.0, 1.0)
				var there: Vector3 = (r.global_position + (actors[other] as Rig).global_position) * 0.5 + Vector3(0, 1.02 - 0.07 * sin(u * TAU) * (1.0 - u), 0)
				var to := r.to_local(there)
				var flat := Vector3(to.x, 0, to.z).normalized()
				p.chest_turn += Vector3(0.10, atan2(flat.x, flat.z) * 0.6 + 0.35, 0.0)
				p.hips += flat * 0.05
				p.point_r = (flat + Vector3(0, 0.08, 0)).normalized()
				p.grip_r = Vector3.UP
				p.hand_r = to - p.point_r * 0.075 + flat.cross(Vector3.UP) * 0.012
				p.elbow_r = Vector3(-0.6, -0.9, -0.2)
		"sit_wipe":
			p = Moves.sit(sway)
			var q := Moves.wipe(minf(1.0, _t - float(_act_at.get(a, _t))), sway)
			var by := Vector3(0, p.hips.y - q.hips.y - 0.02, 0.07)
			for k: String in ["hand_r", "point_r", "grip_r", "elbow_r"]:
				p.set(k, (q.get(k) as Vector3) + (by if k == "hand_r" else Vector3()))
			p.chest_turn.x += 0.12
		"sit_wave":
			# To everybody who gets smaller behind a window.
			p = Moves.sit(sway)
			var up := smoothstep(0.0, 0.5, _t - float(_act_at.get(a, _t)))
			var there := Vector3(-0.27 + 0.085 * sin(_t * 8.5), p.hips.y + 0.70, 0.20)
			p.hand_r = p.hand_r.lerp(there, up)
			p.point_r = p.point_r.lerp(Vector3(0.30 * sin(_t * 8.5), 0.95, 0.10), up).normalized()
			p.grip_r = p.grip_r.lerp(Vector3(0.0, 0.1, 1.0), up).normalized()
			p.elbow_r = Vector3(-0.8, -0.6, 0.0)
			p.fist = 0.0
			p.chest_turn += Vector3(0.05, 0.0, 0.05 * sin(_t * 4.2))
		"ribs":
			# One hand on his side, and he stands a little crooked.
			p = Moves.stand(sway)
			p.hand_r = Vector3(0.060, 1.105, 0.175)
			p.point_r = Vector3(0.90, 0.05, 0.15).normalized()
			p.elbow_r = Vector3(-0.85, -0.45, 0.15)
			p.chest_turn += Vector3(0.10, 0.0, -0.09)
		"tie":
			# Down on one knee, both hands at the left shoe.
			p = Moves.tie_shoe(_t)
		"wipe": p = Moves.wipe(_t - float(_act_at.get(a, _t)), sway)
		"away": p.chest_turn.y += 0.55
		_:
			if a == talker and _speech.says > 0:
				p = _speech.pose(_t - _says_at, sway)
			if a == talker:
				p.chest_turn.y += 0.05 * sin(_t * 1.3)
				p.chest_turn.x += 0.02 * sin(_t * 2.7)
			else:
				# Whoever listens moves his weight from time to time, and nods.
				var w := smoothstep(-0.35, 0.35, sin(_t * 0.42 + a.length() * 1.7)) - 0.5
				p.hips.x += 0.030 * w
				p.chest_turn.z += 0.030 * w
	var held: String = _holds.get(a, "")
	if held != "" and act == "" and HOW.get(held, "one") in ["one", "palm", "arm"] and int(_ways.get(a, 0)) > 3:
		p = _stands(0, sway)                    # crossed arms and a glass do not go together
	if held != "" and act in ["", "sit"]:
		_hands_for(p, HOW.get(held, "one"), sway, act == "sit")
		if HOW.get(held, "one") == "ear" and act != "sit":
			_to_ear(p, r)
	if not act.begins_with("sit"):
		r.fit(p)
	if act == "away":
		p.look = Vector3(2.4, 1.1, 1.2)
	elif act == "tie" and _t - float(_act_at.get(a, _t)) < 2.6:
		p.look = Vector3(0.10, 0.10, 0.40)
	elif act != "cheer":
		p.look = _eyes(a, r)
		if a != talker and talker != "":
			var nod := _t - _says_at - 1.1 - 0.35 * (a.length() % 3)
			if nod > 0.0 and nod < 0.8 and (_shot + a.length()) % 2 == 0:
				p.look.y -= 0.16 * p.look.length() * absf(sin(nod / 0.8 * TAU))
	if a == talker:
		_speech.accent(p, _t - _says_at)
	return p


## Listeners look at the one who speaks, the speaker at the others.
func _eyes(a: String, r: Rig) -> Vector3:
	var m: Array = _p.middle
	var at := world(Vector3(m[0], 1.45, m[1]))
	if a != talker and actors.has(talker):
		at = _face_of(talker)
	else:
		for b: String in actors:
			if b != a and actors[b].visible:
				at = _face_of(b)
		# He speaks to them, but we may see his face.
		if a == talker:
			at = at.lerp(over.cam.global_position, 0.45)
	return r.to_local(at)


func _face_of(a: String) -> Vector3:
	var r: Rig = actors[a]
	return r.global_transform * (r.head_at if r.head_at.y > 0.2 else Vector3(0, 1.48, 0))


## One hand on the bat, its toe on the ground.
func _lean(sway: float) -> Pose:
	var p := Moves.stand(sway)
	p.hips.x = 0.03 + 0.008 * sway
	p.hips_turn = Vector3(0, 0, -0.03)
	p.look = (actors["you"] as Rig).to_local(over.cam.global_position)
	var top := Vector3(-0.36, 0.875, 0.22)
	var up := Vector3(-0.05, 1.0, -0.07).normalized()
	p.grip_r = up
	p.point_r = Vector3(-0.15, -0.15, 1.0)
	p.hand_r = Rig.wrist_for(top - up * 0.07, p.point_r.normalized(), up, 1)
	p.elbow_r = Vector3(-1.0, -0.1, -0.7)
	p.hand_l = Vector3(0.235, 0.98, 0.07)
	p.elbow_l = Vector3(1.0, 0.0, -0.35)
	var x := up.cross(Vector3(0.2, 0, 1)).normalized()
	_bat.transform = Transform3D(Basis(x, up, x.cross(up)), top)
	return p
