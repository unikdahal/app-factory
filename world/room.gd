extends "res://screens/ink.gd"
const UPPER = preload("res://art/upstairs.png")
const HOUSE = preload("res://art/house.png")
const DAY = preload("res://art/day.png")
const SKY = preload("res://art/night.png")
const HILL = preload("res://art/valley.png")
const POT = preload("res://art/pot.png")
const TIN = preload("res://art/tin.png")
const GOAT = preload("res://art/goat.png")
const CART = preload("res://art/cart.png")
const BEDS = [preload("res://art/bed0.png"),preload("res://art/bed1.png"),preload("res://art/bed2.png")]
const LEAK := Vector2(116,384)
const PAN := Vector2(254,488)
const DEST := [Vector2(66,373),Vector2(180,373),Vector2(294,373)]

func sky(daytime:bool=false) -> void:
	pic(DAY if daytime else SKY,0,-80,360,960)
	if not daytime and not s.calm:
		for i in range(13):
			var x := fmod(i*71.0+5,360)
			var y := 60.0+fmod(i*47.0,131)
			star(x,y,2+sin(time*1.8+i),Color(PAPER,.8))

func room(bed:int=0,painted:bool=true,year:int=0) -> void:
	if year==0:year=s.age
	pic(HOUSE,0,190,360,390)
	if painted:
		box(244,350,56,131,family().darkened(.14))
		for i in range(5):
			box(245+11*i,350,9,131,family())
			stroke(248+11*i,350,248+11*i,480,Color(PAPER,.17),.7)
		for y in [362,465]:
			plaque(244,y,56,6,WINE,INK,1,1)
			for x in [250,294]:ball(x,y+3,1,GOLD)
		star(272,391,11,GOLD)
		star(272,391,6,WINE)
		ring(286,423,3.6,GOLD,1.6)
	pic(BEDS[bed],32,384,160)
	if year>=14 and (year>14 or s.step not in ["day","tiles"]): item(5,116,248,44)
	if year>10: item(4,57,359,34)
	if painted:pic(TIN,136,471,45)
	if s.choice==1 and year==6: item(1,211,415,27)
	shine(195,409,36+sin(time*5)*2,GOLD)
	if not s.calm and not economical:
		for i in range(9):
			var phase := fmod(time*.2+i*.54,1)
			ball(177+fmod(i*7.7,37)+sin(i+time),428-phase*65,.72,Color(PAPER,sin(phase*PI)))

func family_group(age:int,has_goat:bool=false,proud:bool=false) -> void:
	actor(0,211,494,1.13,1 if proud else 0,.24)
	actor(3,265,506,.83+age*.009,1 if proud else 0,.18)
	actor(1,161,509,.53+age*.033,1 if proud else 0,.85 if proud else .08)
	if has_goat:
		pic(GOAT,43,420,103)
		item(2,137,462,23)

func downpour() -> void:
	if s.calm: return
	for i in range(49 if economical else 124):
		var y := fmod(i*29.79+time*(258+i%9*31),966)-80
		var x := fposmod(i*91.223-y*.168,365)
		if y>218 and y<553 and x>6 and x<354:
			if x<67 or x>140 or y<331 or y>390: continue
		var h := 5.0+i%10
		stroke(x,y,x-h*.18,y+h,Color("b5ebf9",.24+(i%4)*.06),.7)
	for i in range(13):
		var a := fmod(time*1.3+i*.35,1)
		var p := Vector2(fmod(i*37.0+22,354),579+fmod(i*97.0,223))
		for j in range(12):
			var u := j*PI/6
			var v := u+PI/6
			stroke(p.x+13*a*cos(u),p.y+2.6*a*sin(u),p.x+13*a*cos(v),p.y+2.6*a*sin(v),Color("aee8ff",.65-a*.65),.76)

func route(a:Vector2,b:Vector2,curvature:float=0) -> void:
	for j in range(12):
		var f := j/12.0
		var p := a.lerp(b,f)-Vector2(0,sin(f*PI)*curvature)
		ball(p.x,p.y,1.35,Color(PAPER,.88))
	var u := (a-b-Vector2(0,curvature*PI)).normalized()
	for j in [-1,1]:
		var v := b+u.rotated(j*.62)*12
		stroke(b.x,b.y,v.x,v.y,PAPER,2.8)

func rain() -> void:
	var dry:bool = s.step=="cloth"
	sky()
	room(2 if dry else 1,false)
	downpour()
	var p := Vector2(116,384) if dry else (mouse if press=="pot" else PAN)
	if dry and life.shop and not s.calm:
		var a:=smoothstep(0,.22,age_time)
		p=(mouse if mouse.distance_to(LEAK)<72 else PAN).lerp(LEAK,a)-Vector2(0,sin(a*PI)*22)
	if not dry and press!="pot":
		shine(p.x,p.y,52,GOLD)
		ring(p.x,p.y,34+2*sin(time*3),GOLD,2)
		ring(p.x,p.y,39+2*sin(time*3),Color(GOLD,.42),1)
		route(Vector2(215,476),Vector2(132,388),11.0)
		hit("pot",200,438,117,105,t("rain"))
		hit("pot",78,334,80,110,t("rain"))
	if not dry and time>(1 if life.shop else 4.0):caption(t("catch" if life.shop else "guide"),bottom-74)
	if not dry and press=="pot":ring(116,414,29,MINT,2.5)
	var f := fmod(time,1.34)/1.34
	var y := 314+(59 if dry else 110)*f*f
	if not dry or age_time<1.4:
		shape([116,y-10,120,y,116,y+4,112,y],Color("92e6fd"),NIGHT,1)
		ball(116,y,3.8,Color("81e4ff"))
		ball(117,y-1,1.5,Color.WHITE)
		if f<.23:
			for j in [-1,1]:ball(116+j*78*f,(373 if dry else 422)-sin(f*14)*6,1.8,Color("a7e7ff"))
	if dry:
		plaque(84,397,64,5,WINE,INK,1,1)
	pic(POT,p.x-29,p.y-22,58)
	if dry and age_time<1.4:
		for j in range(7):
			var a := fmod(age_time*1.84,1)
			ball(116+(j-3)*10*a,375-sin(a*PI)*(15+posmod(j*7,20)),2.6*(1-a)+.4,Color("b9f2ff"))
		ring(116,375,9+fmod(age_time*16,8),Color("ceefff",.7),1)
	if dry:
		if age_time<(.22 if life.shop else .93) and not s.calm:
			for j in range(6):
				star(68+cos(j*TAU/6)*31,420+sin(j*TAU/6)*29,3,GOLD)
			return
		var eased:=1.0
		if life.shop and not s.calm:eased=smoothstep(.18,.5,age_time)
		shift.y=-175*(1-eased)
		transform()
		header(t("cloth"),t("colour"))
		shift.y=0
		transform()
		var y0 := bottom-130+158*(1-eased)
		plaque(21,y0-34,318,135,NIGHT,GOLD,1.4,12)
		for i in range(8):
			var x := 74+(i%4)*71
			var v := y0+(i/4)*64
			var dye := Color(COLORS[i])
			plaque(x-28,v-22,56,43,dye,PAPER,1.5,4)
			for j in range(5):
				var u := x-20+j*10
				for h in [-13,13]:
					star(u,v+h,3.8,GOLD)
			for j in range(i+1):
				ball(x+(j-i*.5)*5,v,1.55,PAPER)
			if eased>=.97:hit("dye"+str(i),x-34,v-29,68,58,t("dye")%tx("dyes",i))

func upper_floor(f:float) -> void:
	var h := 111+194*f
	draw_texture_rect_region(UPPER,Rect2(0,314-h,360,h),Rect2(0,0,1080,846*minf(1,h/282)))
	if f>.88:
		plaque(14,297,332,19,WINE,INK,1,1)
		for i in range(27):star(24+12*i,306,6,GOLD)
		shine(180,231,35,GOLD)

func town(q:float,building:float=1.0) -> void:
	# Keep the lamp at the centre of the camera throughout the pull-out.
	var z := lerpf(lerpf(1.0,.82,building),.13,q)
	var y := 434+30*building+12*q
	pic(HILL,-60,-60,480,920)
	var spread := minf(1,q*2)
	if spread < 1:pic(SKY,0,-80,360,960,Color(1,1,1,1-spread))
	zoom=z
	shift=Vector2(180,y)-Vector2(180,434)*z
	transform()
	if q>.03:
		# Small groups along the path on both sides of the lamp.
		for house in [Vector3(-720,202,213),Vector3(-500,126,268),Vector3(-237,232,225),Vector3(365,225,246),Vector3(613,74,235),Vector3(836,28,163)]:
			var pos:Vector3=house
			pic(HOUSE,pos.x,pos.y,pos.z,pos.z*1.08,Color(.21,.31,.53,.84))
		pic(CART,452,445,133,120,Color(.53,.59,.76))
	room()
	upper_floor(building)
	keepsakes()
	family_group(16,false,true)
	zoom=1
	shift=Vector2.ZERO
	transform()
	if q>.27:
		shine(180,y,28*q,family().lightened(.23))
		ball(180,y,4*q,family().lightened(.15))
		star(180,y,(10+sin(time*3)*1.8)*q,PAPER)

func hud() -> void:
	var y := top+41
	plaque(14,y-21,113,42,NIGHT,GOLD)
	coin(36,y,11.5)
	label(money(s.cash),82,y,18,PAPER,72)
	plaque(220,y-21,126,42,NIGHT,GOLD)
	var season:int = (Life.AGES.find(s.age)+1)%4
	if s.step in ["rise","end"]:season=int(s.rest/225)%4
	label(t("age")%s.age,258,y,15,PAPER,67)
	stroke(291,y-11,291,y+11,GOLD,1)
	for j in range(3):stroke(307,y-6+j*6,330,y-6+j*6,PAPER,2.2)
	hit("menu",214,y-26,140,52,t("screen"))
	hit("menu",9,y-27,123,54,t("bank")%s.cash)
	if s.step in ["end","day"]:
		plaque(135,y-16,75,32,NIGHT)
		label(tx("seasons",season),173,y,12,PAPER,69)

func keepsakes() -> void:
	if s.decor>0:
		for x in [65,215]:
			plaque(x,228,39,22,family(),WINE,1.4,6)
			plaque(x+3,231,33,16,Color.TRANSPARENT,GOLD,.75,3)
			star(x+20,239,7,GOLD)
	if s.decor>1:
		stroke(208,447,227,410,INK,1.7)
		plaque(169,436,49,32,Color("753625"),INK,1.6,3)
		plaque(173,440,26,24,GOLD,WINE,1,3)
		for i in range(5):stroke(176,444+i*4,196,444+i*4,WINE)
		for y in [446,458]:
			ball(208,y,5,INK)
			ball(208,y,3,PAPER)
		if not s.calm:
			for i in range(3):
				var v:=fmod(time*.6+i*.33,1)
				var u:=217+v*20+sin(time*2)*5
				star(u,439-v*42,4,Color(GOLD,1-v))
	if s.decor>2:
		for i in range(22):
			var x := 20+15*i
			var y := 118+absf(sin(i*PI/7))*15
			stroke(x,110,x,y,INK,1)
			shine(x,y,15+sin(time*3+i)*3,GOLD)
			ball(x,y,4,GOLD)
			ball(x,y,2,PAPER)
