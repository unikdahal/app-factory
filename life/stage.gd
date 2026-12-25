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
		"sit": [[1.2, 1.78], [2.1, 1.78], [-1.5, 2.38]], "seat": 0.45, "wide": [Vector3(0.9, 1.62, 6.3), Vector3(-0.15, 1.02, 1.4), 40.0], "lamp": Vector3(0.55, 2.1, 2.5)},
	"home": {"at": Vector3(9.2, 0, -38.5), "yaw": -0.22, "eye": Vector3(0, 0, 1),
		"stand": [[-0.52, 1.30], [0.52, 1.42], [-1.25, 1.75], [1.25, 1.75], [0.0, 0.70]], "middle": [0.0, 1.55],
		"sit": [[-1.6, 0.6], [-2.3, 0.6]], "seat": 0.45, "wide": [Vector3(-1.1, 1.55, 5.9), Vector3(0.0, 1.0, 0.9), 38.0], "lamp": Vector3(0.7, 2.4, 2.3)},
	"wall": {"at": Vector3(-13.9, 0, -34.9), "yaw": 0.12, "eye": Vector3(0, 0, 1),
		"stand": [[-0.52, 1.10], [0.54, 1.20], [1.30, 0.90], [-1.30, 1.10], [0.0, 0.60]], "middle": [0.0, 1.25],
		"sit": [[-0.40, 0.06], [0.45, 0.06], [1.2, 0.06]], "seat": 1.17, "wide": [Vector3(1.3, 1.55, 5.3), Vector3(0.0, 1.02, 0.8), 42.0], "lamp": Vector3(0.8, 2.6, 2.4)},
}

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
var _bat: MeshInstance3D
var _poses := {}
var _props := {}            # who -> the thing in his hands
var _is_home := false
var _says_at := 0.0
var _speech := Speech.new()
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
		if not actors.has(w):
			actors[w] = Cast.make(w)
			add_child(actors[w])
		actors[w].visible = true
	for w in v.watchers + v.guests:
		# Nobody stands in the background of a scene as his own double.
		w.visible = not w.who in who and over.step_down < 2


func leave() -> void:
	on = false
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
		w.visible = over.step_down < 2
	v.ball.visible = true
	v.ball_shadow.visible = true
	Hours.lamp(Vector3(0, 3, 0))
	Hours.film(false)
	over.view.life.scene("", Hours.now)
	over.paused = false
	over._settle_camera(1.0)


func light(hour: String) -> void:
	Hours.set_to(hour)
	over.view.life.scene(place, hour)
	var dark: float = {"night": 1.0, "dusk": 0.55}.get(hour, 0.0)
	Hours.lamp(world(_p.lamp), Vector3(5.6, 3.3, 1.35) * dark)
	# Under an awning and beside a wall less light comes from the sky than on the open ground.
	Sounds.room({"shop": 1.0, "home": 0.8}.get(place, 0.0))
	Hours.film(true, {"shop": 4.2, "wall": 3.2, "home": 3.8, "pitch": 2.7, "roof": 1.9}.get(place, 2.5) * (1.0 if dark < 0.5 else 0.72))
	# Faces near the eye: in full sun they must not turn to paper, at night they must not drown.
	var k := lerpf(0.86, 1.14, clampf(dark * 1.6, 0.0, 1.0))
	for a: String in actors:
		actors[a].material.set_shader_parameter("tone", Vector3(k, k * 0.985, k * 0.97))
		actors[a].material.set_shader_parameter("card", 0.165 if dark < 0.5 else 0.140)


## The player alone, leaning on the bat, looking at you. The hour is the one of the next match.
func portrait(hour := "day") -> void:
	place = "pitch"
	_p = PLACES.pitch
	enter(["you"])
	_is_home = true
	talker = ""
	light(hour)
	var r: Rig = actors["you"]
	r.position = _p.at
	r.rotation.y = 2.55
	r.face(1)
	_need_bat(r)
	fresh_bat()
	_bat.visible = true
	_pos = Vector3(-0.35, 1.14, -4.25)
	_look = Vector3(0.05, 1.06, 0)              # he stands higher in the picture: the card below hides neither his legs nor the bat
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
	enter(["you", "bablu"])
	_acts.clear()
	_slots = {"you": 0, "bablu": 1}
	talker = ""
	_after_ = 1 if won else -1
	light(Hours.now)
	var y: Rig = actors["you"]
	var b: Rig = actors["bablu"]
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
	var b: Rig = actors["bablu"]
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
	var tall := clampf(0.66 / maxf(free.y - free.x, 0.12), 2.0, 3.6)
	var mid := 1.90 - (0.5 - free.x) * tall
	over.cam.position = _p.at + Vector3(0.05 * sin(_t * 0.4), 1.30, -3.6)
	over.cam.fov = 2.0 * rad_to_deg(atan(tall * 0.5 / 3.6))
	over.cam.look_at(_p.at + Vector3(0, mid, 0))


var free := Vector2(0.12, 0.34)            # which part of the picture is free for them


# ---- one shot from the book, on the real ground

var _film_of := ""
var _swing: Swing
var _film_t := 0.0
var _film_ball := Vector3()
var _round := 0.0
const WHERE := {"helicopter": 0.14, "sweep": 0.35, "slog_sweep": 0.35, "reverse_sweep": 0.35, "hook": 1.15, "pull": 1.0, "upper_cut": 1.15, "cut": 0.85, "back_punch": 0.85, "slash": 0.75}


func show_shot(name_: String) -> void:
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
func set_scene(where: String, hour: String, who: Array, acts := {}, late := []) -> void:
	place = where if PLACES.has(where) else "pitch"
	_p = PLACES[place]
	_is_home = false
	enter(who)
	if _bat != null:
		_bat.visible = false
	light(hour)
	_acts.clear()
	_act_at.clear()
	_poses.clear()
	_slots.clear()
	_heard_by = ""
	_same = 0
	talker = ""
	_shot = 0
	_framed = ""
	_after = []
	for i in who.size():
		_slots[who[i]] = i % 5
		var act: String = acts.get(who[i], "")
		if act != "":
			_acts[who[i]] = act
			_act_at[who[i]] = _t
		_put(who[i], act)
		# Some people come later. Until they say something, nobody sees them.
		actors[who[i]].visible = not who[i] in late
	wide()


func _put(who: String, act: String) -> void:
	var r: Rig = actors[who]
	var i: int = _slots[who]
	var seats: Array = _p.sit
	if act == "sit" and not seats.is_empty():
		var q: Array = seats[i % seats.size()]
		r.position = world(Vector3(q[0], _p.seat, q[1]))
		r.rotation.y = _p.yaw
		return
	var s: Array = _p.stand[i]
	r.position = world(Vector3(s[0], 0, s[1]))
	var m: Array = _p.middle
	var d := world(Vector3(m[0], 0, m[1])) - r.position
	var open_ := Basis(Vector3.UP, _p.yaw) * _p.eye as Vector3
	d = open_ if _slots.size() == 1 or d.length() < 0.2 else d.normalized() * 0.80 + open_ * 0.75
	r.rotation.y = atan2(d.x, d.z)


## The whole place, as wide as it must be for everybody to be in the picture.
func wide() -> void:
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
	for step: float in [0.0, 0.5, -0.5, 0.9, -0.9, 1.4, -1.4, 1.9, -1.9]:
		var eye := from + across * step
		var free := true
		for f in faces:
			for g in faces:
				if f == g:
					continue
				var q := Geometry3D.get_closest_point_to_segment(g, eye, f)
				if q.distance_to(f) > 0.2 and Vector2(q.x - g.x, q.z - g.z).length() < 0.21 and absf(q.y - g.y) < 0.24:
					free = false
		if free:
			from = eye
			break
	_cut(from, look, fov, way * 0.09)


func _cut(pos: Vector3, look: Vector3, fov: float, push := Vector3()) -> void:
	_pos = pos
	_look = look
	_fov = fov
	_push = push
	_since = 0.0
	_aim = ""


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
func speak(who: String, mood: int, act := "", text := "") -> void:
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
		_put(who, act)
	# The picture jumps anyway, so the speaker is in his new pose at once and his head is where we look for it.
	_poses[who] = _pose_of(who, r)
	r.apply(_poses[who])
	_carry(who, _poses[who])
	r.face(mood)
	_shot += 1
	_says_at = _t
	_after = []
	_speech.reads(mood, text, _shot)
	_same = _same + 1 if before == who else 0
	if _shot == 1:
		wide()
		return
	var inv := Basis(Vector3.UP, _p.yaw).inverse()
	# The nose is in front of the neck: look at the middle of the face.
	var gaze := r.global_transform.basis * _eyes(who, r)
	gaze.y = 0.0
	var head: Vector3 = inv * (_face_of(who) + gaze.normalized() * 0.055 - _p.at)
	var eye: Vector3 = _p.eye
	var other := _heard_by if _heard_by != who else ""
	if other == "":
		for a: String in _slots:
			if a != who and actors[a].visible:
				other = a
				break
	if other == "" or not actors.has(other):
		var gap: float = [1.45, 1.05][_shot % 2]
		_framed = who + str(_shot % 2)
		_cut(head + eye * gap + Vector3(0.12, 0.02, 0), head + Vector3(0, -0.10, 0), 36.0, -eye * 0.08)
		return
	var ear: Vector3 = inv * (_face_of(other) - _p.at)
	var way := ear - head
	way.y = 0.0
	way = way.normalized()
	var kind := (_same + (_shot if _same == 0 else 1)) % 3
	if act == "away" or absf(ear.y - head.y) > 0.35:
		kind = 0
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
			_cut(from, head.lerp(ear, 0.04) + Vector3(0, -0.12, 0), 31.0, (head - from).normalized() * 0.06)
			_follow(who, 0.12)
			return
		kind = 0
	if act == "cheer":
		# He jumps: give him room.
		_cut(head + eye * 2.6 + Vector3(0, -0.15, 0), head + Vector3(0, -0.20, 0), 40.0, -eye * 0.10)
		_follow(who, 0.22)
		return
	# Never the same picture twice in a row. Who goes on talking comes nearer.
	if _framed == who + str(kind):
		kind = 1 - kind
	_framed = who + str(kind)
	# In the wider picture one sees his hands, too.
	var near := (2.05 if kind == 0 else 1.30) * (0.87 if _same >= 2 else 1.0)
	var side := eye
	# Whoever turns his back to the usual side of the eye is seen from where he looks to, not as a profile.
	var turned := (inv * gaze).normalized().dot(eye)
	var best := -1.0
	var from_near := near
	for shorter: float in [1.0, 0.76, 0.58, 0.46]:
		for lean: float in [lerpf(1.7, 0.50, smoothstep(0.0, 0.75, turned)), 0.50, 0.15, -0.35, 1.0, -0.8, 1.4, -1.3, 0.75, -0.55]:
			var to := (way * lean + eye).normalized()
			var free := _room(who, head, head + to * from_near * shorter, inv)
			if free > best + 0.02:
				best = free
				side = to
				near = from_near * shorter
			if best >= 0.37:
				break
		if best >= 0.37:
			break
	_cut(head + side * near + Vector3(0, 0.02 if head.y < 1.3 else -0.02, 0), head + Vector3(0, -0.14 if near > 1.2 else -0.08, 0), 40.0 if near > 1.6 else 36.0 if near > 1.2 else 33.0, -side * 0.09)
	_follow(who, 0.30 if near > 1.6 else 0.14 if near > 1.3 else 0.09)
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
	_after = [_pos, _look, _fov, _push, _aim, _aim_down]
	_cut(head + side * 1.3 + Vector3(0, 0.01, 0), head + Vector3(0, -0.12, 0), 36.0, -side * 0.05)
	_follow(other, 0.12)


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


## What somebody holds moves with his hands.
func _carry(who: String, p: Pose) -> void:
	var act: String = _acts.get(who, "")
	var kind: String = {"book": "book", "bat": "bat", "show": "bat", "tea": "tea", "letters": "letters"}.get(act, "")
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
		m.mesh = Things.book() if kind == "book" else Things.tea() if kind == "tea" else Things.letters() if kind == "letters" else Things.bat()
	m.visible = true
	var r: Rig = actors[who]
	match kind:
		"bat":
			var y := -p.bat_down.normalized()
			var z := (p.bat_face - y * p.bat_face.dot(y)).normalized()
			m.transform = Transform3D(Basis(y.cross(z), y, z), p.bat_at + y * 0.055)
		"tea":
			m.transform = Transform3D(Basis(), r.holds(1))
		"book":
			m.transform = Transform3D(Basis(Vector3.RIGHT, -0.42), r.holds(0) + Vector3(-0.02, 0.040, 0.02))
		"letters":
			m.transform = Transform3D(Basis(Vector3.RIGHT, 0.30), (r.holds(0) + r.holds(1)) * 0.5 + Vector3(0, 0.028, 0.0))


func react(who: String, mood: int) -> void:
	if actors.has(who):
		actors[who].face(mood)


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
	if _aim != "":
		var at: Vector3 = Basis(Vector3.UP, _p.yaw).inverse() * (_nose(_aim) - _p.at) + Vector3(0, -_aim_down, 0)
		_look = at if _since < 0.12 else _look.lerp(at, 1.0 - exp(-dt * 2.5))
	over.cam.position = world(_pos + drift)
	over.cam.fov = _fov
	over.cam.look_at(world(_look))


## How each of them stands when there is nothing to do.
const WAYS := {"you": 1, "rafi": 2, "bablu": 0, "sister": 3, "mother": 3, "father": 2, "coach": 2, "sunny": 1, "uncle": 0}


func _pose_of(a: String, r: Rig) -> Pose:
	var act: String = _acts.get(a, "")
	var sway := sin(_t * 1.1 + a.length())
	var p := Moves.stand(sway, WAYS.get(a, a.length() % 4) if a != talker else 0)
	match act:
		"sit": p = Moves.sit(sway)
		"crossed": p = Moves.crossed(sway)
		"hips": p = Moves.on_hips(sway)
		"cheer": p = Moves.cheer(fmod((_t - _act_at[a]) * 0.95, 1.0)) if _t - _act_at[a] < 2.4 else Moves.on_hips(sway)
		"point": p = Moves.point(sway, clampf((_t - _act_at[a]) * 0.5, 0.0, 1.0))
		"book": p = Moves.book(sway)
		"bat": p = Moves.show_bat(sway)
		"show": p = Moves.hold_bat(sway)
		"tea": p = Moves.tea(sway)
		"letters": p = Moves.offer(sway)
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
	if act != "sit":
		r.fit(p)
	if act == "away":
		p.look = Vector3(2.4, 1.1, 1.2)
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
