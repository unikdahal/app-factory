extends SceneTree
## Prints the table of chapter 4 with the real rule. godot --headless --path . -s tests/table.gd


func _init() -> void:
	var from := Time.get_ticks_msec()
	print(Hands.table(2500))
	print("%d ms" % (Time.get_ticks_msec() - from))
	quit()
