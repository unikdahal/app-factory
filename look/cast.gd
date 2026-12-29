class_name Cast
## The people of the story and their size. One place, so everybody looks the same in every scene.

const PEOPLE := {
	"you": 1.0, "bablu": 1.0, "rafi": 1.0, "sunny": 1.0, "neel": 1.0, "girl": 1.0, "small": 1.0, "boy": 1.0,
	"uncle": 1.0, "sister": 1.0, "mother": 1.0, "father": 1.0, "coach": 1.0,
	# chapter 2
	"omi": 1.0, "tej": 1.0, "kanta": 1.0, "p1": 1.0, "p2": 1.0, "p3": 1.0, "p4": 1.0, "p5": 1.0, "baker": 1.0, "gray": 1.0,
	"gopi": 1.0, "mina": 1.0, "grandpa": 1.0, "aunt": 1.0, "driver": 1.0, "lady": 1.0, "student": 1.0, "tailor": 1.0,
}


## Who plays in every match. The others only come when the street is full.
const PLAYS := {"rafi": 1, "girl": 1, "small": 1, "sunny": 1, "boy": 1, "neel": 1}


static func here(who: String) -> bool:
	return ResourceLoader.exists("res://look/people/%s_far_skin.res" % who)


static func make(who: String, with_shadow := true, near := true, outfit := "") -> Rig:
	var model := who if here(who) else "boy"
	var r := Rig.new()
	r.outfit = outfit
	r.setup(model, with_shadow, near)
	if who == "you":
		r.add_to_group("you")
		r.own_look(int(Store.fetch("own_tone", 1)), int(Store.fetch("own_hair", 0)))
	r.scale = Vector3.ONE * float(PEOPLE[who])
	return r
