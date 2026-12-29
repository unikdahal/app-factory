class_name Looks
## Colours and shared materials. Each one is made once.

const SUN := Color("#FFC46B")
const DUST := Color("#E8B98A")
const BRICK := Color("#B5563C")
const SHADOW := Color("#4B4E7A")
const WOOD := Color("#E9C58D")
const CHALK := Color("#F6F0E2")
const NIGHT := Color("#141A33")
## The colour of the player's team. Nothing else may use it.
const TEAM := Color("#0FA3A3")

const SKINS := [Color("#C98B5E"), Color("#B27448"), Color("#9A6240"), Color("#D8A074"), Color("#A66C46")]

static var _shadow: ShaderMaterial

## On which ground everybody stands: its map from above, half its width in metres, and whether the lamps of the street are there.
static var map_far := "res://look/baked/ground_far.png"
static var map_near := "res://look/baked/ground_near.png"
static var map_half := 48.0
static var lamps := 1.0
static var _all: Array[WeakRef] = []


## Another place: everything that asks the ground for light and shade asks the new one from now on.
static func stand_on(name_: String) -> void:
	var street := name_ == "street"
	map_far = "res://look/baked/ground_far.png" if street else "res://look/baked/ground_%s_far.png" % name_
	map_near = "res://look/baked/ground_near.png" if street else "res://look/baked/ground_%s_near.png" % name_
	if name_ == "room":
		map_near = map_far                    # no sun comes in
	map_half = 48.0 if street else 64.0
	lamps = 1.0 if street else 0.0
	var alive: Array[WeakRef] = []
	for w in _all:
		var m := w.get_ref() as ShaderMaterial
		if m != null:
			_place(m)
			alive.append(w)
	_all = alive
	if _shadow != null:
		_shadow.shader = load("res://look/shaders/%s.gdshader" % ("ground_shadow" if street else "no_shadow" if name_ == "room" else "turf_shadow"))
		dress(_shadow)


static func _place(m: ShaderMaterial) -> void:
	m.set_shader_parameter("ground_far", load(map_far))
	m.set_shader_parameter("ground_near", load(map_near))
	m.set_shader_parameter("map_half", map_half)
	m.set_shader_parameter("lamps_on", lamps)


static func dress(m: ShaderMaterial) -> void:
	_place(m)
	_all.append(weakref(m))
	if m.shader != null and m.shader.resource_path.contains("turf"):
		m.set_shader_parameter("turf", load("res://look/baked/turf.webp"))
		m.set_shader_parameter("turf_n", load("res://look/baked/turf_n.webp"))
	m.set_shader_parameter("photos", load("res://look/baked/photos.webp"))
	m.set_shader_parameter("relief", load("res://look/baked/relief.webp"))


static func shader(name: String) -> ShaderMaterial:
	var m := ShaderMaterial.new()
	m.shader = load("res://look/shaders/%s.gdshader" % name)
	dress(m)
	if name == "street":
		m.set_shader_parameter("leaves", load("res://look/baked/leaves.webp"))
		m.set_shader_parameter("sunlight", load("res://look/baked/street_light.webp"))
	return m


static var _contact: ShaderMaterial


static func contact() -> ShaderMaterial:
	if _contact == null:
		_contact = ShaderMaterial.new()
		_contact.shader = load("res://look/shaders/contact.gdshader")
	return _contact


static func shadow_material() -> ShaderMaterial:
	if _shadow == null:
		_shadow = shader("ground_shadow" if lamps > 0.5 else "turf_shadow")
	return _shadow


