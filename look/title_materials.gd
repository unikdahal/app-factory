extends SubViewport
## Compile the variants used by rooms, fields and spectators while the title is on screen.
## A handful of pixels is enough. Keep the programs, never the sample geometry or maps.

static var programs: Array[Shader] = []


func prepare(player: Rig) -> void:
	if not programs.is_empty():
		return
	programs.append(Looks.shadow_material().shader)
	size = Vector2i(48, 24)
	own_world_3d = true
	var eye := Camera3D.new()
	add_child(eye)
	eye.position = Vector3(0, 1.2, 2.4)
	eye.look_at(Vector3.ZERO)
	for batch: Array in [["turf", "turf_shadow"], ["spectator", "blades", "kit"], ["room", "no_shadow", "around", "water"]]:
		var models := Node3D.new()
		add_child(models)
		for i in batch.size():
			var kind: String = batch[i]
			var mat: ShaderMaterial
			if kind == "spectator":
				mat = Looks.shader(kind)
				mat.set_shader_parameter("colours", player.material.get_shader_parameter("colours"))
			else:
				mat = Looks.shader(kind)
				# Drivers specialize samplers by format, power-of-two axes and mip levels.
				# The pitch is a long strip with mipmaps. The street map has none.
				if kind.begins_with("turf"):
					mat.set_shader_parameter("ground_near", ImageTexture.create_from_image(Image.create(8, 28, true, Image.FORMAT_RGBA8)))
				if kind == "around":
					var layers := Texture2DArray.new()
					layers.create_from_images([Image.create(8, 6, true, Image.FORMAT_RGBA8)])
					mat.set_shader_parameter("picture", layers)
				if kind == "room":
					mat.set_shader_parameter("picture", ImageTexture.create_from_image(Image.create(6, 6, true, Image.FORMAT_RGB8)))
			if not programs.has(mat.shader):
				programs.append(mat.shader)
			var mesh := BoxMesh.new()
			var m: GeometryInstance3D
			if kind in ["blades", "spectator"]:
				var instance := MultiMeshInstance3D.new()
				var many := MultiMesh.new()
				many.transform_format = MultiMesh.TRANSFORM_3D
				many.mesh = mesh
				many.instance_count = 1
				many.set_instance_transform(0, Transform3D.IDENTITY)
				instance.multimesh = many
				m = instance
			else:
				var single := MeshInstance3D.new()
				single.mesh = mesh
				m = single
			m.position.x = (i - (batch.size() - 1) * 0.5) * 1.1
			m.material_override = mat
			m.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
			models.add_child(m)
		render_target_update_mode = SubViewport.UPDATE_ONCE
		await RenderingServer.frame_post_draw
		models.queue_free()
