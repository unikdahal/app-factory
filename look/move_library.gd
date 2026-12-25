class_name MoveLibrary
extends Resource
## All finished movements in one file. Made by look/make/library.gd, never by hand.

@export var clips := {}

static var _all: MoveLibrary
static var _known := {}


static func shot(name_: String, height: int, line: int) -> Clip:
	var key := "%s/%d/%d" % [name_, height, line]
	if not _known.has(key):
		if _all == null:
			_all = load("res://look/library/shots.res") if ResourceLoader.exists("res://look/library/shots.res") else MoveLibrary.new()
		_known[key] = Clip.from(_all.clips[key]) if _all.clips.has(key) else null
	return _known[key]


const CATCH := [0.55, 0.95, 1.35, 1.95, 2.50]
const DIVE := [0.16, 0.45, 0.80, 1.15, 1.50]

static var _bodies: MoveLibrary


static func bodies() -> Array:
	return (load("res://look/library/bodies.res") as MoveLibrary).clips.keys()


static func body(name_: String) -> Clip:
	if not _known.has(name_):
		if _bodies == null:
			_bodies = load("res://look/library/bodies.res")
		_known[name_] = Clip.from(_bodies.clips[name_])
	return _known[name_]
