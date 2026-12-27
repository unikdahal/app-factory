extends SceneTree
## Deterministic audit of story rules. A direction is wrong at the threshold used by BallRule.
## godot --headless --path . -s tools/qa_boundaries.gd

func _init() -> void:
	var player := {"timing": 0.0, "power": 0.0, "placing": 0.0}
	var shots := {}
	var total := 0
	var wrong := 0
	var fours := 0
	var sixes := 0
	var best := 1.0
	for m: Dictionary in Career.matches():
		var g := Career.ground_of(m)
		var field := Career.field_of(m)
		var examples := {}
		for i in 36:
			var n := i % int(m.balls)
			var b := BallRule.bowl(g, g.level, Career.bowls(m, n).kinds, Dice.mix(i, n), Career.asks(m, i, n, [], 0))
			if BallRule.is_wide(b):
				continue
			for angle in range(-180, 180, 10):
				for stroke: int in [BallRule.Stroke.NORMAL, BallRule.Stroke.BIG]:
					for error: int in [-45, 0, 45]:
						var touch := {"stroke": stroke, "angle": float(angle), "start_ms": b.flight * 1000.0 - BallRule.LEAD_MS + error}
						var r := BallRule.play(b, touch, player, g, field)
						total += 1
						shots[r.shot] = true
						if r.suit >= BallRule.WRONG_BELOW:
							continue
						wrong += 1
						if not (r.four or r.six):
							continue
						fours += int(r.four)
						sixes += int(r.six)
						best = minf(best, r.suit)
						if not examples.has(r.runs) or examples[r.runs].suit > r.suit:
							examples[r.runs] = {"i": i, "n": n, "shot": r.shot, "angle": angle, "stroke": stroke, "error_ms": error, "suit": r.suit, "runs": r.runs}
		print(m.id, " ", examples)
	print("samples=", total, " shots=", shots.size(), " wrong=", wrong, " fours=", fours, " sixes=", sixes, " lowest scoring suit=", best)
	quit(int(total == 0 or wrong == 0 or fours + sixes > 0))
