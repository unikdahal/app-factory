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

static func dress(m: ShaderMaterial) -> void:
	m.set_shader_parameter("ground_far", load("res://look/baked/ground_far.png"))
	m.set_shader_parameter("ground_near", load("res://look/baked/ground_near.png"))
	m.set_shader_parameter("surfaces", load("res://look/baked/surfaces.png"))


static func shader(name: String) -> ShaderMaterial:
	var m := ShaderMaterial.new()
	m.shader = load("res://look/shaders/%s.gdshader" % name)
	dress(m)
	if name == "street":
		m.set_shader_parameter("leaves", load("res://look/baked/leaves.png"))
	return m


static var _contact: ShaderMaterial


static func contact() -> ShaderMaterial:
	if _contact == null:
		_contact = ShaderMaterial.new()
		_contact.shader = load("res://look/shaders/contact.gdshader")
	return _contact


static func shadow_material() -> ShaderMaterial:
	if _shadow == null:
		_shadow = shader("ground_shadow")
	return _shadow


## Skin, shirt, trousers, shoes, hair, trim, sole, gear.
static func wear(skin: int, shirt: Color, pants: Color, shoe := Color("#EFE6D6"), hair := Color("#2B2030"), trim := Color("#B5563C")) -> Array:
	return [SKINS[skin], shirt, pants, shoe, hair, trim, Color("#6B5560"), WOOD]
