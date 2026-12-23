extends SceneTree
const Life=preload("res://rules/life.gd")
var bad:=false

func check(ok:bool,why:String) -> void:
	if not ok:
		bad=true
		push_error(why)

func open_market() -> RefCounted:
	var g:=Life.new()
	g.transient=true
	g.open_shop()
	g.act("pot")
	g.act("dye",1)
	return g

func _init() -> void:
	var life=open_market()
	check(life.s.step=="shop" and life.s.cash==0,"Entrance")
	check(not life.act("upgrade",1) and not life.act("story"),"Money gate")
	for j in range(3):life.act("sell",0)
	check(life.s.cash==10 and life.s.market.orders==1,"Service + tip")
	check(life.act("upgrade",0) and life.shop.value(0)==4,"Better kettle")
	life.act("game",0)
	life.s.fill=.74
	life.act("cup")
	check(life.s.step=="shop" and life.s.market.special==8,"Perfect cup")
	life.act("upgrade",1)
	var orders:int=life.s.market.orders
	check(life.act("order") and life.s.market.orders==orders+1,"Complete order")
	var before:int=life.s.cash
	life.tick(900)
	check(life.s.cash==before+1800 and life.s.rest==0,"Active year")
	life.s.last=100
	life.away(100+86400)
	check(life.s.away==98 and life.s.age==6,"20x away")
	life.act("collect")
	for p in range(1,4):
		life.act("game",p)
		while life.s.step=="task":
			var d:Dictionary=life.s.task
			if p==1:life.act("answer",d.numbers.find(d.answer))
			if p==2:life.act("answer",d.board[d.done.size()])
			if p==3:
				var first:int=0
				while first in d.done:first+=1
				life.act("answer",first)
				life.act("answer",d.board.find(d.board[first],first+1))
		check(life.s.market.wins==p+1,"Games")
	for variant in range(6):run(variant)
	if not bad:print("PASS market orders, purchases, house, games, stories, cart, room, calendar")
	quit(int(bad))

func run(v:int) -> void:
	var g=open_market()
	var s:Dictionary=g.s
	var shop=g.shop
	var seconds:=0.0
	var points:=[]
	var i:=0
	while not s.finished and seconds<3500:
		if shop.enough():
			points.append(roundi(seconds))
			g.act("story")
			match s.step:
				"choice":
					g.act("pick",v%2)
					g.act("give")
				"goat":
					g.act("leaf")
					g.act("rent",v%2)
				"kite","load","tiles":
					while s.step!="shop":g.act("part",s.progress)
				"cart":
					g.act("pull")
					check(not g.act("bid",550),"Bid too high")
					g.act("bid",g.minimum_offer())
				"rise":g.act("photo")
			if s.step!="shop":
				check(false,"stuck "+s.step)
				break
			seconds+=6
			g.tick(6)
			continue
		var options:=[0,1,2,3] if v<4 else [0,1]
		var delay:float=[.33,.5,.67,.45,.4,.375][v]
		seconds+=delay
		g.tick(delay)
		shop.sell(s.market.want if v!=3 else 0)
		var pick:int=-1
		for j in options:
			if shop.price(j)>0 and (pick<0 or shop.price(j)<shop.price(pick)):pick=j
		if pick>=0 and shop.price(pick)<=s.cash and (not s.stall or shop.price(pick)<50000):
			g.act("upgrade",pick)
			seconds+=.8
			g.tick(.8)
		i+=1
	check(s.finished and s.room and s.photos.size()==6 and s.memories.size()==3,"full path "+str(v))
	print(v," ",points,"  ",s.market.levels,"  sales ",i)
