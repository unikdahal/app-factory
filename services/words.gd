class_name Words
## All texts come from one file for each language: content/en.json

static var _all := {}


static func say(key: String) -> String:
	if _all.is_empty():
		_all = JSON.parse_string(FileAccess.get_file_as_string("res://content/en.json"))
	return _all.get(key, "[" + key + "]")
