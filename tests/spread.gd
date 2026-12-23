extends SceneTree
## What a ball is worth for different hands. godot --headless --path . -s tests/spread.gd
func _init() -> void:
	print("| Hands | Match | dot | 1 | 2 | 3 | 4 | 6 | out | one more offered |\n|---|---|---|---|---|---|---|---|---|---|")
	for h: Array in [["New", 72.0, 50.0], ["Regular", 50.0, 34.0], ["Strong", 32.0, 18.0]]:
		for mi: int in [0, 4, 8, 11]:
			var m: Dictionary = Career.matches()[mi]
			var who: Dictionary = Hands.KINDS["First over ever, in the street"].duplicate()
			who.spread = h[1]; who.eye = h[2]
			var g: Dictionary = BallRule.GROUNDS.street.duplicate()
			g.level = m.level; g.flight_ms = m.flight
			var kinds: Array = m.kinds.map(func(k: float) -> int: return int(k))
			var d := Dice.new(9)
			var c := {}
			var more := 0
			for i in 4000:
				var b := BallRule.bowl(g, g.level, kinds, Dice.mix(3, i))
				var r := BallRule.play(b, Hands.touch(who, b, d), {"timing": 0.0, "power": 0.0, "placing": 0.0}, g, BallRule.FIELD_STREET)
				var k := "out" if r.out != 0 else str(r.runs)
				c[k] = int(c.get(k, 0)) + 1
				more += int(BallRule.chance_of_one_more(r, g) >= 0.15)
			var line := "| %s | %d |" % [h[0], mi + 1]
			for k in ["0", "1", "2", "3", "4", "6", "out"]:
				line += " %.0f |" % (int(c.get(k, 0)) / 40.0)
			print(line + " %.0f |" % (more / 40.0))
	quit()
