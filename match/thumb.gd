class_name Thumb
extends RefCounted
## Reads one thumb. Gives it times and places, get back a stroke.
## All times are in ms on one clock, all lengths in dp, so every phone counts the same.

enum Mode { FLICK, HOLD, EASY }

const START_DP := 10.0
const START_WITHIN := 60.0
const TAP_MS := 230.0

var mode := Mode.FLICK
var dp := 1.0                        # pixels in one dp
var down := false
var down_at := 0.0
var down_pos := Vector2()
var pos := Vector2()
var started := false                 # a flick is under way
var start_at := 0.0
var origin := Vector2()
var size := 0.0
var angle := 0.0                     # degrees on the screen: 0 up, plus right
var _trail: Array = []


func begin() -> void:
	started = false
	size = 0.0
	_trail.clear()
	if down:
		_trail.append([down_at, pos])


## Feed one sample. kind: 0 down, 1 up, 2 move, 3 cancelled.
## Returns "" or what has happened: "down", "start", "tap", "up", "let_go".
func feed(kind: int, at: float, p: Vector2) -> String:
	match kind:
		0:
			down = true
			down_at = at
			down_pos = p
			pos = p
			if not started:
				_trail = [[at, p]]
			return "down"
		2:
			if not down:
				return ""
			var before := pos
			var before_at: float = _trail[-1][0] if not _trail.is_empty() else at
			pos = p
			if mode != Mode.FLICK:
				_aim(down_pos, p)
				_trail = [[at, p]]
				return ""
			if started:
				_grow(p)
				return ""
			while not _trail.is_empty() and _trail[0][0] < at - START_WITHIN:
				_trail.pop_front()
			for s: Array in _trail:
				var o: Vector2 = s[1]
				var far := o.distance_to(p) / dp
				if far >= START_DP:
					# The exact moment lies between the last sample and this one.
					var near_ := o.distance_to(before) / dp
					var k := clampf((START_DP - near_) / maxf(far - near_, 0.001), 0.0, 1.0)
					start_at = lerpf(before_at, at, k)
					origin = o
					started = true
					_grow(p)
					return "start"
			_trail.append([at, p])
			return ""
		3:
			# Cancellation coordinates may be unrelated to the last real sample.
			if not down:
				return ""
			down = false
			_trail.clear()
			return "up"
		1:
			if not down:
				return ""
			# A short flick can cross the threshold only on the final sample.
			# Use the same interpolation and drift limit as an ordinary move.
			if mode == Mode.FLICK and not started and feed(2, at, p) == "start":
				down = false
				return "start"
			down = false
			pos = p
			if mode == Mode.HOLD:
				_aim(down_pos, p)
				start_at = at
				return "let_go"
			if started:
				_grow(p)
				return "up"
			if mode == Mode.FLICK and at - down_at < TAP_MS and down_pos.distance_to(p) / dp < START_DP:
				start_at = at
				return "tap"
			return "up"
	return ""


func _aim(from: Vector2, p: Vector2) -> void:
	var v := (p - from) / dp
	size = v.length()
	if size > 4.0:
		angle = rad_to_deg(atan2(v.x, -v.y))


## The flick is as long as its farthest point.
func _grow(p: Vector2) -> void:
	var v := (p - origin) / dp
	var l := v.length()
	if l > size:
		size = l
		angle = rad_to_deg(atan2(v.x, -v.y))


## Whole numbers go into the rules, so that a saved ball is exactly the same ball again.
func stroke() -> Dictionary:
	return {"stroke": BallRule.stroke_of(size), "angle": roundf(angle * 10.0) / 10.0, "size": roundf(size * 10.0) / 10.0}
