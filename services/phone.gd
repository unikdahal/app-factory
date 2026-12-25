class_name Phone
## The phone itself: exact touch times, vibration, text size. A desktop answers with quiet stand-ins.

static var _bridge: Object
static var _looked := false
static var _offset := 0.0            # engine clock minus touch clock, in ms
static var _measured := -1.0e9


static func bridge() -> Object:
	if not _looked:
		_looked = true
		if Engine.has_singleton("PhoneBridge"):
			_bridge = Engine.get_singleton("PhoneBridge")
	return _bridge


static func now_ms() -> float:
	return Clock.ms()


## All touches since the last call as [kind, time in ms on the engine's clock, place].
static func touches() -> Array:
	var b := bridge()
	if b == null:
		return []
	var now := now_ms()
	if now - _measured > 5000.0:
		# The smallest gap of a few tries is the truest one.
		var best := 1.0e18
		for i in 5:
			var before := now_ms()
			var there: float = b.clockMs()
			var after := now_ms()
			if after - before < best:
				best = after - before
				_offset = (before + after) * 0.5 - there
		_measured = now
	var raw: PackedFloat64Array = b.takeTouches()
	var out := []
	for i in range(0, raw.size(), 4):
		out.append([int(raw[i]), raw[i + 1] + _offset, Vector2(raw[i + 2], raw[i + 3])])
	return out


static func tick(strength: int) -> void:
	if bridge() != null:
		_bridge.tick(strength)


static func soften() -> void:
	if bridge() != null:
		_bridge.soften()


static func other_music() -> bool:
	return bridge() != null and _bridge.otherMusicPlays()


static func calm_motion() -> bool:
	return bridge() != null and _bridge.calmMotion()


## The picture goes to the pictures of the phone, and the person chooses where it goes from there. False: this phone can't.
static func share_picture(png: PackedByteArray, question: String) -> bool:
	return bridge() != null and _bridge.has_method("sharePicture") and _bridge.sharePicture(png, "cricket_%d.png" % int(Time.get_unix_time_from_system()), question)


static var wish_scale := 0.0              # pictures and tests ask for large letters here


static func text_scale() -> float:
	if wish_scale > 0.0:
		return wish_scale
	return clampf(_bridge.textScale(), 0.85, 2.0) if bridge() != null else 1.0


## Real pixels in one dp.
static func dp() -> float:
	if OS.has_feature("android"):
		return maxf(0.75, DisplayServer.screen_get_dpi() / 160.0)
	return maxf(0.5, DisplayServer.window_get_size().x / 392.0)
