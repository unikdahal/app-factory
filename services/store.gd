class_name Store
## Saving. Two files take turns, each with a version, a number and a checksum. If one is broken, the other one is used.
## Once a day a third copy is laid aside. Three careers have a place on one phone.

const VERSION := 1
const PLACES := 3
## What belongs to the phone and the hand, not to one career. A new career takes it along.
const OF_THE_HAND := ["control", "hand", "fit", "aid", "arrows", "vibration", "calm", "sound", "loud_music", "loud_street", "loud_play", "light", "language"]

static var folder := "user://"
static var place := 0                     # which of the three careers
static var data := {}
static var rescued := ""                  # the day of the copy that saved us, or nothing
static var _turn := 0
static var _number := 0


static func _path(i: int, of: int) -> String:
	return folder + ("career_%d.json" % i if of == 0 else "career_%s_%d.json" % ["abc"[of], i])


static func _day_path(of: int) -> String:
	return folder + "career_day%d.json" % of


static func open() -> void:
	place = 0
	if FileAccess.file_exists(folder + "place.txt"):
		place = clampi(FileAccess.get_file_as_string(folder + "place.txt").to_int(), 0, PLACES - 1)
	_load()


static func _load() -> void:
	data = {}
	rescued = ""
	_number = 0
	_turn = 0
	var there := false
	for i in 2:
		there = there or FileAccess.file_exists(_path(i, place))
		var d := _read(_path(i, place))
		if not d.is_empty() and int(d.number) > _number:
			_number = int(d.number)
			data = d.data
			_turn = 1 - i
	if _number == 0 and there:
		# Both are broken. The copy of the last day is better than nothing, and we say so.
		var d := _read(_day_path(place))
		if not d.is_empty():
			data = d.data
			_number = int(d.number)
			rescued = String(d.get("day", "?"))


static func save() -> bool:
	_number += 1
	var body := JSON.stringify({"version": VERSION, "number": _number, "data": data})
	if not _write(_path(_turn, place), body):
		return false
	_turn = 1 - _turn
	var day := Time.get_date_string_from_system()
	if data.get("day_copy", "") != day and data.has("seen"):
		data["day_copy"] = day
		_write(_day_path(place), JSON.stringify({"version": VERSION, "number": _number, "day": day, "data": data}))
	return true


static func _write(path: String, body: String) -> bool:
	var f := FileAccess.open(path, FileAccess.WRITE)
	if f == null:
		return false
	f.store_string(body.sha256_text() + "\n" + body)
	f.close()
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


## What lies in one of the three places, without opening it. Empty: nobody plays there.
static func peek(of: int) -> Dictionary:
	if of == place:
		return data
	var best := {}
	for i in 2:
		var d := _read(_path(i, of))
		if not d.is_empty() and (best.is_empty() or int(d.number) > int(best.number)):
			best = d
	return best.get("data", {})


## Another career is opened. The hand and the phone stay the same.
static func choose(of: int) -> void:
	save()
	var hand := {}
	for k: String in OF_THE_HAND:
		if data.has(k):
			hand[k] = data[k]
	place = clampi(of, 0, PLACES - 1)
	var f := FileAccess.open(folder + "place.txt", FileAccess.WRITE)
	if f != null:
		f.store_string(str(place))
		f.close()
	_load()
	if data.is_empty():
		data = hand
	save()


static func erase(of: int) -> void:
	for path: String in [_path(0, of), _path(1, of), _day_path(of)]:
		if FileAccess.file_exists(path):
			DirAccess.remove_absolute(path)
	if of == place:
		data = {}
		_number = 0
		_turn = 0


static func fetch(key: String, otherwise: Variant) -> Variant:
	return data.get(key, otherwise)


static func put(key: String, value: Variant) -> void:
	data[key] = value
