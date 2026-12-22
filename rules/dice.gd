class_name Dice
extends RefCounted
## Random numbers from a seed, whole numbers only, the same on every phone (PCG style, 32 bit).

var state: int


func _init(seed_value: int = 1) -> void:
	state = (seed_value ^ 0x5DEECE66D) & 0x7FFFFFFFFFFF
	next()
	next()


## A seed for something inside something else: ball 7 of match 1234.
static func mix(a: int, b: int) -> int:
	var h := (a * 73856093) ^ ((b + 1) * 19349663)
	h = h & 0x7FFFFFFF
	h = ((h ^ (h >> 15)) * 48271) & 0x7FFFFFFF
	h = ((h ^ (h >> 13)) * 69621) & 0x7FFFFFFF
	return h ^ (h >> 16)


func next() -> int:
	state = (state * 25214903917 + 11) & 0xFFFFFFFFFFFF
	return state >> 16


## 0 up to, but not including, 1.
func unit() -> float:
	return next() / 4294967296.0


func between(low: float, high: float) -> float:
	return low + (high - low) * unit()


func chance(p: float) -> bool:
	return unit() < p


func pick(count: int) -> int:
	return next() % count


## About a normal spread with middle 0 and width 1. Twelve throws, no logarithm.
func bell() -> float:
	var s := -6.0
	for i in 12:
		s += unit()
	return s
