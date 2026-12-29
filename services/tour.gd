class_name Tour
extends Node
## Test builds only: goes once through every place of chapter 2 and writes to the log how long it took to open, how bright the picture is
## and how much memory the pictures need. So the build machine sees each new shader on Android before the owner does.

const FILE := "user://tour.txt"
const STOPS := [["school", "morning"], ["school", "gold"], ["hill", "day"], ["river", "day"], ["yard", "day"], ["garden", "night"], ["dorm", "night"], ["corridor", "night"], ["kitchen", "night"], ["bus", "morning"], ["door", "day"], ["pitch", "day"]]

var main: Node


static func wanted() -> bool:
	return OS.is_debug_build() and FileAccess.file_exists(FILE)


func _ready() -> void:
	main = get_parent()
	main.title.visible = false
	main.home.close()
	main.hud.visible = false
	main.over.paused = true
	for s: Array in STOPS:
		var t := Time.get_ticks_msec()
		main.stage.set_scene(s[0], s[1], ["you", "omi", "coach"], {}, [], {"kit": "wk", "crowd": 1})
		main.stage.wide()
		var built := Time.get_ticks_msec() - t
		await get_tree().process_frame
		await RenderingServer.frame_post_draw
		var opened := Time.get_ticks_msec() - t
		print("CC: opening %s took %d ms to build and %d ms to draw" % [s[0], built, opened - built])
		var from := Time.get_ticks_msec()
		var n := 0
		while Time.get_ticks_msec() - from < 2500:
			await get_tree().process_frame
			n += 1
		await RenderingServer.frame_post_draw
		var img := get_viewport().get_texture().get_image()
		img.resize(32, 64, Image.INTERPOLATE_BILINEAR)
		var sum := 0.0
		var low := 1.0
		var high := 0.0
		for y in 64:
			for x in 32:
				var l := img.get_pixel(x, y).get_luminance()
				sum += l
				low = minf(low, l)
				high = maxf(high, l)
		print("CC: place %s %s open %d ms, %.1f pictures a second, mean %d, from %d to %d, textures %d MB" % [s[0], s[1], opened, n / 2.5, sum / 20.48, low * 100.0, high * 100.0, RenderingServer.get_rendering_info(RenderingServer.RENDERING_INFO_TEXTURE_MEM_USED) / 1048576])
		await get_tree().create_timer(1.2).timeout
	print("CC: tour done")
