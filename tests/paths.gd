extends SceneTree
# Optional, deterministic stress run. Use the editor binary with assertions enabled.
const Life = preload("res://rules/life.gd")
var random:=RandomNumberGenerator.new()
var photos:=0
var stalls:=0
var extra:=0
var low:=9999
var high:=0
var memories:Dictionary={}
var paid:=0
var kept:=0
var rejected:=0
var max_tea:=0

func tea(game,score:float) -> void:
	var s:Dictionary=game.s
	while s.step=="tea":
		s.fill=clampf(float(s.target)+(.5-score)*1.36,.081,1)
		assert(game.act("cup"))
		assert(game.act("tin"))
		assert(not game.act("tin"))

func play(j:int) -> void:
	var g:=Life.new()
	g.transient=true
	var s:Dictionary=g.s
	assert(g.act("pot"))
	assert(g.act("dye",random.randi_range(0,7)))
	tea(g,random.randf())
	var shoe:int=random.randi_range(0,1)
	var rent:int=random.randi_range(0,1)
	var base_cash:=0
	var side_income:=0
	var difficulty:=.3 if j%3==0 else random.randf()
	for a in range(6):
		assert(s.age==6+2*a and s.step=="day")
		if j%5==0:g.act("quick")
		else:
			for slot in range(3):
				var place:=random.randi_range(0,2)
				assert(g.act("time",place))
				if random.randf()<.11:g.act("answer",random.randi_range(0,2))
				assert(g.act("quick"))
		assert(s.day.size()==3)
		match a:
			0:
				assert(g.act("pick",shoe))
				if j%3==0:
					assert(g.act("back"))
					assert(g.act("pick",shoe))
				assert(g.act("give"))
				assert(s.cash==10)
				assert(s.memories[0]==[6,"bought" if shoe==0 else "bare"])
			1:
				assert(g.act("leaf"))
				var prior:int=s.cash
				assert(g.act("rent",rent))
				assert(prior-s.cash==(30 if rent==0 else 0))
				assert(s.memories[1]==[8,"paid" if rent==0 else "saved"])
				assert(g.minimum_offer()==(360 if rent==0 else 400))
			2,3,4:
				for v in range([9,6,8][a-2]):
					assert(not g.act("part",v+1))
					assert(g.act("part",v))
			5:
				assert(g.act("pull"))
				base_cash=s.cash
				assert(not g.act("bid",501))
				while not s.stall:
					var offer:int=20*random.randi_range(1,25) if s.tries<3 else g.minimum_offer()
					assert(g.act("bid",offer))
					if not s.stall:
						assert(base_cash==s.cash)
						rejected+=1
				assert(base_cash==s.cash+s.price)
				stalls+=1
				tea(g,difficulty)
				while s.cash<150:
					assert(g.act("earn"))
					tea(g,difficulty)
					side_income+=1
					assert(side_income<10)
				if side_income>0:extra+=1
				max_tea=maxi(max_tea,side_income)
				assert(g.act("room"))
				assert(g.act("photo"))
		if s.step=="result":assert(g.act("next"))
		assert(s.step=="photo")
		assert(s.photos.size()==a+1)
		assert(s.photos[a].age==s.age and s.photos[a].cash==s.cash)
		photos+=1
		assert(g.act("next"))
	assert(s.room and s.stall and s.finished and s.step=="end")
	assert(s.cash>=0 and s.photos[0].choice==shoe and s.photos[1].goat==rent)
	low=mini(low,s.cash)
	high=maxi(high,s.cash)
	if rent==0:paid+=1
	else:kept+=1
	var key:=str(shoe)+"-"+str(rent)
	memories[key]=memories.get(key,0)+1

func _init() -> void:
	if not OS.is_debug_build():
		quit(2)
		return
	random.seed=187136
	for j in range(10000):
		play(j)
		if (j+1)%500==0:print("Runs ",j+1)
	print("PASS 10000 chapter paths. Photos ",photos,", stalls ",stalls,", extra rounds needed ",extra,", max extra ",max_tea,", cash ",low," to ",high,", rejected offers ",rejected,", paid ",paid,", kept ",kept,", combinations ",memories)
	quit()
