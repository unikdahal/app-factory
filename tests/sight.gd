extends SceneTree
## In every picture of every talk the face of the one who speaks can be seen: no wall, awning or branch stands before it.
## godot --headless --fixed-fps 30 --path . -s tests/sight.gd -- what=life

var main: Node
var street: Array[TriangleMesh] = []
var bad := {}
var lines := 0


func _initialize() -> void:
	Store.folder = "user://sight_test_"
	var a := OS.get_cmdline_user_args()
	Store.data = {"balls": 0}
	Clock.fixed = true
	Clock.now = 1000.0
	Clock.step = 1.0 / 30.0
	run.call_deferred()


func run() -> void:
	main = load("res://main.tscn").instantiate()
	root.add_child(main)
	await process_frame
	# main reads what is saved. So what the test needs comes after it.
	Store.data = {"balls": 0, "chapter": 0} if not "chapter=2" in OS.get_cmdline_user_args() else {"balls": 400, "story": Career.STORY, "lesson": true, "seen": Career.book_of(0).scenes.keys(), "chapter": 1, "marks": {} if "rafi" in OS.get_cmdline_user_args() else {"took_bablu": 1}}
	for f in DirAccess.get_files_at("res://look/baked"):
		if f.begins_with("street") and f.ends_with(".res"):
			street.append((load("res://look/baked/" + f) as Mesh).generate_triangle_mesh())
	var only := ""
	for q in OS.get_cmdline_user_args():
		if q.begins_with("only="):
			only = q.trim_prefix("only=")
	for id: String in Career.book().scenes:
		if only != "" and not id in only.split(","):
			continue
		for option in 3:
			Career.turn_to(1 if "chapter=2" in OS.get_cmdline_user_args() else 0)       # the last scene of a chapter turns the page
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


var _rooms := {}


## What can stand in the way there: the houses of the street, or the walls and beds of a room.
func _walls() -> Array[TriangleMesh]:
	var w := Stage.world_of(main.stage.place)
	if w == "street":
		return street
	if not _rooms.has(w):
		var out: Array[TriangleMesh] = []
		if w.begins_with("room:"):
			out.append((load("res://look/baked/room_%s.res" % w.trim_prefix("room:")) as Mesh).generate_triangle_mesh())
		_rooms[w] = out
	return _rooms[w]


func _look_at(id: String) -> void:
	var st: Stage = main.stage
	if not st.on or main.story.insert.visible:
		return
	if st._aim == "":
		_whole_place(id)
	# Nobody stands there twice.
	var here := {}
	for r: Rig in root.find_children("*", "Rig", true, false):
		if r.is_visible_in_tree() and r.get_viewport() == root:
			if here.has(r.who):
				bad["%s: %s is there twice" % [id, r.who]] = int(bad.get("%s: %s is there twice" % [id, r.who], 0)) + 1
			here[r.who] = true
	if st._shot < 1 or not st.actors.has(st.talker):
		return
	lines += 1
	var from: Vector3 = main.over.cam.global_position
	var who := st._aim if st._aim != "" else st.talker         # for a moment it can be the one who listens
	var nose := st._nose(who)
	var seen := 0
	var hit := Vector3()
	var side := (nose - from).cross(Vector3.UP).normalized()
	var points := [Vector3(), Vector3(0, 0.07, 0), Vector3(0, -0.06, 0), side * 0.05, side * -0.05]
	for p: Vector3 in points:
		var free := true
		for m in _walls():
			var r := m.intersect_segment(from, nose + p)
			if not r.is_empty():
				free = false
				hit = r.position
				break
		for b: String in st._slots:
			if b == who or not free or not st.actors[b].visible:
				continue
			var f := st._face_of(b)
			var q := Geometry3D.get_closest_point_to_segment(f, from, nose + p)
			if q.distance_to(nose + p) > 0.05 and Vector2(q.x - f.x, q.z - f.z).length() < 0.15 and absf(q.y - f.y) < 0.19:
				free = false
				hit = f
		if free:
			seen += 1
	if seen < points.size():
		var key := "%s %s at %s" % [st.place, who, (hit * 4.0).round() / 4.0]
		bad[key] = "%s, shot %d, %d of %d points seen, eye %s nose %s" % [id, st._shot, seen, points.size(), from.snapped(Vector3.ONE * 0.01), nose.snapped(Vector3.ONE * 0.01)]


## Pictures of the whole place: every face is in the picture, above the text, and nothing and nobody stands before it.
func _whole_place(id: String) -> void:
	var st: Stage = main.stage
	var cam: Camera3D = main.over.cam
	var from := cam.global_position
	var screen := cam.get_viewport().get_visible_rect().size
	lines += 1
	for a: String in st._slots:
		if not st.actors[a].visible or st.near_ and not a in st.shows:          # a picture of two hands or of a goat has no other faces to show
			continue
		var nose := st._nose(a)
		var why := ""
		for m in _walls():
			var r := m.intersect_segment(from, nose)
			if not r.is_empty():
				why = "something at %s" % [((r.position as Vector3) * 4.0).round() / 4.0]
				break
		for b: String in st._slots:
			if b == a or not st.actors[b].visible or why != "":
				continue
			var f := st._face_of(b)
			var q := Geometry3D.get_closest_point_to_segment(f, from, nose)
			if q.distance_to(nose) > 0.2 and Vector2(q.x - f.x, q.z - f.z).length() < 0.15 and absf(q.y - f.y) < 0.17:
				why = "the head of " + b
		var p := cam.unproject_position(nose) / screen
		if why == "" and (p.x < 0.08 or p.x > 0.92 or p.y < 0.06 or p.y > 0.76):
			why = "out of the picture %.2f %.2f" % [p.x, p.y]
		if why != "":
			bad["%s wide: %s behind %s" % [st.place, a, why]] = "%s, line %d, shot %d, eye %s nose %s" % [id, main.story._at, st._shot, from.snapped(Vector3.ONE * 0.01), nose.snapped(Vector3.ONE * 0.01)]
