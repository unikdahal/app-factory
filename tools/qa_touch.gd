extends SceneTree
## Compare the same 20 ms, 80 dp flick with and without a move event before release.
func _init() -> void:
	for scale: float in [1.0, 2.75, 4.0]:
		for trail in [[], [5.0], [40.0]]:
			var h := Thumb.new()
			h.dp = scale
			var start := Vector2(200, 700)
			h.feed(0, 0.0, start)
			var event := ""
			for d: float in trail:
				event = h.feed(2, d / 4.0, start + Vector2.UP * d * scale)
			var last := h.feed(1, 20.0, start + Vector2.UP * 80.0 * scale)
			print("dp=", scale, " move=", trail, " event=", event, "/", last, " started=", h.started, " start_ms=", h.start_at, " size=", h.size)
	var f := Thumb.new()
	f.feed(0, 0.0, Vector2.ZERO)
	f.feed(2, 10.0, Vector2(0, -50))
	f.feed(3, 20.0, Vector2(200, 0))
	print("cancel after 50 dp up: ", f.stroke())
	quit()
