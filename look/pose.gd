class_name Pose
extends RefCounted
## Where a body is at one moment. All places are in metres in the space of the person.

var hips := Vector3(0, 0.88, 0)
var hips_turn := Vector3()    # lean, turn, tilt (radians, about x, y, z)
var chest_turn := Vector3()
var look := Vector3(0, 1.5, 10)
var head_tilt := 0.0
var level := 0.0              # 1: the eyes stay level, however the body leans
var hand_l := Vector3(0.28, 0.82, 0.06)
var hand_r := Vector3(-0.28, 0.82, 0.06)
var elbow_l := Vector3(0.3, -0.2, -1)
var elbow_r := Vector3(-0.3, -0.2, -1)
var grip_l := Vector3()
var grip_r := Vector3()
var point_l := Vector3()       # where the fingers go. Zero: straight on from the arm
var point_r := Vector3()
var reach_l := 0.0            # how far the shoulder follows the hand
var reach_r := 0.0
var blade_l := Vector3()       # the shoulder blade as it was in a film, turned against the chest
var blade_r := Vector3()
var blades := 0.0             # 1: the shoulder blades are as in the film, 0: they go along with the arm
var loose := 0.0              # how far the wrists may roll the bat about itself: 0 the face stays as it is, 1 it goes as the hands go
var open := 0.0               # how long the front arm of a batter must at least be, as a part of its length
var fist := 0.0               # how far the fingers of empty hands are closed
var foot_l := Vector3(0.11, 0.075, 0)
var foot_r := Vector3(-0.11, 0.075, 0)
var toe_l := Vector3(0.12, 0, 1)
var toe_r := Vector3(-0.12, 0, 1)
var knee_l := Vector3(0.15, 0, 1)
var knee_r := Vector3(-0.15, 0, 1)
var bat_at := Vector3()       # where the top hand holds
var bat_down := Vector3(0, -1, 0)   # from the handle to the toe of the bat
var bat_face := Vector3(0, 0, 1)    # out of the flat side

const PLACES := ["hips", "hips_turn", "chest_turn", "look", "hand_l", "hand_r", "elbow_l", "elbow_r", "grip_l", "grip_r", "point_l", "point_r",
	"foot_l", "foot_r", "toe_l", "toe_r", "knee_l", "knee_r", "bat_at", "bat_down", "bat_face", "blade_l", "blade_r"]


func copy() -> Pose:
	var p := Pose.new()
	p.mix(self, self, 0.0)
	return p


## This pose becomes the way from a to b.
func mix(a: Pose, b: Pose, k: float) -> void:
	hips = a.hips.lerp(b.hips, k)
	hips_turn = a.hips_turn.lerp(b.hips_turn, k)
	chest_turn = a.chest_turn.lerp(b.chest_turn, k)
	look = a.look.lerp(b.look, k)
	head_tilt = lerpf(a.head_tilt, b.head_tilt, k)
	level = lerpf(a.level, b.level, k)
	hand_l = a.hand_l.lerp(b.hand_l, k)
	hand_r = a.hand_r.lerp(b.hand_r, k)
	elbow_l = a.elbow_l.lerp(b.elbow_l, k)
	elbow_r = a.elbow_r.lerp(b.elbow_r, k)
	grip_l = a.grip_l.lerp(b.grip_l, k)
	grip_r = a.grip_r.lerp(b.grip_r, k)
	point_l = a.point_l.lerp(b.point_l, k)
	point_r = a.point_r.lerp(b.point_r, k)
	reach_l = lerpf(a.reach_l, b.reach_l, k)
	reach_r = lerpf(a.reach_r, b.reach_r, k)
	blade_l = a.blade_l.lerp(b.blade_l, k)
	blade_r = a.blade_r.lerp(b.blade_r, k)
	blades = lerpf(a.blades, b.blades, k)
	fist = lerpf(a.fist, b.fist, k)
	loose = lerpf(a.loose, b.loose, k)
	open = lerpf(a.open, b.open, k)
	foot_l = a.foot_l.lerp(b.foot_l, k)
	foot_r = a.foot_r.lerp(b.foot_r, k)
	toe_l = a.toe_l.lerp(b.toe_l, k)
	toe_r = a.toe_r.lerp(b.toe_r, k)
	knee_l = a.knee_l.lerp(b.knee_l, k)
	knee_r = a.knee_r.lerp(b.knee_r, k)
	bat_at = a.bat_at.lerp(b.bat_at, k)
	bat_down = a.bat_down.lerp(b.bat_down, k)
	bat_face = a.bat_face.lerp(b.bat_face, k)


## The same pose for the other hand: left and right change places.
func mirrored() -> Pose:
	var p := Pose.new()
	var m := Vector3(-1, 1, 1)
	var t := Vector3(1, -1, -1)
	p.hips = hips * m
	p.hips_turn = hips_turn * t
	p.chest_turn = chest_turn * t
	p.look = look * m
	p.head_tilt = -head_tilt
	p.level = level
	p.hand_l = hand_r * m
	p.hand_r = hand_l * m
	p.elbow_l = elbow_r * m
	p.elbow_r = elbow_l * m
	p.grip_l = grip_r * m
	p.grip_r = grip_l * m
	p.point_l = point_r * m
	p.point_r = point_l * m
	p.reach_l = reach_r
	p.reach_r = reach_l
	p.blade_l = blade_r * t
	p.blade_r = blade_l * t
	p.blades = blades
	p.fist = fist
	p.loose = loose
	p.open = open
	p.foot_l = foot_r * m
	p.foot_r = foot_l * m
	p.toe_l = toe_r * m
	p.toe_r = toe_l * m
	p.knee_l = knee_r * m
	p.knee_r = knee_l * m
	p.bat_at = bat_at * m
	p.bat_down = bat_down * m
	p.bat_face = bat_face * m
	return p


## What is missing from b to a. Added to b with a falling weight it makes a soft way from one movement into the next.
static func gap(a: Pose, b: Pose) -> Pose:
	var p := Pose.new()
	for k: String in PLACES:
		p.set(k, a.get(k) - b.get(k))
	# Round the shorter way.
	p.hips_turn.y = angle_difference(b.hips_turn.y, a.hips_turn.y)
	p.chest_turn.y = angle_difference(b.chest_turn.y, a.chest_turn.y)
	p.head_tilt = a.head_tilt - b.head_tilt
	p.level = a.level - b.level
	p.reach_l = a.reach_l - b.reach_l
	p.reach_r = a.reach_r - b.reach_r
	p.blades = a.blades - b.blades
	p.fist = a.fist - b.fist
	p.loose = a.loose - b.loose
	p.open = a.open - b.open
	return p


func plus(g: Pose, k: float) -> Pose:
	var p := Pose.new()
	p.hips = hips + g.hips * k
	p.hips_turn = hips_turn + g.hips_turn * k
	p.chest_turn = chest_turn + g.chest_turn * k
	p.look = look + g.look * k
	p.head_tilt = head_tilt + g.head_tilt * k
	p.level = level + g.level * k
	p.hand_l = hand_l + g.hand_l * k
	p.hand_r = hand_r + g.hand_r * k
	p.elbow_l = elbow_l + g.elbow_l * k
	p.elbow_r = elbow_r + g.elbow_r * k
	p.grip_l = grip_l + g.grip_l * k
	p.grip_r = grip_r + g.grip_r * k
	p.point_l = point_l + g.point_l * k
	p.point_r = point_r + g.point_r * k
	p.reach_l = reach_l + g.reach_l * k
	p.reach_r = reach_r + g.reach_r * k
	p.blade_l = blade_l + g.blade_l * k
	p.blade_r = blade_r + g.blade_r * k
	p.blades = clampf(blades + g.blades * k, 0.0, 1.0)
	p.fist = fist + g.fist * k
	p.loose = clampf(loose + g.loose * k, 0.0, 1.0)
	p.open = open + g.open * k
	p.foot_l = foot_l + g.foot_l * k
	p.foot_r = foot_r + g.foot_r * k
	p.toe_l = toe_l + g.toe_l * k
	p.toe_r = toe_r + g.toe_r * k
	p.knee_l = knee_l + g.knee_l * k
	p.knee_r = knee_r + g.knee_r * k
	p.bat_at = bat_at + g.bat_at * k
	p.bat_down = bat_down + g.bat_down * k
	p.bat_face = bat_face + g.bat_face * k
	return p


## The same body when its node has been moved by `v` under it.
func shifted(v: Vector3) -> Pose:
	var p := copy()
	for k: String in ["hips", "look", "hand_l", "hand_r", "foot_l", "foot_r", "bat_at"]:
		p.set(k, p.get(k) - v)
	return p


## The same pose looking another way: everything turned by `a` about the middle of the body.
func turned(a: float) -> Pose:
	var p := copy()
	var b := Basis(Vector3.UP, a)
	for k: String in ["look", "hand_l", "hand_r", "elbow_l", "elbow_r", "grip_l", "grip_r", "point_l", "point_r", "foot_l", "foot_r", "toe_l", "toe_r", "knee_l", "knee_r", "bat_at", "bat_down", "bat_face", "hips"]:
		p.set(k, b * (p.get(k) as Vector3))
	p.hips_turn.y += a
	p.chest_turn.y += a
	return p
