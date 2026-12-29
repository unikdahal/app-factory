class_name Rig
extends Node3D
## One person: a body on 17 bones, posed by hands, feet, hips and chest.
## Arms and legs are solved from where the hands and feet are, so feet stay on the ground
## and hands stay on the bat. Local space: looks along +z, left side is +x.

const NAMES := ["pelvis", "spine", "chest", "neck", "head", "arm_l", "fore_l", "hand_l", "arm_r", "fore_r", "hand_r",
	"leg_l", "shin_l", "foot_l", "leg_r", "shin_r", "foot_r"]
const PARENT := [-1, 0, 1, 2, 3, 17, 5, 6, 18, 8, 9, 0, 11, 12, 0, 14, 15, 2, 2, 5, 8, 13, 16]
## Bones that stand half way inside a joint: shoulders, elbows, knees, hips. With them a joint bends round and keeps its size.
const HALF := 55
const HALF_PARENT := [17, 18, 5, 8, 11, 14, 0, 0, 6, 9, 53, 54]
const HALF_OF := [[17, 53], [18, 54], [5, 6], [8, 9], [11, 12], [14, 15], [0, 11], [0, 14], [6, 19], [9, 20], [53, 5], [54, 8]]
const FINGERS := ["thumb", "index", "middle", "ring", "pinky"]
## All people are made at their natural size, then drawn a little larger, so that legs and poses fit.
const GROW := 1.03
## Hair that is not black, in linear light.
const HAIR := {"omi": Vector3(0.0230, 0.0165, 0.0136), "tej": Vector3(0.0120, 0.0095, 0.0085), "kanta": Vector3(0.1500, 0.1400, 0.1280), "p1": Vector3(0.0420, 0.0270, 0.0170), "p4": Vector3(0.0240, 0.0170, 0.0140), "baker": Vector3(0.0260, 0.0200, 0.0165), "gray": Vector3(0.1450, 0.1400, 0.1350), "bablu": Vector3(0.0213, 0.0161, 0.0136), "neel": Vector3(0.0255, 0.0179, 0.0136), "girl": Vector3(0.0238, 0.0170, 0.0139), "sister": Vector3(0.0221, 0.0161, 0.0136), "sunny": Vector3(0.0195, 0.0153, 0.0133), "grandpa": Vector3(0.4200, 0.4100, 0.4000), "tailor": Vector3(0.0700, 0.0660, 0.0620), "coach": Vector3(0.1500, 0.1450, 0.1400), "father": Vector3(0.0510, 0.0459, 0.0425), "mother": Vector3(0.0374, 0.0272, 0.0238), "uncle": Vector3(0.0281, 0.0255, 0.0241)}
## His own look: how light his skin is, and which colour his hair has. Only "you" may choose it.
const TONES := [Vector3(1.22, 1.20, 1.18), Vector3(1.0, 1.0, 1.0), Vector3(0.80, 0.78, 0.77), Vector3(0.60, 0.57, 0.56), Vector3(0.42, 0.39, 0.38)]
const HAIRS := [Vector3(0.0187, 0.0150, 0.0136), Vector3(0.0450, 0.0240, 0.0130), Vector3(0.0850, 0.0400, 0.0180), Vector3(0.0204, 0.0204, 0.0272)]


func own_look(tone: int, hair_: int) -> void:
	material.set_shader_parameter("tone", TONES[clampi(tone, 0, TONES.size() - 1)])
	(parts["hair"].material_override as ShaderMaterial).set_shader_parameter("colour", HAIRS[clampi(hair_, 0, HAIRS.size() - 1)])


## An open hand at rest: how far the thumb comes over, then three joints for thumb, index, middle, ring and small finger.
const REST := [0.10, 0.05, 0.12, 0.12, 0.14, 0.24, 0.16, 0.19, 0.30, 0.20, 0.23, 0.34, 0.22, 0.27, 0.36, 0.24]
## Where the middle of the handle lies in the hand: from the wrist toward the fingers, and out of the palm.
const HANDLE := Vector2(0.086, 0.034)

static var _skins := {}

var who := ""
var skeleton: Skeleton3D
var parts := {}
var _has_face := false
var shadow: MeshInstance3D
var material: ShaderMaterial
var rest := PackedVector3Array()
var upper := 0.25
var fore := 0.25
var thigh := 0.41
var shin := 0.41
var lift := 0.0
var rise := 0.0
## How far the hands are closed: 0 loose, 1 around a bat.
var fist_l := 0.0
var fist_r := 0.0
## World-free results of the last pose, in the space of this node.
var hand_l := Transform3D()
var hand_r := Transform3D()
var head_at := Vector3()
var _g: Array[Basis] = []
var _r0: Array[Basis] = []
var _palm: Array[Vector3] = [Vector3(), Vector3()]
var _way: Array[Vector3] = [Vector3(), Vector3()]
var _curl := PackedVector3Array()
var _grips := PackedFloat32Array()          # see look/make/grip.gd
var _shapes := {}
var _blink := 2.0
var _eye: ShaderMaterial
var _gaze := Vector2()                 # where the eyes are, seen from the face: to his left, up (radians)
var _gaze_to := Vector2()
var _dart := Vector2()                 # eyes are never quite still
var _dart_t := 0.0
var _face := {}
## Somebody who speaks moves the mouth.
var talk := false
var _say := 0.0
var _collar: Array[Basis] = [Basis(), Basis()]
var _shoulder: Array[Vector3] = [Vector3(), Vector3()]
var _near := true
var _level_head := Basis()
var _spots: Array[MeshInstance3D] = []
var _head_turn := Quaternion()
var _head_ms := -9999.0
var _head_seen := Quaternion()         # how the head was turned in the world a moment ago
var _posed := false
## A body has weight. When a new movement begins far from where the body is, the difference fades out over this time.
const SOFT := 0.24
var soft := SOFT
static var hard_until := -1               # until this frame everybody may jump: the picture is dark
var _last: Pose
var _last_ms := -1.0
var _gap: Pose
var _gap_t := 1.0


## The clothes for cricket: "w" is the white shirt of the school. Whoever has no white clothes of his own plays in what he wears.
var outfit := ""
const TEAMS := {"school": Color(0.105, 0.135, 0.235), "river": Color(0.36, 0.07, 0.09), "hill": Color(0.07, 0.22, 0.13), "station": Color(0.55, 0.27, 0.06), "sun": Color(0.80, 0.74, 0.60)}


## What he wears besides: helmet, pads, gloves, a cap in the colour of his team. Nothing of it touches the pose.
func gear(helmet: bool, pads: bool, gloves: bool, cap := "") -> void:
	for q: Array in [["helmet", helmet], ["pads", pads], ["gloves", gloves], ["cap", cap != "" and not helmet]]:
		var piece: String = q[0]
		if q[1] and not parts.has(piece):
			var path := "res://look/people/%s_%s.res" % [who, piece]
			if not ResourceLoader.exists(path):
				continue
			_part(piece, load(path), Looks.shader("kit"))
		if parts.has(piece):
			parts[piece].visible = q[1]
			if piece == "cap" and q[1]:
				var k: Color = TEAMS.get(cap, TEAMS.school).srgb_to_linear()
				(parts[piece].material_override as ShaderMaterial).set_shader_parameter("team", Vector3(k.r, k.g, k.b))
	# Hair would come through the shell; under a cap it still looks out at the sides.
	parts["hair"].visible = not helmet
	if _hair_whole == null:
		_hair_whole = parts["hair"].mesh
	var under := "res://look/people/%s_under.res" % who
	parts["hair"].mesh = load(under) if cap != "" and not helmet and parts.has("cap") and ResourceLoader.exists(under) else _hair_whole


var _hair_whole: Mesh


## near: the full body with a face that moves. Otherwise a light one for people in the distance.
func setup(name_: String, with_shadow := true, near := true) -> Rig:
	who = name_
	_near = near
	var path := "res://look/people/%s_" % who
	var skin_mesh: ArrayMesh = load(path + ("skin.res" if near or ResourceLoader.exists(path + "skin.res") else "far_skin.res"))
	var names: PackedStringArray = skin_mesh.get_meta("bones")
	for p: Vector3 in skin_mesh.get_meta("rest"):
		rest.append(p * GROW)
	var sole: float = skin_mesh.get_meta("sole") * GROW
	_grips = skin_mesh.get_meta("grip")
	upper = rest[5].distance_to(rest[6])
	fore = rest[6].distance_to(rest[7])
	thigh = rest[11].distance_to(rest[12])
	shin = rest[12].distance_to(rest[13])
	lift = rest[13].y + sole - 0.075
	rise = (thigh + shin + rest[13].y + sole) - 0.9007 + 0.045
	skeleton = Skeleton3D.new()
	for i in names.size():
		skeleton.add_bone(names[i])
	for i in names.size():
		var up := parent_of(i)
		skeleton.set_bone_parent(i, up)
		var at := rest[i] if up < 0 else rest[i] - rest[up]
		skeleton.set_bone_rest(i, Transform3D(Basis(), at))
		skeleton.set_bone_pose_position(i, at)
		_g.append(Basis())
	add_child(skeleton)
	if not _skins.has(who):
		var binds := Skin.new()
		for i in names.size():
			binds.add_bind(i, Transform3D(Basis.from_scale(Vector3.ONE * GROW), -rest[i]))
		_skins[who] = binds
	_measure()
	var tex := func(n: String) -> Texture2D: return load(path + n + ".png")
	material = Looks.shader("skin")
	material.set_shader_parameter("colours", tex.call("skin_c"))
	material.set_shader_parameter("bumps", load("res://look/people/skin_n.png"))
	var far := path + ("" if near else "far_")
	set_process(near)
	_part("skin", skin_mesh if near else load(far + "skin.res"), material)
	if near and ResourceLoader.exists(path + "face.res"):
		_part("face", load(path + "face.res"), material)
	var cloth := Looks.shader("cloth")
	var worn := "res://look/people/%s_%s_" % [who, outfit]
	if outfit == "" or not ResourceLoader.exists(worn + "cloth_c.png"):
		outfit = ""
		worn = path
	cloth.set_shader_parameter("colours", load(worn + "cloth_c.png"))
	cloth.set_shader_parameter("bumps", load(worn + "cloth_n.png"))
	# Only the playable character wears the fitted street jersey.
	if who == "you" and near and outfit == "":
		cloth.set_shader_parameter("street_kit", true)
	_part("cloth", load(worn + ("" if near else "far_") + "cloth.res"), cloth)
	if near:
		_folds = cloth
		cloth.set_shader_parameter("joints", Vector4(rest[11].y, rest[2].y, rest[12].y, absf(rest[12].x)))
		cloth.set_shader_parameter("own", float(who.hash() % 100) * 0.13)
	var eye := Looks.shader("eye")
	eye.set_shader_parameter("colours", tex.call("eye_c"))
	_part("eyes", load(path + "eyes.res"), eye)
	_eye = eye
	var hair := Looks.shader("hair")
	hair.set_shader_parameter("strands", load("res://look/people/hair_c.png"))
	hair.set_shader_parameter("colour", HAIR.get(who, Vector3(0.0110, 0.0088, 0.0080)))
	_part("hair", load(far + "hair.res"), hair)
	_has_face = near
	for i in 2 if near else 1:
		var spot := MeshInstance3D.new()
		var flat := PlaneMesh.new()
		flat.size = Vector2(0.27, 0.46) if near else Vector2(0.66, 0.46)
		spot.mesh = flat
		spot.material_override = Looks.contact()
		spot.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
		add_child(spot)
		_spots.append(spot)
	_cloth = cloth
	if near:
		_wears()
	if with_shadow:
		shadow = _part("shade", load(path + "shade.res"), Looks.shadow_material())
	return self


var _cloth: ShaderMaterial


## Sand on him: the front after he threw himself at a ball, the legs from ball to ball. And sweat.
func dirty(front: float, legs: float, sweat: float) -> void:
	_cloth.set_shader_parameter("dusty", Vector2(front, legs))
	material.set_shader_parameter("wet", sweat)


## One small thing that belongs to nobody else: [bone, colour, half its width, thickness, shift]
const OWN := {
	"you": [10, Color("#B3322B"), 0.0290, 0.0022, Vector3(0, 0, 0)],
	"coach": [7, Color("#3A3F46"), 0.0330, 0.0050, Vector3(0, 0, 0)],
	"father": [7, Color("#8A7440"), 0.0320, 0.0040, Vector3(0, 0, 0)],
	"girl": [7, Color("#F2B63C"), 0.0265, 0.0026, Vector3(0, 0, 0)],
	"mother": [10, Color("#D9A93B"), 0.0285, 0.0030, Vector3(0, 0, 0)],
	"bablu": [7, Color("#2C6E63"), 0.0310, 0.0026, Vector3(0, 0, 0)],
}


func _wears() -> void:
	if not OWN.has(who):
		return
	var o: Array = OWN[who]
	var m := TorusMesh.new()
	var round_ := float(o[2]) * 1.16              # as thick as the wrists are now, see look/make/people/wrists.gd
	m.inner_radius = round_
	m.outer_radius = round_ + float(o[3]) * 2.0
	m.rings = 18
	m.ring_segments = 6
	var at := BoneAttachment3D.new()
	skeleton.add_child(at)
	at.bone_idx = int(o[0])
	var part := MeshInstance3D.new()
	part.mesh = m
	var mat := Things.material()
	mat.set_shader_parameter("colour", Vector3(o[1].r, o[1].g, o[1].b))
	part.material_override = mat
	part.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	# Round the wrist, across the forearm.
	var i := int(o[0])
	var way := (rest[i] - rest[i - 1]).normalized()
	part.transform = Transform3D(Basis(Quaternion(Vector3.UP, way)) * Basis().scaled(Vector3(1.0, 1.6, 0.82)), -way * 0.016)
	at.add_child(part)


static func parent_of(i: int) -> int:
	if i < 23:
		return PARENT[i]
	if i >= HALF:
		return HALF_PARENT[i - HALF]
	if i >= 53:
		return 17 + i - 53
	var k := (i - 23) % 15
	return (7 if i < 38 else 10) if k % 3 == 0 else i - 1


## Directions of the limbs as they were made, so that every turn starts from there.
func _measure() -> void:
	_wide = absf(rest[5].x) * 0.85
	_r0.resize(17)
	for s in 2:
		var a := 5 + s * 3
		var bow := rest[a + 1] - (rest[a] + rest[a + 2]) * 0.5
		if bow.length() < 0.004:
			bow = Vector3(0, 0, -1)
		_r0[a] = _frame(rest[a + 1] - rest[a], bow).inverse()
		_r0[a + 1] = _frame(rest[a + 2] - rest[a + 1], bow).inverse()
		var f := 23 + s * 15
		var way := (rest[f + 6] - rest[a + 2]).normalized()
		var palm := (rest[f + 3] - rest[a + 2]).cross(rest[f + 12] - rest[a + 2]).normalized()
		# Fingers are made a little bent, and they bend to the inside of the hand.
		if ((rest[f + 8] - rest[f + 7]).normalized() - (rest[f + 7] - rest[f + 6]).normalized()).dot(palm) < 0.0:
			palm = -palm
		palm = (palm - way * palm.dot(way)).normalized()
		_way[s] = way
		_palm[s] = palm
		var handle := palm.cross(way) if s == 0 else way.cross(palm)
		_r0[a + 2] = _frame(way, -handle).inverse()
		var l := 11 + s * 3
		_r0[l] = _frame(rest[l + 1] - rest[l], Vector3(0, 0, 1)).inverse()
		_r0[l + 1] = _frame(rest[l + 2] - rest[l + 1], Vector3(0, 0, 1)).inverse()
		for k in 5:
			var d := (rest[f + k * 3 + 1] - rest[f + k * 3]).normalized()
			_curl.append(d.cross(palm).normalized() if k > 0 else (rest[f + 3] - rest[f]).cross(palm).normalized())


func _part(name_: String, mesh: Mesh, mat: Material) -> MeshInstance3D:
	var part := MeshInstance3D.new()
	part.mesh = mesh
	part.skin = _skins[who]
	part.material_override = mat
	part.custom_aabb = AABB(Vector3(-3, -0.2, -3), Vector3(6, 3, 6))
	part.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	skeleton.add_child(part)
	part.skeleton = NodePath("..")
	parts[name_] = part
	return part


## 0 calm, 1 happy, 2 sad, 3 wide eyes, 4 shout, 5 effort
func face(which: int) -> void:
	if speech != null and which == 0:
		which = speech.mood                   # he is still saying it
	const FACES := [{"smile": 0.12}, {"smile": 0.85, "up": 0.25}, {"sad": 0.55, "up": 0.10}, {"up": 0.9, "open": 0.35}, {"open": 1.0, "smile": 0.5}, {"down": 0.8}]
	_face = FACES[which]


var _watch_until := -1


## No idle glances or new blinks during the approach and the downswing.
## Expire automatically when the rig goes back to running or a story.
func watch_ball() -> void:
	_watch_until = Engine.get_process_frames() + 1


## Faces change softly, and everybody blinks.
func _process(dt: float) -> void:
	if not _has_face:
		set_process(false)                    # people in the distance keep one face
		return
	if not is_visible_in_tree():
		return
	var watching := Engine.get_process_frames() <= _watch_until
	if not watching or _blink < 0.0:
		_blink -= dt
	if _blink < -0.16:
		_blink = randf_range(1.6, 5.0)
	# The eyes are quicker than the head: they are there first, and they jump a little all the time.
	_dart_t -= dt
	if _dart_t < 0.0:
		_dart_t = randf_range(0.5, 1.9)
		_dart = Vector2(randf_range(-0.055, 0.055), randf_range(-0.030, 0.030)) * (1.0 if randf() < 0.75 else 1.9)
	var focus := _gaze_to if watching else _gaze_to + _dart
	var gaze := _gaze.move_toward(focus.clamp(Vector2(-0.52, -0.34), Vector2(0.52, 0.30)), dt * 9.0)
	if gaze.distance_to(_gaze) > 0.002:
		_gaze = gaze
		_eye.set_shader_parameter("gaze", _gaze)
	# The upper lid rests on the iris, and it follows the eye down.
	var rest_ := clampf(0.03 + 0.05 * _face.get("smile", 0.0) - 0.50 * _gaze.y - 0.16 * _face.get("up", 0.0), 0.0, 0.42)
	var shut := maxf(rest_, sin(clampf(-_blink / 0.16, 0.0, 1.0) * PI))
	for k: String in ["smile", "open", "up", "down", "sad", "blink"]:
		var to: float = shut if k == "blink" else _face.get(k, 0.0)
		if k == "open" and talk:
			_say += dt
			to = maxf(to * 0.5, 0.06 + 0.42 * absf(sin(_say * 8.7) * sin(_say * 5.1 + 0.6)))
		var now: float = _shapes.get(k, 0.0)
		var next := to if k == "blink" else move_toward(now, to, dt * (9.0 if talk else 5.0))
		if next != now or not _shapes.has(k):
			_shapes[k] = next
			var m: MeshInstance3D = parts.face
			var i := m.find_blend_shape_by_name(k)
			if i >= 0:
				m.set_blend_shape_value(i, next)


## For a cut: from now everybody is at once where he belongs.
static func cut() -> void:
	hard_until = Engine.get_process_frames() + 1


## The pose as this body can reach it from where it is now. A movement may be as fast as it likes, a bowling arm is. But when the
## wanted pose is suddenly another one, the difference is remembered and melts away: nobody jumps and nobody stands still for it.
func soften(p: Pose) -> Pose:
	var now := Clock.ms()
	var dt := clampf((now - _last_ms) / 1000.0, 0.001, 0.12)
	if _last == null or Engine.get_process_frames() <= hard_until or now - _last_ms > 1500.0:
		_gap = null
		_keep(p, p)
		_last_ms = now
		return p
	if _gap != null:
		_gap_t += dt / soft
		if _gap_t >= 1.0:
			_gap = null
	_calm += dt
	var far := 0.0
	var q := p if _gap == null else p.plus(_gap, _fall(_gap_t))
	if careful:
		# A batter: whatever he does, hips, chest and feet have a highest speed. The bat goes its own way.
		dt = minf(dt, 0.034)
		far = maxf(q.hips.distance_to(_last.hips) / (0.030 + 3.2 * dt), q.chest_turn.distance_to(_last.chest_turn) / (0.10 + 7.0 * dt))
		far = maxf(far, maxf(q.foot_l.distance_to(_last.foot_l), q.foot_r.distance_to(_last.foot_r)) / (0.08 + 11.0 * dt))
		far = maxf(far, maxf(q.hand_l.distance_to(_last.hand_l), q.hand_r.distance_to(_last.hand_r)) / (0.12 + 17.0 * dt))
	else:
		# Everybody else: a fast movement goes on as it did a moment ago. A jump does not.
		var k := clampf(dt / 0.0167, 1.0, 2.2)
		var fresh := _calm <= 0.045                 # the step back to the usual speed right after a jump is none of its own
		for n in WATCHED.size():
			var place: Vector3 = p.get(WATCHED[n])
			var was: Vector3 = _goal.get(WATCHED[n])
			var v := (place - was) / dt
			far = maxf(far, (v.length() * 0.5 if fresh else (v - _speed[n]).length()) * dt / (STEPS[n] * k))
			_speed[n] = v
	if far > 1.0:
		_gap = Pose.gap(_last, p)
		_gap_t = 0.0
		_calm = 0.0
		q = _last
	_keep(q, p)
	_last_ms = now
	return q


## Remembers what is shown and what was wanted. Copies, because the line of a movement gives the same pose again and again with
## new places in it.
func _keep(q: Pose, p: Pose) -> void:
	_goal.mix(p, p, 0.0)
	if q != _mine:
		_mine.mix(q, q, 0.0)
	_last = _mine


var _mine := Pose.new()
var _goal := Pose.new()
var _calm := 1.0
var careful := false                      # a batter
var on_bat := false                       # both hands are on a handle, and it is known where
const WATCHED := ["hips", "chest_turn", "hips_turn", "foot_l", "foot_r", "hand_l", "hand_r"]
const STEPS := [0.045, 0.11, 0.13, 0.13, 0.13, 0.095, 0.095]
var _speed: Array[Vector3] = [Vector3(), Vector3(), Vector3(), Vector3(), Vector3(), Vector3(), Vector3()]


## What one sees now.
func shown() -> Pose:
	return _last.copy() if _last != null else Pose.new()


## This pose is meant exactly so, like a bat that meets a ball.
func hold(p: Pose) -> void:
	_keep(p, p)
	_last_ms = Clock.ms()
	_gap = null


static func _fall(t: float) -> float:
	var u := clampf(1.0 - t, 0.0, 1.0)
	return u * u * (3.0 - 2.0 * u)


## The node was put somewhere else, but the body stays where it is.
func node_moved(v: Vector3) -> void:
	if _last != null:
		_mine = _last.shifted(v)
		_last = _mine
		_goal = _goal.shifted(v)
	if _gap != null:
		_gap = null


## Change the rig's forward axis without changing the world pose.
## The elbow, knee and head filters also store directions in rig space.
func rebase_yaw(target: float) -> Pose:
	var yaw := angle_difference(target, rotation.y)
	var pose := shown().turned(yaw)
	var delta := Basis(Vector3.UP, yaw)
	for i in _sides.size():
		_sides[i] = delta * _sides[i]
	_head_seen = delta.get_rotation_quaternion() * _head_seen
	rotation.y = target
	hold(pose)
	return pose


## Turns like a person, not like a needle.
func turn(dir: Vector3) -> void:
	var to := atan2(dir.x, dir.z)
	var now := Clock.ms()
	var dt := clampf((now - _turn_ms) / 1000.0, 0.0, 0.034)
	if now - _turn_ms > 100.0:
		dt = 0.016                             # the first moment of a turn, not the time since the last one
	if _turn_ms < 0.0 or Engine.get_process_frames() <= hard_until:
		rotation.y = to
	else:
		var way := angle_difference(rotation.y, to)
		rotation.y += clampf(way * (1.0 - exp(-dt * 12.0)), -6.0 * dt, 6.0 * dt)
	_turn_ms = now


var _turn_ms := -1.0


## For joy and for sorrow: arms fly up, but not faster than arms do.
func easy(p: Pose, most := 7.5) -> Pose:
	var now := Clock.ms()
	if _last == null or Engine.get_process_frames() <= hard_until or now - _last_ms > 300.0:
		return p
	var way := most * clampf((now - _last_ms) / 1000.0, 0.004, 0.06)
	p = p.copy()
	p.hand_l = _last.hand_l + (p.hand_l - _last.hand_l).limit_length(way)
	p.hand_r = _last.hand_r + (p.hand_r - _last.hand_r).limit_length(way)
	return p


## Busy hands keep their pose while the face still speaks.
func apply(p: Pose, gesture := true) -> void:
	careful = false
	var q := soften(p)
	if plants or speech != null or MANNER.has(who):
		q = q.copy()
	_manner(q)
	if speech != null:
		_speaks(q, gesture)
	if plants:
		plant(q)
	apply_now(q)


## Nobody holds himself like somebody else: [bend of the back, chin up, how much the weight goes to and fro, how fast, turn of the shoulders]
const MANNER := {
	"bablu": [0.00, 0.02, 0.050, 1.9, 0.06], "rafi": [-0.05, 0.14, 0.012, 0.6, -0.05], "neel": [-0.07, 0.06, 0.006, 0.8, 0.0], "boy": [0.09, -0.12, 0.014, 1.1, 0.05],
	"sunny": [0.04, 0.0, 0.034, 0.7, 0.0], "small": [-0.02, 0.12, 0.040, 2.4, 0.0], "girl": [-0.03, 0.05, 0.022, 1.5, -0.08], "sister": [-0.02, 0.08, 0.030, 2.0, 0.0],
	"mother": [0.03, 0.0, 0.016, 1.0, 0.04], "father": [0.13, -0.08, 0.010, 0.5, 0.0], "coach": [0.12, 0.02, 0.008, 0.45, 0.03], "uncle": [-0.10, 0.04, 0.020, 0.6, 0.05],
	"grandpa": [0.22, 0.0, 0.010, 0.4, 0.0], "tailor": [0.12, 0.0, 0.010, 0.5, 0.0],
}


func _manner(q: Pose) -> void:
	if not MANNER.has(who):
		return
	# Whoever runs, dives or crouches has no time for manners.
	var calm := smoothstep(0.80, 0.85, q.hips.y) * (1.0 - smoothstep(0.35, 0.60, absf(q.chest_turn.x)))
	if calm <= 0.0:
		return
	var m: Array = MANNER[who]
	var t := Clock.ms() / 1000.0 * float(m[3]) + who.length()
	var far := q.look.length()
	q.chest_turn += Vector3(float(m[0]), float(m[4]), float(m[2]) * 0.6 * sin(t)) * calm
	q.hips.x += float(m[2]) * 0.35 * sin(t) * calm
	q.hips.z -= float(m[0]) * 0.10 * calm
	q.look.y += (float(m[1]) - 0.0) * far * 0.5 * calm


## The poses are made for somebody of the hero's size. Small and tall people reach as far as their own arms go.
func fit(p: Pose) -> Pose:
	var k := (upper + fore) / 0.4967
	for f in ["hand_l", "hand_r", "bat_at"]:
		var v: Vector3 = p.get(f)
		p.set(f, Vector3(v.x * k, rest[5].y + (v.y - 1.347) * k, v.z * k))
	return p


## Somebody on the ground says a line. His hands, his head and his back say it, too, over whatever he is doing.
var speech: Speech = null


func says(line: String, how: int, to: Vector3) -> void:
	speech = Speech.new()
	speech.reads(how, line, line.length())
	speech.since = Clock.ms()
	speech.at = to
	face(how)


## At once, but not with a jump: the hand goes down in a quarter of a second.
func hushes() -> void:
	if speech != null and speech.ends < 0.0:
		speech.ends = Clock.ms()
		talk = false


func _speaks(q: Pose, hands := true) -> void:
	var u := (Clock.ms() - speech.since) / 1000.0
	var left := 1.0 if speech.ends < 0.0 else 1.0 - (Clock.ms() - speech.ends) / 250.0
	if u > speech.over_at() or u < 0.0 or left <= 0.0:
		speech = null
		talk = false
		return
	talk = u < speech.over_at() - 0.9 and speech.ends < 0.0
	left = left * left * (3.0 - 2.0 * left)
	if hands:
		speech.lay_over(q, u, (upper + fore) / 0.4967, to_local(speech.at), left)
	else:
		speech.head_over(q, u, to_local(speech.at), left)


# ---------------------------------------------------------------- feet

## A foot that stands, stands: its place in the world is kept, whatever the body above does. When the body has moved on too far, the foot
## takes a step, one after the other, like everybody's. In the air a foot goes where the movement wants it.
var plants := false
## His feet may slide now: he lies on the ground.
var slides := false
## How fast his time goes: below 1 in a slow film.
var pace := 1.0
var _soles: Array[Sole] = [Sole.new(), Sole.new()]
var _plant_ms := -9999.0
var _hips_was := Vector3()
var _going := 0.0


class Sole:
	var off := Vector3()                  # from where the movement wants it to where it is
	var yaw := 0.0
	var down := false
	var on_ball := true                   # it touches the ground with the ball of the foot, or else with the heel
	var lock := Vector3()
	var lock_yaw := 0.0
	var step := -1.0                      # 0 to 1 while it takes a step
	var step_s := 0.2
	var step_off := Vector3()
	var step_yaw := 0.0
	var step_up := 0.0
	var seen := Vector3()                 # where it was in the last picture
	var seen_ball := true
	var seen_low := false


## After plant(), both feet are indexed in the displayed body's order.
func foot_grounded(side: int) -> bool:
	var sole := _soles[side]
	return sole.down or sole.seen_low


static func _foot_basis(toe: Vector3) -> Basis:
	var z := toe.normalized()
	var x := Vector3.UP.cross(z).normalized()
	return Basis(x, z.cross(x), z)


## `mirror` is -1 for a pose that will be mirrored afterwards.
func plant(p: Pose, mirror := 1.0) -> void:
	var now := Clock.ms()
	var dt := (now - _plant_ms) / 1000.0
	var fresh := dt < 0.0 or dt > 0.3 or Engine.get_process_frames() <= hard_until
	dt *= pace
	_plant_ms = now
	var m := Vector3(mirror, 1, 1)
	var back := transform.affine_inverse()
	var hips_at := transform * (p.hips * m)
	if fresh:
		_going = 0.0
	elif dt > 0.0:
		_going = lerpf(_going, Vector2(hips_at.x - _hips_was.x, hips_at.z - _hips_was.z).length() / dt, minf(1.0, dt * 14.0))
	_hips_was = hips_at
	var runs := smoothstep(0.9, 2.6, _going)
	for i in 2:
		var f := _soles[i if mirror > 0.0 else 1 - i]
		var foot := p.foot_l if i == 0 else p.foot_r
		var toe := p.toe_l if i == 0 else p.toe_r
		var b := _foot_basis(toe)
		var ball: Vector3 = rest[21 + i] - rest[13 + i * 3]
		var heel := Vector3(0, -lift - 0.075, -0.045)
		var gap_b := foot.y - 0.075 + (b * ball).y - ball.y
		var gap_h := foot.y - 0.075 + (b * heel).y - heel.y
		var low := minf(gap_b, gap_h)
		# Never in the ground, and never just above it.
		if low < 0.03:
			foot.y += maxf(0.0, (low - 0.01) * 1.5) - low
		var way := transform.basis * (toe * m)
		var flat := Vector2(way.x, way.z).length() > 0.35 * way.length()
		var yaw := atan2(way.x, way.z)
		if fresh or slides:
			f.off = Vector3()
			f.yaw = 0.0
			f.down = false
			f.step = -1.0
		if f.step >= 0.0:
			f.step += dt / f.step_s
			# First it comes off the ground, then it goes: nobody drags his sole along.
			var e := smoothstep(0.14, 0.88, minf(f.step, 1.0))
			f.off = f.step_off * (1.0 - e)
			f.yaw = f.step_yaw * (1.0 - e)
			foot.y += f.step_up * pow(maxf(0.0, sin(PI * minf(f.step, 1.0))), 0.45)
			if f.step >= 1.0:
				f.step = -1.0
				f.down = false
		var is_down := low < (0.030 if f.down else 0.0225) and f.step < 0.0 and not slides
		if not is_down and f.step < 0.0:
			f.down = false
			var k := exp(-dt * 13.0) if not fresh else 0.0
			f.off *= k
			f.yaw *= k
		if is_down and f.down and flat:
			# A whole sole stays as it stands. With his heel off the ground he turns on the ball of his foot.
			if gap_h > 0.022 and gap_b <= gap_h:
				f.yaw *= exp(-dt * 13.0)
				f.lock_yaw = yaw + f.yaw
			else:
				f.yaw = angle_difference(yaw, f.lock_yaw)
		var turn := Basis(Vector3.UP, f.yaw)
		var part := ball if gap_b <= gap_h + 0.004 else heel
		var at := transform * (foot * m)
		var touch := at + turn * (transform.basis * ((b * part) * m))
		if is_down:
			var on_ball := part == ball
			if not f.down or on_ball != f.on_ball:
				if not f.down:
					f.lock_yaw = yaw + f.yaw
				if f.down:
					# From the ball of the foot to the heel or back: the shoe itself stays where it is.
					var before := at + turn * (transform.basis * ((b * (heel if on_ball else ball)) * m))
					f.off = (f.lock - before) * Vector3(1, 0, 1)
				# What already lay on the ground in the last picture stays there.
				var lay: bool = not f.down and f.seen_low and not fresh and f.seen_ball == on_ball and f.seen.distance_to(touch + f.off) < 0.12
				f.lock = f.seen if lay else touch + f.off
				f.down = true
				f.on_ball = on_ball
			f.off = (f.lock - touch) * Vector3(1, 0, 1)
			var other := _soles[1 - i if mirror > 0.0 else i]
			var far := f.off.length()
			var most := lerpf(0.045, 0.34, runs)
			var round_ := absf(f.yaw) / lerpf(0.42, 1.2, runs)
			if (far > most or round_ > 1.0) and (other.step < 0.0 or other.step > 0.7 or far > most * 4.0):
				f.step = 0.0
				f.step_off = f.off
				f.step_yaw = f.yaw
				f.step_s = clampf(0.17 + 0.28 * far, 0.17, 0.30)
				f.step_up = 0.036 + 0.15 * minf(far, 0.4)
		elif not slides and not fresh and flat and (f.step < 0.0 or f.step > 0.6):
			# He is on the ground again, whatever the plan was: here he stands. Not one picture in which a sole goes over the ground.
			var h := minf(foot.y - 0.075 + (b * ball).y - ball.y, foot.y - 0.075 + (b * heel).y - heel.y)
			if h < 0.020 and f.seen_low and f.seen_ball == (part == ball) and f.seen.distance_to(touch + f.off) < 0.12:
				f.lock = f.seen
				f.lock_yaw = yaw + f.yaw
				f.on_ball = part == ball
				f.down = true
				f.step = -1.0
				f.off = (f.lock - touch) * Vector3(1, 0, 1)
		f.seen = touch + f.off
		f.seen_ball = part == ball
		f.seen_low = minf(foot.y - 0.075 + (b * ball).y - ball.y, foot.y - 0.075 + (b * heel).y - heel.y) < 0.020
		at += f.off
		foot = (back * at) * m
		toe = (back.basis * (turn * way)) * m
		if i == 0:
			p.foot_l = foot
			p.toe_l = toe
		else:
			p.foot_r = foot
			p.toe_r = toe
	# It holds for one picture only: who gets up after a dive stands on his feet again.
	slides = false


## An elbow or a knee turns round the line of its limb only as fast as a joint can. Without that it may stand on the other side of the
## arm from one picture to the next.
var _sides: Array[Vector3] = [Vector3(), Vector3(), Vector3(), Vector3()]
var _sides_was: Array[Vector3] = [Vector3(), Vector3(), Vector3(), Vector3()]
var _sides_ms := -9999.0
var _sides_dt := 0.0


func _round(i: int, a: Vector3, j: Array[Vector3], most: float) -> Vector3:
	var line := (j[1] - a).normalized()
	var mid := a + line * (j[0] - a).dot(line)
	var v := j[0] - mid
	var up := v.length()
	var was := _sides_was[i]
	was -= line * was.dot(line)
	if up < 0.0005:
		return j[0]
	v /= up
	if _sides_dt > 0.0 and was.length_squared() > 0.01:
		was = was.normalized()
		var angle := was.signed_angle_to(v, line)
		var can := most * _sides_dt
		if absf(angle) > can:
			v = was.rotated(line, clampf(angle, -can, can))
	_sides[i] = v
	return mid + v * up


func apply_now(p: Pose) -> void:
	var at_ms := Clock.ms()
	if at_ms != _sides_ms:
		var gone := (at_ms - _sides_ms) / 1000.0
		_sides_dt = gone if gone > 0.0 and gone < 0.3 and Engine.get_process_frames() > hard_until else 0.0
		_sides_ms = at_ms
		_sides_was = _sides.duplicate()
	var hips := Basis.from_euler(p.hips_turn, EULER_ORDER_YXZ)
	var chest := Basis.from_euler(p.chest_turn, EULER_ORDER_YXZ)
	var spine := hips.slerp(chest, 0.5).orthonormalized()
	# The poses were made for a body with other legs: the joint of the leg is what counts.
	var root := p.hips + Vector3(0, rise, 0) - hips * (Vector3(0, rest[11].y, rest[11].z) - rest[0]) - Vector3(0, 0.03, 0)
	_g[0] = hips
	_g[1] = spine
	_g[2] = chest
	var spine_at := root + hips * (rest[1] - rest[0])
	var chest_at := spine_at + spine * (rest[2] - rest[1])
	var neck_at := chest_at + chest * (rest[3] - rest[2])
	_ribs = chest_at
	# The head looks at a point, as far as a neck allows.
	var look := p.look - (neck_at + Vector3(0, 0.15, 0))
	var head := chest
	if look.length_squared() > 0.0001:
		var local := chest.inverse() * look.normalized()
		var yaw := clampf(atan2(local.x, local.z), -1.35, 1.35)
		var pitch := clampf(-asin(clampf(local.y, -1.0, 1.0)), -0.7, 0.9)
		if p.level > 0.0:
			# The eyes of a batter stay level, however far he leans. The neck does the rest.
			var n := look.normalized()
			var side := Vector3.UP.cross(n).normalized()
			var e := (chest.inverse() * Basis(side, n.cross(side), n)).get_euler(EULER_ORDER_YXZ)
			yaw = lerpf(yaw, clampf(e.y, -1.52, 1.52), p.level)
			pitch = lerpf(pitch, clampf(e.x, -0.8, 0.9), p.level)
			head = chest * Basis.from_euler(Vector3(pitch, yaw, p.head_tilt + p.level * clampf(e.z, -0.75, 0.75)), EULER_ORDER_YXZ)
			_level_head = head
		head = chest * Basis.from_euler(Vector3(pitch, yaw, p.head_tilt), EULER_ORDER_YXZ) if p.level <= 0.0 else _level_head
	# A head turns fast, but never at once. After a hit the eyes stay a moment where the ball was.
	var ms := Clock.ms()
	var past := (ms - _head_ms) / 1000.0
	_head_ms = ms
	var turned := (chest.inverse() * head).get_rotation_quaternion()
	if past < 0.0 or past > 0.3 or Engine.get_process_frames() <= hard_until:
		_head_turn = turned
	else:
		var off := _head_turn.angle_to(turned)
		if off > 0.0001:
			_head_turn = _head_turn.slerp(turned, minf(1.0 - exp(-past * 24.0), minf(1.0, 11.0 * past / off))).normalized()
	head = chest * Basis(_head_turn)
	# The head of a batter stays calm in the world, also when the shoulders fly round under it: at most 330 degrees a second.
	if p.level > 0.0 and past >= 0.0 and past <= 0.3 and Engine.get_process_frames() > hard_until and _head_seen != Quaternion():
		var want := head.get_rotation_quaternion()
		var away := _head_seen.angle_to(want)
		var calm := _head_seen.slerp(want, minf(1.0, 5.8 * past / maxf(away, 0.0001))) if away > 0.0001 else want
		# Further than a neck can turn it goes along.
		var on_neck := chest.get_rotation_quaternion().inverse() * calm
		var bent := on_neck.get_angle()
		head = Basis(chest.get_rotation_quaternion() * (Quaternion().slerp(on_neck, 1.45 / bent) if bent > 1.45 else on_neck))
		_head_turn = (chest.inverse() * head).get_rotation_quaternion()
	_head_seen = head.get_rotation_quaternion()
	if _near and look.length_squared() > 0.0001:
		var ahead := head.inverse() * look.normalized()
		var to := Vector2(atan2(ahead.x, ahead.z), asin(clampf(ahead.y, -1.0, 1.0)))
		# What is far behind him he doesn't see: then the eyes go with the head.
		_gaze_to = to if absf(to.x) < 1.1 else Vector2(signf(to.x) * 0.25, 0.0)
	_g[3] = chest.slerp(head, 0.45).orthonormalized()
	_g[4] = head
	head_at = neck_at + _g[3] * (rest[4] - rest[3]) + head * Vector3(0, 0.10, 0.02)
	for s in 2:
		var to := p.hand_l if s == 0 else p.hand_r
		var inner := chest_at + chest * (rest[17 + s] - rest[2])
		_collar[s] = _blade(p, s, chest, collar(chest, s, inner, to, p.reach_l if s == 0 else p.reach_r))
		_shoulder[s] = inner + _collar[s] * (rest[5 + s * 3] - rest[17 + s])
	hand_l = _arm(5, _shoulder[0], p.hand_l, p.elbow_l, p.grip_l, p.point_l, 0)
	hand_r = _arm(8, _shoulder[1], p.hand_r, p.elbow_r, p.grip_r, p.point_r, 1)
	_leg(11, root + hips * (rest[11] - rest[0]), p.foot_l, p.toe_l, p.knee_l)
	_leg(14, root + hips * (rest[14] - rest[0]), p.foot_r, p.toe_r, p.knee_r)
	_ground_feet(p)
	# Nobody sees the fingers of people in the distance: their hands stay as they are.
	if _near or not _posed:
		_hand(0, maxf(fist_l, p.fist), p.grip_l, p.point_l)
		_hand(1, maxf(fist_r, p.fist), p.grip_r, p.point_r)
	skeleton.set_bone_pose_position(0, root)
	# The collar bones follow the shoulders.
	for s in 2:
		var arm := 5 + s * 3
		var a: Vector3 = chest_at + chest * (rest[17 + s] - rest[2])
		var from_collar: Vector3 = _g[17 + s].inverse() * (_shoulder[s] - a)
		skeleton.set_bone_pose_position(arm, from_collar)
		skeleton.set_bone_pose_position(53 + s, from_collar)
		if _g.size() > HALF:
			skeleton.set_bone_pose_position(HALF + s, from_collar)
	for h in mini(HALF_OF.size(), _g.size() - HALF):
		_g[HALF + h] = _g[HALF_OF[h][0]].slerp(_g[HALF_OF[h][1]], 0.5).orthonormalized()
	for i in _g.size():
		if _posed and not _near and i >= 23 and i < 53:
			continue
		var parent := parent_of(i)
		var q := _g[i] if parent < 0 else _g[parent].inverse() * _g[i]
		skeleton.set_bone_pose_rotation(i, q.get_rotation_quaternion())
	_posed = true
	_fold()


var _folds: ShaderMaterial = null


## The cloth hears how the body stands, and lies in folds where it is squeezed or pulled.
func _fold() -> void:
	if _folds == null:
		return
	var turned := (_g[0].inverse() * _g[2]).get_euler(EULER_ORDER_YXZ)
	_folds.set_shader_parameter("trunk", Vector4(turned.y, turned.x, -turned.z, 1.0))
	var v := Vector4()
	for s in 2:
		v[s] = (_g[11 + s * 3].y).angle_to(_g[12 + s * 3].y)
		v[2 + s] = (_g[0].y).angle_to(_g[11 + s * 3].y)
	_folds.set_shader_parameter("limbs", v)
	var up := Vector2()
	for s in 2:
		up[s] = smoothstep(-0.25, 0.75, (_g[5 + s * 3] * (rest[6 + s * 3] - rest[5 + s * 3])).normalized().dot(_g[2].y))
	_folds.set_shader_parameter("arms", up)


## The dark place under each shoe. It gets smaller when the foot leaves the ground.
func _ground_feet(p: Pose) -> void:
	for i in _spots.size():
		var foot := p.foot_l if i == 0 else p.foot_r
		var toe := p.toe_l if i == 0 else p.toe_r
		if _spots.size() == 1:
			foot = (p.foot_l + p.foot_r) * 0.5
			toe = Vector3(0, 0, 1)
		var k := 1.0 - smoothstep(0.08, 0.30, foot.y)
		_spots[i].visible = k > 0.05
		if k > 0.05:
			var way := Vector3(toe.x, 0, toe.z).normalized()
			_spots[i].transform = Transform3D(Basis(Vector3.UP, atan2(way.x, way.z)).scaled(Vector3.ONE * k), Vector3(foot.x, 0.021, foot.z) + way * 0.075)


## How the collar bone and the shoulder blade go along with the arm: up when the arm goes over the head, forward when it
## reaches out or across the body. Without them a lifted arm looks as if it was stuck to the ribs.
func collar(chest: Basis, side: int, inner: Vector3, to: Vector3, reach := 0.0) -> Basis:
	var out := rest[5 + side * 3] - rest[17 + side]
	var way := chest.inverse() * (to - inner) - out
	var far := way.length() / maxf(upper + fore, 0.1)
	var d := way.normalized()
	var x := d.x if side == 0 else -d.x                # to the outside
	var up := 0.46 * smoothstep(-0.15, 1.0, d.y) + 0.10 * smoothstep(0.92, 1.12, far) * maxf(d.y, 0.0) - 0.05 * smoothstep(0.4, 1.0, -d.y)
	var ahead := 0.34 * smoothstep(0.0, 1.0, d.z) + 0.30 * smoothstep(0.1, 0.9, -x) * maxf(d.z, 0.2) + 0.22 * smoothstep(0.90, 1.15, far) * maxf(d.z, 0.0) - 0.26 * smoothstep(0.2, 1.0, -d.z) + 0.10 * reach
	var s := 1.0 if side == 0 else -1.0
	return chest * Basis(Vector3.UP, -ahead * s) * Basis(Vector3(0, 0, 1), up * s)


var _chest := Basis()
var _ribs := Vector3()                    # where the chest begins, in the pose that is being made


## The way an elbow points after `shoulder` was asked for the same pose.
func elbow_way(from: Vector3, wrist: Vector3, pole: Vector3) -> Vector3:
	return past_body(_chest, _ribs, from, wrist, pole)


func in_ribs(from: Vector3, wrist: Vector3, pole: Vector3) -> float:
	return _inside(_chest.inverse(), _ribs, from, wrist, pole)


## Values that may only change at a certain speed, so nothing jumps when a hand has two ways to hold. After a cut they are free.
var _held := {}


func steady(key: String, want: float, speed: float) -> float:
	var now := Clock.ms()
	var c: Array = _held.get(key, [want, want, -10000.0])      # the last picture, this picture, when
	if now != c[2]:
		var dt: float = (now - float(c[2])) / 1000.0
		c = [c[1], c[1], now, dt]
	var dt_: float = c[3] if c.size() > 3 else 1.0
	if dt_ < 0.0 or dt_ > 0.3 or Engine.get_process_frames() <= hard_until:
		c[1] = want
	else:
		c[1] = clampf(want, float(c[0]) - speed * dt_, float(c[0]) + speed * dt_)
	_held[key] = c
	return float(c[1])


func has_held(key: String) -> bool:
	return _held.has(key) and Engine.get_process_frames() > hard_until and absf(Clock.ms() - float(_held[key][2])) < 300.0


## What such a value was in the picture before.
func held(key: String) -> float:
	if not has_held(key):
		return 0.0
	var c: Array = _held[key]
	return float(c[1]) if Clock.ms() != float(c[2]) else float(c[0])


func ahead() -> Vector3:
	return _chest.z


## A direction as the chest sees it.
func chest_turned(way: Vector3) -> Vector3:
	return _chest.inverse() * way


func ribs() -> Vector3:
	return _ribs


## A place as the chest sees it, after `shoulder` was asked for the same pose: x to the left, y up, z ahead.
func in_chest(at: Vector3) -> Vector3:
	return _chest.inverse() * (at - _ribs)


## How far a hand has to move so that it is before the chest and not inside.
func out_of_chest(at: Vector3) -> Vector3:
	var l := in_chest(at)
	var h := smoothstep(-0.42, -0.28, l.y) * (1.0 - smoothstep(0.24, 0.36, l.y))
	var p := Vector2(l.x / (_wide + 0.055), maxf(l.z - _ribs_z, 0.10) / 0.185)
	var r := p.length()
	if r >= 1.0 or h <= 0.0:
		return Vector3()
	p /= r
	return _chest * (Vector3(p.x * (_wide + 0.055), l.y, p.y * 0.185 + _ribs_z) - l) * h


## An arm never goes through the ribs. If the elbow would, it swings forward around the line from shoulder to wrist, as far as needed.
func past_body(chest: Basis, chest_at: Vector3, from: Vector3, to: Vector3, pole: Vector3) -> Vector3:
	var back := chest.inverse()
	var t := back * (to - chest_at)
	var may := smoothstep(-0.12, 0.0, t.z)
	if may <= 0.0:
		return pole
	var line := (to - from).normalized()
	var side := pole - line * pole.dot(line)
	if side.length_squared() < 0.0001:
		return pole
	side = side.normalized()
	var was := _inside(back, chest_at, from, to, side)
	if was <= 0.0:
		return pole
	# The way round that leads over the front of the chest.
	var around := 1.0 if line.cross(side).dot(chest.z + chest.y * 0.25) > 0.0 else -1.0
	var best := 0.0
	var least := was
	var last := was
	for i in 16:
		var a := 0.14 * (i + 1)
		var now := _inside(back, chest_at, from, to, side.rotated(line, a * around))
		if now <= 0.0:
			best = a - 0.14 * (1.0 - last / (last - now + 0.000001))
			break
		if now < least - 0.002:
			least = now
			best = a
		last = now
	return side.rotated(line, best * around * may)


## How deep an arm would lie in the chest, in metres. Below nothing: how far away it is.
func _inside(back: Basis, chest_at: Vector3, from: Vector3, to: Vector3, pole: Vector3) -> float:
	var j := bend(from, to, upper, fore, pole)
	var deep := -1.0
	for k: float in [0.75, 1.0, 1.25, 1.5, 1.75]:
		var p := from.lerp(j[0], k) if k <= 1.0 else j[0].lerp(j[1], k - 1.0)
		var q := back * (p - chest_at)
		var r := Vector2(q.x / (_wide + 0.030), (q.z - _ribs_z) / 0.150).length()
		deep = maxf(deep, (1.0 - r) * 0.15 - 0.12 * smoothstep(0.17, 0.27, q.y) - 0.12 * smoothstep(-0.30, -0.42, q.y))
	return deep


var _wide := 0.16
var _ribs_z := 0.045


## Legs have a length. Whoever stands on a foot can't have his hips higher than that leg is long: he comes down as far as needed.
func stand(p: Pose) -> void:
	var hips := Basis.from_euler(p.hips_turn, EULER_ORDER_YXZ)
	var root := p.hips + Vector3(0, rise - 0.03, 0) - hips * (Vector3(0, rest[11].y, rest[11].z) - rest[0])
	var most := (thigh + shin) * 0.992
	for s in 2:
		var foot := p.foot_l if s == 0 else p.foot_r
		var toe := p.toe_l if s == 0 else p.toe_r
		var on := 1.0 - smoothstep(0.085, 0.165, foot.y)        # a foot in the air carries nobody, and that begins softly
		if on <= 0.0:
			continue
		var d := foot + Vector3(0, lift, 0) - (root + hips * (rest[11 + s * 3] - rest[0]))
		if d.length() > most:
			var flat := Vector2(d.x, d.z).length()
			var by := -d.y - sqrt(maxf(0.0, most * most - flat * flat))
			# On the toes there is a little more room.
			by *= on * lerpf(0.4, 1.0, smoothstep(-0.34, -0.10, toe.normalized().y))
			p.hips.y -= by
			root.y -= by


## Where a shoulder is in a pose, without moving any bone. side: 1 left, -1 right.
func shoulder(p: Pose, side: float) -> Vector3:
	var hips := Basis.from_euler(p.hips_turn, EULER_ORDER_YXZ)
	var chest := Basis.from_euler(p.chest_turn, EULER_ORDER_YXZ)
	var spine := hips.slerp(chest, 0.5).orthonormalized()
	var root := p.hips + Vector3(0, rise - 0.03, 0) - hips * (Vector3(0, rest[11].y, rest[11].z) - rest[0])
	var s := 0 if side > 0.0 else 1
	_ribs = root + hips * (rest[1] - rest[0]) + spine * (rest[2] - rest[1])
	_chest = chest
	var inner := _ribs + chest * (rest[17 + s] - rest[2])
	return inner + _blade(p, s, chest, collar(chest, s, inner, p.hand_l if s == 0 else p.hand_r, p.reach_l if s == 0 else p.reach_r)) * (rest[5 + s * 3] - rest[17 + s])


## In a shot that follows a film the shoulder blades are where they were in it.
static func _blade(p: Pose, side: int, chest: Basis, own: Basis) -> Basis:
	if p.blades <= 0.0:
		return own
	var there := chest * Basis.from_euler(p.blade_l if side == 0 else p.blade_r, EULER_ORDER_YXZ)
	return there if p.blades >= 1.0 else own.orthonormalized().slerp(there, p.blades)


## The middle of what a closed hand holds, and the line it holds it along. 0 is the left hand.
func holds(side: int) -> Vector3:
	var h := hand_l if side == 0 else hand_r
	return h.origin + h.basis * (_way[side] * 0.078 + _palm[side] * 0.030)


## Rafi's opening delivery. The five curls and thumb opposition were fitted
## to his skinned hand around a sphere of radius BallRule.BALL_R. Angles in
## radians, in thumb-to-little-finger order. The bat grip stays independent.
const CUP := [0.895, 0.187, 0.382, 0.240, 0.225, 0.605, 0.393, 0.199, 0.512, 0.396,
	0.144, 0.635, 0.347, 0.725, 0.627, 0.263, -0.002, -0.001, 0.004, 0.025]


func ball_socket() -> Vector3:
	return hand_r * (_way[1] * 0.11247 + _palm[1] * 0.06196 - _way[1].cross(_palm[1]) * 0.00207)


## Apply over the current pose only. The next pose restores normal hand
## motion even if the over is interrupted or the player changes jobs.
func cup_ball(weight: float) -> void:
	for finger in 5:
		var across := Basis(_way[1], -CUP[0]) if finger == 0 else Basis(_palm[1], CUP[15 + finger])
		for joint in 3:
			var n := finger * 3 + joint
			var angle := Basis(_curl[5 + finger], CUP[1 + n])
			var rot := (across * angle if joint == 0 else angle).get_rotation_quaternion()
			var bone := 38 + n
			if weight < 1.0:
				rot = skeleton.get_bone_pose_rotation(bone).slerp(rot, weight)
			skeleton.set_bone_pose_rotation(bone, rot)


## Where an elbow is now.
func elbow_at(side: int) -> Vector3:
	return _shoulder[side] + _g[5 + side * 3] * (rest[6 + side * 3] - rest[5 + side * 3])


## Where the wrist must be, so that a hand going along `way` closes around `at` on a handle. `thumb`: along the handle to the side of the
## thumb, which on a bat is the side of the blade.
static func wrist_for(at: Vector3, way: Vector3, thumb: Vector3, side: int) -> Vector3:
	var palm := way.cross(thumb) if side == 0 else thumb.cross(way)
	return at - way * HANDLE.x - palm.normalized() * HANDLE.y


## A frame from a direction and a hint, so a limb never twists.
static func _frame(dir: Vector3, hint: Vector3) -> Basis:
	var y := dir.normalized()
	var x := y.cross(hint)
	if x.length_squared() < 0.00001:
		x = y.cross(Vector3(0.13, 0.4, 0.9))
	x = x.normalized()
	return Basis(x, y, x.cross(y))


## The middle joint of a limb with two parts.
static func bend(a: Vector3, b: Vector3, l1: float, l2: float, pole: Vector3) -> Array[Vector3]:
	var d := b - a
	var len_ := clampf(d.length(), absf(l1 - l2) + 0.02, (l1 + l2) * 0.998)
	var dir := d.normalized()
	var side := pole - dir * pole.dot(dir)
	if side.length_squared() < 0.0001:
		side = Vector3(0.1, -0.2, -1) - dir * Vector3(0.1, -0.2, -1).dot(dir)
	side = side.normalized()
	var k := (l1 * l1 - l2 * l2 + len_ * len_) / (2.0 * len_)
	var up := sqrt(maxf(0.0, l1 * l1 - k * k))
	return [a + dir * k + side * up, a + dir * len_]


func _arm(first: int, shoulder_: Vector3, target: Vector3, pole: Vector3, grip: Vector3, point: Vector3, side: int) -> Transform3D:
	# No elbow folds until the hand lies on its own shoulder: such a hand goes round in front of it.
	if not on_bat:
		var gap := target - shoulder_
		var far := gap.length()
		var least := (upper + fore) * 0.38
		if far < least:
			# Evenly fast all the way round.
			var on := PI * 0.5 * far / least
			target = shoulder_ + (gap / maxf(far, 0.001) * sin(on) + _g[2].z * cos(on)).normalized() * least
	# A batter's elbows are already worked out, with the ribs in mind.
	var joints := bend(shoulder_, target, upper, fore, pole if careful else past_body(_g[2], _ribs, shoulder_, target, pole))
	var elbow := _round(side, shoulder_, joints, 45.0 if careful else 16.0)
	var wrist := joints[1]
	var hint := (elbow - (shoulder_ + wrist) * 0.5)
	if hint.length_squared() < 0.00004:
		hint = pole
	_g[first] = _frame(elbow - shoulder_, hint) * _r0[first]
	_g[first + 1] = _frame(wrist - elbow, hint) * _r0[first + 1]
	var line := (wrist - elbow).normalized()
	# The hand goes on from the arm, or closes around a handle that lies along `grip`.
	if grip.length_squared() > 0.001:
		var g := grip.normalized()
		var dir := (line - g * line.dot(g) * 0.75).normalized() if point.length_squared() < 0.001 else point.normalized()
		_g[first + 2] = _frame(dir, -g) * _r0[first + 2]
		# An empty hand is only led: the shorter `grip` is, the more the hand simply goes on from the arm.
		if grip.length_squared() < 0.25:
			_g[first + 2] = _g[first + 1].slerp(_g[first + 2], clampf(grip.length() / 0.45, 0.0, 1.0)).orthonormalized()
	else:
		_g[first + 2] = _g[first + 1]
	# The lower arm turns with the hand, more and more toward the wrist.
	var q := (_g[first + 1].inverse() * _g[first + 2]).get_rotation_quaternion()
	var axis := (rest[first + 2] - rest[first + 1]).normalized()
	var turn := 2.0 * atan2(Vector3(q.x, q.y, q.z).dot(axis), q.w)
	turn = wrapf(turn, -PI, PI)
	_g[19 + side] = _g[first + 1] * Basis(axis, turn * 0.88)
	_g[first + 1] = _g[first + 1] * Basis(axis, turn * 0.28)          # it begins at the elbow, so that no place in between has to give all of it
	_g[17 + side] = _collar[side]
	# Next to the shoulder the arm only swings. The turn about itself comes further down.
	var way := (_g[17 + side].inverse() * (elbow - shoulder_)).normalized()
	_g[53 + side] = _g[17 + side] * Basis(Quaternion((rest[first + 1] - rest[first]).normalized(), way))
	return Transform3D(_g[first + 2], wrist)


## No wrist bends further than a wrist can. What is too much is given to the hand: it rolls on the handle a little and the arm follows, and
## the handle stays exactly where it lies in the palm. Elbows that would touch the ribs go past them.
const WRIST := 1.27


func _middle(s: int, point: Vector3, g: Vector3) -> Vector3:
	return _frame(point, -g) * _r0[7 + s * 3] * (_way[s] * 0.078 + _palm[s] * 0.030)


## A blend of two wrist rotations does not preserve the centre of a
## closed fist. Keep each hand's place along the handle while the grip
## changes. The normal reach and elbow solve follows this adjustment.
func seat_grip(p: Pose, weight: float) -> void:
	for side in 2:
		var point := p.point_l if side == 0 else p.point_r
		if point.length_squared() < 0.001:
			continue
		var wrist := p.hand_l if side == 0 else p.hand_r
		var v := wrist + _middle(side, point, p.bat_down) - p.bat_at
		var off := v - p.bat_down * v.dot(p.bat_down)
		if side == 0:
			p.hand_l -= off * weight
		else:
			p.hand_r -= off * weight


func ease_arms(q: Pose) -> void:
	for s in 2:
		var g := q.grip_l if s == 0 else q.grip_r
		var point := q.point_l if s == 0 else q.point_r
		var from := shoulder(q, 1.0 if s == 0 else -1.0)
		var back := _chest.inverse()
		var hand: Vector3 = q.hand_l if s == 0 else q.hand_r
		var pole: Vector3 = q.elbow_l if s == 0 else q.elbow_r
		var holds_ := g.length_squared() > 0.25 and point.length_squared() > 0.001
		g = g.normalized()
		point = point.normalized() if holds_ else Vector3()
		var line_ := (hand - from).normalized()
		var a0 := pole - line_ * pole.dot(line_)
		if a0.length_squared() > 0.0001:
			a0 = a0.normalized()
			# Only as far as an elbow gets in the time since the last picture.
			var can := 36.0 * _dt_now()
			var was_ := _sides[s] if _sides_ms != Clock.ms() else _sides_was[s]
			was_ -= line_ * was_.dot(line_)
			var free := can <= 0.0 or was_.length_squared() <= 0.01
			var here := 0.0 if free else was_.normalized().signed_angle_to(a0, line_)
			if absf(here) > can and not free:
				# He isn't there yet: what counts is where the elbow really will be.
				a0 = a0.rotated(line_, clampf(here, -can, can) - here)
				here = clampf(here, -can, can)
			# The elbow goes round the line from the shoulder to the hand to where neither the ribs nor the wrist are asked too much.
			var least := _wrong(back, from, hand, a0, point)
			var best := 0.0
			if least > 0.0:
				for i in range(1, 29):
					var w := 0.12 * ((i + 1) >> 1) * (1.0 if i % 2 == 0 else -1.0)
					if not free and absf(here + w) > can:
						continue
					var c := _wrong(back, from, hand, a0.rotated(line_, w), point) + 0.010 * w * w
					if c < least:
						least = c
						best = w
				if best != 0.0:
					var l := _wrong(back, from, hand, a0.rotated(line_, best - 0.12), point) + 0.010 * (best - 0.12) * (best - 0.12)
					var r := _wrong(back, from, hand, a0.rotated(line_, best + 0.12), point) + 0.010 * (best + 0.12) * (best + 0.12)
					if l + r - 2.0 * least > 0.00001:
						best += 0.12 * clampf(0.5 * (l - r) / (l + r - 2.0 * least), -0.5, 0.5)
			pole = a0.rotated(line_, best)
			if s == 0:
				q.elbow_l = pole
			else:
				q.elbow_r = pole
		if not holds_:
			continue
		var was := point
		for again in 5:
			var j := bend(from, hand, upper, fore, pole)
			var line := (j[1] - j[0]).normalized()
			var a := line.angle_to(point)
			var axis := point.cross(line)
			if a <= WRIST + 0.01 or axis.length_squared() < 0.0001:
				break
			var to := point.rotated(axis.normalized(), a - WRIST)
			hand += _middle(s, point, g) - _middle(s, to, g)
			point = to
		if point != was:
			if s == 0:
				q.point_l = point
				q.hand_l = hand
			else:
				q.point_r = point
				q.hand_r = hand


func _dt_now() -> float:
	var at := Clock.ms()
	if at == _sides_ms:
		return _sides_dt
	var gone := (at - _sides_ms) / 1000.0
	return gone if gone > 0.0 and gone < 0.3 and Engine.get_process_frames() > hard_until else 0.0


## How much is asked too much of an arm with its elbow on the side of `pole`: a lower arm in the ribs, a wrist bent too far.
func _wrong(back: Basis, from: Vector3, hand: Vector3, pole: Vector3, point: Vector3) -> float:
	var j := bend(from, hand, upper, fore, pole)
	var deep := 0.0
	for k: float in [0.0, 0.333, 0.667, 1.0]:
		var l := back * (j[0].lerp(j[1], k) - _ribs)
		var in_ := smoothstep(-0.34, -0.27, l.y) * (1.0 - smoothstep(0.15, 0.22, l.y))
		if in_ > 0.0:
			deep = maxf(deep, in_ * ((1.0 - Vector2(l.x / (_wide + 0.02), (l.z - _ribs_z) / 0.135).length()) * 0.135 - 0.012))
	var bent := 0.0 if point == Vector3() else maxf(0.0, (j[1] - j[0]).normalized().angle_to(point) - WRIST + 0.05)
	return deep * deep * 400.0 + bent * bent


## The angles of the fingers around a handle, worked out by look/make/grip.gd: for five ways the handle can lie across the hand,
## thumb over the palm, 3 joints for each of 5 fingers, 4 fingers sideways.
const GRIP_TILTS := [-0.30, 0.0, 0.25, 0.50, 0.75]
const GRIP_ROW := 20


## Closes the fingers: 0 loose, 1 a fist. Around a handle they take the angles that were worked out for it.
func _hand(side: int, k: float, grip := Vector3(), point := Vector3()) -> void:
	var h: Basis = _g[7 + side * 3]
	var holds_ := grip.length_squared() > 0.25
	var row := 0
	var next := 0
	var part := 0.0
	if holds_:
		# How far the handle lies across the hand.
		var lies := 0.0 if point.length_squared() < 0.001 else asin(clampf(point.normalized().dot(grip.normalized()), -1.0, 1.0))
		var t := 0
		while t < 3 and lies > GRIP_TILTS[t + 1]:
			t += 1
		row = (side * 5 + t) * GRIP_ROW
		next = row + GRIP_ROW
		part = clampf((lies - GRIP_TILTS[t]) / (GRIP_TILTS[t + 1] - GRIP_TILTS[t]), 0.0, 1.0)
	else:
		next = (10 + side) * GRIP_ROW
		part = k
	for f in 5:
		var first := 23 + side * 15 + f * 3
		var axis := _curl[side * 5 + f]
		var base := h
		if f == 0:
			# The thumb first comes across the palm.
			base = h * Basis(_way[side], (1.0 if side == 0 else -1.0) * lerpf(_grips[row] if holds_ else REST[0], _grips[next], part))
		else:
			base = h * Basis(_palm[side], lerpf(_grips[row + 15 + f] if holds_ else 0.0, _grips[next + 15 + f], part))
		var sum := 0.0
		for j in 3:
			var n := 1 + f * 3 + j
			sum += lerpf(_grips[row + n] if holds_ else REST[n], _grips[next + n], part)
			_g[first + j] = base * Basis(axis, sum)


func _leg(first: int, hip: Vector3, ankle: Vector3, toe: Vector3, knee: Vector3) -> void:
	var z := toe.normalized()
	var joints := bend(hip, ankle + Vector3(0, lift, 0), thigh, shin, knee)
	var k := _round(2 if first == 11 else 3, hip, joints, 14.0)
	var a := joints[1]
	var hint := k - (hip + a) * 0.5
	if hint.length_squared() < 0.00004:
		hint = knee
	# Knees point where the hint says, also when the leg is straight.
	hint = hint.normalized() * 0.5 + knee.normalized()
	_g[first] = _frame(k - hip, hint) * _r0[first]
	_g[first + 1] = _frame(a - k, hint) * _r0[first + 1]
	# The foot: toe is its direction, with height for standing on the toes.
	var x := Vector3(0, 1, 0).cross(z).normalized()
	_g[first + 2] = Basis(x, z.cross(x), z)
	# Standing on the toes, the toes stay flat.
	var flat := Vector3(z.x, maxf(z.y, 0.0), z.z)
	var at := 21 if first == 11 else 22
	_g[at] = _g[first + 2] if z.y >= 0.0 or ankle.y > 0.30 else Basis(x, flat.normalized().cross(x), flat.normalized())
