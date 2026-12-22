package com.inkfernstudio.babyphoneanimals.logic.sound

import com.inkfernstudio.babyphoneanimals.logic.Animal
import kotlin.random.Random

/** What an animal says on the phone. */
enum class Phrase { HELLO, STORY, QUESTION, LAUGH, BYE }

object Voices {
    private fun f(hz: Track, width: Double, gain: Double) = Formant(hz, width, gain)
    private fun f(hz: Double, width: Double, gain: Double) = Formant(flat(hz), width, gain)

    /** The sound a child would imitate. */
    fun of(animal: Animal): ShortArray = Synth.finish(Synth.forSpeaker(raw(animal)))

    @Suppress("LongMethod")
    private fun raw(animal: Animal): FloatArray = when (animal) {
        Animal.COW -> Synth.sing(
            Call(
                1.75, track(0.0 to 112.0, 0.35 to 148.0, 0.9 to 158.0, 1.4 to 128.0, 1.75 to 98.0),
                track(0.0 to 0.0, 0.12 to 0.45, 0.42 to 0.6, 0.62 to 1.0, 1.2 to 0.9, 1.75 to 0.0),
                listOf(
                    f(track(0.0 to 240.0, 0.4 to 270.0, 0.7 to 520.0, 1.2 to 470.0, 1.75 to 330.0), 80.0, 1.0),
                    f(track(0.0 to 800.0, 0.4 to 820.0, 0.7 to 980.0, 1.75 to 760.0), 120.0, 0.55),
                    f(2250.0, 200.0, 0.16),
                ),
                breath = 0.02, rough = 0.008, bright = 0.35,
            ), 1,
        )
        Animal.PIG -> {
            fun oink(top: Double, seed: Int) = Synth.sing(
                Call(
                    0.27, track(0.0 to 150.0, 0.08 to top, 0.18 to top * 0.92, 0.27 to 140.0), track(0.0 to 0.0, 0.03 to 0.9, 0.16 to 1.0, 0.27 to 0.0),
                    listOf(f(track(0.0 to 420.0, 0.12 to 780.0, 0.27 to 500.0), 110.0, 1.0), f(track(0.0 to 1100.0, 0.1 to 1750.0, 0.27 to 1200.0), 160.0, 0.8), f(2700.0, 260.0, 0.3)),
                    breath = 0.35, rough = 0.09, flutter = 34.0, flutterDepth = 0.55, bright = 0.6,
                ), seed,
            )
            Synth.chain(oink(300.0, 2) to 0.09, oink(350.0, 3) to 0.0)
        }
        Animal.SHEEP -> Synth.sing(
            Call(
                1.05, track(0.0 to 270.0, 0.12 to 325.0, 0.7 to 300.0, 1.05 to 250.0), track(0.0 to 0.0, 0.05 to 0.6, 0.16 to 1.0, 0.8 to 0.85, 1.05 to 0.0),
                listOf(f(track(0.0 to 350.0, 0.12 to 780.0, 1.05 to 700.0), 100.0, 1.0), f(track(0.0 to 1100.0, 0.12 to 1650.0), 140.0, 0.75), f(2700.0, 220.0, 0.35)),
                breath = 0.05, rough = 0.012, flutter = 8.6, flutterDepth = 0.7, bright = 0.6,
            ), 4,
        )
        Animal.HORSE -> Synth.chain(
            Synth.sing(
                Call(
                    1.35, track(0.0 to 620.0, 0.16 to 1080.0, 0.5 to 960.0, 0.95 to 640.0, 1.35 to 360.0), track(0.0 to 0.0, 0.08 to 0.8, 0.5 to 1.0, 1.1 to 0.7, 1.35 to 0.0),
                    listOf(f(track(0.0 to 900.0, 0.3 to 1250.0, 1.35 to 700.0), 180.0, 1.0), f(2350.0, 240.0, 0.6), f(3400.0, 300.0, 0.25)),
                    breath = 0.10, rough = 0.02, flutter = 11.5, flutterDepth = 0.75, bright = 0.7,
                ), 5,
            ) to 0.02,
            Synth.sing(Call(0.34, flat(62.0), track(0.0 to 0.0, 0.05 to 0.5, 0.34 to 0.0), listOf(f(420.0, 300.0, 1.0), f(1300.0, 500.0, 0.5)), breath = 0.8, rough = 0.1, flutter = 24.0, flutterDepth = 0.8), 6) to 0.0,
        )
        Animal.ROOSTER -> {
            fun crow(s: Double, a: Double, b: Double, c: Double, seed: Int) = Synth.sing(
                Call(
                    s, track(0.0 to a, s * 0.4 to b, s to c), track(0.0 to 0.0, 0.03 to 0.9, s * 0.7 to 1.0, s to 0.0),
                    listOf(f(track(0.0 to 800.0, s * 0.5 to 1100.0, s to 850.0), 160.0, 1.0), f(1950.0, 200.0, 0.75), f(3100.0, 260.0, 0.35)),
                    breath = 0.09, rough = 0.022, bright = 0.8,
                ), seed,
            )
            Synth.chain(crow(0.17, 480.0, 600.0, 560.0, 7) to 0.05, crow(0.10, 700.0, 730.0, 720.0, 8) to 0.03, crow(0.16, 760.0, 860.0, 820.0, 9) to 0.04, crow(0.78, 820.0, 960.0, 610.0, 10) to 0.0)
        }
        Animal.DUCK -> {
            fun quack(p: Double, l: Double, seed: Int) = Synth.sing(
                Call(
                    0.20, track(0.0 to p * 1.12, 0.05 to p * 1.2, 0.20 to p * 0.8), track(0.0 to 0.0, 0.02 to l, 0.12 to l * 0.85, 0.20 to 0.0),
                    listOf(f(track(0.0 to 650.0, 0.06 to 1150.0, 0.20 to 900.0), 90.0, 1.0), f(track(0.0 to 1500.0, 0.06 to 2050.0, 0.20 to 1700.0), 130.0, 0.95), f(3000.0, 200.0, 0.5)),
                    breath = 0.12, rough = 0.03, bright = 0.9,
                ), seed,
            )
            Synth.chain(quack(228.0, 1.0, 11) to 0.09, quack(215.0, 0.9, 12) to 0.09, quack(204.0, 0.75, 13) to 0.0)
        }
        Animal.DOG -> {
            fun woof(p: Double, seed: Int) = Synth.sing(
                Call(
                    0.24, track(0.0 to p * 0.8, 0.04 to p * 1.5, 0.12 to p, 0.24 to p * 0.62), track(0.0 to 0.0, 0.015 to 1.0, 0.09 to 0.75, 0.24 to 0.0),
                    listOf(f(track(0.0 to 380.0, 0.05 to 720.0, 0.24 to 420.0), 110.0, 1.0), f(track(0.0 to 900.0, 0.05 to 1250.0, 0.24 to 850.0), 150.0, 0.8), f(2500.0, 260.0, 0.25)),
                    breath = 0.26, rough = 0.045, bright = 0.6,
                ), seed,
            )
            Synth.chain(woof(235.0, 14) to 0.13, woof(250.0, 15) to 0.0)
        }
        Animal.CAT -> Synth.sing(
            Call(
                0.95, track(0.0 to 430.0, 0.22 to 640.0, 0.48 to 690.0, 0.95 to 400.0), track(0.0 to 0.0, 0.10 to 0.5, 0.35 to 1.0, 0.65 to 0.8, 0.95 to 0.0),
                listOf(
                    f(track(0.0 to 300.0, 0.14 to 440.0, 0.40 to 980.0, 0.70 to 720.0, 0.95 to 430.0), 110.0, 1.0),
                    f(track(0.0 to 1600.0, 0.14 to 2350.0, 0.42 to 1650.0, 0.95 to 900.0), 150.0, 0.8), f(3300.0, 260.0, 0.3),
                ),
                breath = 0.03, rough = 0.006, bright = 0.45,
            ), 16,
        )
        Animal.MOUSE -> {
            fun squeak(a: Double, b: Double, s: Double, seed: Int) =
                Synth.sing(Call(s, track(0.0 to a, s * 0.4 to b, s to a * 0.95), track(0.0 to 0.0, 0.02 to 1.0, s to 0.0), listOf(f(b, 500.0, 1.0)), breath = 0.02, pure = 0.85, bright = 0.3), seed)
            Synth.chain(squeak(1750.0, 2350.0, 0.10, 17) to 0.06, squeak(1850.0, 2500.0, 0.09, 18) to 0.12, squeak(1700.0, 2300.0, 0.15, 19) to 0.0)
        }
        Animal.FROG -> {
            fun croak(s: Double, a: Double, b: Double, f1: Double, seed: Int) = Synth.sing(
                Call(
                    s, track(0.0 to a, s to b), track(0.0 to 0.0, 0.02 to 1.0, s * 0.75 to 1.0, s to 0.0),
                    listOf(f(track(0.0 to f1, s to f1 * 1.45), 90.0, 1.0), f(track(0.0 to f1 * 2.3, s to f1 * 2.7), 140.0, 0.7), f(2500.0, 240.0, 0.2)),
                    breath = 0.06, rough = 0.02, flutter = 41.0, flutterDepth = 0.9, bright = 0.6,
                ), seed,
            )
            Synth.chain(croak(0.19, 135.0, 155.0, 480.0, 20) to 0.035, croak(0.21, 170.0, 245.0, 620.0, 21) to 0.32, croak(0.17, 135.0, 155.0, 480.0, 22) to 0.035, croak(0.21, 170.0, 245.0, 620.0, 23) to 0.0)
        }
        Animal.OWL -> {
            fun hoo(s: Double, p: Double, seed: Int) =
                Synth.sing(Call(s, track(0.0 to p * 0.92, s * 0.3 to p, s to p * 0.9), track(0.0 to 0.0, 0.06 to 0.9, s * 0.6 to 1.0, s to 0.0), listOf(f(p, 160.0, 1.0)), breath = 0.09, pure = 0.8, bright = 0.1), seed)
            Synth.chain(hoo(0.30, 345.0, 24) to 0.16, hoo(0.17, 355.0, 25) to 0.06, hoo(0.62, 350.0, 26) to 0.0)
        }
        Animal.MONKEY -> {
            fun ooh(p: Double, seed: Int) = Synth.sing(Call(0.17, track(0.0 to p * 0.8, 0.09 to p, 0.17 to p * 0.85), track(0.0 to 0.0, 0.03 to 0.8, 0.17 to 0.0), listOf(f(420.0, 90.0, 1.0), f(880.0, 120.0, 0.4)), breath = 0.12, bright = 0.3), seed)
            fun aah(p: Double, seed: Int) = Synth.sing(Call(0.16, track(0.0 to p * 0.85, 0.05 to p, 0.16 to p * 0.8), track(0.0 to 0.0, 0.02 to 1.0, 0.16 to 0.0), listOf(f(950.0, 130.0, 1.0), f(1650.0, 180.0, 0.7), f(2800.0, 260.0, 0.3)), breath = 0.12, rough = 0.02, bright = 0.7), seed)
            Synth.chain(ooh(370.0, 27) to 0.09, ooh(410.0, 28) to 0.09, aah(590.0, 29) to 0.07, aah(640.0, 30) to 0.07, aah(610.0, 31) to 0.0)
        }
        Animal.LION -> Synth.sing(
            Call(
                1.55, track(0.0 to 82.0, 0.4 to 128.0, 0.8 to 118.0, 1.55 to 66.0), track(0.0 to 0.0, 0.18 to 0.6, 0.5 to 1.0, 0.95 to 0.8, 1.55 to 0.0),
                listOf(f(track(0.0 to 350.0, 0.5 to 640.0, 1.55 to 380.0), 130.0, 1.0), f(track(0.0 to 850.0, 0.5 to 1080.0, 1.55 to 800.0), 180.0, 0.7), f(2300.0, 300.0, 0.25)),
                breath = 0.38, rough = 0.10, flutter = 27.0, flutterDepth = 0.45, bright = 0.5,
            ), 32,
        )
        Animal.ELEPHANT -> Synth.sing(
            Call(
                1.25, track(0.0 to 330.0, 0.14 to 470.0, 0.55 to 640.0, 0.95 to 600.0, 1.25 to 400.0), track(0.0 to 0.0, 0.05 to 0.8, 0.5 to 1.0, 1.0 to 0.85, 1.25 to 0.0),
                listOf(f(track(0.0 to 800.0, 0.5 to 1250.0, 1.25 to 900.0), 200.0, 1.0), f(2050.0, 240.0, 0.9), f(3050.0, 300.0, 0.5)),
                breath = 0.12, rough = 0.035, flutter = 52.0, flutterDepth = 0.35, bright = 1.0,
            ), 33,
        )
        Animal.BEAR -> Synth.chain(
            Synth.sing(
                Call(
                    0.95, track(0.0 to 92.0, 0.3 to 124.0, 0.95 to 80.0), track(0.0 to 0.0, 0.12 to 0.7, 0.4 to 1.0, 0.95 to 0.0),
                    listOf(f(track(0.0 to 280.0, 0.35 to 470.0, 0.95 to 300.0), 90.0, 1.0), f(track(0.0 to 760.0, 0.35 to 900.0, 0.95 to 700.0), 130.0, 0.5), f(2100.0, 260.0, 0.15)),
                    breath = 0.20, rough = 0.06, flutter = 21.0, flutterDepth = 0.4, bright = 0.3,
                ), 34,
            ) to 0.0,
        )
    }

    /** The pitch of an animal when it chats, and how long its throat is compared with a person's. */
    private fun chat(animal: Animal): Pair<Double, Double> = when (animal) {
        Animal.COW -> 165.0 to 0.88
        Animal.PIG -> 235.0 to 1.0
        Animal.SHEEP -> 290.0 to 1.08
        Animal.HORSE -> 205.0 to 0.92
        Animal.ROOSTER -> 330.0 to 1.2
        Animal.DUCK -> 270.0 to 1.28
        Animal.DOG -> 215.0 to 0.98
        Animal.CAT -> 345.0 to 1.18
        Animal.MOUSE -> 520.0 to 1.42
        Animal.FROG -> 185.0 to 1.02
        Animal.OWL -> 300.0 to 0.95
        Animal.MONKEY -> 310.0 to 1.12
        Animal.LION -> 140.0 to 0.84
        Animal.ELEPHANT -> 155.0 to 0.80
        Animal.BEAR -> 128.0 to 0.82
    }

    private val vowels = listOf(820.0 to 1300.0, 560.0 to 1850.0, 360.0 to 2250.0, 520.0 to 950.0, 390.0 to 820.0)

    /** Friendly nonsense: syllables with a tune, never words in any language. The same [seed] says the same thing. */
    fun say(animal: Animal, phrase: Phrase, seed: Int): ShortArray {
        val random = Random(seed * 31 + animal.ordinal * 7 + phrase.ordinal)
        val (pitch, throat) = chat(animal)
        val tune = when (phrase) {
            Phrase.HELLO -> listOf(1.0, 1.42)
            Phrase.STORY -> List(5 + random.nextInt(3)) { i -> 1.0 + 0.24 * kotlin.math.sin(i * 1.7 + random.nextDouble()) + random.nextDouble() * 0.12 }
            Phrase.QUESTION -> listOf(1.05, 0.98, 1.1, 1.62)
            Phrase.LAUGH -> listOf(1.5, 1.42, 1.34, 1.26, 1.18)
            Phrase.BYE -> listOf(1.45, 1.0)
        }
        val parts = tune.mapIndexed { i, step ->
            val laugh = phrase == Phrase.LAUGH
            val last = i == tune.lastIndex
            val s = if (laugh) 0.13 else if (last) 0.36 else 0.15 + random.nextDouble() * 0.07
            val (f1, f2) = if (laugh) vowels[0] else vowels[random.nextInt(vowels.size)]
            val p = pitch * step
            val lift = if (phrase == Phrase.QUESTION && last) 1.35 else if (last) 0.86 else 1.04
            // Lips closed, open, nearly closed: that makes "ba", "ma" and "wa".
            Synth.sing(
                Call(
                    s, track(0.0 to p, s to p * lift), track(0.0 to 0.0, 0.025 to 0.7, s * 0.5 to 1.0, s to 0.0),
                    listOf(
                        Formant(track(0.0 to 260.0 * throat, 0.05 to f1 * throat, s * 0.7 to f1 * throat, s to 320.0 * throat), 90.0, 1.0),
                        Formant(track(0.0 to 800.0 * throat, 0.06 to f2 * throat, s to f2 * 0.9 * throat), 130.0, 0.65),
                        Formant(flat(2700.0 * throat), 220.0, 0.22),
                    ),
                    breath = if (laugh) 0.12 else 0.04, rough = 0.012, bright = 0.45,
                ), seed + i,
            ) to if (laugh) 0.055 else 0.03 + random.nextDouble() * 0.05
        }
        return Synth.finish(Synth.forSpeaker(Synth.chain(*parts.toTypedArray())), 0.15)
    }
}

/** Friends who sing the notes of the xylophone, each on one held "la" that is really in tune. */
enum class Singer(val animal: Animal, private val hz: Double, private val f1: Double, private val f2: Double, private val high: Double) {
    COW(Animal.COW, Effects.LOW, 560.0, 1000.0, 0.15),
    CAT(Animal.CAT, Effects.HIGH, 980.0, 1700.0, 0.3),
    DUCK(Animal.DUCK, Effects.LOW, 1150.0, 2050.0, 0.6),
    ;

    fun note(): ShortArray = Synth.finish(
        Synth.forSpeaker(
            Synth.sing(
                Call(
                    0.62, track(0.0 to hz * 0.97, 0.05 to hz), track(0.0 to 0.0, 0.03 to 1.0, 0.36 to 0.8, 0.62 to 0.0),
                    listOf(
                        Formant(track(0.0 to f1 * 0.55, 0.06 to f1), 110.0, 1.0),
                        Formant(track(0.0 to f2 * 0.8, 0.06 to f2), 150.0, 0.8),
                        Formant(flat(2900.0), 240.0, high),
                    ),
                    breath = 0.04, rough = 0.002, flutter = 5.5, flutterDepth = 0.12, bright = 0.5,
                ), 70 + ordinal,
            ),
        ), 0.14,
    )
}

/** Everything that isn't a voice. */
enum class Effect { TONE_LOW, TONE_HIGH, BAR, SQUISH, POP, MUNCH, GULP, RING, HANG_UP, RUSTLE, CHIME, SNORE, BABY, YAWN, STAR }

object Effects {
    private fun p(ratio: Double, loud: Double, fade: Double) = Triple(ratio, loud, fade)

    /** The pitch that [Effect.TONE_LOW], [Effect.TONE_HIGH], [Effect.BAR] and [Effect.CHIME] are made at. */
    const val LOW = 261.63
    const val HIGH = 523.25

    fun of(effect: Effect): ShortArray = when (effect) {
        Effect.TONE_LOW -> Synth.finish(tone(LOW), 0.15)
        Effect.TONE_HIGH -> Synth.finish(tone(HIGH), 0.14)
        Effect.BAR -> Synth.finish(Synth.strike(HIGH, 1.3, p(1.0, 1.0, 4.0), p(3.98, 0.34, 11.0), p(9.4, 0.10, 26.0), thud = 1.1), 0.16)
        Effect.SQUISH -> Synth.finish(Synth.mix(Synth.slide(330.0, 150.0, 0.11, 2.2) to 0.0, Synth.hush(0.13, track(0.0 to 500.0, 0.13 to 1400.0), 500.0, track(0.0 to 0.0, 0.03 to 2.2, 0.13 to 0.0), 41) to 0.0), 0.09)
        Effect.POP -> Synth.finish(Synth.slide(260.0, 760.0, 0.085, 1.4), 0.12)
        Effect.MUNCH -> Synth.finish(
            Synth.chain(*(0..3).map { i -> Synth.hush(0.12, track(0.0 to 1900.0 - i * 160, 0.12 to 700.0), 700.0, track(0.0 to 0.0, 0.012 to 1.0, 0.05 to 0.35, 0.12 to 0.0), 50 + i) to 0.12 }.toTypedArray()), 0.10,
        )
        Effect.GULP -> Synth.finish(Synth.chain(Synth.slide(210.0, 120.0, 0.09, 0.8) to 0.03, Synth.slide(170.0, 420.0, 0.12, 1.4) to 0.0), 0.12)
        Effect.RING -> {
            val bell = (0 until 12).map { i -> Synth.strike(if (i % 2 == 0) 880.0 else 1108.7, 0.4, p(1.0, 1.0, 9.0), p(2.0, 0.3, 13.0), p(5.4, 0.07, 26.0), thud = 0.3) to i * 0.075 }
            Synth.finish(Synth.mix(*bell.toTypedArray()), 0.13)
        }
        Effect.HANG_UP -> Synth.finish(Synth.chain(Synth.slide(520.0, 390.0, 0.10, 1.2) to 0.02, Synth.slide(390.0, 250.0, 0.14, 1.6) to 0.0), 0.11)
        Effect.RUSTLE -> Synth.finish(Synth.hush(0.26, track(0.0 to 1300.0, 0.13 to 2500.0, 0.26 to 1500.0), 1300.0, track(0.0 to 0.0, 0.08 to 1.0, 0.26 to 0.0), 60), 0.055)
        Effect.CHIME -> Synth.finish(Synth.strike(HIGH, 2.0, p(1.0, 1.0, 2.4), p(2.0, 0.24, 4.4), p(4.1, 0.11, 8.0)), 0.10)
        Effect.SNORE -> Synth.finish(
            Synth.chain(
                Synth.hush(1.05, track(0.0 to 260.0, 1.05 to 420.0), 190.0, track(0.0 to 0.0, 0.7 to 1.0, 1.05 to 0.0), 61) to 0.35,
                Synth.hush(1.2, track(0.0 to 700.0, 1.2 to 420.0), 380.0, track(0.0 to 0.0, 0.2 to 0.6, 1.2 to 0.0), 62) to 0.0,
            ), 0.045,
        )
        Effect.BABY -> {
            val notes = listOf(1.0, 1.25, 1.5, 2.0, 2.5, 3.0)
            Synth.finish(Synth.mix(*notes.mapIndexed { i, r -> Synth.strike(HIGH * r, 1.1, p(1.0, 1.0, 4.0), p(2.0, 0.25, 7.0), p(4.1, 0.1, 12.0)) to i * 0.105 }.toTypedArray()), 0.13)
        }
        Effect.YAWN -> Synth.finish(
            Synth.sing(
                Call(
                    1.3, track(0.0 to 210.0, 0.45 to 300.0, 1.3 to 150.0), track(0.0 to 0.0, 0.3 to 0.8, 0.7 to 1.0, 1.3 to 0.0),
                    listOf(Formant(track(0.0 to 420.0, 0.5 to 850.0, 1.3 to 420.0), 120.0, 1.0), Formant(track(0.0 to 1000.0, 0.5 to 1400.0, 1.3 to 850.0), 160.0, 0.5)), breath = 0.3, bright = 0.2,
                ), 63,
            ), 0.09,
        )
        Effect.STAR -> Synth.finish(Synth.mix(Synth.strike(1568.0, 0.9, p(1.0, 1.0, 5.0), p(2.0, 0.2, 8.0)) to 0.0, Synth.strike(2093.0, 0.9, p(1.0, 0.7, 5.0)) to 0.07), 0.08)
    }

    private fun tone(hz: Double) = Synth.strike(hz, 0.75, p(1.0, 1.0, 6.5), p(2.0, 0.30, 9.0), p(3.0, 0.13, 13.0), p(5.0, 0.05, 20.0), thud = 0.9)
}
