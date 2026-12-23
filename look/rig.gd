class_name Rig
extends Node3D
## One person: a body on 17 bones, posed by hands, feet, hips and chest.
## Arms and legs are solved from where the hands and feet are, so feet stay on the ground
## and hands stay on the bat. Local space: looks along +z, left side is +x.

const NAMES := ["pelvis", "spine", "chest", "neck", "head", "arm_l", "fore_l", "hand_l", "arm_r", "fore_r", "hand_r",
	"leg_l", "shin_l", "foot_l", "leg_r", "shin_r", "foot_r"]
const TALLER := 0.045
const PARENT := [-1, 0, 1, 2, 3, 2, 5, 6, 2, 8, 9, 0, 11, 12, 0, 14, 15]
const ALONG := Vector3(0.6691306, -0.7431448, 0.0)
const SHOULDER := Vector3(0.170, 1.385, -0.004)
const HIPS := Vector3(0, 0.93, 0)
const UPPER := 0.270
const FORE := 0.250
const THIGH := 0.4101
const SHIN := 0.4156

static var _materials := {}
static var _skin: Skin

var skeleton: Skeleton3D
var body: MeshInstance3D
var shadow: MeshInstance3D
var material: ShaderMaterial
var rest: Array[Vector3] = []
## World-free results of the last pose, in the space of this node.
var hand_l := Transform3D()
var hand_r := Transform3D()
var head_at := Vector3()
var _g: Array[Basis] = []


static func rests() -> Array[Vector3]:
	var m := Vector3(-1, 1, 1)
	var arm := SHOULDER
	var fore := SHOULDER + ALONG * UPPER
	var hand := SHOULDER + ALONG * 0.520
	var leg := Vector3(0.088, 0.90, 0)
	var shin := Vector3(0.094, 0.49, 0.006)
	var foot := Vector3(0.098, 0.075, -0.015)
	return [HIPS, Vector3(0, 1.06, 0), Vector3(0, 1.20, 0), Vector3(0, 1.435, -0.010), Vector3(0, 1.505, 0),
		arm, fore, hand, arm * m, fore * m, hand * m, leg, shin, foot, leg * m, shin * m, foot * m]


func setup(mesh_name: String, wear: Array, with_shadow := true) -> Rig:
	rest = rests()
	skeleton = Skeleton3D.new()
	for i in NAMES.size():
		skeleton.add_bone(NAMES[i])
		skeleton.set_bone_parent(i, PARENT[i])
		var at: Vector3 = rest[i] if PARENT[i] < 0 else rest[i] - rest[PARENT[i]]
		skeleton.set_bone_rest(i, Transform3D(Basis(), at))
		skeleton.set_bone_pose_position(i, at)
		_g.append(Basis())
	add_child(skeleton)
	if _skin == null:
		_skin = Skin.new()
		for i in NAMES.size():
			_skin.add_bind(i, Transform3D(Basis(), -rest[i]))
	var mesh: Mesh = load("res://look/baked/%s.res" % mesh_name)
	material = ShaderMaterial.new()
	material.shader = load("res://look/shaders/figure.gdshader")
	Looks.dress(material)
	var colours: Array[Vector3] = []
	for c: Color in wear:
		colours.append(Vector3(c.r, c.g, c.b))
	material.set_shader_parameter("wear", colours)
	body = _part(mesh, material)
	if with_shadow:
		shadow = _part(load("res://look/baked/shade.res"), Looks.shadow_material())
	return self


func _part(mesh: Mesh, mat: Material) -> MeshInstance3D:
	var part := MeshInstance3D.new()
	part.mesh = mesh
	part.skin = _skin
	part.material_override = mat
	part.custom_aabb = AABB(Vector3(-3, -0.2, -3), Vector3(6, 3, 6))
	part.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	skeleton.add_child(part)
	part.skeleton = NodePath("..")
	return part


## 0 calm, 1 happy, 2 sad, 3 wide eyes, 4 shout, 5 effort
func face(which: int) -> void:
	material.set_shader_parameter("face", float(which))


func apply(p: Pose) -> void:
	var hips := Basis.from_euler(p.hips_turn, EULER_ORDER_YXZ)
	var chest := Basis.from_euler(p.chest_turn, EULER_ORDER_YXZ)
	var spine := hips.slerp(chest, 0.5).orthonormalized()
	# The poses were made for a body with shorter legs.
	var root := p.hips + Vector3(0, TALLER, 0)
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
		head = chest * Basis.from_euler(Vector3(pitch, yaw, p.head_tilt), EULER_ORDER_YXZ)
	_g[3] = chest.slerp(head, 0.45).orthonormalized()
	_g[4] = head
	head_at = neck_at + _g[3] * (rest[4] - rest[3]) + head * Vector3(0, 0.14, 0)
	hand_l = _arm(5, chest_at + chest * (rest[5] - rest[2] + Vector3(p.reach_l * 0.05, absf(p.reach_l) * 0.01, p.reach_l * 0.04)), p.hand_l, p.elbow_l, p.grip_l, p.point_l, 1.0)
	hand_r = _arm(8, chest_at + chest * (rest[8] - rest[2] + Vector3(-p.reach_r * 0.05, absf(p.reach_r) * 0.01, p.reach_r * 0.04)), p.hand_r, p.elbow_r, p.grip_r, p.point_r, -1.0)
	_leg(11, root + hips * (rest[11] - rest[0]), p.foot_l, p.toe_l, p.knee_l)
	_leg(14, root + hips * (rest[14] - rest[0]), p.foot_r, p.toe_r, p.knee_r)
	skeleton.set_bone_pose_position(0, root)
	for i in 17:
		var parent: int = PARENT[i]
		var q := _g[i] if parent < 0 else _g[parent].inverse() * _g[i]
		skeleton.set_bone_pose_rotation(i, q.get_rotation_quaternion())


## Where a shoulder is in a pose, without moving any bone.
static func shoulder(p: Pose, side: float) -> Vector3:
	var hips := Basis.from_euler(p.hips_turn, EULER_ORDER_YXZ)
	var chest := Basis.from_euler(p.chest_turn, EULER_ORDER_YXZ)
	var spine := hips.slerp(chest, 0.5)
	return p.hips + Vector3(0, TALLER, 0) + hips * Vector3(0, 0.13, 0) + spine * Vector3(0, 0.14, 0) + chest * Vector3((SHOULDER.x + 0.05) * side, SHOULDER.y - 1.20, 0.04)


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


func _arm(first: int, shoulder: Vector3, target: Vector3, pole: Vector3, grip: Vector3, point: Vector3, side: float) -> Transform3D:
	var joints := _bend(shoulder, target, UPPER, FORE, pole)
	var elbow := joints[0]
	var wrist := joints[1]
	var along := Vector3(ALONG.x * side, ALONG.y, 0)
	# At rest the elbow points back.
	var r0 := _frame(along, Vector3(0, 0, -1)).inverse()
	var hint := (elbow - (shoulder + wrist) * 0.5)
	if hint.length_squared() < 0.00004:
		hint = pole
	_g[first] = _frame(elbow - shoulder, hint) * r0
	_g[first + 1] = _frame(wrist - elbow, hint) * r0
	# The hand goes on from the arm, or closes around a handle that lies along `grip`.
	if grip.length_squared() > 0.001:
		var line := (wrist - elbow).normalized()
		var g := grip.normalized()
		var dir := (line - g * line.dot(g) * 0.75).normalized() if point.length_squared() < 0.001 else (point.normalized() + line * 0.25).normalized()
		_g[first + 2] = _frame(dir, -g) * r0
	else:
		_g[first + 2] = _g[first + 1]
	return Transform3D(_g[first + 2], wrist)


func _leg(first: int, hip: Vector3, ankle: Vector3, toe: Vector3, knee: Vector3) -> void:
	var joints := _bend(hip, ankle, THIGH, SHIN, knee)
	var k := joints[0]
	var a := joints[1]
	var down := Vector3(0, -1, 0)
	var r0 := _frame(down, Vector3(0, 0, 1)).inverse()
	var hint := k - (hip + a) * 0.5
	if hint.length_squared() < 0.00004:
		hint = knee
	# Knees point where the hint says, also when the leg is straight.
	hint = hint.normalized() * 0.5 + knee.normalized()
	_g[first] = _frame(k - hip, hint) * r0
	_g[first + 1] = _frame(a - k, hint) * r0
	# The foot: toe is its direction, with height for standing on the toes.
	var z := toe.normalized()
	var x := Vector3(0, 1, 0).cross(z).normalized()
	_g[first + 2] = Basis(x, z.cross(x), z)
