class_name Sounds
extends Node
## Plays the sounds. All of them are loaded at the start, none during a ball.

const NAMES := ["bat_perfect", "bat_good_1", "bat_good_2", "bat_edge", "bat_block", "air", "gloves", "ground_0", "ground_1", "ground_2",
	"stumps", "roof", "cheer", "big_cheer", "ooh", "aww", "hey", "breath", "chalk", "tap", "lift", "step", "drum_four", "drum_six", "clap", "clap_big", "whistle", "beat", "glass", "page"]

var on := true:
	set(v):
		on = v
		if _air != null:
			_air.stream_paused = not v
			_song.stream_paused = not v
var _streams := {}
var _players: Array[AudioStreamPlayer] = []
var _next := 0
var _air: AudioStreamPlayer
var _quiet := 0.0
var _song: AudioStreamPlayer
var _song_name := ""
var _song_fade: Tween


func _ready() -> void:
	for n: String in NAMES:
		_streams[n] = load("res://sound/made/%s.wav" % n)
	for i in 14:
		var p := AudioStreamPlayer.new()
		add_child(p)
		_players.append(p)
	_air = AudioStreamPlayer.new()
	var loop: AudioStreamWAV = load("res://sound/made/evening.wav")
	loop.loop_mode = AudioStreamWAV.LOOP_FORWARD
	loop.loop_end = int(loop.get_length() * loop.mix_rate)
	_air.stream = loop
	_air.volume_db = -13.0
	add_child(_air)
	_song = AudioStreamPlayer.new()
	add_child(_song)
	if on:
		_air.play()


func play(name: String, db := 0.0, pitch := 1.0) -> void:
	if not on:
		return
	var p := _players[_next]
	_next = (_next + 1) % _players.size()
	p.stream = _streams[name]
	p.volume_db = db
	p.pitch_scale = pitch
	p.play()


## The street holds its breath: 1 is silence.
func hush(amount: float) -> void:
	_quiet = move_toward(_quiet, amount, 0.05)
	_air.volume_db = -13.0 - 26.0 * _quiet
	if on and not _air.playing:
		_air.play()


## Music of a scene. An empty name lets it fade away.
func song(name_: String, db := -9.0) -> void:
	if name_ == _song_name:
		return
	_song_name = name_
	if name_ != "" and Phone.other_music():
		name_ = ""                             # somebody listens to his own music: ours stays silent
	if _song_fade != null:
		_song_fade.kill()
	_song_fade = create_tween()
	if _song.playing:
		_song_fade.tween_property(_song, "volume_db", -50.0, 0.5)
	if name_ == "":
		_song_fade.tween_callback(_song.stop)
		return
	_song_fade.tween_callback(func() -> void:
		var s: AudioStreamWAV = load("res://sound/made/music_%s.wav" % name_)
		s.loop_mode = AudioStreamWAV.LOOP_FORWARD
		s.loop_end = int(s.get_length() * s.mix_rate)
		_song.stream = s
		_song.volume_db = -30.0
		if on:
			_song.play())
	_song_fade.tween_property(_song, "volume_db", db, 1.2)
