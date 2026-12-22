extends SceneTree
const Life = preload("res://rules/life.gd")
var count := 0
var low := 9999
var high := 0
func check(ok:bool,message:String) -> void:
	if not ok:
		printerr(message)
		quit(1)
		assert(false,message)
	count+=1

func play(id:int,full:bool=false) -> Dictionary:
	var l:=Life.new()
	l.transient=true
	var s:Dictionary=l.s
	l.act("pot")
	l.act("dye",id%8)
	for j in range(3):
		s.fill=.5
		l.act("cup")
		l.act("tin")
	check(s.cash==60 and s.step=="day","First earnings")
	for index in range(6):
		if full:
			for j in range(3):
				l.act("time",j)
				var turns := 0
				while s.step=="task":
					turns+=1
					check(turns<60,"No stalled activities")
					var d:Dictionary=s.task
					match j:
						0:
							check(d.board.count(d.ask)==d.answer,"Count matches image")
							l.act("answer",d.numbers.find(d.answer))
						1:l.act("answer",d.board[d.done.size()])
						2:
							var pos:=0
							while pos in d.done:pos+=1
							if d.open.size()>0:pos=d.board.find(d.board[pos],pos+1)
							l.act("answer",pos)
		else:l.act("quick")
		match index:
			0:
				l.act("pick",id%2)
				l.act("back")
				l.act("pick",id%2)
				l.act("give")
				check(s.cash==10,"Exactly one payment")
				check(not l.act("give"),"No duplicate charge")
			1:
				l.act("leaf")
				l.act("rent",(id/2)%2)
			2,3,4:
				for part in range([9,6,8][index-2]):l.act("part",part)
			5:
				l.act("pull")
				check(not l.act("bid",501),"No overpayment")
				for n in range(3):
					if s.step=="offer":l.act("bid",20+((id/4)%25)*20)
				if s.step=="offer":
					check(s.tries==3 and not l.act("bid",5),"No price change without approval")
					l.act("bid",l.minimum_offer())
				check(s.stall and s.step=="tea","Bir offers help")
				var guard:=0
				while s.step=="tea" or s.cash<150:
					if s.step=="build":l.act("earn")
					s.fill=.08 if id%3 else s.target
					l.act("cup")
					l.act("tin")
					guard+=1
					check(guard<16,"Fair path")
				l.act("room")
				l.act("photo")
		if s.step=="result":l.act("next")
		check(s.step=="photo" and s.photos.size()==index+1,"Photo count at "+str(index))
		l.act("next")
	check(s.step=="end" and s.cash>=0 and s.room and s.stall,"Chapter complete")
	low=mini(low,s.cash)
	high=maxi(high,s.cash)
	return s

func _init() -> void:
	for j in range(100):
		var s:=play(j,j<8)
		if j<8:
			check(s==play(j,true),"Same actions, same result")
	var p:=Life.new()
	p.transient=true
	p.s=play(3)
	var s:Dictionary=p.s
	var prior:int=s.cash
	p.tick(899)
	check(s.cash==prior,"No early annual income")
	p.tick(1)
	check(s.cash==prior+500,"900 seconds per year")
	p.away(100000)
	p.away(100000+86400)
	check(s.away==27 and s.rest==0 and s.age==16,"20x away")
	p.act("collect")
	p.away(1)
	check(s.away==0,"No clock rollback income")
	p.away(100000+86400*51)
	check(s.away==250 and s.visits==3,"Away cap")
	p.act("collect")
	check(not p.act("collect"),"No duplicate collection")
	for price in Life.PRICES:
		var balance:int=s.cash
		check(p.act("wish") and s.cash==balance-price,"Decorations charged once")
	check(not p.act("wish"),"No fourth spend")
	for limit in [3,5,1]:
		p.act("earn")
		for i in range(5):
			s.fill=s.target
			s.guided=i>=limit
			p.act("cup")
			p.act("tin")
		check(s.stars==limit and s.step=="end","Only self-poured cups count as stars")
	check(s.star_best==5,"Remember best five-cup round")
	print("PASS ",count," checks. 100 paths. Ending cash ",low,"–",high,".")
	quit()
