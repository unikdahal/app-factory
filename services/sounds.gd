class_name Sounds
extends Node
## Plays the sounds. All of them are loaded at the start, none during a ball. Every short sound lies in four versions, and the same one
## never comes twice in a row. All files reach the same peak: how loud a thing is in this world stands here, and only here.

const LEVEL := {
	"bat_perfect": 1.0, "bat_good": -1.2, "bat_edge": -5.0, "bat_block": -4.2, "air": -6.5, "gloves": -1.9, "ground": -5.0, "stumps": 0.6, "roof": -3.4,
	"cheer": -0.9, "big_cheer": 0.6, "ooh": -4.2, "aww": -3.4, "hey": -4.2, "breath": -9.5, "chalk": -10.7, "tap": -8.9, "lift": -14.9, "step": -12.2,
	"drum_four": -3.2, "drum_six": -1.9, "clap": -3.2, "clap_big": -0.4, "whistle": -8.4, "beat": -2.1, "glass": -1.9, "page": -9.5,
	"brick": -4.0, "door": -4.4, "wood": -4.6, "shout_a": -4.6, "shout_b": -4.6, "drum": -9.0,
	"ground_wet": -4.6, "step_stone": -12.6, "step_roof": -11.0, "coin": -13.0, "cup": -12.0, "cloth": -15.0, "hinge": -13.0,
	"far_horn": -24.0, "far_dog": -23.0, "far_pot": -25.0, "far_bell": -26.0,
}
const VOICES := ["bablu", "rafi", "small", "sunny", "girl", "boy", "neel", "sister", "mother", "father", "coach", "uncle", "you"]
const VERSIONS := 4
const PIECES := 6                        # of a voice: open, closed, high, low, a question, a laugh
## Which long things sound from both sides and are stored as ogg is the workshop's business: whatever lies there is loaded.
const AIR := -13.0
## Seconds in one bar of each piece: a song may end at every bar, with its own last chord.
const BAR := {"warm": 1.84, "soft": 2.64, "tense": 2.08, "sad": 2.96, "hope": 2.0, "final": 2.4}

var on := true:
	set(v):
		on = v
		if _air != null:
			_air.stream_paused = not v
			_song.stream_paused = not v
var _streams := {}
var _last := {}
var _players: Array[AudioStreamPlayer] = []
var _next := 0
var _air: AudioStreamPlayer
var _over: AudioStreamPlayer              # birds in the morning, crickets at night
var _hour := ""
var _far := 4.0
var _quiet := 0.0
var _song: AudioStreamPlayer
var _end: AudioStreamPlayer
var _song_name := ""
var _song_fade: Tween
var _talk := 0


const GROUPS := ["music", "street", "play"]
const STREET := ["far_horn", "far_dog", "far_pot", "far_bell", "cheer", "big_cheer", "ooh", "aww", "hey", "shout_a", "shout_b", "clap", "clap_big", "whistle", "beat"]


## 0 silent, 1 as it was made. Three sliders in the settings.
static func loud(group: String, k: float) -> void:
	var i := AudioServer.get_bus_index(group)
	if i >= 0:
		AudioServer.set_bus_volume_db(i, linear_to_db(maxf(k * k, 0.0001)))
		AudioServer.set_bus_mute(i, k <= 0.01)


func _ready() -> void:
	for g: String in GROUPS:
		if AudioServer.get_bus_index(g) < 0:
			AudioServer.add_bus()
			AudioServer.set_bus_name(AudioServer.bus_count - 1, g)
		loud(g, float(Store.fetch("loud_" + g, 1.0)))
	# Three places for what lies in the picture: left, in the middle, right.
	for i in 2:
		var side: String = ["left", "right"][i]
		if AudioServer.get_bus_index(side) < 0:
			AudioServer.add_bus()
			var at := AudioServer.bus_count - 1
			AudioServer.set_bus_name(at, side)
			AudioServer.set_bus_send(at, "play")
			var pan := AudioEffectPanner.new()
			pan.pan = [-0.55, 0.55][i]
			AudioServer.add_bus_effect(at, pan)
	var names: Array = LEVEL.keys()
	for v: String in VOICES:
		names.append("voice_" + v)
	for n: String in names:
		var all: Array[AudioStream] = []
		for i in range(1, (PIECES if n.begins_with("voice_") else VERSIONS) + 1):
			var path := "res://sound/made/%s_%d" % [n, i]
			all.append(load(path + (".wav" if ResourceLoader.exists(path + ".wav") else ".ogg")))
		_streams[n] = all
	for i in 16:
		var p := AudioStreamPlayer.new()
		add_child(p)
		_players.append(p)
	_air = AudioStreamPlayer.new()
	var loop: AudioStreamOggVorbis = load("res://sound/made/evening.ogg")
	loop.loop = true
	_air.stream = loop
	_air.volume_db = AIR
	_air.bus = "street"
	add_child(_air)
	_over = AudioStreamPlayer.new()
	_over.bus = "street"
	add_child(_over)
	_song = AudioStreamPlayer.new()
	_song.bus = "music"
	add_child(_song)
	_end = AudioStreamPlayer.new()
	_end.bus = "music"
	add_child(_end)
	if on:
		_air.play()


## The street of this hour. Once in a while something sounds from the next street: a horn, a dog, a pot, a bell. Never the same twice.
func _process(dt: float) -> void:
	if not on or Clock.fixed:
		return
	if Hours.now != _hour:
		_hour = Hours.now
		var own: String = {"morning": "morning", "day": "morning", "dusk": "night", "night": "night"}.get(_hour, "")
		if own == "":
			_over.stop()
		else:
			var s: AudioStreamOggVorbis = load("res://sound/made/%s.ogg" % own)
			s.loop = true
			_over.stream = s
			_over.play()
	if _over.playing:
		_over.volume_db = {"morning": -25.0, "day": -31.0, "dusk": -33.0, "night": -27.0}.get(_hour, -40.0) - 26.0 * _quiet
	_far -= dt
	if _far < 0.0:
		_far = randf_range(5.0, 14.0)
		if _quiet < 0.2:
			var all: Array = {"morning": ["far_bell", "far_pot", "far_dog"], "day": ["far_horn", "far_bell", "far_dog", "far_horn"], "gold": ["far_horn", "far_pot", "far_dog", "far_bell"]}.get(_hour, ["far_dog", "far_pot", "far_dog"])
			var n: String = all[randi() % all.size()]
			_start(n, LEVEL[n] + randf_range(-5.0, 2.0), randf_range(0.94, 1.06), randf_range(-1.0, 1.0))


## Something that happens in the picture sounds from there: left or right, and softer when it is far.
func play_at(name: String, at: Vector3, db := 0.0, pitch := 1.0) -> void:
	if not on or not is_inside_tree():
		return
	var eye := get_viewport().get_camera_3d()
	if eye == null:
		play(name, db, pitch)
		return
	var p := eye.global_transform.affine_inverse() * at
	var side := clampf(1.6 * p.x / maxf(1.0, p.length()), -1.0, 1.0)
	_start(name, db + LEVEL[name] - clampf(20.0 * log(maxf(p.length(), 4.0) / 4.0) / log(10.0) * 0.45, 0.0, 9.0), pitch, side)


## Replays slow down the original kind of impact, including a defensive block.
func impact(contact: int, db: float, pitch := 1.0) -> void:
	match contact:
		BallRule.Contact.PERFECT: play("bat_perfect", db, pitch)
		BallRule.Contact.GOOD: play("bat_good", db, pitch)
		BallRule.Contact.EDGE: play("bat_edge", db, pitch)
		BallRule.Contact.BLOCKED: play("bat_block", db, pitch)


func play(name: String, db := 0.0, pitch := 1.0) -> void:
	if not on:
		return
	if name == "hey":
		name = ["hey", "shout_a", "shout_b"][randi() % 3]          # not always the same children
	_start(name, db + LEVEL[name], pitch)


func _start(name: String, db: float, pitch: float, side := 0.0, one := -1) -> void:
	var count: int = _streams[name].size() if not name.begins_with("voice_") else 4      # question and laugh only where they belong
	var v := randi() % count
	if v == _last.get(name, -1):
		v = (v + 1 + randi() % (count - 1)) % count
	if one >= 0:
		v = one
	_last[name] = v
	var p := _players[_next]
	_next = (_next + 1) % _players.size()
	p.bus = "street" if name in STREET or name.begins_with("voice_") else "left" if side < -0.35 else "right" if side > 0.35 else "play"
	p.stream = _streams[name][v]
	p.volume_db = db
	p.pitch_scale = pitch
	p.play()


## Somebody talks: his own voice, without words, as long as the line is. A question goes up at the end, a loud word is louder.
func speak(who: String, text: String, db := -13.0) -> void:
	_talk += 1
	if not on or not VOICES.has(who):
		return
	var mine := _talk
	var count := clampi(roundi(text.split(" ").size() * 0.8), 2, 9)
	var asks := text.ends_with("?")
	var loud := text.ends_with("!")
	for i in count:
		if mine != _talk or not is_inside_tree():
			return                              # somebody else has begun
		var along := float(i) / count
		var tone := 1.06 - 0.12 * along + randf_range(-0.05, 0.05)
		if asks and i >= count - 2:
			tone += 0.12 * (i - count + 3)
		var laughs := i == 0 and (text.begins_with("Ha") or text.contains("Haha"))
		_start("voice_" + who, db + (4.0 if loud else 0.0) - 3.0 * along + randf_range(-1.5, 1.0), tone, 0.0, 5 if laughs else 4 if asks and i == count - 1 else -1)
		await get_tree().create_timer(randf_range(0.115, 0.165) + (0.16 if i % 4 == 3 else 0.0)).timeout


## Four walls answer a voice, an open roof does not. 0 is the street.
static func room(size: float) -> void:
	var i := AudioServer.get_bus_index("street")
	if i < 0:
		return
	if AudioServer.get_bus_effect_count(i) == 0:
		AudioServer.add_bus_effect(i, AudioEffectReverb.new())
	var e: AudioEffectReverb = AudioServer.get_bus_effect(i, 0)
	e.room_size = 0.12 + 0.30 * size
	e.damping = 0.75
	e.wet = 0.16 * size
	e.dry = 1.0
	e.spread = 0.6
	AudioServer.set_bus_effect_enabled(i, 0, size > 0.01)


## The street holds its breath: 1 is silence.
func hush(amount: float) -> void:
	_quiet = move_toward(_quiet, amount, 0.05)
	_air.volume_db = AIR - 26.0 * _quiet
	if on and not _air.playing:
		_air.play()


## Music of a scene. An empty name lets it end: with the last chord of the piece at the next bar when that is near, or else it fades.
## In a slow film the street sounds slow and deep as well.
func slow_air(on: bool) -> void:
	if _air != null:
		_air.pitch_scale = 0.55 if on else 1.0


func song(name_: String, db := -9.0) -> void:
	if name_ == _song_name:
		return
	var was := _song_name
	_song_name = name_
	if name_ != "" and Phone.other_music():
		name_ = ""                             # somebody listens to his own music: ours stays silent
	if _song_fade != null:
		_song_fade.kill()
	_song_fade = create_tween()
	if _song.playing:
		var wait := 0.0
		if BAR.has(was) and on:
			var bar: float = BAR[was]
			wait = bar - fmod(_song.get_playback_position(), bar)
			if name_ == "" and wait < 1.6:
				_end.stream = load("res://sound/made/end_%s.ogg" % was)
				_end.volume_db = _song.volume_db - 1.0
				_song_fade.tween_interval(wait)
				_song_fade.tween_callback(_end.play)
				_song_fade.tween_property(_song, "volume_db", -50.0, 0.25)
				_song_fade.tween_callback(_song.stop)
				return
		_song_fade.tween_property(_song, "volume_db", -50.0, 0.5)
	if name_ == "":
		_song_fade.tween_callback(_song.stop)
		return
	_song_fade.tween_callback(func() -> void:
		var s: AudioStreamOggVorbis = load("res://sound/made/music_%s.ogg" % name_)
		s.loop = true
		_song.stream = s
		_song.volume_db = -30.0
		if on:
			_song.play())
	_song_fade.tween_property(_song, "volume_db", db, 1.2)
