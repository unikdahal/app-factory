extends "res://screens/menu.gd"

const CREAM := Color("fff1cf")
const WOOD := Color("873831")
const DEEP := Color("10243a")
const TILE := Color("184159")
const GREEN := Color("18735b")
const BLUE := Color("245770")
var tab := 0
var last_tab := 0
var turn := 1.0
var start_day := false
var shown := 0.0
var shop_note := ""
var note_time := 0.0
var last_sale := 10.0
var moved := 10.0
var last_product := 0
var upgrade := -1
var upgrade_time := 10.0
var flights:Array[Dictionary]=[]
var held := 0.0
var snapshot := false
var slide := 0.0
var from_scene:Control
var album_time := 5.0
var previous_ready := false
var saved_sale := 0.0
var serving_number := -1
var home_zoom := 0.0

func pad_y() -> float:
	return bottom-288

func compact(v:int) -> String:
	if v>=1000000:return "%.1fM"%(v/1000000.0)
	if v>=10000:return "%.1fk"%(v/1000.0)
	return str(v)

func amount_tag(v:int) -> String:
	return t("rs")+compact(v)

func start_text(st:String,x:float,y:float,px:int,col:Color,w:int) -> void:
	var n:=roundi(px*float(s.large))
	var wide:=font.get_string_size(st,HORIZONTAL_ALIGNMENT_LEFT,-1,n).x
	if wide>w:n=maxi(9,floori(n*w/wide))
	draw_string(font,Vector2(x,y+(font.get_ascent(n)-font.get_descent(n))*.5),st,HORIZONTAL_ALIGNMENT_LEFT,w,n,col)

func tea_icon(x:float,y:float,k:float=1.0) -> void:
	ring(x+12*k,y,6.7*k,INK,5*k)
	ring(x+12*k,y,6.7*k,CREAM,2.7*k)
	shape([x-15*k,y-7*k,x+14*k,y-7*k,x+12*k,y+4*k,x+6*k,y+11*k,x-7*k,y+11*k,x-13*k,y+4*k],CREAM,INK,1.6*k)
	stroke(x-13*k,y-1*k,x+13*k,y-1*k,RED,3*k)
	stroke(x-17*k,y+12*k,x+17*k,y+12*k,INK,4*k)
	stroke(x-16*k,y+12*k,x+16*k,y+12*k,GOLD,2*k)
	stroke(x-13*k,y-6*k,x+12*k,y-6*k,WOOD,2*k)
	for i in range(3):
		var u:=x+(i-1)*7*k
		var wave:=sin(time*4+i)*1.8*k
		stroke(u,y-10*k,u+wave,y-14*k,WOOD,1.7*k)
		stroke(u+wave,y-14*k,u,y-18*k,WOOD,1.7*k)

func product(i:int,x:float,y:float,k:float) -> void:
	match i:
		0:tea_icon(x,y,k)
		1:fruit(2,x,y+2*k,.78*k)
		2:item(4,x,y,49*k)

func scene_icon(i:int,x:float,y:float) -> void:
	match i:
		0:pic(KETTLE,x-20,y-14,43)
		1:draw_texture_rect_region(FACES,Rect2(x-16,y-17,32,36),Rect2(192,0,192,216))
		2:
			for j in range(3):star(x+11*(j-1),y-3+abs(j-1)*7,12 if j==1 else 8,RED)
		3:pic(HOUSE,x-20,y-22,40)
		4:tea_icon(x,y,.95)
		5:fruit(2,x,y+3,.7)
		6:pic(GOAT,x-21,y-15,42)
		7:item(4,x,y,42)
		8:pic(CART,x-21,y-19,42)
		9:item(5,x,y,42)
		10:item(0,x,y,50)
		11:
			plaque(x-16,y-12,32,24,PINE,INK,1.4,3)
			ball(x,y,9,GOLD)
			ball(x,y,6,NIGHT)
			ball(x+2,y-2,2,PAPER)

func ribbon(x:float,y:float,w:float,h:float,fill:Color,border:Color=INK,r:float=9) -> void:
	plaque(x,y+3,w,h,INK,Color(INK,.8),1,r)
	plaque(x,y,w,h,fill,border,1.6,r)
	stroke(x+r,y+2,x+w-r,y+2,Color(Color.WHITE,.25),1.2)

func tag() -> void:
	var y:=top+36
	ribbon(11,y-22,113,44,DEEP,GOLD)
	coin(31,y,11+sin(clampf(last_sale*8,0,PI))*1.5)
	label(money(roundi(shown)),81,y-1,19,CREAM,74)
	ribbon(131,y-22,87,44,DEEP,GOLD)
	label(t("per_sec")%compact(life.shop.rate()),174,y,14,MINT,77)
	ribbon(225,y-22,124,44,DEEP,GOLD)
	label(t("age")%s.age,263,y,16,CREAM,61)
	stroke(300,y-13,300,y+13,Color(GOLD,.53))
	for j in range(3):stroke(313,y-6+j*6,335,y-6+j*6,CREAM,2.6)
	hit("menu",220,y-26,140,52,t("screen"))
	hit("stats",0,y-27,220,54,t("bank")%s.cash)
	if s.step!="shop":return
	var g:=life.shop.stage()
	var ready_now:=life.shop.enough()
	y+=59
	var text:=tx("goals",g)
	if g==6 and ready_now:text=t("room_ready")
	if s.finished:
		text=t("built")
		ready_now=true
	ribbon(12,y-25,336,51,CREAM,WOOD,10)
	scene_icon([10,6,7,8,9,8,3][g],39,y)
	if not ready_now:
		start_text(text,67,y-9,15,INK,162)
		var st:=amount_tag(life.shop.progress())+" / "+amount_tag(life.shop.target())
		if life.shop.progress()==life.shop.target():
			st=t("save_more")%((50000 if g==5 else 30)-s.cash)
		label(st,282,y-8,13,WOOD,113)
		var q:=float(life.shop.progress())/life.shop.target()
		plaque(66,y+6,265,11,Color("c59370"),WOOD,1,4)
		if q>.006:
			plaque(67,y+7,263*q,9,Color("18876b"),Color.TRANSPARENT,0,3)
			stroke(68,y+9,67+262*q,y+9,MINT,1.3)
		hit("goal",9,y-27,342,54,text+" "+st)
	else:
		start_text(text,66,y,16,INK,164)
		var action:=t("see_town") if s.finished else tx("goal_go",g)
		var u:=y+(2 if press=="story" else 0)
		ribbon(233,u-18,107,35,GREEN,INK,6)
		label(action,284,u-1,15,CREAM,94)
		if not s.calm:star(231,y-12,5+sin(time*5)*2,GOLD)
		hit("town" if s.finished else "story",9,y-27,342,54,text+" "+action)

func bunting(y:float) -> void:
	for i in range(13):
		var x:=i*31.0-13
		var v:=y+17*sin(i*PI/12)
		var w:=y+17*sin((i+1)*PI/12)
		stroke(x,v,x+31,w,INK,1.8)
		var c:Color=[family(),GOLD,PINE,RED][i%4]
		shape([x+3,v,x+28,w,x+16+sin(time*2+i)*2,(v+w)/2+19],c,INK,1)
		star(x+15,(v+w)/2+6,3,CREAM)

func props() -> void:
	var a:int=s.market.levels[2]
	var b:int=s.market.levels[3]
	if a>0:
		for x in [66,209]:
			plaque(x,227,39,23,family(),WINE,1.5,4)
			star(x+19,238,9,GOLD)
	if b>0:
		for j in range(3):
			var x:=57+j*42
			plaque(x,411,43,32,[PINE,RED,BLUE][j],INK,2,9)
			star(x+21,427,11,GOLD)
	if b>1:
		stroke(87,327,87,372,INK,3)
		plaque(48,354,49,33,WOOD,INK,2,3)
		plaque(52,358,25,25,GOLD,WINE,2,3)
		for i in range(5):stroke(55,361+4*i,74,361+4*i,WINE)
		for i in range(2):ball(86,364+12*i,4,PAPER)
	if a>1:
		for i in range(11):
			var x:=32+29*i
			stroke(x,301,x,322,INK,2)
			ball(x,323,7,GOLD)
			star(x,323,5,CREAM)
	if b>2:
		for i in range(5):
			box(300,379+i*21,27,11,PINE)
			star(313,384+i*21,6,GOLD)
	if b>3:
		plaque(140,339,49,51,PAPER,WOOD,2,1)
		draw_texture_rect_region(FACES,Rect2(147,343,34,39),Rect2(192,216,192,216))
	if b>4:
		for x in [22,311]:
			stroke(x,436,x,491,PINE,6)
			for j in range(5):ball(x+cos(j*1.26)*10,431+sin(j*1.26)*10,8,RED)
			ball(x,431,10,GOLD)
	if a>3:
		for i in range(8):
			var x:=80+26*i
			for j in range(5):ball(x+cos(j*1.26)*6,276+sin(j*1.26)*6,5,RED)
			ball(x,276,5,PAPER)
	if a>4:
		stroke(24,205,336,205,GOLD,5)
		for j in [-1,1]:stroke(180+j*155,205,180+j*173,284,GOLD,5)
	if a>5:
		for i in range(8):
			var x:=49+38*i
			shine(x,192,24)
			star(x,192,11+2*sin(time*5+i),PAPER)
	if b>5:
		for x in [65,265]:
			ring(x,264,21,GOLD,6)
			star(x,264,20,PAPER)

func home_at(k:float,x:float,y:float) -> void:
	zoom=k
	shift=Vector2(x,y)-Vector2(180,580)*k
	transform()
	room()
	if s.room:upper_floor(1)
	props()
	if s.market.levels[1]<=3 and (not s.room or home_zoom<.12):actor(3,183,502,.88,1,.17)
	if s.market.levels[1]==0 or home_zoom>.7:actor(0,121,501,1.04,1,.27)
	if s.age>=10:pic(GOAT,34,414,103)
	if home_zoom>.12:
		actor(1,252,505,.6+s.age*.025,1,.32)
		if s.room:actor(3,162,251,.84,1,.23)
	zoom=1
	shift=Vector2.ZERO
	transform()

func customer(x:float,y:float,k:float,index:int,walking:float,glad:bool) -> void:
	var who:int=[4,5,6,7,2,8,5,7,4,8,6,2][index%12]
	actor(who,x,y,k,1 if glad else 0,.74 if glad else .12,walking)
	if glad:product(last_product,x+34*k,y-72*k,.61*k)

func street() -> void:
	var y:=pad_y()
	var space:=y-top-122
	var k:=clampf(space/375,.59,1.10)
	var dawn:=smoothstep(.0,.64,age_time) if start_day and not s.calm else 1.0
	var sky_h:=maxf(530,(y-top)*1.67)
	pic(DAY,0,y-sky_h*.68,360,sky_h)
	if dawn<1:pic(SKY,0,-80,360,960,Color(1,1,1,1-dawn))
	if space>315 or s.market.levels[2]>2:bunting(top+121)
	if not s.calm:
		for j in range(3):
			var x:=fmod(time*16+j*24,437)-40
			var v:=top+155+j*8+6*sin(time+j)
			for a in [-1,1]:stroke(x,v,x+a*5,v+3*sin(time*4+j),Color(DEEP,.76),1.3)
	var h:=smoothstep(0,1,home_zoom)
	var end_y:=y-100*k
	var home_k:=(.46 if s.room else .625)*k
	home_k=lerpf(home_k,minf(.99,(space-2)/(576 if s.room else 385)),h)
	home_at(lerpf(1,home_k,dawn),lerpf(180,135+45*h,dawn),lerpf(580,lerpf(end_y,y-5,h),dawn))
	var motion:=smoothstep(0,.36,moved) if not s.calm else 1.0
	var bob:=sin(motion*PI*3)*3
	var v:=y-22*k+206*h
	var enter:=lerpf(200,0,dawn)
	if s.market.levels[1]>0:actor(0,48-enter,v-17*k,.92*k,1,.3+.25*sin(time*3))
	if s.market.levels[1]>3:actor(3,179-enter,v-19*k,.90*k,1,.2)
	var wave:=sin(PI*clampf(last_sale/.28,0,1))
	var cart_x:=114-enter
	actor(1,cart_x+wave*6,v-14*k,(.85+.015*s.age)*k,1,.19+.69*wave)
	if s.stall:
		pic(CART,cart_x-104*k,v-190*k,208*k,213*k)
	else:
		zoom=k
		shift=Vector2(cart_x,v)
		transform()
		for x in [-76,69]:plaque(x,-27,10,43,WOOD,INK,2,2)
		ribbon(-88,-46,177,44,family(),INK,5)
		for i in range(10):
			var x:=-78+i*17
			ball(x,-37,8,PAPER if i%2 else GOLD)
			star(x,-10,4,GOLD)
		plaque(-94,-52,189,10,Color("ca6c35"),INK,2,2)
		label(tx("shop_name",life.shop.products()-1),0,-20,14,CREAM,146)
		zoom=1
		shift=Vector2.ZERO
		transform()
	var counter_y:=v-(72 if s.stall else 51)*k
	var w:=k*(39+mini(20,s.market.levels[0]*4))
	pic(KETTLE,cart_x-75*k,counter_y-w*.7-wave*6,w)
	for j in range(4):
		var f:=fmod(time*.8+j*.25,1)
		ball(cart_x-57*k+5*sin(j+time*2),counter_y-w*.66-29*f,2+f*3,Color(CREAM,.66*(1-f)))
	for i in range(life.shop.products()):product(i,cart_x+(12+i*22)*k,counter_y-8*k,.61*k)
	if s.market.levels[2]>0:
		for j in [-1,1]:
			var x:float=cart_x+77*k*j
			star(x,counter_y+29*k,(7+sin(time*3))*k,GOLD)
	if s.market.levels[1]>0 and not s.calm and h<.6:
		var f:=fmod(time*.6,1)
		var u:=43+sin(f*PI)*14
		if f<.65:
			coin(u,v-k*136-64*f,6+sin(f*5)*2)
			if f>.35:star(u+9,v-k*138-64*f,6,CREAM)
	var cx:=250.0
	var cy:=v+2
	if motion<1:customer(cx+158*motion,cy+13+bob,k*1.12,maxi(0,s.market.orders-1),bob*.29,true)
	customer(cx+76*(2-motion)+enter,v-20*k+bob,.93*k,s.market.orders+1,bob*.3,false)
	customer(cx+76*(1-motion)+enter,cy+bob,k*1.14,s.market.orders,bob*.32,last_sale<.28)
	if dawn<.3:return
	var sy:=lerpf(cy-k*150-33-3*sin(time*2.5)+enter,y-54,h)
	var sx:=cx+15+19*(1-motion)+21*h
	shape([sx-7,sy+18,sx+4,sy+38,sx+14,sy+18],CREAM,INK,2)
	ribbon(sx-45,sy-23,96,49,CREAM,INK,12)
	product(s.market.want,sx-20,sy+1,.99)
	label("×"+str(s.market.left),sx+22,sy,21,INK,42)
	if s.age>=8:
		plaque(sx-45,sy-40,96,20,GREEN,INK,1,4)
		label(t("tip_cash")%compact(life.shop.bonus()),sx+3,sy-31,12,CREAM,87)
	for i in range(5):
		if upgrade_time<.9 and not s.calm:
			var angle:=TAU*i/5+upgrade_time
			var distance:=26+67*upgrade_time
			var u:=Vector2(140,end_y-83*k) if upgrade>=2 else Vector2(cart_x,counter_y-56*k)
			star(u.x+cos(angle)*distance,u.y+sin(angle)*distance,10-10*upgrade_time,PAPER)
	if h<.6:
		hit("sell"+str(s.market.want),0,sy-23,350,y-sy+14,t("serve_now")%tx("goods",s.market.want))
	if s.market.levels[1]>0:
		hit("order",sx-48,sy-40,104,68,t("fill_order"))

func sale_row(i:int,y:float) -> void:
	var price:=life.shop.price(i)
	var afford:bool=price>0 and price<=s.cash
	var id:="upgrade"+str(i)
	var b:=y+(2 if press==id else 0)
	var title:=tx("upgrades",i)
	if i>=2:
		var levels:int=s.market.levels[i]
		if price>0:title=tx("decorations" if i==2 else "comfort",levels)
	var info:=t("complete")
	if price>0:info=tx("improves",i)%(life.shop.value(i,1)-life.shop.value(i))
	var bought:bool=upgrade_time<.45 and i==upgrade
	ribbon(12,b-25,336,51,Color("bdffcd") if bought else CREAM,INK,7)
	ball(42,b,21,Color("f2cb86"))
	scene_icon(i,42,b)
	start_text(title,71,b-10,16,INK,157)
	start_text(info,71,b+10,13,GREEN,154)
	if price==0:
		label(t("done"),289,b,14,GREEN,99)
		return
	ribbon(236,b-19,104,36,GREEN if afford else Color("674656"),INK,6)
	label(money(price),288,b-2,15,CREAM,94)
	if not afford:
		var f:=clampf(float(s.cash)/price,0,1)
		stroke(245,b+12,331,b+12,Color("2e2136"),3)
		if f>0:stroke(245,b+12,245+86*f,b+12,GOLD,3)
	hit(id,10,y-28,340,56,title+" "+info+" "+money(price))

func rows(index:int) -> void:
	var y:=pad_y()
	if index<2:
		for j in range(2):sale_row(index*2+j,y+76+j*59)
	else:
		for i in range(4):
			var x:=55+i*83
			var b:=y+103+(3 if press=="game"+str(i) else 0)
			ribbon(x-38,b-52,76,108,CREAM)
			scene_icon([4,5,8,7][i],x,b-28)
			label(tx("mini",i),x,b+4,14,INK,70)
			label("+"+amount_tag(life.shop.prize()),x,b+30,14,GREEN,70)
			hit("game"+str(i),x-41,b-55,82,112,tx("mini",i))

func controls() -> void:
	var y:=pad_y()
	box(-4,y+23,368,334,DEEP)
	for j in range(3):
		var x:=69+111*j
		var selected:=j==tab
		var b:=y+(0 if selected else 5)
		plaque(x-54,b,108,45 if selected else 40,TILE if selected else DEEP,INK,1.8,8)
		label(tx("shop_tabs",j),x,b+19,16,GOLD if selected else CREAM,98)
		if selected:stroke(x-40,b+38,x+40,b+38,GOLD,3)
		hit("tab"+str(j),x-55,y,110,46,tx("shop_tabs",j))
	if turn<1 and not s.calm:
		var offset:=signi(tab-last_tab)*360
		shift.x=-offset*turn
		transform()
		rows(last_tab)
		for j in range(hitboxes.size()-1,-1,-1):
			if hitboxes[j].id.begins_with("upgrade") or hitboxes[j].id.begins_with("game"):hitboxes.remove_at(j)
		shift.x=offset*(1-turn)
		transform()
	rows(tab)
	shift.x=0
	transform()
	var n:=life.shop.products()
	var bare:=t("hold_sell") if n==1 else t("match_order")
	if s.market.levels[1]>0 and int(time/4)%2==0:bare=t("helper_tap")
	elif s.market.sold>=3 and not s.taps:bare=t("swipe_tip")
	if tab==2:bare=t("perfect_game")
	if s.market.mix and n==3 and tab<2:bare=t("mixed")
	if s.market.special>0:bare=t("extra_sales")%s.market.special
	if s.market.sold==0:bare=t("first_tap")
	if life.shop.enough():bare=t("order_up")
	if note_time>0:bare=shop_note
	label(bare,180,y+184,14,GOLD if note_time>0 or s.market.special>0 else PAPER,336)
	for i in range(n):
		var id:="sell"+str(i)
		var w:=336.0/n
		var x:=12+w*(i+.5)
		var b:=y+237
		var active:bool=s.market.want==i
		if press==id:b+=2
		if last_product==i and not s.calm:b+=3*sin(clampf(last_sale*21,0,PI))
		var col:=Color("ffc049") if active else BLUE
		var ink:=INK if active else CREAM
		ribbon(x-w/2+3,b-33,w-6,67,col,INK,10)
		plaque(x-w/2+7,b-29,w-14,59,Color.TRANSPARENT,Color(ink,.37),1,7)
		var v:=life.shop.value(0)*(2 if s.market.special>0 else 1)
		var title:=tx("goods",i)
		if n==1:
			product(i,x-116,b+2,1.29)
			label(t("serve_now")%title,x-16,b-1,21,INK,135)
			plaque(x+61,b-19,85,38,WOOD,INK)
			label("+"+money(v),x+103,b-1,19,CREAM,78)
		else:
			product(i,x-(28 if n==3 else 47),b+1,.88 if n==3 else 1.14)
			var a:=x+(14 if n==3 else 19)
			label(title,a,b-12,16,ink,59 if n==3 else 75)
			label("+"+money(v),a,b+10,14,ink,57 if n==3 else 82)
		hit(id,x-w/2,y+200,w,81,title+" "+money(v))

func particles() -> void:
	var y:=pad_y()
	for f in flights:
		var a:float=f.t
		var begin:=Vector2(126+f.dx,y-104)
		var target:=Vector2(31,top+36)
		var p:=begin.lerp(target,a*a)-Vector2(80*sin(a*PI),70*sin(a*PI))
		if not s.calm:coin(p.x,p.y,9-a*2)
		if a<.83 and f==flights.back():
			var x:float=begin.x+1
			var v:float=begin.y-25-90*a
			var w:=79 if f.tip else 63
			plaque(x-w/2,v-13,w,26,GREEN if f.tip else INK,GOLD,1.1,6)
			label("+"+amount_tag(f.amount),x,v-1,16,CREAM,w-5)
			if f.tip:star(x-w/2,v,7,GOLD)
	if album_time<1.24 and not s.calm:
		var f:=smoothstep(.32,1.24,album_time)
		var x:=lerpf(70,323,f)
		var v:=lerpf(y-119,top+46,f)
		var k:=(1-.85*f)
		transform(Vector2(x,v),k,-.12+.52*f)
		box(-32,-38,64,76,CREAM)
		box(-28,-34,56,56,PINE)
		pic(HOUSE,-27,-31,53)
		star(0,29,5,RED)
		transform()

func market() -> void:
	street()
	var q:=smoothstep(.07,.50,age_time) if start_day and not s.calm else 1.0
	if q<1:shift.y=(1-q)*300
	transform()
	controls()
	if q<1:
		shift.y=-140*(1-q)
		transform()
	tag()
	shift.y=0
	transform()
	particles()
	if q<.88:hitboxes.clear()

func info_panel() -> void:
	var y:=bottom-407
	box(-20,-80,400,980,Color(NIGHT,.59))
	hit("home",0,top,360,bottom-top,t("back"))
	plaque(10,y,340,455,DEEP,GOLD,1.6,16)
	hit("noop",10,y,340,405,"")
	if pane=="stats":
		label(t("shop_stats"),180,y+42,24,GOLD)
		var values:=[money(s.cash),str(s.market.sold),str(s.market.orders),money(s.market.tips),t("per_sec")%str(life.shop.rate())]
		for i in range(5):
			var b:=y+100+i*43
			start_text(tx("stats_names",i),39,b,16,CREAM,153)
			label(values[i],258,b,17,MINT,128)
			stroke(37,b+21,323,b+21,TILE)
	else:
		var g:=life.shop.stage()
		label(tx("goals",g),180,y+45,22,GOLD,305)
		if g==1:pic(GOAT,107,y+79,146)
		elif g==0:item(0,180,y+124,141)
		elif g==2:item(4,180,y+122,132)
		elif g==4:item(5,180,y+122,132)
		elif g==6:pic(UPPER,118,y+74,124)
		else:pic(CART,118,y+72,124)
		label(tx("goal_detail",g),180,y+217,17,CREAM,308)
		var info:=t("save_more") if g in [0,6] else t("sell_more")
		var need:=life.shop.target()-life.shop.progress()
		if need==0:
			info=t("save_more")
			need=(50000 if s.age==16 else 30)-s.cash
		label(info%need,180,y+253,17,GOLD,313)
		label(tx("unlocks",g),180,y+293,16,MINT,311)
	button("home",t("back_shop"),180,bottom-56,288)
