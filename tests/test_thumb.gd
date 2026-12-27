extends RefCounted
## Reading a thumb.

var t: SceneTree


func _flick(angle: float, far: float, lasts := 70.0, wait := 400.0, dp := 2.75, rate := 8.333) -> Thumb:
	var h := Thumb.new()
	h.dp = dp
	h.feed(0, 0.0, Vector2(500, 1800))
	var dir := Vector2(sin(deg_to_rad(angle)), -cos(deg_to_rad(angle)))
	var at := wait
	while at < wait + lasts:
		h.feed(2, at, Vector2(500, 1800) + dir * far * dp * (at - wait) / lasts)
		at += rate
	h.feed(1, wait + lasts, Vector2(500, 1800) + dir * far * dp)
	return h


func test_direction_and_length() -> void:
	for angle in range(-170, 180, 20):
		for far in [30.0, 80.0, 150.0]:
			var h := _flick(angle, far)
			t.ok(h.started, "%d %d starts" % [angle, far])
			t.ok(DMath.angle_between(h.stroke().angle, angle) < 1.0, "direction %s for %d" % [h.stroke().angle, angle])
			t.near(h.stroke().size, far, 1.5, "length")
			t.same(h.stroke().stroke, BallRule.Stroke.PUSH if far == 30.0 else BallRule.Stroke.NORMAL if far == 80.0 else BallRule.Stroke.BIG, "stroke")


## 60, 90, 120 or 240 touches a second: the start is found within 2 ms.
func test_start_is_exact_on_every_phone() -> void:
	for rate in [16.667, 11.1, 8.333, 4.1667]:
		var h := _flick(20.0, 100.0, 70.0, 400.0, 2.0, rate)
		t.near(h.start_at, 407.0, 2.0, "start at %s ms steps" % rate)


func test_a_resting_thumb_is_not_a_flick() -> void:
	var h := Thumb.new()
	h.dp = 2.0
	h.feed(0, 0.0, Vector2(300, 900))
	for i in 200:
		h.feed(2, i * 16.0, Vector2(300 + i * 0.4, 900 + sin(i) * 3.0))
	t.ok(not h.started, "slow drift")
	t.same(h.feed(1, 3300.0, Vector2(380, 900)), "up", "lifting is not a tap")


func test_tap_is_a_block() -> void:
	var h := Thumb.new()
	h.feed(0, 100.0, Vector2(300, 900))
	t.same(h.feed(1, 190.0, Vector2(302, 901)), "tap", "tap")


func test_hold_and_let_go() -> void:
	var h := Thumb.new()
	h.mode = Thumb.Mode.HOLD
	h.feed(0, 0.0, Vector2(300, 900))
	h.feed(2, 300.0, Vector2(380, 820))
	t.same(h.feed(1, 700.0, Vector2(380, 820)), "let_go", "let go")
	t.near(h.angle, 45.0, 0.5, "aim")
	t.near(h.start_at, 700.0, 0.01, "the moment is the letting go")


func test_release_is_a_motion_sample() -> void:
	for scale: float in [1.0, 2.75, 4.0]:
		for intermediate in [false, true]:
			var h := Thumb.new()
			h.dp = scale
			h.feed(0, 0.0, Vector2.ZERO)
			if intermediate:
				h.feed(2, 1.25, Vector2.UP * 5.0 * scale)
			t.same(h.feed(1, 20.0, Vector2.UP * 80.0 * scale), "start")
			t.ok(h.started and not h.down, "one completed flick")
			t.near(h.start_at, 2.5, 0.01)
			t.same(h.stroke().stroke, BallRule.Stroke.NORMAL)
			t.near(h.size, 80.0, 0.01)


func test_cancel_cannot_redirect_or_create_a_shot() -> void:
	for mode: int in [Thumb.Mode.FLICK, Thumb.Mode.HOLD, Thumb.Mode.EASY]:
		var h := Thumb.new()
		h.mode = mode
		h.feed(0, 0.0, Vector2.ZERO)
		h.feed(2, 10.0, Vector2.UP * 50.0)
		var before := h.stroke()
		t.same(h.feed(3, 20.0, Vector2.RIGHT * 200.0), "up")
		t.same(h.stroke(), before)
		t.ok(not h.down, "cancel releases pointer")
		t.same(h.feed(1, 21.0, Vector2.ZERO), "")
