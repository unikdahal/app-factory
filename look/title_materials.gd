extends Node3D
## Compile the variants used by rooms, fields and spectators while the title is on screen.
## Drivers specialize by vertex layout, sampler type, mip levels and power-of-two axes.
## Draw a small sample in the main viewport. A second render target caused
## the software driver to compile the same materials twice.

static var programs: Array[Shader] = []


func _program(kind: String) -> ShaderMaterial:
	var mat := Looks.shader(kind)
	if not programs.has(mat.shader):
		programs.append(mat.shader)
	return mat


func _picture(node: Node3D) -> void:
	var cam := get_viewport().get_camera_3d()
	var aiming := Basis.looking_at(Vector3(0, -0.85, -2.6))
	var ahead := Transform3D(aiming, Vector3(0, 1.65, 2.6)).inverse()
	global_transform = cam.global_transform * Transform3D(Basis.from_scale(Vector3.ONE * 0.04), Vector3(0, 0, -1.5)) * ahead
	await RenderingServer.frame_post_draw
	node.queue_free()


func prepare() -> void:
	if not programs.is_empty():
		return
	programs.append(Looks.shadow_material().shader)
	for kind: String in ["blades", "kit"]:
		programs.append(load("res://look/shaders/%s.gdshader" % kind))
	var field := GroundSet.new()
	add_child(field)
	field.data = GroundSet.ALL.school
	var turf := _program("turf")
	var shade := _program("turf_shadow")
	var strip := ImageTexture.create_from_image(Image.create(8, 28, true, Image.FORMAT_RGBA8))
	for mat: ShaderMaterial in [turf, shade]:
		mat.set_shader_parameter("ground_near", strip)
		field._tell_turf(mat)
	var patch := PlaneMesh.new()
	patch.size = Vector2(12, 12)
	field._still(patch, turf)
	for who: String in ["you", "omi"]:
		var r := Cast.make(who, true, true, "w" if who == "you" else "")
		field.add_child(r)
		r.position.x = -0.6 if who == "you" else 0.6
		r.gear(false, who == "you", false)
		r.shadow.material_override = shade
		r.apply_now(Moves.stand())
	await _picture(field)
	if not visible:
		return

	var crowd := GroundSet.new()
	add_child(crowd)
	crowd.data = GroundSet.ALL.school
	crowd._blades()
	# Reuse the same three poses on all five grounds.
	for i in StreetView.LOOK_ON.size():
		for part: Array in crowd._spectator(StreetView.LOOK_ON[i], i)[0]:
			var many := MultiMesh.new()
			many.transform_format = MultiMesh.TRANSFORM_3D
			many.mesh = part[0]
			many.instance_count = 1
			many.set_instance_transform(0, Transform3D(Basis(), Vector3(i - 2, 0, 0)))
			var instance := MultiMeshInstance3D.new()
			instance.multimesh = many
			instance.material_override = part[1]
			crowd.add_child(instance)
	await _picture(crowd)
	if not visible:
		return

	var rooms := GroundSet.new()
	add_child(rooms)
	var i := 0
	for kind: String in ["room", "no_shadow", "around", "around", "water"]:
		var mat := _program(kind)
		if kind == "around":
			var layers := Texture2DArray.new()
			layers.create_from_images([Image.create(8 if i == 2 else 6, 6, i == 2, Image.FORMAT_RGBA8)])
			mat.set_shader_parameter("picture", layers)
		if kind == "room":
			mat.set_shader_parameter("picture", ImageTexture.create_from_image(Image.create(6, 6, true, Image.FORMAT_RGB8)))
		rooms._still(BoxMesh.new(), mat).position = Vector3((i - 2) * 1.1, 0.7, 0)
		i += 1
	await _picture(rooms)
