extends SceneTree
const Life = preload("res://rules/life.gd")
func _init() -> void:
	if OS.get_environment("ROOM_SAVE_TEST")!="isolated":
		quit(2)
		return
	var l:=Life.new()
	l.act("pot")
	l.act("dye",2)
	l.s.fill=.361
	l.save_game()
	var old:=l.s.duplicate(true)
	l.act("cup")
	var p:=Life.new()
	p.load_game()
	assert(p.s==l.s)
	var f:=FileAccess.open("user://room_0",FileAccess.WRITE)
	f.store_string("cut")
	f.close()
	var backup:=Life.new()
	backup.load_game()
	assert(backup.s==old)
	for suffix in ["0","1","2"]:assert(FileAccess.file_exists("user://room_"+suffix))
	print("PASS restart, interrupted file, previous save")
	quit()
