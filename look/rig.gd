class_name Rig
extends Node3D
## One person: a body on 17 bones, posed by hands, feet, hips and chest.
## Arms and legs are solved from where the hands and feet are, so feet stay on the ground
## and hands stay on the bat. Local space: looks along +z, left side is +x.

const NAMES := ["pelvis", "spine", "chest", "neck", "head", "arm_l", "fore_l", "hand_l", "arm_r", "fore_r", "hand_r",
	"leg_l", "shin_l", "foot_l", "leg_r", "shin_r", "foot_r"]
const PARENT := [-1, 0, 1, 2, 3, 17, 5, 6, 18, 8, 9, 0, 11, 12, 0, 14, 15, 2, 2, 5, 8, 13, 16]
const FINGERS := ["thumb", "index", "middle", "ring", "pinky"]
## All people are made at their natural size, then drawn a little larger, so that legs and poses fit.
const GROW := 1.03
## Hair that is not black, in linear light.
const HAIR := {"coach": Vector3(0.150, 0.145, 0.140), "father": Vector3(0.030, 0.027, 0.025), "mother": Vector3(0.022, 0.016, 0.014), "uncle": Vector3(0.024, 0.021, 0.019)}
## How far each part of a finger closes: around a bat, around a ball, at rest, flat.
const CLOSED := [[0.35, 0.55, 0.60], [0.95, 1.25, 0.75]]
## Around the handle of a bat: worked out for each finger, joint by joint, until it touches a handle of 37 mm.
## The thumb comes over the fingers from the other side. Rows: thumb, index, middle, ring, small finger.
const GRIP := [[0.13, -0.09, -0.10], [1.12, 0.05, 1.30], [1.05, 0.34, 1.35], [0.88, 0.30, 1.36], [0.48, 0.45, 0.95]]
const GRIP_THUMB := 0.64
## Where the middle of the handle lies in the hand: from the wrist toward the fingers, and out of the palm.
const HANDLE := Vector2(0.086, 0.034)
const REST := [[0.10, 0.15, 0.15], [0.22, 0.30, 0.20]]

static var _skins := {}

var who := ""
var skeleton: Skeleton3D
var parts := {}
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
var _shapes := {}
var _blink := 2.0
var _face := {}
## Somebody who speaks moves the mouth.
var talk := false
var _say := 0.0
var _shoulder: Array[Vector3] = [Vector3(), Vector3()]
var _near := true
var _level_head := Basis()
var _spots: Array[MeshInstance3D] = []
var _head_turn := Quaternion()
var _head_ms := -9999.0
var _posed := false
## A body has weight. When a new movement begins far from where the body is, the difference fades out over this time.
const SOFT := 0.24
static var hard_until := -1               # until this frame everybody may jump: the picture is dark
var _last: Pose
var _last_ms := -1.0
var _gap: Pose
var _gap_t := 1.0


## near: the full body with a face that moves. Otherwise a light one for people in the distance.
func setup(name_: String, with_shadow := true, near := true) -> Rig:
	who = name_
	_near = near
	var path := "res://look/people/%s_" % who
	var skin_mesh: ArrayMesh = load(path + "skin.res")
	var names: PackedStringArray = skin_mesh.get_meta("bones")
	for p: Vector3 in skin_mesh.get_meta("rest"):
		rest.append(p * GROW)
	var sole: float = skin_mesh.get_meta("sole") * GROW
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
	var cloth := Looks.shader("cloth")
	cloth.set_shader_parameter("colours", tex.call("cloth_c"))
	cloth.set_shader_parameter("bumps", tex.call("cloth_n"))
	_part("cloth", load(far + "cloth.res"), cloth)
	var eye := Looks.shader("eye")
	eye.set_shader_parameter("colours", tex.call("eye_c"))
	_part("eyes", load(path + "eyes.res"), eye)
	var hair := Looks.shader("hair")
	hair.set_shader_parameter("strands", load("res://look/people/hair_c.png"))
	hair.set_shader_parameter("colour", HAIR.get(who, Vector3(0.012, 0.009, 0.008)))
	_part("hair", load(far + "hair.res"), hair)
	if near:
		_lashes(path)
	for i in 2 if near else 1:
		var spot := MeshInstance3D.new()
		var flat := PlaneMesh.new()
		flat.size = Vector2(0.27, 0.46) if near else Vector2(0.66, 0.46)
		spot.mesh = flat
		spot.material_override = Looks.contact()
		spot.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
		add_child(spot)
		_spots.append(spot)
	if with_shadow:
		shadow = _part("shade", load(path + "shade.res"), Looks.shadow_material())
	return self


func _lashes(path: String) -> void:
	var lash := Looks.shader("hair")
	lash.set_shader_parameter("strands", load("res://look/people/lash_c.png"))
	lash.set_shader_parameter("cut", 0.42)
	lash.set_shader_parameter("colour", Vector3(0.030, 0.020, 0.016))
	_part("lashes", load(path + "lashes.res"), lash)


static func parent_of(i: int) -> int:
	if i < 23:
		return PARENT[i]
	if i >= 53:
		return 17 + i - 53
	var k := (i - 23) % 15
	return (7 if i < 38 else 10) if k % 3 == 0 else i - 1


## Directions of the limbs as they were made, so that every turn starts from there.
func _measure() -> void:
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
	const FACES := [{"smile": 0.12}, {"smile": 1.0, "up": 0.25}, {"sad": 0.9}, {"up": 0.9, "open": 0.35}, {"open": 1.0, "smile": 0.5}, {"down": 0.8}]
	_face = FACES[which]


## Faces change softly, and everybody blinks.
func _process(dt: float) -> void:
	if not parts.has("lashes"):
		set_process(false)                    # people in the distance keep one face
		return
	if not is_visible_in_tree():
		return
	_blink -= dt
	if _blink < -0.16:
		_blink = randf_range(1.6, 5.0)
	var shut := sin(clampf(-_blink / 0.16, 0.0, 1.0) * PI)
	for k: String in ["smile", "open", "up", "down", "sad", "blink"]:
		var to: float = shut if k == "blink" else _face.get(k, 0.0)
		if k == "open" and talk:
			_say += dt
			to = maxf(to * 0.5, 0.06 + 0.42 * absf(sin(_say * 8.7) * sin(_say * 5.1 + 0.6)))
		var now: float = _shapes.get(k, 0.0)
		var next := to if k == "blink" else move_toward(now, to, dt * (9.0 if talk else 5.0))
		if next != now or not _shapes.has(k):
			_shapes[k] = next
			for part: String in ["skin", "lashes"]:
				var m: MeshInstance3D = parts[part]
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
		_gap_t += dt / SOFT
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
		for n in WATCHED.size():
			var place: Vector3 = p.get(WATCHED[n])
			var was: Vector3 = _goal.get(WATCHED[n])
			var v := (place - was) / dt
			far = maxf(far, (v - _speed[n]).length() * dt / (STEPS[n] * k))
			_speed[n] = v
	if far > 1.0 and (careful or _calm > 0.045):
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
const WATCHED := ["hips", "chest_turn", "hips_turn", "foot_l", "foot_r", "hand_l", "hand_r"]
const STEPS := [0.045, 0.11, 0.13, 0.13, 0.13, 0.30, 0.30]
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


func apply(p: Pose) -> void:
	careful = false
	apply_now(soften(p))


func apply_now(p: Pose) -> void:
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
	_g[3] = chest.slerp(head, 0.45).orthonormalized()
	_g[4] = head
	head_at = neck_at + _g[3] * (rest[4] - rest[3]) + head * Vector3(0, 0.10, 0.02)
	hand_l = _arm(5, chest_at + chest * (rest[5] - rest[2] + Vector3(p.reach_l * 0.05, absf(p.reach_l) * 0.01, p.reach_l * 0.04)), p.hand_l, p.elbow_l, p.grip_l, p.point_l, 0)
	hand_r = _arm(8, chest_at + chest * (rest[8] - rest[2] + Vector3(-p.reach_r * 0.05, absf(p.reach_r) * 0.01, p.reach_r * 0.04)), p.hand_r, p.elbow_r, p.grip_r, p.point_r, 1)
	_leg(11, root + hips * (rest[11] - rest[0]), p.foot_l, p.toe_l, p.knee_l)
	_leg(14, root + hips * (rest[14] - rest[0]), p.foot_r, p.toe_r, p.knee_r)
	_ground_feet(p)
	# Nobody sees the fingers of people in the distance: their hands stay as they are.
	if _near or not _posed:
		_hand(0, maxf(fist_l, p.fist), p.grip_l.length_squared() > 0.25)
		_hand(1, maxf(fist_r, p.fist), p.grip_r.length_squared() > 0.25)
	skeleton.set_bone_pose_position(0, root)
	# The collar bones follow the shoulders.
	for s in 2:
		var arm := 5 + s * 3
		var a: Vector3 = chest_at + chest * (rest[17 + s] - rest[2])
		var from_collar: Vector3 = _g[17 + s].inverse() * (_shoulder[s] - a)
		skeleton.set_bone_pose_position(arm, from_collar)
		skeleton.set_bone_pose_position(53 + s, from_collar)
	for i in _g.size():
		if _posed and not _near and i >= 23 and i < 53:
			continue
		var parent := parent_of(i)
		var q := _g[i] if parent < 0 else _g[parent].inverse() * _g[i]
		skeleton.set_bone_pose_rotation(i, q.get_rotation_quaternion())
	_posed = true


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


## Where a shoulder is in a pose, without moving any bone.
func shoulder(p: Pose, side: float) -> Vector3:
	var hips := Basis.from_euler(p.hips_turn, EULER_ORDER_YXZ)
	var chest := Basis.from_euler(p.chest_turn, EULER_ORDER_YXZ)
	var spine := hips.slerp(chest, 0.5)
	var root := p.hips + Vector3(0, rise - 0.03, 0) - hips * (Vector3(0, rest[11].y, rest[11].z) - rest[0])
	var at := rest[5] - rest[2] + Vector3(0.05, 0.01, 0.04)
	return root + hips * (rest[1] - rest[0]) + spine * (rest[2] - rest[1]) + chest * (at * Vector3(side, 1, 1))


## The middle of what a closed hand holds, and the line it holds it along. 0 is the left hand.
func holds(side: int) -> Vector3:
	var h := hand_l if side == 0 else hand_r
	return h.origin + h.basis * (_way[side] * 0.078 + _palm[side] * 0.030)


## Where the wrist must be, so that a hand going along `way` closes around `at` on a handle along `up`.
static func wrist_for(at: Vector3, way: Vector3, up: Vector3, side: int) -> Vector3:
	var palm := way.cross(up) if side == 0 else up.cross(way)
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
static func _bend(a: Vector3, b: Vector3, l1: float, l2: float, pole: Vector3) -> Array[Vector3]:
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
	_shoulder[side] = shoulder_
	var joints := _bend(shoulder_, target, upper, fore, pole)
	var elbow := joints[0]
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
		var dir := (line - g * line.dot(g) * 0.75).normalized() if point.length_squared() < 0.001 else (point.normalized() + line * 0.25).normalized()
		_g[first + 2] = _frame(dir, -g) * _r0[first + 2]
	else:
		_g[first + 2] = _g[first + 1]
	# The lower arm turns with the hand, more and more toward the wrist.
	var q := (_g[first + 1].inverse() * _g[first + 2]).get_rotation_quaternion()
	var axis := (rest[first + 2] - rest[first + 1]).normalized()
	var turn := 2.0 * atan2(Vector3(q.x, q.y, q.z).dot(axis), q.w)
	turn = wrapf(turn, -PI, PI)
	_g[19 + side] = _g[first + 1] * Basis(axis, turn * 0.85)
	# The upper arm lifts the collar bone.
	var collar: Vector3 = _g[2] * (rest[first] - rest[17 + side])
	var is_ := collar.normalized().lerp((elbow - shoulder_).normalized(), 0.16).normalized()
	_g[17 + side] = Basis(Quaternion(collar.normalized(), is_)) * _g[2]
	# Next to the shoulder the arm only swings. The turn about itself comes further down.
	var way := (_g[17 + side].inverse() * (elbow - shoulder_)).normalized()
	_g[53 + side] = _g[17 + side] * Basis(Quaternion((rest[first + 1] - rest[first]).normalized(), way))
	return Transform3D(_g[first + 2], wrist)


## Closes the fingers: 0 loose, 1 around a handle.
func _hand(side: int, k: float, grip := false) -> void:
	var h: Basis = _g[7 + side * 3]
	for f in 5:
		var first := 23 + side * 15 + f * 3
		var row := 0 if f == 0 else 1
		var axis := _curl[side * 5 + f]
		var sum := 0.0
		for j in 3:
			sum += GRIP[f][j] if grip else lerpf(REST[row][j] * (0.7 + f * 0.15), CLOSED[row][j], k)
			var b := h * Basis(axis, sum)
			if f == 0:
				# The thumb first comes across the palm.
				b = h * Basis(_way[side], (1.0 if side == 0 else -1.0) * (GRIP_THUMB if grip else 0.55 * k)) * Basis(axis, sum)
			_g[first + j] = b


func _leg(first: int, hip: Vector3, ankle: Vector3, toe: Vector3, knee: Vector3) -> void:
	var z := toe.normalized()
	var joints := _bend(hip, ankle + Vector3(0, lift, 0), thigh, shin, knee)
	var k := joints[0]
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
