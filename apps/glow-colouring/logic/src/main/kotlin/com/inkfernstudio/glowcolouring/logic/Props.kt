package com.inkfernstudio.glowcolouring.logic

/** Things the app itself is made of. They're drawn with the same kit as the pages, so they glow the same way. */
object Props {
    /** The moth who carries a lantern. She shows where to start and goes to sleep at bedtime. */
    val moth: Page by lazy { moth(asleep = false) }
    val mothAsleep: Page by lazy { moth(asleep = true) }

    private fun moth(asleep: Boolean): Page =
        page("moth", World.ANIMALS) {
            move(Motion.FLAP, 500, 480)
            both(blob("540,430c 620,210 800,110 930,180 970,330 890,470 730,530 560,520"))
            both(blob("550,520c 680,530 800,590 810,700 730,780 620,740 550,640"))
            both(oval(790f, 310f, 74f, 84f, 30f))
            still()
            fill(even("500,430 590,470 625,580 590,700 500,770"))
            wire(curve("420,600 460,622 500,604 540,622 580,600"), curve("440,680 470,698 500,684 530,698 560,680"))
            wire(curve("455,240 430,150 350,110"), curve("545,240 570,150 650,110"))
            glint(oval(348f, 108f, 17f), oval(652f, 108f, 17f))
            fill(bloom(500f, 450f, 150f, 9))
            fill(oval(500f, 330f, 138f, 124f))
            if (asleep) {
                wire(curve("418,322 448,344 478,322"), curve("522,322 552,344 582,322"))
            } else {
                eyes(448, 552, 322, 36)
            }
            wire(curve("468,384 500,404 532,384"))
            move(Motion.SWAY, 500, 740)
            wire(curve("500,740 500,800"))
            fill(blob("500,790 565,815 580,875 550,930 500,945 450,930 420,875 435,815"))
        }
    val mothLights = listOf(11, 11, 13, 13, 8, 8, 15, 3, 4, 2)

    /** The house on the hill where finished pictures hang. */
    val cottage: Page by lazy {
        page("cottage", World.GARDEN) {
            fill(sharp("660,180 760,180 760,430 660,430"))
            fill(blob("190,500c 190,900c 810,900c 810,500c"))
            fill(blob("90,540c 300,330 500,170c 700,330 910,540c 700,560 500,540 300,560"))
            fill(blob("420,900c 420,720 500,660 580,720 580,900c"))
            fill(slab(250f, 620f, 120f, 130f, 26f), slab(630f, 620f, 120f, 130f, 26f), oval(500f, 420f, 56f))
            wire(curve("310,620 310,750"), curve("250,685 370,685"), curve("690,620 690,750"), curve("630,685 750,685"))
            glint(oval(548f, 800f, 10f))
        }
    }
    val cottageLights = listOf(13, 11, 13, 2, 3, 3, 3)

    /** How four pages look when someone has finished them. They stand for their worlds on the first screen. */
    val samples: Map<String, List<Int>> = mapOf(
        "fox" to listOf(10, 3, 11, 7, 2, 15, 2, 15, 1, 1, 2, 2, 13, 13, 2, 15, 15, 0),
        "train" to listOf(10, 3, 11, 12, 15, 14, 15, 0, 3, 9, 3, 8, 1, 4, 0, 10, 2, 4, 0, 3, 0, 3, 13, 3, 6),
        "rocket" to listOf(11, 3, 2, 2, 4, 8, 13, 2, 4, 0, 0, 15, 0, 10, 8, 13, 10, 2),
        "butterfly" to listOf(10, 15, 7, 13, 4, 3, 0, 11, 11, 13, 13, 8, 8, 3, 3, 4, 4, 2, 3),
    )

    fun hero(world: World): Page = PageBook.of(world).first { it.id in samples }

    /**
     * A paper lantern, 100 wide and about 120 high around its middle at 0, 0. The first outline is the paper, the
     * rest are its ribs.
     */
    fun lantern(shape: Lantern): List<Outline> = when (shape) {
        Lantern.ROUND -> listOf(
            blob("-20,-50c 20,-50c 38,-37 48,-18 50,0 48,18 38,37 20,50c -20,50c -38,37 -48,18 -50,0 -48,-18 -38,-37"),
            curve("-12,-50 -22,0 -12,50"), curve("12,-50 22,0 12,50"),
        )
        Lantern.TALL -> listOf(
            slab(-36f, -56f, 72f, 112f, 20f),
            curve("-36,-26c 36,-26c"), curve("-36,0c 36,0c"), curve("-36,26c 36,26c"),
        )
        Lantern.DROP -> listOf(
            blob("-14,-54c 14,-54c 30,-20 46,16 34,46 0,56 -34,46 -46,16 -30,-20"),
            curve("0,-54 0,56"),
        )
        Lantern.STAR -> listOf(star(0f, 2f, 60f, 5, .66f), curve("0,4c 0,-46c"), curve("0,4c 44,-10c"), curve("0,4c 28,42c"), curve("0,4c -28,42c"), curve("0,4c -44,-10c"))
        Lantern.GEM -> listOf(
            sharp("-24,-50 24,-50 48,-8 0,56 -48,-8"),
            curve("-48,-8c 48,-8c"), curve("-24,-50c -14,-8c 0,56c"), curve("24,-50c 14,-8c 0,56c"),
        )
    }

    val heart: Outline by lazy { blob("0,-22c 20,-52 52,-40 50,-8 0,48c -50,-8 -52,-40 -20,-52") }
}
