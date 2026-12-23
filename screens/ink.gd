extends Control
const Life = preload("res://rules/life.gd")
const PAPER := Color("ffedbd")
const GOLD := Color("ffbe4f")
const RED := Color("b33730")
const NIGHT := Color("121931")
const WINE := Color("652333")
const MINT := Color("75dbb5")
const PINE := Color("125955")
const INK := Color("29172a")
const COLORS := ["c33728","d66622","d79924","127569","235995","c23a68","744e9f","804032"]
const SKIN := ["d77342","e08b50","ad5435","cc6735","d5733a","a8492e","d87e53","bf5334","a44c32"]
const CLOTH := ["b63133","157979","8e2d34","20537b","b94529","b57419","277268","843956","40528c"]
const FACES := preload("res://art/faces.png")
const BODIES := preload("res://art/bodies.png")
const OBJECTS := preload("res://art/objects.png")
var font: Font = preload("res://art/NotoSans-Bold.ttf")
var words: Dictionary = JSON.parse_string(FileAccess.get_file_as_string("res://text/en.json"))
var life := Life.new()
var s: Dictionary = life.s
var time := 0.0
var age_time := 0.0
var top := 0.0
var bottom := 800.0
var center := Vector2.ZERO
var shift := Vector2.ZERO
var zoom := 1.0
var hitboxes: Array[Dictionary] = []
var press := ""
var down := Vector2.ZERO
var mouse := Vector2.ZERO
var pane := ""
var album := -1

var amount := 0
var hint := 0.0
var sequence_message := ""
var auto_pour := false
var pouring := false
var flash := 0.0
var tap_count := 0
var view := 0.0
var drift := 0.0

var capture := false
var film_time := -1.0
var economical := false


func t(key:String) -> String:
	return str(words.get(key,key))

func tx(key:String,i:int) -> String:
	return words[key][i]

func money(n:int) -> String:
	return t("money")%n

func family() -> Color:
	return Color(COLORS[s.colour])

func transform(p:Vector2=Vector2.ZERO,k:float=1,angle:float=0) -> void:
	draw_set_transform(center+shift+p*zoom,angle,Vector2.ONE*k*zoom)

func pic(tex:Texture2D,x:float,y:float,w:float,h:float=-1,modulate_color:Color=Color.WHITE) -> void:
	draw_texture_rect(tex,Rect2(x,y,w,h if h>0 else w*tex.get_height()/tex.get_width()),false,modulate_color)

func box(x:float,y:float,w:float,h:float,f:Color) -> void:
	draw_rect(Rect2(x,y,w,h),f)

func ball(x:float,y:float,r:float,f:Color) -> void:
	draw_circle(Vector2(x,y),r,f,true,-1,true)

func ring(x:float,y:float,r:float,col:Color,b:float=1.4) -> void:
	draw_arc(Vector2(x,y),r,0,TAU,52,col,b,true)

func stroke(x:float,y:float,u:float,v:float,col:Color,w:float=1.6) -> void:
	draw_line(Vector2(x,y),Vector2(u,v),col,w,true)

func shape(a:Array,col:Color,edge:Color=Color.TRANSPARENT,b:float=1.5) -> void:
	var pts := PackedVector2Array()
	for i in range(0,a.size(),2): pts.append(Vector2(a[i],a[i+1]))
	draw_colored_polygon(pts,col)
	if edge.a > 0:
		pts.append(pts[0])
		draw_polyline(pts,edge,b,true)

func plaque(x:float,y:float,w:float,h:float,col:Color,edge:Color=Color.TRANSPARENT,b:float=1.2,r:float=7.0) -> void:
	var c := minf(r,minf(w,h)*0.35)
	shape([x+c,y,x+w-c,y,x+w,y+c,x+w,y+h-c,x+w-c,y+h,x+c,y+h,x,y+h-c,x,y+c],col,edge,b)

func star(x:float,y:float,r:float,f:Color) -> void:
	shape([x,y-r,x+r*.23,y-r*.23,x+r*.78,y,x+r*.23,y+r*.23,x,y+r,x-r*.23,y+r*.23,x-r*.78,y,x-r*.23,y-r*.23],f)

func shine(x:float,y:float,r:float,col:Color=GOLD) -> void:
	for i in range(7):
		ball(x,y,r*(1.0-i*.12),Color(col,.052))

func label(st:String,x:float,y:float,px:float=15,col:Color=PAPER,width:float=324,scale_text:bool=true) -> void:
	var n := roundi(px*(float(s.large) if scale_text else 1.0))
	var length := font.get_string_size(st,HORIZONTAL_ALIGNMENT_LEFT,-1,n).x
	if length>width:
		n = maxi(9,floori(n*width/length))
	var base := (font.get_ascent(n)-font.get_descent(n))*.5
	draw_string(font,Vector2(x-width/2,y+base),st,HORIZONTAL_ALIGNMENT_CENTER,width,n,col)

func hit(id:String,x:float,y:float,w:float,h:float,title:String) -> void:
	hitboxes.append({"id":id,"rect":Rect2(x,y,w,h),"title":title})

func button(id:String,txt:String,x:float,y:float,w:float=304,kind:int=0,h:float=51) -> void:
	var a := x-w/2
	hit(id,a,y-h/2,w,h,txt)
	var pressed := press == id
	var b := y-h/2+(3 if pressed else 0)
	var bg:Color = [GOLD,PINE,NIGHT,RED,PAPER][kind]
	var fg:Color = INK if kind in [0,4] else PAPER
	if not pressed: plaque(a,b+4,w,h,INK,GOLD.darkened(.55),1,9)
	plaque(a,b,w,h,bg,INK,2,9)
	plaque(a+3,b+3,w-6,h-6,Color.TRANSPARENT,Color(fg,.5),1,6)
	if w>=168:
		for i in [-1,1]: star(x+(w/2-17)*i,b+h/2,5.5,fg)
	label(txt,x,b+h/2-1,17,fg,w-(48 if w>=168 else 16))

func small(id:String,txt:String,x:float,y:float,w:float=190) -> void:
	hit(id,x-w/2,y-21,w,42,txt)
	label(txt,x,y,14,GOLD if id==press else PAPER,w-6)

func header(title:String,sub:String="",extra:String="") -> void:
	var b := top+80
	var h := 53.0 if sub=="" else (83.0 if extra=="" else 105.0)
	plaque(18,b,324,h,Color(INK,.36),INK,1,12)
	plaque(18,b-3,324,h,PAPER,WINE,2,12)
	plaque(22,b+1,316,h-8,Color.TRANSPARENT,Color("cb8849"),1,9)
	for x in [34,326]:star(x,b+23,6,RED)
	label(title,180,b+21,20,WINE,273)
	if sub!="": label(sub,180,b+50,15,INK,300)
	if extra!="":label(extra,180,b+74,14,PINE,302)

func caption(st:String,y:float) -> void:
	plaque(19,y-21,322,42,Color(NIGHT,.94),Color(GOLD,.55),1)
	label(st,180,y,15,PAPER,300)

func coin(x:float,y:float,r:float) -> void:
	ball(x,y+2,r+1,INK)
	ball(x,y,r,GOLD)
	ring(x,y,r-.7,PAPER,1.25)
	ring(x,y,r*.75,Color("b85822"),1.2)
	star(x,y,r*.66,WINE)
	star(x,y,r*.42,PAPER)

func item(i:int,x:float,y:float,w:float) -> void:
	draw_texture_rect_region(OBJECTS,Rect2(x-w/2,y-w/2,w,w),Rect2(i*240,0,240,240))

func actor(who:int,x:float,y:float,k:float=1.0,mood:int=0,gesture:float=0.0,walk:float=0) -> void:
	var wave := 0.0 if s.calm else sin(time*2.4+who)*.96
	var skin := Color(SKIN[who])
	transform(Vector2(x,y),k)
	ball(0,-2,11,Color(INK,.2))
	var v := -76.0+wave-absf(walk)*2
	draw_texture_rect_region(BODIES,Rect2(-32,v-10,64,96),Rect2(who*192,0,192,288))
	for j in [-1,1]:
		var lift := (gesture if j==1 else 0.0)
		var ax:float = j*(22.0+lift*12)
		var ay := v+22-lift*10
		var bx:float = j*(19+lift*21)-walk*9
		var by:float = v+40-lift*35
		for p in [0,1]:
			var edge := 3 if p==0 else 0
			var sleeve := INK if p==0 else Color(CLOTH[who])
			var arm := INK if p==0 else skin
			stroke(j*14,v+7,ax,ay,sleeve,11+edge)
			stroke(ax,ay,bx,by,arm,8+edge)
			ball(ax,ay,4.5+edge*.5,arm)
			ball(bx,by,5.0+edge*.5,arm)
		ball(ax,ay-1,4.5,Color(CLOTH[who]))
		if who==0:stroke(bx-4,by-4,bx+4,by-4,GOLD,2)
	if who==1:
		stroke(-10,v+2,12,v+8,family(),6)
		stroke(11,v+6,15,v+26,family(),7)
		stroke(11,v+22,18,v+21,GOLD,2)
		if s.choice==0:
			for j in [-1,1]:
				plaque(-9+j*12,-7,18,8,NIGHT,INK,1,2)
				stroke(-8+j*12,0,8+j*12,0,GOLD)
	var expression := mood
	if mood==0 and not s.calm and fmod(time+who*1.4,4.8)<.12: expression=5
	transform(Vector2(x,y+(v-20)*k),k,wave*.036+walk*.06)
	draw_texture_rect_region(FACES,Rect2(-32,-36,64,72),Rect2(expression*192,who*216,192,216))
	transform()
