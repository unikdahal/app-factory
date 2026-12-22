class_name Clock
## The clock of the game. For pictures and walks it can be moved by hand.

static var fixed := false
static var now := 0.0                # ms
static var step := 1.0 / 60.0


static func ms() -> float:
	return now if fixed else Time.get_ticks_usec() / 1000.0


static func delta(real: float) -> float:
	return step if fixed else real
