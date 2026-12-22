class_name DMath
## Mathematics that gives the same bits on every processor.
## Only + - * / and sqrt are used, because sin, cos and exp differ between phones.

const PI_ := 3.141592653589793
const DEG := 0.017453292519943295


## Sine of an angle in degrees.
static func sin_deg(a: float) -> float:
	a = a - 360.0 * floorf(a / 360.0 + 0.5)
	if a > 90.0:
		a = 180.0 - a
	elif a < -90.0:
		a = -180.0 - a
	var x := a * DEG
	var y := x * x
	return x * (1.0 + y * (-1.0 / 6.0 + y * (1.0 / 120.0 + y * (-1.0 / 5040.0 + y * (1.0 / 362880.0 - y / 39916800.0)))))


static func cos_deg(a: float) -> float:
	return sin_deg(a + 90.0)


## e to the power of x, for x between -700 and 700.
static func exp_(x: float) -> float:
	var k := int(floorf(x / 0.6931471805599453 + 0.5))
	var r := x - k * 0.6931471805599453
	var s := 1.0 + r * (1.0 + r / 2.0 * (1.0 + r / 3.0 * (1.0 + r / 4.0 * (1.0 + r / 5.0 * (1.0 + r / 6.0 * (1.0 + r / 7.0 * (1.0 + r / 8.0)))))))
	var f := 2.0 if k > 0 else 0.5
	for i in absi(k):
		s *= f
	return s


## The smaller angle between two directions, in degrees, 0 to 180.
static func angle_between(a: float, b: float) -> float:
	var d := a - b
	d = d - 360.0 * floorf(d / 360.0 + 0.5)
	return absf(d)


static func wrap_deg(a: float) -> float:
	return a - 360.0 * floorf(a / 360.0 + 0.5)
