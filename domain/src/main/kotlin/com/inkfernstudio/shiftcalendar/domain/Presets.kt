package com.inkfernstudio.shiftcalendar.domain

/** What a ready-made pattern is built from. The user checks the times before saving. */
enum class Slot(val letter: String, val start: Int, val end: Int, val color: Int, val kind: Kind = Kind.WORK) {
    WORK("W", 8 * 60, 16 * 60, 1),
    MORNING("M", 6 * 60, 14 * 60, 0),
    AFTERNOON("A", 14 * 60, 22 * 60, 2),
    NIGHT("N", 22 * 60, 6 * 60, 3),
    DAY12("D", 7 * 60, 19 * 60, 1),
    NIGHT12("N", 19 * 60, 7 * 60, 3),
    FULL("24", 8 * 60, 8 * 60, 4),
    OFF("O", 0, 0, 5, Kind.OFF),
}

enum class Preset(val sequence: List<Slot>) {
    FIVE_TWO(run(5 to Slot.WORK, 2 to Slot.OFF)),
    FOUR_FOUR(run(4 to Slot.DAY12, 4 to Slot.OFF)),
    FOUR_FOUR_DAY_NIGHT(run(4 to Slot.DAY12, 4 to Slot.OFF, 4 to Slot.NIGHT12, 4 to Slot.OFF)),
    TWO_TWO_TWO_TWO(run(2 to Slot.MORNING, 2 to Slot.AFTERNOON, 2 to Slot.NIGHT, 2 to Slot.OFF)),
    TWO_TWO_THREE(two23(Slot.DAY12)),
    TWO_TWO_THREE_DAY_NIGHT(two23(Slot.DAY12) + two23(Slot.NIGHT12)),
    DUPONT(
        run(
            4 to Slot.NIGHT12, 3 to Slot.OFF, 3 to Slot.DAY12, 1 to Slot.OFF,
            3 to Slot.NIGHT12, 3 to Slot.OFF, 4 to Slot.DAY12, 7 to Slot.OFF,
        ),
    ),
    ONE_TWO(run(1 to Slot.FULL, 2 to Slot.OFF)),
    TWO_FOUR(run(2 to Slot.FULL, 4 to Slot.OFF)),
    ;

    /** Each slot once, with the day off at the end. */
    val slots: List<Slot> get() = sequence.distinct().sortedBy { it.kind == Kind.OFF }
}

private fun run(vararg parts: Pair<Int, Slot>): List<Slot> = parts.flatMap { (n, slot) -> List(n) { slot } }

private fun two23(on: Slot) = run(2 to on, 2 to Slot.OFF, 3 to on, 2 to Slot.OFF, 2 to on, 3 to Slot.OFF)
