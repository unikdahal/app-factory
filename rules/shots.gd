class_name Shots
## Every shot has a name. Which one it was follows from the ball and the thumb. Angles as in BallRule.

const ALL := ["block", "push", "glance", "straight_drive", "cover_drive", "on_drive", "square_drive", "back_punch", "flick",
	"cut", "late_cut", "slash", "pull", "sweep", "reverse_sweep", "ramp",
	"lofted_straight", "lofted_on", "inside_out", "pick_up", "hook", "upper_cut", "slog_sweep", "scoop", "helicopter"]
## Coins for the first time, by how rare the shot is.
const RARE := {"helicopter": 60, "scoop": 50, "reverse_sweep": 40, "upper_cut": 40, "ramp": 30, "slog_sweep": 30, "hook": 30, "inside_out": 30, "late_cut": 25, "slash": 25}


static func worth(name_: String) -> int:
	return RARE.get(name_, 15)


## The direction in the middle of each shot, for the picture in the shot book.
static func way(name_: String) -> float:
	return {"block": 0.0, "push": 20.0, "glance": -120.0, "straight_drive": 0.0, "cover_drive": 34.0, "on_drive": -28.0, "square_drive": 64.0,
		"back_punch": 20.0, "flick": -60.0, "cut": 92.0, "late_cut": 130.0, "slash": 90.0, "pull": -90.0, "sweep": -100.0, "reverse_sweep": 95.0,
		"ramp": 168.0, "lofted_straight": 0.0, "lofted_on": -28.0, "inside_out": 40.0, "pick_up": -60.0, "hook": -112.0, "upper_cut": 120.0,
		"slog_sweep": -84.0, "scoop": -170.0, "helicopter": -18.0}.get(name_, 0.0)


## A ball to which this shot belongs: how it comes, where, and with which stroke. For whoever wants to try one from the shot book.
static func ball_for(name_: String, ground: Dictionary, ball_seed: int) -> Dictionary:
	var best := {}
	var most := -1.0
	var a := way(name_)
	for kind: int in [BallRule.Kind.STRAIGHT, BallRule.Kind.YORKER]:
		for long: int in [BallRule.Length.FULL, BallRule.Length.GOOD, BallRule.Length.SHORT]:
			for line: float in [-0.8, -0.4, 0.0, 0.4, 0.8, 1.2]:
				var b := BallRule.make(ground, kind, long, line, false, ball_seed)
				for stroke: int in [BallRule.Stroke.BLOCK, BallRule.Stroke.PUSH, BallRule.Stroke.NORMAL, BallRule.Stroke.BIG]:
					if name_of(b, stroke, a) != name_:
						continue
					var good := BallRule.suit_of(b, a, BallRule.TUNING)
					if good > most:
						most = good
						best = b
	return best


static func name_of(b: Dictionary, stroke: int, angle: float) -> String:
	var high: float = b["to"][1]
	var short_: bool = b["length"] == BallRule.Length.SHORT and high > 0.45          # a ball that stays low is played like a full one
	var big := stroke == BallRule.Stroke.BIG
	if stroke == BallRule.Stroke.NONE:
		return ""
	if stroke == BallRule.Stroke.BLOCK:
		return "block"
	var a := DMath.wrap_deg(angle)
	if stroke == BallRule.Stroke.PUSH:
		if a < -60.0 and short_:
			return "pull"                      # a ball at the ribs is rolled down along the ground
		return "glance" if a < -60.0 else ("late_cut" if a > 104.0 else "push")
	if absf(a) > 152.0:
		return "scoop" if big else "ramp"
	if big and high < 0.25 and a > -78.0 and a < 30.0:
		return "helicopter"
	if a > 104.0:
		return ("upper_cut" if high > 0.60 else "slash") if big else "late_cut"
	if a > 72.0:
		if short_:
			return "upper_cut" if big else "cut"
		return "slash" if big else ("reverse_sweep" if b["length"] == BallRule.Length.FULL else ("cut" if high > 0.45 else "late_cut"))
	if a > 50.0:
		if short_:
			return "slash" if big else "cut"
		return "inside_out" if big else "square_drive"
	if a >= -14.0:
		if short_:
			return "lofted_straight" if big else "back_punch"
		if absf(a) <= 14.0:
			return "lofted_straight" if big else "straight_drive"
		return "inside_out" if big else "cover_drive"
	if a >= -44.0:
		return "lofted_on" if big else "on_drive"
	if short_ or high > 0.62:
		return "hook" if big and a < -78.0 else "pull"
	if a >= -78.0:
		return "pick_up" if big else "flick"
	if a < -118.0 and not big:
		return "glance"
	return "slog_sweep" if big else "sweep"
