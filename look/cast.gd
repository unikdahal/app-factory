class_name Cast
## The people of the story and their size. One place, so everybody looks the same in every scene.

const PEOPLE := {
	"you": 1.0, "bablu": 1.0, "rafi": 1.0, "sunny": 1.0, "neel": 1.0, "girl": 1.0, "small": 1.0, "boy": 1.0,
	"uncle": 1.0, "sister": 1.0, "mother": 1.0, "father": 1.0, "coach": 1.0,
}


static func make(who: String, with_shadow := true, near := true) -> Rig:
	var model := who if ResourceLoader.exists("res://look/people/%s_skin.res" % who) else "you"
	var r := Rig.new().setup(model, with_shadow, near)
	r.scale = Vector3.ONE * float(PEOPLE[who])
	return r
