extends RefCounted
# Revenue opens stories. Spending it on the house or the shop never erases
# progress. Only a purchase (school, rent, cart or room) needs cash in hand.
const TARGETS := [50,550,3200,14000,52000,105000,240000]
const PRICES := [
	[6,42,155,460,1300,3300,7600,16000,34000,68000,135000,260000],
	[16,64,175,460,1250,2900,6100,12800,26000,52000,106000,215000],
	[32,250,1700,8500,39500,125000],
	[85,450,2250,11000,44000,155000]
]
const SELL := [2,4,6,9,14,20,29,42,60,80,105,140,180]
const RATE := [0,2,5,11,22,42,75,115,170,250,350,475,650]
const TIPS := [0,2,6,18,48,120,280]
const HOME := [0,3,12,45,135,350,850]
var s:Dictionary
var m:Dictionary

func _init(state:Dictionary) -> void:
	s=state
	if not s.has("market"):
		s.market={"levels":[0,0,0,0],"sold":0,"orders":0,"left":3,"want":0,"gross":0,
			"tips":0,"bank":0.0,"away_time":0,"first":false,"special":0,"mix":false,"wins":0}
	m=s.market

func stage() -> int:
	if s.stall:return 6
	return (s.age-6)/2

func target() -> int:
	return TARGETS[stage()]

func progress() -> int:
	if s.age==6 or s.stall:return mini(s.cash,target())
	return mini(m.gross,target())

func enough() -> bool:
	if s.finished:return false
	var minimum := 50000 if s.age==16 else (30 if s.age==8 else 0)
	return progress()>=target() and s.cash>=minimum

func price(i:int) -> int:
	var level:int=m.levels[i]
	if level>=PRICES[i].size():return 0
	return PRICES[i][level]

func value(i:int,up:int=0) -> int:
	var level:int=m.levels[i]+up
	match i:
		0:return SELL[level]*(2 if s.stall else 1)+(2 if s.choice==0 else 0)
		1:return RATE[level]*(2 if s.stall else 1)
		2:return TIPS[level]
	return HOME[level]

func rate() -> int:
	return value(1)+value(3)+(4 if s.choice==1 else 0)

func products() -> int:
	if s.age<=6:return 1
	if s.age<=10:return 2
	return 3

func pay(v:int) -> void:
	s.cash+=v
	m.gross+=v

func buy(i:int) -> bool:
	if i not in range(4) or price(i)<=0 or s.cash<price(i):return false
	s.cash-=price(i)
	m.levels[i]+=1
	return true

func bonus() -> int:
	return value(0)*(4 if s.age>=14 else 2)+value(2)

func next_order() -> void:
	var n:int=m.orders
	m.want=posmod(int([0,2,1,0,1,2,0,2,1,2,0][n%11])+n/11,products())
	m.mix=s.age>=12 and n%3==2
	m.left=3 if m.mix else 2+posmod(n*3+n/4+1,4)

func sell(which:int) -> int:
	if which not in range(products()):return 0
	var v:=value(0)
	if m.special>0:
		m.special-=1
		v*=2
	m.sold+=1
	m.first=true
	if m.want==which:
		m.left-=1
		if m.left==0:
			m.orders+=1
			m.tips+=bonus()
			v+=bonus()
			next_order()
		elif m.mix:m.want=(m.want+1)%products()
	pay(v)
	return v

func fill_order() -> int:
	var earnings:=0
	var id:int=m.orders
	while m.orders==id and m.left>0:earnings+=sell(m.want)
	return earnings

func prize() -> int:
	return value(0)*16+bonus()*3

func play_prize(score:int) -> int:
	var v:=prize() if score>=90 else roundi(prize()*(.25+.45*score*.01))
	m.wins+=1
	if score>=90:m.special+=8
	pay(v)
	return v

func tick(dt:float) -> void:
	if rate()==0:return
	m.bank+=dt*rate()
	var whole:=floori(m.bank)
	if whole>0:
		m.bank-=whole
		pay(whole)
