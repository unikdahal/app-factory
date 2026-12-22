package com.inkfernstudio.glowcolouring.logic

private fun leaf(x: Float, y: Float, long: Float, wide: Float, turn: Float) =
    blob("${x - long},${y}c ${x},${y - wide} ${x + long},${y}c ${x},${y + wide}").turned(turn, x, y)

internal fun gardenPages() = listOf(
    page("sunflower", World.GARDEN) {
        sky()
        fill(oval(150f, 170f, 84f))
        ground("-800,720 -300,680 100,740 500,690 900,740 1300,690 1800,730")
        still()
        fill(slab(446f, 540f, 108f, 260f, 20f))
        fill(leaf(345f, 690f, 130f, 62f, 22f), leaf(655f, 660f, 130f, 62f, -24f))
        wire(curve("260,655 345,690 440,728"), curve("740,622 655,660 560,700"))
        move(Motion.SWAY, 500, 780)
        fill(*Array(8) { i -> oval(500f, 165f, 84f, 122f).turned(i * 45f, 500f, 350f) })
        fill(oval(500f, 350f, 130f))
        eyes(455, 545, 332, 21)
        wire(curve("455,390 500,420 545,390"))
        still()
        fill(blob("345,800c 655,800c 625,960 600,975c 400,975c 375,960"))
        fill(slab(322f, 770f, 356f, 72f, 30f))
        move(Motion.BOB)
        fill(oval(890f, 590f, 74f, 48f, 30f), oval(850f, 505f, 48f, 78f, 26f))
        fill(oval(790f, 590f, 84f, 50f, 14f))
        eye(738, 572, 13)
        wire(curve("778,546 772,632"), curve("818,554 812,638"))
    },
    page("butterfly", World.GARDEN) {
        sky()
        fill(oval(500f, 110f, 74f))
        ground("-800,780 -300,820 100,760 500,820 900,760 1300,820 1800,780")
        fill(bloom(135f, 856f, 124f), oval(135f, 856f, 67f))
        fill(bloom(870f, 860f, 124f), oval(870f, 860f, 67f))
        move(Motion.FLAP, 500, 480)
        both(blob("520,430c 600,250 780,140 910,190 940,340 850,470 700,510 530,500"))
        both(blob("530,520c 690,520 830,570 850,690 770,790 640,770 560,660"))
        both(blob("610,410 700,280 820,240 870,310 810,410 700,450"))
        both(oval(715f, 655f, 82f, 70f, 30f))
        both(oval(790f, 330f, 48f))
        still()
        fill(even("500,340 540,380 545,520 530,690 500,760"))
        wire(curve("462,470 538,470"), curve("460,540 540,540"), curve("466,610 534,610"))
        wire(curve("480,290 440,210 395,190"), curve("520,290 560,210 605,190"))
        glint(oval(390f, 188f, 14f), oval(610f, 188f, 14f))
        fill(oval(500f, 335f, 66f, 62f))
        eyes(477, 523, 330, 14)
        wire(curve("484,362 500,370 516,362"))
    },
    page("toadstool", World.GARDEN) {
        sky()
        fill(oval(170f, 170f, 92f))
        ground("-800,700 -300,640 100,710 500,650 900,710 1300,640 1800,690")
        fill(slab(620f, 110f, 104f, 220f, 14f), slab(596f, 70f, 152f, 82f, 30f))
        fill(blob("300,560c 310,740 270,880 290,905c 710,905c 730,880 690,740 700,560c"))
        fill(slab(410f, 640f, 180f, 265f, 88f))
        fill(oval(500f, 732f, 56f))
        glint(oval(548f, 800f, 10f))
        fill(oval(352f, 700f, 48f, 52f), oval(648f, 700f, 48f, 52f))
        wire(curve("352,652 352,748"), curve("308,700 396,700"), curve("648,652 648,748"), curve("604,700 692,700"))
        fill(blob("110,560 130,400 280,260 500,215 720,260 870,400 890,560 700,590 500,600 300,590"))
        fill(oval(490f, 320f, 82f, 64f), oval(290f, 440f, 70f, 62f), oval(690f, 420f, 78f, 66f), oval(480f, 500f, 60f, 46f))
        fill(blob("420,905c 580,905c 660,1010 700,1300 820,1900c 180,1900c 300,1300 340,1010"))
        fill(slab(92f, 830f, 116f, 146f, 30f), blob("10,840 40,710 150,660 260,710 290,840 150,874"))
        fill(oval(150f, 768f, 60f))
        fill(leaf(820f, 850f, 120f, 62f, -62f), leaf(925f, 860f, 116f, 60f, -112f))
    },
    page("tree", World.GARDEN) {
        sky()
        fill(oval(150f, 160f, 88f))
        ground("-800,760 -300,700 100,770 500,720 900,780 1300,710 1800,760")
        fill(blob("430,560c 440,740 400,850 330,890c 690,890c 610,850 570,740 580,560c"))
        fill(oval(505f, 735f, 62f, 72f))
        eyes(488, 524, 726, 11)
        fill(blob("120,470 130,330 250,270 370,320 420,460 370,590 220,600"))
        fill(blob("580,450 620,310 750,260 880,330 900,480 800,600 640,590"))
        fill(blob("270,300 330,140 500,80 670,140 740,300 690,470 580,570 420,570 310,470"))
        fill(oval(400f, 240f, 50f), oval(590f, 220f, 50f), oval(500f, 400f, 50f), oval(235f, 440f, 50f), oval(765f, 430f, 50f))
        wire(
            curve("400,192 404,172 418,160"), curve("590,172 594,152 608,140"), curve("500,352 504,332 518,320"),
            curve("235,392 239,372 253,360"), curve("765,382 769,362 783,350"),
        )
        move(Motion.BOB)
        fill(blob("760,860 768,740 860,690 960,730 1040,690c 1030,850 970,945 840,945"))
        fill(blob("858,800 950,768 990,850 890,905"))
        eye(818, 772, 16)
        fill(sharp("780,745 672,796 768,858"))
        still()
        fill(blob("80,900 110,850 200,840 250,890 220,925 100,925"))
        ground("-800,930 -300,905 200,935 700,905 1200,940 1800,910")
    },
    page("snail", World.GARDEN) {
        sky()
        fill(oval(470f, 150f, 90f))
        ground("-800,680 -300,620 100,690 500,640 900,700 1300,630 1800,680")
        ground("-800,850 1800,850")
        fill(leaf(110f, 700f, 170f, 66f, -72f), leaf(215f, 760f, 120f, 50f, -40f))
        wire(curve("60,850 110,700 158,550"))
        fill(blob("150,850c 260,760 420,730 600,720 690,640 700,480 760,400 860,400 915,480 900,640 850,780 760,850c"))
        move(Motion.SWAY, 850, 440)
        wire(curve("800,410 790,320 760,270"), curve("870,405 890,320 930,280"))
        fill(oval(752f, 246f, 48f), oval(938f, 258f, 48f))
        still()
        eye(838, 490, 28)
        wire(curve("790,565 830,590 872,566"))
        fill(oval(772f, 640f, 54f, 40f))
        move(Motion.SWAY, 430, 800)
        fill(oval(430f, 545f, 258f, 250f))
        fill(oval(440f, 555f, 188f, 180f))
        fill(oval(425f, 565f, 118f, 112f))
        fill(oval(434f, 562f, 62f, 60f))
        still()
        fill(blob("260,100 322,206 290,270 230,270 198,206"), blob("655,30 707,118 681,176 629,176 603,118"), blob("90,300 144,392 116,452 64,452 36,392"))
    },
    page("rainbow", World.GARDEN) {
        sky()
        fill(oval(500f, 640f, 116f))
        fill(arch(500f, 700f, 455f, 385f), arch(500f, 700f, 385f, 315f), arch(500f, 700f, 315f, 245f), arch(500f, 700f, 245f, 175f))
        eyes(462, 538, 610, 18)
        wire(curve("465,650 500,672 535,650"))
        ground("-800,760 -300,690 120,770 500,720 880,770 1300,700 1800,750")
        move(Motion.DRIFT)
        fill(cloudAt(170f, 690f, 138f), cloudAt(830f, 690f, 138f))
        still()
        fill(blob("160,90 222,196 190,260 130,260 98,196"), blob("850,70 912,176 880,240 820,240 788,176"))
        ground("-800,880 -300,850 200,885 700,850 1200,890 1800,860")
        fill(bloom(500f, 868f, 124f), oval(500f, 868f, 67f))
    },
)

private fun arch(cx: Float, cy: Float, outer: Float, inner: Float): Outline {
    val k = .5523f
    return Outline(
        listOf(
            Track(
                Spot(cx - outer, cy + 60),
                listOf(
                    Bend(cx - outer, cy + 40, cx - outer, cy + 20, cx - outer, cy),
                    Bend(cx - outer, cy - k * outer, cx - k * outer, cy - outer, cx, cy - outer),
                    Bend(cx + k * outer, cy - outer, cx + outer, cy - k * outer, cx + outer, cy),
                    Bend(cx + outer, cy + 20, cx + outer, cy + 40, cx + outer, cy + 60),
                    Bend(cx + outer, cy + 60, cx + inner, cy + 60, cx + inner, cy + 60),
                    Bend(cx + inner, cy + 40, cx + inner, cy + 20, cx + inner, cy),
                    Bend(cx + inner, cy - k * inner, cx + k * inner, cy - inner, cx, cy - inner),
                    Bend(cx - k * inner, cy - inner, cx - inner, cy - k * inner, cx - inner, cy),
                    Bend(cx - inner, cy + 20, cx - inner, cy + 40, cx - inner, cy + 60),
                ),
                closed = true,
            ),
        ),
    )
}

private fun cloudAt(x: Float, y: Float, s: Float) = blob(
    listOf(-1.15f to .35f, -1.12f to -.08f, -.7f to -.25f, -.4f to -.62f, .1f to -.62f, .45f to -.32f, .85f to -.32f, 1.14f to .05f, .98f to .4f, 0f to .48f)
        .joinToString(" ") { (dx, dy) -> "${x + dx * s},${y + dy * s}" },
)
