extends "res://screens/menu.gd"
var sounds: Dictionary = {}
var fx: Array[AudioStreamPlayer] = []
var channel := 0
var pinching := false
var fingers := {}
var pinch_span := 0.0
var pinch_origin := 0.0
var rain_player := AudioStreamPlayer.new()
var tea_player := AudioStreamPlayer.new()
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

func _ready() -> void:
	font.fallbacks=[preload("res://art/NotoSansDevanagari-Bold.ttf")]
	var args := OS.get_cmdline_user_args()
	capture = args.has("tour") or args.has("touch")
	life.transient = capture
	if not capture:
		life.load_game()
		if s.step=="offer": amount=100 if s.tries==0 else life.minimum_offer()
		debug_state("open")
		come_back()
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
		print("ROOM_TEST ",action," ",s.step," ",s.cups)

func come_back() -> void:
	life.away(int(Time.get_unix_time_from_system()))
	if s.away>0: pane="away"
	elif s.visits>0: pane="visitors"

func store() -> void:
	if capture: return
	s.last=maxi(s.last,int(Time.get_unix_time_from_system()))
	life.save_game()

func _notification(what:int) -> void:
	if not is_node_ready():return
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
	if suspended:return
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
	slow = slow+dt if dt>.042 else 0.0
	if slow>2.0:economical=true
	if pane=="":
		time+=dt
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
	queue_redraw()

func _draw() -> void:
	center=(size-Vector2(360,800))*.5
	top=-center.y
	bottom=800+center.y
	transform()
	hitboxes.clear()
	match s.step:
		"rain","cloth":rain()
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
	if transfer_time>0:
		hitboxes.clear()
		exchange(transfer_to,1.0-transfer_time/.88)
	if not s.step in ["rain","cloth","rise"]:hud()
	if pane!="":
		hitboxes.clear()
		panel()
	if life.failed:caption(t("failed"),bottom-31)
	if not capture:access()

func access() -> void:
	var codes := str(center)
	for entry in hitboxes:
		codes+=entry.id+"|"+entry.title
	if sequence==codes:return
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
		if focus_map.has(id):continue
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
	match pane:
		"away":activate("collect")
		"reset","credits":pane="settings"
		"test":pane="credits"
		"single":pane="album"
		"settings","memories","album":pane="menu"
		"menu","visitors":pane=""
		_:
			if s.step=="give":perform("back")
			elif s.step in ["rain","cloth"]:store()
			else:activate("menu")

func perform(a:String,v:int=0) -> void:
	var was:String=s.step
	if not life.act(a,v):return
	if a=="give" or (a=="bid" and s.step=="tea"):
		transfer_time=.88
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
		amount=100 if s.step=="offer" else 0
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
		if press=="stitch": perform("part",s.progress)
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
	if suspended:return
	if e is InputEventScreenTouch or e is InputEventScreenDrag:
		last_touch_at=Time.get_ticks_msec()
	# Some input drivers send a second mouse press for the same finger.
	if e is InputEventMouse and Time.get_ticks_msec()-last_touch_at<700:return
	if pinch(e):return
	if e is InputEventKey and e.pressed and e.keycode==KEY_ESCAPE:go_back()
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
