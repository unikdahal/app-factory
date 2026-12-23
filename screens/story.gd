extends "res://hands/work.gd"

func choose() -> void:
	sky()
	room()
	header(t("choice"),t("gentle") if s.gentle else t("fever"),t("choose_cost" if life.shop else "price"))
	actor(0,221,496,1.12,3)
	actor(3,102,497,.95,4)
	actor(1,161,504,.79,3)
	for j in range(2):
		var x := 96+168*j
		var y := bottom-144
		plaque(x-71,y-45,142,91,Color(NIGHT,.94),GOLD,1.5,11)
		item(j,x,y-7 if life.shop else y,67 if life.shop else 77)
		if life.shop:label(t("shoe_gain" if j==0 else "med_gain"),x,y+28,13,MINT,130)
		hit("pick"+str(j),x-73,y-50,146,105,t(Life.stories[0].acts[j].word))
		button("pick"+str(j),t(Life.stories[0].acts[j].word),x,bottom-63,148,1 if j else 0)

func day_scene() -> void:
	sky(true)
	header(t("time"),t("choose_day"))
	pic(HOUSE,0,190,360,390,Color(.64,.53,.64))
	for i in range(3):
		var p:Vector2 = DEST[i]
		var x := p.x
		plaque(x-52,p.y-66,104,146,Color("18213a"),GOLD,1.2,10)
		if i==0:
			for a in [-1,1]:
				shape([x,349,x+33*a,342,x+32*a,388,x,396],PAPER,INK,1.8)
				for v in range(6):stroke(x+6*a,358+v*6,x+25*a,354+v*6,WINE,1)
		else:actor(0 if i==1 else 4,x,409,.75,1,.63)
		var st := t(Life.PLACES[i])
		label(st,x,430,16,PAPER,92)
		hit("time"+str(i),x-54,303,108,153,st)
		if press=="me" and absf(mouse.x-x)<53 and mouse.y<458:
			ring(x,366,43,MINT,3)
	if press=="me":actor(1,mouse.x,mouse.y+37,.77,1)
	else:actor(1,180,555,.8,0)
	hit("me",132,457,96,109,t("move"))
	var b := bottom-114
	plaque(17,b-40,326,88,NIGHT,GOLD,1.2,9)
	small("quick",t("quiet"),180,bottom-38,215)
	for i in range(3):
		var x := 80+i*100
		ball(x,b-11,17,PINE)
		ring(x,b-11,17,GOLD)
		if i<s.day.size():
			star(x,b-11,12,GOLD)
			label(t(Life.PLACES[s.day[i]]),x,b+24,14,PAPER,92)
		else:label(str(i+1),x,b-11,14)
	if s.day.size()>0 and hint>0:
		caption(tx("day_end",s.day.back()),530)

func goat_scene() -> void:
	sky(true)
	room()
	var ate:bool = s.step=="rent"
	var f := 1.0 if ate or s.calm else clampf(age_time*.85,0,1)
	var chew := 1.0 if ate or s.calm else clampf((age_time-1.2)/1.6,0,1)
	var bob := sin(time*16)*minf(chew,.55)
	actor(2,259,501,1.34,2 if chew>.65 and s.goat!=0 else 3,.4)
	pic(GOAT,lerpf(-153,36,f),380+7*bob,162)
	if not ate:
		item(2,200-21*chew,443+bob*7,74-62*chew)
		for i in range(9):
			var phase := fmod(time*.85+i*.32,1)
			if chew>.16 and chew<1:box(177+sin(i*14)*23*phase,438+phase*64,6,4,PAPER)
		header(t("goat"),t("chew"))
		var y := bottom-139
		var p := mouse if press=="leaf" else Vector2(180,y)
		if press!="leaf":
			ball(p.x,p.y,39,PAPER)
			ring(p.x,p.y,39,GOLD,2)
		item(3,p.x,p.y,83)
		hit("leaf",121,y-47,118,96,t("leaf"))
		button("leaf",t("leaf"),180,bottom-60,300)
	else:
		item(2,302,398,30)
		header(t("rent"),t("rent_note" if life.shop else "rent2"))
		button("rent0",t(Life.stories[1].acts[0].word),96,bottom-70,148)
		button("rent1",t(Life.stories[1].acts[1].word),264,bottom-70,148,1)

func result_scene() -> void:
	sky(s.age!=14)
	room()
	if s.age==8:
		actor(2,254,500,1.26,1 if s.goat==0 else 3)
		pic(GOAT,47,373,164)
		item(3,190,431,42)
	else:family_group(s.age,false,true)
	var note := ""
	if s.gifts>0:note="+"+money(s.gifts)
	elif s.age==6:note=t("bought" if s.choice==0 else "bare")
	else:note=t("paid" if s.goat==0 else "saved")
	header(t(s.side),note)
	if s.age==10:
		item(4,104+sin(time*2)*11,311+cos(time*2)*19,113)
	if s.age==12:pic(CART,23,398,130)
	if s.age==14:downpour()
	button("next",t("photo"),180,bottom-63)

func cart_scene() -> void:
	sky(true)
	header(t("cart"),t("pull"))
	pic(HOUSE,48,210,286,316,Color(.63,.6,.72))
	actor(2,281,521,1.12,1,.42)
	var x := clampf(mouse.x-109,0,136) if press=="pull" else -5.0
	pic(CART,x,339,219)
	route(Vector2(92,568),Vector2(280,568))
	hit("pull",0,326,348,229,t("pull"))
	button("pull",t("cart_help"),180,bottom-65)

func house_goal() -> void:
	sky()
	room()
	family_group(16,false,true)
	header(t("build"),t("need")%(150-s.cash) if s.cash<150 else money(150))
	for i in range(31):
		stroke(30+i*10,191,34+i*10,191,PAPER,2)
	if s.cash>=150:
		button("room",t("buy")+"  ·  "+money(150),180,bottom-83)
		small("earn",t("earn"),180,bottom-31)
	else:button("earn",t("earn"),180,bottom-65)

func photo(which:int,archive:bool=false) -> void:
	var data:Dictionary = s.photos[which]
	sky()
	box(0,-80,360,960,Color(NIGHT,.54))
	var b := top+104
	var h := minf(480,bottom-b-148)

	plaque(21,b+5,318,h,INK,INK,1,3)
	plaque(20,b,318,h,PAPER,Color("cb9b66"),1.2,3)
	plaque(29,b+9,300,h-75,Color("243551"),WINE,1.5,3)
	label(t("photo_title"),180,b+33,21,GOLD,260)
	for x in [73,286]:star(x,b+32,5,GOLD)
	var k := minf(.805,(h-128)/(576 if which==5 else 380))
	zoom = k
	shift = Vector2(180,b+h-73)-Vector2(180,580)*k
	transform()
	room(0,true,data.age)
	if which==5: upper_floor(1)
	family_group(data.age,which==1,true)
	if which==2:item(4,92,353,77)
	if which==3:pic(CART,22,410,130)
	if which==4:item(5,215,248,46)
	zoom=1
	shift=Vector2.ZERO
	transform()
	label(t("card")%[data.age,data.cash],180,b+h-47,13,RED,285)
	label(tx("captions",which),180,b+h-23,15,INK,290)
	if archive:
		button("prev","‹",48,bottom-70,57,1)
		button("album",t("photos"),180,bottom-70,183)
		button("after","›",312,bottom-70,57,1)
	else:
		caption(tx("future",which),bottom-111)
		button("next",t("next" if which<5 else "continue"),180,bottom-55)
	if flash>0 and not s.calm:box(0,-80,360,960,Color(PAPER,flash))

func rise_scene() -> void:
	var intro:bool = s.step=="rise"
	var v := age_time if intro else view
	var q := smoothstep(.75,4.0,v)*(1-smoothstep(6,9,v)) if intro else v
	if s.calm and intro:q=1.0
	town(q,smoothstep(0,.8,v) if intro else 1.0)
	if life.shop:
		if intro:
			if age_time>2:small("photo",t("back_shop"),180,bottom-56)
		else:
			if view>.05:caption(t("rise"),bottom-129)
			button("leave",t("back_shop"),180,bottom-63)
			hit("zoom",307,263,52,277,t("room_view"))
			stroke(337,299,337,493,NIGHT,9)
			stroke(337,299,337,493,GOLD,2)
			for i in range(5):ball(337,299+48.5*i,4,PAPER)
			ball(337,493-194*view,10,RED)
			ring(337,493-194*view,10,GOLD,2)
	elif intro:
		if age_time>8.6 or s.calm:button("photo",t("photo"),180,bottom-62)
		elif age_time>3:small("photo",t("quick"),180,bottom-56)
	else:
		if view>.02:
			caption(t("rise"),bottom-129)
			button("return",t("return"),180,bottom-65)
		else:
			if s.decor<Life.PRICES.size():
				var cost:int = Life.PRICES[s.decor]
				var name_of_item := tx("wishes",s.decor)
				if cost<=s.cash:
					button("wish",t("wish_label")%[name_of_item,cost],180,bottom-133,315,1)
				else:
					caption(t("wish_need")%[name_of_item.capitalize(),cost-s.cash],bottom-141)
					box(31,bottom-125,298,3,INK)
					box(31,bottom-125,298*float(s.cash)/cost,3,GOLD)
			else:caption(t("ended"),bottom-141)
			if hint>0:
				if sequence_message=="wish" and s.decor>0:caption(tx("bought_home",s.decor-1),top+94)
				elif sequence_message=="tin":
					caption(t("cup_stars")%[s.stars,s.star_best],top+94)
					for j in range(5):
						ball(104+j*38,top+138,14,NIGHT)
						star(104+j*38,top+138,11,GOLD if j<s.stars else Color("645879"))
			button("earn",t("sale"),96,bottom-68,148)
			button("view",t("room_view"),264,bottom-68,148,1)
		hit("zoom",307,263,52,277,t("room_view"))
		stroke(337,299,337,493,NIGHT,9)
		stroke(337,299,337,493,GOLD,2)
		for i in range(5):ball(337,299+48.5*i,4,PAPER)
		ball(337,493-194*view,10,RED)
		ring(337,493-194*view,10,GOLD,2)
