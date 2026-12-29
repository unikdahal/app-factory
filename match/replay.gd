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
	out = int(g._result.out)
	missed = g._result.contact in [BallRule.Contact.MISSED, BallRule.Contact.LEFT]
	if a.is_empty() or g._shot == null:
		shots.assign([{"from": -0.55, "to": 0.55, "kind": "sticks"}])
		swing = null
		n = -1
		_next()
		return
	swing = Swing.new()
	swing.way = over.bat_way
	swing.aim(a[3], a[0], missed)
	var angle: float = a[1]
	var off := angle > 12.0 and angle < 140.0
	# First from the off side, where one sees his face and his hands. Not from the place the ball flies to.
	var one := 24.0 if off else 52.0
	# Then from the other side of the bowler: the face, the chest and the bat that goes round.
	var two := 338.0 if off or absf(angle) > 140.0 else 14.0
	shots.clear()
	if out == BallRule.Out.BOWLED or out == BallRule.Out.LEG:
		# How did it get past him? From the side, slowly, and then the sticks.
		shots.append({"from": -0.40, "to": 0.10, "kind": "hit", "at": one, "turn": 6.0, "far": [4.9, 4.4], "high": [0.80, 0.90], "fov": 34.0})
		shots.append({"from": -0.20, "to": 0.62, "kind": "sticks"})
		n = -1
		_next()
		return
	if out == BallRule.Out.CAUGHT or g._parry_time >= 0.0:
		shots.append({"from": -0.30, "to": 0.10, "kind": "hit", "at": one, "turn": 8.0, "far": [5.0, 4.4], "high": [0.80, 0.95], "fov": 34.0})
		var touch := g._parry_time if g._parry_time >= 0.0 else float(g._result.gather_at)
		var cut := maxf(0.10, touch - 0.54)
		if cut > 0.33:
			shots.append({"from": 0.02, "to": cut, "kind": "ball", "time": 1.4})
		var finish := maxf(touch + 0.46, float(g._result.gather_at) + 0.12)
		shots.append({"from": cut, "to": finish, "kind": "field", "touch": touch})
		n = -1
		_next()
		return
	shots.append({"from": -0.92 if long else -0.44, "to": 0.085, "kind": "hit", "at": one, "turn": 9.0, "far": [5.3, 4.4], "high": [0.80, 0.95], "fov": 34.0})
	shots.append({"from": -0.10, "to": 1.35 if long else 1.05, "kind": "after", "at": two, "turn": -20.0 if long else -12.0, "far": [4.5, 4.1], "high": [0.55, 1.05], "fov": 38.0})
	if long:
		# And as the bowler has seen it.
		shots.append({"from": -0.30, "to": 0.42, "kind": "bowler"})
	if not g._return_card.is_empty() and g._result.gather_at > 0.4:
		var gather := float(g._result.gather_at)
		shots.append({"from": maxf(0.02, gather - 0.65), "to": gather + 0.16, "kind": "field", "touch": gather})
	elif g._path.size() > 20 and (g._result.six or g._result.four):
		# And where it went.
		shots.append({"from": 0.02, "to": minf(float(g._result.rope_at) + 0.55, 4.2), "kind": "ball", "time": 2.1 if long else 1.5})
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
			# A quarter of a second to get slow, and at the hit almost nothing moves any more.
			return lerpf(0.05, 0.85, smoothstep(0.005, 0.25, -s)) if s < 0.0 else lerpf(0.05, 0.32, smoothstep(0.004, 0.06, s))
		"field":
			return lerpf(0.34, 0.94, smoothstep(0.03, 0.32, absf(s - float(shots[n].touch))))
		"sticks", "bowler":
			return lerpf(0.16, 0.62, smoothstep(0.02, 0.22, absf(s - (_sticks_at() if shots[n].kind == "sticks" else 0.0))))
		"after":
			return lerpf(0.16, 0.42, smoothstep(0.0, 0.16, absf(s))) + 0.45 * smoothstep(0.24, 0.60, s)
	return maxf(0.75, (float(shots[n].to) - float(shots[n].from)) / float(shots[n].get("time", 2.1)))


## Goes on by dt. False when it is over.
func step(dt: float) -> bool:
	past += dt
	var c := shots[n]
	if _held > 0.0:
		_held -= dt
	else:
		var before := s
		s += dt * _speed()
		# Include the actual hand contact once even at low frame rates.
		if c.kind == "field" and before < float(c.touch) and s >= float(c.touch):
			s = float(c.touch)
	if s > float(c.to):
		if not _next():
			return false
		c = shots[n]
	var t := g._contact + s
	var field: bool = c.kind in ["field", "ball"] and g._result.gather_at >= 0.0
	if not field or g._who(g._result.fielder) != g.view.bowler:
		g._show_bowler(t)
	g._partner_waits()
	if not field or past <= dt:
		g._idle_people(dt)
	if field:
		g._chase(s, g._flight_at(s), dt, true)
	g.view.show_mark(Vector3(), 0, 0)
	g.view.batter.pace = _speed() if _held <= 0.0 else 0.0
	if swing == null and s > _sticks_at() + 0.08 and out != BallRule.Out.NO:
		g._lets_go(s, true)                       # he looks round at what is left of his sticks
	elif swing == null:
		g._batter_waits(dt)
	elif s < 0.80:
		g.view.pose_solved(swing.at(s))
	else:
		g._lets_go(s, false)
	if s > 0.30 and not missed and out == BallRule.Out.NO and g._once("smile"):
		g.view.batter.face(4)
	_ball(t)
	if c.kind not in ["ball", "field"] and s > -0.10 and g._once("swish"):
		g.sounds.play("air", -7.0, 0.55)
	g.view.squash = maxf(0.0, 1.0 - absf(s) / 0.006) if c.kind == "hit" and not missed else 0.0
	if s >= 0.0 and c.kind == "hit" and not missed and g._once("again"):
		g.sounds.impact(g._result.contact, -1.0, 0.72)
		g._kick = 0.6
	if c.kind == "field":
		_field(float(c.touch))
	elif c.kind == "ball":
		_fly(dt)
	elif c.kind == "sticks":
		_see_sticks()
	elif c.kind == "bowler":
		_from_bowler()
	else:
		_stand(c)
	return true


## When the ball is at the sticks, counted like `s`.
func _sticks_at() -> float:
	return g._at_stumps() - g._contact if g._result.contact != BallRule.Contact.EDGE else 0.16


func _see_sticks() -> void:
	var k := smoothstep(0.0, 1.0, clampf(past / 1.6, 0.0, 1.0))
	g._cam_pos = Vector3((1.75 - 0.2 * k) * g.view.hand, 0.62 + 0.10 * k, 3.7 - 0.35 * k)
	g._cam_look = Vector3(0.02, 0.62, 0.55)
	g._cam_fov = 36.0
	g._aim_camera()
	if s >= _sticks_at() and out == BallRule.Out.BOWLED:
		g.view.break_stumps(s - _sticks_at(), float(g._ball["to"][0]) if missed else 0.0)
		if g._once("again"):
			g.sounds.play("stumps", -2.0, 0.8)


## Long lens from behind the bowler.
func _from_bowler() -> void:
	var k := smoothstep(0.0, 1.0, clampf(past / 1.6, 0.0, 1.0))
	g._cam_pos = Vector3(-0.55 * g.view.hand, 1.55, -11.8 + 0.5 * k)
	g._cam_look = Vector3(0.0, 0.98, 0.0)
	g._cam_fov = 13.5 - 1.0 * k
	g._aim_camera()


var out := 0
var missed := false


func _ball(t: float) -> void:
	if missed or out == BallRule.Out.BOWLED and s >= 0.0:
		var u := s - _sticks_at()
		if u < 0.0 or out != BallRule.Out.BOWLED:
			var p0 := g._ball_place(t) if missed else g._hit_from.lerp(Vector3(0, 0.34, BallRule.STUMPS_Z), clampf(s / 0.16, 0.0, 1.0))
			if out == BallRule.Out.LEG and t > float(g._ball["flight"]) + 0.02:
				p0 = g._ball_place(float(g._ball["flight"]) + 0.02)
				var q := t - float(g._ball["flight"]) - 0.02
				p0.y = maxf(BallRule.BALL_R, minf(p0.y, 0.42) - 4.9 * q * q)
			g.view.place_ball(p0)
		else:
			g.view.place_ball(Vector3(0.05 + 0.8 * u, maxf(BallRule.BALL_R, 0.34 + 0.8 * u - 4.9 * u * u), BallRule.STUMPS_Z + 1.5 * u))
		g.view.draw_streak(PackedVector3Array(), Vector3(), 0.0, Color.WHITE)
		return
	if s < 0.0 or g._path.size() < 2:
		g.view.place_ball(g._ball_place(t))
		g._trail.clear()
		g.view.draw_streak(g._trail, Vector3(), 0.0, Color.WHITE)
		return
	var p := g._flight_at(s)
	var end := (g._path.size() - 1) * float(g._result.step)
	if s >= end:
		if g._result.gather_at >= 0.0:
			p = g._hands_of(g._result.fielder)
		else:
			p = g._past_rope(s)
	var beyond: bool = g._result.four and Vector2(p.x, p.z).length() >= float(g._ground.rope) + 4.0
	g.view.place_ball(p, not beyond)
	g._trace(s, true)


## Side view across the flight so a deflection reads even on a narrow screen.
func _field(touch: float) -> void:
	var at := g._flight_at(touch)
	var line := Vector3(at.x, 0, at.z).normalized()
	var side := Vector3(-line.z, 0, line.x) * g.view.hand
	var age := s - touch
	var ball := g.view.ball.position
	var middle := Vector3(at.x, clampf(at.y * 0.55, 0.84, 1.36), at.z)
	var near := smoothstep(-0.50, -0.09, age)
	var watch := lerpf(0.94, 0.30, near) + 0.36 * smoothstep(0.18, 0.90, age)
	g._cam_look = middle.lerp(ball, watch)
	g._cam_pos = middle + side * (5.4 - 0.35 * near) - line * 4.2 + Vector3.UP * 0.52
	g._cam_fov = lerpf(49.0, 35.0, near)
	g._aim_camera()
	if age >= 0.0 and g._once("replay_hands"):
		g.sounds.play_at("gloves", at, -4.0, 0.86)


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
	var axis := Vector3(sin(a) * g.view.hand, 0, -cos(a))
	var focus := _look
	if c.kind == "hit" and not missed:
		# A square shot reaches beyond the portrait frame. Reserve room on
		# the contact side during the approach, without chasing the ball.
		var side := axis.cross(Vector3.UP)
		var offset := g._hit_from - _look
		var slope := tan(deg_to_rad(float(c.fov) * 0.5)) * g.hud.size.x / maxf(g.hud.size.y, 1.0)
		var margin := (far - offset.dot(axis)) * slope - absf(offset.dot(side))
		var extra := maxf(0.0, 0.29 - margin) * smoothstep(-0.42, -0.08, s)
		focus += side * signf(offset.dot(side)) * extra * 0.35
		far += extra * 0.65 / maxf(0.06, slope)
	g._cam_pos = Vector3(focus.x, 0, focus.z) + axis * far + Vector3(0, lerpf(c.high[0], c.high[1], k), 0)
	g._cam_look = focus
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
