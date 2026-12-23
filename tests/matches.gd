extends SceneTree
## How often computer players win each match of the street. godot --headless --path . -s tests/matches.gd


func _init() -> void:
	print("| Match | Target | New player | Weak hands | Regular | Strong | Regular, trained |\n|---|---|---|---|---|---|---|")
	for m: Dictionary in Career.matches():
		var line := "| %s | %d from %d |" % [m.name, m.need, m.balls]
		for kind in [[72.0, 50.0, 0.0], [105.0, 70.0, 0.0], [50.0, 34.0, 0.0], [32.0, 18.0, 0.0], [50.0, 34.0, 0.25]]:
			var who: Dictionary = Hands.KINDS["First over ever, in the street"].duplicate()
			who.spread = kind[0]
			who.eye = kind[1]
			var g: Dictionary = BallRule.GROUNDS.street.duplicate()
			g.level = m.level
			g.flight_ms = m.flight
			g.rule = m.get("rule", "")
			if g.rule == "wet":
				g.rough = OverPlay.WET
			if g.rule == "roof":
				who.big = 0.05
			var kinds: Array = m.kinds.map(func(k: float) -> int: return int(k))
			var p := {"timing": kind[2], "power": kind[2], "placing": kind[2]}
			var d := Dice.new(9)
			var won := 0
			for o in 600:
				var runs := 0
				var outs := 0
				for i in int(m.balls):
					var b := BallRule.bowl(g, g.level, kinds, Dice.mix(o, i))
					var r := BallRule.play(b, Hands.touch(who, b, d), p, g, BallRule.FIELD_STREET)
					if BallRule.chance_of_one_more(r, g) >= 0.62:
						BallRule.one_more(b, r, g)
					runs += r.runs
					outs += int(r.out != 0)
					if runs >= int(m.need) or outs >= int(m.outs):
						break
				won += int(runs >= int(m.need))
			line += " %d%% |" % (won / 6)
		print(line)
	quit()
