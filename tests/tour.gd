extends Node
var game
var path:String
var only := ""
var fail := false
func shot(key:String,when:float=2.8) -> void:
	if only!="" and not key in only.split(","):return
	game.film_time=when
	game.time=when
	game.age_time=when
	game.flash=0
	game.queue_redraw()
	await RenderingServer.frame_post_draw
	var pic:=get_viewport().get_texture().get_image()
	var ok:=pic.save_png(path+"/"+key+".png")
	if ok!=OK:fail=true

func begin(g,args:PackedStringArray) -> void:
	game=g
	path=args[1]
	DirAccess.make_dir_recursive_absolute(path)
	await get_tree().process_frame
	if args[0]=="touch":
		await play(args[2])
		get_tree().quit(int(fail))
		return
	if args.size()>2:only=args[2]
	var s:Dictionary=g.s
	g.transfer_time=0
	g.time=.93
	await shot("rain",.93)
	for j in range(12):
		g.press="pot"
		g.mouse=g.PAN.lerp(g.LEAK,j/11.0)
		await shot("pot%02d"%j,.1*j)
	g.press=""
	g.perform("pot")
	await shot("splash",.4)
	await shot("cloth")
	g.perform("dye",3)
	for age in range(6,17,2):
		if age>6:
			await shot("day%d"%age)
			g.perform("quick")
		match age:
			6:
				s.fill=.47
				for i in range(12):
					g.pouring=true
					s.fill=.075*i
					await shot("tea%02d"%i,.24*i)
				g.pouring=true
				s.fill=.42
				await shot("tea")
				for j in range(3):
					s.fill=s.target
					g.perform("cup")
					if j==0:await shot("coin")
					g.perform("tin")
				await shot("day6")
				for k in range(3):
					g.perform("time",k)
					await shot("task"+str(k))
					g.perform("quick")
				await shot("choice")
				g.perform("pick",1)
				await shot("give")
				g.perform("give")
				g.transfer_time=0
			8:
				for i in range(12):await shot("goat%02d"%i,i*.268)
				await shot("goat",1.4)
				g.perform("leaf")
				await shot("rent")
				g.perform("rent",0)
			10,12,14:
				var key:String=s.step
				while s.step==key:
					if s.progress==2:await shot(key)
					g.perform("part",s.progress)
			16:
				await shot("cart")
				g.perform("pull")
				for i in range(12):
					g.amount=40+i*40
					await shot("offer%02d"%i,i*.2)
				g.amount=300
				await shot("offer")
				g.perform("bid",400)
				g.transfer_time=.28
				await shot("paid")
				g.transfer_time=0
				for j in range(2):
					s.fill=s.target
					g.perform("cup")
					g.perform("tin")
				await shot("build")
				g.perform("room")
				for i in range(12):await shot("rise%02d"%i,i*.79)
				await shot("rise",4.65)
				g.perform("photo")
		if s.step=="result":
			await shot("result%d"%age)
			g.perform("next")
		await shot("photo%d"%age)
		g.perform("next")
	await shot("end")
	g.perform("earn")
	for j in range(5):
		s.fill=s.target if j!=2 else .1
		g.perform("cup")
		g.perform("tin")
	await shot("stars")
	s.cash=720
	for j in range(3):g.perform("wish")
	g.hint=0
	await shot("lit")
	s.tries=3
	s.step="offer"
	await shot("last_bid")
	s.step="end"
	for key in ["menu","album","memories","settings","credits","reset"]:
		g.pane=key
		await shot(key)
	g.pane="settings"
	s.large=2
	await shot("large")
	print("TOUR DONE ",s.step," ",s.cash)
	get_tree().quit(int(fail))

func tap(x:float,y:float,held:bool) -> void:
	var e:=InputEventScreenTouch.new()
	e.position=(Vector2(x,y)+game.center)*get_viewport().get_final_transform().get_scale()
	e.pressed=held
	e.index=0
	Input.parse_input_event(e)
	Input.flush_buffered_events()

func play(file:String) -> void:
	for raw in FileAccess.get_file_as_string(file).split("\n"):
		var cmd:=raw.strip_edges().split(" ")
		if cmd[0]=="" or cmd[0].begins_with("#"):continue
		match cmd[0]:
			"see":
				await shot(cmd[1])
				game.film_time=-1
			"wait":await get_tree().create_timer(float(cmd[1])).timeout
			"expect":
				if game.s.step!=cmd[1]:
					push_error(raw+" got "+game.s.step)
					fail=true
					return
			"tap","drag","hold":
				var a:=float(cmd[1])
				var b:=float(cmd[2])
				tap(a,b,true)
				if cmd[0]=="hold":await get_tree().create_timer(float(cmd[3])).timeout
				if cmd[0]=="drag":
					var e:=InputEventScreenDrag.new()
					a=float(cmd[3])
					b=float(cmd[4])
					e.position=Vector2(a,b)+game.center
					Input.parse_input_event(e)
					Input.flush_buffered_events()
				tap(a,b,false)
				await get_tree().process_frame
				await RenderingServer.frame_post_draw
	print("TOUCH DONE ",game.s.step," ",game.s.cash)
