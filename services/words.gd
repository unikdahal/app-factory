class_name Words
## All texts come from one file for each language: content/en.json

static var _all := {}


static func say(key: String) -> String:
	if _all.is_empty():
		_all = JSON.parse_string(FileAccess.get_file_as_string("res://content/en.json"))
	return _all.get(key, "[" + key + "]")


## A goal with its number: "Hit a four", "Hit 3 fours".
static func goal(what: String, n: int) -> String:
	return say("goal_" + what + "_one") if n == 1 else say("goal_" + what) % n
