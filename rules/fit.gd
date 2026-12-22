class_name Fit
extends RefCounted
## Two honest helpers. They look at what the thumb really does, and say so in the settings.
## 1. Timing fit: moves the ideal moment to where this phone and this thumb are.
## 2. Help that follows the player: wider or narrower windows, changed only between matches.

const KEEP_ERRORS := 30
const STEP_MS := 2.0
const MOST_MS := 40.0
const KEEP_BALLS := 40

var on := true
var ms := 0.0
var errors: Array[float] = []       # raw errors against the unfitted ideal moment
var help := 1.0
var help_mode := 0                    # 0 help me, 1 normal, 2 hard
var balls: Array = []                 # [runs, out] of the last balls


func add_error(raw_ms: float) -> void:
	if absf(raw_ms) > 200.0:
		return
	errors.append(raw_ms)
	if errors.size() > KEEP_ERRORS:
		errors.pop_front()
	if on and errors.size() >= 6:
		var goal := clampf(middle(), -MOST_MS, MOST_MS)
		ms += clampf(goal - ms, -STEP_MS, STEP_MS)


func middle() -> float:
	if errors.is_empty():
		return 0.0
	var s := errors.duplicate()
	s.sort()
	var n := s.size()
	return s[n >> 1] if n % 2 == 1 else (s[(n >> 1) - 1] + s[n >> 1]) * 0.5


func used() -> float:
	return ms if on else 0.0


func reset() -> void:
	ms = 0.0
	errors.clear()


func add_ball(runs: int, out: bool) -> void:
	balls.append([runs, 1 if out else 0])
	if balls.size() > KEEP_BALLS:
		balls.pop_front()


## Call between two matches, never inside one. plan: runs a wicket that this step expects.
func settle(plan: float) -> void:
	if help_mode == 1:
		help = 1.0
		return
	if help_mode == 2:
		help = 0.90
		return
	if balls.size() < 12:
		return
	var runs := 0.0
	var outs := 0.0
	for b: Array in balls:
		runs += b[0]
		outs += b[1]
	var rate := runs / maxf(1.0, outs) / plan
	var goal := 1.0
	if rate < 0.75:
		goal = 1.0 + 0.25 * clampf((0.75 - rate) / 0.5, 0.0, 1.0)
	elif rate > 1.8:
		goal = 1.0 - 0.10 * clampf((rate - 1.8) / 1.5, 0.0, 1.0)
	help = clampf(help + clampf(goal - help, -0.05, 0.08), 0.90, 1.25)


func save() -> Dictionary:
	return {"on": on, "ms": ms, "errors": errors, "help": help, "mode": help_mode, "balls": balls}


func open(d: Dictionary) -> void:
	on = d.get("on", true)
	ms = d.get("ms", 0.0)
	errors.assign(d.get("errors", []))
	help = d.get("help", 1.0)
	help_mode = int(d.get("mode", 0))
	balls = d.get("balls", [])
