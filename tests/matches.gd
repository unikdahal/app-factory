extends SceneTree
## How often computer players win each match. godot --headless --path . -s tests/matches.gd [-- chapter=2]


func _init() -> void:
	Store.data = {"seen": ["end"], "chapter": 1 if "chapter=2" in OS.get_cmdline_user_args() else 0, "marks": {"took_bablu": 1}}
	var only := ""                          # only=s1,s2 times=200 ease=1.1 ...: a quick look with other numbers
	var times := 600
	var other := {}
	for a in OS.get_cmdline_user_args():
		var p := a.split("=")
		if p[0] == "only":
			only = p[1]
		elif p[0] == "times":
			times = int(p[1])
		elif p[0] != "chapter" and p.size() == 2:
			other[p[0]] = float(p[1])
	print("| Match | Target | First time ever | The same after two defeats | New player | Regular | Strong | Regular, trained |\n|---|---|---|---|---|---|---|---|")
	for m: Dictionary in Career.matches():
		if only != "" and not m.id in only.split(","):
			continue
		m.merge(other, true)
		var line := "| %s | %d from %d |" % [m.name, m.need, m.balls]
		for kind in [[125.0, 80.0, 0.0], [125.0, 80.0, 0.0, 2], [85.0, 55.0, 0.0], [50.0, 34.0, 0.0], [32.0, 18.0, 0.0], [50.0, 34.0, 0.25]]:
			var who: Dictionary = Hands.KINDS["First over ever, in the street"].duplicate()
			who.spread = kind[0]
			who.eye = kind[1]
			var plan := m.duplicate()
			plan.lost = kind[3] if kind.size() > 3 else 0
			var g := Career.ground_of(plan)
			var slow: float = g.flight_ms
			# The better somebody is, the more often his feet stay where they are.
			var holds: float = {125.0: 0.35, 85.0: 0.5, 50.0: 0.75, 32.0: 0.92}[kind[0]]
			if g.rule == "roof":
				who.big = 0.05
			var p := {"timing": kind[2], "power": kind[2], "placing": kind[2]}
			var d := Dice.new(9)
			var won := 0
			for o in times:
				var runs := 0
				var outs := 0
				var hits := []
				var legs := 0
				var wides := 0
				var field := Career.field_of(m)
				var i := 0
				while i < int(m.balls):
					var mind := Career.asks(m, o, i, hits, wides)
					g.flight_ms = slow * (0.87 if mind.get("fast", false) else 1.0)
					var b := BallRule.bowl(g, g.level, Career.bowls(m, i).kinds, Dice.mix(o, i + 100 * wides), mind)
					var touch := Hands.touch(who, b, d)
					if g.feet != "":
						touch.held = d.chance(holds)
					var r := BallRule.play(b, touch, p, g, field)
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
						if not f.is_empty() and Career.part_of(m) >= 1:
							field = f[0]
					for k in 3 if g.call == "you" else 1:
						if BallRule.chance_of_one_more(r, g) >= BallRule.SURE:
							BallRule.one_more(b, r, g)
					runs += r.runs
					outs += int(r.out != 0)
					if runs >= int(m.need) or outs >= int(m.outs):
						break
				won += int(runs >= int(m.need))
			line += " %d%% |" % (won * 100 / times)
		print(line)
	quit()
