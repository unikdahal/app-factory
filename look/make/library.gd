extends SceneTree
## The workshop for the finished shots. Every shot of the book, for every height and three lines of the ball: the movement is worked out
## step by step in slow time, smoothed, then the arms are searched over the WHOLE movement at once, not picture by picture. So an elbow
## never takes a way that it has to leave again a moment later. What comes out is only played by the game.
## godot --headless --path . -s look/make/library.gd -- [only=pull,cut] [part=0/2] [out=res://look/library/shots]
## and then once: ... -- join

const LINES := [-0.30, 0.0, 0.32]
const HEIGHTS := [0.16, 0.40, 0.70, 1.18]
const RATE := 240.0
const TURNS := 32                        # how the fingers point, all the way round the handle
const TURN := TAU / 32.0
const ROUND := 24                        # the elbow, round the arm
const XS := [-0.4, -0.2, 0.0, 0.2, 0.4]

var view: StreetView
var r: Rig
var compare := false
var passes := 4
var tell := false
var bodies := false
var at_z := -1
var at_h := -1


func _initialize() -> void:
	go.call_deferred()


static func jobs() -> Array:
	var ground: Dictionary = BallRule.GROUNDS.street
	var out := []
	for name_: String in Shots.ALL:
		for h in HEIGHTS.size():
			var length: int = [0, 0, 1, 2][h]
			var b := BallRule.make(ground, BallRule.Kind.YORKER if h == 0 else 0, length, 0.0, false, 7)
			b.to[1] = HEIGHTS[h]
			var best := -1
			var angle := 0.0
			for stroke: int in [BallRule.Stroke.NORMAL, BallRule.Stroke.BIG, BallRule.Stroke.PUSH, BallRule.Stroke.BLOCK]:
				for off: float in [0.0, -8.0, 8.0, -16.0, 16.0, -24.0, 24.0]:
					if best < 0 and Shots.name_of(b, stroke, DMath.wrap_deg(Shots.way(name_) + off)) == name_:
						best = stroke
						angle = DMath.wrap_deg(Shots.way(name_) + off)
			if best >= 0:
				for z in LINES.size():
					out.append({"name": name_, "h": h, "z": z, "length": length, "stroke": best, "angle": angle})
	return out


func go() -> void:
	var only := []
	var part := [0, 1]
	var path := "res://look/library/shots"
	for s in OS.get_cmdline_user_args():
		if s.begins_with("only="): only = Array(s.split("=")[1].split(","))
		if s.begins_with("part="): part = Array(s.split("=")[1].split("/")).map(func(x: String) -> int: return int(x))
		if s.begins_with("out="): path = s.split("=")[1]
		if s.begins_with("passes="): passes = int(s.split("=")[1])
		if s == "tell": tell = true
		if s.begins_with("z="): at_z = int(s.split("=")[1])
		if s.begins_with("h="): at_h = int(s.split("=")[1])
		if s == "compare": compare = true
		if s == "bodies": bodies = true
		if s == "join":
			join(path)
			quit()
			return
	view = StreetView.new()
	root.add_child(view)
	view.build()
	view.slack = -0.004
	r = view.batter
	Clock.fixed = true
	Clock.now = 1000.0
	await process_frame
	if bodies:
		make_bodies()
		quit()
		return
	var all := jobs()
	var done := {}
	var sums := {}
	for i in all.size():
		var j: Dictionary = all[i]
		if i % int(part[1]) != int(part[0]) or (not only.is_empty() and not j.name in only) or (at_z >= 0 and j.z != at_z) or (at_h >= 0 and j.h != at_h):
			continue
		var m := make(j)
		done["%s/%d/%d" % [j.name, j.h, j.z]] = m.clip
		print("%-16s y=%.2f z=%5.2f  wrist %.2f  tip %.2f  turn %.2f  ribs %.3f  short %.3f  over %3.0f ms  shake %.0f  %s" % [j.name, HEIGHTS[j.h], LINES[j.z], m.wrist, m.tip, m.turn, m.ribs, m.short, m.over, m.shake, str(m.when)])
		if compare:
			print("     as it was: wrist %.2f  tip %.2f  ribs %.3f  short %.3f  shake %.0f  %s" % [m.old.wrist, m.old.tip, m.old.ribs, m.old.short, m.old.shake, str(m.old.when)])
	var file := "%s_%d.part" % [path, part[0]]
	if FileAccess.file_exists(file) and not only.is_empty():
		# Only some shots were made again: the others stay.
		var before: Dictionary = FileAccess.open(file, FileAccess.READ).get_var()
		before.merge(done, true)
		done = before
	var f := FileAccess.open(file, FileAccess.WRITE)
	f.store_var(done)
	f.close()
	quit()


static func join(path: String) -> void:
	var all := {}
	for i in 8:
		var p := "%s_%d.part" % [path, i]
		if FileAccess.file_exists(p):
			all.merge(FileAccess.open(p, FileAccess.READ).get_var(), true)
	# What the game can never ask for stays out.
	var asked := {}
	for j in jobs():
		asked["%s/%d/%d" % [j.name, j.h, j.z]] = true
	for k in all.keys():
		if not asked.has(k):
			all.erase(k)
	var lib := MoveLibrary.new()
	lib.clips = all
	ResourceSaver.save(lib, path + ".res", ResourceSaver.FLAG_COMPRESS)
	print("LIBRARY ", all.size(), " movements, ", FileAccess.get_file_as_bytes(path + ".res").size() / 1024, " KB")


## Soft in time: every number becomes the middle of its neighbours. `wide` in seconds.
static func smooth(rows: Array, wide: float, only: Array) -> void:
	var n := rows.size()
	var reach := int(ceilf(wide * RATE * 2.6))
	var w := PackedFloat32Array()
	for i in reach + 1:
		w.append(exp(-0.5 * pow(i / (wide * RATE), 2.0)))
	for c: int in only:
		var v := PackedFloat32Array()
		v.resize(n)
		for i in n:
			var sum := 0.0
			var all := 0.0
			for d in range(-reach, reach + 1):
				var k := w[absi(d)]
				sum += float(rows[clampi(i + d, 0, n - 1)][c]) * k
				all += k
			v[i] = sum / all
		for i in n:
			rows[i][c] = v[i]


static func of(names: Array) -> Array:
	var out := []
	for n: String in names:
		var i := Clip.FIELDS.find(n) * 3
		out.append_array([i, i + 1, i + 2])
	return out


func make(j: Dictionary) -> Dictionary:
	var ball := Vector3(0.12, HEIGHTS[j.h], LINES[j.z])
	var strip := Batting.whole(ball, j.angle, j.stroke, j.name, j.length)
	# 1. As the game would do it, in slow time.
	Rig.hard_until = 1 << 30
	Clock.now += 5000.0
	var rows := []
	var n := int(2.4 * RATE) + 1
	for i in n:
		Clock.now += 1000.0 / RATE
		view.pose_batter(strip.at(-1.5 + i / RATE), false)
		Rig.hard_until = -1
		rows.append(Clip.row(view.batter_shown))
	var old := {}
	if compare:
		var was: Array[Pose] = []
		for t in Clip.moments():
			was.append(Clip.pose(rows[clampi(roundi((t + 1.5) * RATE), 0, n - 1)]))
		old = measure(was, ball, strip.at(0.0).copy())
	# 2. A heavy trunk and a bat in one clean line.
	var mid := int(1.5 * RATE)
	var hit := strip.at(0.0).copy()
	smooth(rows, 0.026, of(["hips", "hips_turn", "chest_turn", "look", "knee_l", "knee_r"]) + [57, 58])
	smooth(rows, 0.011, of(["bat_at", "bat_down", "bat_face"]))
	smooth(rows, 0.008, of(["foot_l", "foot_r", "toe_l", "toe_r"]))
	# At the ball the bat is exactly where the ball is.
	var off := hit.bat_at - Clip.pose(rows[mid]).bat_at
	var way := hit.bat_down.normalized() - Clip.pose(rows[mid]).bat_down
	for i in n:
		var t := (i - mid) / RATE
		var k := exp(-t * t / (0.055 * 0.055))
		for c in 3:
			rows[i][30 + c] += off[c] * k
			rows[i][33 + c] += way[c] * k
	# 3. The kept moments.
	var times := Clip.moments()
	var poses: Array[Pose] = []
	for t in times:
		var u := (t + 1.5) * RATE
		var i := mini(int(u), n - 2)
		poses.append(Clip.pose(Clip.between(rows[i], rows[i + 1], u - i)))
	# 4. The body goes where the arms need it, softly.
	for again in 6:
		near_enough(poses, times, 0.62)
	for i in poses.size():
		view.batter.stand(poses[i])
	for again in passes:
		arms(poses, strip)
		if again < passes - 1:
			follow(poses)
			# The bat that waited may now be too far away for an arm.
			for i in 5:
				near_enough(poses, times, 0.0)
	var m := measure(poses, ball, hit)
	m.old = old
	return m


## The trunk moves towards the bat until both arms reach it, and it does that softly.
func near_enough(poses: Array[Pose], times: Array, bat: float) -> void:
	var need := []
	for q in poses:
		q.loose = 0.0
		q.open = 0.0
		var a := view._strain(r, q, q.bat_down, 0)
		var b := view._strain(r, q, q.bat_down, 1)
		need.append(a if a.length() > b.length() else b)
	for i in poses.size():
		var sum := Vector3()
		var all := 0.0
		var top := 0.0
		for d in range(-14, 15):
			var o := clampi(i + d, 0, poses.size() - 1)
			var k := exp(-0.5 * pow((times[o] - times[i]) / 0.035, 2.0))
			sum += need[o] * k
			all += k
			top = maxf(top, (need[o] as Vector3).length() * k)
		if top < 0.001:
			continue
		# The way is the middle of the neighbours, the size is the largest need nearby.
		var most := (sum / all).normalized() * top
		var held := exp(-pow(times[i] / 0.05, 2.0))
		StreetView._reach_out(poses[i], most * lerpf(lerpf(1.0, 0.45, bat / 0.62), 1.0, held))
		poses[i].bat_at -= most * bat * (1.0 - held)


## The search for the arms over the whole movement.
func arms(poses: Array[Pose], strip: Strip) -> void:
	var times := Clip.moments()
	var n := poses.size()
	var cost: Array = [[], []]
	var from: Array = [[], []]
	var at: Array = [[], []]
	var pole: Array = [[], []]
	for i in n:
		var q := poses[i]
		for side in 2:
			var a := q.bat_at + q.bat_down * StreetView.BETWEEN_HANDS * side
			var f := r.shoulder(q, 1.0 if side == 0 else -1.0)
			from[side].append(f)
			at[side].append(a)
			var line := (a - f).normalized()
			# The first direction for the elbow: down, a little out.
			var p := Vector3(0, -1, 0) - line * line.dot(Vector3(0, -1, 0))
			if p.length() < 0.25:
				p = (q.elbow_l if side == 0 else q.elbow_r)
				p -= line * line.dot(p)
			pole[side].append(p.normalized())
			var c := PackedFloat32Array()
			c.resize(TURNS * ROUND)
			for u in TURNS:
				for v in ROUND:
					c[u * ROUND + v] = view._arm_cost(r, side, f, a, q.bat_down, q.bat_face, u * TURN, (pole[side][i] as Vector3).rotated(line, v * TAU / ROUND))
			cost[side].append(c)
	# How the zero of the elbow itself turns from one moment to the next.
	var drift: Array = [[0.0], [0.0]]
	for side in 2:
		for i in range(1, n):
			var l0: Vector3 = (at[side][i - 1] - from[side][i - 1]).normalized()
			var l1: Vector3 = (at[side][i] - from[side][i]).normalized()
			var moved := Quaternion(l0, l1) * (pole[side][i - 1] as Vector3)
			drift[side].append((pole[side][i] as Vector3).signed_angle_to(moved, l1) / (TAU / ROUND))
	var hold: Array = StreetView.HOLD
	# How far the bat rolls over: one line for both hands.
	var rolls := 35
	var best := []
	var back := []
	for i in n:
		# After the ball the wrists may roll over, that is how a bat comes round.
		var loose := maxf(strip.at(times[i]).loose, smoothstep(0.03, 0.09, times[i]))
		var stiff := lerpf(5.0, 0.12, loose)
		var row := PackedFloat32Array()
		var b := PackedInt32Array()
		for k in rolls:
			var roll := (k - 17) * TURN
			var c := stiff * roll * roll
			for side in 2:
				var least := 1e9
				for x: float in XS:
					var u := posmod(roundi((roll + float(hold[side]) + x) / TURN), TURNS)
					for v in ROUND:
						least = minf(least, float(cost[side][i][u * ROUND + v]) + 1.4 * x * x)
				c += minf(least, 60.0)
			var from_ := k
			if i > 0:
				var dt := times[i] - times[i - 1]
				var low := 1e9
				for o in range(maxi(0, k - 3), mini(rolls, k + 4)):
					var w := float(best[i - 1][o]) + 0.0016 * pow((k - o) * TURN, 2.0) / dt
					if w < low:
						low = w
						from_ = o
				c = c * dt * 60.0 + low
			row.append(c)
			b.append(from_)
		best.append(row)
		back.append(b)
	var roll_at := PackedFloat32Array()
	roll_at.resize(n)
	var k_ := 0
	for k in rolls:
		if best[n - 1][k] < best[n - 1][k_]:
			k_ = k
	for i in range(n - 1, -1, -1):
		roll_at[i] = (k_ - 17) * TURN
		k_ = back[i][k_]
	soft(roll_at, times, 0.018)
	for i in n:
		var held := exp(-pow(times[i] / 0.03, 2.0))
		roll_at[i] = lerpf(roll_at[i], clampf(roll_at[i], -0.32, 0.32), held)
	# Then each arm for itself: how the fingers point and where the elbow is.
	for side in 2:
		var states := XS.size() * ROUND
		var sum := []
		var prev := []
		for i in n:
			var row := PackedFloat32Array()
			var b := PackedInt32Array()
			row.resize(states)
			b.resize(states)
			var dt := (times[i] - times[i - 1]) if i > 0 else 1.0
			for xi in XS.size():
				var place: float = (roll_at[i] + float(hold[side]) + XS[xi]) / TURN
				var part: float = place - floorf(place)
				var u: int = posmod(int(floorf(place)), TURNS)
				var w_: int = (u + 1) % TURNS
				for v in ROUND:
					var c: float = lerpf(cost[side][i][u * ROUND + v], cost[side][i][w_ * ROUND + v], part) + 1.4 * XS[xi] * XS[xi]
					var s := xi * ROUND + v
					b[s] = s
					if i > 0:
						var low := 1e9
						for xo in range(maxi(0, xi - 1), mini(XS.size(), xi + 2)):
							for d in range(-3, 4):
								# Where it stood a moment ago, seen from the new zero.
								var o := posmod(v + d - roundi(drift[side][i]), ROUND)
								var step := (d - (float(drift[side][i]) - roundi(drift[side][i]))) * TAU / ROUND
								var w: float = sum[i - 1][xo * ROUND + o] + (0.0022 * step * step + 0.004 * pow((xi - xo) * 0.2, 2.0)) / dt
								if w < low:
									low = w
									b[s] = xo * ROUND + o
						c = c * dt * 60.0 + low
					row[s] = c
			sum.append(row)
			prev.append(b)
		var s_ := 0
		for s in states:
			if sum[n - 1][s] < sum[n - 1][s_]:
				s_ = s
		var xs := PackedFloat32Array()
		var ways: Array[Vector3] = []
		xs.resize(n)
		ways.resize(n)
		for i in range(n - 1, -1, -1):
			xs[i] = XS[s_ / ROUND]
			var line: Vector3 = (at[side][i] - from[side][i]).normalized()
			ways[i] = (pole[side][i] as Vector3).rotated(line, (s_ % ROUND) * TAU / ROUND)
			s_ = prev[i][s_]
		soft(xs, times, 0.022)
		# The steps of the search are 15 degrees. Softened they become one line.
		var out: Array[Vector3] = []
		for i in n:
			var add := Vector3()
			for o in range(maxi(0, i - 14), mini(n, i + 15)):
				add += ways[o] * exp(-0.5 * pow((times[o] - times[i]) / 0.020, 2.0))
			out.append(add.normalized())
		for i in n:
			var q := poses[i]
			if side == 0:
				q.set_meta("face", q.bat_face)
			var face: Vector3 = q.get_meta("face")
			view._set_hand(r, q, side, from[side][i], at[side][i], q.bat_down, face, roll_at[i] + float(hold[side]) + xs[i], out[i])
	for i in n:
		poses[i].bat_face = (poses[i].get_meta("face") as Vector3).rotated(poses[i].bat_down, roll_at[i])


## Where a wrist would have to bend further than wrists do, the bat waits for the arm or goes ahead of it. Never at the ball.
func follow(poses: Array[Pose]) -> void:
	var times := Clip.moments()
	var by: Array[Vector3] = []
	for i in poses.size():
		var q := poses[i]
		var sum := Vector3()
		var all := 0.0
		for side in 2:
			var f := r.shoulder(q, 1.0 if side == 0 else -1.0)
			var w := q.hand_l if side == 0 else q.hand_r
			var j := Rig.bend(f, w, r.upper, r.fore, q.elbow_l if side == 0 else q.elbow_r)
			var arm := (w - j[0]).normalized()
			var dir := q.point_l if side == 0 else q.point_r
			var thumb := (q.bat_down - dir * q.bat_down.dot(dir)).normalized()
			var palm := dir.cross(thumb) if side == 0 else thumb.cross(dir)
			var bend_ := asin(clampf(-arm.dot(palm), -1.0, 1.0))
			var tip := atan2(arm.dot(thumb), arm.dot(dir))
			var b := clampf(bend_, -0.72, 0.72)
			var t := clampf(tip, -0.38, 0.80)
			if b == bend_ and t == tip:
				continue
			var may := (dir * cos(t) + thumb * sin(t)) * cos(b) - palm * sin(b)
			var turn := Quaternion(may.normalized(), arm)
			var v := turn.get_axis() * clampf(turn.get_angle(), 0.0, 1.2) if turn.get_angle() > 0.0005 else Vector3()
			sum += v * v.length()
			all += v.length()
		by.append(sum / all if all > 0.0001 else Vector3())
	for i in poses.size():
		var add := Vector3()
		var all := 0.0
		for o in range(maxi(0, i - 14), mini(poses.size(), i + 15)):
			var k := exp(-0.5 * pow((times[o] - times[i]) / 0.022, 2.0))
			add += by[o] * k
			all += k
		add = add / all * (1.0 - exp(-pow(times[i] / 0.028, 2.0))) * 0.9
		var a := add.length()
		if a > 0.0005:
			poses[i].bat_down = poses[i].bat_down.rotated(add / a, a).normalized()
			var face: Vector3 = poses[i].get_meta("face")
			poses[i].bat_face = face.rotated(add / a, a)
		else:
			poses[i].bat_face = poses[i].get_meta("face")


static func soft(v: PackedFloat32Array, times: PackedFloat32Array, wide: float) -> void:
	var was := v.duplicate()
	for i in v.size():
		var sum := 0.0
		var all := 0.0
		for o in range(maxi(0, i - 16), mini(v.size(), i + 17)):
			var k := exp(-0.5 * pow((times[o] - times[i]) / wide, 2.0))
			sum += was[o] * k
			all += k
		v[i] = sum / all


func measure(poses: Array[Pose], ball: Vector3, hit: Pose) -> Dictionary:
	var over := 0.0                      # how long a wrist is past its limit, in ms
	var m := {"wrist": 0.0, "tip": 0.0, "turn": 0.0, "ribs": 0.0, "short": 0.0, "ball": 0.0, "shake": 0.0}
	var times := Clip.moments()
	var when := {}
	var rows := []
	var joints := []
	for i in poses.size():
		var q := poses[i]
		rows.append(Clip.row(q))
		var line_ := "%6.3f " % times[i]
		for side in 2:
			var f := r.shoulder(q, 1.0 if side == 0 else -1.0)
			var w := q.hand_l if side == 0 else q.hand_r
			var e := q.elbow_l if side == 0 else q.elbow_r
			var j := Rig.bend(f, w, r.upper, r.fore, e)
			var arm := (w - j[0]).normalized()
			var dir := q.point_l if side == 0 else q.point_r
			var thumb := (q.bat_down - dir * q.bat_down.dot(dir)).normalized()
			var palm := dir.cross(thumb) if side == 0 else thumb.cross(dir)
			var now_ := {"wrist": absf(asin(clampf(-arm.dot(palm), -1.0, 1.0))), "tip": absf(atan2(arm.dot(thumb), arm.dot(dir))), "ribs": r.in_ribs(f, w, e), "short": f.distance_to(w) - (r.upper + r.fore)}
			for k: String in now_:
				if now_[k] > m[k]:
					m[k] = now_[k]
					when[k] = "%s%.2f" % ["LR"[side], times[i]]
			if now_.tip > 1.05 or now_.wrist > 0.95:
				over += (times[mini(i + 1, times.size() - 1)] - times[i]) * 1000.0
			line_ += " | tip %5.2f bend %5.2f far %.2f elbow %5.2f" % [atan2(arm.dot(thumb), arm.dot(dir)), asin(clampf(-arm.dot(palm), -1.0, 1.0)), f.distance_to(w) / (r.upper + r.fore), j[0].y]
			if side == 1 and tell and times[i] > -0.25 and times[i] < 0.45 and i % 2 == 0:
				print(line_, "  hands ", q.bat_at.snapped(Vector3.ONE * 0.01), " down ", q.bat_down.snapped(Vector3.ONE * 0.01), " chest ", snappedf(q.chest_turn.y, 0.01), " hips ", q.hips.snapped(Vector3.ONE * 0.01))
			if side == 0:
				joints.append(j[0])
		if absf(times[i]) < 0.004:
			m.ball = maxf(m.ball, q.bat_at.distance_to(hit.bat_at))
	for i in range(1, joints.size() - 1):
		var a: Vector3 = (joints[i + 1] - joints[i]) / (times[i + 1] - times[i])
		var b: Vector3 = (joints[i] - joints[i - 1]) / (times[i] - times[i - 1])
		var sh := (a - b).length() / (times[i + 1] - times[i - 1]) * 2.0
		if sh > m.shake:
			m.shake = sh
			when.shake = "%.2f" % times[i]
	m.when = when
	m.over = over
	m.clip = Clip.pack(rows, ball)
	return m


# ---- the bowler and the fielders

func make_bodies() -> void:
	var all := {}
	for kind: int in BallRule.Kind.values():
		all["bowl/%d" % kind] = [Moves.bowl(kind), -0.56, 0.95]
	all["throw"] = [Moves.throw_in(), 0.0, 1.25]
	for i in MoveLibrary.CATCH.size():
		all["catch/%d" % i] = [Moves.catch_ball(MoveLibrary.CATCH[i]), -0.35, 0.55]
	for i in MoveLibrary.DIVE.size():
		all["dive/%d" % i] = [Moves.dive(MoveLibrary.DIVE[i]), -0.40, 1.6]
	var lib := MoveLibrary.new()
	r = view.bowler
	for name_: String in all:
		lib.clips[name_] = body(name_, all[name_][0], all[name_][1], all[name_][2])
	ResourceSaver.save(lib, "res://look/library/bodies.res", ResourceSaver.FLAG_COMPRESS)
	print("BODIES ", all.size(), " movements, ", FileAccess.get_file_as_bytes("res://look/library/bodies.res").size() / 1024, " KB")


func body(name_: String, strip: Strip, from: float, to: float) -> Dictionary:
	# Hips lead, the chest follows, the arm comes last: that is where the speed of a bowler and of a throw comes from.
	var rows := []
	var n := int((to - from) * RATE) + 1
	for i in n:
		var t := from + i / RATE
		var q := strip.at(t).copy()
		var ease_ := smoothstep(from, from + 0.10, t) * (1.0 - smoothstep(to - 0.15, to, t)) * (0.0 if name_.begins_with("catch") else 1.0)
		if ease_ > 0.0:
			var ahead := strip.at(t + 0.016 * ease_).hips_turn
			q.hips_turn = ahead
		rows.append(Clip.body_row(q))
	var first: PackedFloat32Array = rows[0].duplicate()
	var last: PackedFloat32Array = rows[n - 1].duplicate()
	var idx := func(names: Array) -> Array:
		var out := []
		for k: String in names:
			var i := Clip.BODY.find(k) * 3
			out.append_array([i, i + 1, i + 2])
		return out
	smooth(rows, 0.020, idx.call(["hips_turn", "chest_turn", "look", "knee_l", "knee_r"]))
	smooth(rows, 0.012, idx.call(["hips"]))
	smooth(rows, 0.007, idx.call(["hand_l", "hand_r", "foot_l", "foot_r", "toe_l", "toe_r", "grip_l", "grip_r"]))
	var times := PackedFloat32Array()
	var poses: Array[Pose] = []
	for i in range(0, n, 2):
		times.append(from + i / RATE)
		var q := Clip.body_pose(rows[i])
		q.foot_l.y = maxf(q.foot_l.y, 0.075)
		q.foot_r.y = maxf(q.foot_r.y, 0.075)
		poses.append(q)
	if name_.begins_with("bowl"):
		# A bowler does not throw: from the hip over the top and through the ball the arm is one straight line. The shoulder goes up with it,
		# so its length is counted from where the shoulder really is.
		var whole := (r.upper + r.fore) * 0.992
		for i in poses.size():
			var straight := smoothstep(-0.21, -0.15, times[i]) * (1.0 - smoothstep(0.075, 0.20, times[i]))
			if straight <= 0.0:
				continue
			var q := poses[i]
			var far := q.hand_r
			for again in 6:
				var f := r.shoulder(q, -1.0)
				q.hand_r = f + (far - f).normalized() * whole
			q.hand_r = far.lerp(q.hand_r, straight)
	var worst := 0.0
	var was := 0.0
	for side in 2:
		var sums := []
		var backs := []
		var poles := []
		var lines := []
		for i in poses.size():
			var q := poses[i]
			var f := r.shoulder(q, 1.0 if side == 0 else -1.0)
			var w := q.hand_l if side == 0 else q.hand_r
			var want := (q.elbow_l if side == 0 else q.elbow_r).normalized()
			var line := (w - f).normalized()
			var p := want - line * want.dot(line)
			if p.length() < 0.15:
				p = Vector3(0.1, -0.2, -1) - line * line.dot(Vector3(0.1, -0.2, -1))
			p = p.normalized()
			lines.append(line)
			poles.append(p)
			was = maxf(was, r.in_ribs(f, w, p))
			var row := PackedFloat32Array()
			var b := PackedInt32Array()
			var dt := 2.0 / RATE
			for v in ROUND:
				var a := v * TAU / ROUND
				var deep := maxf(0.0, r.in_ribs(f, w, p.rotated(line, a)))
				var off := angle_difference(0.0, a)
				var c := 60.0 * deep * deep + 5.0 * deep + 0.10 * off * off
				var from_ := v
				if i > 0:
					var moved := Quaternion(lines[i - 1], line) * (poles[i - 1] as Vector3)
					var drift := p.signed_angle_to(moved, line) / (TAU / ROUND)
					var low := 1e9
					for d in range(-3, 4):
						var o := posmod(v + d - roundi(drift), ROUND)
						var step := (d - (drift - roundi(drift))) * TAU / ROUND
						var k: float = sums[i - 1][o] + 0.0022 * step * step / dt
						if k < low:
							low = k
							from_ = o
					c = c * dt * 60.0 + low
				row.append(c)
				b.append(from_)
			sums.append(row)
			backs.append(b)
		var s := 0
		for v in ROUND:
			if sums[-1][v] < sums[-1][s]:
				s = v
		var ways: Array[Vector3] = []
		ways.resize(poses.size())
		for i in range(poses.size() - 1, -1, -1):
			ways[i] = (poles[i] as Vector3).rotated(lines[i], s * TAU / ROUND)
			s = backs[i][s]
		for i in poses.size():
			var add := Vector3()
			for o in range(maxi(0, i - 9), mini(poses.size(), i + 10)):
				add += ways[o] * exp(-0.5 * pow((times[o] - times[i]) / 0.022, 2.0))
			add = add.normalized()
			if side == 0:
				poses[i].elbow_l = add
			else:
				poses[i].elbow_r = add
			var f := r.shoulder(poses[i], 1.0 if side == 0 else -1.0)
			worst = maxf(worst, r.in_ribs(f, poses[i].hand_l if side == 0 else poses[i].hand_r, add))
	var out := []
	for q in poses:
		out.append(Clip.body_row(q))
	print("%-10s %d moments, arms in the ribs %.3f, before %.3f" % [name_, out.size(), worst, was])
	return Clip.pack(out, Vector3(), times)
