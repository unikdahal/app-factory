class_name Speech
extends RefCounted
## How somebody says a line: what his hands, his head and his back do with the words. The story and the match use the same.

var says := 0                    # the gesture
var loud_at := -1.0              # the loud word, seconds after the first word
var no := false
var yes := false
var mood := 0
var long := 1.0                  # how long the line takes
var ends := -1.0                 # Clock.ms() when he was cut short
var since := 0.0                 # Clock.ms() of the first word, for people in the match
var at := Vector3()              # whom he speaks to, a place in the world


## Reads a line like an actor: where is the loud word, is it a question, does he say no, is it about himself?
func reads(how: int, text: String, turn := 0) -> void:
	loud_at = -1.0
	no = false
	yes = false
	mood = how
	long = maxf(1.0, text.length() / 40.0)
	var number := false
	var words := text.replace("...", " ").split(" ", false)
	for w in words:
		var bare := w.lstrip("\"(").rstrip(".,!?\"):;")
		if bare.length() > 2 and bare == bare.to_upper() and bare != bare.to_lower() and loud_at < 0.0:
			loud_at = maxf(0.25, text.find(w) / 40.0)
		number = number or bare.to_lower() in NUMBERS or bare.is_valid_int()
	if loud_at < 0.0 and mood == 4:
		loud_at = 0.30
	var low := " " + text.to_lower().replace(",", " ").replace(".", " ").replace("!", " ").replace("?", " ") + " "
	var start := low.left(26)
	for w: String in [" no ", " don't ", " not ", " never ", " nobody ", " nothing ", " can't ", " won't ", " nowhere "]:
		no = no or start.contains(w)
	for w: String in [" yes ", " good ", " okay ", " all right ", " you did ", " of course ", " thanks "]:
		yes = yes or start.contains(w)
	var last := says
	says = 1
	if loud_at >= 0.0:
		says = 9
	elif no:
		says = 8
	elif number:
		says = 6
	elif text.strip_edges().ends_with("?"):
		says = 4 if turn % 2 == 0 else 2
	elif low.contains(" i ") or low.contains(" my ") or low.contains(" i'm ") or low.contains(" i've "):
		says = 3 if turn % 2 == 0 or mood == 2 else 5
	elif low.contains(" there ") or low.contains(" school") or low.contains(" home ") or low.contains(" behind "):
		says = 7
	elif mood == 1 or mood == 3:
		says = 2
	if says == last and says < 8:
		says = 1 if last != 1 else 2


const NUMBERS := ["one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten", "eleven", "twelve", "thirteen", "fifteen", "nineteen", "twenty", "forty", "fifty", "seventy-one", "fifty-two", "first", "second", "third"]


## The hand comes up with the first words, keeps time with them, and goes down again. `u`: seconds since the first word.
func raised(u: float) -> float:
	var from := maxf(0.0, loud_at - 0.35)
	return clampf((u - from) / 0.40, 0.0, 1.0) * (1.0 - clampf((u - from - minf(2.6, long)) / 0.6, 0.0, 1.0))


func pose(u: float, sway: float) -> Pose:
	return Moves.say(says, raised(u), sin(u * 5.3) * (0.6 + 0.4 * sin(u * 1.9)), sway)


func over_at() -> float:
	return minf(2.6, long) + maxf(0.0, loud_at) + 1.2


## Somebody stands, walks or claps, and says something over it: the hands of the line are laid over what he does.
func lay_over(p: Pose, u: float, reach: float, ear: Vector3, left := 1.0) -> void:
	var k := raised(u) * left
	k = k * k * (3.0 - 2.0 * k)
	var s := Moves.say(says, 1.0, sin(u * 5.3) * (0.6 + 0.4 * sin(u * 1.9)))
	var turn := Basis(Vector3.UP, p.chest_turn.y)
	for side: String in ["l", "r"]:
		var h: Vector3 = s.get("hand_" + side)
		if h.y < 0.95:
			continue                                                        # this hand has nothing to say
		h = p.hips + turn * ((h - s.hips) * reach)
		var from: Vector3 = p.get("hand_" + side)
		# Hands that were behind his back come round him, not through him.
		var behind := smoothstep(0.02, -0.12, (turn.inverse() * (from - p.hips)).z)
		var by := turn * Vector3((0.20 if side == "l" else -0.20) * behind * sin(k * PI), -0.10 * behind * sin(k * PI), 0)
		p.set("hand_" + side, from.lerp(h, k) + by)
		p.set("elbow_" + side, (p.get("elbow_" + side) as Vector3).lerp(turn * (s.get("elbow_" + side) as Vector3), k))
		p.set("point_" + side, (p.get("point_" + side) as Vector3).slerp(turn * (s.get("point_" + side) as Vector3), k))
		p.set("grip_" + side, (p.get("grip_" + side) as Vector3).slerp(turn * (s.get("grip_" + side) as Vector3), k))
	p.fist = lerpf(p.fist, s.fist, k)
	head_over(p, u, ear, left)


## Only the head and the back.
func head_over(p: Pose, u: float, ear: Vector3, left := 1.0) -> void:
	var w := smoothstep(0.0, 0.25, u) * (1.0 - smoothstep(over_at() - 0.4, over_at(), u)) * left
	p.look = p.look.lerp(ear, w)
	if left >= 1.0:
		accent(p, u)
		return
	var q := p.copy()
	accent(q, u)
	p.mix(p, q, left)


## What the body says besides the hands. It also works for somebody who sits, drinks tea or holds a book.
func accent(p: Pose, u: float) -> void:
	var far := p.look.length()
	if loud_at >= 0.0:
		var k := smoothstep(loud_at - 0.15, loud_at + 0.08, u) * (1.0 - smoothstep(loud_at + 0.45, loud_at + 1.1, u))
		p.chest_turn.x += 0.115 * k
		p.hips.z += 0.02 * k
	if no:
		p.look.x += 0.24 * far * sin((u - 0.1) * 9.0) * smoothstep(0.05, 0.25, u) * (1.0 - smoothstep(0.75, 1.15, u))
	elif yes:
		p.look.y -= 0.15 * far * absf(sin(u * 5.0)) * (1.0 - smoothstep(0.9, 1.25, u))
	match mood:
		1, 4:
			p.look.y += 0.10 * far * smoothstep(0.0, 0.2, u) * (1.0 - smoothstep(0.7, 1.3, u))
		2:
			# He looks away in the middle of it.
			var away := smoothstep(0.30 * long, 0.30 * long + 0.35, u) * (1.0 - smoothstep(0.75 * long, 0.75 * long + 0.45, u))
			p.look += Vector3(0.55, -0.35, 0.0) * far * 0.5 * away
			p.chest_turn.x += 0.05
		3:
			p.chest_turn.x -= 0.07 * smoothstep(0.0, 0.18, u) * (1.0 - smoothstep(0.6, 1.4, u))
			p.look.y += 0.06 * far * (1.0 - smoothstep(0.5, 1.2, u))
		5:
			p.chest_turn.x += 0.075 * smoothstep(0.05, 0.35, u) * (1.0 - smoothstep(1.6, 2.4, u))
			p.look.y -= 0.10 * far * sin(clampf((u - 0.5) / 0.4, 0.0, 1.0) * PI)
		_:
			p.look.y -= 0.11 * far * sin(clampf((u - long * 0.4) / 0.45, 0.0, 1.0) * PI)
			p.head_tilt += 0.07 * smoothstep(0.1, 0.4, u) * (1.0 - smoothstep(1.2, 1.8, u))
