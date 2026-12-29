class_name RoomSet
extends Node3D
## The inside of the school: dormitory, corridor, the door with the sheet, the coach's kitchen, the bus. The walls and their light are one
## picture for each hour, made by look/make/world/rooms.py. Outside the windows stands the same country as around the ground.

## which pictures there are, how the people in it are lit from the side of the eye, and whether one sees the country through a window
const ALL := {
	"dorm": {"hours": ["night", "dusk"], "out": 0.0, "bright": 2.2},
	"corridor": {"hours": ["night", "dusk"], "out": 1.0, "bright": 1.7},
	"kitchen": {"hours": ["night"], "out": 0.0},
	"bus": {"hours": ["morning", "dusk"], "out": 1.0},
	"door": {"hours": ["day"], "out": 0.0, "bright": 2.3},
}

static var _gain := {}                    # how much brighter each picture is than the room: see develop() in rooms.py
var what := ""
var wall: ShaderMaterial
var _view: Node3D
var _t := 0.0


func build(name_: String) -> RoomSet:
	what = name_
	wall = ShaderMaterial.new()
	wall.shader = load("res://look/shaders/room.gdshader")
	wall.set_shader_parameter("outside", float(name_ == "door"))
	var path := "res://look/baked/room_%s.res" % what
	if ResourceLoader.exists(path):
		var m := MeshInstance3D.new()
		m.mesh = load(path)
		m.material_override = wall
		m.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
		add_child(m)
	if float(ALL[what].out) > 0.0:
		_view = GroundSet.country("school")
		add_child(_view)
	set_process(what == "bus")
	if what == "bus":
		_road()
	return self


## What one sees below the hills from a window: the edge of the road, and the grass behind it, going by.
var _ways: Array[MeshInstance3D] = []


func _road() -> void:
	for q: Array in [[Vector2(170, 170), -1.32, Vector3(0.33, 0.42, 0.17), 6.0, 0.25, 0.42], [Vector2(5.6, 170), -1.28, Vector3(0.44, 0.39, 0.32), 9.0, 0.25, 0.7]]:
		var m := MeshInstance3D.new()
		var p := PlaneMesh.new()
		p.size = q[0]
		m.mesh = p
		var mat := Looks.shader("plain")
		mat.set_shader_parameter("colour", q[2])
		mat.set_shader_parameter("layer", q[3])
		mat.set_shader_parameter("grain_size", Vector2.ONE * float(q[4]))
		mat.set_shader_parameter("grain", q[5])
		mat.set_shader_parameter("gloss", 0.0)
		m.material_override = mat
		m.position.y = q[1]
		m.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
		add_child(m)
		_ways.append(m)


func set_hour(hour: String) -> void:
	var all: Array = ALL[what].hours
	var one: String = hour if all.has(hour) else all[0]
	var path := "res://look/baked/room_%s_%s.webp" % [what, one]
	if ResourceLoader.exists(path):
		wall.set_shader_parameter("picture", load(path))
	wall.set_shader_parameter("bounce", 0.049 if what == "dorm" and one == "night" else 0.0)
	if _gain.is_empty():
		_gain = JSON.parse_string(FileAccess.get_file_as_string("res://look/baked/rooms.json"))
	wall.set_shader_parameter("bright", float(ALL[what].get("bright", 1.0)) / float(_gain.get("%s_%s" % [what, one], 1.0)))


## The bus drives: the hills go by, and now and then the road has a hole.
func _process(dt: float) -> void:
	if not is_visible_in_tree() or _view == null:
		return
	_t += dt
	for m in _ways:
		m.position.z = fmod(_t * 7.5, 4.0)               # the pattern on it is as long as that
	_view.rotation.y = 0.9 + _t * 0.022
	_view.position.y = -0.8 + 0.25 * sin(_t * 3.1) * sin(_t * 0.7)
