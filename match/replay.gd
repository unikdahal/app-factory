class_name Replay
extends RefCounted
## A good hit once more, as television shows it: the whole movement from the side, very slow where bat and ball meet, then the
## follow-through from another place, and at the end the way of the ball.

var g: OverPlay
var swing: Swing
var shots: Array[Dictionary] = []
var n := -1
var s := 0.0                              # film time, 0 is the moment of the hit
var past := 0.0                           # how long this piece runs already
var _look := Vector3()
var _fov := 40.0
var _held := 0.0


## `long`: the shot that won the match. Otherwise a short one between two balls.
func begin(over: OverPlay, long: bool) -> void:
	g = over
	var a: Array = g._shot_args
	swing = Swing.new()
	swing.way = over.bat_way
	swing.aim(a[3], a[0])
	var angle: float = a[1]
	var off := angle > 12.0 and angle < 140.0
	# First from the off side, where one sees his face and his hands. Not from the place the ball flies to.
	var one := 24.0 if off else 52.0
	# Then from the other side of the bowler: the face, the chest and the bat that goes round.
	var two := 338.0 if off or absf(angle) > 140.0 else 14.0
	shots.clear()
	shots.append({"from": -0.92 if long else -0.44, "to": 0.085, "kind": "hit", "at": one, "turn": 9.0, "far": [5.3, 4.4], "high": [0.80, 0.95], "fov": 34.0})
	shots.append({"from": -0.10, "to": 0.95 if long else 0.62, "kind": "after", "at": two, "turn": -20.0 if long else -12.0, "far": [4.5, 4.1], "high": [1.05, 1.20], "fov": 38.0})
	if long and g._path.size() > 20 and (g._result.six or g._result.four):
		shots.append({"from": 0.02, "to": minf(float(g._result.rope_at) + 0.55, 4.2), "kind": "ball"})
	n = -1
	_next()


func _next() -> bool:
	n += 1
	if n >= shots.size():
		return false
	s = shots[n].from
	past = 0.0
	_held = 0.0
	Rig.cut()
	g.cut_at = Engine.get_process_frames()
	g._trail.clear()
	g._heard.erase("again")
	g._heard.erase("swish")
	g._heard.erase("lets_go")
	return true


## Fast where little happens, and nearly still where the bat meets the ball.
func _speed() -> float:
	match shots[n].kind:
		"hit":
			return lerpf(0.13, 0.80, smoothstep(0.03, 0.26, -s)) if s < 0.0 else 0.13
		"after":
			return lerpf(0.16, 0.42, smoothstep(0.0, 0.16, absf(s))) + 0.40 * smoothstep(0.24, 0.50, s)
	return maxf(0.75, (float(shots[n].to) - float(shots[n].from)) / 2.1)


## Goes on by dt. False when it is over.
func step(dt: float) -> bool:
	past += dt
	var c := shots[n]
	if _held > 0.0:
		_held -= dt
	else:
		s += dt * _speed()
	if s > float(c.to):
		if not _next():
			return false
		c = shots[n]
	var t := g._contact + s
	g._show_bowler(t)
	g._partner_waits()
	g._idle_people(dt)
	g.view.show_mark(Vector3(), 0, 0)
	g.view.batter.pace = _speed() if _held <= 0.0 else 0.0
	if s < 0.80:
		g.view.pose_solved(swing.at(s))
	else:
		g._lets_go(s, false)
	_ball(t)
	if c.kind != "ball" and s > -0.10 and g._once("swish"):
		g.sounds.play("air", -7.0, 0.55)
	if s >= 0.0 and c.kind == "hit" and g._once("again"):
		g.sounds.play("bat_perfect", -1.0, 0.72)
		g._kick = 1.0
		_held = 0.10                      # one breath at the moment of the hit
	if c.kind == "ball":
		_fly(dt)
	else:
		_stand(c)
	return true


func _ball(t: float) -> void:
	if s < 0.0 or g._path.size() < 2:
		g.view.place_ball(g._ball_place(t))
		g._trail.clear()
		g.view.draw_streak(g._trail, Vector3(), 0.0, Color.WHITE)
		return
	var f := s * 60.0
	var i := int(f)
	var p: Vector3
	if i + 1 < g._path.size():
		p = g._path[i].lerp(g._path[i + 1], f - i)
	else:
		p = g._path[g._path.size() - 1] + (g._path[g._path.size() - 1] - g._path[g._path.size() - 2]) * (f - g._path.size() + 1) - Vector3(0, 4.9 * pow((f - g._path.size() + 1) / 60.0, 2.0) if g._result.six else 0.0, 0)
	g.view.place_ball(p, p.y > -0.5)
	# The line begins at the bat. In the pictures near him it is short, so it never lies over his body.
	g._trail.append(p)
	if g._trail.size() > (40 if shots[n].kind == "ball" else 7):
		g._trail.remove_at(0)
	var wide := 0.035 * clampf(g.cam.global_position.distance_to(p) * tan(deg_to_rad(g.cam.fov * 0.5)) / 3.0, 1.0, 4.0)
	g.view.draw_streak(g._trail, g.cam.global_position, wide, Color(1.0, 0.95, 0.75, 0.8))


## A camera on a stand near him, that goes a little round and nearer.
func _stand(c: Dictionary) -> void:
	var k := smoothstep(0.0, 1.0, clampf((s - float(c.from)) / (float(c.to) - float(c.from)), 0.0, 1.0))
	var a := deg_to_rad(float(c.at) + float(c.turn) * k)
	var body := g.view.batter.head_at
	var h := g.view.batter.to_global(Vector3(body.x, 0.0, body.z))
	var tall := lerpf(0.98, 1.14, k) if c.kind == "after" else lerpf(1.0, 0.90, k)
	# In the middle of the picture is not his head but he and his bat together.
	var blade := g.view.batter.transform * (g.view.bat.transform * Vector3(0, -0.45, 0))
	var mid := Vector3(lerpf(h.x, blade.x, 0.32), tall - 0.06, lerpf(h.z, blade.z, 0.32))
	if past < 0.02:
		_look = mid
	_look = _look.lerp(mid, 0.08)
	var far := lerpf(c.far[0], c.far[1], k)
	g._cam_pos = Vector3(_look.x, 0, _look.z) + Vector3(sin(a) * g.view.hand, 0, -cos(a)) * far + Vector3(0, lerpf(c.high[0], c.high[1], k), 0)
	g._cam_look = _look
	g._cam_fov = c.fov
	g._aim_camera()


## High behind him: where did it go?
func _fly(dt: float) -> void:
	var p := g.view.ball.position
	var way := Vector3(p.x, 0, p.z).normalized()
	if past < 0.02:
		_look = p
		_fov = 52.0
	_look = _look.lerp(p, 1.0 - exp(-dt * 9.0))
	var far := Vector2(p.x, p.z).length()
	_fov = lerpf(_fov, lerpf(50.0, 26.0, clampf(far / 40.0, 0.0, 1.0)), 1.0 - exp(-dt * 3.0))
	g._cam_pos = -way * 5.6 + Vector3(way.z, 0, -way.x) * 1.3 + Vector3(0, 2.3 + 0.5 * past, 0)
	g._cam_look = _look + Vector3(0, far * 0.02, 0)
	g._cam_fov = _fov
	g._aim_camera()
