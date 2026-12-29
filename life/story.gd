class_name Story
extends Control
## A scene plays like a film: places, faces, a thing shown from near, a question that has to be answered.
## A line is ["who", mood, "text", {"act", "if"}], {"note"}, {"show", "text"} or {"ask", "options"}.

signal done

var stage: Stage
var sounds: Sounds
var insert: Insert
var _lines: Array = []
var _at := -1
var _shown := 0.0
var _speed := 40.0
var _box: PanelContainer
var _name: Label
var _text: RichTextLabel
var _note: Label
var _more: Draw
var _choices: VBoxContainer
var _bars: Control
var _bar := 0.0
var _black := 1.0
var _black_to := 0.0
var _title := {}
var _music := "soft"
var _dreams := 0
var _title_t := 0.0
var _wait_choice := false
var _skipping := false
var _scene := ""
var _ended := false
var _breath := 0.0                       # a short stop after a full stop, as when somebody talks


func _ready() -> void:
	set_anchors_and_offsets_preset(PRESET_FULL_RECT)
	visible = false
	mouse_filter = MOUSE_FILTER_STOP
	insert = Insert.new()
	insert.set_anchors_and_offsets_preset(PRESET_FULL_RECT)
	add_child(insert)
	var fade := TextureRect.new()
	var g := GradientTexture2D.new()
	g.fill_to = Vector2(0, 1)
	g.gradient = Gradient.new()
	g.gradient.colors = PackedColorArray([Color(Ui.DEEP, 0.0), Color(Ui.DEEP, 0.92)])
	fade.texture = g
	fade.set_anchors_and_offsets_preset(PRESET_FULL_RECT)
	fade.anchor_top = 0.55
	fade.offset_top = 0
	fade.stretch_mode = TextureRect.STRETCH_SCALE
	fade.mouse_filter = MOUSE_FILTER_IGNORE
	add_child(fade)
	_box = PanelContainer.new()
	_box.add_theme_stylebox_override("panel", Ui.panel(Color(Ui.PANEL, 0.94), 22, Vector4(20, 26, 20, 20)))
	_box.mouse_filter = MOUSE_FILTER_IGNORE
	add_child(_box)
	_text = RichTextLabel.new()
	_text.add_theme_font_override("normal_font", Ui.font())
	_text.add_theme_font_size_override("normal_font_size", 21)
	_text.add_theme_color_override("default_color", Color.WHITE)
	_text.mouse_filter = MOUSE_FILTER_IGNORE
	_text.scroll_active = false
	_text.custom_minimum_size = Vector2(0, 92)
	_box.add_child(_text)
	_name = Ui.label("", 19, true, Color("#3A2300"))
	_name.autowrap_mode = TextServer.AUTOWRAP_OFF
	_name.add_theme_stylebox_override("normal", Ui.box(Ui.GOLD, 14, Vector4(16, 2, 16, 2)))
	add_child(_name)
	_note = Ui.label("", 22, false, Color("#F4EBD4"))
	_note.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	_note.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	_note.add_theme_stylebox_override("normal", _band())
	add_child(_note)
	_choices = VBoxContainer.new()
	_choices.add_theme_constant_override("separation", 10)
	add_child(_choices)
	_more = Draw.icon("back", 34, Ui.GOLD)
	_more.rotation = PI
	_more.pivot_offset = Vector2(17, 17)
	add_child(_more)
	_rain = Control.new()
	_rain.mouse_filter = MOUSE_FILTER_IGNORE
	_rain.set_anchors_and_offsets_preset(PRESET_FULL_RECT)
	_rain.draw.connect(_draw_rain)
	add_child(_rain)
	move_child(_rain, 0)
	_bars = Control.new()
	_bars.mouse_filter = MOUSE_FILTER_IGNORE
	_bars.set_anchors_and_offsets_preset(PRESET_FULL_RECT)
	_bars.draw.connect(_draw_bars)
	add_child(_bars)
	var skip := Ui.big(Words.say("skip"), 2, 17)
	skip.custom_minimum_size = Vector2(84, 48)
	skip.pressed.connect(_skip)
	skip.name = "skip"
	add_child(skip)
	resized.connect(_layout)
	_layout()


func _layout() -> void:
	# Four lines of text make the box taller.
	var f := Ui.font()
	var tall := f.get_multiline_string_size(_text.text, HORIZONTAL_ALIGNMENT_LEFT, size.x - 28 - 42, 21).y
	var h := maxf(146.0, tall + 56.0)
	_text.custom_minimum_size.y = h - 54.0
	_box.position = Vector2(14, size.y - h - 40)
	_box.size = Vector2(size.x - 28, h)
	_name.position = _box.position + Vector2(18, -17)
	var s: Button = get_node("skip")
	s.position = Vector2(size.x - 98, Ui.top_notch(self) + 34)


## title: {"small", "big"} is shown on black before the first picture.
func play(scene: String, title := {}) -> void:
	var s: Dictionary = Career.book().scenes.get(scene, {})
	_scene = scene
	if s.is_empty():
		Career.saw(scene)
		done.emit.call_deferred()
		return
	_lines = _made_ready(s.lines)
	visible = true
	_ended = false
	_title = title
	_title_t = 0.0
	_black = 1.0
	_black_to = 1.0 if not title.is_empty() else 0.0
	_skipping = false
	_wait_choice = false
	_clear()
	# Who sits with his first words has been sitting there before them.
	var acts: Dictionary = s.get("acts", {}).duplicate()
	var heard := {}
	for l: Variant in _lines:
		if l is Array and not heard.has(l[0]):
			heard[l[0]] = true
			if l.size() > 3 and l[3] is Dictionary and l[3].get("act", "") == "sit" and not acts.has(l[0]):
				acts[l[0]] = "sit"
	# Usually whoever speaks first stands on the left. Where somebody sits down, everybody has his own place.
	var who: Array = _people(s.lines)
	var first: Array = s.get("order", []).filter(func(w: String) -> bool: return w in who)
	stage.set_scene(s.place, s.hour, first + who.filter(func(w: String) -> bool: return not w in first), acts, s.get("late", []), s)
	_rain.visible = s.hour == "rain"
	_music = s.get("music", "soft")
	_dreams = 0
	if not (_lines[0] is Dictionary and _lines[0].get("show", "") == "dream"):
		sounds.song(_music)
	_at = -1
	_strongest = _find_strongest()
	_answers = []
	_quiet = 0.0
	_place_first = _lines.size() > 1
	if _pick_up(scene):
		_place_first = false
		_title = {}
		_black_to = 0.0
		_next()
	elif title.is_empty():
		_next()


var _strongest := -1


## The sentence for which the eye goes quite near: short, with a feeling, not at the beginning. Every scene has one.
func _find_strongest() -> int:
	var best := -1
	var most := 0.0
	for i in range(2, _lines.size()):
		var l: Variant = _lines[i]
		if not l is Array or l.size() > 3 and (l[3].has("see") or l[3].get("act", "") in ["cheer", "away"]):
			continue
		var words := String(l[2]).split(" ").size()
		var x: float = [0.0, 0.7, 1.6, 0.9, 0.3, 1.0][clampi(int(l[1]), 0, 5)] + 1.0 - absf(words - 7.0) / 12.0 + 0.8 * float(i) / _lines.size()
		if String(l[2]).ends_with("!"):
			x -= 0.5
		if x > most:
			most = x
			best = i
	return best


## A scene counts when its last line has been heard. Whoever closes the game before comes back to the line where he stopped, and
## what he has answered so far stays answered.
var _answers: Array = []                 # [the line of the question, which answer], one after the other


func _pick_up(scene: String) -> bool:
	var was: Dictionary = Store.fetch("scene", {})
	if was.get("id", "") != scene or Career.seen(scene):
		return false
	for a: Array in was.answers:
		var i := int(a[0])
		if i >= _lines.size() or not (_lines[i] is Dictionary and _lines[i].has("options")) or int(a[1]) >= _lines[i].options.size():
			return false
		_at = i
		_follow(_lines[i].options[int(a[1])])
		_answers.append([i, int(a[1])])
	_at = clampi(int(was.at) - 1, -1, _lines.size() - 2)
	return _at >= 0 or not _answers.is_empty()


func _bookmark() -> void:
	if not Career.seen(_scene):
		Store.put("scene", {"id": _scene, "at": _at, "answers": _answers})


## Only what fits to the answers so far, and nothing longer than a box can hold: the rest comes with the next tap.
func _made_ready(all: Array) -> Array:
	var out: Array = []
	for l: Variant in all:
		if not _fits(l):
			continue
		if not l is Array or String(l[2]).length() <= LONG:
			out.append(l)
			continue
		var parts := in_two(l[2])
		for i in parts.size():
			var one: Array = l.duplicate()
			one[2] = parts[i]
			if i > 0 and one.size() > 3 and one[3] is Dictionary and one[3].has("see"):
				one[3] = one[3].duplicate()
				one[3].erase("see")               # the second half has a picture of its own
			out.append(one)
	return out


const LONG := 100


## Cuts a long line where the speaker breathes: after a sentence, as near to the middle as possible.
static func in_two(t: String) -> PackedStringArray:
	var best := -1
	for enough: String in [".!?", ",:"]:
		for i in range(12, t.length() - 12):
			if t[i] == " " and (t[i - 1] in enough or (t[i - 1] == "\"" and t[i - 2] in enough)):
				if t.substr(i - 4, 4) == " ..." or maxi(i, t.length() - i) > LONG:
					continue
				if best < 0 or absi(i * 2 - t.length()) < absi(best * 2 - t.length()):
					best = i
		if best > 0:
			return PackedStringArray([t.left(best), t.substr(best + 1)])
	return PackedStringArray([t])


func _fits(l: Variant) -> bool:
	var c := ""
	if l is Array:
		c = l[3].get("if", "") if l.size() > 3 else ""
	else:
		c = l.get("if", "")
	return Career.holds(c)


## Everybody who says something in these lines, also after a choice.
func _people(lines: Array) -> Array:
	var who: Array = []
	for l: Variant in lines:
		if l is Array:
			if _fits(l) and not who.has(l[0]) and l[0] != "machine":
				who.append(l[0])
		elif l.has("options"):
			if not who.has("you"):
				who.append("you")
			for o: Dictionary in l.options:
				for w: String in _people(o.then):
					if not who.has(w):
						who.append(w)
	return who.slice(0, 5)


func _clear() -> void:
	_box.visible = false
	_name.visible = false
	_note.visible = false
	_more.visible = false
	insert.visible = false
	if is_instance_valid(_notice):
		_notice.visible = true
	for c in _choices.get_children():
		c.queue_free()


func _next() -> void:
	_at += 1
	if _at >= _lines.size():
		_finish()
		return
	_bookmark()
	var l: Variant = _lines[_at]
	_clear()
	_shown = 0.0
	_breath = 0.0
	if _dreams > 0 and not (l is Dictionary and l.get("show", "") == "dream"):
		_dreams = 0
		sounds.song(_music, -10.0)           # awake again
	if not _skipping or not (l is Array):
		stage.other_end((l[3] if l is Array and l.size() > 3 else l if l is Dictionary else {}).get("at", "") != "")
	if l is Array:
		if _skipping:
			_next()
			return
		if _at == 0 and _place_first:
			# First the place, with nobody talking.
			_place_first = false
			_at = -1
			_quiet = 1.2
			return
		var more: Dictionary = l[3] if l.size() > 3 else {}
		_takes(more)
		stage.strong = _at == _strongest
		if l[0] == "machine":
			stage.see("machine")                  # it has a voice, but no face
		else:
			stage.speak(l[0], int(l[1]), more.get("act", ""), l[2])
		if more.has("see"):
			stage.see(more.see)
			stage.talker = l[0]
		_name.text = Career.name_of(l[0])
		_name.reset_size()
		var met: Dictionary = Store.fetch("met", {})
		if l[0] != "you" and not met.has(l[0]):
			# The first time one hears who that is.
			met[l[0]] = true
			Store.put("met", met)
			var from_all: Array = Career.book().who + (Career.book_of(0).who if Career.chapter() > 0 else [])
			for w: Dictionary in from_all:
				if w.who == l[0]:
					_tell("%s: %s" % [_name.text, w.lines[0][1]], l[0])
		_text.text = l[2]
		_text.visible_characters = 2
		_shown = 2.0                             # the box opens together with the first letters
		_layout()
		_box.visible = true
		_name.visible = true
		sounds.play("tap", -14.0)
	elif l.has("ask"):
		_ask(l)
	elif _skipping:
		_next()
	elif l.has("show"):
		stage.talker = ""
		insert.open("dream_bat" if l.show == "dream" and _dreams > 0 else l.show)      # first the ground, then you in it
		if is_instance_valid(_notice):
			_notice.visible = false
		_say_note(l.text)
		if l.show == "dream":
			# The full ground, and then nobody breathes.
			_dreams += 1
			sounds.song("final" if _dreams == 1 else "", -7.0)
			sounds.play("big_cheer" if _dreams == 1 else "breath", -8.0)
			return
		sounds.play("page" if l.show in ["sheet16", "sheet10", "sheet11", "sheet7", "sheet_gone", "sheet3", "sheet2", "sheet_ink", "page16", "page0", "page301", "boxes301", "eleven", "busstop", "good", "list30"] else {"zero": "stumps", "sticks": "stumps", "sticks2": "stumps", "sky": "aww", "window": "glass", "trunk": "gloves", "trunk_open": "page", "letters": "page", "letter12": "page", "photo": "page", "ticket": "page"}.get(l.show, "lift"), -6.0)
	else:
		stage.talker = ""
		_takes(l)
		if l.has("see"):
			stage.see(l.see)
		elif _at > 0:
			stage.wide()
		_say_note(l.note)


## What a thing sounds like when a hand closes on it.
static func _noise_of(thing: String) -> String:
	for x: Array in [["tea glass bowl water", "cup"], ["letter book paper ticket", "page"], ["door box broom bat", "wood"]]:
		for w: String in String(x[0]).split(" "):
			if thing.contains(w):
				return x[1]
	return "cloth"


## Somebody takes something into his hands, or puts it down: {"hold": {"father": "broom", "you": ""}}
func _takes(l: Dictionary) -> void:
	for who: String in l.get("hold", {}):
		if l.hold[who] == "":
			stage._holds.erase(who)
			sounds.play("cloth", -2.0)
		else:
			stage._holds[who] = l.hold[who]
			sounds.play(_noise_of(l.hold[who]), -2.0)
	for who: String in l.get("acts", {}):
		stage.does(who, l.acts[who])
	if l.has("sound"):
		sounds.play(l.sound, -8.0)
	if l.has("gear"):
		stage.helmet(l.gear)


## The dark soft ground under words that nobody says. They can be read on sand, on shirts and on the sky.
static func _band() -> StyleBoxFlat:
	var b := Ui.box(Color(Ui.DEEP, 0.80), 18, Vector4(18, 12, 18, 12))
	b.shadow_color = Color(Ui.DEEP, 0.45)
	b.shadow_size = 12
	return b


var _note_size := Vector2()


func _say_note(t: String) -> void:
	_note.text = t
	var wide := size.x - 44.0
	var tall := Ui.font().get_multiline_string_size(t, HORIZONTAL_ALIGNMENT_LEFT, wide - 36.0, 22).y + 30.0
	_note_size = Vector2(wide, tall)
	_note.size = _note_size
	_note.position = Vector2(22, size.y - 52.0 - tall)
	_note.visible_ratio = 0.0
	_note.visible = true


func _ask(l: Dictionary) -> void:
	_wait_choice = true
	stage.quiet_mouth = true               # whoever asked goes on looking at you
	_takes(l)
	if l.has("see"):
		stage.see(l.see)
	_note.visible = false
	if l.has("who"):
		# Somebody asks. His name stands over it, as over all he says.
		var row := HBoxContainer.new()
		row.alignment = BoxContainer.ALIGNMENT_CENTER
		var n := Ui.label(Career.name_of(l.who), 19, true, Color("#3A2300"))
		n.autowrap_mode = TextServer.AUTOWRAP_OFF
		n.add_theme_stylebox_override("normal", Ui.box(Ui.GOLD, 14, Vector4(16, 2, 16, 2)))
		row.add_child(n)
		_choices.add_child(row)
	var q := Ui.label(l.ask, 20, true, Ui.GOLD if not l.has("who") else Color.WHITE)
	q.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	q.add_theme_stylebox_override("normal", _band())
	_choices.add_child(q)
	for o: Dictionary in l.options:
		var b := Ui.big(o.say, 1, 20)
		b.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
		b.custom_minimum_size = Vector2(size.x - 44, 68)
		b.pressed.connect(_choose.bind(o))
		_choices.add_child(b)
	_choices.size = Vector2(size.x - 44, 0)
	_choices.reset_size()
	_place_choices()
	_place_choices.call_deferred()
	_choices.modulate.a = 0.0
	create_tween().tween_property(_choices, "modulate:a", 1.0, 0.25)
	sounds.play("lift", -10.0)


## They stand on the lower edge, however many lines they have.
func _place_choices() -> void:
	_choices.size = Vector2(size.x - 44, 0)
	_choices.position = Vector2(22, size.y - 44 - _choices.get_combined_minimum_size().y)


func _choose(o: Dictionary) -> void:
	if not _wait_choice:
		return
	_wait_choice = false
	_skipping = false
	sounds.play("drum_four", -12.0)
	if not Career.seen(_scene):              # who reads it again decides nothing any more
		Career.leave_marks(o.does)
		_remembers(o.does)
	_answers.append([_at, _lines[_at].options.find(o)])
	_follow(o)
	_bookmark()
	Store.save()
	_next()


## Somebody will remember what you just said, and the game tells you who.
func _remembers(does: Dictionary) -> void:
	for k: String in does:
		var who: String = Career.ALSO.find_key(k) if Career.ALSO.values().has(k) else k
		if Career.book().people.has(who) and (does[k] is int or does[k] is float):
			_tell(Words.say("remembers" if float(does[k]) > 0.0 else "remembers_too") % Career.name_of(who), who)
			return


var _notice: PanelContainer

## The most recent introduction or choice, above the speaker.
func _tell(text: String, who: String) -> void:
	if is_instance_valid(_notice):
		_notice.hide()
		_notice.queue_free()
	var row := PanelContainer.new()
	_notice = row
	row.add_theme_stylebox_override("panel", Ui.box(Color(Ui.DEEP, 0.86), 22, Vector4(8, 5, 18, 5)))
	var h := HBoxContainer.new()
	h.add_theme_constant_override("separation", 10)
	h.add_child(Ui.face(who, 34.0, Ui.GOLD))
	var l := Ui.label(text, 17, true, Color.WHITE)
	l.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	# Give the label its available width before the first container sort.
	# Otherwise its initial minimum can be a whole line per letter.
	l.size.x = maxf(size.x - 28 - 26 - 34 - 10, 1.0)
	l.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	h.add_child(l)
	row.add_child(h)
	row.mouse_filter = MOUSE_FILTER_IGNORE
	row.minimum_size_changed.connect(func() -> void: row.offset_bottom = row.offset_top + row.get_combined_minimum_size().y)
	row.anchor_right = 1.0
	row.offset_left = 14
	row.offset_right = -14
	add_child(row)
	row.position.y = Ui.top_notch(self) + 84
	row.visible = not insert.visible                      # a sheet of paper is read alone
	row.modulate.a = 0.0
	var t := row.create_tween()
	t.tween_property(row, "modulate:a", 1.0, 0.2)
	t.tween_interval(clampf(text.length() / 17.0, 2.0, 5.0))
	t.tween_property(row, "modulate:a", 0.0, 0.3)
	t.tween_callback(row.queue_free)


## What follows depends on what was just decided.
func _follow(o: Dictionary) -> void:
	var rest: Array = _lines.slice(_at + 1)
	var all: Array = Career.book().scenes[_scene].lines
	for i in all.size():
		if all[i] is Dictionary and all[i].get("options", []).has(o):
			rest = all.slice(i + 1)
	_lines = _made_ready(o.then + rest)
	_at = -1


## Goes to the next question, or to the end. A question can't be skipped, because the story needs the answer.
func _skip() -> void:
	if _wait_choice or _ended:
		return
	_title = {}
	_black_to = 0.0
	_quiet = 0.0
	_place_first = false
	_skipping = true
	_next()


func _finish() -> void:
	if not visible or _ended:
		return
	_ended = true
	Career.saw(_scene)
	Store.data.erase("scene")
	Store.save()
	_clear()
	stage.talker = ""
	sounds.song("")
	if _skipping or Clock.fixed or DisplayServer.get_name() == "headless":
		done.emit()
		return
	# The place goes on for a breath after the last word, and it gets dark.
	_black_to = 1.0
	var which := _scene
	get_tree().create_timer(0.6).timeout.connect(func() -> void:
		if _ended and _scene == which:
			done.emit())


var _place_first := false
var _quiet := 0.0                        # the place alone, before the first word


func _process(dt: float) -> void:
	if not visible:
		return
	if _quiet > 0.0 and _black < 0.6:
		_quiet -= dt
		if _quiet <= 0.0:
			_next()
	_black = move_toward(_black, _black_to, dt / 0.45)
	_bar = move_toward(_bar, 1.0, dt / 0.5)
	_bars.queue_redraw()
	if _wait_choice:
		_place_choices()
	if not _title.is_empty():
		_title_t += dt
		if _title_t > 2.5:
			_title = {}
			_black_to = 0.0
			_next()
		return
	_breath -= dt
	if _breath <= 0.0:
		var before := int(_shown)
		_shown += dt * _speed
		if _box.visible and _shown < 900.0 and int(_shown) > before and before > 0 and int(_shown) < _text.text.length():
			var c := _text.text[int(_shown) - 1]
			if _text.text[int(_shown)] == " " and c in ".!?,":
				_breath = 0.07 if c == "," else 0.20
	if _box.visible:
		_text.visible_characters = int(_shown)
		var full := _shown >= _text.text.length()
		stage.quiet_mouth = full
		_more.visible = full
	elif _note.visible:
		if _note.size != _note_size:
			_note.size = _note_size              # it had measured itself for a narrower text, and the words stood below the screen
		_note.modulate.a = clampf(_shown / 5.0, 0.0, 1.0)         # no empty box before the first word
		_note.visible_ratio = clampf(_shown / maxf(1.0, _note.text.length()), 0.0, 1.0)
		_more.visible = _shown > _note.text.length()
	if _rain.visible:
		_rain.queue_redraw()
	_more.position = Vector2(size.x - 62 + 3.0 * sin(Time.get_ticks_msec() / 240.0), size.y - 82)


var _rain: Control


## It rains in front of the awning: near drops long and fast, far ones short and pale.
func _draw_rain() -> void:
	var now := Clock.ms() / 1000.0
	for i in 110:
		var z := 0.35 + 0.65 * fmod(i * 0.618, 1.0)
		var u := fmod(now * (0.9 + 0.8 * z) + i * 0.381, 1.0)
		var round_ := floorf(now * (0.9 + 0.8 * z) + i * 0.381)
		var x := fmod(i * 0.731 + round_ * 0.273, 1.0) * (size.x + 60.0) - 20.0
		var p := Vector2(x - 26.0 * u, (size.y + 90.0) * u - 60.0)
		_rain.draw_line(p, p + Vector2(-2.6, 26.0) * (0.5 + z), Color(0.86, 0.91, 0.97, 0.10 + 0.20 * z), 0.8 + 0.9 * z, true)


func _draw_bars() -> void:
	var h := 26.0 * _bar + Ui.top_notch(self) * 0.0
	_bars.draw_rect(Rect2(0, 0, size.x, h), Color.BLACK)
	_bars.draw_rect(Rect2(0, size.y - h, size.x, h), Color.BLACK)
	if _black > 0.0:
		_bars.draw_rect(Rect2(Vector2(), size), Color(0.02, 0.03, 0.06, _black))
	if not _title.is_empty():
		var a := clampf(_title_t / 0.5, 0.0, 1.0) * clampf((2.5 - _title_t) / 0.4, 0.0, 1.0)
		var f := Ui.font(true)
		var y := size.y * 0.46
		for q: Array in [[_title.small, 19, Ui.GOLD, y - 34.0], [_title.big, 34, Color.WHITE, y + 8.0]]:
			var px: int = q[1]
			var w := f.get_string_size(q[0], HORIZONTAL_ALIGNMENT_LEFT, -1, px).x
			if w > size.x - 40.0:
				px = int(px * (size.x - 40.0) / w)
				w = f.get_string_size(q[0], HORIZONTAL_ALIGNMENT_LEFT, -1, px).x
			_bars.draw_string(f, Vector2((size.x - w) * 0.5, q[3]), q[0], HORIZONTAL_ALIGNMENT_LEFT, -1, px, Color(q[2], a))
		var l := 60.0 * clampf(_title_t / 1.2, 0.0, 1.0)
		_bars.draw_line(Vector2(size.x * 0.5 - l, y + 34), Vector2(size.x * 0.5 + l, y + 34), Color(Ui.GOLD, a * 0.7), 2.0, true)


var _turned := 0.0


func _gui_input(e: InputEvent) -> void:
	# A finger that moves over a thing turns it. A finger that only touches goes on.
	if insert.visible and not insert.what.begins_with("dream"):
		if e is InputEventMouseMotion and e.button_mask != 0:
			_turned += e.relative.length()
			insert.turn(e.relative)
			accept_event()
			return
		if e is InputEventMouseButton and e.button_index == MOUSE_BUTTON_LEFT:
			accept_event()
			if e.pressed:
				_turned = 0.0
			else:
				insert.let_go()
				if _turned < 14.0:
					tap()
			return
	if e is InputEventMouseButton and e.pressed and e.button_index == MOUSE_BUTTON_LEFT:
		accept_event()
		tap()


func tap() -> void:
	if not _title.is_empty():
		_title_t = maxf(_title_t, 2.1)
		return
	if _wait_choice or _ended:
		return
	if _quiet > 0.0:
		_quiet = 0.0
		_next()
		return
	var long_: int = _text.text.length() if _box.visible else _note.text.length()
	if _shown < long_:
		_shown = 1000.0
	else:
		_next()
