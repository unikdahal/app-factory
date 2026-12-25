class_name ThingView
extends SubViewportContainer
## A thing one can take in the hand: real shape, the light of the hour, and a finger turns it. It has a small world of its own.

var turn := 0.0                          # around the upright axis
var tilt := 0.0
var spin := 0.35                         # it goes round by itself, slowly, until a finger takes it
var _held := false
var _view: SubViewport
var _hold: Node3D
var _cam: Camera3D
var _rest := 9.0
var _vel := Vector2()


## `far`: how far the eye is, `mid`: which point of the thing it looks at.
static func make(mesh: Mesh, px: Vector2, far := 1.6, mid := Vector3(), fov := 32.0) -> ThingView:
	var t := ThingView.new()
	t.custom_minimum_size = px
	t.size = px
	t.stretch = true
	t._view = SubViewport.new()
	t._view.own_world_3d = true
	t._view.transparent_bg = true
	t._view.msaa_3d = Viewport.MSAA_4X
	t._view.render_target_update_mode = SubViewport.UPDATE_WHEN_VISIBLE
	t.add_child(t._view)
	t._hold = Node3D.new()
	t._view.add_child(t._hold)
	t._cam = Camera3D.new()
	t._cam.fov = fov
	t._cam.near = 0.02
	t._cam.position = Vector3(0, 0, far)
	t._view.add_child(t._cam)
	if mesh != null:
		t.put(mesh, Things.material(), -mid)
	return t


func put(mesh: Mesh, material: Material, at := Vector3(), basis := Basis()) -> MeshInstance3D:
	var m := MeshInstance3D.new()
	m.mesh = mesh
	m.material_override = material
	m.transform = Transform3D(basis, at)
	_hold.add_child(m)
	return m


func _process(dt: float) -> void:
	if not is_visible_in_tree():
		return
	if not _held:
		_rest += dt
		turn += _vel.x * dt
		tilt += _vel.y * dt
		_vel *= exp(-dt * 4.0)
		tilt = lerpf(tilt, 0.0, 1.0 - exp(-dt * 1.2))
		turn += spin * dt * smoothstep(1.0, 2.5, _rest)
	_hold.basis = Basis(Vector3.RIGHT, clampf(tilt, -0.9, 0.9)) * Basis(Vector3.UP, turn)


func _gui_input(e: InputEvent) -> void:
	if e is InputEventScreenDrag or (e is InputEventMouseMotion and e.button_mask != 0):
		if absf(e.relative.x) > absf(e.relative.y) or _held:
			_held = true
			_rest = 0.0
			turn += e.relative.x * 0.014
			tilt = clampf(tilt + e.relative.y * 0.010, -0.9, 0.9)
			_vel = Vector2(e.relative.x * 0.014, e.relative.y * 0.010) / maxf(get_process_delta_time(), 0.008) * 0.6
			accept_event()
	elif (e is InputEventScreenTouch or e is InputEventMouseButton) and not e.pressed:
		_held = false
