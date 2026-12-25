class_name Words
## All texts come from one file for each language: content/en.json. A new language is a new file beside it, nothing else.

static var _all := {}
static var _now := "en"


static func say(key: String) -> String:
	if _all.is_empty():
		take(_now)
	return _all.get(key, "[" + key + "]")


static func has(key: String) -> bool:
	if _all.is_empty():
		take(_now)
	return _all.has(key)


static func now() -> String:
	return _now


## What another language does not say yet stands there in English.
static func take(language: String) -> void:
	_all = JSON.parse_string(FileAccess.get_file_as_string("res://content/en.json"))
	_now = "en"
	if language != "en" and languages().has(language):
		_all.merge(JSON.parse_string(FileAccess.get_file_as_string("res://content/%s.json" % language)), true)
		_now = language


static func languages() -> Array:
	return ["en", "hi", "ne"].filter(func(l: String) -> bool: return FileAccess.file_exists("res://content/%s.json" % l))


## Every language in its own letters.
static func name_of(language: String) -> String:
	return {"en": "English", "hi": "हिन्दी", "ne": "नेपाली"}[language]


## A goal with its number: "Hit a four", "Hit 3 fours".
static func goal(what: String, n: int) -> String:
	return say("goal_" + what + "_one") if n == 1 else (say("goal_" + what) % n if say("goal_" + what).contains("%d") else say("goal_" + what))
