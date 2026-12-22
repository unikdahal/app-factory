extends SceneTree
## 10,000 overs in the street with the real rule. godot --headless --path . -s tests/overs.gd


func _init() -> void:
	print("| Hands | Runs an over | Overs with a four or six | Four in the first six balls, new game | Wickets an over | Best over |\n|---|---|---|---|---|---|")
	for kind in [["New player", 72.0, 50.0], ["Weak hands", 105.0, 70.0], ["Regular", 50.0, 34.0], ["Strong", 32.0, 18.0], ["Random", 0.0, 0.0]]:
		var who: Dictionary = Hands.KINDS["First over ever, in the street" if kind[0] != "Random" else "Random taps"].duplicate()
		if kind[0] != "Random":
			who.spread = kind[1]
			who.eye = kind[2]
		var g: Dictionary = BallRule.GROUNDS.street
		var p := {"timing": 0.0, "power": 0.0, "placing": 0.0}
		var d := Dice.new(5)
		var kinds := [0, 1, 2, 3]
		var runs := 0
		var good := 0
		var first := 0
		var outs := 0
		var best := 0
		for o in 2000:
			var n := 0
			var big := false
			var start := false
			for i in 6:
				var b := BallRule.bowl(g, 0.0, kinds, Dice.mix(o, i))
				var r := BallRule.play(b, Hands.touch(who, b, d), p, g, BallRule.FIELD_STREET)
				n += r.runs
				outs += int(r.out != 0)
				big = big or r.runs >= 4
				# A new game starts with one slow ball and three plain ones.
				if i < 4:
					var slow := g.duplicate()
					if i == 0:
						slow.flight_ms = 1300.0
					var e := BallRule.make(slow, 0, [0, 0, 1, 0][i], [0.35, 0.5, -0.6, -0.2][i], false, Dice.mix(o, i))
					r = BallRule.play(e, Hands.touch(who, e, d), p, g, BallRule.FIELD_STREET)
				start = start or r.runs >= 4
			runs += n
			best = maxi(best, n)
			good += int(big)
			first += int(start)
		print("| %s | %.1f | %.0f%% | %.0f%% | %.2f | %d |" % [kind[0], runs / 2000.0, good / 20.0, first / 20.0, outs / 2000.0, best])
	quit()
