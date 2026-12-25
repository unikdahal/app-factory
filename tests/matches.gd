extends SceneTree
## How often computer players win each match of the street. godot --headless --path . -s tests/matches.gd


func _init() -> void:
	print("| Match | Target | First time ever | The same after two defeats | New player | Regular | Strong | Regular, trained |\n|---|---|---|---|---|---|---|---|")
	for m: Dictionary in Career.matches():
		var line := "| %s | %d from %d |" % [m.name, m.need, m.balls]
		for kind in [[125.0, 80.0, 0.0], [125.0, 80.0, 0.0, 2], [85.0, 55.0, 0.0], [50.0, 34.0, 0.0], [32.0, 18.0, 0.0], [50.0, 34.0, 0.25]]:
			var who: Dictionary = Hands.KINDS["First over ever, in the street"].duplicate()
			who.spread = kind[0]
			who.eye = kind[1]
			var plan := m.duplicate()
			plan.lost = kind[3] if kind.size() > 3 else 0
			var g := Career.ground_of(plan)
			if g.rule == "roof":
				who.big = 0.05
			var p := {"timing": kind[2], "power": kind[2], "placing": kind[2]}
			var d := Dice.new(9)
			var won := 0
			for o in 600:
				var runs := 0
				var outs := 0
				var hits := []
				var legs := 0
				var wides := 0
				var field := Career.field_of(m)
				var i := 0
				while i < int(m.balls):
					var b := BallRule.bowl(g, g.level, Career.bowls(m, i).kinds, Dice.mix(o, i + 100 * wides), Career.asks(m, o, i, hits, wides))
					var r := BallRule.play(b, Hands.touch(who, b, d), p, g, field)
					if r.wide:
						wides += 1
						runs += 1
						if runs >= int(m.need):
							break
						continue
					i += 1
					if r.leg:
						legs += 1
						outs += int(legs % 2 == 0)
					if r.four:
						hits.append(r.angle)
						var f := BallRule.closes_gap(field, r.angle)
						if not f.is_empty() and Career.index_of(m) >= 1:
							field = f[0]
					if BallRule.chance_of_one_more(r, g) >= BallRule.SURE:
						BallRule.one_more(b, r, g)
					runs += r.runs
					outs += int(r.out != 0)
					if runs >= int(m.need) or outs >= int(m.outs):
						break
				won += int(runs >= int(m.need))
			line += " %d%% |" % (won / 6)
		print(line)
	quit()
