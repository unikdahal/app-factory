class_name Props
## Small things of the story that people hold, or that stand beside them. Each is built once out of a few round and square pieces.
## What is held in one hand has its middle in the hand; what stands somewhere stands on y = 0.

static var _made := {}


class Clay:
	var v := PackedVector3Array()
	var n := PackedVector3Array()
	var c := PackedColorArray()

	func tri(a: Vector3, b: Vector3, d: Vector3, na: Vector3, nb: Vector3, nd: Vector3, col: Color) -> void:
		v.append_array([a, b, d])
		n.append_array([na, nb, nd])
		c.append_array([col, col, col])

	## An egg: `r` its three half sizes.
	func egg(at: Vector3, r: Vector3, col: Color, turn := Basis(), low := Color(0, 0, 0, 0), fine := 20) -> void:
		var under := col if low.a == 0.0 else low
		for i in fine / 2:
			for j in fine:
				var q := []
				for k: Array in [[i, j], [i + 1, j], [i + 1, j + 1], [i, j + 1]]:
					var a := PI * float(k[0]) / (fine / 2)
					var b := TAU * float(k[1]) / fine
					q.append(Vector3(sin(a) * cos(b), cos(a), sin(a) * sin(b)))
				var p := q.map(func(u: Vector3) -> Vector3: return at + turn * (u * r))
				var m := q.map(func(u: Vector3) -> Vector3: return (turn * (u / r)).normalized())
				var co := col.lerp(under, clampf(float(i) / (fine / 2 - 1), 0.0, 1.0))
				tri(p[0], p[2], p[1], m[0], m[2], m[1], co)
				tri(p[0], p[3], p[2], m[0], m[3], m[2], co)

	## A round stick from a to b, r0 thick at a and r1 at b.
	func rod(a: Vector3, b: Vector3, r0: float, r1: float, col: Color, round_ := 16, ends := true) -> void:
		var y := (b - a).normalized()
		var x := (Vector3.RIGHT if absf(y.x) < 0.9 else Vector3.UP).cross(y).normalized()
		var z := x.cross(y)
		for i in round_:
			var u := TAU * i / round_
			var w := TAU * (i + 1) / round_
			var e := x * cos(u) + z * sin(u)
			var f := x * cos(w) + z * sin(w)
			tri(a + e * r0, b + f * r1, b + e * r1, e, f, e, col)
			tri(a + e * r0, a + f * r0, b + f * r1, e, f, f, col)
			if ends:
				tri(b, b + e * r1, b + f * r1, y, y, y, col)
				tri(a, a + f * r0, a + e * r0, -y, -y, -y, col)

	func box(a: Vector3, b: Vector3, col: Color, top: Color, turn := Basis(), at := Vector3()) -> void:
		var from := v.size()
		Things._box(a, b, col, top, v, n, c, turn)
		for i in range(from, v.size()):
			v[i] += at

	func done() -> ArrayMesh:
		return Things._mesh(v, n, c)


## The large things of chapter 2 come from the workshop with their own picture: roller, machine, machine_cover, scooter, crate, balls.
const BIG := ["roller", "machine", "machine_cover", "scooter", "crate", "balls"]


static func big(kind: String) -> MeshInstance3D:
	var i := MeshInstance3D.new()
	var path := "res://look/baked/room_%s.res" % kind
	if ResourceLoader.exists(path):
		i.mesh = load(path)
		var m := Looks.shader("thing")
		m.set_shader_parameter("picture", load("res://look/baked/room_%s_own.webp" % kind))
		m.set_shader_parameter("gloss", 0.02 if kind in ["machine_cover", "roller"] else 0.10)
		i.material_override = m
	i.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	return i


static func thing(kind: String) -> ArrayMesh:
	if not _made.has(kind):
		_made[kind] = _make(kind)
	return _made[kind]


## What each of them is made of: which photograph lies on it, how large, how much of it one sees, how much it shines.
const OF_WOOD := ["door", "broom", "bat", "sewing"]
const OF_CLOTH := ["socks", "bag", "sheet_blue", "cap", "shirt_arm", "mat", "onions", "onion_bag"]
const OF_CARD := ["notebook", "box", "boxes", "book", "letters", "open_letters", "sheet", "paper", "ticket"]
const OF_GLASS := ["empty_glass", "tea", "biscuit_tea", "spoon_tea", "wiped_glass", "water"]
const SHINES := ["receiver", "bottle", "helmet", "torch", "bowl", "bowls", "pan", "lens", "stove"]


static func material(kind: String) -> ShaderMaterial:
	if kind in OF_GLASS:
		return Looks.shader("tumbler")
	if kind == "gloves":
		return Looks.shader("kit")
	var m := Looks.shader("plain")
	if kind in OF_WOOD:
		return m
	if kind in OF_CLOTH:
		m.set_shader_parameter("layer", 4.0)
		m.set_shader_parameter("grain_size", Vector2(6.0, 6.0))
		m.set_shader_parameter("grain", 0.9)
		m.set_shader_parameter("gloss", 0.02)
	elif kind in OF_CARD:
		m.set_shader_parameter("layer", 9.0)
		m.set_shader_parameter("grain", 0.0)
		m.set_shader_parameter("gloss", 0.03)
	elif kind in ["hole", "stone", "chalk"]:
		m.set_shader_parameter("layer", 7.0)
		m.set_shader_parameter("grain_size", Vector2(4.0, 4.0))
		m.set_shader_parameter("gloss", 0.0)
	else:
		m.set_shader_parameter("grain", 0.0)
		m.set_shader_parameter("gloss", 0.55 if kind in SHINES else 0.12)
	return m


static func _make(kind: String) -> ArrayMesh:
	var m := Clay.new()
	var wood := Color("#8A5A33")
	var card := Color("#B98A56")
	var paper := Color("#F1EAD6")
	match kind:
		"tea": _glass(m, true)
		"book": return Things.book()
		"letters": return Things.letters()
		"bat": return Things.bat()
		"biscuit_tea":
			_glass(m, true)
			m.rod(Vector3(0.004, 0.050, 0.0), Vector3(0.004, 0.060, 0.0), 0.034, 0.034, Color("#C98F4A"), 14)
			m.rod(Vector3(0.006, 0.060, 0.004), Vector3(0.006, 0.069, 0.004), 0.033, 0.033, Color("#D9A35C"), 14)
		"empty_glass": _glass(m, false)
		"spoon_tea":
			_glass(m, true)
			m.rod(Vector3(0.010, 0.0, 0.0), Vector3(-0.022, 0.125, 0.012), 0.0022, 0.0022, Color("#D8DDE0"), 6)
		"wiped_glass":
			_glass(m, false)
			m.egg(Vector3(0.030, 0.010, 0.012), Vector3(0.024, 0.045, 0.040), Color("#E8E4D8"), Basis(Vector3.UP, 0.4), Color("#B9C3CC"))
			m.box(Vector3(-0.030, -0.105, -0.004), Vector3(0.030, 0.0, 0.004), Color("#DCD8CC"), Color("#DCD8CC"), Basis(Vector3(0, 0, 1), 0.25), Vector3(0.040, -0.010, 0.022))
			m.box(Vector3(-0.030, -0.085, -0.0045), Vector3(0.030, -0.075, 0.0045), Color("#4C7FA8"), Color("#4C7FA8"), Basis(Vector3(0, 0, 1), 0.25), Vector3(0.040, -0.010, 0.022))
		"water":
			_glass(m, true, Color(0.62, 0.78, 0.82, 0.30))
		"tape":
			for i in 14:
				var a := TAU * i / 14.0
				var b := TAU * (i + 1) / 14.0
				m.rod(Vector3(cos(a) * 0.036, 0, sin(a) * 0.036), Vector3(cos(b) * 0.036, 0, sin(b) * 0.036), 0.013, 0.013, Color("#3E3557"), 6)
		"broom":
			# It is held like a bat: the end of the stick at 0, the brush far below.
			m.rod(Vector3(0, 0.02, 0), Vector3(0, -0.92, 0), 0.0125, 0.0135, Color("#C08B4C"), 10)
			m.rod(Vector3(0, -0.86, 0), Vector3(0, -0.96, 0), 0.020, 0.034, Color("#A33A2E"), 10)
			for i in 26:
				var a := i * 2.4
				var r := 0.004 + 0.026 * sqrt(i / 26.0)
				m.rod(Vector3(cos(a) * r, -0.94, sin(a) * r * 0.7), Vector3(cos(a) * r * 3.4, -1.20 - 0.02 * sin(i * 1.7), sin(a) * r * 1.8), 0.0045, 0.0022, Color("#D9B45F") if i % 3 else Color("#B98F42"), 5)
		"door":
			# Half a kitchen door: planks, two cross pieces and a hinge.
			var blue := Color("#4E8296")
			for i in 3:
				m.box(Vector3(-0.115 + i * 0.078, -1.02, -0.012), Vector3(-0.041 + i * 0.078, -0.16 - 0.03 * (i % 2), 0.012), blue * (0.90 + 0.09 * i), blue, Basis())
			m.box(Vector3(-0.115, -0.34, 0.012), Vector3(0.115, -0.26, 0.026), blue * 0.80, blue * 0.80)
			m.box(Vector3(-0.115, -0.94, 0.012), Vector3(0.115, -0.86, 0.026), blue * 0.80, blue * 0.80)
			m.box(Vector3(-0.022, -0.40, -0.014), Vector3(0.022, 0.01, 0.014), wood, wood * 1.1)
			m.box(Vector3(0.060, -0.325, 0.026), Vector3(0.150, -0.275, 0.031), Color("#6A5A50"), Color("#6A5A50"))
			m.rod(Vector3(0.122, -0.350, 0.030), Vector3(0.122, -0.250, 0.030), 0.009, 0.009, Color("#8C7B6E"), 8)
			for y: float in [-0.315, -0.285]:
				m.egg(Vector3(0.078, y, 0.032), Vector3(0.006, 0.006, 0.003), Color("#D8CDB8"), Basis(), Color(0, 0, 0, 0), 8)
		"box":
			_carton(m, Vector3(0.30, 0.20, 0.22), card)
			m.box(Vector3(-0.045, -0.055, 0.110), Vector3(-0.033, 0.045, 0.1125), Color("#2B2320"), Color("#2B2320"))
			m.box(Vector3(0.033, -0.055, 0.110), Vector3(0.045, 0.045, 0.1125), Color("#2B2320"), Color("#2B2320"))
			for s: float in [-1.0, 1.0]:
				m.box(Vector3(-0.006, -0.056, 0.110), Vector3(0.006, 0.0, 0.1125), Color("#2B2320"), Color("#2B2320"), Basis(Vector3(0, 0, 1), 0.62 * s), Vector3(0.036 * s, 0.045, 0.0))
		"boxes":
			var at := [[Vector3(0, 0.15, 0), 0.05, 0.34], [Vector3(0.42, 0.13, 0.05), -0.2, 0.30], [Vector3(0.06, 0.43, -0.01), 0.22, 0.28], [Vector3(0.40, 0.37, 0.02), 0.1, 0.24]]
			for b: Array in at:
				var part := Clay.new()
				_carton(part, Vector3(float(b[2]) * 1.2, 0.26 if b[0].y < 0.2 else 0.22, float(b[2])), card * (0.92 + 0.06 * at.find(b)))
				var turn := Basis(Vector3.UP, float(b[1]))
				for i in part.v.size():
					m.v.append(turn * part.v[i] + b[0])
					m.n.append(turn * part.n[i])
					m.c.append(part.c[i])
		"paper":
			m.box(Vector3(-0.085, -0.004, -0.060), Vector3(0.085, 0.0, 0.060), paper * 0.86, paper * 0.93)
			m.box(Vector3(-0.085, 0.0, -0.058), Vector3(0.083, 0.004, 0.059), paper * 0.80, paper * 0.90, Basis(Vector3(0, 0, 1), 0.03))
			m.box(Vector3(-0.070, 0.0046, -0.045), Vector3(0.005, 0.0052, 0.035), Color("#8D8577"), Color("#8D8577"), Basis(Vector3(0, 0, 1), 0.03))
			for i in 6:
				m.box(Vector3(0.015, 0.0046, -0.045 + i * 0.015), Vector3(0.072, 0.0052, -0.039 + i * 0.015), Color("#A39A8A"), Color("#A39A8A"), Basis(Vector3(0, 0, 1), 0.03))
		"sheet":
			m.box(Vector3(-0.085, -0.0015, -0.060), Vector3(0.085, 0.0015, 0.060), paper * 0.90, paper)
			for i in 7:
				m.box(Vector3(-0.070, 0.0015, -0.046 + i * 0.014), Vector3(0.070 - 0.03 * (i % 3), 0.0021, -0.0425 + i * 0.014), Color("#5B6485"), Color("#5B6485"))
		"open_letters":
			# Eleven sheets on the wall, each with a small stone on it.
			for i in 11:
				var turn := Basis(Vector3.UP, sin(i * 2.3) * 0.5)
				var at := Vector3(-1.15 + i * 0.23 + (0.55 if i > 4 else 0.0), 0.004 + 0.002 * (i % 3), 0.05 * sin(i * 1.7))
				m.box(Vector3(-0.085, 0.0, -0.060), Vector3(0.085, 0.0025, 0.060), paper * 0.90, paper * (0.95 + 0.05 * (i % 2)), turn, at)
				for k in 5:
					m.box(Vector3(-0.066, 0.0025, -0.042 + k * 0.018), Vector3(0.060 - 0.03 * (k % 2), 0.0030, -0.038 + k * 0.018), Color("#6A7396"), Color("#6A7396"), turn, at)
				m.egg(at + turn * Vector3(0.035, 0.016, 0.02), Vector3(0.022, 0.014, 0.017), Color("#8E8378"), turn, Color(0, 0, 0, 0), 8)
		"candle":
			m.rod(Vector3(0, -0.055, 0), Vector3(0, -0.049, 0), 0.044, 0.046, Color("#C7B08A"), 14)
			m.rod(Vector3(0, -0.050, 0), Vector3(0, 0.045, 0), 0.013, 0.012, Color("#F4E9CC"), 10)
			m.egg(Vector3(0.010, 0.012, 0.004), Vector3(0.006, 0.022, 0.006), Color("#FFF4DA"), Basis(), Color(0, 0, 0, 0), 8)
			m.rod(Vector3(0, 0.045, 0), Vector3(0.001, 0.055, 0), 0.0015, 0.0012, Color("#2A211B"), 5)
		"flame":
			m.egg(Vector3(0, 0.014, 0), Vector3(0.0075, 0.020, 0.0075), Color("#FFE9A8"), Basis(), Color("#FF9A3A"), 10)
		"bowl":
			_bowl(m, Vector3())
		"bowls":
			_bowl(m, Vector3(-0.092, 0, 0))
			_bowl(m, Vector3(0.092, 0, 0))
		"orange":
			m.egg(Vector3(), Vector3(0.036, 0.034, 0.036), Color("#E8801C"), Basis(), Color("#DB7012"))
			m.rod(Vector3(0, 0.033, 0), Vector3(0, 0.038, 0), 0.004, 0.003, Color("#5E7A33"), 6)
			for i in 16:                                                # the peel hangs down in one long piece
				var a := i * 0.55
				var b := (i + 1) * 0.55
				m.rod(Vector3(cos(a) * 0.028 + 0.030, -0.030 - i * 0.008, sin(a) * 0.028), Vector3(cos(b) * 0.028 + 0.030, -0.030 - (i + 1) * 0.008, sin(b) * 0.028), 0.0052, 0.0052, Color("#EC8E22"), 8)
		"ticket":
			m.box(Vector3(-0.045, -0.0012, -0.024), Vector3(0.045, 0.0012, 0.024), Color("#C9B27E"), Color("#DCC793"))
			m.box(Vector3(-0.036, 0.0012, -0.014), Vector3(0.010, 0.0016, -0.006), Color("#7A3B30"), Color("#7A3B30"))
			m.box(Vector3(-0.036, 0.0012, 0.002), Vector3(0.030, 0.0016, 0.007), Color("#6B6250"), Color("#6B6250"))
		"onions":
			# Three bags against the wall, and a very small one on top.
			for b: Array in [[Vector3(-0.22, 0, 0), 1.0], [Vector3(0.10, 0, 0.04), 1.08], [Vector3(0.40, 0, -0.02), 0.94]]:
				_sack(m, b[0], float(b[1]))
			_sack(m, Vector3(0.10, 0.36, 0.03), 0.46)
		"onion_bag": _sack(m, Vector3(0, -0.36, 0), 0.9)
		"onion":
			_onion(m, Vector3(), 0.036)
		"pan":
			m.rod(Vector3(0, -0.03, 0), Vector3(0, 0.05, 0), 0.115, 0.125, Color("#4A4E52"), 18)
			m.rod(Vector3(0, 0.046, 0), Vector3(0, 0.0505, 0), 0.116, 0.116, Color("#C77A33"), 18)
			for i in 7:
				m.egg(Vector3(cos(i * 2.4) * 0.03 * sqrt(i), 0.052, sin(i * 2.4) * 0.03 * sqrt(i)), Vector3(0.020, 0.008, 0.016), Color("#E3B568"), Basis(), Color(0, 0, 0, 0), 8)
			m.rod(Vector3(-0.12, 0.030, 0), Vector3(-0.31, 0.045, 0), 0.012, 0.014, Color("#3A2A20"), 8)
			m.rod(Vector3(0.02, 0.045, 0.02), Vector3(0.17, 0.27, 0.10), 0.007, 0.008, Color("#B98A56"), 8)
		"stove":
			m.box(Vector3(-0.26, 0.0, -0.20), Vector3(0.26, 0.74, 0.20), Color("#A9523B"), Color("#8E4430"))
			m.box(Vector3(-0.12, 0.10, 0.20), Vector3(0.12, 0.34, 0.205), Color("#1E1512"), Color("#1E1512"))
			m.egg(Vector3(0, 0.16, 0.19), Vector3(0.09, 0.05, 0.03), Color("#FF9A3A"), Basis(), Color("#E2521E"))
			m.rod(Vector3(0, 0.74, 0), Vector3(0, 0.765, 0), 0.10, 0.10, Color("#2B2B2E"), 14)
		"sugar":
			m.rod(Vector3(0, 0, 0), Vector3(0, 0.085, 0), 0.042, 0.046, Color("#DCE6E8"), 14)
			m.rod(Vector3(0, 0.085, 0), Vector3(0, 0.092, 0), 0.040, 0.034, Color("#FFFFFF"), 14)
			m.rod(Vector3(0.01, 0.07, 0), Vector3(0.05, 0.16, 0.02), 0.0026, 0.0026, Color("#C8CED2"), 6)
		"bag":
			# A school bag that stands open: shirts, a pan and a ball look out.
			m.box(Vector3(-0.21, 0.0, -0.12), Vector3(0.21, 0.26, 0.12), Color("#3F5E86"), Color("#263A55"))
			m.box(Vector3(-0.215, 0.24, -0.125), Vector3(0.215, 0.275, -0.105), Color("#4C6F9C"), Color("#4C6F9C"))
			m.box(Vector3(-0.215, 0.24, 0.105), Vector3(0.215, 0.275, 0.125), Color("#4C6F9C"), Color("#4C6F9C"))
			m.box(Vector3(-0.17, 0.05, 0.12), Vector3(0.17, 0.17, 0.145), Color("#35507A"), Color("#4C6F9C"))
			m.box(Vector3(-0.17, 0.22, -0.09), Vector3(0.02, 0.29, 0.08), Color("#E9E4D6"), Color("#F4F0E4"), Basis(Vector3.UP, 0.06))
			m.box(Vector3(-0.16, 0.29, -0.08), Vector3(0.0, 0.32, 0.07), Color("#3F8E8A"), Color("#52A8A2"), Basis(Vector3.UP, -0.04))
			m.rod(Vector3(0.10, 0.20, 0.0), Vector3(0.10, 0.31, 0.01), 0.075, 0.080, Color("#5A5E62"), 14)
			m.egg(Vector3(0.10, 0.325, 0.01), Vector3(0.033, 0.033, 0.033), Color("#CFE04A"))
		"mat":
			for i in 7:
				m.box(Vector3(-0.38 + i * 0.109, 0.0, -0.92), Vector3(-0.275 + i * 0.109, 0.012, 0.92), Color("#B9803F") if i % 2 else Color("#C9553F"), Color("#C99350") if i % 2 else Color("#D5684E"))
			m.egg(Vector3(0, 0.055, -0.74), Vector3(0.21, 0.055, 0.12), Color("#E8DFC8"), Basis(), Color("#C9BEA2"))
		"cable":
			for i in 5:
				for k in 14:
					var a := TAU * k / 14.0
					var b := TAU * (k + 1) / 14.0
					var r := 0.105 + 0.007 * sin(i * 2.0)
					m.rod(Vector3(cos(a) * r, sin(a) * r * 1.25 - 0.10, -0.022 + i * 0.011), Vector3(cos(b) * r, sin(b) * r * 1.25 - 0.10, -0.022 + i * 0.011), 0.0055, 0.0055, Color("#23252A") if i != 2 else Color("#D9A23A"), 5)
		"sewing":
			m.egg(Vector3(0.0, -0.030, 0.02), Vector3(0.105, 0.030, 0.085), Color("#F2EDDD"), Basis(Vector3(0, 0, 1), 0.12), Color("#CFC8B4"))
			m.egg(Vector3(0.05, -0.070, 0.05), Vector3(0.060, 0.070, 0.028), Color("#EAE4D2"), Basis(), Color("#C6BEA8"))
			m.rod(Vector3(-0.030, 0.004, 0.02), Vector3(0.012, 0.030, 0.02), 0.0009, 0.0009, Color("#E8EEF2"), 5)
		"shirt_arm":
			# A shirt that hangs over a forearm: soft folds, longer on one side.
			var p := func(a: int, b: int) -> Vector3:
				var x := -0.125 + a * 0.0208
				var v_ := -1.0 + b * 0.125
				var fall := pow(absf(v_), 1.35) * (0.30 if v_ > 0.0 else 0.19)
				var out := (0.042 + 0.016 * absf(v_)) * signf(v_) * minf(1.0, absf(v_) * 4.0)
				return Vector3(x * (1.0 - 0.10 * absf(v_)), 0.034 - fall, out + 0.012 * sin(a * 1.35 + signf(v_)) * absf(v_))
			for a in 12:
				for b in 16:
					var q: Array[Vector3] = [p.call(a, b), p.call(a + 1, b), p.call(a + 1, b + 1), p.call(a, b + 1)]
					var up := (q[3] - q[0]).cross(q[1] - q[0]).normalized()
					var col := Color("#EFE8D4") * (0.93 + 0.07 * cos(a * 1.35))
					m.tri(q[0], q[1], q[2], up, up, up, col)
					m.tri(q[0], q[2], q[3], up, up, up, col)
					m.tri(q[0], q[2], q[1], -up, -up, -up, col * 0.86)
					m.tri(q[0], q[3], q[2], -up, -up, -up, col * 0.86)
			for a in 4:
				m.egg(Vector3(-0.075 + a * 0.05, -0.08, 0.062), Vector3(0.0045, 0.0045, 0.0030), Color("#B9A889"), Basis(), Color(0, 0, 0, 0), 8)
		"cap":
			m.egg(Vector3(0, 0.02, 0), Vector3(0.095, 0.072, 0.105), Color("#2F6E8E"), Basis(), Color("#255A76"))
			m.box(Vector3(-0.065, 0.0, 0.07), Vector3(0.065, 0.010, 0.17), Color("#255A76"), Color("#2F6E8E"), Basis(Vector3.RIGHT, 0.16))
		"lens":
			for i in 20:
				var a := TAU * i / 20.0
				var b := TAU * (i + 1) / 20.0
				m.rod(Vector3(cos(a) * 0.052, sin(a) * 0.052 + 0.12, 0), Vector3(cos(b) * 0.052, sin(b) * 0.052 + 0.12, 0), 0.0055, 0.0055, Color("#C9A24A"), 6)
			m.rod(Vector3(0, 0.120, -0.002), Vector3(0, 0.120, 0.002), 0.050, 0.050, Color("#CFE3EA"), 18)
			m.rod(Vector3(0, 0.065, 0), Vector3(0, -0.05, 0), 0.0075, 0.010, wood, 8)
		"sheet_blue":
			# A bed sheet on the line, already moving in the wind.
			for i in 14:
				for k in 8:
					var at := func(a: int, b: int) -> Vector3: return Vector3(-0.85 + a * 0.1214, 1.95 - b * 0.19, 0.055 * sin(a * 0.9 + b * 0.35) * (0.3 + b * 0.16))
					var p: Array[Vector3] = [at.call(i, k), at.call(i + 1, k), at.call(i + 1, k + 1), at.call(i, k + 1)]
					var up := (p[1] - p[0]).cross(p[3] - p[0]).normalized()
					var col := Color("#4F86C6") * (0.92 + 0.10 * sin(i * 0.9 + k * 0.35))
					m.tri(p[0], p[1], p[2], up, up, up, col)
					m.tri(p[0], p[2], p[3], up, up, up, col)
					m.tri(p[0], p[2], p[1], -up, -up, -up, col)
					m.tri(p[0], p[3], p[2], -up, -up, -up, col)
		"chalk":
			m.egg(Vector3(0.0, 0.004, 0.0), Vector3(0.034, 0.010, 0.040), Color("#F7F5EE"), Basis(), Color("#E4DFD2"), 10)
			m.rod(Vector3(-0.030, 0.016, -0.010), Vector3(0.026, 0.017, 0.016), 0.0068, 0.0068, Color("#FFFFFF"), 8)
		"stone":
			m.egg(Vector3(0.0, 0.004, 0.0), Vector3(0.021, 0.014, 0.017), Color("#9A8F84"), Basis(Vector3.UP, 0.4), Color("#7E746B"), 8)
			m.egg(Vector3(0.022, -0.002, 0.012), Vector3(0.013, 0.010, 0.012), Color("#8A7F75"), Basis(), Color("#6E655D"), 8)
		"hole":
			# Two bricks are gone and a third is broken. The wall is solid, so the depth is painted: light lies on the lower edge
			# inside, the upper edge throws its shade, and in the middle it is dark.
			var rim: Array[Vector2] = []
			for q: Vector2 in [Vector2(-0.150, -0.030), Vector2(-0.128, -0.052), Vector2(-0.082, -0.060), Vector2(-0.030, -0.054), Vector2(0.022, -0.064), Vector2(0.070, -0.050), Vector2(0.112, -0.058), Vector2(0.126, -0.020), Vector2(0.116, 0.022), Vector2(0.146, 0.052), Vector2(0.152, 0.092), Vector2(0.118, 0.116), Vector2(0.062, 0.110), Vector2(0.020, 0.120), Vector2(-0.034, 0.112), Vector2(-0.062, 0.084), Vector2(-0.056, 0.048), Vector2(-0.094, 0.040), Vector2(-0.142, 0.044), Vector2(-0.166, 0.010)]:
				if not rim.is_empty():
					var was: Vector2 = rim[rim.size() - 1]
					var k := rim.size()
					rim.append(was.lerp(q, 0.36) + Vector2(sin(k * 7.3), cos(k * 5.1)) * 0.0050)
					rim.append(was.lerp(q, 0.70) + Vector2(cos(k * 3.7), sin(k * 8.9)) * 0.0045)
				rim.append(q)
			var o := Vector2(-0.004, 0.028)
			var n := Vector3(0, 0, 1)
			for i in rim.size():
				var a := rim[i]
				var b := rim[(i + 1) % rim.size()]
				var down := clampf((o.y - (a.y + b.y) * 0.5) / 0.07, -1.0, 1.0)
				var light := lerpf(0.18, 1.0, smoothstep(-0.4, 0.9, down))
				var fresh := Color("#8E4C38").darkened(0.25 + 0.20 * absf(sin(i * 4.7)))
				var deep := Color("#5A2C20").darkened(1.0 - 0.75 * light)
				var ring := func(k0: float, k1: float, c0: Color, c1: Color, z0: float, z1: float) -> void:
					var p := [Vector3(o.x + (a.x - o.x) * k0, o.y + (a.y - o.y) * k0, z0), Vector3(o.x + (b.x - o.x) * k0, o.y + (b.y - o.y) * k0, z0), Vector3(o.x + (b.x - o.x) * k1, o.y + (b.y - o.y) * k1, z1), Vector3(o.x + (a.x - o.x) * k1, o.y + (a.y - o.y) * k1, z1)]
					for t: Array in [[0, 2, 1], [0, 3, 2]]:
						m.tri(p[t[0]], p[t[1]], p[t[2]], n, n, n, c0)
						for e in 3:
							m.c[m.c.size() - 3 + e] = c0 if int(t[e]) < 2 else c1
				ring.call(1.10 + 0.05 * sin(i * 2.9), 1.0, fresh.darkened(0.1), fresh, 0.0015, 0.0060)        # where the face of the brick has broken off
				ring.call(1.0, 0.66, deep, deep.darkened(0.70), 0.0055, 0.0050)
				ring.call(0.66, 0.0, deep.darkened(0.70), Color("#070303"), 0.0050, 0.0050)
			for i in 14:
				var at := Vector3(-0.11 + 0.017 * i, -0.600 + 0.004 * (i % 3), 0.05 + 0.045 * sin(i * 2.3))
				m.box(Vector3(-0.011, -0.007, -0.009), Vector3(0.011, 0.007, 0.009), Color("#6A3224"), Color("#844331"), Basis(Vector3.UP, i * 1.1), at)
		# ---- chapter 2
		"redball":
			m.egg(Vector3(), Vector3(0.036, 0.036, 0.036), Color("#8E1D1C"), Basis(), Color("#74140F"), 26)
			for i in 40:
				var a := TAU * i / 40.0
				for s: float in [-0.0042, 0.0, 0.0042]:
					m.rod(Vector3(cos(a) * 0.0362, s, sin(a) * 0.0362), Vector3(cos(a + 0.09) * 0.0362, s + 0.0010, sin(a + 0.09) * 0.0362), 0.0010, 0.0010, Color("#E7DCC0"), 5, false)
		"bottle":
			m.rod(Vector3(0, -0.085, 0), Vector3(0, 0.085, 0), 0.034, 0.034, Color("#2F6E9E"), 22)
			m.rod(Vector3(0, 0.085, 0), Vector3(0, 0.105, 0), 0.034, 0.020, Color("#2F6E9E"), 22)
			m.rod(Vector3(0, 0.105, 0), Vector3(0, 0.128, 0), 0.022, 0.022, Color("#F1EEE4"), 20)
			m.rod(Vector3(0, 0.128, 0), Vector3(0, 0.150, 0), 0.010, 0.008, Color("#F1EEE4"), 12)
			m.box(Vector3(-0.020, -0.030, 0.0335), Vector3(0.020, 0.012, 0.0350), Color("#EFE8D6"), Color("#EFE8D6"))
		"helmet":
			m.egg(Vector3(0, 0.03, 0), Vector3(0.118, 0.112, 0.138), Color("#1B2540"), Basis(), Color("#141B30"), 30)
			m.egg(Vector3(0, -0.055, 0.0), Vector3(0.108, 0.040, 0.126), Color("#0C0D12"), Basis(), Color("#0C0D12"), 24)
			m.box(Vector3(-0.092, 0.0, 0.10), Vector3(0.092, 0.012, 0.185), Color("#141B30"), Color("#1B2540"), Basis(Vector3.RIGHT, 0.14))
			for k in 4:
				for i in 14:
					var a := lerpf(-1.15, 1.15, i / 14.0)
					var b := lerpf(-1.15, 1.15, (i + 1) / 14.0)
					var y := -0.022 - 0.030 * k
					m.rod(Vector3(sin(a) * 0.122, y, cos(a) * 0.150 + 0.012), Vector3(sin(b) * 0.122, y, cos(b) * 0.150 + 0.012), 0.0032, 0.0032, Color("#C4C8CC"), 7, false)
		"notebook":
			m.box(Vector3(-0.075, -0.006, -0.105), Vector3(0.075, 0.006, 0.105), Color("#E9E2CE"), Color("#EFE8D6"))
			m.box(Vector3(-0.078, 0.006, -0.108), Vector3(0.078, 0.0085, 0.108), Color("#3C4A3E"), Color("#46564A"))
			m.box(Vector3(-0.078, -0.0085, -0.108), Vector3(0.078, -0.006, 0.108), Color("#3C4A3E"), Color("#3C4A3E"))
			m.box(Vector3(-0.083, -0.0085, -0.108), Vector3(-0.074, 0.0085, 0.108), Color("#7A2F28"), Color("#7A2F28"))
			m.rod(Vector3(0.070, 0.011, -0.075), Vector3(0.070, 0.011, 0.055), 0.0034, 0.0034, Color("#C99A3A"), 6)
		"pencil":
			m.rod(Vector3(0, -0.022, 0), Vector3(0, 0.026, 0), 0.0040, 0.0040, Color("#C99A3A"), 6)
			m.rod(Vector3(0, 0.026, 0), Vector3(0, 0.038, 0), 0.0040, 0.0010, Color("#E3C593"), 6)
			m.rod(Vector3(0, 0.036, 0), Vector3(0, 0.041, 0), 0.0012, 0.0004, Color("#2A2A2C"), 6)
			m.rod(Vector3(0, -0.030, 0), Vector3(0, -0.022, 0), 0.0043, 0.0043, Color("#B9BEC4"), 10)
		"receiver":
			for s: float in [-1.0, 1.0]:
				m.egg(Vector3(0, 0.085 * s, 0.020), Vector3(0.031, 0.022, 0.026), Color("#1C1D20"), Basis(), Color("#141517"), 18)
				m.rod(Vector3(0, 0.085 * s, 0.030), Vector3(0, 0.085 * s, 0.047), 0.029, 0.026, Color("#17181A"), 20)
			for i in 10:
				var a := -0.085 + 0.017 * i
				m.rod(Vector3(0, a, -0.012 * cos(a * 16.0) + 0.006), Vector3(0, a + 0.017, -0.012 * cos((a + 0.017) * 16.0) + 0.006), 0.0155, 0.0155, Color("#1C1D20"), 14)
			for i in 26:                                                # the cord
				var a := i * 0.9
				m.rod(Vector3(cos(a) * 0.010, -0.105 - i * 0.012, sin(a) * 0.010 + 0.01), Vector3(cos(a + 0.9) * 0.010, -0.117 - i * 0.012, sin(a + 0.9) * 0.010 + 0.01), 0.0030, 0.0030, Color("#17181A"), 6, false)
		"torch":
			m.rod(Vector3(0, -0.075, 0), Vector3(0, 0.045, 0), 0.016, 0.016, Color("#A9332B"), 18)
			m.rod(Vector3(0, 0.045, 0), Vector3(0, 0.075, 0), 0.017, 0.028, Color("#C4C8CC"), 22)
			m.rod(Vector3(0, 0.075, 0), Vector3(0, 0.079, 0), 0.026, 0.026, Color("#FFF1C2"), 22)
			m.box(Vector3(-0.004, 0.0, 0.0155), Vector3(0.004, 0.018, 0.0205), Color("#1C1D20"), Color("#1C1D20"))
		"banana":
			for i in 14:
				var a := lerpf(-0.75, 0.75, i / 14.0)
				var b := lerpf(-0.75, 0.75, (i + 1) / 14.0)
				var r := func(u: float) -> float: return 0.0175 * sqrt(maxf(0.06, 1.0 - pow(absf(u) / 0.80, 3.0)))
				m.rod(Vector3(0, sin(a) * 0.115, 0.115 - cos(a) * 0.115), Vector3(0, sin(b) * 0.115, 0.115 - cos(b) * 0.115), r.call(a), r.call(b), Color("#E2BC33").lerp(Color("#7E8A2E"), smoothstep(0.55, 0.75, a)), 10, false)
			m.rod(Vector3(0, 0.080, 0.032), Vector3(0, 0.098, 0.046), 0.006, 0.005, Color("#5B4A22"), 8)
		"potato":
			m.egg(Vector3(), Vector3(0.033, 0.045, 0.031), Color("#C39A5E"), Basis(Vector3(0, 0, 1), 0.4), Color("#A57E48"), 22)
			m.egg(Vector3(0.014, 0.026, 0.018), Vector3(0.018, 0.016, 0.014), Color("#EAD9A4"), Basis(), Color("#E1CB90"), 14)
			for i in 6:
				m.egg(Vector3(cos(i * 2.1) * 0.027, -0.012 + 0.008 * (i % 3), sin(i * 2.1) * 0.026), Vector3(0.004, 0.003, 0.003), Color("#6E5128"), Basis(), Color(0, 0, 0, 0), 8)
		"roll":
			m.egg(Vector3(), Vector3(0.043, 0.030, 0.056), Color("#C98638"), Basis(), Color("#E7C68A"), 26)
			for i in 3:
				m.egg(Vector3(0, 0.0265, -0.026 + 0.026 * i), Vector3(0.024, 0.006, 0.006), Color("#EBCB92"), Basis(Vector3.UP, 0.5), Color(0, 0, 0, 0), 12)
		"socks":
			for s: float in [-1.0, 1.0]:
				m.egg(Vector3(0.022 * s, 0.0, 0.0), Vector3(0.020, 0.072, 0.026), Color("#D9D3C2") if s < 0.0 else Color("#CFC8B4"), Basis(Vector3(0, 0, 1), 0.10 * s), Color("#BDB59F"), 18)
				m.egg(Vector3(0.022 * s, -0.068, 0.024), Vector3(0.019, 0.022, 0.046), Color("#D9D3C2"), Basis(), Color("#BDB59F"), 16)
				m.rod(Vector3(0.026 * s, 0.050, 0), Vector3(0.027 * s, 0.062, 0), 0.0215, 0.0215, Color("#7A2F28"), 16)
		"gloves": return _pair()
		"goat", "goat_head", "goat_leg", "goat_shin": return load("res://look/baked/%s.res" % kind)
	return m.done()


## The gloves he bats in, taken off: they lie side by side on two hands, the backs up.
static func _pair() -> ArrayMesh:
	var a: Array = (load("res://look/people/you_gloves.res") as ArrayMesh).surface_get_arrays(0)
	var v: PackedVector3Array = a[Mesh.ARRAY_VERTEX]
	var n: PackedVector3Array = a[Mesh.ARRAY_NORMAL]
	var low := [Vector3.ONE * 9.0, Vector3.ONE * 9.0]
	var high := [Vector3.ONE * -9.0, Vector3.ONE * -9.0]
	for p in v:
		var s := 0 if p.x > 0.0 else 1
		low[s] = low[s].min(p)
		high[s] = high[s].max(p)
	for i in v.size():
		var s := 0 if v[i].x > 0.0 else 1
		var way := 1.0 if s == 0 else -1.0
		var turn := Basis(Vector3.RIGHT, 0.10) * Basis(Vector3.UP, -PI * 0.5 * way + 0.12 * way)
		v[i] = turn * (v[i] - (low[s] + high[s]) * 0.5) * 0.86 + Vector3(0.066 * way, 0.0, 0.0)
		n[i] = turn * n[i]
	var b := []
	b.resize(Mesh.ARRAY_MAX)
	b[Mesh.ARRAY_VERTEX] = v
	b[Mesh.ARRAY_NORMAL] = n
	var c: PackedColorArray = a[Mesh.ARRAY_COLOR]
	for i in c.size():
		c[i] = Color(c[i].r * 0.80, c[i].g * 0.78, c[i].b * 0.74, c[i].a)      # he has batted in them for a whole year
	b[Mesh.ARRAY_COLOR] = c
	b[Mesh.ARRAY_INDEX] = a[Mesh.ARRAY_INDEX]
	var m := ArrayMesh.new()
	m.add_surface_from_arrays(Mesh.PRIMITIVE_TRIANGLES, b)
	return m


## A tea glass of the street: thick at the bottom, with ribs up to the half, and tea in it. What is inside comes first, or the glass would hide it.
static func _glass(m: Clay, full: bool, inside := Color("#8E4A1C")) -> void:
	var N := 48
	var ring := func(y: float, r: float, rib: float) -> Array:
		var out := []
		for i in N:
			var a := TAU * i / N
			var q := r * (1.0 + rib * cos(a * 12.0))
			out.append(Vector3(cos(a) * q, y, sin(a) * q))
		return out
	var wall := func(a: Array, b: Array, col: Color, out_ := 1.0) -> void:
		for i in N:
			var j := (i + 1) % N
			var n0 := (Vector3((a[i] as Vector3).x, 0, (a[i] as Vector3).z).normalized() + Vector3(0, -0.10, 0)).normalized() * out_
			var n1 := (Vector3((a[j] as Vector3).x, 0, (a[j] as Vector3).z).normalized() + Vector3(0, -0.10, 0)).normalized() * out_
			if out_ > 0.0:
				m.tri(a[i], b[j], b[i], n0, n1, n0, col)
				m.tri(a[i], a[j], b[j], n0, n1, n1, col)
			else:
				m.tri(a[i], b[i], b[j], n0, n0, n1, col)
				m.tri(a[i], b[j], a[j], n0, n1, n1, col)
	var disc := func(a: Array, up: float, col: Color, edge: Color) -> void:
		var mid := Vector3(0, (a[0] as Vector3).y, 0)
		for i in N:
			var j := (i + 1) % N
			var n0 := Vector3(0, up, 0)
			if up > 0.0:
				m.tri(mid, a[j], a[i], n0, n0, n0, col)
			else:
				m.tri(mid, a[i], a[j], n0, n0, n0, col)
			m.c[m.c.size() - 1] = edge
			m.c[m.c.size() - 2] = edge
	var pane := Color(0.80, 0.90, 0.88, 0.04)
	if full:
		wall.call(ring.call(-0.034, 0.0200, 0.0), ring.call(0.024, 0.0262, 0.0), inside)
		disc.call(ring.call(0.024, 0.0262, 0.0), 1.0, inside.lightened(0.12), inside.lightened(0.34))      # a pale ring of foam
		disc.call(ring.call(-0.034, 0.0200, 0.0), -1.0, inside.darkened(0.3), inside.darkened(0.3))
	# The far wall from inside, the thick foot, then the near wall, and the rim.
	wall.call(ring.call(-0.036, 0.0205, 0.0), ring.call(0.046, 0.0290, 0.0), pane, -1.0)
	disc.call(ring.call(-0.036, 0.0205, 0.0), 1.0, Color(0.86, 0.94, 0.92, 0.16), Color(0.86, 0.94, 0.92, 0.30))
	disc.call(ring.call(-0.046, 0.0215, 0.02), -1.0, Color(0.80, 0.90, 0.88, 0.30), Color(0.80, 0.90, 0.88, 0.45))
	wall.call(ring.call(-0.046, 0.0215, 0.02), ring.call(0.004, 0.0268, 0.016), Color(0.80, 0.90, 0.88, 0.10))
	wall.call(ring.call(0.004, 0.0268, 0.016), ring.call(0.014, 0.0278, 0.0), pane)
	wall.call(ring.call(0.014, 0.0278, 0.0), ring.call(0.046, 0.0310, 0.0), pane)
	for i in N:                                                     # the rim: a round line of light
		var a := TAU * i / N
		var b := TAU * (i + 1) / N
		m.rod(Vector3(cos(a), 0, sin(a)) * 0.0300 + Vector3(0, 0.046, 0), Vector3(cos(b), 0, sin(b)) * 0.0300 + Vector3(0, 0.046, 0), 0.0010, 0.0010, Color(0.90, 0.97, 0.96, 0.45), 5, false)


static func _bowl(m: Clay, at: Vector3) -> void:
	m.rod(at + Vector3(0, -0.026, 0), at + Vector3(0, -0.018, 0), 0.030, 0.036, Color("#9FB6BE"), 14)
	m.rod(at + Vector3(0, -0.018, 0), at + Vector3(0, 0.030, 0), 0.038, 0.070, Color("#D9E2E2"), 16)
	m.rod(at + Vector3(0, 0.030, 0), at + Vector3(0, 0.036, 0), 0.071, 0.072, Color("#3F7FA0"), 16)
	m.egg(at + Vector3(0, 0.034, 0), Vector3(0.062, 0.022, 0.062), Color("#F4EFE0"), Basis(), Color("#D9B36A"), 12)
	for i in 4:
		m.egg(at + Vector3(cos(i * 1.9) * 0.028, 0.052, sin(i * 1.9) * 0.028), Vector3(0.010, 0.006, 0.010), Color("#C8662E") if i % 2 else Color("#5E8A3C"), Basis(), Color(0, 0, 0, 0), 8)


static func _onion(m: Clay, at: Vector3, r: float) -> void:
	m.egg(at, Vector3(r, r * 0.88, r), Color("#C07A4A"), Basis(), Color("#A85A3C"), 10)
	m.rod(at + Vector3(0, r * 0.7, 0), at + Vector3(0, r * 1.5, 0), r * 0.30, r * 0.06, Color("#D9A874"), 7)


static func _sack(m: Clay, at: Vector3, k: float) -> void:
	m.egg(at + Vector3(0, 0.17, 0) * k, Vector3(0.150, 0.185, 0.125) * k, Color("#8E3F22"), Basis(), Color("#6E2E1B"), 14)
	m.rod(at + Vector3(0, 0.33, 0) * k, at + Vector3(0, 0.375, 0) * k, 0.040 * k, 0.030 * k, Color("#C9A24A"), 10)
	m.rod(at + Vector3(0, 0.375, 0) * k, at + Vector3(0, 0.44, 0) * k, 0.030 * k, 0.062 * k, Color("#B5552F"), 10)
	# The round shapes press through the net.
	for i in 16:
		var a := i * 2.399
		var y := 0.06 + 0.24 * fmod(i * 0.618, 1.0)
		var out := sqrt(maxf(0.05, 1.0 - pow((y - 0.17) / 0.185, 2.0)))
		_onion_skin(m, at + Vector3(cos(a) * 0.138 * out, y, sin(a) * 0.114 * out) * k, 0.030 * k)


static func _onion_skin(m: Clay, at: Vector3, r: float) -> void:
	m.egg(at, Vector3(r, r, r), Color("#A4552C"), Basis(), Color("#7E3B20"), 8)


static func _carton(m: Clay, s: Vector3, col: Color) -> void:
	var h := s * 0.5
	m.box(-h, h, col, col * 1.10)
	m.box(Vector3(-h.x - 0.001, h.y - 0.001, -0.022), Vector3(h.x + 0.001, h.y + 0.0012, 0.022), Color("#D9C79A"), Color("#E6D7AE"))
	m.box(Vector3(-0.022, -h.y * 0.2, h.z - 0.0005), Vector3(0.022, h.y, h.z + 0.0010), Color("#D9C79A"), Color("#D9C79A"))
