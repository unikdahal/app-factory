class_name OverPlay
extends Node3D
## One over in the street. Asks the rules what happens and lets the street show it.
## Touches come in with their own times. The picture never decides anything.

signal ball_done(result: Dictionary)
## Somebody on the street says something: {who, face, text}
signal said(beat: Dictionary)
## A shot with a name was played well.
signal shot_played(name_: String)

enum State { WAIT, RUN_UP, FLIGHT, AFTER, CUT, REPLAY, DONE }

const RUN_UP := 1.9
const RUN_UP_QUICK := 1.35
## Everybody has his own run-up: four steps of the slow ones, ten of the fast ones.
const RUNS_FROM := {"small": 1.60, "girl": 1.50, "sunny": 1.65, "bablu": 1.70, "boy": 1.90, "neel": 2.25, "rafi": 2.45,
	"omi": 1.80, "tej": 2.75, "p1": 1.95, "p2": 2.20, "p4": 1.85, "p5": 2.35, "baker": 1.45, "driver": 1.50, "machine": 2.10}
const PITCH := 15.0
const BOWLER_Z := -PITCH + 0.48
## Metres of a full step to the side.
const STEP_ASIDE := 0.40
const STEP_BACK := 0.27                    # so far his feet go back from a short ball
## Separate the pace of the cut from how much of the field stays visible.
const CUT_SHADE := 0.18
const CUT_OUT := 0.13
const CUT_IN := 0.24
const LATEST := 0.035                     # s behind the bat at which a ball can still be met

var view: StreetView
var cam: Camera3D
var hud: Hud
var sounds: Sounds
var thumb := Thumb.new()
var fit := Fit.new()
var tune := BallRule.TUNING.duplicate()
var player := {"timing": 0.0, "power": 0.0, "placing": 0.0}
var ground: Dictionary = BallRule.GROUNDS.street.duplicate()
var field: Array = BallRule.FIELD_STREET
var calm := false
var vibrate := true
var air_hit := false                     # Easy: the switch between ground and air
var state := State.WAIT
var paused := false

var plan := {}                            # the match that is played. Empty: practice, one over after the other
var told := false                         # the story goes on by itself after the first ball
var opening := false                     # the very first ball of a new game
var over_no := 1
var best := 0
var balls_ever := 0
var results: Array = []                  # one entry for each ball of this over
var wides := 0                            # each is one run, and the ball is bowled again
var _hits: Array = []                     # angles of the last fours and sixes in a row to one side
var _walks := -1                          # the friend who has been sent to another place and goes there now
var _back := -1.0                         # the ball comes back to the bowler through the air
var log_: Array = []                     # the last 60 balls, for the test page
var frames := PackedFloat32Array()
var driver: Callable                      # a computer player, for pictures and walks

var _ball := {}
var _ground := {}                         # the street as it is for this ball
var _result := {}
var _release := 0.0                      # ms on the engine clock
var _run_up := RUN_UP
var _state_at := 0.0
var _held := 0.0                          # ms of freeze since the release
var _hold_until := 0.0
var _bowl: Motion
var _shot: Swing
var _swing := false                       # the flick has begun
var _swing_ms := 0.0
var _decided := false
var _decide_at := 0.0
var _contact := 0.0                       # seconds after the release at which bat and ball meet
var _hit_from := Vector3()
var _path := PackedVector3Array()
var _pace := PackedFloat32Array()        # how fast each fielder runs now
var _round_no := PackedFloat32Array()    # and how far his feet have turned
var _bat_pose: Pose
var _lift := 0.0                          # 0 bat down, 1 bat up
var _breath := 0.0
var _heard := {}
var _trail := PackedVector3Array()
var _feet := 0.0
var _spots: Array[Vector3] = []
var _seed := 1
var _cam_pos := Vector3()
var _cam_look := Vector3()
var _cam_fov := 36.0
var _kick := 0.0
var _fielder_at: Array[Vector3] = []
var _said := false
var _early_tap := false
var _last_perfect := false
var _move := 0.0                          # where the batter stands: 1 a step to the off side
var _move_to := 0.0
var _move_base := 0.0
var _called := false                      # somebody asked for a run on this ball
var _offered := -1.0
const Running := preload("res://look/running.gd")
var _support := 1.0
var _run_from: Pose                       # how he stood when he set off
var _run_x := 0.0
var _thrown := -1.0                       # when the ball leaves the hand of the fielder, and how fast
var _throw_v := BallRule.THROW_SPEED
var _arrive := -1.0                       # when it is back at the stumps
var _cut := 0.0
var heat := 0.0                           # how much the street is with you: 1 is on fire
var arrows := false                      # the arrow stays, whatever part it is
var aid := true                          # ring and arrow that show when and where
var _seen_ms := 0.0                       # the clock of the picture
var _cam_v := Vector3()
var _look_v := Vector3()
var _fov_v := 0.0
var _told := {}                           # what has been said in this match
var _replay := -1.0
var _breath_run := 0.0
var _owed := false                        # the story came between two balls: bowl the next one afresh


func _ready() -> void:
	view = StreetView.new()
	add_child(view)
	view.build()
	view.life.over = self
	cam = Camera3D.new()
	cam.keep_aspect = Camera3D.KEEP_HEIGHT
	cam.near = 0.2
	cam.far = 400.0
	add_child(cam)
	cam.make_current()
	_take_places()
	set_hand(1.0)
	_bat_pose = Moves.stance()
	if OS.has_feature("android"):
		# A software rasterizer may stall before the first timing sample.
		# Set the 3D budget before warm-up. Leave the 2D controls at native size.
		var device := RenderingServer.get_video_adapter_name().to_lower()
		var software := "swiftshader" in device or "llvmpipe" in device or "softpipe" in device
		var saved := int(Store.fetch("light", -1))
		if software or saved > 0:
			lighter(3 if software else saved, true)
			if software:
				get_viewport().scaling_3d_scale = 0.50
			print("CC: initial 3D scale ", get_viewport().scaling_3d_scale)
	view.warm_up()


func set_hand(h: float) -> void:
	view.set_hand(h)
	for i in _spots.size():
		_fielder_at[i] = Vector3(_spots[i].x * h, 0, _spots[i].z)
	_settle_camera(1.0)


## Everybody to his place. `keep`: only the numbers change, they walk there themselves.
func _take_places() -> void:
	_spots.clear()
	_fielder_at.resize(field.size())
	for i in field.size():
		var f: Array = field[i]
		_spots.append(Vector3(f[1] * DMath.sin_deg(f[0]), 0, -f[1] * DMath.cos_deg(f[0])))
		_fielder_at[i] = Vector3(_spots[i].x * view.hand, 0, _spots[i].z)


func start_over(seed_value: int) -> void:
	hud.leave_summary()
	field = Career.field_of(plan) if not plan.is_empty() and not opening else BallRule.FIELD_STREET.duplicate(true)
	field = field.slice(0, view.fielders.size())
	wides = 0
	_hits = []
	_walks = -1
	_back = -1.0
	_take_places()
	for q: Rig in view.fielders + [view.batter, view.bowler]:
		q.dirty(0.0, 0.0, 0.0)
	view.show_roof_line(plan.get("rule", "") == "roof")
	_bigs = 0
	_sixes = 0
	_outs_shown = 0
	_film_this = false
	_wants_replay = false
	_owed = false
	_replay = -1.0
	_seed = seed_value
	results.clear()
	practice_balls.clear()
	_clips.clear()
	_return_card.clear()
	_told.clear()
	view.life.broken = false
	heat = 0.0
	hud.board(self)
	next_ball(true)
	if opening:
		_settle_camera()


## After a break the ball that was in the air is bowled again. Nothing is counted twice.
func again() -> void:
	if _intro >= 0.0:
		_end_intro()
	if state in [State.CUT, State.REPLAY, State.DONE]:
		return
	if count_now():
		return
	if not finished():
		next_ball(true)
		_ready_in = 2.1                        # three, two, one: nobody is thrown into the next ball


# ---- the three small games of the training page, and what one wishes for in practice

## What this bat sounds like and how fast it goes round, 1 is the old one.
var bat_tone := 1.0
var bat_way := 1.0
var bat_door := false

var drill := {}                           # {"kind", "balls", "points"}
# Snapshots belong to this practice over only. Never save them with a career.
var practice_balls: Array[Dictionary] = []
var wish := {}                            # {"kind", "length"}, -1 is any
var _tins: Array[float] = []              # where they stand, in degrees
const TIN_FAR := 13.0


func start_drill(kind: String) -> void:
	drill = {"kind": kind, "balls": {"timing": 10, "power": 5, "placing": 8, "shot": 3}[kind], "points": 0}
	_tins.clear()
	if kind == "placing":
		_tins.append_array([-30.0, 9.0, 48.0])
	view.show_tins(_tins, TIN_FAR)


# At most one practice over in memory. These are display inputs, never
# persisted to a career or re-scored. Copy arrays that next_ball clears.
var _clips: Array[Dictionary] = []
var _return_card := {}
var _return_index := 0


func _record_clip() -> void:
	_clips.append({
		"ball": _ball, "ground": _ground, "result": _result.duplicate(true),
		"shot": _shot, "args": _shot_args.duplicate(), "path": _path.duplicate(),
		"hit": _hit_from, "contact": _contact, "move": _move_to,
		"late": [_late_a, _late_b, _late_from, _late_to],
		"parry": _parry_time, "who": _parry_who, "point": _parry_point,
		"bowler": _bowler_home, "thrown": _thrown, "hand": view.hand,
	})


func _load_clip(clip: Dictionary) -> void:
	_ball = clip.ball
	_ground = clip.ground
	_result = clip.result
	_shot = clip.shot
	_shot_args = clip.args
	_path = clip.path.duplicate()
	_hit_from = clip.hit
	_contact = clip.contact
	_move_to = clip.move
	_late_a = clip.late[0]
	_late_b = clip.late[1]
	_late_from = clip.late[2]
	_late_to = clip.late[3]
	_parry_time = clip.parry
	_parry_who = clip.who
	_parry_point = clip.point
	_bowler_home = clip.bowler
	_thrown = clip.thrown
	_bowl = Motion.of("bowl/%d" % _ball.kind)
	view.spin = float(_ball.get("turn", 0.0)) * clip.hand
	_swing = _shot != null
	_decided = true


func watch_delivery(index: int) -> bool:
	if state != State.DONE or not hud._summary.get("review", false) or not _return_card.is_empty():
		return false
	if not plan.is_empty() or opening or index < 0 or index >= _clips.size():
		return false
	_return_card = hud._summary.duplicate(true)
	_return_index = index
	hud.leave_summary()
	hud.show_easy(false)
	_load_clip(_clips[index])
	set_hand(_clips[index].hand)
	_wants_replay = true
	_film_this = false
	hud.shade = CUT_SHADE
	_after_cut()
	return true


func repeat_delivery(index: int) -> bool:
	if state != State.DONE or not plan.is_empty() or opening or not drill.is_empty():
		return false
	if index < 0 or index >= practice_balls.size() or index >= results.size():
		return false
	drill = {"kind": "repeat", "points": 0, "balls": 3, "delivery": practice_balls[index]}
	start_over(_seed)
	return true


func end_drill() -> void:
	drill = {}
	_tins.clear()
	view.show_tins(_tins, TIN_FAR)


## The first lesson: four things, each until it works. Bablu throws the ball and says what to do.
const LESSON := ["tap", "short", "long", "side"]


func start_lesson() -> void:
	drill = {"kind": "lesson", "balls": 99, "points": 0, "step": 0}
	wish = {}


func _learns() -> void:
	var r := _result
	var ok := false
	match LESSON[int(drill.step)]:
		"tap": ok = r.contact == BallRule.Contact.BLOCKED
		"short": ok = r.stroke == BallRule.Stroke.PUSH and r.contact <= BallRule.Contact.GOOD
		"long": ok = r.stroke >= BallRule.Stroke.NORMAL and r.contact <= BallRule.Contact.GOOD
		"side": ok = absf(_move_to) > 0.15 and r.contact <= BallRule.Contact.GOOD
	if not ok:
		drill.tries = int(drill.get("tries", 0)) + 1
		if int(drill.tries) < 4:
			return
	# After four tries he goes on as well: nobody is kept in school.
	drill.tries = 0
	drill.step = int(drill.step) + 1
	if ok:
		sounds.play("chalk", 0.0)
		sounds.play("clap", -8.0)
	if int(drill.step) >= LESSON.size():
		drill.balls = results.size()


func _score() -> void:
	if drill.kind == "lesson":
		_learns()
		return
	var r := _result
	var p := 0
	match drill.kind:
		"timing":
			# Ten points for the best moment, one less for every seven milliseconds.
			p = clampi(roundi(10.0 - (absf(r.t) - 5.0) / 7.0), 0, 10) if r.contact <= BallRule.Contact.EDGE and r.stroke > BallRule.Stroke.BLOCK else 0
		"power":
			p = roundi(float(results[-1].far)) if r.out == BallRule.Out.NO and r.contact <= BallRule.Contact.EDGE else 0
		"shot":
			p = int(Shots.name_of(_ball, r.stroke, float(r.get("angle", 0.0))) == drill.shot)
		"placing":
			p = int(_tin_hit)
			if results.size() % 3 == 0:
				view.show_tins(_tins, TIN_FAR)
	_tin_hit = 0
	drill.points = int(drill.points) + p
	hud.gain(p)


var _tin_hit := 0


## Does the ball run into one of the tins? They fall with a sound.
func _watch_tins(p: Vector3) -> void:
	if _tins.is_empty() or p.y > 0.6:
		return
	for i in _tins.size():
		if view.tin_stands(i) and Vector2(p.x, p.z).distance_to(view.tin_at(i)) < 0.85:
			view.knock_tin(i, p)
			_tin_hit += 1
			sounds.play_at("roof", p, 0.0, 1.35)
			Phone.tick(2)


var _ready_in := 0.0
var _hears := 0.0                         # the bowler still talks. A tap, and he runs


## A ball that has been hit counts, also when the game is left while it still rolls. Nobody gets it back by closing the game.
func count_now() -> bool:
	if state != State.AFTER or not _decided or _result.is_empty() or not _result.has("runs"):
		return false
	_finish_ball()
	return true


## A match that was left, exactly as it was.
func resume(was: Dictionary) -> void:
	start_over(int(was.seed))
	for r: Dictionary in was.results:
		var q := r.duplicate()
		for k: String in ["runs", "out", "contact"]:
			q[k] = int(q[k])
		results.append(q)
	heat = float(was.heat)
	wides = int(was.get("wides", 0))
	if was.has("field") and was.field.size() == field.size():
		field = was.field.duplicate(true)
		_take_places()
	hud.board(self)
	for k: Variant in was.told:
		_told[int(k) if str(k).is_valid_int() else k] = true
	hud.board(self)
	if not finished():
		next_ball(true)


func as_it_is() -> Dictionary:
	return {"seed": str(_seed), "results": results.duplicate(true), "heat": heat, "told": _told.duplicate(), "wides": wides, "field": field.duplicate(true)}


func needed() -> int:
	return 1 if opening else int(plan.balls) if not plan.is_empty() else int(drill.balls) if not drill.is_empty() else 6


func outs() -> int:
	var n := 0
	for r: Dictionary in results:
		n += int(r.out != 0)
	return n


## A match ends early when the runs are there or nobody is left to bat.
func finished() -> bool:
	if results.size() >= needed():
		return true
	return not plan.is_empty() and not opening and (total() >= int(plan.need) or outs() >= int(plan.outs))


# ---------------------------------------------------------------- one ball

var _ties := false                       # he ties his shoe before this ball
var _shoe_start := -1.0                  # after the keeper has thrown the ball back
var shoe_close := false
const SHOE_WAIT := 1.90


func next_ball(first := false) -> void:
	var n := results.size()
	_ties = false
	_shoe_start = -1.0
	if shoe_close:
		view.show_laces(false)
		shoe_close = false
	var kinds := [BallRule.Kind.STRAIGHT, BallRule.Kind.IN, BallRule.Kind.AWAY, BallRule.Kind.SLOWER]
	var g := Career.ground_of(plan)
	if plan.is_empty():
		# Practice: the bowler gets to know you, a little faster from over to over.
		var known := clampf((over_no - 2) / 14.0, 0.0, 1.0)
		g.level = 0.20 * known
		g.flight_ms = lerpf(1300.0, 1050.0, known)
		g.ease = lerpf(1.6, 1.2, known)
		if not drill.is_empty():
			g.level = 0.0
			g.flight_ms = 1380.0 if drill.kind != "lesson" else 1500.0
			g.ease = 1.5
			g.nasty = 0.0
		elif not wish.is_empty():
			if int(wish.get("kind", -1)) >= 0:
				kinds = [int(wish.kind)]
			g.nasty = 0.0
			if wish.get("slow", false):
				g.flight_ms *= 1.65
		view.ball_is(0)
	else:
		var b := Career.bowls(plan, n)
		kinds = b.kinds
		view.change_bowler(b.who)
		view.ball_is(1 if b.second else 0)
	if tune.flight_ms > 0.0:
		g.flight_ms = tune.flight_ms
	if heat >= 1.0:
		g.ease *= 1.25                         # the whole street is with you
		g.soft *= 1.08
		g.soft_big *= 1.08
	_ground = g
	if plan.is_empty() and not opening and drill.get("kind", "") == "repeat":
		# Reuse the actual trajectory, including spin, bounce and pace.
		# Fresh copies keep the three attempts independent.
		_ground = drill.delivery.ground.duplicate(true)
		_ball = drill.delivery.ball.duplicate(true)
	elif opening:
		g.flight_ms = 1450.0
		g.ease = 1.9
		_ball = BallRule.make(g, BallRule.Kind.STRAIGHT, BallRule.Length.FULL, 0.35, false, Dice.mix(_seed, n))
	elif balls_ever < 3:
		# The first balls of a new player come one kind at a time.
		_ball = BallRule.make(g, BallRule.Kind.STRAIGHT, [0, 1, 0][balls_ever], [0.5, -0.6, -0.2][balls_ever], false, Dice.mix(_seed, n))
	else:
		var mind := Career.asks(plan, _seed, n, _hits, wides) if not plan.is_empty() else {}
		if mind.get("fast", false):
			g.flight_ms *= 0.87
		_ties = not plan.is_empty() and not view.ball_second and Career.ties_shoe(plan, mind.get("fast", false))
		_ball = BallRule.bowl(g, g.level, kinds, Dice.mix(_seed, n + 100 * wides), mind)
		if mind.has("away"):
			_tell_once("my_plan", view.bowler)
		if plan.is_empty() and (int(wish.get("length", -1)) >= 0 or not drill.is_empty()):
			# What he asked for in practice, or what a small game needs.
			var long: int = int(wish.get("length", -1)) if drill.is_empty() else [BallRule.Length.FULL, BallRule.Length.GOOD, BallRule.Length.FULL][n % 3]
			_ball = BallRule.make(g, kinds[n % kinds.size()] if drill.is_empty() else BallRule.Kind.STRAIGHT, long, [0.3, -0.35, 0.05, 0.6][n % 4], false, Dice.mix(_seed, n))
		if drill.get("kind", "") == "shot":
			var own := Shots.ball_for(drill.shot, g, Dice.mix(_seed, n))
			if not own.is_empty():
				_ball = own
		if drill.get("kind", "") == "lesson":
			var at: int = mini(int(drill.step), 3)
			_ball = BallRule.make(g, BallRule.Kind.STRAIGHT, BallRule.Length.GOOD if at < 2 else BallRule.Length.FULL, [0.0, 0.3, 0.35, 0.95][at], false, Dice.mix(_seed, n))
	_bowl = Motion.of("bowl/%d" % _ball["kind"])
	view.spin = float(_ball.get("turn", 0.0)) * view.hand
	_late_name = ""
	_late_a = 0.0
	_late_b = 0.0
	_late_from = 0.0
	_late_to = 0.01
	_waits_for(_asks_for(), _ball["bounce_at"], float(_ball["flight"]) - 0.05)
	if (_result.get("contact", 0) in [BallRule.Contact.MISSED, BallRule.Contact.LEFT]) and not first and _result.get("out", 0) == 0 and not _result.get("leg", false):
		_back = 0.0                            # whoever stands behind the sticks throws it back
	_result = {}
	_shot = null
	_swing = false
	_decided = false
	_said = false
	_held = 0.0
	_waited = 0.0
	waits = false
	_tap_t = 0.0
	_hold_until = 0.0
	_heard.clear()
	_trail.clear()
	_path.clear()
	on_him = false
	_pace.fill(0.0)
	_feet = 0.0
	_step = null
	_cut = 0.0
	_lands = -1.0
	view.batter.soft = Rig.SOFT
	view.batter.pace = 1.0
	_run_up = RUNS_FROM.get(view.bowler.who, RUN_UP) if first or not _early_tap else RUN_UP_QUICK
	_early_was = _early_tap
	if _early_tap:
		_back = -1.0
	_first_look = first
	_early_tap = false
	thumb.begin()
	view.reset_stumps()
	view.roofs_cheer(false)
	Rig.cut()
	view.set_hand(view.hand)
	view.batter.face(5 if n % 3 == 2 else 0)
	_move = 0.0
	_move_to = 0.0
	_move_base = 0.0
	_backs = 0.0
	_called = false
	_sent_back = false
	_called_at = -1.0
	_offered = -1.0
	_run_from = null
	_thrown = -1.0
	_arrive = -1.0
	_parry_time = -1.0
	_parry_who = -1
	_drop_at = -1.0
	_throw_v = BallRule.THROW_SPEED
	_breath_run = 0.0
	hud.offer_run(-1.0)
	_hears = 0.0
	if not plan.is_empty() and not opening:
		if n == 0:
			_tell("start")
		_tell("ball%d" % (n + 1))
		if n == 1 and absf(float(_ground.get("wind", 0.0))) > 0.1:
			_tell_once("wind", view.partner)
		if n == 1 and view.umpire != null and view.place == "street" and Career.part_of(plan) == 3:
			_tell_once("umpire", view.partner)
		if n == needed() - 1:
			_tell("last")
		for k in [12, 6]:
			if int(plan.need) - total() <= k:
				_tell("need%d" % k)
	view.bowler.face(0)
	if drill.get("kind", "") == "lesson" and int(drill.step) < LESSON.size() and int(drill.get("said", -1)) != int(drill.step):
		drill.said = int(drill.step)
		_tell_once("lesson_" + LESSON[int(drill.step)], view.bowler, 1)
		_hears = 2.2
	hud.quiet()
	_ready_in = 0.0
	_intro = -1.0
	hud.intro = ""
	if first and n == 0 and wides == 0 and not plan.is_empty() and not opening and not calm and not driver.is_valid():
		_intro = 0.0
		hud.intro = Words.say("episode") % (Career.index_of(plan) + 1) + ": " + str(plan.name)
		hud.intro_line = Words.say("need_in") % [int(plan.need), int(plan.balls)] + ("  ·  " + str(plan.line) if plan.has("line") else "")
	_go(State.WAIT)


## How much of the arrow is still there, `t` seconds after the ball left the hand.
func arrow_left(t: float) -> float:
	if balls_ever < 10 or arrows or plan.is_empty():
		return 1.0
	var part := Career.part_of(plan)
	if part < 3:
		return 1.0
	if part >= 6:
		return 0.0
	return 1.0 - smoothstep(float(_ball["bounce_at"]) - 0.12, float(_ball["bounce_at"]) + 0.02, t)


## How wide the timing is for a normal stroke at this ball. The ring turns gold by this.
func help_window() -> float:
	return BallRule.window(_ball, BallRule.Stroke.NORMAL, 1.0, player, _ground.level, tune) * float(_ground.get("ease", 1.0))


func _go(s: State) -> void:
	state = s
	_state_at = Phone.now_ms()


func _since() -> float:
	return (Phone.now_ms() - _state_at) / 1000.0


## Seconds after the ball left the hand, as the picture shows it.
func _t(now: float) -> float:
	return (now - _release - _held) / 1000.0


## The time and place of a finger, in pixels of the screen.
func touch(kind: int, at_ms: float, p: Vector2) -> void:
	var screen := p * hud.size.x / maxf(1.0, DisplayServer.window_get_size().x)
	if paused or (kind == 0 and hud.is_button(screen)):
		return
	if state == State.CUT:
		return
	if state == State.REPLAY and not look.is_empty():
		if kind == 0:
			look.at = p
		elif kind == 2 and look.has("at"):
			var by: Vector2 = (p - look.at) / thumb.dp
			look.at = p
			look.yaw = float(look.yaw) - by.x * 0.011
			look.pitch = clampf(float(look.pitch) + by.y * 0.006, 0.04, 1.25)
		return
	if state == State.REPLAY:
		if kind == 0 and _replay > 0.3:
			_end_replay()
		return
	if _intro >= 0.0:
		if kind == 0 and _intro > 0.35:
			_end_intro()
		return
	if kind == 0:
		_move_base = _move_to
		if state == State.WAIT and _since() > 0.4:
			_hears = 0.0
	var what := thumb.feed(kind, at_ms, p)
	if kind == 2 and thumb.down and state in [State.WAIT, State.RUN_UP] and thumb.mode != Thumb.Mode.EASY and not opening:
		var far := (p.x - thumb.down_pos.x) / thumb.dp
		far = signf(far) * maxf(0.0, absf(far) - 8.0) / 74.0
		_move_to = clampf(snappedf(_move_base + far * view.hand, 0.05), -1.0, 1.0)
	if kind == 0:
		if state == State.DONE and (not plan.is_empty() or (opening and told)):
			return
		if state == State.DONE and _since() > 0.7 and hud.review_tap(screen):
			return
		if state == State.DONE and _since() > 0.7 and hud.wants_back(screen):
			hud.leave_drill.emit()
			return
		if state == State.DONE and _since() > 0.7:
			hud.leave_summary()
			ball_done.emit({})
			return
		if state == State.AFTER and _t(at_ms) > _contact + 0.75:
			_early_tap = true                      # no more runs, next ball
	if what == "down" and state != State.AFTER and state != State.DONE:
		sounds.play("lift", -8.0)
	if state == State.AFTER and _result.contact == BallRule.Contact.LEFT and what in ["start", "let_go"] and at_ms - _release < _ball["flight"] * 1000.0 + 500.0:
		# The thumb came, but the ball was gone. Say so, or nobody learns it.
		_result.t = at_ms - _release - (_ball["flight"] * 1000.0 - BallRule.LEAD_MS) - fit.used()
		hud.too_late(self, view.world(_ball["to"][0], _ball["to"][1], 0.0))
		sounds.play("air", -4.0)
	if state != State.FLIGHT or _swing:
		return
	var ideal: float = _ball["flight"] * 1000.0 - BallRule.LEAD_MS
	match thumb.mode:
		Thumb.Mode.FLICK:
			if what == "start":
				if _rel(thumb.start_at) < ideal - 330.0:
					thumb.begin()                      # still finding the grip
				else:
					_begin_swing(thumb.start_at)
			elif what == "tap" and _rel(at_ms) > ideal - 430.0:
				_begin_swing(at_ms)
				_decide({"stroke": BallRule.Stroke.BLOCK, "angle": 0.0, "size": 0.0})
		Thumb.Mode.HOLD:
			if what == "let_go" and _rel(at_ms) > ideal - 330.0:
				_begin_swing(at_ms)
				if thumb.size < 12.0:
					_decide({"stroke": BallRule.Stroke.BLOCK, "angle": 0.0, "size": thumb.size})
				else:
					_decide(thumb.stroke())
		Thumb.Mode.EASY:
			if what == "down" and _rel(at_ms) > ideal - 330.0:
				_begin_swing(at_ms)
				_decide({"stroke": BallRule.Stroke.BIG if air_hit else BallRule.Stroke.NORMAL, "angle": _gap() * view.hand, "size": 80.0})


## Easy: the widest gap that this ball likes.
func _gap() -> float:
	var top := 0.0
	var best_score := -1.0
	for side: float in BallRule.natural_sides(_ball, _move_to):
		for off in range(-36, 37, 6):
			var a: float = side + off
			var gap := 180.0
			for f: Array in field:
				gap = minf(gap, DMath.angle_between(a, f[0]))
			var score := BallRule.suit_of(_ball, a, tune, _move_to) * (0.55 + 0.45 * minf(gap, 26.0) / 26.0)
			if score > best_score:
				best_score = score
				top = a
	return DMath.wrap_deg(top)


## His feet stay where they are, when the thumb was on the glass before the ball hit the ground and has not left it.
## Whoever plays with one tap (Easy) does it by being there in time.
func holds_still() -> bool:
	return thumb.mode == Thumb.Mode.EASY or _rel(thumb.down_at) < float(_ball["bounce_at"]) * 1000.0 + 40.0


func feet_go() -> bool:
	return str(_ground.get("feet", "")) != "" and _ball.get("length", 0) == BallRule.Length.SHORT


var _backs := 0.0                         # 0 he stands where he stood, 1 a whole step back


## At the moment the ball hits the ground the feet decide, not he.
func _feet_decide(t: float, dt: float) -> void:
	if not feet_go() or t < float(_ball["bounce_at"]) - 0.02:
		return
	var goes: bool = _ground.feet == "go" or not (thumb.down and holds_still()) and not (_swing and holds_still())
	if goes and _backs <= 0.0 and not _swing:
		_backs = 0.001
		_late_name = ""
		_waits_for(_asks_for(), t, maxf(float(_ball["flight"]) - 0.05, t + 0.05))
		sounds.play_at("step", view.batter.position, -9.0, 0.8)
		view.puff(view.batter.position + Vector3(0, 0.05, 0.1), 0.42, Color("#B9C48A"))
	if _backs > 0.0:
		_backs = move_toward(_backs, 1.0, dt / 0.20)


func _begin_swing(at_ms: float) -> void:
	_swing = true
	_swing_ms = _rel(at_ms) if not waits else _ball["flight"] * 1000.0 - BallRule.LEAD_MS + fit.used()
	_decide_at = at_ms + BallRule.READ_MS
	var s := _swing_ms / 1000.0
	var ideal_hit := s + BallRule.LEAD_MS / 1000.0 - fit.used() / 1000.0
	var flight: float = _ball["flight"]
	# Early: the ball is met in front of the body. Late: beside it.
	_contact = clampf(flight + (ideal_hit - flight) * 0.5, flight - 0.045, flight + 0.060)
	_contact = maxf(_contact, _t(Phone.now_ms()) + 0.030)


## Milliseconds after the release, without the time the ball has waited.
func _rel(at_ms: float) -> float:
	return at_ms - _release - _held


## The very first ball waits in the air until you flick. The next three only slow down before the bat. After that you know how it goes.
func _teach(now: float, dt: float) -> void:
	waits = false
	if _swing or driver.is_valid() or not aid or not (opening or balls_ever < 4):
		return
	var over_: float = _t(now) * 1000.0 - (_ball["flight"] * 1000.0 - BallRule.LEAD_MS + fit.used())
	if opening:
		if over_ > 0.0 and _waited < 12.0:
			_waited += dt
			_held += over_
			waits = true
	elif over_ > -260.0 and over_ < 120.0:
		_held += dt * 1000.0 * 0.50


var waits := false                       # the ball hangs in the air: now!
var _waited := 0.0


func _ball_place(t: float) -> Vector3:
	var flight: float = _ball["flight"]
	var u := t
	if t > flight and not (_decided and _result.contact == BallRule.Contact.MISSED):
		u = flight + (t - flight) * 0.55              # the eye forgives this, the bat gets its time
		if _swing:
			u = minf(u, flight + LATEST)              # a phone that stumbles must not send him after the ball
	var p := BallRule.at(_ball, u - _late(t))
	return view.world(p[0], p[1], p[2])


## The rules count to the crease. But a drive meets the ball a step in front of it and a cut behind it, and then the ball has to be
## there when the bat is. So it comes a few hundredths of a second later or earlier than counted, and nobody sees where that begins.
var _late_a := 0.0
var _late_b := 0.0
var _late_from := 0.0
var _late_to := 1.0


func _late(t: float) -> float:
	return lerpf(_late_a, _late_b, smoothstep(_late_from, _late_to, t))


func _time_of(far: float) -> float:
	return far * (float(_ball["flight"]) - float(_ball["bounce_at"])) / -float(_ball["bounce"][2])


func _waits_for(name_: String, from: float, to: float) -> void:
	var e: Array = _ball["to"]
	var b := _time_of(Swing.meets(name_, Vector3(0.0, e[1], float(e[0]) - _move_to * STEP_ASIDE)) - (STEP_BACK if _backs > 0.0 else 0.0))
	_late_a = _late(from)
	_late_from = from
	_late_to = maxf(to, from + 0.02)
	_late_b = b


## When the ball is at the stumps in the picture.
func _at_stumps() -> float:
	return BallRule.time_at_stumps(_ball) + _late(10.0)


func _build_shot(stroke: int, angle: float, missed: bool) -> void:
	var name_ := Shots.name_of(_ball, stroke, angle)
	var key := "%s %s" % [name_, missed]
	if name_ != _late_name:
		_late_name = name_
		_waits_for(name_, _t(_seen_ms), _contact)
	var when: float = _contact if _contact < _ball["flight"] else _ball["flight"] + minf((_contact - _ball["flight"]) * 0.55, LATEST)
	var p := BallRule.at(_ball, when - _late_b)
	# Early or late he meets it further in front or nearer to him, but only as far as arms are long. A few thousandths of a second in the
	# picture of the ball do the rest.
	var behind := STEP_BACK if _backs > 0.0 else 0.0
	var far := behind - float(p[2]) - Swing.meets(name_, Vector3(0.0, p[1], p[0] - _move_to * STEP_ASIDE))
	if not missed and far != clampf(far, -0.09, 0.13):
		_late_b += _time_of(clampf(far, -0.09, 0.13) - far)
		p = BallRule.at(_ball, when - _late_b)
	var at := Vector3(behind - p[2], p[1], p[0] - _move_to * STEP_ASIDE)   # batting space
	if missed:
		at += Vector3(0.05, 0.10 if p[1] < 0.7 else -0.16, -0.10)
	var s := _t(_seen_ms) - _contact
	# He goes on from where he waits. The time that is left until the ball is there decides how fast the bat comes down.
	var waits_at := lerpf(STEP_FROM, STEP_TO, _feet) if _feet > 0.0 else -0.30
	var lead := Swing.LEAD * maxf(0.035, -s) / -waits_at
	if _shot == null:
		_shot = Swing.new()
		_shot.lead = lead
		_shot.way = bat_way
		_shot.aim(name_, at, missed)
		if view.batter_solved != null:
			_shot.come_from(Clip.row(view.batter_solved), minf(s, -0.01), clampf(-s * 0.9, 0.05, 0.16), 0.24)
			_shot.clear_grip(view.batter)
	elif key != _shot_key:
		# The flick turned out different from its beginning: he changes over softly.
		var was := _shot.row(s)
		_shot.aim(name_, at, missed)
		_shot.come_from(was, s, 0.09, 0.20)
		_shot.clear_grip(view.batter)
	_shot_key = key
	_shot_args = [at, angle, stroke, name_, int(_ball["length"])]


var _shot_args := []
var _shot_key := ""
var _late_name := ""


func _decide(s: Dictionary) -> void:
	_decided = true
	var rel: float = s.angle * view.hand                # the rules count from the off side
	var touch_ := {"stroke": s.stroke, "angle": DMath.wrap_deg(rel), "start_ms": roundf(_swing_ms * 10.0) / 10.0, "move": _move_to, "held": holds_still()}
	player.fit_ms = roundf(fit.used() * 10.0) / 10.0
	player.help = fit.help
	_result = BallRule.play(_ball, touch_, player, _ground, field, tune)
	_result.touch = touch_
	_result.size = s.size
	_house_rules()
	_build_shot(s.stroke, touch_.angle, _result.contact == BallRule.Contact.MISSED)
	_plan_throw()
	if s.stroke != BallRule.Stroke.BLOCK:
		fit.add_error(_result.t + player.fit_ms)
	var off := Vector3()
	_hit_from = _ball_place(_contact)
	var raw: PackedFloat64Array = _result.path
	if raw.size() >= 3:
		off = _hit_from - view.world(raw[0], raw[1], raw[2])
	for i in range(0, raw.size(), 3):
		# The rules start at the middle of the bat, the picture where they really met.
		var k := maxf(0.0, 1.0 - i / 45.0)
		_path.append(view.world(raw[i], raw[i + 1], raw[i + 2]) + off * k * k)
	_let_it_fall()


## The ball hit his leg in front of the sticks. In the street the first time is free.
func _house_rules() -> void:
	if not _result.get("leg", false):
		return
	if plan.is_empty() or opening:
		return
	if legs() % 2 == 1:
		_result.out = BallRule.Out.LEG


func legs() -> int:
	var n := 0
	for r: Dictionary in results:
		n += int(r.get("leg", false))
	return n


## A line that is not in the story, once in a match.
func _tell_once(key: String, r: Rig, face := 0) -> void:
	if r == null or _told.has(key):
		return
	_told[key] = true
	var text := Words.say(key)
	r.says(text, face, view.batter.global_position + Vector3(0, 1.5, 0))
	said.emit({"who": r.who, "text": text, "face": face})


## The rules say who catches the ball as soon as he can reach it, high over his head. Nobody catches like that when he has a choice:
## he lets it come down to his chest, or it nearly gets away and he throws himself at it. Only the picture changes, never the result.
func _let_it_fall() -> void:
	_spill_lag = -1.0
	_parry_time = -1.0
	_parry_who = -1
	var n := _path.size()
	for event: Array in _result.events:
		if event[1] == "dropped" and n > 0:
			_parry_time = float(event[0])
			_parry_who = int(event[2])
			_parry_point = _path[clampi(roundi(_parry_time / _result.step), 0, n - 1)]
			break
	if _result.out != BallRule.Out.CAUGHT or n < 4 or _path[n - 1].y < 1.6:
		return
	var who: int = _result.fielder
	if who < 0 or who >= _fielder_at.size():
		return
	var home := _fielder_at[who]
	var tall: float = view.fielders[who].scale.y
	var v := (_path[n - 1] - _path[n - 2]) / float(_result.step)
	var p := _path[n - 1]
	var more := PackedVector3Array()
	var chest := -1
	var low := -1
	while more.size() < 48 and p.y > 0.5 * tall:
		v.y -= 9.8 * float(_result.step)
		p += v * float(_result.step)
		more.append(p)
		var far := Vector2(p.x - home.x, p.z - home.z).length()
		var time: float = _result.gather_at + more.size() * float(_result.step) - BallRule.FIELDER_WAIT * 0.7
		if chest < 0 and v.y < 0.0 and p.y < 1.42 * tall and far / time < 3.6:
			chest = more.size()
		if v.y < 0.0 and p.y < 0.95 * tall and far > 2.8 and (far - Moves.REACH) / time > 3.6 and (far - Moves.REACH) / time < 6.6:
			low = more.size()
	var take := chest if chest > 0 else low
	if take < 0:
		return
	_path.append_array(more.slice(0, take))
	_result.gather_at += take * float(_result.step)
	for e: Array in _result.events:
		if e[1] == "caught":
			e[0] = _result.gather_at


func _process(real_dt: float) -> void:
	var dt := Clock.delta(real_dt)
	var now := _picture_clock(dt)
	frames.append(dt * 1000.0)
	if frames.size() > 600:
		frames = frames.slice(300)
	_keep_smooth(real_dt)
	if paused:
		Phone.touches()
		return
	for s: Array in Phone.touches():
		touch(s[0], s[1], s[2])
	if driver.is_valid():
		driver.call(self, now)
	_breath += dt * 1.7
	_move = move_toward(_move, _move_to, dt / 0.22) if state in [State.WAIT, State.RUN_UP] else _move_to
	if _run_from == null and state != State.REPLAY and state != State.CUT:
		view.batter.position.x = _move * STEP_ASIDE * view.hand
		view.batter.position.z = STEP_BACK * smoothstep(0.0, 1.0, _backs)
		view.batter.position.y = 0.035 * sin(PI * clampf(_backs, 0.0, 1.0))
		_partner_waits()
	_dim(dt)
	view.breathe(dt)
	match state:
		State.WAIT:
			_idle_people(dt)
			_bowler_waits()
			_batter_waits(dt)
			if _intro >= 0.0:
				_introduce(dt)
				_punch(dt)
				return
			hud.count_in = ceili((_ready_in - _since()) / 0.7) if _ready_in > 0.0 else 0
			var turn := 0.30 if _first_look or _early_was else TURNS + 0.06
			var ready := maxf(turn, maxf(_ready_in, maxf(_hears, 1.0 if _back >= 0.0 else 0.0)))
			if _since() > ready and (not _ties or _shoe_start >= 0.0 and _since() - _shoe_start > SHOE_WAIT):
				hud.count_in = 0
				_hears = 0.0
				view.bowler.hushes()
				_release = Phone.now_ms() + _run_up * 1000.0
				_go(State.RUN_UP)
			_go_home(dt)
		State.RUN_UP:
			var t := _t(now)
			_heart()
			_drum()
			_show_bowler(t)
			_batter_waits(dt)
			_idle_people(dt)
			_ball_in_hand()
			_clap_along(t)
			_go_home(dt)
			if t >= 0.0:
				# From here on the thumb belongs to the shot.
				thumb.down_pos = thumb.pos
				thumb.begin()
				_go(State.FLIGHT)
		State.CUT:
			if _replay < 0.0 and _shot_args.size() > 0 and not paused:
				# Keep following the live play until the cut.
				state = State.AFTER
				_play(_t(now), now, dt)
				state = State.CUT
			if _cut >= 1.0:
				_after_cut()
		State.REPLAY:
			_show_replay(dt)
		State.FLIGHT, State.AFTER:
			if now < _hold_until:
				_held = _hold_until - _release - _hold_t * 1000.0
				_punch(dt)
				return
			if _hold_until > 0.0:
				_held = _hold_until - _release - _hold_t * 1000.0
				_hold_until = 0.0
			_held += dt * 1000.0 * _slow_down(_t(now))
			if state == State.FLIGHT:
				_teach(now, dt)
			_play(_t(now), now, dt)
		State.DONE:
			_idle_people(dt)
			view.bowler.position = Vector3(0.52, 0, BOWLER_Z + Bowling.AFTER)
			StreetView.turn_to(view.bowler, Vector3(0, 0, 1))
			view.bowler.apply(Moves.stand(sin(_breath)))
			_batter_waits(dt)
			_go_home(dt, 0.5)
	_punch(dt)


var _slow := 0.0
var _fast := 0.0
var step_down := 0                       # 0 full picture, 1 to 3 less of it


## If the phone can't hold 50 pictures a second for two seconds, the picture gets lighter. The ball never gets slower.
func _keep_smooth(dt: float) -> void:
	if Clock.fixed or Engine.get_process_frames() < 90 or DisplayServer.get_name() == "headless":
		return
	_slow = clampf(_slow + (dt if dt > 0.020 else -dt * 0.5), 0.0, 3.0)
	# Smooth edges are extra. They come only when the phone has shown for four seconds that it has time to spare.
	_fast = _fast + dt if dt < 0.0178 else 0.0
	if _fast > 4.0 and step_down == 0 and state != State.FLIGHT and get_viewport().msaa_3d == Viewport.MSAA_DISABLED:
		_resize(1.0, Viewport.MSAA_2X)
	if _slow >= 2.0 and step_down < 3 and state != State.FLIGHT:
		step_down += 1
		_slow = 0.0
		_resize([1.0, 1.0, 0.8, 0.66][step_down])
		if step_down == 2:
			for w in view.watchers:
				w.visible = false
			for f in view.fielders:
				f.shadow.visible = false
		Store.put("light", step_down)
		print("CC: lighter picture ", step_down)


func lighter(level: int, initial := false) -> void:
	step_down = clampi(level, 0, 3)
	var scale_3d: float = [1.0, 1.0, 0.8, 0.66][step_down]
	if initial:
		# No completed frame exists yet for the transition cover.
		get_viewport().scaling_3d_scale = scale_3d
	else:
		_resize(scale_3d)
	if step_down >= 2:
		for w in view.watchers:
			w.visible = false
		for f in view.fielders:
			f.shadow.visible = false


## The engine shows one broken picture whenever the size changes. The last good one covers it.
func _resize(size: float, smooth := Viewport.MSAA_DISABLED) -> void:
	var cover := CanvasLayer.new()
	cover.layer = 100
	var r := TextureRect.new()
	r.texture = ImageTexture.create_from_image(get_viewport().get_texture().get_image())
	r.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	r.stretch_mode = TextureRect.STRETCH_SCALE
	r.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	r.mouse_filter = Control.MOUSE_FILTER_IGNORE
	cover.add_child(r)
	add_child(cover)
	get_viewport().scaling_3d_scale = size
	get_viewport().msaa_3d = smooth
	for i in 3:
		await get_tree().process_frame
	cover.queue_free()


var _hold_t := 0.0


func _freeze(ms: float, t: float) -> void:
	if calm:
		return
	_hold_t = t
	_hold_until = Phone.now_ms() + ms


func _once(key: String) -> bool:
	if _heard.has(key):
		return false
	_heard[key] = true
	return true


# ---------------------------------------------------------------- the ball is alive

func _play(t: float, now: float, dt: float) -> void:
	_show_bowler(t)
	var flight: float = _ball["flight"]
	if _swing and not _decided:
		if now >= _decide_at or not thumb.down:
			_decide(thumb.stroke())
		else:
			var g := thumb.stroke()
			_build_shot(g.stroke, DMath.wrap_deg(g.angle * view.hand), false)
	var contact: bool = _decided and not (_result.contact in [BallRule.Contact.MISSED, BallRule.Contact.LEFT])
	var met: bool = contact and t >= _contact
	if not met:
		if state == State.FLIGHT:
			_idle_people(dt)
		_before_bat(t, dt)
		var gone := t > flight + 0.16
		if gone and not _swing:
			_result = BallRule.play(_ball, {"stroke": BallRule.Stroke.NONE, "angle": 0.0, "start_ms": 0.0}, player, _ground, field, tune)
			_result.touch = {"stroke": 0, "angle": 0.0, "start_ms": 0.0}
			_result.size = 0.0
			_house_rules()
			_swing = true
			_decided = true
			_contact = flight
		if _decided and _result.contact in [BallRule.Contact.MISSED, BallRule.Contact.LEFT]:
			_past_the_bat(t)
	else:
		if _once("met"):
			_bat_meets_ball(t)
			if _hold_until > 0.0:
				_show_batter(_contact)
				view.place_ball(_hit_from)
				return
		_after_bat(t, dt)
	if _runs_now(t - _contact) and not _his_moment(t):        # when the eye goes to him, he stands before it and does not run on
		_run_between(t - _contact, dt)
	else:
		_show_batter(t)
	_offer_run(t)
	if state == State.AFTER:
		var known := _known_at()
		if not _said and t >= known and (_offered < 0.0 or _early_tap or _all_yours() and t > _contact + float(_result.get("back_at", 0.0)) - 0.4):
			_said = true
			_said_at = t
			# Once it is about the boy, once about the shot.
			_film_this = false
			if (_result.six or (_result.four and _last_perfect)) and not calm and not opening and not _early_tap and not driver.is_valid():
				# Not every good ball again: each six but the first, and every third of the perfect fours.
				_film_this = balls_ever > 6 and (_sixes > 0 if _result.six else _bigs % 3 == 1)
				_bigs += int(not _result.six)
				_sixes += int(_result.six)
			if _result.out in [BallRule.Out.BOWLED, BallRule.Out.CAUGHT, BallRule.Out.LEG] and not calm and not opening and not _early_tap and not driver.is_valid() and _outs_shown < 2 and not plan.is_empty():
				_film_this = true                  # how did that happen? Twice in a match, later one knows
				_outs_shown += 1
			if _result.four and _result.contact <= BallRule.Contact.GOOD and not opening and not calm and not driver.is_valid() and Store.fetch("first_four", false) == false and not plan.is_empty():
				Store.put("first_four", true)
				_film_this = true
				_first_four = true
			_say_result()
		if _said and _cut <= 0.0 and t - _said_at > (0.25 if _early_tap else _time_to_look()):
			_finish_ball()


## The moment at which everyone knows what this ball was worth.
func _known_at() -> float:
	match _result.out:
		BallRule.Out.BOWLED: return (_contact + 0.50 if _result.contact == BallRule.Contact.EDGE else _at_stumps() + 0.36)
		BallRule.Out.LEG: return float(_ball["flight"]) + 0.45
		BallRule.Out.CAUGHT_BEHIND: return _contact + TO_KEEPER + 0.12
		BallRule.Out.CAUGHT: return _contact + _result.gather_at + 0.10
		BallRule.Out.RUN_OUT: return _contact + _arrive + 0.05
		BallRule.Out.OVER_ROOF: return _contact + maxf(_result.rope_at - 0.1, 0.8)
	if _result.contact in [BallRule.Contact.MISSED, BallRule.Contact.LEFT]:
		return _at_stumps() + 0.30
	if _result.four or _result.six:
		return _contact + _result.rope_at + (0.05 if _result.four else -0.25)
	var legs: Array = _result.get("legs", [])
	if legs.is_empty():
		return _contact + maxf(0.60, minf(_result.gather_at + 0.10, 1.9))
	return _contact + maxf(float(legs[-1]) + _leg(), _arrive if _called else 0.0) + 0.04


## How long a result stands before the next ball.
func _time_to_look() -> float:
	if _result.out != BallRule.Out.NO:
		return 1.95 if not _film_this and not calm else 1.35
	if _film_this:
		return 0.95
	if _result.six or (_result.four and _last_perfect):
		return 2.05 if not calm else 1.6
	if _result.four:
		return 1.45
	return 0.75 if _called else (0.42 if _result.runs > 0 else 0.40)


var _said_at := 0.0


func _leg() -> float:
	return float(_ground.run_s)


func _before_bat(t: float, dt: float) -> void:
	_feet_decide(t, dt)
	var p := _ball_place(t)
	# Match every delivery to the actual release frame, including slow frames.
	var age := maxf(0.0, t - _release_sample)
	if age < 0.18:
		p += (_hand_ball - _ball_place(_release_sample)) * (1.0 - smoothstep(0.0, 0.18, age))
	view.place_ball(p)
	# A fast ball draws a longer line behind it than a slow one.
	var quick := clampf((_kmh() - 38.0) / 16.0, 0.0, 1.0)
	if quick > 0.02 and t > 0.12:
		var line := PackedVector3Array()
		for i in 7:
			line.append(_ball_place(t - (6 - i) * lerpf(0.004, 0.017, quick)))
		view.draw_streak(line, cam.global_position, 0.021, Color(1.0, 1.0, 0.85, 0.12 + 0.30 * quick))
	var at: float = _ball["bounce_at"]
	var from := at - 0.32
	var b: Array = _ball["bounce"]
	# The place where it will land is clear at the beginning. From part to part one has to read it more from his hand.
	var clear := lerpf(1.0, 0.30, clampf(float(_ground.level) / 0.20, 0.0, 1.0)) if aid else 0.30
	view.mark_short(feet_go())
	view.show_mark(view.world(b[0], 0, b[2]), clampf((t - from) / 0.32, 0.0, 1.0), clear *
		clampf((t - from) / 0.09, 0.0, 1.0) * clampf((at + 0.13 - t) / 0.13, 0.0, 1.0))
	if t >= at and _once("bounce"):
		var wet: bool = _ground.get("rule", "") == "wet"
		sounds.play_at("ground_wet" if wet else "ground", view.world(b[0], b[1], b[2]), -4.0)
		if not sounds.on:
			_buzz(0)                            # who plays without sound feels it
		view.puff(view.world(b[0], 0.06, b[2]), (0.75 if wet else 0.55) * (1.0 if sounds.on else 1.7), Color("#C9D6E2") if wet else Looks.CHALK if false else Color("#E0C08A"))
	if t > 0.0 and _once("release"):
		view.bowler.face(4)
	# The feet move while the ball is on its way.
	if not _swing and not _ball.get("bouncer", false) and t > at - 0.22 and thumb.mode != Thumb.Mode.EASY or t > _ball["flight"] - 0.42 and not _swing and not _ball.get("bouncer", false):
		_feet = minf(1.0, _feet + dt / 0.26)
		if _feet > 0.85 and _once("foot_dust"):
			view.puff(view.batter.global_transform * (view.batter.shown().foot_l * Vector3(view.hand, 0, 1) + Vector3(0, 0.05, 0)), 0.32)


var _hand_ball := Vector3()
var _release_sample := 0.0


func _ball_in_hand() -> void:
	var r := view.bowler
	r.cup_ball(1.0)
	_hand_ball = r.global_transform * r.ball_socket()
	_release_sample = maxf(0.0, _t(_seen_ms)) if state == State.RUN_UP else 0.0
	view.place_ball(_hand_ball, true, r.global_basis * r.hand_r.basis)
	view.show_mark(Vector3(), 0, 0)


func _bat_meets_ball(t: float) -> void:
	_go(State.AFTER)
	var c: int = _result.contact
	_last_perfect = c == BallRule.Contact.PERFECT
	match c:
		BallRule.Contact.PERFECT:
			sounds.impact(c, 1.0, bat_tone)
			if bat_door:
				sounds.play("hinge", -3.0, 1.5)
			_kick = 1.0
			_buzz(2)
			_freeze(70.0, t)
		BallRule.Contact.GOOD:
			sounds.impact(c, -2.0, (0.94 + 0.10 * _result.quality) * bat_tone)
			_buzz(0)
			_freeze(30.0, t)
		BallRule.Contact.EDGE:
			sounds.impact(c, -3.0)
		BallRule.Contact.BLOCKED:
			sounds.impact(c, -4.0, bat_tone)
	hud.word(self, _result, _hit_from)
	view.batter.face(5 if c != BallRule.Contact.EDGE else 3)


func _past_the_bat(t: float) -> void:
	if state == State.FLIGHT and t > _ball["flight"] - 0.02 and _once("air") and _result.contact == BallRule.Contact.MISSED:
		sounds.play("air", -2.0)
	var there := _at_stumps()
	if _result.get("leg", false) and not plan.is_empty():
		there = _ball["flight"] + 0.02
	if t < there:
		return
	if state == State.FLIGHT:
		_go(State.AFTER)
		if _result.contact == BallRule.Contact.MISSED or _result.out == BallRule.Out.NO:
			hud.word(self, _result, view.world(_ball["to"][0], _ball["to"][1], 0.0))
	var s := t - there
	if _result.out == BallRule.Out.BOWLED:
		if _once("stumps"):
			sounds.play_at("stumps", Vector3(0, 0.3, BallRule.STUMPS_Z), 0.0)
			sounds.play("breath", -4.0)
			view.puff(Vector3(0, 0.3, BallRule.STUMPS_Z), 0.9, Looks.CHALK)
			view.batter.face(2)
			view.bowler.face(1)
			if vibrate:
				Phone.soften()
		view.break_stumps(s, _ball["to"][0])
		# Down to the stumps: one sees them fly.
		_glide(Vector3(0.95 * view.hand, 1.35, 5.4), Vector3(0.0, 0.95, BallRule.STUMPS_Z - 0.3), 48.0, 0.55, 0.40, Clock.delta(get_process_delta_time()))
		var p := _ball_place(there)
		view.place_ball(p + Vector3(0.5 * s, maxf(-p.y + 0.04, 1.2 * s - 4.9 * s * s), 3.0 * s), s < 1.2)
	elif _result.get("leg", false) and not plan.is_empty():
		if _once("leg"):
			sounds.play("ground", -1.0, 0.55)
			sounds.play("ooh", -8.0)
			view.puff(_ball_place(_ball["flight"]), 0.7)
			view.batter.face(2)
			if vibrate:
				Phone.tick(1)
		var from_ := _ball_place(float(_ball["flight"]) + 0.02)
		from_.y = minf(from_.y, 0.42)
		view.place_ball(Vector3(from_.x + 0.5 * s * signf(from_.x + 0.01), maxf(BallRule.BALL_R, from_.y - 4.9 * s * s), from_.z - 0.7 * minf(s, 0.8)))
		_go_home(Clock.delta(get_process_delta_time()))
	else:
		if s > 0.10 and _once("gloves"):
			sounds.play_at("gloves", _ball_place(there), -4.0)
			view.puff(_ball_place(there) + Vector3(0, 0, 1.6), 0.7)
		view.ball.visible = s < 0.10
		view.ball_shadow.visible = s < 0.10


## The first picture across a parry shows the exact touch. Recover the
## fraction of a frame over the outgoing arc. Never delay a bounce or a
## throw, stretch a long pause, or change the clock used for run calls.
var _spill_lag := -1.0


func _field_time(s: float) -> float:
	if _parry_time < 0.0 or s < _parry_time:
		return s
	var age := s - _parry_time
	if age >= 0.16:
		return s
	if _spill_lag < 0.0:
		_spill_lag = age if age <= 0.05 else 0.0
	var until := 0.16
	for e: Array in _result.events:
		if e[0] > _parry_time:
			until = minf(until, float(e[0]) - _parry_time)
	if until <= _spill_lag or age >= until:
		return s
	return _parry_time + (age - _spill_lag) + _spill_lag * smoothstep(_spill_lag, until, age)


func _after_bat(t: float, dt: float) -> void:
	var s := _field_time(t - _contact)
	view.show_mark(Vector3(), 0, 0)
	if _result.out == BallRule.Out.CAUGHT_BEHIND:
		_behind_the_stumps(s, dt)
		return
	if _result.out == BallRule.Out.BOWLED:
		_onto_the_sticks(s, dt)
		return
	# Pose the receiver before attaching the ball to this frame's hands.
	var p := _flight_at(s)
	_chase(s, p, dt)
	if s >= (_path.size() - 1) * _result.step:
		p = _beyond(s)
	view.place_ball(p, not _heard.has("gone"))
	_watch_tins(p)
	_mark_landing(s)
	for e: Array in _result.events:
		if s >= e[0] and _once("e%.3f%s" % [e[0], e[1]]):
			_event(e, p)
	_trace(s, false)
	if _his_moment(t):
		_show_him(t - _said_at - 0.62, dt)
	else:
		_follow(p, s, dt)


## One time base for flight, deflection, bounce and replay.
func _flight_at(s: float) -> Vector3:
	if _path.is_empty():
		return _hit_from
	var f := clampf(s / float(_result.step), 0.0, _path.size() - 1)
	var i := int(f)
	return _path[i].lerp(_path[mini(i + 1, _path.size() - 1)], f - i)


## A short exposure measured in seconds, independent of render rate.
## The trace breaks at the hands and never draws through the fielder.
func _trace(s: float, replay: bool) -> void:
	_trail.clear()
	var sharp: bool = _result.contact == BallRule.Contact.PERFECT
	var life := (0.13 if sharp else 0.085) * (1.0 if view.place == "street" else 1.9)       # red on green needs a longer line
	if replay:
		life *= 0.75
	var start := maxf(0.0, s - life)
	if _parry_time >= 0.0 and s >= _parry_time:
		start = maxf(start, _parry_time)
	var end: float = (_path.size() - 1) * _result.step
	var strength := 1.0 - smoothstep(end - 0.045, end, s)
	if s > start and strength > 0.0 and not calm:
		for j in 9:
			_trail.append(_flight_at(lerpf(start, s, j / 8.0)))
		strength *= smoothstep(0.08, 0.55, _trail[0].distance_to(_trail[-1]))
	var width := clampf(cam.position.distance_to(view.ball.position) * 0.0016, 0.018, 0.060)
	view.draw_streak(_trail, cam.global_position, width, Color(1.0, 0.97, 0.69, strength * (0.78 if sharp else 0.50)))


## From the inner edge back onto his own sticks.
func _onto_the_sticks(s: float, dt: float) -> void:
	const WAY := 0.16
	var goal := Vector3(0.0, 0.34, BallRule.STUMPS_Z)
	if s < WAY:
		view.place_ball(_hit_from.lerp(goal, s / WAY))
		return
	if _once("stumps"):
		sounds.play_at("stumps", Vector3(0, 0.3, BallRule.STUMPS_Z), 0.0)
		sounds.play("breath", -4.0)
		view.puff(Vector3(0, 0.3, BallRule.STUMPS_Z), 0.9, Looks.CHALK)
		view.batter.face(2)
		view.bowler.face(1)
		if vibrate:
			Phone.soften()
	var u := s - WAY
	view.break_stumps(u, 0.0)
	view.place_ball(goal + Vector3(0.6 * u, maxf(-goal.y + 0.04, 0.8 * u - 4.9 * u * u), 2.0 * u), u < 1.0)
	_glide(Vector3(0.95 * view.hand, 1.35, 5.4), Vector3(0.0, 0.95, BallRule.STUMPS_Z - 0.3), 46.0, 0.55, 0.40, dt)


const TO_KEEPER := 0.46                  # s from the edge of the bat to his hands


## A thin edge. The eye looks back at once, and one sees him catch it, close to the ground or at his chest.
func _behind_the_stumps(s: float, dt: float) -> void:
	var r := view.keeper
	var side := signf(_hit_from.x + 0.01)
	var high: float = [0.42, 0.95, 1.25][int(_ball["seed"]) % 3]
	if _once("behind"):
		cut_at = Engine.get_process_frames()
		Rig.cut()
		r.position = StreetView.KEEPER_AT + Vector3(side * 0.34, 0, 0)
		StreetView.turn_to(r, -r.position)
		r.face(3)
		_cam_pos = Vector3(side * 1.25, 1.42, -5.6)
		_cam_look = Vector3(side * 0.20, 0.98, 2.0)
		_cam_fov = 34.0
	var u := s - TO_KEEPER
	r.apply(_catch_strip(high / r.scale.y).at(minf(u, 0.55)) if u < 0.75 else Moves.cheer(fmod(0.75 + (u - 0.75) * 1.3, 1.0)))
	# It leaves the bat, dips a little and is in his hands.
	var hands := r.global_transform * ((r.holds(0) + r.holds(1)) * 0.5)
	var k := clampf(s / TO_KEEPER, 0.0, 1.0)
	var p := _hit_from.lerp(hands, k) + Vector3(0, 0.55 * k * (1.0 - k), 0)
	view.place_ball(p, u < 0.75)
	if u > 0.0 and _once("gloves"):
		sounds.play_at("gloves", p, -1.0)
		view.batter.face(2)
		r.face(4)
		_kick = 1.0
	_glide(Vector3(side * 1.45, 1.36, -4.6), Vector3(side * 0.42, 0.98, 3.6), 25.0, 0.8, 0.8, dt)


## A high ball: a ring on the ground where it will come down, and it closes until the ball is there. Will somebody be under it?
func _mark_landing(s: float) -> void:
	if _lands < 0.0:
		_lands = 0.0
		var top := 0.0
		for i in _path.size():
			top = maxf(top, _path[i].y)
			if top > 3.2 and (_path[i].y < 0.12 or i == _path.size() - 1) and i > 20 and not _result.six:
				_lands = i / 60.0
				_lands_at = _path[i] * Vector3(1, 0, 1)
				break
	if _lands > 0.0 and s < _lands + 0.12:
		view.show_mark(_lands_at, clampf(s / _lands, 0.0, 1.0), smoothstep(0.15, 0.45, s) * clampf((_lands + 0.12 - s) / 0.12, 0.0, 1.0), 2.4)


var _lands := -1.0
var _lands_at := Vector3()


## After the rope: the ball rolls against a house, or comes down on a roof.
func _beyond(s: float) -> Vector3:
	if _result.out == BallRule.Out.CAUGHT:
		return _hands_of(_result.fielder)
	if _result.gather_at >= 0.0:
		if _drop_at >= 0.0 and s < _drop_at + 0.80:
			# Out of his hands, once up from the ground, and up again with one hand.
			var u3 := s - _drop_at
			var y := _drop_from.y + 0.9 * u3 - 4.9 * u3 * u3
			var lands := (0.9 + sqrt(0.81 + 19.6 * (_drop_from.y - BallRule.BALL_R))) / 9.8
			if u3 > lands:
				y = BallRule.BALL_R + maxf(0.0, 1.7 * (u3 - lands) - 4.9 * (u3 - lands) * (u3 - lands))
				if _once("drop_bounce"):
					sounds.play_at("ground_wet" if _ground.get("rule", "") == "wet" else "ground", _drop_from, -8.0)
			var p3 := _drop_from + _drop_way * minf(u3, 0.6)
			p3.y = y
			return p3.lerp(_hands_of(_result.fielder), smoothstep(0.62, 0.80, u3))
		if s < _thrown:
			_thrown_from = _hands_of(_result.fielder)
			return _thrown_from
		if _once("throw"):
			sounds.play("air", -9.0, 1.3)
		var hit: bool = _result.out == BallRule.Out.RUN_OUT
		var goal := Vector3(0.0 if hit else 0.34 * signf(_thrown_from.x + 0.01), 0.42 if hit else 0.62, BallRule.STUMPS_Z)
		var sec := maxf(0.05, _arrive - _thrown)
		var k := (s - _thrown) / sec
		if k >= 1.0:
			# It hits the sticks, or somebody behind them has it.
			var way := (goal - _thrown_from).normalized()
			var u := s - _arrive
			if _once("thud") and not hit:
				sounds.play_at("gloves", goal, -8.0)
			if u > (1.2 if hit else 0.22):
				_heard["gone"] = true
			return goal + Vector3(way.x * (3.0 if hit else 9.0) * u, maxf(BallRule.BALL_R - goal.y, (1.6 * u - 4.9 * u * u) if hit else -0.6 * u), way.z * (3.0 if hit else 9.0) * u)
		return _thrown_from.lerp(goal, k) + Vector3(0, sin(k * PI) * minf(sec, 1.2) * 1.1, 0)
	var p := _past_rope(s)
	if _result.six or _result.out == BallRule.Out.OVER_ROOF:
		var flat := Vector2(p.x, p.z).length()
		if (flat > 38.0 and p.y < 7.0 or p.y < 0.1) and _once("roof"):
			sounds.play_at("roof", p, 0.0)
			view.puff(p, 1.6)
			_heard["gone"] = true
		return p
	if Vector2(p.x, p.z).length() >= float(_ground.rope) + 4.0:
		_heard["gone"] = true
	return p


## Scoring ends at the rope. Keep the last velocity and let a bouncing
## four lose energy on the ground instead of freezing at its exit height.
func _past_rope(s: float) -> Vector3:
	if _path.size() < 2:
		return _flight_at(s)
	var step := float(_result.step)
	var age := maxf(0.0, s - (_path.size() - 1) * step)
	var v := (_path[-1] - _path[-2]) / step
	var p := _path[-1]
	if _result.six or _result.out == BallRule.Out.OVER_ROOF:
		return p + v * age + Vector3.DOWN * (0.5 * BallRule.GRAVITY * age * age)
	var horizontal := Vector3(v.x, 0, v.z)
	var lift := v.y
	for bounce in 5:
		var h := maxf(0.0, p.y - BallRule.BALL_R)
		var impact := sqrt(lift * lift + 2.0 * BallRule.GRAVITY * h)
		var air := (lift + impact) / BallRule.GRAVITY
		if age <= air:
			return p + horizontal * age + Vector3.UP * (lift * age - 0.5 * BallRule.GRAVITY * age * age)
		p += horizontal * air
		p.y = BallRule.BALL_R
		age -= air
		if impact > 0.0:
			horizontal *= 1.0 - 0.28 * minf(1.0, impact / (horizontal.length() + 0.1))
		lift = impact * 0.46
		if lift < 0.55:
			break
	var friction := maxf(0.01, float(_ground.get("rough", BallRule.GRASS)))
	var roll := minf(age, horizontal.length() / friction)
	return p + horizontal * roll - horizontal.normalized() * (0.5 * friction * roll * roll)


var _thrown_from := Vector3()
# Live rules can record a parry before a later pickup. A story reprieve
# (_drop_at) is different: the catch is held, then comes loose.
var _parry_time := -1.0
var _parry_who := -1
var _parry_point := Vector3.ZERO
var _drop_at := -1.0
var _drop_from := Vector3()
var _drop_way := Vector3()


## The ball was in his hands and fell out again. They run one.
func _drops() -> void:
	var s := _t(_seen_ms) - _contact
	_drop_at = s
	_drop_from = _hands_of(_result.fielder)
	var r := _who(_result.fielder)
	_drop_way = (r.basis.z * 0.5 + r.basis.x * 0.35) if r != null else Vector3(0.3, 0, 0)
	_result.out = BallRule.Out.NO
	_result.dropped = true
	_result.runs = 1
	_result.legs = [s + 0.12]
	_result.back_at = s + 2.4
	_result.fumble = 0.0
	for e: Array in _result.events:
		if e[1] == "caught":
			e[1] = "dropped"
	_plan_throw()
	_thrown = maxf(_thrown, s + 1.0)
	_arrive = maxf(_arrive, _thrown + 0.5)
	sounds.play("ooh", -3.0)


## Rule indices follow the active field, then the bowler and the keeper.
func _who(i: int) -> Rig:
	if i == _fielder_at.size() + 1:
		return view.keeper
	if i == _fielder_at.size():
		return view.bowler
	return view.fielders[i] if i >= 0 and i < view.fielders.size() else null


func _hands_of(i: int) -> Vector3:
	var r := _who(i)
	if r == null:
		return _path[_path.size() - 1] if not _path.is_empty() else Vector3()
	# Between both hands, and in the right one when he lifts it up.
	var wrists := (r.hand_l.origin + r.hand_r.origin) * 0.5
	var both := wrists + Vector3(0, lerpf(-0.034, 0.03, smoothstep(0.08, 0.32, wrists.y)), 0.05)
	return r.global_transform * both.lerp(r.holds(1), smoothstep(0.22, 0.55, r.hand_l.origin.distance_to(r.hand_r.origin)))


## Where a six comes down: a kite, a window, a tin roof, the water tank, a tree. Everything there has its own sound.
func _lands_on() -> void:
	var a := float(_result.angle)
	if view.place != "street":
		# No windows and no kites here: trees, water, the tin roof of the bakery, somebody's garden.
		var all: Array = {"river": [["ground_wet", 0.8, 2.0]], "yard": [["roof", 1.0, 2.0], ["brick", 1.0, 0.0]], "garden": [["wood", 0.9, -1.0], ["ground", 0.8, -3.0]]}.get(view.place, [["wood", 0.85, 0.0], ["ground", 0.8, -3.0], ["roof", 0.7, -3.0]])
		var one: Array = all[int(_ball["seed"]) % all.size()]
		get_tree().create_timer(0.75).timeout.connect(func() -> void: sounds.play_at(one[0], Vector3(sin(deg_to_rad(a)) * 40.0 * view.hand, 2.0, -cos(deg_to_rad(a)) * 40.0), float(one[2]) + 5.0, one[1]))
		return
	if view.life.six(a):
		sounds.play("lift", 2.0, 0.7)
		get_tree().create_timer(0.7).timeout.connect(func() -> void: said.emit({"who": "small", "text": Words.say("my_kite"), "face": 4}))
		return
	var w := view.life.window(a)
	if w != Vector3():
		get_tree().create_timer(0.55).timeout.connect(func() -> void:
			sounds.play_at("glass", w, 0.0)
			view.puff(w, 1.6, Color("#CFE0EA"))
			if not plan.get("beats", []).any(func(b: Dictionary) -> bool: return b.when == "six" and b.who == "uncle") and not plan.is_empty():
				said.emit({"who": "uncle", "text": Words.say("my_window"), "face": 5}))
		return
	var what: Array = [["roof", 1.0, 0.0], ["brick", 1.0, 0.0], ["door", 1.0, -1.0], ["wood", 1.0, 0.0], ["ground", 0.8, -4.0], ["roof", 0.62, -2.0]][int(_ball["seed"]) % 6]
	get_tree().create_timer(0.75).timeout.connect(func() -> void: sounds.play_at(what[0], Vector3(sin(deg_to_rad(a)) * 24.0 * view.hand, 3.0, -cos(deg_to_rad(a)) * 24.0), float(what[2]) + 4.0, what[1]))


func _event(e: Array, p: Vector3) -> void:
	match e[1]:
		"bounce":
			if _ground.get("rule", "") == "wet":
				view.puff(Vector3(p.x, 0.08, p.z), 0.8, Color("#C9D6E2"))        # water, not dust
				if _once("splash"):
					sounds.play_at("ground_wet", p, -2.0)
			elif _heard.size() < 14:
				sounds.play_at("ground", p, -6.0)
				view.puff(Vector3(p.x, 0.06, p.z), 0.6)
		"four":
			sounds.play("drum_four", -4.0)
			sounds.play("cheer", -4.0)
			sounds.play("clap", -3.0, 0.97 + 0.02 * (_ball["seed"] % 4))
			view.batter.face(1)
		"six":
			# For a moment nobody breathes. Then the whole street roars.
			sounds.hush(1.0)
			var high := 0.94 + 0.03 * (int(_ball["seed"]) % 4)
			get_tree().create_timer(0.30).timeout.connect(func() -> void:
				sounds.play("big_cheer", -2.0)
				sounds.play("drum_six", -4.0)
				sounds.play("clap_big", -2.0)
				sounds.play("whistle", -7.0, high))
			view.batter.face(1)
			_lands_on()
		"caught":
			sounds.play_at("gloves", p, 0.0)
			sounds.play("breath", -4.0)
			view.batter.face(2)
			if vibrate:
				Phone.soften()
		"dropped":
			sounds.play_at("gloves", _parry_point if _parry_time >= 0.0 else p, -2.0, 1.2)
			if vibrate:
				Phone.tick(1)
			sounds.play("ooh", -4.0)
		"gathered":
			sounds.play_at("step", p, -4.0)


func _buzz(strength: int) -> void:
	if vibrate:
		Phone.tick(strength)


func _say_result() -> void:
	_umpire_decides()
	hud.offer_run(-1.0)
	_warm_up()
	hud.result(self, _result)
	if _result.out == BallRule.Out.NO and (_result.four or _result.six):
		_roofs_until = _seen_ms + 2600.0
	var good: bool = _result.contact in [BallRule.Contact.PERFECT, BallRule.Contact.GOOD] and _result.suit > 0.40
	if _result.out == BallRule.Out.NO and (good and _result.runs > 0 or _result.contact == BallRule.Contact.BLOCKED):
		shot_played.emit(_result.shot)
	if _result.out == BallRule.Out.RUN_OUT:
		sounds.play("stumps", -3.0)
	if _result.out == BallRule.Out.OVER_ROOF:
		_tell("roof")
	elif _result.out != BallRule.Out.NO:
		_tell("out")
	elif _result.six:
		_tell("six")
	elif _result.four:
		_tell("four")
	elif _called:
		_tell("run")
	if _result.contact == BallRule.Contact.PERFECT and _result.out == BallRule.Out.NO:
		_tell("perfect")
	if _result.out != BallRule.Out.NO:
		sounds.play("aww", -3.0)
	elif _result.runs > 0 and not _result.four and not _result.six:
		sounds.play("chalk", -4.0)


## Good balls bring the street behind you. It claps along, and when it is all yours, everything is a little easier.
func _warm_up() -> void:
	var was := heat
	if _result.out != BallRule.Out.NO:
		heat = 0.0
	elif heat >= 1.0:
		_hot -= 1
		if _hot <= 0:
			heat = 0.45
	else:
		var more := 0.0
		match int(_result.contact):
			BallRule.Contact.PERFECT: more = 0.30
			BallRule.Contact.GOOD: more = 0.17
		if _result.runs >= 4:
			more += 0.14
		elif _result.get("called", false):
			more += 0.14
		heat = minf(1.0, heat + more)
		if heat >= 1.0:
			_hot = 4
			hud.fire()
			sounds.play("whistle", -5.0)
			sounds.play("clap_big", -4.0)
	if heat != was:
		hud.board(self)


var _hot := 0
var _beat_at := 0.0


## The last ball: one hears his heart.
func _heart() -> void:
	if not _last_ball():
		return
	var beat := int(_seen_ms / 760.0)
	if beat != _heart_no:
		_heart_no = beat
		sounds.play("beat", -5.0, 0.55)
		get_tree().create_timer(0.20).timeout.connect(func() -> void: sounds.play("beat", -9.0, 0.48))


var _heart_no := -1


## A soft drum in the last six balls, faster from ball to ball.
func _drum() -> void:
	if plan.is_empty() or opening or paused:
		return
	var left := needed() - results.size()
	if left > 6 or finished():
		return
	var beat := lerpf(340.0, 760.0, (left - 1) / 5.0)
	if _seen_ms - _drum_at > beat:
		_drum_at = _seen_ms
		_drum_no += 1
		sounds.play("drum", -4.0 if _drum_no % 2 == 0 else -8.0, 1.0 if _drum_no % 2 == 0 else 1.12)


var _drum_at := 0.0
var _drum_no := 0


## Hands that clap together while the bowler runs in, faster and faster.
func _clap_along(t: float) -> void:
	if heat < 0.45 or paused:
		return
	var step := lerpf(0.52, 0.30, clampf((t + 1.6) / 1.4, 0.0, 1.0))
	if _seen_ms - _beat_at > step * 1000.0 and t < -0.15:
		_beat_at = _seen_ms
		sounds.play("beat", lerpf(-17.0, -7.0, clampf((heat - 0.45) / 0.55, 0.0, 1.0)), 0.98 + 0.04 * randf())


## The ball is over. Finish this shot before cutting to the next one.
func _finish_ball() -> void:
	var r := _result
	var n := _path.size()
	if r.get("wide", false) and not plan.is_empty() and not opening:
		# One run, and the ball does not count.
		wides += 1
		balls_ever += 1
		hud.board(self)
		hud.offer_run(-1.0)
		_cut = 0.0
		_go(State.CUT)
		return
	results.append({"short": _ball["length"] == BallRule.Length.SHORT, "stood": r.get("stood", false), "leg": r.get("leg", false), "runs": r.runs, "out": r.out, "contact": r.contact, "four": r.four, "six": r.six, "shot": r.get("shot", ""),
		"angle": snappedf(float(r.angle) * view.hand, 0.1), "far": snappedf(Vector2(_path[n - 1].x, _path[n - 1].z).length() if n > 0 else 0.0, 0.1),
		"t": snappedf(r.t, 0.1), "suit": snappedf(float(r.get("suit", 1.0)), 0.01)})
	if plan.is_empty() and not opening and (drill.is_empty() or drill.kind == "repeat"):
		# Retain the actual timing tolerance on this ball, including ease and shot type.
		results[-1].window = r.get("window", 1.0)
		results[-1].dropped = r.get("dropped", false)
		results[-1].field = _fielder_at.duplicate()
		results[-1].rope = _ground.rope
		_record_clip()
	if plan.is_empty() and not opening and drill.is_empty():
		practice_balls.append({"ball": _ball.duplicate(true), "ground": _ground.duplicate(true)})
	if not drill.is_empty() and drill.kind != "repeat":
		_score()
	if r.four or r.six:
		_hits.append(float(r.angle))
		if _hits.size() > 3:
			_hits.pop_front()
	elif r.out != BallRule.Out.NO:
		_hits.clear()
	if r.four and not plan.is_empty() and not opening and Career.part_of(plan) >= 1 and not finished():
		var moved := BallRule.closes_gap(field, float(r.angle))
		if not moved.is_empty():
			field = moved[0]
			_walks = moved[1]
			var stood := view.fielders[_walks].position
			_take_places()
			_walk_from = stood
	view.batter.dirty(0.0, minf(0.55, results.size() * 0.035), minf(0.5, maxf(0.0, results.size() - 6) * 0.045))
	# Where he stood, the sand shows it.
	var shown := view.batter.shown()
	for f: Array in [[shown.foot_l, shown.toe_l], [shown.foot_r, shown.toe_r]]:
		view.life.step(view.batter.global_transform * (f[0] as Vector3), view.batter.global_basis * (f[1] as Vector3), 0.9)
	balls_ever += 1
	fit.add_ball(r.runs, r.out != BallRule.Out.NO)
	log_.append([_ball["kind"], _ball["length"], snappedf(_ball["line"], 0.01), r.touch.stroke, r.touch.angle, snappedf(r.t, 0.1), r.contact, r.runs, r.out, thumb.mode, roundi(_ball["flight"] * 1000.0)])
	if log_.size() > 60:
		log_.pop_front()
	hud.board(self)
	if finished() and not plan.is_empty() and not opening and total() >= int(plan.need) and _shot != null and not calm and not driver.is_valid() and r.contact <= BallRule.Contact.EDGE:
		_wants_replay = true
		_film_this = false
	elif _film_this:
		_wants_replay = true
	hud.offer_run(-1.0)
	_cut = 0.0
	_go(State.CUT)


var _wants_replay := false
var _outs_shown := 0
var _first_four := false
var _early_was := false
var _walk_from := Vector3()


func _after_cut() -> void:
	cut_at = Engine.get_process_frames()
	_lean = Vector2()
	var r := _result
	if _wants_replay:
		_wants_replay = false
		_replay = 0.0
		_cut = 0.0
		_run_from = null
		view.reset_stumps()
		view.set_hand(view.hand)
		view.batter.position.x = _move_to * STEP_ASIDE * view.hand
		view.batter.face(5)
		hud.quiet()
		hud.replay(_film_name(), _film_line())
		_first_four = false
		_heard.clear()
		_heard["bounce"] = true
		_heard["release"] = true
		Hours.film(true, 2.3)
		sounds.play("clap", -9.0)
		_film.begin(self, not _film_this)
		_film_this = false
		sounds.slow_air(true)
		_go(State.REPLAY)
		_film.step(0.0)
		return
	_close_ball()
	if state == State.WAIT and not paused:
		# The field is still visible. Put everyone at the crease before
		# the new camera draws, including after a sprint or a catch.
		view.batter.position = Vector3.ZERO
		_partner_waits()
		_idle_people(0.0)
		_bowler_waits()
		_batter_waits(0.0)
	_settle_camera()
	# A slow start: the eye comes the last metre closer while the bowler begins to run.
	_cam_pos += Vector3(0, 0.22, 0.95)
	_aim_camera()


func _film_name() -> String:
	if _result.contact == BallRule.Contact.LEFT and _result.out == BallRule.Out.NO:
		return Words.say("review_held")
	if _result.out != BallRule.Out.NO:
		return Words.say({BallRule.Out.BOWLED: "out_bowled", BallRule.Out.CAUGHT: "out_caught", BallRule.Out.CAUGHT_BEHIND: "out_caught", BallRule.Out.RUN_OUT: "out_run", BallRule.Out.OVER_ROOF: "out_roof", BallRule.Out.LEG: "out_leg"}.get(int(_result.out), "missed"))
	if _result.contact == BallRule.Contact.MISSED:
		return Words.say("missed")
	return Words.say("shot_" + _result.shot)


## What one can learn from it: the first four of all, why he was out, or the numbers of a good hit.
func _film_line() -> String:
	if _first_four:
		return Words.say("why_four")
	if _parry_time >= 0.0:
		return Words.say("why_dropped")
	var ms := roundi(float(_result.get("t", 0.0)))
	if _result.out != BallRule.Out.NO or _result.contact in [BallRule.Contact.MISSED, BallRule.Contact.LEFT]:
		if _result.get("back", false) and _ground.feet == "hold":
			return Words.say("why_back")
		if _result.contact == BallRule.Contact.LEFT:
			return Words.say("why_left")
		if _result.stroke > BallRule.Stroke.BLOCK and float(_result.get("suit", 1.0)) < BallRule.WRONG_BELOW:
			if _result.get("shot", "") == "scoop" and _result.contact == BallRule.Contact.MISSED:
				return Words.say("why_scoop")
			return Words.say("why_side")
		if ms == 0:
			return Words.say("ms_perfect")
		return Words.say("ms_early" if ms < 0 else "ms_late") % absi(ms)
	var n := _path.size()
	var far := Vector2(_path[n - 1].x, _path[n - 1].z).length() if n > 0 else 0.0
	return Words.say("film_numbers") % [Words.say("ms_perfect") if absi(ms) < 12 else Words.say("ms_early" if ms < 0 else "ms_late") % absi(ms), speed_kmh(), roundi(far)]


## How fast this ball is, in km/h, as it would be on a real pitch. Here it takes its time, so that a thumb can follow it.
func speed_kmh() -> int:
	return roundi(_kmh() * (1.40 if view.place == "street" else 1.58))


func _kmh() -> float:
	return (3.6 * (PITCH - 0.6) / maxf(0.3, float(_ball["bounce_at"]) / (-float(_ball["from"][2]) + float(_ball["bounce"][2])) * (PITCH - 0.6)))


func _close_ball() -> void:
	var r := _result
	sounds.slow_air(false)
	hud.replay("")
	if _replay >= 0.0 or _heard.has("his_moment"):
		Hours.film(false)
	_replay = -1.0
	if not _return_card.is_empty():
		# Returning to review must never award the over a second time.
		_load_clip(_clips.back())
		set_hand(_clips.back().hand)
		view.reset_stumps()
		view.draw_streak(PackedVector3Array(), Vector3(), 0, Color.WHITE)
		view.place_ball(Vector3.ZERO, false)
		view.squash = 0.0
		hud.summary(_return_card)
		hud.review.selected = _return_index
		_return_card = {}
		_go(State.DONE)
		return
	ball_done.emit(r)
	if finished():
		_run_from = null
		view.reset_stumps()
		view.set_hand(view.hand)
		_go(State.DONE)
		view.draw_streak(PackedVector3Array(), Vector3(), 0, Color.WHITE)
		view.ball.visible = false
		view.ball_shadow.visible = false
		sounds.play("cheer" if total() >= 8 or opening else "hey", -5.0)
		if total() >= 8 or opening:
			sounds.play("clap", -5.0)
	else:
		view.draw_streak(PackedVector3Array(), Vector3(), 0, Color.WHITE)
		next_ball()
		_owed = paused


## After a scene in the middle of the match.
func go_on() -> void:
	if _owed:
		_owed = false
		next_ball()


func total() -> int:
	var n := wides
	for r: Dictionary in results:
		n += r.runs
	return n


# ---------------------------------------------------------------- people

## Where he begins to run.
func his_mark() -> float:
	return BOWLER_Z - 2.55 - _run_in(0.56 - _run_up).x


func _bowler_waits() -> void:
	var r := view.bowler
	var mark_ := Vector3(0.52, 0, his_mark())
	var s := _since()
	# Whether he walks back is settled when the wait begins, so nobody turns round in one picture because a talk has ended.
	if _once("walks_back"):
		_walks_back = not _first_look and r.speech == null and _back < 0.0
	var talks: bool = r.speech != null
	if s < TURNS and _walks_back and not _ties:
		# He walks the last two steps to his mark and turns round.
		var k := s / TURNS
		r.position = mark_ + Vector3(0, 0, 1.0 * (1.0 - smoothstep(0.0, 0.75, k)))
		r.rotation.y = lerpf(PI * 0.98, -0.02, smoothstep(0.35, 0.98, k))
		var p := _runs(r, 1.5 * (1.0 - smoothstep(0.55, 0.85, k)) + 0.001, Clock.delta(get_process_delta_time()))
		var q := Pose.new()
		q.mix(p, _holds_ball(), smoothstep(0.60, 1.0, k))
		r.apply(q)
		_ball_in_hand()
		return
	r.position = mark_
	StreetView.turn_to(r, Vector3(-0.02, 0, 1))
	if _back >= 0.0:
		# The ball comes back from behind the sticks. He takes it with both hands.
		_back += Clock.delta(get_process_delta_time())
		var k := _back / 0.95
		var p := _holds_ball()
		if k < 1.0:
			p.hand_l = Vector3(0.09, 1.22, 0.36)
			p.hand_r = Vector3(-0.09, 1.22, 0.36)
		r.apply(p)
		if k < 1.0:
			var h := r.global_transform * ((r.holds(0) + r.holds(1)) * 0.5)
			var from := Vector3(0.7 * view.hand, 1.4, 6.2)
			view.place_ball(from.lerp(h, k) + Vector3(0, sin(k * PI) * 1.9, 0))
			view.show_mark(Vector3(), 0, 0)
			return
		if _once("back"):
			sounds.play_at("gloves", r.position + Vector3(0, 1.0, 0), -8.0)
		_back = -1.0
	if _ties and _intro < 0.0:
		if _shoe_start < 0.0:
			_shoe_start = s
		var u := s - _shoe_start
		if u < SHOE_WAIT:
			# Put the ball down, take both ends, pull, then pick it up again.
			var down := smoothstep(0.0, 0.40, u) * (1.0 - smoothstep(1.46, SHOE_WAIT, u))
			var pose := Pose.new()
			pose.mix(_holds_ball(), Moves.tie_shoe(u), down)
			r.apply(pose, false)
			r.cup_ball(1.0 - down)
			var grass := Vector3(-0.23, BallRule.BALL_R, 0.21)
			view.place_ball(r.global_transform * r.ball_socket().lerp(grass, smoothstep(0.68, 1.0, down)))
			view.show_mark(Vector3(), 0, 0)
			return
	r.apply(_holds_ball())
	_ball_in_hand()
	# Every third time he throws it up a little and catches it, without looking.
	if not opening and int(_ball["seed"]) % 3 == 0 and not talks:
		var u := fmod(s, 1.3) / 0.62
		if u > 0.0 and u < 1.0:
			view.place_ball(_hand_ball + Vector3(0, 4.0 * u * (1.0 - u) * 0.42, 0))


var _walks_back := true
const TURNS := 0.62
var _first_look := true


## He waits with the ball in his fingers.
func _holds_ball() -> Pose:
	var p := Moves.stand(sin(_breath))
	p.hand_r = Vector3(-0.14, 1.02 + 0.04 * sin(_breath * 2.0), 0.30)
	p.hand_l = Vector3(0.05, 0.98, 0.32)
	if opening:
		p.hand_l = Vector3(0.25, 1.02, 0.20)
		p.hand_r = Vector3(-0.16, 1.09 + 0.014 * sin(_breath * 2.0), 0.36)
		p.grip_r = Vector3.LEFT * 0.46
		p.point_r = Vector3(0.25, 0.12, 1.0).normalized()
	return p


## The run of the bowler, counted back from its end: how many metres are left, how many rounds of steps, and how fast he is.
## He begins slowly and is at full speed after two thirds of a second. `early` is negative, 0 is the last step before the jump.
func _run_in(early: float) -> Vector3:
	const N := 48
	var all := _run_up - 0.56
	if _run_table.size() != N + 1 or _run_for != _run_up:
		_run_for = _run_up
		_run_table.resize(N + 1)
		var v := Vector3(0, 0, Moves.RUN_IN)
		_run_table[0] = v
		for i in N:
			var left := all * (1.0 - (i + 0.5) / N)
			var fast := Moves.RUN_IN * smoothstep(0.0, minf(0.95, all * 0.7), left)
			var dt := all / N
			v += Vector3(fast * dt, fast * dt / Moves.stride(fast), 0)
			v.z = Moves.RUN_IN * smoothstep(0.0, minf(0.95, all * 0.7), all * (1.0 - (i + 1.0) / N))
			_run_table[i + 1] = v
	var k := clampf(-early / all, 0.0, 1.0) * N
	var i := mini(int(k), N - 1)
	return _run_table[i].lerp(_run_table[i + 1], k - i)


var _run_table: Array[Vector3] = []
var _run_for := -1.0


## A way from 0 to 1 in `time` seconds for a body that has a weight: it needs `up` seconds to get fast and `down` seconds to stop.
## x is the place, y the speed in ways a second.
static func _travel(u: float, time: float, up: float, down: float) -> Vector2:
	up = clampf(up, 0.001, time * 0.45)
	down = clampf(down, 0.001, time * 0.45)
	var v := 1.0 / (time - up * 0.5 - down * 0.5)
	if u <= 0.0:
		return Vector2()
	if u < up:
		return Vector2(v * u * u / (2.0 * up), v * u / up)
	if u < time - down:
		return Vector2(v * (u - up * 0.5), v)
	var left := maxf(0.0, time - u)
	return Vector2(1.0 - v * left * left / (2.0 * down), v * left / down)


## One more moment of running for this person at the speed he really has.
func _runs(r: Rig, speed: float, dt: float, lean := 0.0) -> Pose:
	_phase[r] = float(_phase.get(r, r.get_index() * 0.23)) + speed * dt / Moves.stride(speed)
	return Moves.run(_phase[r], speed, lean)


var _phase := {}


func _show_bowler(t: float) -> void:
	var r := view.bowler
	if t < -0.56:
		var early := t + 0.56
		var run := _run_in(early)
		r.position = Vector3(0.52, 0, BOWLER_Z - 2.55 - run.x)
		StreetView.turn_to(r, Vector3(0, 0, 1))
		var phase := 0.12 - run.y
		# From the ball before his chest into the run: the hand goes round his side, not through it.
		var into := smoothstep(0.05, 2.4, run.z)
		var p0 := Moves.run(phase, run.z)
		if into < 1.0:
			var q0 := Pose.new()
			q0.mix(_holds_ball(), p0, into)
			q0.hand_r += Vector3(-0.15, -0.03, 0.05) * sin(into * PI)
			p0 = q0
		r.apply(p0)
		var step := int(floorf(phase * 2.0))
		if _once("s%d" % step):
			sounds.play_at("step", r.position, -11.0, 1.0 + 0.1 * (step % 2))
		return
	if _once("to_line"):
		r.node_moved(Vector3(0, 0, BOWLER_Z - r.position.z))
	if t < 0.95:
		r.position = Vector3(0.52, 0, BOWLER_Z)
		StreetView.turn_to(r, Vector3(0, 0, 1))
		# It begins with the running step he is in, so nothing has to be softened, and the arm stays as straight as it is meant.
		var p := _bowl.at(t)
		# This vector leads the thumb. With an upright arm the palm
		# must face the batter as the wrist comes over the top.
		p = p.copy()
		p.grip_r = Vector3.RIGHT * 0.46 * smoothstep(-0.22, -0.10, t) * (1.0 - smoothstep(0.06, 0.16, t))
		r.hold(p)
		p = p.copy()
		r.plant(p)
		r.apply_now(p)
		if t > 0.0 and t < 0.06:
			r.cup_ball(1.0 - smoothstep(0.0, 0.06, t))
		return
	if state == State.AFTER and _result.get("gather_at", -1.0) >= 0.0 and _who(_result.fielder) == r:
		return                                            # he runs after the ball himself
	if _once("after_ball"):
		r.node_moved(Vector3(0, 0, Bowling.AFTER))
	r.position = Vector3(lerpf(0.52, -0.10, smoothstep(0.95, 1.7, t)), 0, BOWLER_Z + Bowling.AFTER)
	if state == State.AFTER and _decided and not _result.get("legs", []).is_empty() and not _said:
		# They run: he goes back behind the sticks and holds his hands out for the throw.
		var from := _contact + float(_result.legs[0]) + 0.15
		var goal := Vector3(0.30, 0, -PITCH - 0.55)
		var u := clampf((t - maxf(from, 1.0)) / 0.95, 0.0, 1.0)
		if u > 0.0:
			var here := r.position
			_heard["at_sticks"] = true
			var e := u * u * (3.0 - 2.0 * u)
			r.position = here.lerp(goal, e)
			_stayed = r.position
			var pace := here.distance_to(goal) * 6.0 * u * (1.0 - u) / 0.95
			if pace > 0.7:
				StreetView.turn_to(r, goal - here)
				r.apply(_runs(r, pace, Clock.delta(get_process_delta_time())))
			else:
				StreetView.turn_to(r, (view.ball.position - r.position) * Vector3(1, 0, 1))
				var wants := Moves.stand(sin(_breath))
				wants.hand_l = Vector3(0.16, 1.18, 0.40)
				wants.hand_r = Vector3(-0.16, 1.18, 0.40)
				wants.look = r.to_local(view.ball.position)
				r.apply(wants)
			return
	if state == State.AFTER and _heard.has("at_sticks"):
		r.position = _stayed                      # where he has run to, there he stays
	if state == State.AFTER and _said and _result.out != BallRule.Out.NO:
		r.apply(r.easy(Moves.cheer(fmod(t * 1.1, 1.0))))
	elif state == State.AFTER and (_result.four or _result.six) and t > _contact + 0.8:
		StreetView.turn_to(r, view.ball.position - r.position)
		r.apply(r.easy(_dismay(0)))
	else:
		if state == State.AFTER and t > _contact + 0.2:
			StreetView.turn_to(r, (view.ball.position - r.position) * Vector3(1, 0, 1))
		# He comes up out of his crouch in his own time.
		var up := Pose.new()
		up.mix(Moves.ready_to_field(sin(_breath)), Moves.stand(sin(_breath)), smoothstep(1.0, 1.7, t))
		r.apply(up)


## The bat rests next to the back foot. He taps it twice while the bowler walks in, and lifts it when the bowler jumps.
var _duck := 0.0


func _batter_waits(dt: float, show := true) -> void:
	var low_: bool = _ball.get("bouncer", false) and state in [State.FLIGHT, State.AFTER] and not (_swing and not (_decided and _result.contact == BallRule.Contact.LEFT)) and _t(_seen_ms) > float(_ball["flight"]) - 0.20 and _t(_seen_ms) < float(_ball["flight"]) + 0.55
	_duck = move_toward(_duck, 1.0 if low_ else 0.0, dt / (0.16 if low_ else 0.45))
	var t := _t(_seen_ms) if state == State.RUN_UP else -9.0
	var up := thumb.down or (state == State.RUN_UP and t > -0.52) or state == State.FLIGHT or state == State.AFTER
	_lift = move_toward(_lift, 1.0 if up else 0.0, dt / 0.34)
	var k := _lift * _lift * (3.0 - 2.0 * _lift)
	var tap := 0.0
	var p_tap := Vector3(-0.16, 0.0, -0.30)
	if state in [State.WAIT, State.RUN_UP]:
		_tap_t += dt
		for at: float in [0.42, 0.78]:
			var u := (_tap_t - at) / 0.26
			if u > 0.0 and u < 1.0:
				tap = sin(u * PI)
			if u >= 1.0 and _lift <= 0.0 and _once("tap%.2f" % at):
				sounds.play("bat_block", -21.0, 1.25)
				view.puff(view.batter.global_transform * (p_tap + Vector3(0, 0.02, 0)), 0.22)
	else:
		tap = maxf(0.0, sin(_breath * 1.1) - 0.6) * 2.0
	var p := Pose.new()
	p.mix(Moves.stance(sin(_breath), tap), Moves.ready(sin(_breath)), k)
	# The bat goes up in a bow behind the back foot, not straight through the leg.
	var bow := sin(k * PI)
	p.bat_down += Vector3(-0.55, 0.0, 0.10) * bow
	p.bat_at += Vector3(-0.03, 0.0, 0.03) * bow
	if state in [State.WAIT, State.RUN_UP] and k < 1.0:
		# Everybody has small habits before a ball, and not the same one each time.
		var h := sin(PI * clampf((_tap_t - 0.35) / 1.25, 0.0, 1.0)) * (1.0 - k)
		match int(_ball["seed"]) % 4:
			1:                                             # he looks where the fielders stand
				p.look = p.look.rotated(Vector3.UP, 0.62 * sin((_tap_t - 0.35) * 4.4) * h)
			2:                                             # he rolls his shoulders
				p.chest_turn += Vector3(-0.07 * absf(sin(_tap_t * 6.0)), 0.05 * sin(_tap_t * 6.0), 0.05 * cos(_tap_t * 6.0)) * h
			3:                                             # he draws a line in the sand
				# Trace the mark outside the shoe. The inward half of the
				# old arc took the blade into the shin on seeds 43 and 47.
				var across := 0.5 + 0.5 * sin(_tap_t * 6.5)
				p.bat_at += Vector3(0.0, 0.004, 0.075 * across) * h
				p.bat_down += Vector3(0.0, 0.0, 0.05 * across) * h
	if state in [State.RUN_UP, State.FLIGHT, State.AFTER]:
		# The small step when the ball leaves the hand: forward and across, then he stands still.
		var s := _t(_seen_ms)
		var step := smoothstep(-0.42, -0.14, s)
		p.foot_l += Vector3(0.060 * step, 0.030 * sin(PI * step), 0.020 * step)
		p.hips += Vector3(0.020 * step, -0.012 * step, 0.0)
	if _duck > 0.0:
		# At his head: he goes down under it, the eyes on the ground, the bat out of the way.
		var d := _duck * _duck * (3.0 - 2.0 * _duck)
		p.hips += Vector3(-0.10, -0.34, 0.02) * d
		p.chest_turn += Vector3(0.62, 0.10, 0.0) * d
		p.look = p.look.lerp(Vector3(1.0, -0.9, -0.2), d)
		p.bat_at += Vector3(-0.10, -0.36, -0.06) * d
	_bat_pose = p
	if show:
		view.pose_batter(p)


var _tap_t := 0.0
var _waited_for := 0.0
var _step: Swing                         # how he goes to meet a full ball

## What this ball asks for. He goes to meet it for that shot before the thumb has decided, so in most cases his body is already there.
func _asks_for() -> String:
	var sides := BallRule.natural_sides(_ball, _move_to)
	var side: float = sides[1] if sides.size() > 1 and float(_ball["line"]) - BallRule.MOVE_LINE * _move_to < 0.12 else sides[0]
	return Shots.name_of(_ball, BallRule.Stroke.NORMAL, side)


const STEP_FROM := -0.47
const STEP_TO := -0.205




func _show_batter(t: float) -> void:
	if _shot != null:
		var s := t - _contact
		var p := _shot.at(s, view.batter)
		_bat_pose = p
		if _his_moment(t):
			return
		var calm_shot: bool = _result.get("contact", 0) == BallRule.Contact.BLOCKED or int(_result.get("touch", {}).get("stroke", 0)) in [BallRule.Stroke.PUSH, BallRule.Stroke.BLOCK]
		if _result.get("out", 0) == BallRule.Out.BOWLED:
			calm_shot = true
		if s > (0.62 if calm_shot else 0.80):
			_lets_go(s)
		else:
			var contact: bool = _decided and _result.contact != BallRule.Contact.MISSED
			view.pose_solved(p, smoothstep(0.0, 0.060, absf(s)) if contact else 1.0, _shot_args[0])
		return
	# He let it go, or it went past him: he looks round and stands up. When it hits the sticks, he knows it at once.
	var left_it: bool = _decided and _result.contact == BallRule.Contact.LEFT and _result.out == BallRule.Out.NO
	if state == State.AFTER and _decided and not left_it and t > _at_stumps() + (0.10 if _result.out == BallRule.Out.BOWLED else 0.30):
		_lets_go(t - _contact)
		return
	# He is posed once in a picture, never twice: two wishes at the same time would pull his feet through the ground.
	_batter_waits(Clock.delta(get_process_delta_time()), _feet <= 0.0)
	if _feet > 0.0:
		var q := Pose.new()
		var ball_z: float = _ball["to"][0] - _move_to * STEP_ASIDE
		# The step is the one of the real shot. So whatever he plays, he is already on his way.
		if _step == null:
			_step = Swing.new()
			var ask := _asks_for()
			_step.aim(ask, Vector3(Swing.meets(ask, Vector3(0, _ball["to"][1], ball_z)), _ball["to"][1], ball_z), false, true)
			if view.batter_solved != null:
				_step.come_from(Clip.row(view.batter_solved), STEP_FROM, 0.20)
		q = _step.at(lerpf(STEP_FROM, STEP_TO, _feet))
		if _feet >= 1.0:
			# He waits for the ball like a cat, not like a statue: he sinks a little and the bat breathes.
			_waited_for += Clock.delta(get_process_delta_time())
			var low := 1.0 - exp(-_waited_for * 3.0)
			q.hips += Vector3(0.012 * low, -0.016 * low, 0.004 * sin(_waited_for * 7.0))
			var up := Vector3(-0.010, 0.018, 0.0) * low + Vector3(0.0, 0.006, 0.003) * sin(_waited_for * 9.0) * low
			q.bat_at += up
			q.hand_l += up
			q.hand_r += up
		else:
			_waited_for = 0.0
		_bat_pose = q
		view.pose_solved(q)


## The shot is over: one hand lets go, he stands up and looks after the ball. For a four or six the bat goes up.
func _lets_go(s: float, joy := true) -> void:
	var r := view.batter
	if _once("lets_go"):
		r.hold(view.batter_shown)
		r.soft = 0.46 / maxf(r.pace, 0.2)
		_ease_at = s
		_joy_at = -1.0
		_let_from = view.batter_shown.hips
	var u := s - _ease_at
	var beaten: bool = joy and (_result.out != BallRule.Out.NO or _result.contact == BallRule.Contact.MISSED)
	var p := Moves.let_down(u, 0 if _result.out in [BallRule.Out.BOWLED, BallRule.Out.OVER_ROOF] or _ball["seed"] % 2 == 0 else 1, sin(_breath)) if beaten else Moves.at_ease(u, sin(_breath))
	if joy and _said and (_result.four or _result.six):
		if _joy_at < 0.0:
			_joy_at = s
		var q := Pose.new()
		# The bigger the hit, the bigger the joy: a nod, a fist, the bat in the air.
		var joy_ := 0 if _result.six or finished() else 1
		if _result.six or _last_perfect or finished():
			q.mix(p, Moves.salute(joy_, s - _joy_at), smoothstep(0.0, 0.30, s - _joy_at))
		else:
			q.mix(p, p, 0.0)
			q.look.y -= 0.16 * q.look.length() * sin(PI * clampf((s - _joy_at - 0.15) / 0.5, 0.0, 1.0))
		p = q
	var a := (1.15 if view.hand > 0.0 else -1.15)
	p = p.turned(a)
	# He stays where his front foot is, not where the stance was.
	var by := Vector3(clampf(_let_from.x, -0.45, 0.45), 0, clampf(_let_from.z, -0.9, -0.2))
	p = p.shifted(-by)
	var ball := r.to_local(view.ball.position)
	p.look = ball if view.ball.visible else p.look
	if beaten and _result.contact in [BallRule.Contact.MISSED, BallRule.Contact.LEFT] or _result.out == BallRule.Out.CAUGHT_BEHIND:
		# First he looks round at what is behind him, then at the ground.
		var back := r.to_local(Vector3(0.1, 0.35, BallRule.STUMPS_Z))
		var down := Vector3(0, -0.4, 2.0).rotated(Vector3.UP, a)
		p.look = back.lerp(down, smoothstep(0.75, 1.25, u))
	bow(p, a, u, _result.get("shot", ""), view.hand)
	view.pose_runner(r, view.bat, p)


const EASE_BOW := 0.62
## Which way the bat takes down from the end of a shot, so that it doesn't go through him: [right, up, ahead] for a right-hander and for a
## left-hander. Tried out for every shot with look/make/bow.gd.
## The glance uses the forward arc on both sides to clear the supporting knee during replay.
const BOWS := {
	"straight_drive": [Vector3(0.7, 0, 0.7), Vector3(0.7, 0, 0.7)],
	"cover_drive": [Vector3(0.7, 0, 0.7), Vector3(1, 0, 0)],
	"square_drive": [Vector3(0.7, 0, 0.7), Vector3(0.7, 0, 0.7)],
	"pull": [Vector3(0, 1, 0), Vector3(1, 0, 0)],
	"lofted_straight": [Vector3(0, 0, 1), Vector3(0.7, 0, 0.7)],
	"lofted_on": [Vector3(0.7, 0, 0.7), Vector3(0, 0, 1)],
	"inside_out": [Vector3(0.7, 0, 0.7), Vector3(1, 0, 0)],
	"hook": [Vector3(0.7, 0, 0.7), Vector3(2, 0, 0)],
}


## The bat comes down round him, in a bow. `a` is where he turns to, `u` the time since the shot was over.
static func bow(p: Pose, a: float, u: float, shot: String, hand: float, way := Vector3()) -> void:
	var k := pow(sin(PI * clampf(u / EASE_BOW, 0.0, 1.0)), 2.0)
	if k <= 0.001:
		return
	var w: Vector3 = way if way != Vector3() else BOWS.get(shot, [Vector3(0, 0, 1), Vector3(0, 0, 1)])[0 if hand > 0.0 else 1]
	w = Basis(Vector3.UP, a) * Vector3(-w.x, w.y, w.z)
	var by := (w * 0.20 + Vector3(0, 0.04, 0)) * k
	p.bat_at += by
	p.hand_r += by
	p.bat_down = (p.bat_down.normalized() + w * 1.5 * k).normalized()


var _ease_at := 0.0
var _joy_at := -1.0
var _let_from := Vector3()


## After a six, or a four that was hit perfectly, one looks at him and no longer at the ball. For a second it is about the boy.
func _his_moment(t: float) -> bool:
	return state == State.AFTER and _said and not calm and not _early_tap and not _film_this and (_result.six or (_result.four and _last_perfect) or _result.out in [BallRule.Out.CAUGHT, BallRule.Out.BOWLED, BallRule.Out.LEG, BallRule.Out.RUN_OUT, BallRule.Out.OVER_ROOF]) and not opening and t - _said_at > 0.62


func _show_him(u: float, dt: float) -> void:
	var r := view.batter
	if _once("his_moment"):
		cut_at = Engine.get_process_frames()
		on_him = true
		Rig.cut()
		Hours.film(true)
		r.position = Vector3(0.0, 0, -0.4)
		r.rotation.y = atan2(2.45, -2.35) + 0.10
		r.face(2 if _result.out != BallRule.Out.NO else 1 if _ball["seed"] % 3 == 2 else 4)
		view.draw_streak(PackedVector3Array(), Vector3(), 0, Color.WHITE)
		if _result.out == BallRule.Out.NO:
			sounds.play("clap", -7.0)
	view.pose_runner(r, view.bat, Moves.salute(0 if _result.six else 1 if heat < 1.0 else 2, u) if _result.out == BallRule.Out.NO else Moves.let_down(u + 0.5, int(_ball["seed"]) % 2, sin(_breath)))
	# From below, slowly nearer: he looks tall.
	var k := smoothstep(0.0, 1.5, u)
	# The sun stands on his side, so his face has a light and a dark half.
	_cam_pos = Vector3(2.45, 1.12 + 0.06 * k, -2.75) * Vector3(1.0 - 0.10 * k, 1, 1.0 - 0.10 * k)
	_cam_look = Vector3(0.0, 1.58, -0.4)
	_cam_fov = 37.0
	_lean = Vector2()
	_cam_v = Vector3()
	_look_v = Vector3()
	_fov_v = 0.0
	_aim_camera()


var on_him := false
var cut_at := -1                          # the picture in which the eye went somewhere else on purpose


func _idle_people(_dt: float) -> void:
	for i in view.fielders.size():
		var r := view.fielders[i]
		if i == _walks:
			# The captain has sent him somewhere else: he jogs there.
			_walk_from = _walk_from.move_toward(_fielder_at[i], 4.4 * _dt)
			var left := _walk_from.distance_to(_fielder_at[i])
			r.position = _walk_from
			if left < 0.05:
				_walks = -1
			else:
				StreetView.turn_to(r, _fielder_at[i] - _walk_from)
				r.apply(_runs(r, minf(4.4, 1.2 + left * 2.0), _dt))
				continue
		r.position = _fielder_at[i]
		# While the bowler runs he walks in, two steps. When the ball leaves the hand he is light on his feet.
		if not opening and state in [State.WAIT, State.RUN_UP]:
			var tt := _t(_seen_ms) if state == State.RUN_UP else -9.0
			var comes := smoothstep(-1.25, -0.25, tt)
			var in_ := -_fielder_at[i].normalized()
			r.position -= in_ * 0.85 * (1.0 - comes)
			if comes > 0.0 and comes < 1.0:
				StreetView.turn_to(r, in_)
				var q := _runs(r, 1.3, _dt)
				var low := Moves.ready_to_field(0.0)
				q.chest_turn.x += 0.14
				q.hand_l = q.hand_l.lerp(low.hand_l + Vector3(0, 0.25, 0), 0.6)
				q.hand_r = q.hand_r.lerp(low.hand_r + Vector3(0, 0.25, 0), 0.6)
				r.apply(r.fit(q))
				continue
		# Two of them move in each frame. That is enough for people who only breathe.
		if (Engine.get_process_frames() + i) % 2 == 0 or Engine.get_process_frames() <= Rig.hard_until:
			StreetView.turn_to(r, -_fielder_at[i])
			var w := sin(_breath * 0.9 + i * 1.7)
			var goal := Moves.ready_to_field(w)
			if state == State.WAIT or state == State.DONE:
				# Between two balls nobody is on guard: hands on the hips, arms crossed, the weight on one leg.
				match (i * 2 + balls_ever / 2) % 5:
					0: goal = Moves.on_hips(w)
					1: goal = Moves.crossed(w)
					2: goal = Moves.stand(w, 2)
					3: goal = Moves.stand(w, 1)
					_: goal = Moves.stand(w)
			elif state == State.FLIGHT or state == State.RUN_UP:
				var hop := _t(_seen_ms)
				var down := smoothstep(-0.16, 0.0, hop) * (1.0 - smoothstep(0.02, 0.20, hop))
				var up := smoothstep(0.02, 0.14, hop) * (1.0 - smoothstep(0.16, 0.34, hop))
				goal.hips.y += 0.06 * up - 0.05 * down
				goal.hips.x += 0.03 * sin(_breath * 2.6 + i)
			r.apply(r.fit(goal) if state == State.WAIT or state == State.DONE else goal)
			r.face(0)
	_idle_watchers()


## A four or a six against them. Not everybody puts his hands on his head: one looks at the ground, one claps for the shot.
func _dismay(i: int) -> Pose:
	var w := sin(_breath + i)
	match (int(_ball["seed"]) + i * 3) % 4:
		0:
			return Moves.oh_no(w)
		1:
			var p := Moves.on_hips(w)
			p.look = Vector3(0.4, 0.2, 2.2)
			return p
		2:
			return Moves.clap(_breath * 0.7)
	return Moves.on_hips(w)


var _sign := 0
var _sign_at := -9999.0


func _umpire_shows() -> void:
	var r := view.umpire
	if r == null or not r.visible:
		return
	var u := (_seen_ms - _sign_at) / 1000.0
	StreetView.turn_to(r, Vector3(0, 0, 1) - r.position)
	var p := Moves.umpire(_sign if u < 1.9 else 0, u, sin(_breath * 0.7))
	if u > 2.0 or _sign == 0:
		var t := _t(_seen_ms) if state in [State.RUN_UP, State.FLIGHT] else -9.0
		var bent := smoothstep(-1.3, -0.6, t)
		if bent > 0.0:
			# For the ball he bends down and looks along the sticks, hands on his knees.
			var q := p.copy()
			q.hips += Vector3(0, -0.07, -0.10) * bent
			q.hips_turn.x += 0.22 * bent
			q.chest_turn.x += 0.50 * bent
			q.hand_l = q.hand_l.lerp(Vector3(0.17, 0.60, 0.20), bent)
			q.hand_r = q.hand_r.lerp(Vector3(-0.17, 0.60, 0.20), bent)
			q.look = Vector3(0, 0.8, 14)
			p = q
		elif state == State.WAIT and _since() < 1.3:
			# Between two balls a small stone goes from one hand into the other: so he counts.
			var k := smoothstep(0.1, 0.5, _since()) * (1.0 - smoothstep(0.95, 1.3, _since()))
			var q := p.copy()
			q.hand_l = q.hand_l.lerp(Vector3(0.045, 1.02, 0.24), k)
			q.hand_r = q.hand_r.lerp(Vector3(-0.035, 1.06, 0.25), k)
			q.elbow_l = q.elbow_l.lerp(Vector3(0.7, -0.6, -0.2), k)
			q.elbow_r = q.elbow_r.lerp(Vector3(-0.7, -0.6, -0.2), k)
			q.look = q.look.lerp(Vector3(0, 0.6, 1.2), k)
			p = q
	r.apply(r.easy(r.fit(p), 4.0))              # first his size, then the ease, or the arms of a tall man grow


## What the arm of the umpire says about this ball.
func _umpire_decides() -> void:
	_sign_at = _seen_ms + 350.0
	_sign = 0
	if _result.out in [BallRule.Out.BOWLED, BallRule.Out.CAUGHT, BallRule.Out.CAUGHT_BEHIND, BallRule.Out.RUN_OUT, BallRule.Out.LEG, BallRule.Out.OVER_ROOF]:
		_sign = 3
	elif _result.six:
		_sign = 2
	elif _result.four:
		_sign = 1
	elif _result.get("wide", false):
		_sign = 4
	elif _result.get("leg", false):
		_sign = 5
	elif _called:
		_sign = 6


var _roofs_until := 0.0


func _idle_watchers() -> void:
	if view._roofs_full:
		var on := _seen_ms < _roofs_until
		view.roofs_cheer(on and fmod(_seen_ms, 520.0) < 260.0)
		if not on:
			_roofs_until = 0.0
	if view.green != null:
		# Those behind the rope: they jump for a four and a six, and clap along when it goes well.
		var up := _seen_ms < _roofs_until
		var beat := fmod(_seen_ms, 560.0) < 280.0
		view.green.feel((2 if beat else 1) if up else (1 if beat else 0) if heat >= 0.66 and state == State.RUN_UP else 0)
	_umpire_shows()
	var here: Array = view.watchers + view.guests if view.place == "street" else view.guests
	for i in here.size():
		if (Engine.get_process_frames() + i) % 2 == 0 or Engine.get_process_frames() <= Rig.hard_until:
			var r: Rig = here[i]
			var guest := view.guests.has(r)
			var joy: bool = state == State.AFTER and _decided and (_result.get("four", false) or _result.get("six", false))
			# One sees it first, the others follow.
			joy = joy and _t(_seen_ms) - _contact > 0.55 + 0.6 * fmod(i * 0.618, 1.0)
			StreetView.turn_to(r, Vector3(0, 0, -6) - r.position)
			if guest:
				# Who came because of you has his own way to watch.
				_guest(r, joy)
			elif joy:
				r.apply(r.easy(Moves.clap(_breath * 0.8 + i * 0.3) if i % 3 == 2 and not _result.six else Moves.cheer(fmod(_breath * (0.80 + 0.05 * (i % 4)) + i * 0.37, 1.0))))
				r.face(4 if i % 3 != 2 else 1)
			else:
				r.apply(r.fit(Moves.clap(_breath * 0.5 + i * 0.3) if i == 1 else Moves.stand(sin(_breath + i), (i * 3 + 2) % 4)))
				r.face(0)


func _guest(r: Rig, joy: bool) -> void:
	var w := sin(_breath * 0.8 + r.who.length())
	if r.who in ["coach", "sister"]:
		var m: MeshInstance3D = r.get_node_or_null("book")
		if m == null:
			m = MeshInstance3D.new()
			m.name = "book"
			m.mesh = Things.book()
			m.material_override = Props.material("book")
			r.add_child(m)
		m.transform = Transform3D(Basis(Vector3.RIGHT, -0.42), r.holds(0) + Vector3(-0.02, 0.040, 0.02))
	match r.who:
		"coach":
			# He writes. Whatever happens, he writes.
			var p := Moves.book(w)
			if fmod(_breath, 9.0) > 6.0 and not joy:
				p.look = r.to_local(Vector3(0, 1.0, 0))                    # he looks up from it, at you
			r.apply(r.fit(p))
			r.face(3 if joy else 0)
		"sister":
			r.apply(r.fit(Moves.cheer(fmod(_breath * 0.85, 1.0)) if joy and _result.six else Moves.book(w)))
			r.face(4 if joy else 0)
		"father":
			r.apply(r.fit(Moves.clap(_breath * 0.75) if joy else Moves.crossed(w) if fmod(_breath, 14.0) < 8.0 else Moves.stand(w, 2)))
			r.face(1 if joy else 0)
		"mother":
			r.apply(r.fit(Moves.clap(_breath * 0.85) if joy else Moves.stand(w, 1)))
			r.face(4 if joy else 0)
		_:
			r.apply(r.fit(Moves.crossed(w) if joy else Moves.on_hips(w)))
			r.face(1 if joy else 0)


## Play the approach to each contact, including the failed catch. Resolve
## the pickup from where the fielder landed, never from his original mark.
func _chase(s: float, ball: Vector3, dt: float, replay := false) -> void:
	_receive(s, ball, dt, replay)
	if replay:
		return
	var who: int = _result.fielder
	_support_field(s, ball, dt, who)


func _receive(s: float, ball: Vector3, dt: float, replay: bool) -> void:
	var who: int = _result.fielder
	var catching: bool = _result.out == BallRule.Out.CAUGHT
	var parry: bool = _parry_time >= 0.0 and s <= _parry_time + 0.18
	if parry:
		_approach(_parry_who, _parry_time, true, true, s, ball, dt, replay)
		if who == _parry_who:
			return
	_approach(who, _result.gather_at, catching, false, s, ball, dt, replay)


func _approach(who: int, when: float, catching: bool, parry: bool, s: float, ball: Vector3, dt: float, replay: bool) -> void:
	var r := _who(who)
	if r == null or when < 0.0 or _path.is_empty():
		return
	if r.speech != null and not replay:
		r.hushes()
	var home: Vector3
	if r == view.bowler:
		if not replay:
			if _once("after_ball"):
				r.node_moved(Vector3(0, 0, BOWLER_Z + Bowling.AFTER - r.position.z))
				r.position.z = BOWLER_Z + Bowling.AFTER
			if _once("bowler_goes"):
				_bowler_home = r.position
		home = _bowler_home
	elif r == view.keeper:
		home = StreetView.KEEPER_AT
	else:
		home = _fielder_at[who]
	var start := BallRule.FIELDER_WAIT * 0.7
	if not parry and _parry_time >= 0.0 and who == _parry_who:
		home = _station(_parry_point, r.scale.y, true)
		start = _parry_time + 0.18
	var meet := _parry_point if parry else _path[-1]
	var high := meet.y / r.scale.y
	var stop := _station(meet, r.scale.y, catching)
	var way := stop - home
	var go := maxf(when - start, 0.05)
	var flies: bool = catching and not parry and way.length() / go > 3.6 and way.length() > 2.6 and high < 1.45
	if flies:
		stop = meet * Vector3(1, 0, 1) - way.normalized() * Moves.REACH * r.scale.x
		way = stop - home
	var travel := _travel(s - start, go, 0.42, 0.0 if flies else 0.34)
	var speed := travel.y * way.length()
	r.position = home + way * travel.x
	if r == view.bowler and not replay:
		_keep_clear(r, dt)
	var age := s - when
	var face := (ball - r.position) * Vector3(1, 0, 1)
	if flies and age >= -0.38:
		StreetView.turn_to(r, way)
		r.slides = age > -0.2
		if age > 0.2 and not replay and _once("dusty"):
			r.dirty(0.7, 0.35, 0.0)
		_receive_pose(r, _dive_strip(high).at(age), meet, age)
		r.face(4 if age > 0.3 else 3)
	elif age >= (-0.42 if catching else -0.29):
		StreetView.turn_to(r, -stop)
		if catching:
			var p := _catch_strip(high).at(age) if age < 0.55 else Moves.cheer(fmod(age * 1.3 + 0.035, 1.0))
			if parry:
				# Look after the spill, opening the empty hands as he lands.
				p = p.copy()
				var open := smoothstep(0.015, 0.18, age)
				p.hand_l.x += 0.21 * open
				p.hand_r.x -= 0.21 * open
				p.look = p.look.lerp(r.to_local(ball), open)
			_receive_pose(r, p, meet, age)
			r.face(2 if parry and age > 0.0 else 4 if age > 0.3 else 3)
		elif age < 0.02:
			var p := Pose.new()
			var pickup := Moves.barrier() if _slow_ball() else Moves.pick_up()
			if high > 0.18:
				pickup.mix(pickup.copy(), _catch_strip(maxf(0.55, high)).at(0.0), smoothstep(0.18, 0.55, high))
			p.mix(_runs(r, speed, dt), pickup, smoothstep(-0.29, -0.04, age))
			_receive_pose(r, p, meet, age)
		else:
			StreetView.turn_to(r, Vector3(0, 0, BallRule.STUMPS_Z) - r.position)
			_receive_pose(r, _throw.at(clampf(0.55 + s - _thrown, minf(age, 0.16), 3.0)), meet, age)
	elif way.length() > 0.6 and s > start:
		StreetView.turn_to(r, way if way.length() > 2.5 else face)
		r.apply(_runs(r, speed, dt))
		r.face(5)
	else:
		StreetView.turn_to(r, face)
		r.apply(Moves.ready_to_field(0))


static func _station(point: Vector3, height: float, catching: bool) -> Vector3:
	var ground := point * Vector3(1, 0, 1)
	var reach := lerpf(0.53, 0.39, smoothstep(0.10, 1.0, point.y / height))
	if catching:
		reach = lerpf(reach, 0.23, smoothstep(1.55, 2.20, point.y / height))
	return ground + ground.normalized() * reach * height


## Preserve the footwork of the catch clip. The last few inches of
## reach belong to this particular ball, including between library heights.
static func _receive_pose(r: Rig, pose: Pose, meet: Vector3, age: float) -> void:
	var fit := smoothstep(-0.22, -0.025, age) * (1.0 - smoothstep(0.0, 0.14, age))
	if fit <= 0.0:
		r.apply(pose)
		return
	var p := r.soften(pose).copy()
	if r.plants:
		r.plant(p)
	var target := r.to_local(meet)
	var wrists := target - Vector3(0, lerpf(-0.034, 0.03, smoothstep(0.05, 0.35, target.y)), 0.05)
	wrists.y = maxf(0.065, wrists.y)
	p.hand_l = p.hand_l.lerp(wrists + Vector3.RIGHT * 0.061, fit)
	p.hand_r = p.hand_r.lerp(wrists + Vector3.LEFT * 0.061, fit)
	p.look = p.look.lerp(target + Vector3.BACK * 0.16, fit)
	p.reach_l = lerpf(p.reach_l, 1.0, fit)
	p.reach_r = lerpf(p.reach_r, 1.0, fit)
	# Finite arms. Get under the ball by bending the knees or jumping,
	# including the shorter children and catches above the head.
	var reach := r.upper + r.fore - 0.008
	var adjust := Vector3.ZERO
	for side: float in [1.0, -1.0]:
		var shoulder := r.shoulder(p, side)
		var v := (p.hand_l if side > 0 else p.hand_r) - shoulder - adjust
		if v.length() > reach:
			adjust += v - v.limit_length(reach)
	adjust = adjust.limit_length(0.48) * fit
	p.hips += adjust
	if adjust.y > 0.0 and target.y > 1.8:
		p.foot_l.y += adjust.y
		p.foot_r.y += adjust.y
	r.apply_now(p)


func _support_field(s: float, ball: Vector3, dt: float, who: int) -> void:
	for i in view.fielders.size():
		if (i == who and _result.gather_at >= 0.0) or (i == _parry_who and s <= _parry_time + 0.18):
			continue
		var r := view.fielders[i]
		var to := (ball - r.position) * Vector3(1, 0, 1)
		var over_: bool = _said and _result.out != BallRule.Out.NO
		if over_:
			r.apply(r.easy(Moves.clap(s * 0.9 + i * 0.3) if i % 3 == 1 else Moves.cheer(fmod(s * (1.00 + 0.05 * i) + i * 0.27, 1.0))))
			r.face(1 if i % 3 == 1 else 4)
			continue
		var limit: float = 15.0 if (_result.four or _result.six) and i == _nearest() else 3.5
		var gone := (r.position - _fielder_at[i]).length()
		# He sets off and slows down like a body with a weight, and his feet turn with the way he really makes.
		var goes: bool = s > BallRule.FIELDER_WAIT + 0.07 * ((i * 3) % 5) and gone < limit and to.length() > 2.0 and not (_result.gather_at >= 0.0 and s > _result.gather_at)
		if _pace.size() != view.fielders.size():
			_pace.resize(view.fielders.size())
		_pace[i] = move_toward(_pace[i], (6.0 if limit > 10.0 else 3.2) if goes else 0.0, (9.0 if goes else 11.0) * dt)
		if goes or (_pace[i] < 0.4 and (Engine.get_process_frames() + i) % 2 == 0):
			StreetView.turn_to(r, to)
		if _pace[i] > 0.4:
			r.position += r.basis.z.normalized() * _pace[i] * dt
			r.apply(_runs(r, _pace[i], dt))
		elif (Engine.get_process_frames() + i) % 2 == 0:
			r.apply(r.easy(_dismay(i) if _said and (_result.four or _result.six) else Moves.stand(sin(_breath + i), (i * 3 + 2) % 4)))
	_idle_watchers()


## The bowler runs round the batters, not through them, and steps aside when one of them runs past him. He sees where they will meet,
## and goes to the side of it on which there is more room, never faster than a man can.
var _aside := Vector3()
var _gaps := {}

func _keep_clear(r: Rig, dt: float) -> void:
	if _once("aside"):
		_aside = Vector3()
		_gaps.clear()
	var near := false
	for b: Rig in [view.batter, view.partner]:
		var gap := (r.position + _aside - b.position) * Vector3(1, 0, 1)
		var pace := (gap - (_gaps.get(b, gap) as Vector3)) / maxf(dt, 0.004)
		var miss := gap
		if pace.length() > 0.5:
			var on := pace.normalized()
			if gap.dot(on) < 0.0:                                # they come nearer
				miss = gap - on * gap.dot(on)
				if miss.length() < 0.02:
					miss = Vector3(on.z, 0, -on.x) * 0.02
		if gap.length() < 2.2:
			near = true
			var need := 0.66 - miss.length()
			if need > 0.0:
				var step := miss.normalized() * minf(need, 5.0 * dt)
				_aside += step
				gap += step
		_gaps[b] = gap
	if not near:
		_aside = _aside.move_toward(Vector3(), 1.5 * dt)
	r.position += _aside


## It only rolls. There is time for a knee.
func _slow_ball() -> bool:
	var n := _path.size()
	return n > 6 and _path[n - 1].distance_to(_path[n - 6]) * 12.0 < 7.0


var _bowler_home := Vector3()
var _stayed := Vector3()
var _throw := Motion.of("throw")
var _catch: Motion
var _catch_high := -1.0
var _near_seed := -1
var _near := 0


func _catch_strip(high: float) -> Motion:
	if absf(high - _catch_high) > 0.001:
		_catch_high = high
		_catch = Motion.between("catch", MoveLibrary.CATCH, high)
	return _catch


var _dive: Motion
var _dive_high := -1.0

func _dive_strip(high: float) -> Motion:
	if absf(high - _dive_high) > 0.001:
		_dive_high = high
		_dive = Motion.between("dive", MoveLibrary.DIVE, high)
	return _dive


func _nearest() -> int:
	if _near_seed != _ball["seed"] and not _path.is_empty():
		_near_seed = _ball["seed"]
		var last := _path[_path.size() - 1]
		var best_d := 1.0e9
		for i in _fielder_at.size():
			var d := _fielder_at[i].distance_to(last)
			if d < best_d:
				best_d = d
				_near = i
	return _near


# ---------------------------------------------------------------- the eye

## Before the first ball of a match: the street, the one who bowls, and you. Three seconds, and a tap ends it.
var _intro := -1.0
const INTRO := [1.15, 2.25, 3.15]


func _introduce(dt: float) -> void:
	var was := _intro
	_intro += dt
	hud.count_in = 0
	var part := 0 if _intro < INTRO[0] else 1 if _intro < INTRO[1] else 2
	if was == 0.0 or (part > 0 and was < INTRO[part - 1]):
		cut_at = Engine.get_process_frames()
		Rig.cut()
	var h := view.hand
	match part:
		0:
			var k := _intro / INTRO[0]
			_cam_pos = Vector3(lerpf(5.6, 3.6, k) * h, lerpf(6.2, 4.6, k), lerpf(8.6, 7.4, k))
			_cam_look = Vector3(0, 1.0, -13.0)
			_cam_fov = 44.0
		1:
			var k := (_intro - INTRO[0]) / (INTRO[1] - INTRO[0])
			var b := view.bowler.position
			# From between him and the umpire, never through somebody's head.
			_cam_pos = b + Vector3(-0.50, 1.36, 1.50 - 0.14 * k)
			_cam_look = b + Vector3(0.0, 1.24, 0.0)
			_cam_fov = 50.0
		2:
			var k := (_intro - INTRO[1]) / (INTRO[2] - INTRO[1])
			_cam_pos = Vector3(1.10 * h, 0.95 + 0.10 * k, -2.75 + 0.25 * k)
			_cam_look = Vector3(-0.42 * h, 0.98, 0.0)
			_cam_fov = 36.0
	_aim_camera()
	if _intro >= INTRO[2] and _since() > _hears - 0.35:
		_end_intro()


func _end_intro() -> void:
	_intro = -1.0
	cut_at = Engine.get_process_frames()
	Rig.cut()
	hud.intro = ""
	_first_look = true
	_go(State.WAIT)
	_hears = 0.0
	_settle_camera()


## The last ball, and it can still be won.
func _last_ball() -> bool:
	return not plan.is_empty() and not opening and state in [State.WAIT, State.RUN_UP, State.FLIGHT] and results.size() == needed() - 1


func opening_insert() -> bool:
	return opening and not calm and (state == State.WAIT or (state == State.RUN_UP and _t(_seen_ms) + _run_up < 0.205))


func _home_eye() -> Array:
	if opening:
		# From the striker's shoulder to a steady view of the ball. The
		# move finishes before release and never uses the time of the flick.
		var track := 0.0
		if not calm:
			if state == State.WAIT:
				track = 1.0
			elif state == State.RUN_UP:
				track = smoothstep(0.38, maxf(0.8, _run_up), -_t(Clock.ms()))
		var eye := Vector3(0.26 * view.hand, 2.17, 7.20)
		var target := Vector3(-0.22 * view.hand, 0.36, -5.0)
		eye = eye.lerp(Vector3(-1.54 * view.hand, 1.14, 5.35), track)
		target = target.lerp(Vector3(-0.10 * view.hand, 0.72, -5.2), track)
		return [eye, target, lerpf(30.0, 37.5, track)]
	var near := 1.0 if not _last_ball() else 0.92          # the last ball: a little nearer
	return [Vector3(0.24 * view.hand, 2.02, 6.95), Vector3(-0.32 * view.hand, 0.52, -5.2), 30.4 * near]


## At once to the place behind the batter.
func _settle_camera(_k := 1.0) -> void:
	var h := _home_eye()
	_cam_pos = h[0]
	_cam_look = h[1]
	_cam_fov = h[2]
	_cam_v = Vector3()
	_look_v = Vector3()
	_fov_v = 0.0
	_lean = Vector2()
	_aim_camera()


func _go_home(dt: float, time := 0.34) -> void:
	# Cut in only while the hands are busy. Never fly the camera down the pitch.
	var u := _since() - _shoe_start
	var close := _ties and _shoe_start >= 0.0 and state == State.WAIT and u >= 0.40 and u < 1.47
	if close != shoe_close:
		shoe_close = close
		cut_at = Engine.get_process_frames()
		if not close:
			view.show_laces(false)
			_settle_camera()
	if shoe_close:
		var r := view.bowler
		_cam_pos = r.global_transform * Vector3(0.38, 0.86, 1.78)
		_cam_look = r.global_transform * Vector3(0.088, 0.30, 0.34)
		_cam_fov = 46.0
		view.show_laces(true)
		_lean = Vector2()
		_aim_camera()
		return
	if opening_insert():
		# Track the ball in his palm before cutting to the crease. The
		# insert takes place entirely inside the existing run-up.
		var step := _since() if state == State.WAIT else 0.30 + _t(_seen_ms) + _run_up
		_cam_look = _hand_ball + Vector3(0.0, 0.004, 0.0)
		_cam_pos = _cam_look + Vector3(0.45 - step * 0.14, 0.095, 0.68 + step * 0.05)
		_cam_fov = 36.0
		_aim_camera()
		return
	if opening and _cam_pos.z < -15.0:
		_settle_camera()
	var h := _home_eye()
	_keep_in(Vector3(), false, dt)
	if opening and state == State.RUN_UP:
		time = 0.13
	_glide(h[0], h[1], h[2], time, time, dt)


## The eye never jumps and never stops suddenly: it has a weight. `time` is about how long it takes to get there.
func _glide(at: Vector3, look: Vector3, fov: float, time: float, look_time: float, dt: float) -> void:
	if dt <= 0.0:
		return
	# Pulling back from a close catch can mean crossing the whole street.
	# Spread a long move over more time and cap the travelling speed.
	const DOLLY := 16.0
	var travel := maxf(time, _cam_pos.distance_to(at) / (DOLLY * 1.25))
	var o := 2.0 / maxf(travel, 0.02)
	var e := exp(-o * dt)
	var d := _cam_pos - at
	var c := (_cam_v + d * o) * dt
	_cam_v = ((_cam_v - c * o) * e).limit_length(DOLLY)
	_cam_pos = _cam_pos.move_toward(at + (d + c) * e, DOLLY * dt)
	o = 2.0 / maxf(time, 0.02)
	e = exp(-o * dt)
	var f := _cam_fov - fov
	var g := (_fov_v + f * o) * dt
	_fov_v = (_fov_v - g * o) * e
	_cam_fov = fov + (f + g) * e
	o = 2.0 / maxf(look_time, 0.02)
	e = exp(-o * dt)
	d = _cam_look - look
	c = (_look_v + d * o) * dt
	_look_v = (_look_v - c * o) * e
	_cam_look = look + (d + c) * e
	_aim_camera()


## Keep the follow-through in view before travelling into the field.
const HOLD_ON_HIM := 0.14


func _follow(ball: Vector3, s: float, dt: float) -> void:
	var previous := -cam.basis.z
	_track_play(ball, s, dt)
	if dt <= 0.0 or _result.gather_at < 0.0 or _path.is_empty():
		return
	var aim := _receiver_aim(ball, s)
	# The pan, lens correction and turn back to the pitch can all add
	# up. Limit the final angular motion, including the return throw.
	var angle := previous.angle_to(aim)
	var travel := deg_to_rad(180.0) * dt
	if angle > travel:
		aim = previous.slerp(aim, travel / angle)
	cam.look_at(cam.position + aim, Vector3.UP)


func _receiver_aim(ball: Vector3, s: float) -> Vector3:
	var front := -cam.basis.z
	var gather: float = _result.gather_at
	# The wide tracking pan predicts the flight from velocity. At a
	# catch that prediction points past the hands. Ease into a view of
	# the actual receiving point, then yield to the throw and runners.
	var touch := _parry_time if _parry_time >= 0.0 else gather
	# A hard square cut can reach a close fielder in under a second.
	# Start the pan during the follow-through for those fast crossings.
	var meet := _parry_point if _parry_time >= 0.0 else _path[-1]
	var across := smoothstep(9.0, 18.0, absf(meet.x) / maxf(touch, 0.1))
	var start := lerpf(HOLD_ON_HIM, 0.0, across)
	var weight := smoothstep(maxf(start, touch - 1.18), maxf(0.10, touch - 0.34 - across * 0.28), s)
	weight *= 1.0 - smoothstep(gather + 0.06, gather + 0.50, s)
	if weight <= 0.0:
		return front
	if _parry_time >= 0.0 and s > touch:
		meet = meet.lerp(_path[-1], smoothstep(touch, maxf(touch + 0.01, gather), s))
	var middle := Vector3(meet.x, clampf(meet.y * 0.55, 0.82, 1.36), meet.z)
	var focus := ball.lerp(middle, 0.55 * smoothstep(touch - 0.48, touch - 0.06, s))
	var aim := (focus - cam.position).normalized()
	if aim.is_zero_approx():
		return front
	return front.slerp(aim, weight * smoothstep(-0.6, 0.2, front.dot(aim)))


func _track_play(ball: Vector3, s: float, dt: float) -> void:
	var loose: bool = _result.gather_at < 0.0 or s < float(_result.gather_at) + 0.05
	_keep_in(ball, loose and s > (0.62 if s < 2.0 else 0.0) and not _heard.has("gone"), dt)
	var home := _home_eye()
	# First the man who hit it: one sees how his bat comes round. Then the eye goes after the ball.
	if s < HOLD_ON_HIM:
		_keep_him(1.0, dt)
		_glide(home[0] + Vector3(0, 0.25, 0.35) * smoothstep(0.0, HOLD_ON_HIM, s), home[1].lerp(ball, 0.04), home[2] + 2.0 * smoothstep(0.0, HOLD_ON_HIM, s), 0.5, 0.5, dt)
		return
	var a := deg_to_rad(_result.angle * view.hand)
	# A deflection is still a live ball. Show the pickup even when
	# somebody calls for another run before the fielder recovers.
	var chance := _parry_time >= 0.0 and s < float(_result.gather_at) + 0.10
	var in_field: bool = not chance and _result.gather_at >= 0.0 and _result.out in [BallRule.Out.NO, BallRule.Out.RUN_OUT]
	var soft := lerpf(0.75, 0.34, smoothstep(0.0, 0.7, s))
	# Wide of the pitch the picture is too narrow for both: the ball and the man who gets it. When a run is called, the two who run.
	# Until somebody holds the ball one wants to see it, whether a run is called or not. The small map shows the two who run.
	if in_field and absf(a) > 0.42 and absf(a) < 1.75 and (not _called or s < float(_result.gather_at) + 0.10):
		in_field = false
	if in_field:
		# High behind the near stumps, on the other side of the ball. The runners come toward the eye.
		# Behind the bat there is nothing to turn to: one watches the two run.
		var before := 1.0 - smoothstep(1.45, 1.9, absf(a))
		var turn := clampf(a, -0.80, 0.80) * (0.30 if absf(a) <= 0.42 else 0.10) * before
		var way := Vector3(sin(turn), 0, -cos(turn))
		var near := Vector3(0, 0, 0.6)
		var at := near - way * 8.4 + Vector3(0, 4.7, 0)
		var reach := clampf(Vector2(ball.x, ball.z).length(), 4.0, 22.0)
		var look := near + way * (3.6 + reach * 0.30) + Vector3(ball.x, 0, ball.z) * (0.12 if absf(a) <= 0.42 else 0.03) * before + Vector3(0, 0.5, 0)
		var fov := 49.0
		if _called and _arrive > 0.0 and s > _arrive - 0.85:
			# Will he make it? Down to the crease.
			var side := -signf(_near_x())
			var man := (view.batter if _near_runner() == 0 else view.partner).position
			at = Vector3(side * 1.5, 1.85, 6.3 + 0.9 * maxf(0.0, man.z))                 # he runs on past the sticks, and the eye gives him room
			look = Vector3(man.x * lerpf(0.66, 0.86, smoothstep(0.0, 1.6, man.z)), 0.62 + 0.14 * smoothstep(0.0, 1.6, man.z), clampf(man.z * 0.5, -3.0, 1.8))
			fov = 43.0
			soft = 0.30
		_glide(at, look, fov, soft + 0.12, soft, dt)
		return
	# High behind him, on the line of the ball: he stands in front, the ball runs away from him, and one sees the whole street,
	# who runs, where the gap is and how far it is to the line.
	var far := Vector2(ball.x, ball.z).length()
	var line := Vector3(sin(a), 0, -cos(a)) if far < 3.0 or s < 0.5 else Vector3(ball.x, 0, ball.z) / maxf(far, 0.01)
	var chase := smoothstep(9.0, 34.0, far)
	var beside := Vector3(-line.z, 0, line.x) * (1.0 if a >= 0.0 else -1.0)
	# Hit behind him, the eye would have to look through him: it stands a little to the side.
	var at2 := Vector3(0, 0, -0.6) - line * lerpf(8.8, 5.8, chase) + beside * lerpf(0.9, 0.3, chase) + Vector3(0, lerpf(3.6, 5.2, chase), 0)
	var goal := Vector3(ball.x, 0, ball.z) * lerpf(0.42, 0.90, chase) + Vector3(0, minf(ball.y, 9.0) * 0.55 + 0.3, 0)
	# The eye swings round him, not round itself: he stays in the middle while his bat comes over the shoulder, then it looks up after the ball.
	var with_him := 1.0 - smoothstep(0.30, 0.95, s)
	goal = goal.lerp(view.batter.position + Vector3(0, 0.95, 0) + line * 1.2, with_him)
	_keep_him(with_him, dt)
	if (chance or _result.out == BallRule.Out.CAUGHT) and _path.size() > 1 and s > (_parry_time if chance else _result.gather_at) - 1.8:
		# Will he get there? The eye runs along behind the ball, down to the height of a man.
		var place := (_parry_point if chance else _path[-1]) * Vector3(1, 0, 1)
		if chance and s > _parry_time:
			place = place.lerp(_path[-1] * Vector3(1, 0, 1), smoothstep(_parry_time, maxf(_parry_time + 0.01, _result.gather_at), s))
		var out_ := place.normalized()
		var side_ := Vector3(-out_.z, 0, out_.x) * signf(a if a != 0.0 else 1.0)
		var room := maxf(minf(6.4, place.length() * 0.6), place.length() - 19.0)
		var eye := place - out_ * room + side_ * room * 0.30 + Vector3(0, 1.35, 0)
		# As near as it can be with the ball and the man both in the picture.
		var man := place + Vector3(0, 1.04, 0)
		var wide := rad_to_deg((ball - eye).angle_to(man - eye))
		# Leave room for the whole body as he stands up over a spill.
		var full_body := rad_to_deg(2.0 * atan(1.34 / maxf(room, 0.5)))
		_glide(eye, ball.lerp(man, 0.55), clampf(maxf(full_body, wide * 1.25 + 14.0), 24.0, 58.0), clampf(place.length() * 0.056, 0.85, 1.45), 0.36, dt)
		return
	var runs_after := _who(_nearest()) if _result.four else _who(_result.fielder) if _result.gather_at >= 0.0 else null
	if runs_after != null and not _result.six:
		# Not only a dot in the sand: who runs after it is in the picture too, as soon as he is near enough.
		var him := runs_after.position + Vector3(0, 1.0, 0)
		var off := him - at2
		var apart := (goal - at2).angle_to(off)
		goal = goal.lerp(him, 0.30 * smoothstep(0.62, 0.22, apart) * smoothstep(0.45, 0.9, s))
	if _result.six:
		# Stay low, let the ball rise out of the picture, then find it again.
		at2.y = lerpf(2.6, 4.4, smoothstep(0.4, 2.4, s))
		goal = Vector3(ball.x * 0.9, ball.y * 0.86, ball.z * 0.9)
	_glide(at2, goal, lerpf(44.0, 30.0 if _result.six else 20.0, smoothstep(7.0, 32.0, far)), lerpf(0.40, 0.62, smoothstep(0.4, 1.4, s)) + 0.10 * smoothstep(0.9, 1.7, absf(a)), lerpf(0.22, 0.42, smoothstep(0.2, 1.0, s)), dt)


## However fast the eye swings, and however far he steps aside for a shot, he never leaves the middle of the picture.
func _keep_him(much: float, dt: float) -> void:
	if much <= 0.0 or dt <= 0.0 or _cam_pos.distance_to(_cam_look) < 0.1:
		return
	var him := view.batter.global_transform * view.batter.head_at
	him.y = 0.95
	var l := Basis.looking_at(_cam_look - _cam_pos, Vector3.UP).inverse() * (him - _cam_pos)
	var aside := atan2(l.x, -l.z)
	var half := atan(tan(deg_to_rad(_cam_fov * 0.5)) * hud.size.x / maxf(1.0, hud.size.y))
	var over_ := maxf(0.0, absf(aside) - half * 0.52) * much
	if over_ > 0.0:
		_cam_look = _cam_pos + (_cam_look - _cam_pos).rotated(Vector3.UP, -signf(aside) * over_ * (1.0 - exp(-dt / 0.05)))


## Whatever the eye does, a ball that is still loose never leaves the picture: the eye turns after it and opens a little.
var _lean := Vector2()                    # how far it has turned for that: to the side, up
var _ball_was := Vector3()

func _keep_in(ball: Vector3, on: bool, dt: float) -> void:
	var want := Vector2()
	if dt <= 0.0:
		return
	if on and _cam_pos.distance_to(_cam_look) > 0.1:
		# Where it will be in a moment, or one would always be late.
		var next := ball + (ball - _ball_was) * (0.105 / dt) if _ball_was.distance_to(ball) < 3.0 else ball
		var l := Basis.looking_at(_cam_look - _cam_pos, Vector3.UP).inverse() * (next - _cam_pos)
		var tall := deg_to_rad(_cam_fov * 0.5)
		var wide := atan(tan(tall) * hud.size.x / maxf(1.0, hud.size.y))
		var side := atan2(l.x, -l.z)
		var up := atan2(l.y, Vector2(l.x, l.z).length())
		want.x = signf(side) * maxf(0.0, absf(side) - wide * 0.62)
		want.y = maxf(0.0, up - tall * 0.66) + minf(0.0, up + tall * 0.50)
	_ball_was = ball
	var fast := 0.032 if want.length() > _lean.length() else 0.40
	# It turns fast, but nobody loses the street: at most 180 degrees a second.
	_lean += ((want - _lean) * (1.0 - exp(-dt / fast))).limit_length(3.2 * dt)


func _aim_camera() -> void:
	cam.position = _cam_pos
	# A perfect hit goes through the picture for a moment.
	var shake := 0.010 * _kick * _kick if not calm and _last_perfect and state == State.AFTER else 0.0
	cam.h_offset = shake * sin(_seen_ms * 0.13)
	cam.v_offset = shake * sin(_seen_ms * 0.17 + 1.0)
	cam.fov = _cam_fov * (1.0 + (0.012 * _kick if not calm else 0.0))
	if _cam_pos.distance_to(_cam_look) > 0.1:
		cam.look_at(_cam_look, Vector3.UP)
	if _lean != Vector2():
		cam.rotate(Vector3.UP, -_lean.x)
		cam.rotate_object_local(Vector3.RIGHT, _lean.y)
		cam.fov = minf(64.0, cam.fov + 20.0 * smoothstep(0.02, 0.60, _lean.length()))
	# Whoever crouches behind the stumps stands where the eye usually is. So he is only there when it looks back at him.
	var back := _cam_look.z > _cam_pos.z + 0.3 and _cam_pos.z < 3.0
	var keeping: bool = state in [State.AFTER, State.REPLAY] and _result.get("gather_at", -1.0) >= 0.0 and _who(_result.fielder) == view.keeper
	# The lens turns independently of the target when tracking a loose
	# ball. The target can be past the stumps while he is still on screen.
	var clear := _cam_pos.distance_to(view.keeper.position + Vector3.UP) > 1.60
	view.keeper.visible = back or (keeping and clear)
	if back and not keeping and not (state == State.AFTER and _heard.has("behind")):
		view.keeper.position = StreetView.KEEPER_AT
		StreetView.turn_to(view.keeper, -StreetView.KEEPER_AT)
		view.keeper.apply(Moves.ready_to_field(sin(_breath)))


func _punch(dt: float) -> void:
	if _kick > 0.0:
		_kick = maxf(0.0, _kick - dt / 0.22)


# ---------------------------------------------------------------- running, talk, the last shot once more

## Says a line of the story when its moment has come, each one once.
func _tell(when: String) -> void:
	for i in plan.get("beats", []).size():
		var b: Dictionary = plan.beats[i]
		if b.when == when and not _told.has(i):
			_told[i] = true
			var r := view.somebody(b.who)
			if r != null and r != view.batter:
				r.says(b.text, int(b.get("face", 0)), view.batter.global_position + Vector3(0, 1.5, 0))
				if r == view.bowler:
					if r.speech.says in [1, 2, 3, 5, 6, 8]:
						r.speech.says = 7 if b.text.length() % 2 == 0 else 9    # his hands are already up at the ball: only a wide gesture is seen
					_hears = minf(r.speech.over_at() - 0.6, 2.4)       # first he says it, then he runs
			said.emit(b)
			return


var _partner_z := 0.0


## Back up as the ball leaves the hand. Each planted foot keeps a
## world-space mark. Use delivery time so short pauses and the tutorial
## freeze never alternate between sprinting and standing still.
func _opening_partner(r: Rig, t: float) -> void:
	var lead := smoothstep(-0.20, 0.19, t)
	var follow := smoothstep(0.20, 0.60, t)
	var moving := lead - follow
	var travel := 0.36 * smoothstep(-0.20, 0.60, t) + 0.12 * lead
	var lean := smoothstep(-0.45, 0.36, t)
	r.position = Vector3(-1.15 * view.hand, 0, -PITCH + 0.75 + travel)
	_partner_z = r.position.z
	StreetView.turn_to(r, Vector3(0.12 * view.hand, 0, 1.0))
	var p := Moves.run_with_bat(0.0, 0.0)
	var ahead := r.basis.inverse() * Vector3.BACK
	p.foot_l += ahead * (0.56 * lead - travel)
	p.foot_r += ahead * (0.36 * follow - travel)
	p.foot_l.y += 0.09 * sin(PI * lead)
	p.foot_r.y += 0.08 * sin(PI * follow)
	p.hips += Vector3(0.022 * sin(_breath) + 0.035 * moving, -0.032 * lean, 0)
	p.chest_turn.x += 0.16 * lean
	p.chest_turn.y -= 0.12 * moving
	p.hand_l.z -= 0.12 * moving
	p.bat_at += Vector3(0.0, 0.045 * moving, 0.12 * moving)
	p.look = r.to_local(Vector3(0, 1.0, 0))
	view.pose_runner(r, view.partner_bat, p)


func _partner_waits() -> void:
	if view.partner == null or not view.partner.visible:
		return
	var r := view.partner
	# Two steps out of the line when the ball leaves the hand. Back again when nothing comes of it.
	var t := _t(_seen_ms) if state in [State.FLIGHT, State.AFTER, State.RUN_UP] else -9.0
	if opening:
		_opening_partner(r, t)
		return
	var out_ := smoothstep(-0.25, 0.65, t) * (1.0 - smoothstep(float(_ball.get("flight", 1.0)) + 0.55, float(_ball.get("flight", 1.0)) + 1.5, t))
	r.position = Vector3(-1.15 * view.hand, 0, -PITCH + 0.75 + 1.15 * out_)
	# He turns round for the two steps back, and turns again when he stands there.
	var home_: float = t - float(_ball.get("flight", 1.0))
	StreetView.turn_to(r, Vector3(0.12 * view.hand, 0, -1.0 if home_ > 0.42 and home_ < 1.42 else 1.0))
	var goes := absf(r.position.z - _partner_z) / maxf(Clock.delta(get_process_delta_time()), 0.004)
	_partner_z = r.position.z
	var p := Moves.run_with_bat(0.0, 0.0)
	if goes > 0.15 and goes < 4.0:
		_phase[r] = float(_phase.get(r, 0.0)) + goes * Clock.delta(get_process_delta_time()) / Moves.stride(goes)
		p = Moves.run_with_bat(_phase[r], goes)
	p.look = r.to_local(Vector3(0, 1.0, 0))
	if goes <= 0.15:
		# He is never quite still: from one leg to the other, a look round at the fielders, low when the ball comes.
		var w := sin(_breath * 0.9)
		p.hips += Vector3(0.030 * w, -0.012 * absf(w), 0)
		p.chest_turn.y += 0.06 * w
		p.hips_turn.z += 0.02 * w
		if state == State.WAIT:
			var u := fmod(_breath, 5.4)
			var side := smoothstep(1.2, 1.7, u) * (1.0 - smoothstep(2.9, 3.4, u))
			p.look = p.look.lerp(r.to_local(_fielder_at[int(_breath / 5.4) % maxi(1, _fielder_at.size())] + Vector3(0, 1.2, 0)) if not _fielder_at.is_empty() else p.look, side)
		else:
			p.chest_turn.x += 0.14
			p.hips.y -= 0.02
	view.pose_runner(r, view.partner_bat, p)


# ---- running. One list of times for everything: `_result.legs` says when each run begins, `_leg()` how long it takes,
# `_arrive` when the ball is back. The rules, the runners, the throw, the sticks and the eye all read these.

var _touch := [0.0, 0.0]                  # how far each of the two is down with his bat over the line
const NEAR_LINE := -0.10
const FAR_LINE := -PITCH + 1.05


func _runs_now(s: float) -> bool:
	return _decided and not _result.get("legs", []).is_empty() and s >= float(_result.legs[0])


## When the ball is thrown, and when it is back. A close run is shown close, a safe one safe.
func _plan_throw() -> void:
	if _result.get("gather_at", -1.0) < 0.0 or not _result.has("back_at") or _result.path.size() < 3:
		return
	var legs: Array = _result.legs
	var end: float = float(legs[-1]) + _leg() if not legs.is_empty() else 0.0
	var raw: PackedFloat64Array = _result.path
	var n := raw.size()
	var from := Vector3(raw[n - 3], 1.2, raw[n - 1])
	var far := maxf(1.0, from.distance_to(Vector3(0, 0.5, BallRule.STUMPS_Z)))
	if _result.out == BallRule.Out.RUN_OUT:
		_arrive = end - clampf(-_result.spare, 0.12, 0.30)
	elif _called:
		_arrive = end + clampf(_result.spare, 0.07, 0.60)
	else:
		_arrive = maxf(_result.back_at, end + 0.20)
	_thrown = _arrive - far / float(_ground.get("throw", BallRule.THROW_SPEED))
	var soonest: float = _result.gather_at + 0.22
	if _thrown < soonest:
		_thrown = soonest
		_arrive = maxf(_arrive, _thrown + far / 42.0)
	_throw_v = far / maxf(0.05, _arrive - _thrown)


## The runner on his way to the near stumps, 0 is you, 1 the partner. On every run one of the two comes this way.
func _near_runner() -> int:
	return 1 if _result.legs.size() % 2 == 1 else 0


func _near_x() -> float:
	return (0.95 if _near_runner() == 0 else -1.15) * view.hand


## Both run, turn, and run again. `s` is the time since the hit.
func _run_between(s: float, dt: float) -> void:
	var legs: Array = _result.legs
	if _once("yes"):
		sounds.speak(view.partner.who, Words.say("call_yes"), -7.0)
		hud.shout(view.batter if _ground.get("call", "") != "" else view.partner, Words.say("call_yes"))
	if _run_from == null:
		view.batter.soft = Rig.SOFT
		if not _heard.has("lets_go"):
			view.batter.hold(view.batter_shown)
		# After a step to the ball he is already on his way. He runs from there, not from where he stood in the stance.
		var gone_ := view.batter.shown().hips * Vector3(1, 0, 1)
		view.batter.node_moved(gone_)
		view.batter.position += view.batter.basis * gone_
		_run_from = view.batter.rebase_yaw(PI)
		_support = Running.support(_run_from, view.hand)
		_phase[view.batter] = 0.25 if _support > 0.0 else 0.75
		_run_x = view.batter.position.x
		_leg_no = -1
	var leg := 0
	for i in legs.size():
		if s >= float(legs[i]):
			leg = i
	var last := leg == legs.size() - 1
	if leg != _leg_no:
		_leg_no = leg
		_was_last = last
		_run_off = Vector2()
		_z_from = Vector2(view.batter.position.z, view.partner.position.z)
		_touch = [0.0, 0.0]
	var u := s - float(legs[leg])
	var time := _leg()
	# He pulls away, is fast until the bat is over the line, and lets himself run out. When one more comes, he brakes and turns.
	var travel := _travel(u, time, 0.34 if leg == 0 else 0.52, 0.001 if last else 0.18)
	# "One more!" in the middle of a run: the plan changes, the runners don't jump to the new one.
	var changed := last != _was_last
	_was_last = last
	if changed:
		_off_left = maxf(time - u, 0.90)
	_off_left = maxf(0.0, _off_left - dt)
	var after := maxf(0.0, u - time)
	var out: bool = _result.out == BallRule.Out.RUN_OUT
	for i in 2:
		var r := view.batter if i == 0 else view.partner
		var stick := view.bat if i == 0 else view.partner_bat
		var to_far := (leg % 2 == 0) == (i == 0)
		var a := _z_from.x if i == 0 else _z_from.y
		var b := FAR_LINE if to_far else NEAR_LINE
		var ahead := signf(b - a)
		var way := b - a
		var fast := absf(way) * travel.y
		var full := absf(way) / (time - 0.19)
		var dives: bool = last and _called and i == _near_runner()
		# Over the line he runs on. Nobody stops at once: the steps get shorter, he comes up, and only then he stands.
		var on := 3.0 if dives else 3.5
		var out_s := 2.4 * on / full
		var left := maxf(0.0, 1.0 - after / out_s)
		if after > 0.0:
			fast = full * pow(left, 1.4)
		var z := a + way * travel.x + ahead * on * (1.0 - pow(left, 2.4))
		if not last and after > 0.0:
			z = b
			fast = 0.0
		if changed:
			_run_off[i] = r.position.z - z
			_off_full = _off_left
		if absf(_run_off[i]) > 0.0:
			z += _run_off[i] * (_off_left / maxf(_off_full, 0.01))
		var side := (0.95 if i == 0 else -1.15) * view.hand
		var x := side if leg > 0 or i == 1 else lerpf(_run_x, side, smoothstep(0.0, 0.85, u))
		r.position = Vector3(x, 0, z)
		StreetView.turn_to(r, Vector3(0, 0, ahead if not last or after < out_s + 0.15 else -ahead))
		var diving: bool = dives and u > time - 0.34 and after < 0.45
		var launching := i == 0 and leg == 0
		var cadence := fast / Moves.stride(fast)
		if launching:
			cadence = lerpf(1.78, cadence, smoothstep(0.24, 0.42, u))
		_phase[r] = float(_phase.get(r, i * 0.31)) + cadence * dt
		var p := Moves.run_with_bat(_phase[r], fast, 1.0 - smoothstep(0.12, 0.72, u))
		p = Running.sprint(p, _run_from if launching else null, _phase[r], u,
			absf(z - a), x - _run_x, _support, time)
		if last and after > 0.0:
			var stands := 1.0 - smoothstep(0.5, 3.6, fast)
			if stands > 0.0:
				var q := Pose.new()
				q.mix(p, Moves.ran_in(after), stands)
				p = q
		var slide := 0.0
		if not last:
			# The bat goes down over the line, he turns on it.
			# When the call comes late he is already near the line, and still nobody goes down in one picture.
			_touch[i] = move_toward(_touch[i], smoothstep(time - 0.36, time - 0.12, u), dt / 0.16)
			var d: float = _touch[i]
			slide = d
			if d > 0.0:
				var q := Pose.new()
				q.mix(p, Moves.touch_in(_phase[r]), d)
				p = q
		else:
			# Low, and the bat along the ground, while the legs go on.
			var down := smoothstep(time - (0.42 if dives else 0.34), time - 0.14, u) * (1.0 - smoothstep(0.10 if dives else 0.05, 0.50, after))
			slide = down
			Moves.reach_in(p, down, 1.0 if dives else 0.0)
		if diving and u > time - 0.10 and _once("dive%d" % leg):
			sounds.play("chalk", -5.0, 0.9)
			view.puff(Vector3(r.position.x, 0.1, r.position.z + 0.3 * ahead), 1.3)
		# The legs change direction before the blade lifts off the chalk.
		if leg > 0:
			slide = maxf(slide, 1.0 - smoothstep(0.018, 0.14, u))
		view.pose_runner(r, stick, p, true, slide)
	var steps := int(float(_phase.get(view.batter, 0.0)) * 2.0)
	if steps != _step_no:
		_step_no = steps
		if travel.y > 0.1 and after < 0.3:
			sounds.play("step", -12.0, 1.0 + 0.06 * (_step_no % 2))
	if out and s >= _arrive:
		if _once("stumps"):
			sounds.play_at("stumps", Vector3(0, 0.3, BallRule.STUMPS_Z), 1.0)
			view.puff(Vector3(0, 0.3, BallRule.STUMPS_Z), 1.1, Looks.CHALK)
			_kick = 1.0
			view.batter.face(2)
			view.partner.face(2)
			if vibrate:
				Phone.soften()
		view.break_stumps(s - _arrive, 0.0)


var _was_last := true
var _run_off := Vector2()
var _off_left := 0.0
var _off_full := 1.0
var _step_no := 0
var _leg_no := -1
var _z_from := Vector2()                 # where the two were when this run began


## The last moment of a close run goes slower. Zero is full speed.
func _slow_down(t: float) -> float:
	if not _called or calm or state != State.AFTER or _arrive < 0.0:
		return 0.0
	var s := t - _contact
	return 0.62 * smoothstep(_arrive - 0.42, _arrive - 0.30, s) * (1.0 - smoothstep(_arrive + 0.06, _arrive + 0.16, s))


## While the ball is still out there, one more can be tried. The button shows how likely it is, and that changes every moment.
func _offer_run(t: float) -> void:
	var s := t - _contact
	var c := -1.0
	if _called and not can_call_back() and _called_at > 0.0:
		_called_at = -1.0
		hud.offer_run(-1.0)
	if _called or _sent_back:
		return
	if _decided and state == State.AFTER and not _said and not opening and not _early_tap and s > (0.12 if _all_yours() else 0.32) and _result.has("back_at"):
		c = BallRule.chance_of_one_more(_result, _ground, s)
		if c < 0.25:
			c = -1.0
	if c != _offered:
		_offered = c
		hud.offer_run(c)


## In the last pair nobody runs before he has heard a word from you.
func _all_yours() -> bool:
	return _ground.get("call", "") == "you"


func call_run() -> void:
	if _offered < 0.0 or state != State.AFTER:
		return
	if view.place != "street" and _ground.get("call", "") != "":
		view.batter.face(4)
		sounds.speak("you", Words.say("call_yes"), -6.0)
		hud.shout(view.batter, Words.say("call_yes"))
	_called = true
	_offered = -1.0
	_before_call = _result.duplicate(true)
	_called_at = _seen_ms
	hud.offer_back()
	sounds.play("hey", -4.0)
	BallRule.one_more(_ball, _result, _ground, _t(_seen_ms) - _contact)
	_result.called = true
	_plan_throw()


var _before_call := {}
var _called_at := -1.0
const CALL_BACK := 900.0


## "No, back!" For a moment after the call both can still turn round.
func can_call_back() -> bool:
	return _called and _called_at > 0.0 and _seen_ms - _called_at < CALL_BACK and state == State.AFTER and not _said


func call_back() -> void:
	if not can_call_back():
		return
	_called = false
	_called_at = -1.0
	_result = _before_call
	_offered = -1.0
	hud.offer_run(-1.0)
	sounds.play("hey", -5.0, 0.8)
	if view.place != "street" and _ground.get("call", "") != "":
		hud.shout(view.batter, Words.say("call_no"))
	_sent_back = not _all_yours()
	_plan_throw()


var _sent_back := false


func _end_replay() -> void:
	look = {}
	_cut = 0.0
	_go(State.CUT)


## The scoreboard sits above this layer. An opaque frame here used to
## leave it alone on a black screen, most noticeably after a quick dot.
func _dim(dt: float) -> void:
	if state == State.CUT:
		var times := _dark()
		_light_again = times[1]
		_cut = minf(1.0, _cut + dt / times[0])
		hud.shade = CUT_SHADE * _cut
	elif hud.shade > 0.0:
		hud.shade = maxf(0.0, hud.shade - CUT_SHADE * dt / _light_again)


var _light_again := CUT_IN


## How long it gets dark and light again: a wicket is a small pause, a quick single is nearly none.
func _dark() -> Array:
	if _replay >= 0.0 or _wants_replay:
		return [0.08, 0.13]
	if _result.is_empty():
		return [CUT_OUT, CUT_IN]
	if _result.get("out", 0) != 0:
		return [0.30, 0.38]
	if _early_tap or (int(_result.get("runs", 0)) in [1, 2, 3]):
		return [0.08, 0.14]
	return [CUT_OUT, CUT_IN]


## Pictures come at even steps, but the clock is read a little earlier or later each time. A ball that is drawn by the raw clock
## trembles. This one goes in even steps and only leans toward the real time.
func _picture_clock(dt: float) -> float:
	var real := Phone.now_ms()
	if Clock.fixed:
		_seen_ms = real
		return real
	_seen_ms += dt * 1000.0
	var off := real - _seen_ms
	if absf(off) > 70.0:
		_seen_ms = real
	else:
		_seen_ms += off * 0.05
	return _seen_ms


## A good hit again, slowly.
var _film := Replay.new()
var _film_this := false                   # after this ball comes a short replay
var _sixes := 0
var _bigs := 0                            # fours and sixes that were worth to be shown


## In a replay the time can be stopped, and one finger turns the eye round him.
var look := {}


func look_around() -> void:
	if state != State.REPLAY:
		return
	if not look.is_empty():
		look = {}
		return
	var c := _look_at_him()
	var d := cam.global_position - c
	look = {"yaw": atan2(d.x, d.z), "pitch": clampf(asin(clampf(d.normalized().y, -1.0, 1.0)), 0.04, 1.2), "far": clampf(d.length(), 3.0, 4.6)}


func _look_at_him() -> Vector3:
	return view.batter.global_transform * view.batter.head_at * Vector3(1, 0, 1) + Vector3(0, 0.95, 0)


func _show_replay(dt: float) -> void:
	if not look.is_empty():
		var c := _look_at_him()
		var yaw := float(look.yaw)
		var up := float(look.pitch)
		_cam_pos = c + Vector3(sin(yaw) * cos(up), sin(up), cos(yaw) * cos(up)) * float(look.far)
		_cam_pos.y = maxf(_cam_pos.y, 0.25)
		_cam_look = c
		_cam_fov = 34.0
		_aim_camera()
		return
	_replay += dt
	if not _film.step(dt):
		_end_replay()
