extends "res://screens/market.gd"
var sounds: Dictionary = {}
var fx: Array[AudioStreamPlayer] = []
var channel := 0
var pinching := false
var fingers := {}
var pinch_span := 0.0
var pinch_origin := 0.0
var rain_player:AudioStreamPlayer
var tea_player:AudioStreamPlayer
var suspended := false
var start_zoom := 0.0
var end_zoom := 0.0
var change := 0.0
var autosave := 0.0
var slow := 0.0
var frame_at := 0
var focus_map := {}
var sequence := ""
var active_finger := -1
var last_touch_at := -1000
var pour_hold := false
var transfer_time := 0.0
var transfer_to := 0
var menu_key := ""

func _ready() -> void:
	if snapshot:return
	rain_player=AudioStreamPlayer.new()
	tea_player=AudioStreamPlayer.new()
	font.fallbacks=[preload("res://art/NotoSansDevanagari-Bold.ttf")]
	var args := OS.get_cmdline_user_args()
	capture = args.has("tour") or args.has("touch")
	life.transient = capture
	if not capture or (args.has("touch") and "legacy" not in args[2]):
		if not capture:life.load_game()
		life.open_shop()
		shown=s.cash
		if s.step=="offer": amount=300 if s.tries==0 else life.minimum_offer()
		debug_state("open")
		if not capture:come_back()
	for key in ["rain","tap","pour","paper","ting","tock","clink","pick","camera","shut","win","open","sell"]:
		var stream:AudioStreamWAV = load("res://sound/"+key+".wav")
		sounds[key]=stream
		if key in ["rain","pour"]:
			stream.loop_mode=AudioStreamWAV.LOOP_FORWARD
			stream.loop_end=int(stream.get_length()*stream.mix_rate)
	for pl in [rain_player,tea_player]:
		add_child(pl)
		pl.volume_db=-13
	for i in range(6):
		var pl := AudioStreamPlayer.new()
		add_child(pl)
		fx.append(pl)
	rain_player.stream=sounds.rain
	tea_player.stream=sounds.pour
	if OS.get_name()=="Android" and OS.is_debug_build() and Engine.has_singleton("GodotGooglePlayBilling") and ResourceLoader.exists("res://android/check.gd"):
		probe=load("res://android/check.gd").new()
		add_child(probe)
	if capture:
		var driver:Node = load("res://tests/tour.gd").new()
		add_child(driver)
		driver.call_deferred("begin",self,args)

func debug_state(action:String) -> void:
	if OS.is_debug_build() and OS.get_name()=="Android":
		print("ROOM_TEST ",action," ",s.step," ",s.cups," ",s.market.levels[0] if life.shop else 0)

func come_back() -> void:
	life.away(int(Time.get_unix_time_from_system()))
	if s.away>0: pane="away"
	elif s.visits>0: pane="visitors"

func store() -> void:
	if capture: return
	s.last=maxi(s.last,int(Time.get_unix_time_from_system()))
	life.save_game()

func _notification(what:int) -> void:
	if snapshot or not is_node_ready():return
	match what:
		NOTIFICATION_APPLICATION_PAUSED,NOTIFICATION_APPLICATION_FOCUS_OUT:
			if not suspended and not capture:
				suspended=true
				fingers.clear()
				pinching=false
				press=""
				active_finger=-1
				pouring=false
				auto_pour=false
				store()
				AudioServer.set_bus_mute(0,true)
		NOTIFICATION_APPLICATION_RESUMED,NOTIFICATION_APPLICATION_FOCUS_IN:
			if suspended:
				suspended=false
				frame_at=0
				AudioServer.set_bus_mute(0,false)
				come_back()
		NOTIFICATION_WM_GO_BACK_REQUEST:
			go_back()
		NOTIFICATION_WM_CLOSE_REQUEST:store()

func effect(key:String,pitch:float=1) -> void:
	if s.sound and not capture:
		channel=(channel+1)%fx.size()
		fx[channel].stream=sounds[key]
		fx[channel].pitch_scale=pitch
		fx[channel].volume_db=-7
		fx[channel].play()

func buzz(ms:int=18) -> void:
	if s.buzz and OS.get_name()=="Android": Input.vibrate_handheld(ms)

func loop(pl:AudioStreamPlayer,do_play:bool) -> void:
	if do_play and s.sound and not capture:
		if not pl.playing: pl.play()
	elif pl.playing:pl.stop()

func _process(delta:float) -> void:
	if snapshot or suspended:return
	if capture and film_time>=0:
		age_time=film_time
		time=film_time
		queue_redraw()
		return
	# Frame delta can be truncated by the physics scheduler on slow phones.
	# Use foreground time for the shop. A stalled render can't spill a cup.
	var now:=Time.get_ticks_msec()
	var elapsed:=delta if capture or frame_at==0 else (now-frame_at)*.001
	frame_at=now
	var dt := minf(elapsed,.32)
	if life.shop:market_tick(dt)
	slow = slow+dt if dt>.042 else 0.0
	if slow>2.0:economical=true
	if pane=="":
		menu_key=""
		time+=dt
		if transfer_time>0 and transfer_time<=dt and life.shop:blend()
		transfer_time=maxf(0,transfer_time-dt)
		age_time+=dt
		hint=maxf(0,hint-dt)
		flash=maxf(0,flash-2*dt)
		life.tick(minf(elapsed,10.0))
		if s.step=="task" and s.task.place==2 and s.task.open.size()==2 and hint<.22:
			s.task.open=[]
		if s.step=="rain" and fmod(time,1.34)<dt:effect("tock")
		if s.step=="cloth" and age_time<1.4 and fmod(time,1.34)<dt:effect("ting")
		if s.step=="goat" and age_time>1.2 and age_time<2.8 and fmod(age_time,.36)<dt:effect("paper")
		if pouring and s.step=="tea":
			var before:float=s.fill
			var next_fill:float=s.fill+minf(.15,dt)*(.279+.0013*drift)
			s.fill = minf(s.target if auto_pour else 1.0,next_fill)
			if s.fill>=s.target and before<s.target:buzz(21)
			if auto_pour and s.fill>=s.target:
				pouring=false
				perform("cup")
			elif s.fill>=1:
				pouring=false
				perform("cup")
		if change>0:
			change=maxf(0,change-dt)
			view=lerpf(start_zoom,end_zoom,smoothstep(.7,0,change))
	loop(rain_player,pane=="" and (s.step in ["rain","cloth"] or (s.step=="result" and s.age==14)))
	loop(tea_player,pouring and pane=="")
	autosave+=dt
	if autosave>10:
		store()
		autosave=0.0
	# A static panel can keep its canvas draw list. The outgoing view
	# animates independently. Service probes update outside the input loop.
	if pane!="" and pane!="test":
		var key:=pane+str(album)+str(size)+press+str(s.large)+str(s.gentle)+str(s.calm)+str(s.buzz)+str(s.taps)+str(s.sound)
		if key==menu_key:return
		menu_key=key
	queue_redraw()

func _draw() -> void:
	center=(size-Vector2(360,800))*.5
	top=-center.y
	bottom=800+center.y
	transform()
	hitboxes.clear()
	if transfer_time>0:
		exchange(transfer_to,1.0-transfer_time/.88)
	else:draw_page()
	if pane!="":
		hitboxes.clear()
		if pane in ["goal","stats"]:info_panel()
		else:panel()
	if life.failed:caption(t("failed"),bottom-31)
	if not capture and not snapshot:access()

func draw_page() -> void:
	match s.step:
		"rain","cloth":rain()
		"shop":market()
		"tea","coin":pour_scene()
		"choice":choose()
		"give","offer":spend()
		"day":day_scene()
		"task":task_scene()
		"result":result_scene()
		"goat","rent":goat_scene()
		"load","kite","tiles":repair()
		"cart":cart_scene()
		"build":house_goal()
		"photo":photo(s.photos.size()-1)
		"rise","end":rise_scene()
	if s.step not in ["rain","cloth","rise","shop"]:
		if life.shop:
			tag()
			if s.step in ["choice","goat","kite","load","tiles","cart"]:small("leave",t("back_shop"),180,bottom-19,225)
		else:hud()

func access() -> void:
	var codes:String=str(center)+s.step+pane
	for entry in hitboxes:
		codes+=entry.id+"|"
		if entry.id not in ["stats","goal"]:codes+=entry.title
	if sequence==codes:
		for entry in hitboxes:
			if entry.id in ["stats","goal"] and focus_map[entry.id].accessibility_name!=entry.title:
				focus_map[entry.id].accessibility_name=entry.title
		return
	sequence=codes
	# ADB still sends real input. Expose current touch centres in debug builds
	# so the emulator waits for controls even on slow software renderers.
	if OS.is_debug_build() and OS.get_name()=="Android":
		var layout:=PackedStringArray()
		for entry in hitboxes:
			var p:Vector2=get_viewport().get_final_transform()*(entry.rect.get_center()+center)
			layout.append("%s,%d,%d"%[entry.id,roundi(p.x),roundi(p.y)])
		print("ROOM_INPUT ",s.step,"_",s.cups," "," ".join(layout))
	for b in focus_map.values(): b.queue_free()
	focus_map.clear()
	for entry in hitboxes:
		var id:String=entry.id
		if focus_map.has(id) or id=="noop":continue
		var b := Button.new()
		b.position=center+entry.rect.position
		b.size=entry.rect.size
		b.flat=true
		b.mouse_filter=Control.MOUSE_FILTER_IGNORE
		b.accessibility_name=entry.title
		b.pressed.connect(activate.bind(id))
		b.add_theme_stylebox_override("normal",StyleBoxEmpty.new())
		b.add_theme_stylebox_override("hover",StyleBoxEmpty.new())
		add_child(b)
		focus_map[id]=b

func go_back() -> void:
	if life.shop and pane!="":blend()
	match pane:
		"stats","goal":pane=""
		"away":activate("collect")
		"reset","credits":pane="settings"
		"test":pane="credits"
		"single":pane="album"
		"settings","memories","album":pane="menu"
		"menu","visitors":pane=""
		_:
			if s.step=="give":perform("back")
			elif life.shop and s.step in ["choice","goat","kite","load","tiles","cart","tea","task","end"]:perform("leave")
			elif s.step in ["rain","cloth"]:store()
			else:activate("menu")

func perform(a:String,v:int=0) -> void:
	var was:String=s.step
	var prior:int=s.cash
	var sales:int=s.get("market",{}).get("orders",0)
	var previous:Dictionary={}
	if life.shop and a not in ["sell","order","upgrade","part","answer","visitor","collect"]:
		previous=s.duplicate(true)
	elif life.shop and a in ["part","answer"]:
		var n:int={"kite":9,"load":6,"tiles":8}.get(s.step,0)
		if a=="answer" or s.progress==n-1:previous=s.duplicate(true)
	if not life.act(a,v):return
	if life.shop:
		if a in ["sell","order"]:
			sale_effects(v if a=="sell" else last_product,sales)
			return
		if a=="upgrade":
			upgrade_effects(v)
			store()
			return
		if was!=s.step:
			if was not in ["cloth","rain"] and not previous.is_empty():
				blend(previous)
			start_day=was=="cloth"
			if s.step=="shop":
				go_market(was,prior)
				if a=="leave":
					album_time=4
					note_time=0
					view=0
					change=0
			if s.step=="rise":view=0
			if s.step=="offer":amount=300
	if a=="give" or (a=="bid" and s.step in ["tea","shop"]):
		transfer_time=.88
		if life.shop and mouse.y<down.y-40:
			# A dragged banknote is already at the hand when released.
			transfer_time=.41
		transfer_to=0 if a=="give" else 2
	if was!=s.step:
		debug_state(a)
		fingers.clear()
		hitboxes.clear()
		queue_redraw()
		hint=0.0
		age_time=0
		press=""
		pouring=false
		auto_pour=false
		drift=0
		tap_count=0
		amount=(300 if life.shop else 100) if s.step=="offer" else 0
		if s.step=="photo":flash=.97
	if a=="answer":hint=1.05
	if a=="wish":hint=1.8
	if a=="tin" and s.step=="end":hint=3.5
	if a=="wish" or (a=="tin" and s.step=="end"):sequence_message=a
	if was=="task" and s.step=="day":hint=1.3
	if a=="bid" and s.step=="offer":amount=life.minimum_offer()
	match a:
		"pot","dye","pull","leaf":effect("open")
		"next":effect("camera" if s.step=="photo" else "open")
		"part":effect("pick",1+s.progress*.08)
		"bid","give","rent":effect("paper")
		"cup":effect("sell")
		"room","wish":effect("win")
		"photo":effect("camera")
		"collect","visitor","tin":effect("win" if s.step=="end" and a=="tin" and s.stars>=3 else "clink")
		_:effect("tap")
	buzz()

func activate(id:String) -> void:
	if life.shop:
		if id in ["noop",""]:return
		if id=="order":last_product=s.market.want
		if id in ["menu","album","settings","credits","reset","home","memories","goal","stats","clear","prev","after"] or id.begins_with("photo_"):blend()
		if id in ["goal","stats"]:
			pane=id
			effect("paper")
			return
		if id.begins_with("tab"):
			var i:=int(id.right(1))
			if tab!=i:
				last_tab=tab
				tab=i
				turn=0
				note_time=0
				effect("paper")
			return
		if id.begins_with("upgrade"):
			var i:=int(id.right(1))
			if s.cash<life.shop.price(i):
				tell(t("need_more")%(life.shop.price(i)-s.cash))
				effect("tock")
				return
		if id=="town":
			blend()
			life.step("end")
			view=0
			activate("view")
			return
	if id.begins_with("ans"):
		perform("answer",int(id.substr(3)))
		return
	if id.begins_with("set_"):
		var k:=id.substr(4)
		if k=="large":s.large=1.0 if s.large>=2 else s.large+.5
		else:s[k]=not s[k]
		store()
		effect("tap")
		return
	if id.begins_with("photo_") and int(id.substr(6)) < s.photos.size():
		album=int(id.right(1))
		pane="single"
		return
	match id:
		"close":go_back()
		"home":pane=""
		"menu","album","memories","settings","reset","credits":
			pane=id
			pouring=false
			auto_pour=false
			effect("tap")
		"prev","after":album=posmod(album+(1 if id=="after" else -1),s.photos.size())
		"test":
			pane=id
			probe.probe()
		"watch":probe.show_test()
		"clear":
			var old := s
			var storage:Variant=life.browser_save
			life=Life.new()
			life.browser_save=storage
			life.transient=capture
			s=life.s
			if old.has("market"):life.open_shop()
			tab=0
			shown=0
			start_day=false
			note_time=0
			flights.clear()
			if OS.has_feature("web"):s.revision=old.get("revision",0)
			for key in ["large","taps","buzz","calm","sound","gentle"]: s[key]=old[key]
			view=0
			time=0
			age_time=0
			pane=""
			store()
		"collect","visitor":
			perform(id)
			pane="visitors" if s.visits>0 else ""
		"auto":
			s.guided=true
			auto_pour=true
			pouring=true
		"pour":
			if pouring:perform("cup")
			else:
				tap_count=1
				pouring=true
		"bid":perform("bid",amount)
		"less","more","note":
			amount=clampi(amount+(-20 if id=="less" else 20),20,500) if s.step=="offer" else 50
			effect("paper",1+amount*.0005)
		"view","return","zoom":
			start_zoom=view
			end_zoom=1 if id=="view" else (clampf((493-mouse.y)/194,0,1) if id=="zoom" else 0)
			change=.7
		"stitch","fit":perform("part",s.progress)
		"basket0","basket1","basket2":
			if FRUITS[s.progress]==int(id.right(1)):perform("part",s.progress)
			else:effect("tock")
		"tile","fruit","me":effect("pick")
		_:
			if id.right(1).is_valid_int():perform(id.left(-1),int(id.right(1)))
			else:perform(id)

func move_input(p:Vector2) -> void:
	mouse=p
	if press.begins_with("sell") and down.y-p.y>52 and serving_number==s.market.orders:
		activate("order")
		press=""
	if press=="note":
		var prior:=amount
		if s.step=="offer":amount=clampi(roundi((down.y-p.y)/5)*20,0,500)
		else:amount=50 if down.y-p.y>41 else 0
		if amount/100!=prior/100:effect("paper",1+amount*.001)
	if press=="pour":drift=clampf(down.y-p.y,0,70)
	if press=="zoom":
		change=0
		view=clampf((493-mouse.y)/194,0,1)
	if press=="stitch" and s.step=="kite" and mouse.distance_to(THREAD[s.progress])<=23:
		perform("part",s.progress)

func pointer(p:Vector2,is_down:bool) -> void:
	mouse=p
	if is_down:
		down=p
		press=""
		for j in range(hitboxes.size()-1,-1,-1):
			var h:Dictionary=hitboxes[j]
			if h.rect.has_point(p):
				press=h.id
				break
		if OS.is_debug_build() and OS.get_name()=="Android":print("ROOM_TEST finger ",press)
		if press.begins_with("sell"):
			held=.38
			var match_order:bool=int(press.right(1))==s.market.want
			serving_number=s.market.orders if match_order else -1
			if s.taps and match_order:activate("order")
			else:activate(press)
		elif press=="stitch": perform("part",s.progress)
		elif press=="pour":
			pour_hold=not pouring
			if pouring:
				pouring=false
				if s.fill>=.08:perform("cup")
				else:tap_count=0
			else:pouring=true
		return
	var action:=press
	press=""
	if action.begins_with("sell"):return
	var dragged:=down.distance_to(p)>11
	match action:
		"","stitch":return
		"pour":
			if pour_hold and not s.taps and tap_count==0 and s.fill>.08:
				pouring=false
				perform("cup")
			else:tap_count=1
		"note":
			if not dragged:activate("note")
			elif amount>0:perform("bid",amount) if s.step=="offer" else perform("give")
			elif s.step=="offer":amount=20
		"pot":
			if not dragged or p.distance_to(LEAK)<71:activate(action)
		"leaf":
			if not dragged or p.distance_to(Vector2(169,431))<75:activate(action)
		"tin":
			if not dragged or p.distance_to(Vector2(180,508))<90:activate(action)
		"zoom":
			if not dragged:activate("zoom")
		"fruit","me","tile":
			for h in hitboxes:
				if h.rect.grow(5).has_point(p) and (h.id.begins_with("time") or h.id.begins_with("basket") or h.id=="fit"):
					activate(h.id)
					break
		"pull":
			if not dragged or p.x-down.x>44:activate("pull")
		_:
			if not dragged:activate(action)
			else:
				for h in hitboxes:
					if h.id==action and h.rect.grow(6).has_point(p):
						activate(action)
						break

func pinch(e:InputEvent) -> bool:
	if s.step!="end" or pane!="":return false
	if e is InputEventMagnifyGesture:
		view=clampf(view+log(e.factor)*-1.7,0,1)
		return true
	if e is InputEventScreenTouch:
		if e.pressed:
			fingers[e.index]=e.position
			if fingers.size()==2:
				pinching=true
				press=""
				change=0
				pinch_origin=view
				pinch_span=fingers.values()[0].distance_to(fingers.values()[1])
		else:
			fingers.erase(e.index)
			if pinching and fingers.is_empty():
				pinching=false
				active_finger=-1
				return true
	elif e is InputEventScreenDrag and e.index in fingers:
		fingers[e.index]=e.position
		if fingers.size()==2:
			var span:float=fingers.values()[0].distance_to(fingers.values()[1])
			view=clampf(pinch_origin+(pinch_span-span)/200,0,1)
	return pinching and not (e is InputEventKey)

func _input(e:InputEvent) -> void:
	if snapshot or suspended:return
	if e is InputEventScreenTouch or e is InputEventScreenDrag:
		last_touch_at=Time.get_ticks_msec()
	# Some input drivers send a second mouse press for the same finger.
	if e is InputEventMouse and Time.get_ticks_msec()-last_touch_at<700:return
	if pinch(e):return
	if e is InputEventKey and e.pressed and not e.echo:
		if e.keycode==KEY_ESCAPE:go_back()
		elif s.step=="shop" and pane=="":
			if e.keycode in [KEY_1,KEY_2,KEY_3]:perform("sell",e.keycode-KEY_1)
			elif e.keycode==KEY_SPACE:perform("sell",s.market.want)
	if e is InputEventScreenTouch:
		if e.pressed:
			if active_finger>=0:return
			active_finger=e.index
		if active_finger!=e.index:return
		pointer(e.position-center,e.pressed)
		if not e.pressed:active_finger=-1
	elif e is InputEventScreenDrag and e.index==active_finger:move_input(e.position-center)
	elif e is InputEventMouseButton and e.button_index==MOUSE_BUTTON_LEFT and e.device!=-1:pointer(e.position-center,e.pressed)
	elif e is InputEventMouseMotion and e.device!=-1:move_input(e.position-center)

func tell(st:String,duration:float=2.2) -> void:
	shop_note=st
	note_time=duration

func sale_effects(i:int,orders:int) -> void:
	var tip:bool=s.market.orders>orders
	last_product=i
	if tip:moved=0
	if last_sale>.09:
		effect("sell" if tip else "clink",.94+(.07*(s.market.sold%4)))
		if tip or held>.35:buzz(12 if not tip else 23)
	last_sale=0.0
	if flights.size()>5:flights.pop_front()
	flights.append({"t":0.0,"amount":s.gifts,"tip":tip,"dx":(s.market.sold%3-1)*29})
	if tip and s.market.orders<=2:tell(t("good_order")%life.shop.bonus(),1.15)
	if s.market.sold==1 or saved_sale>.55 or tip:
		store()
		saved_sale=0.0

func upgrade_effects(i:int) -> void:
	upgrade=i
	upgrade_time=0
	effect("win",1+.03*s.market.levels[i])
	buzz(35)
	if i==0:tell(t("upgrade_paid")%life.shop.value(0))
	elif i==2:tell(t("tips_paid")%life.shop.bonus())
	else:tell(t("help_paid")%life.shop.rate())

func go_market(was:String,prior:int) -> void:
	last_sale=4
	held=0
	flights.clear()
	turn=1
	previous_ready=life.shop.enough()
	note_time=0
	if was in ["give","rent","kite","load","tiles","offer","rise"] and s.step=="shop":
		album_time=0 if was!="offer" else 3
		tab=0
		tell(tx("new_goods",life.shop.stage() if s.finished else life.shop.stage()-1),3)
	elif was in ["task","tea"] and s.cash>prior:
		tell(t("gain_cash")%(s.cash-prior))
		effect("win")
		tab=0

func market_tick(dt:float) -> void:
	# Outgoing views retain their last drawing in the canvas until freed.
	if is_instance_valid(from_scene):
		slide=minf(1,slide+dt/.27)
		from_scene.modulate.a=1-smoothstep(0,1,slide)
		from_scene.position.y=slide*slide*14
		if slide>=1:
			from_scene.queue_free()
			from_scene=null
	if pane!="":return
	saved_sale+=dt
	shown=lerpf(shown,s.cash,1-exp(-dt*16))
	if absf(shown-s.cash)<.4:shown=s.cash
	if s.step=="rise" and (age_time>8.8 or (s.calm and age_time>1.0)):perform("photo")
	if s.step!="shop":return
	turn=minf(1,turn+dt*5.8)
	home_zoom=move_toward(home_zoom,1.0 if tab==1 else 0.0,1.0 if s.calm else dt*2.6)
	note_time=maxf(0,note_time-dt)
	upgrade_time+=dt
	album_time+=dt
	last_sale+=dt
	moved+=dt
	for i in range(flights.size()-1,-1,-1):
		flights[i].t+=dt*1.44
		if flights[i].t>=1:flights.remove_at(i)
	if press.begins_with("sell") and not s.taps:
		held-=dt
		if held<=0 and mouse.distance_to(down)<55:
			perform("sell",int(press.right(1)))
			held=maxf(.035,held+.285)
	if life.shop.enough() and not previous_ready:
		tell(t("order_up"),2.65)
		effect("win")
		buzz(24)
	previous_ready=life.shop.enough()

func blend(prior:Dictionary={}) -> void:
	if snapshot or s.calm or (capture and film_time>=0):return
	if is_instance_valid(from_scene):
		from_scene.visible=false
		from_scene.queue_free()
	var old=get_script().new()
	old.snapshot=true
	old.set_process(false)
	old.set_process_input(false)
	old.size=size
	old.mouse_filter=Control.MOUSE_FILTER_IGNORE
	old.life.s=prior if not prior.is_empty() else s.duplicate(true)
	old.life.open_shop()
	old.s=old.life.s
	for key in ["time","age_time","tab","shown","amount","pane","album","view","hint","last_sale","moved","last_product","shop_note","note_time","mouse","probe","transfer_to","transfer_time","album_time","pouring","drift","home_zoom"]:
		old.set(key,get(key))
	add_child(old)
	old.set_process(false)
	old.set_process_input(false)
	from_scene=old
	slide=0
