extends RefCounted
# Each choice has a small table game. Store every face-up tile and partial order.
static func make(s:Dictionary,place:int,round_n:int=0) -> Dictionary:
	var rng := RandomNumberGenerator.new()
	rng.seed = 471 + 149*s.age + 173*s.day.size() + 13*s.colour + place*31 + round_n
	var level := int((s.age-6)/2)
	var d := {"place":place,"round":round_n,"total":4+min(2,level),"board":[],"answer":0,"ask":0,"done":[],"open":[],"show":false,"numbers":[],"previous":-1}
	match place:
		0:
			d.ask = rng.randi_range(0,2)
			d.answer = rng.randi_range(2,5+level)
			for i in range(8+int(level/2)*4):
				d.board.append(d.ask if i<d.answer else (d.ask+rng.randi_range(1,2))%3)
			shuffle_with(d.board,rng)
			var n:int = d.answer-rng.randi_range(0,mini(2,d.answer-1))
			d.numbers = [n,n+1,n+2]
		1:
			for i in range(3+int(level/2)):
				d.board.append(rng.randi_range(0,2))
		2:
			d.total = mini(6,3+int((level+1)/2))
			for i in range(d.total):
				d.board.append(i)
				d.board.append(i)
			shuffle_with(d.board,rng)
	return d

static func shuffle_with(items:Array,rng:RandomNumberGenerator) -> void:
	for i in range(items.size()-1,0,-1):
		var j := rng.randi_range(0,i)
		var value:int=items[i]
		items[i]=items[j]
		items[j]=value

static func play(s:Dictionary,n:int) -> bool:
	var d:Dictionary = s.task
	match d.place:
		0:
			if n not in range(3):return false
			d.previous = n
			if d.numbers[n]!=d.answer:
				d.show=true
				return false
		1:
			d.previous=n
			if n!=d.board[d.done.size()]:
				d.show=true
				return false
			d.done.append(n)
			d.show=false
			if d.done.size()<d.board.size():return false
		2:
			if n<0 or n>=d.board.size() or n in d.done:return false
			if d.open.size()==2:d.open=[]
			if n in d.open:return false
			d.open.append(n)
			if d.open.size()!=2 or d.board[d.open[0]]!=d.board[n]:return false
			d.done.append_array(d.open)
			d.open=[]
			d.round+=1
			return d.round>=d.total
	if d.round+1>=d.total:return true
	s.task = make(s,d.place,d.round+1)
	return false
