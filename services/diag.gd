class_name Diag
extends Node
## Test builds only: which parts of a shader does this phone's graphics driver get right?
## Small squares, each with one thing in it, and the colour that came out, written to the log.

const FILE := "user://diag.txt"
const SPATIAL := {
	"plain": ["unshaded", "", "ALBEDO = vec3(0.5);"],
	"no fog": ["unshaded, fog_disabled", "", "ALBEDO = vec3(0.5);"],
	"uniform": ["unshaded, fog_disabled", "uniform vec3 c = vec3(0.5);", "ALBEDO = c;"],
	"constant": ["unshaded, fog_disabled", "const vec3 K = vec3(0.5);", "ALBEDO = K;"],
	"function": ["unshaded, fog_disabled", "vec3 f(vec3 a) { return clamp(a * 0.5, 0.0, 1.0); }", "ALBEDO = f(vec3(1.0));"],
	"array": ["unshaded, fog_disabled", "uniform vec3 c[2];", "ALBEDO = c[1] + vec3(0.5);"],
	"width": ["unshaded, fog_disabled", "", "ALBEDO = vec3(0.5) + vec3(fwidth(UV.x) * 0.0);"],
}
const CANVAS := {
	"2d constant": ["", "COLOR = vec4(0.5, 0.5, 0.5, 1.0);"],
	"2d uniform": ["uniform float s = 0.5;", "COLOR = vec4(s, s, s, 1.0);"],
}


static func wanted() -> bool:
	return OS.is_debug_build() and FileAccess.file_exists(FILE)


func _ready() -> void:
	var cam := Camera3D.new()
	cam.position = Vector3(500, 500, 500)
	add_child(cam)
	cam.make_current()
	var layer := CanvasLayer.new()
	layer.layer = 50
	add_child(layer)
	var names := []
	for n: String in SPATIAL:
		var m := MeshInstance3D.new()
		var q := QuadMesh.new()
		q.size = Vector2(0.18, 0.18)
		m.mesh = q
		var mat := ShaderMaterial.new()
		mat.shader = Shader.new()
		mat.shader.code = "shader_type spatial;\nrender_mode %s;\n%s\nvoid fragment() { %s }" % SPATIAL[n]
		m.material_override = mat
		m.position = cam.position + Vector3(-0.35 + 0.23 * (names.size() % 4), 0.4 - 0.23 * (names.size() / 4), -2)
		add_child(m)
		names.append([n, m])
	for n: String in CANVAS:
		var r := ColorRect.new()
		var mat := ShaderMaterial.new()
		mat.shader = Shader.new()
		mat.shader.code = "shader_type canvas_item;\n%s\nvoid fragment() { %s }" % CANVAS[n]
		r.material = mat
		r.size = Vector2(40, 40)
		r.position = Vector2(20 + 60 * (names.size() % 5), 600)
		layer.add_child(r)
		names.append([n, r])
	for i in 6:
		await get_tree().process_frame
	await RenderingServer.frame_post_draw
	var img := get_viewport().get_texture().get_image()
	var out := ""
	for p: Array in names:
		var at: Vector2 = cam.unproject_position(p[1].position) if p[1] is Node3D else p[1].position + Vector2(20, 20)
		at *= Vector2(img.get_size()) / get_viewport().get_visible_rect().size
		out += "%s %.2f, " % [p[0], img.get_pixelv(Vector2i(at)).g]
	print("CC: diag ", RenderingServer.get_video_adapter_name(), " | ", out)
