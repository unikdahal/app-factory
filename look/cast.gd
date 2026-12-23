class_name Cast
## The people of the story: body, clothes, size. One place, so everybody looks the same in every scene.

## body, wear(skin, shirt, trousers, shoes, hair, trim), size, pattern of the shirt
static var PEOPLE := {
	"you": ["batter", Looks.wear(0, Color("#0B7F86"), Color("#3B4468"), Color("#E9E3D8"), Color("#1A1318"), Color("#EDE6D6")), 1.0, 1],
	"bablu": ["bowler", Looks.wear(1, Color("#E6E0D2"), Color("#5A3548"), Color("#8D8478"), Color("#17110F"), Color("#A8452F")), 0.98, 2],
	"sister": ["kid_b", Looks.wear(3, Color("#C8693F"), Color("#EAD9B8"), Color("#6D4A3A"), Color("#1C1315"), Color("#E9B44C")), 0.80, 4],
	"mother": ["mother", Looks.wear(3, Color("#7D3450"), Color("#D9B27C"), Color("#5A3B30"), Color("#1D1517"), Color("#D9A441")), 0.95, 4],
	"father": ["father", Looks.wear(0, Color("#B9B39F"), Color("#5B5046"), Color("#3A2C26"), Color("#4A4342"), Color("#8E8874")), 1.02, 3],
	"coach": ["man", Looks.wear(2, Color("#DDE0DC"), Color("#394057"), Color("#E8E4DA"), Color("#8E8A86"), Color("#F1EDE2")), 1.03, 3],
	"neel": ["rich_boy", Looks.wear(3, Color("#F0EDE4"), Color("#F0EDE4"), Color("#F6F4EE"), Color("#241A18"), Color("#31407A")), 1.02, 1],
	"boy": ["kid_a", Looks.wear(2, Color("#D9982F"), Color("#47506F"), Color("#C9BCA4"), Color("#19120F"), Color("#EDE3CF")), 0.92, 0],
	"girl": ["kid_b", Looks.wear(0, Color("#5F6E92"), Color("#B98C5D"), Color("#EFE6D6"), Color("#1C1315"), Color("#EDE3CF")), 0.94, 0],
	"small": ["kid_c", Looks.wear(1, Color("#A8452F"), Color("#8C7355"), Color("#D5CBBB"), Color("#19120F"), Color("#D9B04A")), 0.86, 2],
}


static func make(who: String, with_shadow := true) -> Rig:
	var d: Array = PEOPLE[who]
	var r := Rig.new().setup(d[0], d[1], with_shadow)
	r.scale = Vector3.ONE * d[2]
	r.material.set_shader_parameter("pattern", float(d[3]))
	return r
