extends "res://world/room.gd"
const KETTLE = preload("res://art/kettle.png")
const THREAD := [Vector2(180,274),Vector2(227,317),Vector2(284,362),Vector2(232,413),Vector2(180,482),Vector2(128,413),Vector2(76,362),Vector2(133,317),Vector2(180,364)]
const FRUITS := [2,0,1,0,2,1]
const ROOF := [2,5,0,7,3,6,1,4]

func counter() -> void:
	sky(true)
	box(0,180,360,420,Color("0e263d",.22))
	for x in [17,330]:
		plaque(x,185,14,374,WINE,INK,1.6,3)
		stroke(x+4,205,x+4,546,GOLD,.9)
	for j in range(10):
		var a := j*36
		var col := PAPER if j%2 else RED
		ball(a+18,245,18,INK)
		ball(a+18,245,16.6,col)
		box(a,120,36,126,col)
		stroke(a,120,a,247,WINE,1)
		star(a+18,248,6,RED if j%2 else GOLD)
	box(0,492,360,69,Color("a84c2f"))
	for i in range(4):
		stroke(0,494+i*19,360,494+i*19,WINE)
		stroke(0,496+i*19,360,496+i*19,Color("db7840"),1)
	box(0,559,360,241,PINE)
	for i in range(26):
		star(i*15,570,6,GOLD)
		star(i*15+7,570,3,MINT)
	stroke(0,560,360,560,INK,3)
	stroke(0,581,360,581,INK,3)
	if s.stall:
		stroke(0,587,360,587,family(),8)
	for j in range(10):box(17+j*36,594,3,274,Color(INK,.18))

func pour_scene() -> void:
	counter()
	var n:int = (s.cups-(1 if s.step=="coin" else 0))
	var who:int = [4,2,3,0,4][n]
	if s.step=="coin":
		actor(who,179,517,1.77,1 if s.record>=75 else 0,.9)
		header(t("clink") if s.side=="first" and s.cups==1 else t("perfect" if s.record>93 else ("close" if s.record>=75 else ("more" if s.short else "again"))),t("coin"))
		var p := mouse if press=="tin" else Vector2(248,414+4*sin(time*3))
		if press!="tin":route(Vector2(243,458),Vector2(202,491),0)
		pic(TIN,116,469,128)
		if press=="tin": shine(180,504,52,MINT)
		shine(p.x,p.y,43)
		coin(p.x,p.y,23)
		label("+"+money(s.gifts),180,bottom-112,27,GOLD)
		hit("tin",184,357,125,113,t("coin"))
		hit("tin",95,468,169,100,t("coin"))
		button("tin",t("take"),180,bottom-59,240)
		return
	var full:bool = s.fill>s.target+.09
	actor(who,286,494,1.29,3 if full else (1 if absf(s.fill-s.target)<.06 else 0))
	var tilt := .69 if pouring else .14
	var pos := Vector2(178,377-drift)
	transform(pos,1,tilt)
	pic(KETTLE,-124,-31,137)
	transform()
	if not s.calm:
		for i in range(6):
			var phase := fmod(time*.58+i*.17,1)
			ball(141+sin(i+time)*8,319-48*phase,2+phase*5,Color(PAPER,.37-.37*phase))
	if pouring:
		stroke(178,377-drift,180,516-s.fill*107,Color("904326"),7)
		stroke(178,377-drift,180,516-s.fill*107,Color("f7a749"),3)
		for j in range(5):
			var v := fmod(8*time+.2*j,1)
			ball(177+sin(time*12+j)*3,377-drift+v*(138+drift-s.fill*107),1.85,PAPER)
	box(132,518,99,8,WINE)
	shape([136,406,224,406,215,518,145,518],Color("a8f5fa",.46),NIGHT,3)
	var level:float = 514-104*s.fill
	var w:float = 30+9*s.fill
	if s.fill>0:
		shape([180-w,level,180+w,level,210,514,150,514],Color("b65623"),WINE,1)
		for i in range(16):
			ball(181-w+i*(w*2-3)/15,level,2.85+sin(time*8+i)*.68,PAPER)
	stroke(145,413,152,509,Color("ffffff",.7),2.4)
	stroke(133,405,227,405,PAPER,4)
	var y:float = 514-s.target*104
	plaque(71,y-15,39,30,NIGHT,GOLD,1.5,4)
	star(90,y,10,GOLD)
	stroke(106,y,233,y,INK,4)
	stroke(106,y,233,y,GOLD,2)
	var intro := t(s.side) if s.cups==0 and age_time<3.4 else t("cup")%[s.cups+1,life.cups_needed()]
	if s.side=="play" and s.cups>0: intro=t("run")%[s.cups+1,s.stars]
	header(t("tea"),t("tap_fill" if s.taps else "pour"),intro)
	if bottom>757 and not life.shop:
		for i in range(life.cups_needed()):
			var x := 180+(i-(life.cups_needed()-1)*.5)*36
			shape([x-9,615,x+9,615,x+6,635,x-6,635],GOLD if i<=n else PINE,PAPER,1.3)
			if n==i:star(x,625,5,WINE)
	hit("pour",21,270,220,276,t("pour"))
	button("pour",t("stop") if pouring else t("tap" if s.taps or tap_count>0 else "hold"),180,bottom-82,302)
	if life.shop:small("leave",t("back_shop"),180,bottom-29)
	else:small("auto",t("help_tea") if not s.stall else t("fill"),180,bottom-29)
	if s.finished and not life.shop: small("finish",t("finish"),310,bottom-29,80)

func bundle(x:float,y:float,n:int) -> void:
	var h := mini(9,ceili(n/50.0))
	for i in range(h):
		plaque(x-44+i,y-21-2*i,88,42,PINE,INK,1.5,3)
	var v := y-h*2
	plaque(x-44+h,v-21,88,42,Color("a9dbac"),PINE,2,3)
	plaque(x-40+h,v-17,80,34,Color.TRANSPARENT,PINE,1,2)
	for u in [-29,29]:star(x+h+u,v,8,PINE)
	label(money(asking_price(n)),x+h,v,14,PINE,61,false)

func asking_price(n:int) -> int:
	return n*100 if life.shop and s.step=="offer" else n

func spend() -> void:
	sky(false)
	room()
	var haggle:bool = s.step=="offer"
	if haggle and s.tries==3:amount=life.minimum_offer()
	var costly:bool = amount>=life.minimum_offer()
	var mood:int = 1 if costly else (2 if amount<200 else 3)
	actor(2 if haggle else 0,179,489,1.5,mood if haggle else (1 if amount>=50 else 3),.30+amount/(740.0 if haggle else 80.0))
	if haggle:
		var title := t("cart_price" if life.shop else "offer")
		if s.tries==1: title=t("price2")%asking_price(life.minimum_offer()+40)
		if s.tries==2: title=t("offer_tip")%asking_price(life.minimum_offer())
		if s.tries==3:
			header(t("last_price"),money(asking_price(life.minimum_offer())))
			pic(TIN,103,479,154)
			bundle(177,492,life.minimum_offer())
			button("bid",t("pay_last")%asking_price(life.minimum_offer()),180,bottom-63)
			return
		header(title,t("hint2" if s.goat==0 else "hint"),t("tries")%(s.tries+1))
	else:
		item(s.choice,259,397,63)
		header(t("give"),t("spend"),t("back_note"))
	var y:float = 527-100.0*amount/(500.0 if haggle else 50.0)
	pic(TIN,103,479,154)
	bundle(176,y,amount if amount>0 else (10 if haggle else 50))
	hit("note",91,372,178,216,t("note"))
	if haggle:
		var by := bottom-65
		caption(t("deal"),minf(628,by-48))
		button("less","−",45,by,56,1)
		button("bid",t("bid")%asking_price(amount),180,by,194)
		button("more","+",315,by,56,1)
	else:
		button("give",t("give"),180,bottom-81)
		small("back",t("back"),180,bottom-31)

func fruit(i:int,x:float,y:float,k:float=1) -> void:
	var col:Color = [GOLD,RED,Color("f67a29")][i]
	var r := k*20
	stroke(x,y-15*k,x+5*k,y-28*k,INK,3*k)
	shape([x,y-21*k,x-7*k,y-31*k,x-19*k,y-29*k,x-10*k,y-20*k],MINT,PINE)
	if i==1:
		for d in [-1,1]:ball(x+7*d*k,y,r*.83,INK)
		for d in [-1,1]:ball(x+7*d*k,y,r*.76,col)
	else:
		ball(x,y,r,INK)
		ball(x,y,r-1.7,col)
		if i==0:ball(x+9*k,y-5*k,r*.72,col)
	star(x-6*k,y-r*.32,r*.29,PAPER)

func repair() -> void:
	sky(true)
	var j:int = s.progress
	match s.step:
		"kite":
			header(t("kite"),t("sew"))
			item(4,180,392,319)
			stroke(180,489,191,528,PAPER,2)
			for v in range(3):
				var y := 500+v*14
				shape([167,y,183,y+4,170,y+8],RED)
				shape([199,y,183,y+4,197,y+8],RED)
			for i in range(9):
				var p:Vector2 = THREAD[i]
				if i>0 and i<j:
					var b:Vector2 = THREAD[i-1]
					stroke(b.x,b.y,p.x,p.y,INK,5)
					stroke(b.x,b.y,p.x,p.y,PAPER,2.7)
				ball(p.x,p.y,10,NIGHT)
				ball(p.x,p.y,5,MINT if i<j else PAPER)
				if i==j:
					ring(p.x,p.y,17+sin(time*5)*2,GOLD,3)
					shine(p.x,p.y,21)
					hit("stitch",p.x-30,p.y-30,60,60,t("step")%(i+1))
		"load":
			header(t("load"),t("tap_fruit" if s.taps else "pack"))
			pic(CART,4,240,352)
			for i in range(3):
				var x := 72+108*i
				plaque(x-45,423,90,57,Color("d38845"),INK,2.4,4)
				for a in range(5):
					stroke(x-42,431+a*9,x+42,431+a*9,WINE,.96)
				fruit(i,x,455,.9)
				hit("basket"+str(i),x-49,397,98,102,tx("baskets",i))
			for i in range(j):
				fruit(FRUITS[i],66+FRUITS[i]*108+(i%2)*12,410,.52)
			var p := mouse if press=="fruit" else Vector2(180,329)
			ball(p.x,p.y,39,PAPER)
			ring(p.x,p.y,39,GOLD,2.6)
			fruit(FRUITS[j],p.x,p.y,1.2)
			hit("fruit",127,277,106,103,t("pack"))
		"tiles":
			room()
			header(t("tiles"))
			caption(t("tap_roof" if s.taps else "repair"),bottom-146)
			for i in range(8):
				var x := 86+(i%4)*62
				var y := 243+(i/4)*38
				if ROOF.find(i)>=j:
					plaque(x-24,y-14,48,28,NIGHT,GOLD if i==ROOF[j] else INK,2,4)
					if i==ROOF[j]:
						star(x,y,9+sin(time*5)*2,GOLD)
						hit("fit",x-28,y-22,56,44,t("repair"))
			var p := mouse if press=="tile" else Vector2(180,456)
			ball(p.x,p.y,48,PAPER)
			item(5,p.x,p.y,100)
			hit("tile",119,393,122,118,t("repair"))
	var count:int = {"kite":9,"tiles":8,"load":6}[s.step]
	plaque(52,bottom-95,256,52,NIGHT,GOLD)
	for i in range(count):
		var x := 180.0+(i-(count-1)*.5)*24
		ball(x,bottom-69,7,GOLD if i<j else PINE)
		ring(x,bottom-69,7,PAPER)
		if i<j: star(x,bottom-69,5,WINE)

func task_scene() -> void:
	var d:Dictionary = s.task
	var y := bottom-66
	sky(true)
	var sub := tx("tasks",int(d.place))
	match d.place:
		0:
			header(sub,tx("count",d.ask))
			plaque(17,249,326,290,Color("87412a"),INK,2.4,11)
			plaque(23,255,314,278,PINE,GOLD,1,8)
			for i in range(d.board.size()):
				var x := 72+72*(i%4)
				var v:float = 394+(i/4-(d.board.size()/4-1)*.5)*62
				var correct:bool = d.ask==d.board[i]
				if d.show and correct:ring(x,v,27.5,GOLD,1.6)
				fruit(d.board[i],x,v,1 if not d.show or correct else .7)
			for i in range(3):
				button("ans"+str(i),str(d.numbers[i]),76+i*104,568,92,3 if d.previous==i else 0)
		1:
			header(sub,t("pack_order"))
			var who:int=[2,1,4,3,0,2][d.round]
			actor(who,90,414,1.21,3 if d.show else 1,.66)
			plaque(138,300,199,83,PAPER,WINE,2,11)
			var w:float = 177.0/d.board.size()
			for i in range(d.board.size()):
				var x:float=149+w*(i+.5)
				if i<d.done.size():
					ball(x,343,w*.41,PINE)
					star(x,343,w*.33,GOLD)
				else:
					if i==d.done.size():ring(x,343,w*.49,RED,2)
					fruit(d.board[i],x,343,w*.016)
			plaque(10,409,340,158,Color("ae4a2c"),INK,2,5)
			for i in range(3):
				var x := 75+i*105
				plaque(x-44,435,88,101,PAPER,WINE,1.5,9)
				fruit(i,x,487,1.29)
				hit("ans"+str(i),x-49,415,98,143,tx("baskets",i))
		2:
			header(sub,t("find"))
			var cols:int = 3 if d.total in [3,6] else 4
			var rows := ceili(d.board.size()/float(cols))
			var cell:float = minf(316.0/cols,319.0/rows)
			for i in range(d.board.size()):
				var x:float=180+cell*((i%cols)-(cols-1)*.5)
				var v:float=411+cell*((i/cols)-(rows-1)*.5)
				var h := cell-7
				var exposed:bool = i in d.open or i in d.done or d.show
				var done:bool = i in d.done
				plaque(x-h/2,v-h/2,h,h,MINT if done else (PAPER if exposed else NIGHT),GOLD if not done else PINE,2,7)
				if exposed:
					item(d.board[i],x,v,h*.84)
				else:
					ring(x,v,h*.29,GOLD)
					star(x,v,h*.24,family().lightened(.16))
					star(x,v,h*.12,PAPER)
				hit("ans"+str(i),x-cell*.5,v-cell*.5,cell,cell,tx("pairs",d.board[i]) if exposed else t("hidden")%(i+1))
	if bottom>=778 and hint>0 and d.place!=2:
		caption(t("retry" if d.show else "answered"),629)
	plaque(18,y-28,324,57,NIGHT,GOLD,1.3,10)
	for i in range(d.total):
		var x := 40+i*23
		ball(x,y,8,PINE if i>=d.round else GOLD)
		ring(x,y,8,PAPER)
		if i<d.round:star(x,y,6,WINE)
	button("quick",t("back_shop" if life.shop else "help"),250,y,164,1,46)

func exchange(who:int,f:float) -> void:
	sky()
	room()
	var cash:int = s.price*(100 if life.shop else 1) if who==2 else 50
	header(t("fare")%cash if who==2 else t("give"))
	var p := smoothstep(0,.65,f)
	actor(who,179,489,1.5,1,.35+.55*p)
	pic(TIN,103,479,154)
	bundle(178+p*56,487-90*p,cash)
	if p>.56:
		ball(238,394,9,INK)
		ball(238,394,7,Color(SKIN[who]))
		for j in range(4):star(231+36*cos(j*PI*.5),391+32*sin(j*PI*.5),5,GOLD)
