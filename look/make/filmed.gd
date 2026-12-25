extends SceneTree
## Shots that follow a real one. A program outside of the game looks at a film picture by picture and finds the bones; this turns
## those bones into finished movements of the library: for every height and line of the ball that the shot can meet, beginning in our own
## stance. Feet only change their place while they are in the air.
## godot --headless --path . -s look/make/filmed.gd -- from=/folder/with/shots only=cover_drive

## What comes out of which film. `way`: the direction the ball took there; `turn`: how much of the difference the whole body turns with,
## the rest is done by the bat; `after`/`before`: how the time of the film runs around the hit, [how far the film may go on, how fast it
## fades]; `lean`: the trunk goes back under a ball that shall fly; `quick`: the hands come through faster; `short`: size of the step.
const FROM := {
	"cover_drive": {"film": "cover_drive", "front": Vector3(-0.07, 0.00, 0.00), "still": 0.72, "eyes": 48.0, "deep": 0.03},
	"straight_drive": {"film": "cover_drive", "front": Vector3(-0.10, 0.00, 0.00), "way": 0.0, "turn": 0.72, "high": 0.10, "still": 0.74, "eyes": 0.0, "deep": 0.05},
	"on_drive": {"film": "cover_drive", "yorker": Vector3(-0.16, 0, 0), "way": -28.0, "turn": 0.66, "high": -0.12, "still": 0.72, "eyes": -32.0, "deep": 0.075, "toe": 30.0, "open": [22.0, 0.0, 0.30]},
	"square_drive": {"film": "cover_drive", "way": 74.0, "turn": 0.8, "low": 0.55, "still": 0.72, "eyes": 74.0, "deep": 0.10, "roll": [-18.0, 0.02, 0.20]},
	"push": {"film": "cover_drive", "front": Vector3(-0.26, 0.00, 0.00), "tall": 0.05, "up": 1, "way": 30.0, "turn": 0.75, "after": [0.045, 0.10], "soft": 0.62, "relax": 0.16, "eyes": 30.0, "still": 0.5},
	"block": {"film": "cover_drive", "up": 1, "way": 8.0, "turn": 0.7, "after": [0.012, 0.05], "soft": 0.40, "close": 0.04, "relax": 0.18, "press": 4.0, "front": Vector3(-0.11, 0.00, 0.00)},
	"lofted_straight": {"film": "cover_drive", "front": Vector3(-0.12, 0.00, 0.00), "way": 0.0, "turn": 0.70, "lean": 0.20, "quick": 1.22, "high": 0.22, "still": 0.75, "eyes": 0.0},
	"lofted_on": {"film": "cover_drive", "front": Vector3(-0.12, 0.00, 0.00), "way": -30.0, "turn": 0.64, "lean": 0.18, "quick": 1.22, "round": 0.5, "still": 0.75, "eyes": -30.0, "open": [34.0, 0.0, 0.28]},
	"inside_out": {"film": "cover_drive", "way": 40.0, "turn": 0.7, "lean": 0.16, "quick": 1.20, "room": 0.16, "still": 0.75, "eyes": 40.0, "front": Vector3(-0.08, 0.00, -0.24), "back": Vector3(0, 0, -0.12)},
	"flick": {"film": "cover_drive", "way": -60.0, "turn": 0.68, "after": [0.20, 0.16], "short": 0.8, "tall": 0.03, "still": 0.55, "eyes": -66.0, "roll": [34.0, -0.03, 0.12], "front": Vector3(-0.10, 0.00, 0.05), "finish": [[0.23, Vector3(0.44, -0.10, -0.22), Vector3(0.40, 0.20, -0.90), Vector3(-0.50, -0.60, -0.40)], [0.44, Vector3(0.20, -0.26, -0.44), Vector3(-0.30, 0.30, -0.90), Vector3(-0.35, -0.90, -0.18)]]},
	"pick_up": {"film": "cover_drive", "way": -62.0, "turn": 0.68, "lean": 0.16, "quick": 1.2, "short": 0.8, "tall": 0.03, "still": 0.65, "eyes": -66.0, "open": [40.0, -0.04, 0.28], "front": Vector3(0, 0, -0.10)},
	"glance": {"film": "cover_drive", "yorker": Vector3(-0.20, 0, 0), "still": 0.55, "up": 2, "enter": [-0.55, -0.19], "steps": [Vector2(-0.46, -0.12), Vector2(-0.54, -0.18)], "way": -74.0, "turn": 0.60, "after": [0.050, 0.10], "soft": 0.62, "short": 0.6, "tall": 0.05, "relax": 0.16, "eyes": -112.0, "roll": [18.0, -0.08, 0.10], "open": [22.0, 0.0, 0.25]},
	"back_punch": {"film": "cover_drive", "up": 1, "way": 20.0, "turn": 0.75, "after": [0.060, 0.11], "soft": 0.85, "short": 0.42, "tall": 0.10, "lean": 0.16, "stay": -0.26, "back": Vector3(-0.14, 0, 0), "relax": 0.10, "eyes": 20.0},
	"helicopter": {"film": "cover_drive", "still": 0.6, "way": -38.0, "turn": 0.68, "lean": 0.14, "quick": 1.30, "spin": 1.0, "tall": 0.05, "front": Vector3(0, 0, -0.22)},
	"slog_sweep": {"film": "slog_sweep", "stand": 0.0, "still": 0.95, "end": 0.24, "relax": 0.06},
	# Down on the back knee as in the sweep, but the bat goes its own way: under the ball and over the front shoulder, or from leg to off.
	"scoop": {"film": "slog_sweep", "stand": 0.55, "way": -72.0, "after": [0.05, 0.12], "tall": 0.04, "arms": [
		[-0.13, Vector3(0.24, -0.46, 0.26), Vector3(0.86, -0.50, 0.06), Vector3(0.50, 0.86, 0.0)],
		[0.0, Vector3(0.32, -0.40, 0.18), Vector3(0.87, -0.49, 0.0), Vector3(0.49, 0.87, 0.0)],
		[0.07, Vector3(0.34, -0.20, 0.10), Vector3(0.94, 0.28, -0.12), Vector3(-0.28, 0.95, 0.0)],
		[0.15, Vector3(0.24, 0.04, -0.02), Vector3(0.40, 0.88, -0.20), Vector3(-0.90, 0.42, 0.0)],
		[0.27, Vector3(0.10, 0.14, -0.12), Vector3(-0.62, 0.66, -0.40), Vector3(-0.70, -0.70, 0.0)]], "arms_from": -0.40, "front": Vector3(0, 0, 0.26)},
	"ramp": {"film": "slog_sweep", "kneel": 1.0, "way": -72.0, "after": [0.03, 0.12], "tall": 0.12, "arms": [
		[-0.13, Vector3(0.24, -0.42, 0.24), Vector3(0.90, -0.42, 0.06), Vector3(0.42, 0.90, 0.0)],
		[0.0, Vector3(0.32, -0.34, 0.18), Vector3(0.92, -0.38, 0.0), Vector3(0.38, 0.92, 0.0)],
		[0.09, Vector3(0.33, -0.20, 0.13), Vector3(0.97, 0.18, -0.08), Vector3(-0.18, 0.97, 0.0)],
		[0.22, Vector3(0.28, -0.08, 0.08), Vector3(0.74, 0.64, -0.16), Vector3(-0.66, 0.74, 0.0)]], "arms_from": -0.40},
	"reverse_sweep": {"film": "slog_sweep", "kneel": 1.0, "way": -72.0, "after": [0.05, 0.12], "arms": [
		[-0.115, Vector3(0.26, -0.34, -0.10), Vector3(0.52, 0.10, -0.85), Vector3(0.60, 0.30, 0.55)],
		[0.0, Vector3(0.40, -0.40, 0.16), Vector3(0.86, -0.42, 0.28), Vector3(-0.28, 0.05, 0.95)],
		[0.075, Vector3(0.34, -0.28, 0.32), Vector3(0.16, 0.06, 0.98), Vector3(-0.96, 0.10, 0.16)],
		[0.26, Vector3(0.14, -0.04, 0.30), Vector3(-0.62, 0.58, 0.52), Vector3(-0.60, -0.10, -0.75)]], "arms_from": -0.38},
	"sweep": {"film": "slog_sweep", "kneel": 1.0, "still": 0.85, "way": -98.0, "turn": 0.6, "after": [0.22, 0.20]},
	"cut": {"film": "cut", "still": 0.55, "calm": 0.94, "quick": 1.13, "end": 0.27, "stay": -0.18, "tall": 0.09, "long": 0.04, "back": Vector3(-0.14, 0, 0.08), "eyes": 95.0, "roll": [-14.0, 0.04, 0.22], "finish": [[0.31, Vector3(0.36, -0.04, -0.10), Vector3(0.44, 0.12, -0.89), Vector3(-0.72, 0.55, -0.30)], [0.52, Vector3(0.18, 0.04, -0.26), Vector3(-0.44, 0.38, -0.81), Vector3(-0.70, 0.40, 0.55)]]},
	"slash": {"film": "cut", "still": 0.55, "calm": 0.94, "end": 0.25, "stay": -0.10, "way": 84.0, "turn": 0.8, "tall": 0.12, "quick": 1.15, "high": 0.35, "lean": 0.10, "long": 0.02, "finish": [[0.27, Vector3(0.36, 0.14, 0.06), Vector3(0.42, 0.78, -0.45), Vector3(-0.72, 0.58, 0.38)], [0.46, Vector3(0.16, 0.32, -0.10), Vector3(-0.62, 0.66, -0.42), Vector3(-0.62, -0.72, -0.20)]], "toes": 0.05, "eyes": 84.0},
	"upper_cut": {"film": "cut", "end": 0.17, "stay": 0.0, "way": 118.0, "turn": 0.35, "tall": 0.15, "lean": 0.24, "high": 0.5, "toes": 0.05, "back": Vector3(-0.12, 0, 0), "eyes": 118.0},
	"late_cut": {"film": "cut", "stay": -0.02, "way": 125.0, "turn": 0.35, "tall": 0.05, "soft": 0.7, "after": [0.14, 0.13], "eyes": 125.0, "roll": [-16.0, -0.06, 0.12], "relax": 0.14},
	"pull": {"film": "pull", "quick": 1.04, "stay": -0.12, "wide": 0.10, "plant": 0.02, "stands": -0.30, "untwist": 0.55, "long": 0.04, "eyes": -95.0, "front": Vector3(0.10, 0, -0.24), "back": Vector3(-0.04, 0, 0.08)},
	"hook": {"film": "pull", "stay": -0.18, "wide": 0.12, "plant": 0.02, "stands": -0.30, "way": -112.0, "turn": 0.8, "lean": 0.12, "quick": 1.12, "high": 0.10, "untwist": 0.55, "long": 0.03, "eyes": -115.0, "front": Vector3(0.06, 0, -0.26), "back": Vector3(-0.08, 0, 0.12)},
}

const Workshop := preload("res://look/make/library.gd")
const BONES := 63
const GROUND := 0.0095                   # the ground of the films lies a little lower than ours

var view: StreetView
var r: Rig
var _t := PackedFloat32Array()
var _rows: Array = []
var _hit := Vector3()
var _off := [0.0, 0.0]


func _initialize() -> void:
	go.call_deferred()


func go() -> void:
	var folder := "/home/claude/shots"
	var only := []
	for s in OS.get_cmdline_user_args():
		if s.begins_with("from="): folder = s.substr(5)
		if s.begins_with("only="): only = Array(s.substr(5).split(","))
	view = StreetView.new()
	root.add_child(view)
	view.build()
	view.slack = -0.004
	r = view.batter
	Clock.fixed = true
	Clock.now = 1000.0
	await process_frame
	var lib := load("res://look/library/shots.res") as MoveLibrary
	var clips: Dictionary = lib.clips.duplicate()
	var shop = Workshop.new()
	shop.view = view
	shop.r = r
	var now := ""
	for name_: String in (only if not only.is_empty() else FROM.keys()):
		how = FROM[name_]
		if how.film != now:
			now = how.film
			read("%s/%s/anim.bin" % [folder, now])
			_first = _rows.duplicate()
		_rows = _first.duplicate()
		_recut()
		for j: Dictionary in Workshop.jobs():
			if j.name != name_:
				continue
			var key := "%s/%d/%d" % [j.name, j.h, j.z]
			if how.has("up"):
				# To a high ball he doesn't go forward: he stands up tall on his back foot.
				var k: float = [0.0, 0.0, 0.45, 1.0][j.h]
				how = FROM[name_].duplicate()
				if k > 0.0:
					how.tall = lerpf(float(how.get("tall", 0.0)), 0.13, k)
					how.unbow = 0.42 * k
					how.short = lerpf(float(how.get("short", 1.0)), 0.68, k)
					how.stay = lerpf(0.10, -0.20, k)
					how.steps = [Vector2(-0.38, -0.17), Vector2(-0.52, -0.31)]
				_rows = _first.duplicate()
				_recut()
			if how.has("deep") or FROM[name_].has("deep"):
				# A ball above the shoe is still played from a bent front knee.
				how = FROM[name_].duplicate()
				how.tall = float(how.get("tall", 0.0)) - float(how.deep) * [0.0, 1.0, 1.15, 1.3][j.h]
				_rows = _first.duplicate()
				_recut()
			if FROM[name_].has("yorker"):
				# A ball at the shoe: the front foot stays out of its way.
				how = how.duplicate()
				how.front = (FROM[name_].get("front", Vector3()) as Vector3) + (FROM[name_].yorker as Vector3 if j.h == 0 else Vector3())
				_rows = _first.duplicate()
				_recut()
			var ball := Vector3(0, Workshop.HEIGHTS[j.h], Workshop.LINES[j.z])
			ball.x = _forward() - _reach_out(ball)[0].x
			var was := MoveLibrary.shot(j.name, j.h, j.z)
			var poses := make(was if was != null else MoveLibrary.shot("cover_drive", 1, 1), ball)
			var m: Dictionary = shop.measure(poses, ball, poses[_mid()])
			clips[key] = m.clip
			print("%-16s x=%.2f y=%.2f z=%5.2f  wrist %.2f  tip %.2f  ribs %.3f  short %.3f  shake %.0f  %s" % [j.name, ball.x, ball.y, ball.z, m.wrist, m.tip, m.ribs, m.short, m.shake, str(m.when)])
	shop.free()
	# What no ball asks for any more is thrown away.
	var asked := {}
	for j: Dictionary in Workshop.jobs():
		asked["%s/%d/%d" % [j.name, j.h, j.z]] = true
	for key: String in clips.keys():
		if not asked.has(key):
			clips.erase(key)
	var out := MoveLibrary.new()
	out.clips = clips
	ResourceSaver.save(out, "res://look/library/shots.res", ResourceSaver.FLAG_COMPRESS)
	print("LIBRARY ", clips.size())
	quit()


static func _mid() -> int:
	var t := Clip.moments()
	var b := 0
	for i in t.size():
		if absf(t[i]) < absf(t[b]):
			b = i
	return b


## The film: bones -> poses, one for each moment of the film.
func read(path: String) -> void:
	var f := FileAccess.open(path, FileAccess.READ)
	var n := f.get_32()
	var w := f.get_32()
	var d := f.get_buffer(n * w * 4).to_float32_array()
	_t = PackedFloat32Array()
	_rows = []
	_off = [0.0, 0.0]
	var up := Vector3(0, GROUND, 0)
	var bows := []
	for i in n:
		var o := i * w
		var v := func(k: int) -> Vector3: return Vector3(d[o + k], d[o + k + 1], d[o + k + 2])
		var place := func(b: int) -> Vector3: return (v.call(10 + b * 12 + 9) as Vector3) + up
		var turn := func(b: int) -> Basis:
			var q := o + 10 + b * 12
			return Basis(Vector3(d[q], d[q + 3], d[q + 6]), Vector3(d[q + 1], d[q + 4], d[q + 7]), Vector3(d[q + 2], d[q + 5], d[q + 8])).orthonormalized()
		var p := Pose.new()
		var hips: Basis = turn.call(0)
		var chest: Basis = turn.call(2)
		var head: Basis = turn.call(4)
		p.hips_turn = hips.get_euler(EULER_ORDER_YXZ)
		p.chest_turn = chest.get_euler(EULER_ORDER_YXZ)
		p.hips = place.call(0) - Vector3(0, r.rise - 0.03, 0) + hips * (Vector3(0, r.rest[11].y, r.rest[11].z) - r.rest[0])
		p.look = (place.call(3) as Vector3) + Vector3(0, 0.15, 0) + head.z * 6.0
		p.foot_l = place.call(13) - Vector3(0, r.lift, 0)
		p.foot_r = place.call(16) - Vector3(0, r.lift, 0)
		p.toe_l = (turn.call(13) as Basis).z
		p.toe_r = (turn.call(16) as Basis).z
		p.knee_l = ((place.call(12) as Vector3) - ((place.call(11) as Vector3) + place.call(13)) * 0.5).normalized() + 0.35 * Vector3(p.toe_l.x, 0, p.toe_l.z).normalized()
		p.knee_r = ((place.call(15) as Vector3) - ((place.call(14) as Vector3) + place.call(16)) * 0.5).normalized() + 0.35 * Vector3(p.toe_r.x, 0, p.toe_r.z).normalized()
		p.bat_at = v.call(1) + up
		p.bat_down = (v.call(4) as Vector3).normalized()
		p.bat_face = (v.call(7) as Vector3).normalized()
		p.hand_l = place.call(7)
		p.hand_r = place.call(10)
		p.point_l = (turn.call(7) as Basis) * r._way[0]
		p.point_r = (turn.call(10) as Basis) * r._way[1]
		# Not made to length one yet: a straight arm says little about where its elbow points.
		p.elbow_l = (place.call(6) as Vector3) - ((place.call(5) as Vector3) + place.call(7)) * 0.5
		p.elbow_r = (place.call(9) as Vector3) - ((place.call(8) as Vector3) + place.call(10)) * 0.5
		p.grip_l = p.bat_down
		p.grip_r = p.bat_down
		p.blades = 1.0
		p.blade_l = (chest.inverse() * (turn.call(17) as Basis)).get_euler(EULER_ORDER_YXZ)
		p.blade_r = (chest.inverse() * (turn.call(18) as Basis)).get_euler(EULER_ORDER_YXZ)
		for side in 2:
			_off[side] = maxf(_off[side], r.shoulder(p, 1.0 if side == 0 else -1.0).distance_to(place.call(5 + side * 3)))
		_t.append(d[o])
		bows.append([p.elbow_l, p.elbow_r])
		_rows.append(Clip.row(p))
	for side in 2:
		for i in n:
			var sum := Vector3()
			for e in range(maxi(0, i - 9), mini(n, i + 10)):
				sum += (bows[e][side] as Vector3) * exp(-0.5 * pow((e - i) / 3.0, 2.0))
			sum = sum.normalized()
			for c in 3:
				_rows[i][51 + side * 3 + c] = sum[c]
	var mid := Clip.pose(_film(0.0))
	_hit = mid.bat_at + mid.bat_down * 0.62 + mid.bat_face * 0.055
	print("FILM ", path, " ", n, " pictures ", _t[0], " .. ", _t[n - 1], " ball at ", _hit, " shoulders off by ", _off)


var how := {}
var _done := false                       # the time of this recipe is already in the rows
var _first: Array = []
const FILM_WAY := {"cover_drive": 48.0, "slog_sweep": -72.0, "pull": -90.0, "cut": 95.0}


## The time of the film for a time of the shot.
func _when(t: float) -> float:
	if _done:
		return t
	if t > 0.0:
		if how.has("after"):
			return how.after[0] * (1.0 - exp(-t / float(how.after[1])))
		var u := t * lerpf(float(how.get("calm", how.get("quick", 1.0))), 1.0, smoothstep(0.08, 0.35, t))
		if how.has("end") and u > float(how.end) - 0.10:
			u = float(how.end) - 0.10 * exp(-(u - float(how.end) + 0.10) / 0.10)      # he comes to rest there
		return u
	# Soft hands: the bat comes to the ball and is already slow there.
	var v: float = how.get("soft", how.get("quick", 1.0))
	return t * lerpf(v, 1.0, smoothstep(0.05, 0.30, -t))


## Another shot out of the same film.
func _recut() -> void:
	var by := deg_to_rad(float(how.get("way", FILM_WAY[how.film])) - float(FILM_WAY[how.film]))
	var body := -by * float(how.get("turn", 1.0))
	var hands := -by * (1.0 - float(how.get("turn", 1.0)))
	var out := []
	var c := Vector3(_hit0().x, 0, _hit0().z)
	_done = false
	for i in _t.size():
		# With arms of its own the body follows the film at the pace of the recipe, and the arms go on in their own time.
		var p := Clip.pose(_film(_when(_t[i])) if how.has("arms") else _rows[i])
		_shift(p, -c, true)
		p = p.turned(body)
		p.blades = 1.0
		_shift(p, c, true)
		# The feet turn less than what is above them.
		var back := Basis(Vector3.UP, -body * float(how.get("feet", 0.55)))
		var under := Vector3(p.hips.x, 0, p.hips.z)
		for k: String in ["foot_l", "foot_r"]:
			var f: Vector3 = p.get(k)
			p.set(k, under + back * (f - under))
		for k: String in ["toe_l", "toe_r", "knee_l", "knee_r"]:
			p.set(k, back * (p.get(k) as Vector3))
		var short := float(how.get("short", 1.0))
		if short != 1.0:
			for k: String in ["foot_l", "foot_r"]:
				var f: Vector3 = p.get(k)
				var by_ := (f - under) * (short - 1.0)
				p.set(k, f + Vector3(by_.x, 0, by_.z * 0.5))
		var wide := float(how.get("wide", 0.0))
		p.foot_l.z -= wide
		p.foot_r.z += wide * 0.7
		# Where he puts his feet for this shot and for no other.
		p.foot_l += how.get("front", Vector3())
		p.foot_r += how.get("back", Vector3())
		var t := _t[i]
		# The front foot opens to where the ball goes.
		if how.has("toe"):
			var b0 := Basis(Vector3.UP, deg_to_rad(float(how.toe)))
			p.toe_l = b0 * p.toe_l
			p.knee_l = Basis(Vector3.UP, deg_to_rad(float(how.toe)) * 0.6) * p.knee_l
		# Nearer to the bat with the whole body: bat and pad are one.
		if how.has("close"):
			for k: String in ["hips", "look", "foot_l", "foot_r"]:
				p.set(k, (p.get(k) as Vector3) + Vector3(float(how.close), 0, 0))
		# Chest and hips stay together: nobody's back turns like a screw.
		if how.has("untwist"):
			p.hips_turn.y = lerp_angle(p.hips_turn.y, p.chest_turn.y, float(how.untwist))
		var near := smoothstep(-0.22, -0.02, t) * (1.0 - smoothstep(0.03, 0.165, t))
		var tall := float(how.get("tall", 0.0))
		if tall != 0.0:
			_shift(p, Vector3(0, tall, 0), false)
		if how.has("kneel"):
			# Down on the back knee: the hips sink over it, the shin lies behind and the front shin stands.
			var k_ := smoothstep(-0.36, -0.13, t) * (1.0 - smoothstep(0.55, 1.0, t)) * float(how.kneel)
			_shift(p, Vector3(0, minf(0.0, 0.55 - p.hips.y) * k_, 0), false)
			p.foot_l.x = lerpf(p.foot_l.x, maxf(p.foot_l.x, p.hips.x + 0.37), k_)
			p.foot_r = p.foot_r.lerp(Vector3(p.hips.x - 0.37, 0.125, p.foot_r.z), k_)
			p.knee_r = p.knee_r.normalized().lerp(Vector3(0.72, -0.70, 0.10), k_)
		var lean := float(how.get("lean", 0.0)) * smoothstep(-0.16, 0.10, t)
		if lean != 0.0:
			_bow(p, -lean)
		var unbow := float(how.get("unbow", 0.0)) * smoothstep(-0.34, -0.08, t)
		if unbow != 0.0:
			_bow(p, -unbow)
		var low := float(how.get("low", 0.0)) * smoothstep(-0.20, -0.01, t) * (1.0 - smoothstep(0.10, 0.45, t))
		if low != 0.0:
			_swing(p, _between_shoulders(p), Basis(Vector3(1, 0, 0), -low * 0.55))      # the bat flatter, out to the side
		if how.has("arms"):
			_own_arms(p, t)
		var long := float(how.get("long", 0.0)) * smoothstep(-0.24, -0.06, t) * (1.0 - smoothstep(0.05, 0.24, t))
		if long != 0.0:
			# Long arms at the hit.
			var out_ := ((p.hand_l + p.hand_r) * 0.5 - _between_shoulders(p)).normalized() * long
			for k: String in ["bat_at", "hand_l", "hand_r"]:
				p.set(k, (p.get(k) as Vector3) + out_)
		if how.has("press"):
			# The handle is in front of the blade: the ball goes down.
			var s_ := _sweet(p)
			var b1 := Basis(Vector3(0, 0, 1), -deg_to_rad(float(how.press)) * smoothstep(-0.16, -0.02, t))
			for k: String in ["bat_at", "hand_l", "hand_r"]:
				p.set(k, s_ + b1 * ((p.get(k) as Vector3) - s_))
			for k: String in ["bat_down", "bat_face", "point_l", "point_r"]:
				p.set(k, b1 * (p.get(k) as Vector3))
		if how.has("toes"):
			# Up on the toes, and for a moment off the ground.
			var up_ := float(how.toes) * smoothstep(-0.06, 0.04, t) * (1.0 - smoothstep(0.20, 0.42, t))
			_shift(p, Vector3(0, up_, 0), false)
			p.foot_l.y += up_
			p.foot_r.y += up_
			p.toe_l.y -= up_ * 9.0
			p.toe_r.y -= up_ * 9.0
		if hands != 0.0:
			_swing(p, _between_shoulders(p), Basis(Vector3.UP, hands * near))
		var high := float(how.get("high", 0.0)) * smoothstep(0.05, 0.35, t)
		if high != 0.0:
			_swing(p, _between_shoulders(p), Basis(Vector3(0, 0, 1), high))
		if how.has("open"):
			# Hips and chest turn after the ball: [degrees of the chest, from, to]
			var o := deg_to_rad(float(how.open[0])) * smoothstep(float(how.open[1]), float(how.open[2]), t)
			var c_ := Vector3(p.hips.x, 0, p.hips.z)
			p.hips_turn.y += o * 0.6
			p.chest_turn.y += o
			_swing(p, c_, Basis(Vector3.UP, o))
		if how.has("roll"):
			# The wrists turn the bat over: [degrees, from, to], plus closes the face.
			var a_ := deg_to_rad(float(how.roll[0])) * smoothstep(float(how.roll[1]), float(how.roll[2]), t)
			var b_ := Basis(p.bat_down.normalized(), a_)
			p.bat_face = b_ * p.bat_face
			p.hand_l = p.bat_at + b_ * (p.hand_l - p.bat_at)
			p.hand_r = p.bat_at + b_ * (p.hand_r - p.bat_at)
			p.point_l = b_ * p.point_l
			p.point_r = b_ * p.point_r
		if how.has("finish"):
			_own_arms(p, t, how.finish)
		if how.has("eyes"):
			# He looks after the ball: degrees from the bowler, plus is the off side.
			var e_ := deg_to_rad(float(how.eyes))
			var to_ := p.hips + Vector3(cos(e_), 0.12, sin(e_)) * 6.0
			p.look = p.look.lerp(to_, smoothstep(0.03, 0.22, t))
		var spin := float(how.get("spin", 0.0))
		if spin != 0.0:
			# The bat goes on and draws its circle over his head, and he turns after it.
			var k := smoothstep(0.10, 0.52, t)
			p.chest_turn.y += 0.50 * k * spin
			p.hips_turn.y += 0.22 * k * spin
			var over := _between_shoulders(p)
			_swing(p, over, Basis(Vector3.UP, 0.50 * k * spin))
			var round_ := Basis(Vector3.UP, 1.5 * smoothstep(0.14, 0.50, t) * spin)
			var up := Vector3(0, 0.07 * smoothstep(0.08, 0.22, t) * spin, 0)
			_swing(p, Vector3(over.x, 0, over.z), round_)
			for e: String in ["bat_at", "hand_l", "hand_r"]:
				p.set(e, (p.get(e) as Vector3) + up)
		out.append(Clip.row(p))
	# His back foot turns on its toe where it stands, it doesn't walk behind the other one.
	if how.has("plant"):
		var at_ := 0
		while _t[at_] < float(how.plant):
			at_ += 1
		for i in range(at_ + 1, out.size()):
			for e: int in [15, 17]:
				out[i][e] = out[at_][e]
	# And the front foot stands from here on.
	if how.has("stands"):
		var at_ := 0
		while _t[at_] < float(how.stands):
			at_ += 1
		for i in range(at_ + 1, out.size()):
			for e: int in [12, 13, 14]:
				out[i][e] = lerpf(out[i][e], out[at_][e], smoothstep(float(how.stands), float(how.stands) + 0.05, _t[i]))
	if how.has("arms") or how.has("finish"):
		_regrip(out)
	_rows = out
	_done = how.has("arms")
	var mid := Clip.pose(_film(0.0))
	_hit = _sweet(mid)


## Hands and bat on a way that no film shows. Places are counted from the middle between the shoulders. The hands keep the hold they
## have in the film, only the whole thing goes somewhere else.
func _own_arms(p: Pose, t: float, keys: Array = how.get("arms", [])) -> void:
	var k := smoothstep(float(how.get("arms_from", -0.32)) if float(keys[0][0]) < 0.0 else 0.045, float(keys[0][0]), t)
	if k <= 0.0:
		return
	var i := 0
	while i < keys.size() - 2 and t > float(keys[i + 1][0]):
		i += 1
	var u := clampf((t - float(keys[i][0])) / (float(keys[i + 1][0]) - float(keys[i][0])), 0.0, 1.0)
	var before: Array = keys[maxi(i - 1, 0)]
	var next: Array = keys[mini(i + 2, keys.size() - 1)]
	var at_ := _between_shoulders(p) + 0.70 * (keys[i][1] as Vector3).cubic_interpolate(keys[i + 1][1], before[1], next[1], u)
	var turn := Quaternion(_blade_frame(keys[i][2], keys[i][3])).slerp(Quaternion(_blade_frame(keys[i + 1][2], keys[i + 1][3])), u)
	var was := _blade_frame(p.bat_down, p.bat_face)
	var now := Basis(Quaternion(was).slerp(turn, k))
	var by := now * was.inverse()
	var from := p.bat_at
	var to := from.lerp(at_, k)
	for e: String in ["hand_l", "hand_r"]:
		p.set(e, to + by * ((p.get(e) as Vector3) - from))
	for e: String in ["bat_down", "bat_face", "point_l", "point_r"]:
		p.set(e, by * (p.get(e) as Vector3))
	p.bat_at = to
	p.grip_l = p.bat_down
	p.grip_r = p.bat_down
	# The elbows hang where elbows hang: outside and below the line from shoulder to hand.
	var chest := Basis.from_euler(p.chest_turn, EULER_ORDER_YXZ)
	p.elbow_l = p.elbow_l.lerp(chest * Vector3(0.6, -0.8, 0.1), k)
	p.elbow_r = p.elbow_r.lerp(chest * Vector3(-0.6, -0.8, 0.1), k)


## For these shots a batter turns the handle in his hands. Each hand goes round the handle to where its wrist is most at ease.
func _regrip(out: Array) -> void:
	for side in 2:
		var best := PackedFloat32Array()
		for i in out.size():
			var p := Clip.pose(out[i])
			var from := r.shoulder(p, 1.0 if side == 0 else -1.0)
			var least := 1e9
			var a_ := 0.0
			for k in range(-16, 17):
				var a := k * 0.1
				var q := _round_handle(p, side, a)
				var arm: Vector3 = (q[0] - (Rig.bend(from, q[0], r.upper, r.fore, p.elbow_l if side == 0 else p.elbow_r)[0] as Vector3)).normalized()
				var cost := pow(maxf(0.0, arm.angle_to(q[1]) - 0.5), 2.0) + 0.03 * a * a + 0.6 * pow(maxf(0.0, from.distance_to(q[0]) - (r.upper + r.fore) * 0.98), 2.0)
				if cost < least:
					least = cost
					a_ = a
			best.append(a_)
		for i in out.size():
			var sum := 0.0
			var w := 0.0
			for o in range(maxi(0, i - 9), mini(out.size(), i + 10)):
				var g := exp(-0.5 * pow((o - i) / 4.0, 2.0))
				sum += best[o] * g
				w += g
			var p := Clip.pose(out[i])
			var q := _round_handle(p, side, sum / w * (smoothstep(-0.34, -0.20, _t[i]) if how.has("arms") else smoothstep(0.05, 0.20, _t[i])))
			if side == 0:
				p.hand_l = q[0]
				p.point_l = q[1]
			else:
				p.hand_r = q[0]
				p.point_r = q[1]
			out[i] = Clip.row(p)


func _round_handle(p: Pose, side: int, a: float) -> Array:
	var hand := p.hand_l if side == 0 else p.hand_r
	var b := Basis(p.bat_down.normalized(), a)
	return [p.bat_at + b * (hand - p.bat_at), b * (p.point_l if side == 0 else p.point_r)]


static func _blade_frame(down: Vector3, face: Vector3) -> Basis:
	var y := -down.normalized()
	var z := (face - y * face.dot(y)).normalized()
	return Basis(y.cross(z), y, z)


func _hit0() -> Vector3:
	var i := 0
	for k in _t.size():
		if absf(_t[k]) < absf(_t[i]):
			i = k
	return _sweet(Clip.pose(_rows[i]))


## Hands and bat turn about a point, and the elbows go with them.
func _swing(p: Pose, c: Vector3, b: Basis) -> void:
	var elbows := []
	for side in 2:
		var hand: Vector3 = p.hand_l if side == 0 else p.hand_r
		var from := r.shoulder(p, 1.0 if side == 0 else -1.0)
		var j := Rig.bend(from, hand, r.upper, r.fore, p.elbow_l if side == 0 else p.elbow_r)
		elbows.append(c + b * (j[0] - c))
	for k: String in ["bat_at", "hand_l", "hand_r"]:
		p.set(k, c + b * ((p.get(k) as Vector3) - c))
	for k: String in ["bat_down", "bat_face", "point_l", "point_r"]:
		p.set(k, b * (p.get(k) as Vector3))
	p.elbow_l = (elbows[0] as Vector3) - (r.shoulder(p, 1.0) + p.hand_l) * 0.5
	p.elbow_r = (elbows[1] as Vector3) - (r.shoulder(p, -1.0) + p.hand_r) * 0.5
	p.grip_l = p.bat_down
	p.grip_r = p.bat_down


## The trunk bends about the hips, forward for a positive angle, and takes arms and head along.
func _bow(p: Pose, a: float) -> void:
	var hips := Basis.from_euler(p.hips_turn, EULER_ORDER_YXZ)
	var chest := Basis.from_euler(p.chest_turn, EULER_ORDER_YXZ)
	# Away from the bowler is back, whichever way he looks.
	var b := Basis(Vector3(0, 0, 1), -a)
	var c := p.hips + Vector3(0, 0.05, 0)
	var elbows := []
	for side in 2:
		var hand: Vector3 = p.hand_l if side == 0 else p.hand_r
		elbows.append(c + b * (Rig.bend(r.shoulder(p, 1.0 if side == 0 else -1.0), hand, r.upper, r.fore, p.elbow_l if side == 0 else p.elbow_r)[0] - c))
	p.hips_turn = (Basis(Vector3(0, 0, 1), -a * 0.4) * hips).get_euler(EULER_ORDER_YXZ)
	p.chest_turn = (b * chest).get_euler(EULER_ORDER_YXZ)
	for k: String in ["bat_at", "hand_l", "hand_r"]:
		p.set(k, c + b * ((p.get(k) as Vector3) - c))
	for k: String in ["bat_down", "bat_face", "point_l", "point_r"]:
		p.set(k, b * (p.get(k) as Vector3))
	p.elbow_l = (elbows[0] as Vector3) - (r.shoulder(p, 1.0) + p.hand_l) * 0.5
	p.elbow_r = (elbows[1] as Vector3) - (r.shoulder(p, -1.0) + p.hand_r) * 0.5
	p.grip_l = p.bat_down
	p.grip_r = p.bat_down


func _film(t: float) -> PackedFloat32Array:
	var i := clampi(_t.bsearch(t) - 1, 0, _t.size() - 2)
	return Clip.between(_rows[i], _rows[i + 1], clampf((t - _t[i]) / (_t[i + 1] - _t[i]), 0.0, 1.0))


## When a foot of the film is on its way: from and to.
func _stride(c: int) -> Vector2:
	var from := 9.0
	var to := -9.0
	for i in range(3, _t.size() - 3):
		if _t[i] < -0.75 or _t[i] > 0.02:
			continue
		var v := Vector2(_rows[i + 3][c] - _rows[i - 3][c], _rows[i + 3][c + 2] - _rows[i - 3][c + 2]).length() / (_t[i + 3] - _t[i - 3])
		if v > 0.55:
			from = minf(from, _t[i])
			to = maxf(to, _t[i])
	return Vector2(from, to)


const ENTER := [-0.52, -0.27]            # our stance goes over into the film


const SWEET := 0.62


func _sweet(p: Pose) -> Vector3:
	return p.bat_at + p.bat_down * SWEET + p.bat_face * 0.055


func _between_shoulders(p: Pose) -> Vector3:
	return (r.shoulder(p, 1.0) + r.shoulder(p, -1.0)) * 0.5


func _shift(p: Pose, v: Vector3, feet: bool) -> void:
	for k: String in ["hips", "look", "bat_at", "hand_l", "hand_r"]:
		p.set(k, (p.get(k) as Vector3) + v)
	if feet:
		p.foot_l += Vector3(v.x, 0, v.z)
		p.foot_r += Vector3(v.x, 0, v.z)


## An arm that is nearly straight says little about its elbow: the moments before and after say more.
func _soft_elbows(all: Array[Pose], times: PackedFloat32Array) -> void:
	for side in 2:
		var bows: Array[Vector3] = []
		for p in all:
			var from := r.shoulder(p, 1.0 if side == 0 else -1.0)
			var line := ((p.hand_l if side == 0 else p.hand_r) - from).normalized()
			var e := p.elbow_l if side == 0 else p.elbow_r
			e -= line * line.dot(e)
			bows.append(e * minf(1.0, e.length() / 0.06))
		for i in all.size():
			var sum := Vector3()
			for o in range(maxi(0, i - 16), mini(all.size(), i + 17)):
				sum += bows[o] * exp(-0.5 * pow((times[o] - times[i]) / 0.030, 2.0))
			if side == 0:
				all[i].elbow_l = sum.normalized()
			else:
				all[i].elbow_r = sum.normalized()


## Where on the pitch he plays it. His back foot stays where it was in the stance, or his hips are at the place that the recipe says: the
## ball is met wherever the film met it from there.
func _forward() -> float:
	var mid := Clip.pose(_film(0.0))
	return float(how.stay) - mid.hips.x if how.has("stay") else -0.24 - mid.foot_r.x


## Where his body goes and how far the arms turn so that the bat is at this ball.
func _reach_out(ball: Vector3) -> Array:
	var mid := Clip.pose(_film(0.0))
	if int(how.get("up", 0)) == 1 and ball.y > _hit.y:
		# A straight bat stays straight: the hands go up, and a high ball is met nearer to them.
		var p := mid.copy()
		var there := p.bat_at + p.bat_down * lerpf(SWEET, 0.36, smoothstep(0.55, 1.18, ball.y)) + p.bat_face * 0.055
		var by := ball - there
		var rise := clampf(by.y * 0.34, -0.12, 0.09)
		var aside := clampf(by.z * 0.2, -0.12, 0.12)
		return [Vector3(by.x, rise, by.z - aside), Quaternion(), Vector3(0, by.y - rise, aside)]
	var body := Vector3(ball.x - _hit.x, clampf((ball.y - _hit.y) * 0.34, -0.12, 0.07), ball.z - _hit.z)
	var turn := Quaternion()
	for again in 12:
		var p := mid.copy()
		_shift(p, body, true)
		var s := _between_shoulders(p)
		var v0 := _sweet(p) - s
		var v1 := ball - s
		turn = Quaternion(v0.normalized(), v1.normalized())
		# What the length of the arms can't do, the step does.
		var miss := v1 - v1.normalized() * v0.length()
		body += Vector3(miss.x, clampf(miss.y, -0.02, 0.02), miss.z) * 0.8
		body.y = clampf(body.y, -0.17, 0.10)
	return [body, turn, Vector3()]


## A higher or lower ball: arms and bat turn together about the shoulders, as one swings lower or higher. So no wrist and no elbow changes.
func make(old: Clip, ball: Vector3) -> Array[Pose]:
	var reach := _reach_out(ball)
	var body: Vector3 = reach[0]
	var turn: Quaternion = reach[1]
	var lift: Vector3 = reach[2]
	var axis := turn.get_axis().normalized() if turn.get_angle() > 0.0005 else Vector3.RIGHT
	var angle := turn.get_angle()
	var ready_ := old.at(-0.56)
	var steps := []
	for s in 2:
		var w := _stride(12 + s * 3)
		if w.y - w.x < 0.07:
			w = Vector2(-0.50, -0.37) if s == 1 else Vector2(-0.40, -0.24)
		steps.append(Vector2(clampf(w.x, -0.56, -0.24), clampf(w.y, -0.40, -0.06)))
	if how.has("steps"):
		steps = how.steps
	# A foot is never faster than a foot: a long step begins earlier, and if that is not enough it lands later.
	steps = steps.duplicate()
	var land := Clip.pose(_film(clampf(_when(0.0), _t[0], _t[_t.size() - 1])))
	for s in 2:
		var from_ := Vector3(ready_[12 + s * 3], 0.0, ready_[14 + s * 3])
		var to_: Vector3 = (land.foot_l if s == 0 else land.foot_r) + body
		var need := 1.5 * Vector2(to_.x - from_.x, to_.z - from_.z).length() / 4.4
		var w: Vector2 = steps[s]
		if w.y - w.x < need:
			w.x = maxf(-0.56, w.y - need)
			w.y = minf(-0.035, maxf(w.y, w.x + need))
		steps[s] = w
	var out: Array[Pose] = []
	var times := Clip.moments()
	var shots: Array[Pose] = []
	for t in times:
		var p := Clip.pose(_film(clampf(_when(t), _t[0], _t[_t.size() - 1])))
		# Low balls are played low from the step on, and he comes up after it.
		_shift(p, body - Vector3(0, minf(body.y, 0.0) * 0.85 * smoothstep(0.10, 0.85, t) * (0.0 if how.film == "slog_sweep" else 1.0), 0), true)
		if t > 0.0 and how.has("still"):
			# The weight is over the front foot and stays there. Only the arms go on.
			var gone := shots[_mid()].hips - p.hips if shots.size() > _mid() else Vector3()
			_shift(p, Vector3(gone.x, 0, gone.z) * float(how.still) * smoothstep(0.0, 0.30, t), false)
		var a := angle * (smoothstep(-0.26, -0.03, t) if t < 0.0 else 1.0 - smoothstep(0.02, 0.165, t))
		_swing(p, _between_shoulders(p), Basis(axis, a))
		if lift != Vector3():
			var up := lift * smoothstep(-0.26, -0.03, t) * (1.0 - 0.5 * smoothstep(0.05, 0.45, t))
			for k: String in ["bat_at", "hand_l", "hand_r"]:
				p.set(k, (p.get(k) as Vector3) + up)
			# Both elbows come up with the hands, the front one points at the bowler.
			p.elbow_l += Vector3(0.10, 0.12, 0) * smoothstep(0.0, 0.35, up.y)
		# At the end he doesn't stand like a photo: the hands sink, the chest comes up, the weight goes back over both feet.
		var rest := smoothstep(0.22, 1.05, t) if not how.has("relax") else smoothstep(0.10, 0.62, t)
		if how.has("relax") and rest > 0.0:
			_bow(p, -float(how.relax) * rest)
		if how.has("stand") and t > -0.35:
			# The film has him fall to the side here, on one knee. Whoever stays on his feet has his weight over them.
			var mid_f := (p.foot_l + p.foot_r) * 0.5
			var c_ := p.hips * 0.5 + (p.hips + Basis.from_euler(p.chest_turn, EULER_ORDER_YXZ).y * 0.42) * 0.5
			var off_ := Vector3(mid_f.x - c_.x, 0, mid_f.z - c_.z)
			var by_ := off_ * (float(how.stand) * smoothstep(-0.35, -0.05, t) * (1.0 - rest) + 0.85 * rest)
			_shift(p, by_, false)
			# The bat stays where the ball is.
			for k: String in ["bat_at", "hand_l", "hand_r"]:
				p.set(k, (p.get(k) as Vector3) - by_ * (1.0 - smoothstep(0.04, 0.30, t)))
		if rest > 0.0 and how.film != "slog_sweep":
			var between := (p.foot_l + p.foot_r) * 0.5
			# Nobody can lean out of his own feet for long: at the end the weight is over them.
			var away := Vector2(between.x - p.hips.x, between.z - p.hips.z).length()
			var by := Vector3(between.x - p.hips.x, 0, between.z - p.hips.z) * maxf(0.22, 1.0 - 0.14 / maxf(away, 0.14)) * rest
			_shift(p, by + Vector3(0, 0.02 * rest, 0), false)
		if rest > 0.0:
			var chest_ := Basis.from_euler(p.chest_turn, EULER_ORDER_YXZ)
			# After a pull the bat lies over the shoulder: there the hands may only go up and away from it.
			# He breathes out: the chest rises, the shoulders fall.
			var out_ := smoothstep(0.42, 1.05, t)
			p.chest_turn.x -= 0.09 * out_
			p.hips.y += 0.014 * out_
			var sink := (Vector3(0, -0.085 - 0.050 * out_, 0) + chest_.z * 0.03) * rest if how.film != "pull" else (Vector3(0, 0.030, 0) + chest_.z * 0.075) * smoothstep(0.35, 0.80, t)
			for k: String in ["bat_at", "hand_l", "hand_r"]:
				p.set(k, (p.get(k) as Vector3) + sink)
		# Nobody freezes: the arms come down slowly until he lets go.
		if t > 0.18 and (how.has("arms") or how.has("finish") or how.film == "pull"):
			var side_ := Basis.from_euler(p.chest_turn, EULER_ORDER_YXZ).x
			_swing(p, _between_shoulders(p), Basis(side_, 0.36 * smoothstep(0.18, 1.0, t)))
		shots.append(p)
	# A foot that has landed stands. In the film it stands too; it only drifts because everything is counted from the hips.
	var mid_ := shots[_mid()].copy()
	var slides: bool = false
	for i in times.size():
		if times[i] <= 0.0 or not slides:
			for k: String in ["foot_l", "foot_r"]:
				var f: Vector3 = shots[i].get(k)
				var to: Vector3 = mid_.get(k)
				shots[i].set(k, Vector3(to.x, f.y, to.z))
	_soft_elbows(shots, times)
	for i in times.size():
		var t := times[i]
		var p := shots[i]
		var q := Clip.row(p)
		var enter: Array = how.get("enter", ENTER)
		var k := smoothstep(enter[0], enter[1], t)
		if t < maxf(enter[1], maxf(steps[0].y, steps[1].y)):
			var was := ready_ if t > -0.56 else old.at(t)
			var film_foot := [q.slice(12, 15), q.slice(15, 18)]
			q = Clip.between(was, q, k)
			for s in 2:
				var u := smoothstep(steps[s].x, steps[s].y, t)
				for c in 3:
					q[12 + s * 3 + c] = lerpf(was[12 + s * 3 + c], film_foot[s][c], u)
				q[13 + s * 3] = maxf(q[13 + s * 3], 0.075 + 0.065 * pow(sin(PI * clampf(u, 0.0, 1.0)), 0.6))
			# The body stays over its feet while they find their new place.
			var here := Vector3((q[12] + q[15]) * 0.5, 0, (q[14] + q[17]) * 0.5)
			var a_ := Vector3(was[0] - (was[12] + was[15]) * 0.5, 0, was[2] - (was[14] + was[17]) * 0.5)
			var f_ := Clip.row(p)
			var b_ := Vector3(f_[0] - (f_[12] + f_[15]) * 0.5, 0, f_[2] - (f_[14] + f_[17]) * 0.5)
			var over_ := here + a_.lerp(b_, k) - Vector3(q[0], 0, q[2])
			for c: int in [0, 9, 30]:
				q[c] += over_.x
				q[c + 2] += over_.z
		for s in 2:
			q[13 + s * 3] = maxf(q[13 + s * 3], 0.075)
		out.append(Clip.pose(q))
	_lift_feet(out, times)
	for p in out:
		view.batter.stand(p)
	_steady(out, times)
	_quiet_head(out, times)
	for p in out:
		view.batter.stand(p)
		for side in 2:
			var from := r.shoulder(p, 1.0 if side == 0 else -1.0)
			var hand: Vector3 = p.hand_l if side == 0 else p.hand_r
			var e: Vector3 = Rig.bend(from, hand, r.upper, r.fore, p.elbow_l if side == 0 else p.elbow_r)[0] - (from + hand) * 0.5
			if side == 0:
				p.elbow_l = e
			else:
				p.elbow_r = e
	_soft_elbows(out, times)
	for again in 2:
		_free_ribs(out, times)
		_hands_off(out, times)
	for again in 6:
		_clear(out, times)
		_free_ribs(out, times)
	_past_the_face(out, times)
	for again in 2:
		_beside_the_leg(out, times)
	for again in 5:
		if not _round_him(out, times):
			break
		_free_ribs(out, times)
	_past_the_face(out, times)
	_round_him(out, times)
	_free_ribs(out, times)
	for again in 3:
		_own_wrists(out, times)
	# Whoever turns further than half round goes on counting. Otherwise he spins back through himself between two moments.
	for i in range(1, out.size()):
		for k: String in ["hips_turn", "chest_turn"]:
			var now: Vector3 = out[i].get(k)
			var before: Vector3 = out[i - 1].get(k)
			out[i].set(k, Vector3(now.x, before.y + angle_difference(before.y, now.y), now.z))
	return out


## The blade keeps out of legs, trunk and head, and the lower arms out of the ribs: looked at on the body as it is drawn. What touches is
## moved apart, softly over the moments around it. While the bat meets the ball it is the body that gives way.
func _clear(all: Array[Pose], times: PackedFloat32Array) -> void:
	const PARTS := [[11, 12, 0.070], [14, 15, 0.070], [12, 13, 0.050], [15, 16, 0.050], [1, 3, 0.115], [4, 4, 0.085]]
	var b: Rig = view.batter
	Rig.hard_until = 1 << 60
	b.careful = true
	b.on_bat = true
	var arms: Array[Vector3] = []
	for p in all:
		b.apply_now(p)
		var bone := func(i: int) -> Vector3: return b.skeleton.get_bone_global_pose(i).origin
		var push := Vector3()
		var up := p.bat_down.normalized()
		var deepest := 0.0
		for part: Array in PARTS:
			var a: Vector3 = bone.call(part[0]) if part[0] != 4 else b.head_at
			var e: Vector3 = bone.call(part[1]) if part[0] != 4 else b.head_at
			for i in 10:
				var at := p.bat_at + up * (0.205 + 0.06 * i)
				var d := e - a
				var on := a + d * clampf((at - a).dot(d) / maxf(d.length_squared(), 0.00001), 0.0, 1.0)
				var gap := at.distance_to(on)
				var deep := float(part[2]) - 0.012 - gap
				if deep > deepest:
					deepest = deep
					push = (at - on) / maxf(gap, 0.001) * deep
		var c := b.skeleton.get_bone_global_pose(2)
		var worst := 0.0
		var off := Vector3()
		for side in 2:
			var j: Vector3 = bone.call(6 + side * 3)
			var w: Vector3 = bone.call(7 + side * 3)
			for k in 4:
				var l := c.basis.inverse() * (j.lerp(w, k / 3.0) - b._ribs)
				var in_ := smoothstep(-0.36, -0.28, l.y) * (1.0 - smoothstep(0.16, 0.24, l.y))
				var deep := in_ * ((1.0 - Vector2(l.x / (b._wide + 0.02), (l.z - b._ribs_z) / 0.135).length()) * 0.135 - 0.010)
				if deep > worst:
					worst = deep
					off = c.basis * Vector3(l.x * 0.5, 0, maxf(l.z - b._ribs_z, 0.04)).normalized() * deep
		# And no elbow folds further than an elbow can: a hand never lies on its own shoulder.
		var room := Vector3()
		for side in 2:
			var from := b.shoulder(p, 1.0 if side == 0 else -1.0)
			var to: Vector3 = (p.hand_l if side == 0 else p.hand_r) - from
			var short_ := (b.upper + b.fore) * 0.36 - to.length()
			if short_ > 0.0:
				var way := (to.normalized() + c.basis.z * (0.9 if to.length() < 0.14 else 0.35)).normalized()
				room += way * short_
		# And no hand goes through a face: a palm and a chin need their room.
		var face_ := Vector3()
		for side in 2:
			for i: int in [7 + side * 3, -1]:
				var h: Vector3 = bone.call(i) if i > 0 else b.holds(side)
				var gap := h - b.head_at
				var short2 := (0.155 if i > 0 else 0.150) - gap.length()
				if short2 > 0.0:
					face_ += (gap.normalized() + c.basis.z * 0.45 + Vector3(0, 0.25 if gap.y > 0.0 else -0.25, 0)).normalized() * short2
		arms.append(push + off + room.limit_length(0.12) + face_.limit_length(0.10))
	for i in all.size():
		var sum := Vector3()
		var w := 0.0
		for o in range(maxi(0, i - 24), mini(all.size(), i + 25)):
			var k := exp(-0.5 * pow((times[o] - times[i]) / 0.030, 2.0))
			sum += arms[o] * k
			w += k
		var t := times[i]
		sum *= 1.2 * smoothstep(-0.60, -0.50, t) / w
		if sum.length() < 0.0005:
			continue
		var hit := smoothstep(-0.09, -0.02, t) * (1.0 - smoothstep(0.0, 0.05, t))
		var p := all[i]
		p.hips -= sum * hit * Vector3(1, 0, 1)
		for k: String in ["bat_at", "hand_l", "hand_r"]:
			p.set(k, (p.get(k) as Vector3) + sum * (1.0 - hit))
	Rig.hard_until = -1
	b.on_bat = false


## The hands come up in front of the face and go over the shoulder: past the head, never through it. The place where they are nearest is
## found, and the whole way is bent there, softly and always to the same side.
func _past_the_face(all: Array[Pose], times: PackedFloat32Array) -> void:
	const ROOM := 0.160
	var b: Rig = view.batter
	Rig.hard_until = 1 << 60
	b.careful = true
	b.on_bat = true
	for again in 4:
		var at: Array[Vector3] = []           # the nearest of both hands, seen from the middle of the face
		var fore: Array[Vector3] = []
		for p in all:
			b.apply_now(p)
			var best := Vector3(9, 9, 9)
			for side in 2:
				for h: Vector3 in [b.skeleton.get_bone_global_pose(7 + side * 3).origin, b.holds(side)]:
					for c: Vector3 in [b.head_at, b.head_at - Vector3(0, 0.11, 0.0)]:          # the face, and the throat under it
						if (h - c).length() < best.length():
							best = h - c
			at.append(best)
			fore.append(b.skeleton.get_bone_global_pose(2).basis.z)
		var near := -1
		for i in all.size():
			if times[i] > 0.05 and at[i].length() < ROOM - 0.004 and (near < 0 or at[i].length() < at[near].length()):
				near = i
		if near < 0:
			break
		var way := (at[mini(near + 2, all.size() - 1)] - at[maxi(near - 2, 0)]).normalized()
		var out_ := at[near] - way * at[near].dot(way)
		var to := (out_.normalized() * smoothstep(0.0, 0.08, out_.length()) + fore[near] * 0.75 + Vector3(0, 0.45, 0))
		to = (to - way * to.dot(way) * 0.8).normalized()
		var much := minf((ROOM - at[near].length()) * 1.05, 0.12)
		for i in all.size():
			var k := much * exp(-pow((times[i] - times[near]) / 0.060, 2.0)) * smoothstep(0.02, 0.07, times[i])
			if k > 0.0005:
				for q: String in ["bat_at", "hand_l", "hand_r"]:
					all[i].set(q, (all[i].get(q) as Vector3) + to * k)
	Rig.hard_until = -1
	b.on_bat = false


## Where the bat meets the ball it has its place. A leg that stands there has stepped wrong: it lands a little beside the line.
func _beside_the_leg(all: Array[Pose], times: PackedFloat32Array) -> void:
	var b: Rig = view.batter
	Rig.hard_until = 1 << 60
	b.careful = true
	b.on_bat = true
	var need := [Vector3(), Vector3()]
	var seen: Array[Array] = []
	for i in all.size():
		if times[i] < -0.12 or times[i] > 0.10:
			continue
		b.apply_now(all[i])
		seen.append([Solid.body(b), Solid.frame(all[i].bat_at, all[i].bat_down, all[i].bat_face)])
	Rig.hard_until = -1
	b.on_bat = false
	for side in 2:
		# Eight ways to step aside. The shortest one that is free all the time.
		var best := 1e9
		for w in 8:
			var way := Vector3(cos(w * PI / 4.0), 0, sin(w * PI / 4.0))
			var e := 0.0
			for again in 12:
				var most := 0.0
				for o: Array in seen:
					var t: Transform3D = o[1]
					t.origin -= way * e
					most = maxf(most, Solid.deepest(o[0], t, 0.008, 16 << side)[0])
				if most <= 0.001:
					break
				e += maxf(0.008, most * 0.7)
			if OS.has_environment("SAY"): print("  way ", way.snapped(Vector3.ONE*0.1), " ", snappedf(e, 0.01))
			if e < best:
				best = e
				need[side] = way * minf(e, 0.12)
		if OS.has_environment("SAY"): print("LEG ", side, " ", best, " ", need[side])
	for side in 2:
		var v: Vector3 = need[side]
		if v == Vector3():
			continue
		for i in all.size():
			var k := smoothstep(-0.42, -0.16, times[i])
			var f := "foot_l" if side == 0 else "foot_r"
			all[i].set(f, (all[i].get(f) as Vector3) + v * k)
			all[i].hips += v * 0.35 * k


## The bat goes round him. For every time it would touch him one side is chosen, the nearest that is free the whole time, and the way of
## the bat is bent to that side, softly, before he feels it and after. True if there was something to do.
func _round_him(all: Array[Pose], times: PackedFloat32Array) -> bool:
	const ROOM := 0.010
	var b: Rig = view.batter
	Rig.hard_until = 1 << 60
	b.careful = true
	b.on_bat = true
	var balls: Array[PackedVector3Array] = []
	var bats: Array[Transform3D] = []
	var deep: Array[Array] = []
	var fore: Array[Basis] = []
	for p in all:
		b.apply_now(p)
		balls.append(Solid.body(b))
		bats.append(Solid.frame(p.bat_at, p.bat_down, p.bat_face))
		deep.append(Solid.deepest(balls[-1], bats[-1], ROOM))
		fore.append(b.skeleton.get_bone_global_pose(2).basis)
	Rig.hard_until = -1
	b.on_bat = false
	var found := false
	var i := 0
	while i < all.size():
		if times[i] < -0.62 or deep[i][0] <= 0.004:
			i += 1
			continue
		var from := i
		var last := i
		while i < all.size() and times[i] - times[last] < 0.030:
			if deep[i][0] > 0.004:
				last = i
			i += 1
		found = true
		var ways: Array[Vector3] = []
		var sum := Vector3()
		var worst := from
		for k in range(from, last + 1):
			sum += (deep[k][1] as Vector3) * float(deep[k][0])
			if float(deep[k][0]) > float(deep[worst][0]):
				worst = k
		var c := fore[worst]
		var y := bats[worst].basis.y
		for w: Vector3 in [sum, deep[worst][1], c.z, -c.z, c.x, -c.x, c.y, bats[worst].basis.z, -bats[worst].basis.z, bats[worst].basis.x, -bats[worst].basis.x, c.z + c.y, c.y - c.z]:
			w -= y * w.dot(y)
			if w.length() > 0.02:
				ways.append(w.normalized())
		var best := 1e9
		var way := Vector3()
		var outs := PackedFloat32Array()
		for w in ways:
			var most := 0.0
			var all_ := 0.0
			var these := PackedFloat32Array()
			for k in range(from, last + 1):
				var e := 0.0
				var d: Array = deep[k]
				var t := bats[k]
				for tries in 7:
					if d[0] <= 0.001:
						break
					e += maxf(0.006, float(d[0]) / maxf(0.35, w.dot(d[1])) * 0.9)
					t.origin = bats[k].origin + w * e
					d = Solid.deepest(balls[k], t, ROOM)
				if d[0] > 0.003:
					e += 0.10
				these.append(e)
				most = maxf(most, e)
				all_ += e
				if most > best:
					break
			var cost := most + 0.3 * all_ / maxf(1.0, last - from + 1) + 0.02 * (1.0 - w.dot((deep[worst][1] as Vector3))) + 0.07 * maxf(0.0, w.y)      # over the head only if nothing else is free
			if cost < best and these.size() == last - from + 1:
				best = cost
				way = w
				outs = these
		if way == Vector3():
			continue
		# Softly: as far as the widest place near to it asks for.
		var far := maxf(0.30, float(deep[worst][2]))
		var need := PackedFloat32Array()
		for k in all.size():
			var m := 0.0
			for o in outs.size():
				var u := absf(times[k] - times[from + o]) / 0.13
				if u < 1.0:
					m = maxf(m, minf(outs[o], 0.16) * (1.0 - u * u) * (1.0 - u * u))
			need.append(m)
		for k in all.size():
			if need[k] <= 0.0005:
				continue
			var v := 0.0
			var n := 0.0
			for o in range(maxi(0, k - 9), mini(all.size(), k + 10)):
				var g := exp(-0.5 * pow((times[o] - times[k]) / 0.018, 2.0))
				v += need[o] * g
				n += g
			var hit := smoothstep(-0.09, -0.015, times[k]) * (1.0 - smoothstep(0.0, 0.080, times[k]))
			var by := way * v / n * smoothstep(-0.62, -0.52, times[k])
			Solid.aside(all[k], by * (1.0 - hit), far)
			all[k].hips -= by * hit * 0.6 * Vector3(1, 0, 1)
	return found


## A foot on its way is off the ground, from the first centimetre to the last.
func _lift_feet(all: Array[Pose], times: PackedFloat32Array) -> void:
	for k: String in ["foot_l", "foot_r"]:
		var need := PackedFloat32Array()
		for i in all.size():
			var a: Vector3 = all[maxi(i - 1, 0)].get(k)
			var b: Vector3 = all[mini(i + 1, all.size() - 1)].get(k)
			var v := Vector2(b.x - a.x, b.z - a.z).length() / maxf(times[mini(i + 1, all.size() - 1)] - times[maxi(i - 1, 0)], 0.004)
			need.append(0.036 * smoothstep(0.12, 0.55, v))
		for i in all.size():
			var up := 0.0
			for o in range(maxi(0, i - 6), mini(all.size(), i + 7)):
				up = maxf(up, need[o] * (1.0 - smoothstep(0.010, 0.045, absf(times[o] - times[i]))))
			var f: Vector3 = all[i].get(k)
			var toe: Vector3 = all[i].get("toe_l" if k == "foot_l" else "toe_r")
			# On his toes the ankle is higher than the sole is.
			var sole := 0.075 + maxf(0.0, -toe.normalized().y) * 0.13
			f.y = maxf(f.y, sole + up)
			all[i].set(k, f)


## His wrists were not ours either. What is too much for one is spread softly over the moments around it: the hand rolls on the handle.
func _own_wrists(all: Array[Pose], times: PackedFloat32Array) -> void:
	for side in 2:
		var hand_ := "hand_l" if side == 0 else "hand_r"
		var point_ := "point_l" if side == 0 else "point_r"
		var turns: Array[Vector3] = []
		var most := 0.0
		for p in all:
			var q := p.copy()
			view.batter.ease_arms(q)
			var a: Vector3 = (p.get(point_) as Vector3).normalized()
			var b: Vector3 = (q.get(point_) as Vector3).normalized()
			var axis := a.cross(b)
			turns.append(axis.normalized() * a.angle_to(b) if axis.length_squared() > 0.000001 else Vector3())
			most = maxf(most, a.angle_to(b))
		if most < 0.01:
			continue
		for i in all.size():
			var sum := Vector3()
			var w := 0.0
			for o in range(maxi(0, i - 20), mini(all.size(), i + 21)):
				var k := exp(-0.5 * pow((times[o] - times[i]) / 0.022, 2.0))
				sum += turns[o] * k
				w += k
			sum = sum / w * 1.15 * smoothstep(-0.60, -0.50, times[i])
			if sum.length() < 0.002:
				continue
			var p := all[i]
			var g: Vector3 = (p.grip_l if side == 0 else p.grip_r).normalized()
			var a: Vector3 = (p.get(point_) as Vector3).normalized()
			var b := a.rotated(sum.normalized(), sum.length())
			p.set(hand_, (p.get(hand_) as Vector3) + r._middle(side, a, g) - r._middle(side, b, g))
			p.set(point_, b)


## A body of seventy kilos has no jerks. What is left of them comes from reading the film and from fitting one movement to the next.
func _steady(all: Array[Pose], times: PackedFloat32Array) -> void:
	const WIDE := 0.050
	var hips := []
	var turns := []
	for i in all.size():
		var sum := Vector3()
		var w := 0.0
		var a := Basis(Vector3(), Vector3(), Vector3())
		var b := Basis(Vector3(), Vector3(), Vector3())
		for o in range(maxi(0, i - 30), mini(all.size(), i + 31)):
			var gap := times[o] - times[i]
			if absf(gap) > 0.16:
				continue
			# The moments lie closer together around the hit, so each counts as much as the time it stands for.
			var k := exp(-0.5 * pow(gap / WIDE, 2.0)) * (times[mini(o + 1, all.size() - 1)] - times[maxi(o - 1, 0)])
			sum += all[o].hips * k
			var p := Basis.from_euler(all[o].hips_turn, EULER_ORDER_YXZ)
			var q := Basis.from_euler(all[o].chest_turn, EULER_ORDER_YXZ)
			for c in 3:
				a[c] += p[c] * k
				b[c] += q[c] * k
			w += k
		hips.append(sum / w)
		turns.append([a.orthonormalized().get_euler(EULER_ORDER_YXZ), b.orthonormalized().get_euler(EULER_ORDER_YXZ)])
	for i in all.size():
		var t := times[i]
		var go := smoothstep(-0.56, -0.46, t)
		var p := all[i]
		var by: Vector3 = ((hips[i] as Vector3) - p.hips) * go
		var hit := smoothstep(-0.10, -0.035, t) * (1.0 - smoothstep(0.02, 0.10, t))
		p.hips += by
		for k: String in ["bat_at", "hand_l", "hand_r"]:
			p.set(k, (p.get(k) as Vector3) + by * (1.0 - hit))
		p.hips_turn = Basis.from_euler(p.hips_turn, EULER_ORDER_YXZ).slerp(Basis.from_euler(turns[i][0], EULER_ORDER_YXZ), go).get_euler(EULER_ORDER_YXZ)
		p.chest_turn = Basis.from_euler(p.chest_turn, EULER_ORDER_YXZ).slerp(Basis.from_euler(turns[i][1], EULER_ORDER_YXZ), go).get_euler(EULER_ORDER_YXZ)


## The head is still while bat and ball meet. The trunk keeps on going under it.
func _quiet_head(all: Array[Pose], times: PackedFloat32Array) -> void:
	var m := _mid()
	var a := all[maxi(m - 3, 0)].hips
	var b := all[mini(m + 3, all.size() - 1)].hips
	var v := (b - a) / maxf(times[mini(m + 3, all.size() - 1)] - times[maxi(m - 3, 0)], 0.004)
	var fast := v.length()
	if fast < 1.1:
		return
	var much := 0.62 * smoothstep(1.1, 2.4, fast)
	var there := all[m].hips
	for i in all.size():
		all[i].hips += (there - all[i].hips) * much * exp(-pow(times[i] / 0.055, 2.0))


## And where turning the elbow isn't enough, the hands go a little away from the chest, never while the bat meets the ball.
func _hands_off(all: Array[Pose], times: PackedFloat32Array) -> void:
	var push: Array[Vector3] = []
	for p in all:
		var sum := Vector3()
		for side in 2:
			var from := r.shoulder(p, 1.0 if side == 0 else -1.0)
			var hand: Vector3 = p.hand_l if side == 0 else p.hand_r
			var e: Vector3 = p.elbow_l if side == 0 else p.elbow_r
			var deep := maxf(0.0, r.in_ribs(from, hand, e) - 0.020)
			if deep > 0.0:
				var j: Vector3 = Rig.bend(from, hand, r.upper, r.fore, e)[0]
				var l := r._chest.inverse() * (j.lerp(hand, 0.3) - r._ribs)
				var out_ := Vector3(l.x, 0, l.z - r._ribs_z)
				out_.z = maxf(out_.z, 0.05)
				sum += r._chest * out_.normalized() * deep * 1.7
		push.append(sum.limit_length(0.11))
	for i in all.size():
		var sum := Vector3()
		var w := 0.0
		for o in range(maxi(0, i - 20), mini(all.size(), i + 21)):
			var k := exp(-0.5 * pow((times[o] - times[i]) / 0.040, 2.0))
			sum += push[o] * k
			w += k
		var t := times[i]
		sum *= smoothstep(-0.60, -0.50, t) / w
		# Around the hit the bat has to stay where the ball is. There his body goes away from his arms instead.
		var hit := smoothstep(-0.10, -0.035, t) * (1.0 - smoothstep(0.02, 0.10, t))
		var p := all[i]
		p.hips -= sum * hit * Vector3(1, 0, 1)
		sum *= 1.0 - hit
		for k: String in ["bat_at", "hand_l", "hand_r"]:
			p.set(k, (p.get(k) as Vector3) + sum)


## His chest was not ours: where an upper arm would lie in our ribs, its elbow goes a little out, softly over the whole movement.
func _free_ribs(all: Array[Pose], times: PackedFloat32Array) -> void:
	for side in 2:
		# The best way through all moments together, so the elbow never changes the side it goes out to.
		const N := 37
		var costs := []
		var from_ := []
		for i in all.size():
			var p := all[i]
			var from := r.shoulder(p, 1.0 if side == 0 else -1.0)
			var hand: Vector3 = p.hand_l if side == 0 else p.hand_r
			var line := (hand - from).normalized()
			var e: Vector3 = p.elbow_l if side == 0 else p.elbow_r
			var palm := p.point_l if side == 0 else p.point_r
			var now := PackedFloat32Array()
			var back := PackedInt32Array()
			var dt := maxf(0.004, times[i] - times[i - 1]) if i > 0 else 0.01
			for k in N:
				var a := (k - (N >> 1)) * 0.075
				var deep := maxf(0.0, r.in_ribs(from, hand, e.rotated(line, a)) - 0.012)
				var arm := (hand - (Rig.bend(from, hand, r.upper, r.fore, e.rotated(line, a))[0] as Vector3)).normalized()
				var bent := maxf(0.0, arm.angle_to(palm) - 0.95)
				var c := (90.0 * deep * deep + 4.0 * deep + 0.05 * a * a + 1.2 * bent * bent) * dt
				var least := 0.0
				var who := k
				if i > 0:
					least = 1e9
					for o in range(maxi(0, k - 5), mini(N, k + 6)):
						var v: float = costs[i - 1][o] + 0.004 * pow((k - o) * 0.075, 2.0) / dt
						if v < least:
							least = v
							who = o
				now.append(c + least)
				back.append(who)
			costs.append(now)
			from_.append(back)
		var at_ := 0
		for k in N:
			if costs[-1][k] < costs[-1][at_]:
				at_ = k
		var off := PackedFloat32Array()
		off.resize(all.size())
		for i in range(all.size() - 1, -1, -1):
			off[i] = (at_ - (N >> 1)) * 0.075
			at_ = from_[i][at_]
		for i in all.size():
			var sum := 0.0
			var w := 0.0
			for o in range(maxi(0, i - 16), mini(all.size(), i + 17)):
				var k := exp(-0.5 * pow((times[o] - times[i]) / 0.032, 2.0))
				sum += off[o] * k
				w += k
			var p := all[i]
			var from := r.shoulder(p, 1.0 if side == 0 else -1.0)
			var line := ((p.hand_l if side == 0 else p.hand_r) - from).normalized()
			if side == 0:
				p.elbow_l = p.elbow_l.rotated(line, sum / w * smoothstep(-0.60, -0.50, times[i]))
			else:
				p.elbow_r = p.elbow_r.rotated(line, sum / w * smoothstep(-0.60, -0.50, times[i]))
