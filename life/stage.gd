class_name Stage
extends Node3D
## The place away from the pitch where people of the story stand, with a camera of its own hand.

const SPOT := Vector3(3.0, 0, -6.0)
var over: OverPlay
var actors := {}
var talker := ""
var quiet_mouth := false
var _t := 0.0
var _pos := Vector3()
var _look := Vector3()
var _fov := 30.0
var _goal := []
var _mood := {}
var _bat: MeshInstance3D
var on := false


func enter(who: Array) -> void:
	on = true
	over.paused = true
	over.view.ball.visible = false
	over.view.ball_shadow.visible = false
	over.view.show_mark(Vector3(), 0, 0)
	over.view.batter.visible = false
	over.view.bowler.visible = false
	for f in over.view.fielders:
		f.visible = false
	for a: String in actors:
		actors[a].visible = false
	for w: String in who:
		if not actors.has(w):
			actors[w] = Cast.make(w)
			add_child(actors[w])
			actors[w].material.set_shader_parameter("tone", Vector3(1.38, 1.34, 1.30))
		actors[w].visible = true
		_mood[w] = 0


func leave() -> void:
	on = false
	for a: String in actors:
		actors[a].visible = false
	over.view.batter.visible = true
	over.view.bowler.visible = true
	for f in over.view.fielders:
		f.visible = true
	over.view.ball.visible = true
	over.view.ball_shadow.visible = true
	over.paused = false
	over._settle_camera(1.0)


## The player alone, leaning on the bat, looking at you.
func portrait() -> void:
	enter(["you"])
	talker = ""
	var r: Rig = actors["you"]
	r.position = SPOT
	r.rotation.y = 2.55
	r.face(1)
	_mood["you"] = 1
	if _bat == null:
		_bat = MeshInstance3D.new()
		_bat.material_override = Things.material()
		r.add_child(_bat)
	fresh_bat()
	_bat.visible = true
	_goal = [Vector3(-0.35, 1.14, -4.25), Vector3(0.05, 0.97, 0), 40.0]
	_jump()


func fresh_bat() -> void:
	var b := Career.bat()
	if _bat != null:
		_bat.mesh = Things.bat(Color(b.wood), Color(b.tape), Color(b.tape2))


## Two or three people talk. They stand in a loose ring.
func ring(who: Array) -> void:
	enter(who)
	if _bat != null:
		_bat.visible = false
	var places := [Vector3(-0.62, 0, 0.0), Vector3(0.62, 0, 0.10), Vector3(0.05, 0, 0.95)]
	for i in who.size():
		var r: Rig = actors[who[i]]
		r.position = SPOT + places[i % 3]
		var middle := Vector3(0, 0, 0.35 if who.size() > 2 else 0.0) + SPOT
		var d := middle - r.position
		r.rotation.y = atan2(d.x, d.z)


## The eye goes to the one who speaks, over the shoulder of the others.
func speak(who: String, mood: int) -> void:
	talker = who
	_mood[who] = mood
	var r: Rig = actors[who]
	r.face(mood)
	var ahead := Vector3(sin(r.rotation.y), 0, cos(r.rotation.y))
	# The eye stays on the side of the sun, in front of the speaker and beside the listeners.
	var side := Vector3(ahead.z, 0, -ahead.x)
	if side.z > 0.0:
		side = -side
	var head := r.position + Vector3(0, 1.52, 0)
	if r.head_at.y > 0.5:
		head = r.global_transform * r.head_at
	_goal = [head - SPOT + ahead * 0.78 + side * 1.22 + Vector3(0, 0.02, 0), head - SPOT + ahead * 0.06 + Vector3(0, -0.15, 0), 36.0]
	_jump()


func _jump() -> void:
	_pos = _goal[0]
	_look = _goal[1]
	_fov = _goal[2]


func _process(dt: float) -> void:
	if not on:
		return
	_t += dt
	for a: String in actors:
		var r: Rig = actors[a]
		if not r.visible:
			continue
		r.talk = a == talker and not quiet_mouth
		var sway := sin(_t * 1.1 + a.length())
		var p := Moves.stand(sway)
		if _bat != null and _bat.visible and a == "you":
			p = _lean(sway)
		else:
			p.look = _eyes(a, r)
			if a == talker:
				p.hand_r = p.hand_r.lerp(Vector3(-0.16, 1.05 + 0.05 * sin(_t * 3.1), 0.30), 0.55 + 0.25 * sin(_t * 0.9))
				p.chest_turn.y += 0.05 * sin(_t * 1.3)
		r.apply(p)
	for i in over.view.watchers.size():
		if (Engine.get_process_frames() + i) % 4 == 0:
			over.view.watchers[i].apply(Moves.stand(sin(_t + i)))
	var drift := Vector3(sin(_t * 0.23) * 0.07, sin(_t * 0.31) * 0.02, 0)
	over.cam.position = SPOT + _pos + drift
	over.cam.fov = _fov
	over.cam.look_at(SPOT + _look)


## Listeners look at the one who speaks, the speaker at the others.
func _eyes(a: String, r: Rig) -> Vector3:
	var at := SPOT + Vector3(0, 1.45, 0.2)
	if a != talker and actors.has(talker):
		at = actors[talker].position + Vector3(0, 1.48, 0)
	else:
		for b: String in actors:
			if b != a and actors[b].visible:
				at = actors[b].position + Vector3(0, 1.48, 0)
		# He speaks to them, but we may see his face.
		if a == talker:
			at = at.lerp(over.cam.global_position, 0.52)
	return r.to_local(at)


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
	_bat.transform = Transform3D(Basis(up.cross(Vector3(0.2, 0, 1)).normalized(), up, up.cross(Vector3(0.2, 0, 1)).normalized().cross(up)), top)
	return p
