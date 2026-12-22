package com.inkfernstudio.glowcolouring

import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.inkfernstudio.glowcolouring.logic.Outline
import com.inkfernstudio.glowcolouring.logic.Props
import com.inkfernstudio.glowcolouring.logic.blob
import com.inkfernstudio.glowcolouring.logic.curve
import com.inkfernstudio.glowcolouring.logic.oval
import com.inkfernstudio.glowcolouring.logic.sharp
import com.inkfernstudio.glowcolouring.logic.slab
import com.inkfernstudio.glowcolouring.logic.star

/** Picture signs, 100 by 100, drawn for this app. [lines] are drawn as lines and [solid] is filled in. */
enum class Sign(lines: () -> List<Outline>, solid: () -> List<Outline> = { emptyList() }) {
    HOME({ listOf(curve("10,52c 50,16c 90,52c"), curve("22,44c 22,84c 78,84c 78,44c")) }, { listOf(slab(40f, 56f, 20f, 28f, 8f)) }),
    BACK({ listOf(curve("58,20c 28,50c 58,80c"), curve("30,50c 82,50c")) }),
    UNDO({ listOf(curve("38,16c 16,38c 38,60c"), curve("18,38c 60,38 82,50 80,70 58,84 40,84")) }),
    REDO({ listOf(curve("62,16c 84,38c 62,60c"), curve("82,38c 40,38 18,50 20,70 42,84 60,84")) }),
    STAR({ emptyList() }, { listOf(star(50f, 53f, 42f, 5, .52f)) }),
    PLAY({ emptyList() }, { listOf(blob("32,18 82,46 82,54 32,82 26,76 26,24")) }),
    FILL({ listOf(curve("50,12 26,46 24,66 36,82 50,86 64,82 76,66 74,46 50,12")) }, { listOf(blob("30,60 50,54 70,60 66,76 50,81 34,76")) }),
    BRUSH({ listOf(curve("84,14c 52,48c")) }, { listOf(blob("50,46 58,58 48,76 30,86 12,84 24,72 26,56 38,46")) }),
    DARK({ emptyList() }, { listOf(blob("58,12c 40,18 26,36 28,58 42,78 62,84 84,72c 62,70 48,56 46,38 58,12c")) }),
    SIZE({ emptyList() }, { listOf(oval(18f, 62f, 8f), oval(42f, 58f, 13f), oval(76f, 52f, 20f)) }),
    MIRROR({ (0 until 6).map { curve("50,50c 50,12c").turned(it * 60f, 50f, 50f) } + (0 until 6).map { curve("40,18c 50,30c 60,18c").turned(it * 60f, 50f, 50f) } }),
    CLEAR({ listOf(slab(24f, 14f, 52f, 72f, 10f)) }, { listOf(star(50f, 50f, 17f, 4, .3f, soft = false)) }),
    TRASH({ listOf(curve("16,28c 84,28c"), curve("26,30c 32,86c 68,86c 74,30c"), curve("38,26c 40,14c 60,14c 62,26c"), curve("43,42c 45,72c"), curve("57,42c 55,72c")) }),
    SHARE({ listOf(curve("30,46c 22,46c 22,86c 78,86c 78,46c 70,46c"), curve("50,64c 50,16c"), curve("34,30c 50,14c 66,30c")) }),
    GROWN_UP({ listOf(oval(34f, 34f, 18f), curve("47,47c 84,84c"), curve("72,72c 82,62c"), curve("62,62c 70,54c")) }),
    SOUND({ listOf(curve("66,34 74,50 66,66"), curve("78,22 92,50 78,78")) }, { listOf(blob("12,38c 28,38c 50,18c 50,82c 28,62c 12,62c")) }),
    QUIET({ listOf(curve("66,38c 90,62c"), curve("90,38c 66,62c")) }, { listOf(blob("12,38c 28,38c 50,18c 50,82c 28,62c 12,62c")) }),
    AGAIN({ listOf(curve("80,34 66,18 46,14 26,24 16,44 18,64 32,80 52,85 72,76 82,60"), curve("82,12c 82,36c 58,36c")) }),
    HEART({ emptyList() }, { listOf(Props.heart.moved(50f, 50f)) }),
    ;

    val lines: Path by lazy { Path().apply { lines().forEach { addPath(it.path().asComposePath()) } } }
    val solid: Path by lazy { Path().apply { solid().forEach { addPath(it.path().asComposePath()) } } }
}

fun DrawScope.drawSign(sign: Sign, rgb: Int, alpha: Float = 1f) {
    drawPath(sign.solid, tint(rgb), alpha)
    drawPath(sign.lines, tint(rgb), alpha, Stroke(9f, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

