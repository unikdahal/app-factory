class_name Store
## Saving. Two files take turns, each with a version, a number and a checksum.
## If one is broken, the other one is used.

const VERSION := 1

static var folder := "user://"
static var data := {}
static var _turn := 0
static var _number := 0


static func open() -> void:
	data = {}
	_number = 0
	for i in 2:
		var d := _read(folder + "career_%d.json" % i)
		if not d.is_empty() and int(d.number) > _number:
			_number = int(d.number)
			data = d.data
			_turn = 1 - i


static func save() -> bool:
	_number += 1
	var body := JSON.stringify({"version": VERSION, "number": _number, "data": data})
	var path := folder + "career_%d.json" % _turn
	var f := FileAccess.open(path, FileAccess.WRITE)
	if f == null:
		return false
	f.store_string(body.sha256_text() + "\n" + body)
	f.close()
	_turn = 1 - _turn
	return true


static func _read(path: String) -> Dictionary:
	if not FileAccess.file_exists(path):
		return {}
	var text := FileAccess.get_file_as_string(path)
	var cut := text.find("\n")
	if cut != 64 or text.substr(cut + 1).sha256_text() != text.substr(0, 64):
		return {}
	var d: Variant = JSON.parse_string(text.substr(cut + 1))
	if d is Dictionary and d.has("number") and d.has("data"):
		return d
	return {}


static func fetch(key: String, otherwise: Variant) -> Variant:
	return data.get(key, otherwise)


static func put(key: String, value: Variant) -> void:
	data[key] = value
