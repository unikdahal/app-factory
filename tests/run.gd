extends SceneTree
## The small test runner. godot --headless --path . -s tests/run.gd
## Runs every function that starts with test_ in tests/test_*.gd. Fails with 1.

var bad := 0
var count := 0


func _init() -> void:
	var from := Time.get_ticks_msec()
	for file in DirAccess.get_files_at("res://tests"):
		if not (file.begins_with("test_") and file.ends_with(".gd")):
			continue
		var script: GDScript = load("res://tests/" + file)
		if script == null or not script.can_instantiate():
			print("::error title=Cannot load %s::parse error" % file)
			bad += 1
			continue
		var one: Object = script.new()
		one.set("t", self)
		for m in one.get_method_list():
			if String(m.name).begins_with("test_"):
				count += 1
				var before := bad
				_now = file.trim_suffix(".gd") + "." + m.name
				one.call(m.name)
				print(("ok    " if bad == before else "BAD   ") + _now)
	print("%d tests, %d failures, %d ms" % [count, bad, Time.get_ticks_msec() - from])
	quit(1 if bad > 0 else 0)


var _now := ""


func ok(what: bool, about: String) -> void:
	if not what:
		bad += 1
		print("::error title=%s::%s" % [_now, about])


func same(a: Variant, b: Variant, about := "") -> void:
	ok(a == b, "%s: %s is not %s" % [about, a, b])


func near(a: float, b: float, by: float, about := "") -> void:
	ok(absf(a - b) <= by, "%s: %s is not within %s of %s" % [about, a, by, b])


func between(a: float, low: float, high: float, about := "") -> void:
	ok(a >= low and a <= high, "%s: %s is not between %s and %s" % [about, a, low, high])
