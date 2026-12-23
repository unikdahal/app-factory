extends RefCounted
# One transaction per action. Rendering and the wall clock never make choices.
const Shop = preload("res://rules/shop.gd")
var shop:Shop
const Day = preload("res://rules/day.gd")
const ACTIVE_YEAR := 900
const AWAY_YEAR := 365 * 86400 / 20
const PROFIT := 500
const PRICES := [80,200,400]
const AGES := [6,8,10,12,14,16]
const PLACES := ["school","mother","friend"]
const NEXT := ["choice","goat","kite","load","tiles","cart"]
const STEPS := ["shop","rain","cloth","tea","coin","choice","give","result","photo","day","task","goat","rent","kite","load","tiles","cart","offer","build","rise","end"]
const FILE := "user://room_"
static var stories: Array = JSON.parse_string(FileAccess.get_file_as_string("res://stories/childhood.json"))
var s: Dictionary
var transient := false
var failed := false
var browser_save:Variant=null

func _init() -> void:
	s = {"version":1,"step":"rain","age":6,"colour":0,"cash":0,"cups":0,"best":0,"decor":0,"rounds":0,
		"stars":0,"star_best":0,"guided":false,"fill":0.0,"choice":-1,"goat":-1,"tries":0,"offer":0,"price":0,
		"task":{},"progress":0,"day":[],"photos":[],"memories":[],"skills":[0,0,0],
		"room":false,"stall":false,"finished":false,"away":0,"last":0,
		"active":0.0,"rest":0.0,"breakdown":0,"side":"","target":0.74,
		"sound":true,"calm":false,"buzz":true,"large":1.0,"taps":false,"gentle":false,
		"visits":0,"visitor_day":0,"short":false,"gifts":0,"record":0}

func open_shop() -> void:
	shop=Shop.new(s)
	if s.version==2:return
	# Keep existing progress, including photos, choices and money in hand.
	s.version=2
	if s.step=="coin":s.cash+=s.gifts
	if s.step in ["photo","result"]:finish_year()
	elif s.step in ["cart","offer"] and s.cash<50000:
		s.market.gross=shop.target()
		step("shop")
	elif s.step in ["day","task","tea","coin","build","end"]: step("shop")
	if s.age>6:
		s.market.levels[0]=mini((s.age-6)/2+1,6)
		s.market.levels[1]=(s.age-6)/2
		shop.next_order()
	if s.finished:
		s.market.levels[2]=mini(3,s.decor)
		s.market.levels[3]=mini(3,s.decor)

func finish_year() -> void:
	make_photo()
	if s.age==16:s.finished=true
	else:s.age+=2
	s.day=[]
	s.market.gross=0
	s.market.special+=8
	shop.next_order()
	if s.age==8:s.market.want=1
	if s.age==12:s.market.want=2
	step("shop")

func valid_record(data:Variant) -> bool:
	return data is Dictionary and data.get("step") in STEPS and data.get("age") in AGES and typeof(data.get("cash")) == TYPE_INT and data.cash >= 0

func load_game() -> void:
	# The Web filesystem syncs asynchronously. The small local record also
	# covers an immediate refresh during the last IndexedDB transaction.
	var latest:Dictionary={}
	if OS.has_feature("web"):
		browser_save=JavaScriptBridge.get_interface("roomStorage")
		if browser_save:
			var encoded:String=browser_save.read()
			if encoded.length()>0 and encoded.length()<524288:
				var snapshot:Variant=Marshalls.base64_to_variant(encoded,false)
				if valid_record(snapshot):latest=snapshot
	for suffix in ["new","0","1","2"]:
		var f := FileAccess.open(FILE+suffix,FileAccess.READ)
		if f == null or f.get_length() < 8: continue
		var data:Variant=f.get_var(false)
		if not valid_record(data):continue
		if latest.is_empty() or data.get("revision",0)>latest.get("revision",0):
			latest=data
		if not OS.has_feature("web"):break
	s.merge(latest,true)

func save_game() -> void:
	if transient:return
	if OS.has_feature("web"):
		s.revision=int(s.get("revision",0))+1
		if browser_save:browser_save.write(Marshalls.variant_to_base64(s,false))
	var f := FileAccess.open(FILE+"new",FileAccess.WRITE)
	if not f:
		failed = true
		return
	f.store_var(s)
	f.flush()
	failed = f.get_error() != OK
	f.close()
	if failed: return
	var dir := DirAccess.open("user://")
	for i in [2,1,0]:
		var a := "room_"+(str(i-1) if i else "new")
		if dir.file_exists(a):
			if dir.rename(a,"room_"+str(i)) != OK:
				failed = true
				break
	# Flush the completed rotation to IndexedDB before a reload.
	if OS.has_feature("web"): JavaScriptBridge.force_fs_sync()

func tick(dt:float) -> void:
	s.active += dt
	if shop:
		shop.tick(dt)
		s.rest=fmod(s.rest+dt,ACTIVE_YEAR)
		return
	if s.stall:
		s.rest += dt
		if s.rest >= ACTIVE_YEAR:
			s.rest -= ACTIVE_YEAR
			s.cash += PROFIT
			save_game()

func away(now:int) -> void:
	if shop and s.last and now>s.last:
		# 20 simulated seconds per real second, including partial coins.
		# Income stops after half a game year. No story can resolve offline.
		var seconds:=mini(now-s.last,AWAY_YEAR/2)
		var units:int=seconds*ACTIVE_YEAR*shop.rate()+s.market.away_time
		s.market.away_time=units%AWAY_YEAR
		s.away+=units/AWAY_YEAR
		s.rest=fmod(s.rest+seconds*float(ACTIVE_YEAR)/AWAY_YEAR,ACTIVE_YEAR)
		if s.stall and s.visitor_day and now/86400>s.visitor_day:
			s.visits=mini(3,s.visits+now/86400-s.visitor_day)
			s.visitor_day=now/86400
	elif s.last and now > s.last and s.stall:
		var seconds := mini(now-s.last,AWAY_YEAR/2)
		var units:int = seconds*PROFIT + s.breakdown
		s.away = mini(PROFIT/2,s.away+units/AWAY_YEAR)
		s.breakdown = units%AWAY_YEAR if s.away<PROFIT/2 else 0
		var day:int = now/86400
		if s.visitor_day and day > s.visitor_day:
			s.visits = mini(3,s.visits+day-s.visitor_day)
		s.visitor_day = maxi(day,s.visitor_day)
	s.last = maxi(s.last,now)
	save_game()

func remember(key:String) -> void:
	s.memories.append([s.age,key])
	if s.memories.size()>8:s.memories.pop_at(3)

func step(name:String) -> void:
	assert(name in STEPS)
	s.step = name
	s.progress = 0
	s.fill = 0.0

func make_photo() -> void:
	var i := AGES.find(s.age)
	if s.photos.size() == i:
		s.photos.append({"age":s.age,"goat":s.goat,"choice":s.choice,"room":s.room,"colour":s.colour,"cash":s.cash,"day":s.day.duplicate()})
	step("photo")

func result(key:String,reward:int=0) -> void:
	s.cash += reward
	s.side = key
	s.gifts = reward
	step("result")

func start_tea(key:String) -> void:
	s.side = key
	s.cups = 0
	s.stars = 0
	s.guided = false
	s.target = 0.74 if key!="play" else target_level()
	step("tea")

func target_level() -> float:
	return .46+float(posmod(11*s.rounds+17*s.cups+3*s.colour,42))*.01

func cups_needed() -> int:
	return 3 if s.side == "first" else (5 if s.side == "play" else 2)

func minimum_offer() -> int:
	var goat:Dictionary=stories[1]
	var pick:int=0 if s.goat==0 else 1
	return int(goat.then[goat.acts[pick].then].cart_price)

func resolve(index:int,selected:int) -> void:
	var story:Dictionary=stories[index]
	var action:Dictionary=story.acts[selected]
	var price:=int(action.cost)
	if s.cash<price:return
	s.cash-=price
	remember(story.then[action.then].remember)
	result(action.then)

func finish_task(v:int) -> void:
	s.day.append(v)
	s.skills[v]+=1
	if s.day.size()==3:
		if s.age>6:s.cash+=5*s.day.count(1)
		step(NEXT[AGES.find(s.age)])
	else:step("day")

func act(a:String,v:int=0) -> bool:
	if shop and a in ["sell","order"]:
		if s.step!="shop":return false
		s.gifts=shop.fill_order() if a=="order" else shop.sell(v)
		return s.gifts>0
	var before := str(s)
	var was:String=s.step
	if shop:
		match a:
			"upgrade":
				if s.step!="shop" or not shop.buy(v):return false
				save_game()
				return true
			"story":
				if s.step!="shop" or not shop.enough():return false
				if s.stall:
					s.cash-=shop.target()
					s.room=true
					step("rise")
				else:step(NEXT[AGES.find(s.age)])
			"game":
				if s.step!="shop" or v not in range(4):return false
				if v==0:start_tea("bonus")
				else:
					s.task=Day.make(s,v-1,s.market.wins%3)
					s.task.round=0
					if v<3:s.task.total=1
					step("task")
			"leave":
				if s.step in ["tea","task","choice","goat","kite","load","tiles","cart","offer","end"]:
					step("shop")
			"quick":
				if s.step=="task":
					step("shop")
					save_game()
					return true
			"collect":s.market.gross+=s.away
	match a:
		"collect":
			s.cash += s.away
			s.away = 0
		"visitor":
			if s.visits>0:
				s.visits -= 1
				s.cash += 15
				remember("visit"+str(s.visits))
		"pot":
			if s.step == "rain": step("cloth")
		"dye":
			if s.step == "cloth" and v in range(8):
				s.colour = v
				if shop:step("shop")
				else:start_tea("first")
		"cup":
			if s.step != "tea" or s.fill < 0.08: return false
			var score := maxi(0,100-roundi(absf(s.fill-s.target)*180))
			s.record = score
			s.short = s.fill<s.target
			var guided:bool=s.guided
			if not s.guided:
				s.best = maxi(s.best,score)
				if s.side=="play" and score>93:s.stars += 1
			s.guided=false
			s.cups += 1
			s.gifts = 20 if s.side == "first" else 10+roundi(score*.2)
			if shop:
				s.gifts=shop.play_prize(0 if guided else score)
				step("shop")
			else:step("coin")
		"tin":
			if s.step != "coin": return false
			s.cash += s.gifts
			if s.cups < cups_needed():
				s.target = target_level() if s.side=="play" else [0.74,0.53,0.82,0.61,0.68][s.cups]
				step("tea")
			elif s.side == "first": step("day")
			elif s.side == "play":
				s.star_best=maxi(s.star_best,s.stars)
				s.rounds+=1
				step("end")
			else: step("build")
		"pick":
			if s.step=="choice" and v in [0,1]:
				s.choice = v
				step("give")
		"give":
			if s.step=="give": resolve(0,s.choice)
		"back":
			if s.step=="give": step("choice")
		"next":
			if s.step == "result": make_photo()
			elif s.step == "photo":
				if s.age == 16:
					s.finished = true
					step("end")
				else:
					s.age += 2
					s.day = []
					s.side = ""
					step("day")
		"time":
			if s.step=="day" and v in range(3) and s.day.size()<3:
				s.task=Day.make(s,v)
				step("task")
		"answer":
			if s.step=="task" and Day.play(s,v):
				if shop:
					s.skills[s.task.place]+=1
					s.gifts=shop.play_prize(100)
					step("shop")
				else:finish_task(s.task.place)
		"quick":
			if s.step=="task":
				finish_task(s.task.place)
			elif s.step=="day":
				while s.step=="day":finish_task(s.day.size())
		"leaf":
			if s.step=="goat":
				if not shop:s.cash += 60
				step("rent")
		"rent":
			if s.step=="rent" and v in [0,1]:
				s.goat = v
				resolve(1,v)
		"part":
			var n:int = {"kite":9,"load":6,"tiles":8}.get(s.step,0)
			if n and v==s.progress:
				s.progress+=1
				if s.progress==n:
					match s.step:
						"kite": result("fly",100+5*s.skills[2])
						"load": result("market",180+5*s.skills[0])
						"tiles": result("dry",230)
		"pull":
			if s.step=="cart": step("offer")
		"bid":
			if s.step!="offer" or v<=0 or v>mini(s.cash,500): return false
			if s.tries==3 and v!=minimum_offer():return false
			if shop and s.cash<v*100:return false
			s.tries = mini(3,s.tries+1)
			s.offer = v
			if v >= minimum_offer():
				s.price = v
				s.cash -= s.price*(100 if shop else 1)
				s.stall = true
				s.visitor_day = s.last/86400
				remember("fair" if s.tries<3 else "lowest")
				if shop:
					s.market.gross=0
					s.market.special+=16
					step("shop")
				else:start_tea("stall")
		"room":
			if s.step=="build" and s.cash>=150:
				s.cash-=150
				s.room=true
				step("rise")
		"earn":
			if s.step=="build": start_tea("stall")
			elif s.step=="end": start_tea("play")
		"photo":
			if s.step=="rise": make_photo()
		"wish":
			if s.step=="end" and s.decor<PRICES.size() and s.cash>=PRICES[s.decor]:
				s.cash-=PRICES[s.decor]
				s.decor+=1
		"finish":
			if s.finished and s.side=="play": step("end")
	if shop and (s.step=="result" or (s.step=="photo" and was=="rise")):finish_year()
	assert(s.cash>=0)
	if before==str(s): return false
	save_game()
	return true
