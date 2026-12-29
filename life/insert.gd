class_name Insert
extends Control
## A thing shown from near during a scene. One sees it with the hero's own eyes: his own hands hold it, the light is the light of the
## scene, and a finger turns it. The two dreams are pictures.

## Whole pictures. The two dreams, and what one sees or feels in chapter 2 and cannot hold in the hand.
const PICTURES := ["dream", "dream_bat", "zero", "kite", "roofwave", "sky", "run1", "run2", "sticks", "sticks2", "flat", "bruise"]

var what := ""
var turned := false                      # somebody has turned it with a finger
var _t := 0.0
var _photo: Texture2D
var _box_: SubViewportContainer
var _view: SubViewport
var _cam: Camera3D
var _me: Rig
var _thing: Node3D
var _parts := {}
var _yaw := 0.0
var _tilt := 0.0
var _down := false


func _ready() -> void:
	mouse_filter = MOUSE_FILTER_IGNORE
	visible = false


func open(name_: String) -> void:
	what = name_
	_t = 0.0
	_yaw = 0.0
	_tilt = 0.0
	_down = false
	visible = true
	var dream := what in PICTURES
	if dream:
		var path := "res://look/story/%s.jpg" % what
		_photo = load(path) if ResourceLoader.exists(path) else load("res://look/story/dream.jpg")
	else:
		_build()
		_show()
	if _box_ != null:
		_box_.visible = not dream
		_view.render_target_update_mode = SubViewport.UPDATE_DISABLED if dream else SubViewport.UPDATE_WHEN_VISIBLE


func _build() -> void:
	if _box_ != null:
		return
	_box_ = SubViewportContainer.new()
	_box_.stretch = true
	_box_.mouse_filter = MOUSE_FILTER_IGNORE
	_box_.set_anchors_and_offsets_preset(PRESET_FULL_RECT)
	_view = SubViewport.new()
	_view.own_world_3d = true
	_view.transparent_bg = true
	_view.msaa_3d = Viewport.MSAA_4X
	_box_.add_child(_view)
	add_child(_box_)
	_cam = Camera3D.new()
	_cam.near = 0.09
	_cam.fov = 40.0
	_view.add_child(_cam)
	_me = Cast.make("you", false, true)
	_view.add_child(_me)


## The things, each made once.
func _show() -> void:
	for k: String in _parts:
		(_parts[k] as Node3D).visible = false
	if not _parts.has(what):
		var n := Node3D.new()
		_view.add_child(n)
		_parts[what] = n
		match what:
			"bat":
				_put(n, Things.bat(Color("#B48C57"), Color("#3E3557"), Color("#D9CDBE"), 1.0, "", "letters"), Things.material())
			"photo": _sheet(n, "photo", 0.150, 0.10, 0.10)
			"ticket":
				_sheet(n, "ticket0", 0.150, 0.16, 0.03).transform = Transform3D(Basis(Vector3(0, 0, 1), 0.10), Vector3(-0.006, 0.040, 0.0))
				_sheet(n, "ticket1", 0.150, 0.12, 0.03).transform = Transform3D(Basis(Vector3(0, 0, 1), -0.07), Vector3(0.008, -0.026, 0.010))
			"letters":
				var lie := Basis(Vector3.RIGHT, 0.95).scaled(Vector3.ONE * 1.15)
				_put(n, Things.letters(), Things.material()).transform = Transform3D(lie, Vector3())
				# The writing lies on the uppermost one, under the string.
				_sheet(n, "rana", 0.166, 0.0, 0.0).transform = Transform3D(lie * Basis(Vector3.UP, sin(5 * 2.3) * 0.07) * Basis(Vector3.RIGHT, -PI * 0.5), lie * Vector3(0, 0.0178, 0))
			"letter12": _sheet(n, "letter12", 0.175, 0.08, 0.03)
			"shirt", "shirt14": _sheet(n, what, 0.52, 0.05, 0.0, 1.0 if what == "shirt" else 0.5)
			"page16", "page0", "page301": _sheet(n, what, 0.165, 0.05, 0.02)
			"boxes301", "eleven", "good": _sheet(n, what, 0.150, 0.10, 0.02)
			"busstop": _sheet(n, what, 0.175, 0.10, 0.02)
			"list30": _sheet(n, what, 0.165, 0.05, 0.02)
			"bottle14":
				var b := _put(n, Props.thing("bottle"), Props.material("bottle"))
				b.rotation.y = 0.0
				var l := _sheet(n, "label14", 0.050, 1.9, 0.02)
				l.position = Vector3(0, -0.008, 0.0365)
			"timer", "timer2": _put(n, _hourglass(), Props.material("bottle"))
			"board98": _sheet(n, what, 0.60, 0.0, 0.01)
			"sheet16", "sheet10", "sheet11", "sheet7", "sheet_gone", "sheet3", "sheet2", "sheet_ink":
				_door(n)
				_sheet(n, what, 0.27, 0.012, 0.01).position.z = 0.012
			"window": _window(n)
			"trunk", "trunk_open":
				var m := Looks.shader("street")
				var box := _put(n, load("res://look/baked/%s_0.res" % what), m)
				if what == "trunk_open":
					# He sits on the last step beside it, with his arms on his knees, and does not look up.
					box.position = Vector3(-0.42, 0, 0.16)
					var v := PackedVector3Array()
					var no := PackedVector3Array()
					var c := PackedColorArray()
					for i in 5:
						Things._box(Vector3(-1.5, -0.02, -0.92 - 0.30 * i), Vector3(1.6, 0.20 + 0.20 * i, -0.60 - 0.30 * i), Color("#4A4642"), Color("#5A5550"), v, no, c)
					Things._box(Vector3(-2.6, -0.05, -2.6), Vector3(2.6, -0.02, 2.2), Color("#3E3934"), Color("#45403A"), v, no, c)
					Things._box(Vector3(-2.6, -0.02, -2.5), Vector3(2.6, 3.0, -2.12), Color("#4C4F4E"), Color("#4C4F4E"), v, no, c)
					var stone := Things.material()
					stone.set_shader_parameter("layer", 7.0)
					stone.set_shader_parameter("grain_size", Vector2(0.9, 0.9))
					stone.set_shader_parameter("gloss", 0.0)
					_put(n, Things._mesh(v, no, c), stone)
					var papa := Cast.make("father", false, true)
					n.add_child(papa)
					papa.position = Vector3(0.40, 0.17, -0.62)
					papa.rotation.y = -0.30
					n.set_meta("papa", papa)
	_thing = _parts[what]
	_thing.visible = true
	_me.visible = not _alone()
	_me.material.set_shader_parameter("tone", Vector3(0.84, 0.83, 0.82))


## What hangs or stands there. Nobody holds it.
func _alone() -> bool:
	return what in ["window", "trunk", "trunk_open", "board98", "timer", "timer2"] or what.begins_with("sheet")


## The door of the changing room: green planks, a brass nail, and the marks of all the sheets before this one.
func _door(to: Node3D) -> void:
	var v := PackedVector3Array()
	var n := PackedVector3Array()
	var c := PackedColorArray()
	var green := Color("#2E4F40")
	for i in 5:
		Things._box(Vector3(-0.50 + 0.20 * i, -0.62, -0.03), Vector3(-0.303 + 0.20 * i, 0.62, 0.0), green * (0.94 + 0.05 * (i % 2)), green, v, n, c)
	Things._box(Vector3(-0.50, 0.30, 0.0), Vector3(0.50, 0.40, 0.012), green * 0.9, green, v, n, c)
	Things._box(Vector3(-0.50, -0.42, 0.0), Vector3(0.50, -0.32, 0.012), green * 0.9, green, v, n, c)
	_put(to, Things._mesh(v, n, c), Things.material())
	var clay := Props.Clay.new()
	for x: Array in [[-0.004, 0.168, 1.0], [0.052, 0.182, 0.5], [-0.066, 0.176, 0.5], [0.020, 0.190, 0.4]]:
		clay.egg(Vector3(x[0], x[1], 0.018 if x[2] == 1.0 else 0.0), Vector3(0.0075, 0.0075, 0.0045) * float(x[2]), Color("#C99A3A") if x[2] == 1.0 else Color("#1A2A22"), Basis(), Color(0, 0, 0, 0), 14)
	_put(to, clay.done(), Props.material("bowl"))


static func _hourglass() -> ArrayMesh:
	var m := Props.Clay.new()
	var wood := Color("#7A5030")
	for y: float in [-0.066, 0.060]:
		m.rod(Vector3(0, y, 0), Vector3(0, y + 0.007, 0), 0.036, 0.036, wood, 30)
	for i in 3:
		var a := i * TAU / 3.0 + 0.4
		m.rod(Vector3(cos(a) * 0.031, -0.06, sin(a) * 0.031), Vector3(cos(a) * 0.031, 0.06, sin(a) * 0.031), 0.0026, 0.0026, wood * 1.2, 10)
	# The sand lies below; above only a few grains are left on the glass.
	m.egg(Vector3(0, -0.040, 0), Vector3(0.0215, 0.017, 0.0215), Color("#D2A65C"), Basis(), Color("#C39448"), 22)
	m.egg(Vector3(0, -0.029, 0), Vector3(0.0150, 0.015, 0.0150), Color("#DDB56C"), Basis(), Color("#D2A65C"), 18)
	for s: float in [-1.0, 1.0]:
		for k in 9:                                                 # the glass, as rings of light
			var u := k / 8.0
			var r := 0.0032 + 0.0225 * pow(sin(u * PI * 0.5), 0.8)
			var y := s * 0.058 * u
			for i in 22:
				var a := TAU * i / 22.0
				var b := TAU * (i + 1) / 22.0
				m.rod(Vector3(cos(a) * r, y, sin(a) * r), Vector3(cos(b) * r, y, sin(b) * r), 0.00045, 0.00045, Color("#DCE8E8"), 4, false)
	return m.done()


func _put(to: Node3D, mesh: Mesh, m: Material) -> MeshInstance3D:
	var i := MeshInstance3D.new()
	i.mesh = mesh
	i.material_override = m
	to.add_child(i)
	return i


## A real sheet with the drawing on it. `wide` in metres.
func _sheet(to: Node3D, art: String, wide: float, bend: float, shine: float, wave := 0.0) -> MeshInstance3D:
	var s: Vector2 = PaperArt.SIZE[art]
	var page := SubViewport.new()
	page.size = Vector2i(768, roundi(768.0 * s.y / s.x))
	page.transparent_bg = true
	page.render_target_update_mode = SubViewport.UPDATE_ONCE
	var p := PaperArt.new()
	p.what = art
	if art == "photo" and ResourceLoader.exists("res://look/story/photo.jpg"):
		p.photo = load("res://look/story/photo.jpg")
	p.size = page.size
	page.add_child(p)
	add_child(page)
	var q := PlaneMesh.new()
	q.orientation = PlaneMesh.FACE_Z
	q.size = Vector2(wide, wide * s.y / s.x)
	q.subdivide_width = 14
	q.subdivide_depth = 14
	var m := ShaderMaterial.new()
	m.shader = load("res://look/shaders/paper.gdshader")
	m.set_shader_parameter("print", page.get_texture())
	m.set_shader_parameter("bend", bend)
	m.set_shader_parameter("shine", shine)
	m.set_shader_parameter("wave", wave)
	return _put(to, q, m)


## A window of coloured glass with one pane broken: a deep frame, thin panes, and splinters that still stand in it.
func _window(to: Node3D) -> void:
	var v := PackedVector3Array()
	var n := PackedVector3Array()
	var c := PackedColorArray()
	var wood := Color("#7A5036")
	for x: float in [-0.28, 0.0, 0.28]:
		Things._box(Vector3(x - 0.020, -0.40, -0.04), Vector3(x + 0.020, 0.40, 0.03), wood, wood.lightened(0.1), v, n, c)
	for y: float in [-0.40, -0.133, 0.133, 0.40]:
		Things._box(Vector3(-0.30, y - 0.018, -0.045), Vector3(0.30, y + 0.018, 0.026), wood.darkened(0.08), wood, v, n, c)
	Things._box(Vector3(-0.36, 0.40, -0.05), Vector3(0.36, 0.47, 0.055), wood.lightened(0.06), wood.lightened(0.16), v, n, c)   # lintel and sill
	Things._box(Vector3(-0.38, -0.47, -0.05), Vector3(0.38, -0.405, 0.085), wood, wood.lightened(0.14), v, n, c)
	var clay := Color("#B98A5E")
	Things._box(Vector3(-1.3, -1.6, -0.12), Vector3(-0.30, 1.6, -0.035), clay, clay, v, n, c)
	Things._box(Vector3(0.30, -1.6, -0.12), Vector3(1.3, 1.6, -0.035), clay, clay, v, n, c)
	Things._box(Vector3(-0.30, 0.42, -0.12), Vector3(0.30, 1.6, -0.035), clay, clay, v, n, c)
	Things._box(Vector3(-0.30, -1.6, -0.12), Vector3(0.30, -0.42, -0.035), clay, clay, v, n, c)
	var gv := PackedVector3Array()                 # the glass is a thing of its own: no grain, and light on it
	var gn := PackedVector3Array()
	var gc := PackedColorArray()
	var hv := PackedVector3Array()
	var hn := PackedVector3Array()
	var hc := PackedColorArray()
	var cols := [Color("#C2412E"), Color("#E0A72E"), Color("#2F7D78"), Color("#34538F"), Color("#D9774A"), Color("#5E8C4A")]
	for x in 2:
		for y in 3:
			var a := Vector2(-0.26 + x * 0.28, 0.151 - y * 0.2665)
			var r := Rect2(a, Vector2(0.24, 0.231))
			var col: Color = cols[x * 3 + y]
			if x == 1 and y == 1:
				# The hole: a dark room behind it, and glass that points to the middle.
				Things._box(Vector3(r.position.x - 0.03, r.position.y - 0.03, -0.12), Vector3(r.end.x + 0.03, r.end.y + 0.03, -0.11), Color("#0B0E16"), Color("#0B0E16"), v, n, c)
				var o := r.get_center() + Vector2(0.02, 0.01)
				for i in 13:
					var u := TAU * i / 13.0 + 0.2 + 0.10 * sin(i * 5.3)
					var w := u + 0.46 + 0.10 * sin(i * 3.0)
					var one := o + Vector2(cos(u), sin(u)) * 0.30
					var two := o + Vector2(cos(w), sin(w)) * 0.30
					one = one.clamp(r.position, r.end)
					two = two.clamp(r.position, r.end)
					var tip := o + Vector2(cos((u + w) * 0.5), sin((u + w) * 0.5)) * (0.040 + 0.035 * absf(sin(i * 2.7)))
					for p: Vector2 in [one, two, tip, one, tip, two]:
						hv.append(Vector3(p.x, p.y, 0.002 + 0.006 * sin(i * 1.9)))
						hn.append(Vector3(0.25 * sin(i * 1.3), 0.25 * cos(i * 2.1), 1.0).normalized())
						hc.append(col.lightened(0.10 + 0.25 * absf(sin(i * 4.1))))
				continue
			Things._box(Vector3(r.position.x, r.position.y, -0.006), Vector3(r.end.x, r.end.y, 0.0), col, col.lightened(0.3), gv, gn, gc)
	_put(to, Things._mesh(v, n, c), Things.material())
	for part: Array in [[gv, gn, gc, 0.0], [hv, hn, hc, 1.0]]:
		var glass := ShaderMaterial.new()
		glass.shader = load("res://look/shaders/glass.gdshader")
		glass.set_shader_parameter("broken", part[3])
		_put(to, Things._mesh(part[0], part[1], part[2]), glass)


func _process(dt: float) -> void:
	if not visible:
		return
	_t += dt
	queue_redraw()
	if what in PICTURES or _thing == null:
		return
	if not _down:
		_yaw = lerpf(_yaw, 0.0, 1.0 - exp(-dt * 1.4))
		_tilt = lerpf(_tilt, 0.0, 1.0 - exp(-dt * 1.4))
	_hold(dt)


## Finger over the thing: it turns with the hands.
func turn(by: Vector2) -> void:
	_down = true
	turned = true
	_yaw = clampf(_yaw + by.x * 0.008, -1.1, 1.1)
	_tilt = clampf(_tilt + by.y * 0.006, -0.7, 0.7)


func let_go() -> void:
	_down = false


const WHERE := {"photo": Vector3(0, 1.350, 0.42), "ticket": Vector3(0, 1.350, 0.42), "letter12": Vector3(0, 1.335, 0.43), "letters": Vector3(0, 1.265, 0.42), "shirt": Vector3(0, 1.24, 0.60), "bat": Vector3(0, 1.22, 0.47), "shirt14": Vector3(0, 1.24, 0.60),
	"page16": Vector3(0, 1.330, 0.43), "page0": Vector3(0, 1.330, 0.43), "page301": Vector3(0, 1.330, 0.43), "boxes301": Vector3(0, 1.330, 0.43), "eleven": Vector3(0, 1.335, 0.43), "busstop": Vector3(0, 1.350, 0.42),
	"good": Vector3(0, 1.330, 0.43), "list30": Vector3(0, 1.330, 0.44), "bottle14": Vector3(0, 1.340, 0.40)}
## Half as wide as the picture must be there, and how far below the middle his hands hold it.
const SPANS := {"page16": [0.125, 0.085, 0.074], "page0": [0.125, 0.085, 0.074], "page301": [0.125, 0.085, 0.074], "boxes301": [0.118, 0.080, 0.068], "eleven": [0.118, 0.070, 0.068], "busstop": [0.132, 0.045, 0.080], "good": [0.118, 0.080, 0.068], "list30": [0.125, 0.095, 0.074]}


func _hold(_dt: float) -> void:
	var up := 1.0 - pow(1.0 - clampf(_t / 0.55, 0.0, 1.0), 3.0)
	var sway := Vector3(sin(_t * 0.7) * 0.004, sin(_t * 1.1) * 0.004, 0)
	if what == "window":
		_thing.transform = Transform3D(Basis(Vector3.UP, _yaw + 0.10 * sin(_t * 0.35)) * Basis(Vector3.RIGHT, _tilt), Vector3())
		_cam.fov = 48.0
		_cam.position = Vector3(0.0, -0.12, 1.62 - 0.04 * minf(_t, 6.0))
		_cam.look_at(Vector3(0.015 * minf(_t, 4.0), -0.14, 0))
		return
	if _alone() and not what.begins_with("trunk"):
		# It hangs on the door, or stands on a shelf: the eye comes slowly nearer.
		var small := what.begins_with("timer")
		_thing.transform = Transform3D(Basis(Vector3.UP, _yaw + (0.10 if small else 0.05) * sin(_t * 0.5)) * Basis(Vector3.RIGHT, _tilt) * (Basis(Vector3(0, 0, 1), PI * 0.5) if what == "timer2" else Basis()), Vector3())
		var see := size.x / maxf(size.y, 1.0)
		_cam.fov = 34.0
		var wide_: float = 0.085 if small else 0.33 if what == "board98" else 0.158
		var far := wide_ / (tan(deg_to_rad(17.0)) * see)
		_cam.position = Vector3(0.03 * sin(_t * 0.3), 0.0, far * (1.06 - 0.012 * minf(_t, 6.0)))
		_cam.look_at(Vector3(0, -far * 0.110, 0))
		return
	if what.begins_with("trunk"):
		# It stands on the ground before him, he looks down at it.
		_thing.transform = Transform3D(Basis(Vector3.UP, _yaw - 0.42 + 0.05 * sin(_t * 0.4)), Vector3(0, -0.02, 0))
		_cam.fov = 46.0
		_cam.position = Vector3(0, 1.25 - _tilt * 0.6, 2.35 - 0.06 * minf(_t, 5.0))
		_cam.look_at(Vector3(0, -0.20 if what == "trunk" else -0.02, 0))
		if what == "trunk_open":
			_thing.rotation.y = _yaw + 0.03 * sin(_t * 0.4)
			_cam.position = Vector3(-0.15, 1.42 - _tilt * 0.6, 2.75 - 0.07 * minf(_t, 5.0))
			_cam.look_at(Vector3(0.14, 0.34, -0.35))
			var papa: Rig = _thing.get_meta("papa")
			var q := Moves.sit(0.10 * sin(_t * 0.5))
			q.chest_turn = Vector3(0.52 + 0.015 * sin(_t * 1.3), 0.06, 0.02)
			q.look = Vector3(-0.9, -2.2, 1.4)
			q.hand_l = Vector3(0.10, 0.17, 0.46)
			q.hand_r = Vector3(-0.09, 0.15, 0.47)
			papa.apply(q)
		return
	var at: Vector3 = WHERE[what] + sway + Vector3(0, -0.22 * (1.0 - up), 0)
	var eye := Vector3(0, 1.640, 0.165)
	var to_eye := (eye - at).normalized()
	var b := Basis.looking_at(-to_eye, Vector3.UP) * Basis(Vector3.UP, _yaw) * Basis(Vector3.RIGHT, _tilt)
	var p := Moves.stand(0.0)
	p.fist = 0.30
	match what:
		"bat":
			# The bat lies across both hands, the letters look at him.
			var lie := b * Basis(Vector3(0, 0, 1), 0.16)
			_thing.transform = Transform3D(lie, at - lie * Vector3(0, -0.52, 0))
			for side in 2:
				var s := -1.0 if side == 0 else 1.0
				var q := at + b.x * 0.098 * s - b.y * (0.13 + 0.05 * side) - b.z * 0.052
				_hand(p, side, q, (b.y * 0.72 - b.x * 0.62 * s), b.x * s * 0.6 + b.y * 0.2 + b.z * 0.4)
		"letters":
			_thing.transform = Transform3D(b, at)
			for side in 2:
				var s := -1.0 if side == 0 else 1.0
				_hand(p, side, at + b.x * 0.105 * s - b.y * 0.060 - b.z * 0.045, b.y * 0.55 - b.x * 0.62 * s + b.z * 0.10, b.x * s * 0.5 + b.z * 0.6)
		"bottle14":
			_thing.transform = Transform3D(b.scaled(Vector3.ONE * 1.25), at)
			_hand(p, 1, at - b.x * 0.062 - b.y * 0.080 - b.z * 0.045, b.y * 0.55 + b.x * 0.75, b.y)
			_hand(p, 0, at + b.x * 0.058 - b.y * 0.120 - b.z * 0.050, b.y * 0.50 - b.x * 0.75, b.y)
			p.fist = 0.55
		"shirt", "shirt14":
			_thing.transform = Transform3D(b, at)
			for side in 2:
				var s := -1.0 if side == 0 else 1.0
				_hand(p, side, at + b.x * 0.150 * s + b.y * 0.150 - b.z * 0.055, b.y * 0.55 - b.x * 0.30 * s + b.z * 0.35, b.x * s * 0.3 + b.z * 0.7)
			p.fist = 0.75
		_:
			_thing.transform = Transform3D(b, at)
			var half: float = SPANS[what][2] if SPANS.has(what) else {"photo": 0.066, "ticket": 0.068, "letter12": 0.080}[what]
			var low: float = SPANS[what][1] if SPANS.has(what) else {"photo": 0.070, "ticket": 0.062, "letter12": 0.040}[what]
			for side in 2:
				var s := -1.0 if side == 0 else 1.0
				# Fingers behind the sheet, the thumb before it.
				_hand(p, side, at + b.x * (half + 0.052) * s - b.y * (low + 0.074) - b.z * 0.044, b.y * 0.86 - b.x * 0.42 * s, b.x * s * 0.75 + b.z * 0.45 + b.y * 0.2)
			p.fist = 0.22
	p.look = at
	_me.apply_now(p)
	_me.skeleton.set_bone_pose_scale(4, Vector3.ONE * 0.001)          # he looks out of his own head
	_cam.position = eye
	var w := size.x / maxf(size.y, 1.0)
	_cam.fov = clampf(rad_to_deg(2.0 * atan((SPANS[what][0] if SPANS.has(what) else {"bat": 0.155, "shirt": 0.33, "shirt14": 0.33, "photo": 0.125, "letters": 0.150, "bottle14": 0.140}.get(what, 0.125)) / at.distance_to(eye) / w)), 24.0, 74.0)
	# The thing stands a little above the middle: the words are below.
	_cam.look_at(at - b.y * {"bat": 0.085, "shirt": 0.16, "shirt14": 0.16, "photo": 0.075, "letters": 0.07}.get(what, 0.07))


func _hand(p: Pose, side: int, at: Vector3, way: Vector3, thumb: Vector3) -> void:
	var k := "_l" if side == 0 else "_r"
	p.set("hand" + k, at)
	p.set("point" + k, way.normalized())
	p.set("grip" + k, thumb.normalized())
	p.set("elbow" + k, Vector3(0.75 if side == 0 else -0.75, -0.95, -0.25))


func _draw() -> void:
	if what in PICTURES:
		# The whole picture, slowly coming nearer.
		var s := _photo.get_size()
		var z := maxf(size.x / s.x, size.y / s.y) * (1.02 + (0.012 if what == "dream" else 0.022) * minf(_t, 9.0))
		draw_texture_rect(_photo, Rect2((size - s * z) * Vector2(0.5, 0.62), s * z), false)
		# Darker below, where the words stand.
		var low := size.y * 0.52
		draw_polygon(PackedVector2Array([Vector2(0, low), Vector2(size.x, low), Vector2(size.x, size.y * 0.80), Vector2(0, size.y * 0.80)]), PackedColorArray([Color(0, 0.02, 0.05, 0), Color(0, 0.02, 0.05, 0), Color(0, 0.02, 0.05, 0.62), Color(0, 0.02, 0.05, 0.62)]))
		draw_rect(Rect2(0, size.y * 0.80, size.x, size.y * 0.20), Color(0, 0.02, 0.05, 0.62))
		return
	draw_rect(Rect2(Vector2(), size), Color(0.02, 0.03, 0.07, 0.66 * clampf(_t / 0.35, 0.0, 1.0)))
