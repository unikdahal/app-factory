class_name Motion
extends RefCounted
## A finished movement of a bowler or a fielder. For a height between two that are kept, both are blended.

var _a: Clip
var _b: Clip
var _k := 0.0


static func of(name_: String) -> Motion:
	var m := Motion.new()
	m._a = MoveLibrary.body(name_)
	return m


static func between(name_: String, heights: Array, high: float) -> Motion:
	var m := Motion.new()
	var i := 0
	while i < heights.size() - 2 and high > heights[i + 1]:
		i += 1
	m._a = MoveLibrary.body("%s/%d" % [name_, i])
	m._b = MoveLibrary.body("%s/%d" % [name_, i + 1])
	m._k = clampf((high - heights[i]) / (heights[i + 1] - heights[i]), 0.0, 1.0)
	return m


func at(t: float) -> Pose:
	var r := _a.at(t)
	if _b != null and _k > 0.0:
		r = Clip.between(r, _b.at(t), _k)
	return Clip.body_pose(r)


## When it begins and when it ends.
func span() -> Vector2:
	return Vector2(_a._times[0], _a._times[-1])
