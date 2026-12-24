extends SceneTree
## In every picture of every talk the face of the one who speaks can be seen: no wall, awning or branch stands before it.
## godot --headless --fixed-fps 30 --path . -s tests/sight.gd -- what=life

var main: Node
var street: Array[TriangleMesh] = []
var bad := {}
var lines := 0


func _initialize() -> void:
	Store.folder = "user://sight_test_"
	Store.data = {"balls": 0}
	Clock.fixed = true
	Clock.now = 1000.0
	Clock.step = 1.0 / 30.0
	run.call_deferred()


func run() -> void:
	main = load("res://main.tscn").instantiate()
	root.add_child(main)
	await process_frame
	for f in DirAccess.get_files_at("res://look/baked"):
		if f.begins_with("street") and f.ends_with(".res"):
			street.append((load("res://look/baked/" + f) as Mesh).generate_triangle_mesh())
	for id: String in Career.book().scenes:
		for option in 3:
			main.tell(id, func() -> void: pass)
			var chose := false
			for k in 90:
				if not main.story.visible:
					break
				for i in 12:
					Clock.now += 1000.0 / 30.0
					await process_frame
					if i % 11 == 0:
						_look_at(id)
				if main.story._wait_choice:
					var l: Dictionary = main.story._lines[main.story._at]
					chose = chose or option < l.options.size()
					main.story._choose(l.options[mini(option, l.options.size() - 1)])
				else:
					main.story._shown = 1000.0
					main.story._next()
			main.story.visible = false
			if not chose:
				break
	for k: String in bad:
		print("HIDDEN ", k, "  ", bad[k])
	print("SIGHT ", lines, " pictures, ", bad.size(), " places hidden")
	quit(1 if bad.size() > 0 else 0)


func _look_at(id: String) -> void:
	var st: Stage = main.stage
	if not st.on or st._shot < 1 or not st.actors.has(st.talker):
		return
	lines += 1
	var from: Vector3 = main.over.cam.global_position
	var nose := st._nose(st.talker)
	var seen := 0
	var hit := Vector3()
	var side := (nose - from).cross(Vector3.UP).normalized()
	var points := [Vector3(), Vector3(0, 0.07, 0), Vector3(0, -0.06, 0), side * 0.05, side * -0.05]
	for p: Vector3 in points:
		var free := true
		for m in street:
			var r := m.intersect_segment(from, nose + p)
			if not r.is_empty():
				free = false
				hit = r.position
				break
		if free:
			seen += 1
	if seen < points.size():
		var key := "%s %s at %s" % [st.place, st.talker, (hit * 4.0).round() / 4.0]
		bad[key] = "%s, shot %d, %d of %d points seen, eye %s nose %s" % [id, st._shot, seen, points.size(), from.snapped(Vector3.ONE * 0.01), nose.snapped(Vector3.ONE * 0.01)]
