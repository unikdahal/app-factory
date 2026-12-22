extends Control
const LAND = preload('res://art/night.png')
var clock: float = 0
var pos := Vector2(206,440)
var grab := false
func _process(delta:float) -> void:
	clock+=delta
	queue_redraw()
func _draw() -> void:
	draw_texture_rect(LAND,Rect2(0,-80,360,960),false)
	draw_rect(Rect2(16,290,328,200),Color('df8145'))
	draw_colored_polygon(PackedVector2Array([Vector2(1,290),Vector2(66,226),Vector2(292,226),Vector2(359,290)]),Color('992f31'))
	draw_rect(Rect2(16,470,328,39),Color('643039'))
	var p := Vector2(160+sin(clock)*90,410)
	draw_circle(p,16,Color('873427'))
	draw_line(p,p+Vector2(0,36),Color('11534f'),22)
	for i in [-1,1]:
		draw_line(p+Vector2(0,35),p+Vector2(i*14*sin(clock*7),63),Color('242339'),9)
	draw_circle(pos,20,Color('f6c364'))
func _input(e:InputEvent) -> void:
	if e is InputEventMouseButton:
		grab=e.pressed and e.position.distance_to(pos)<34
	if e is InputEventMouseMotion and grab:
		pos=e.position
