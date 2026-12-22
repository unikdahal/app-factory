extends SceneTree
# Project only stall income, holding shop count and price constant.
const Life = preload("res://rules/life.gd")

func project(minutes:int,sessions:int,holiday:bool=false) -> void:
	var life:=Life.new()
	life.transient=true
	life.s.stall=true
	life.s.age=16
	const START:=1735689600
	life.away(START)
	var earned:=0
	var days:=0
	for day in range(180):
		if holiday and day in range(50,60):continue
		days+=1
		for j in range(sessions):
			var arrival:int=START+day*86400+j*86400/sessions
			life.away(arrival)
			earned+=life.s.away
			life.act("collect")
			for minute in range(minutes*2/sessions):
				life.tick(30)
			life.s.last=arrival+minutes*60/sessions
	life.away(START+180*86400)
	earned+=life.s.away
	life.act("collect")
	var years:=int(days*minutes/15.0)
	assert(life.s.cash==years*500+earned)
	assert(life.s.age==16)
	print(days," days x ",minutes," min, ",sessions," visits/day, ",years," active years, ",earned," away rupees, ",life.s.cash," total.")

func _init() -> void:
	project(10,2)
	# Use 30 second steps for the four 7.5 minute sessions.
	project(30,4)
	project(90,6)
	project(30,4,true)
	print("PASS stall clock, 180 days")
	quit()
