package com.inkfernstudio.logicbox

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.res.stringArrayResource as names
import androidx.compose.ui.res.stringResource as str
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*
import com.inkfernstudio.logicbox.logic.*
import com.inkfernstudio.logicbox.logic.puzzles.*
import dev.factory.ui.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.*

@Composable
fun CoveTheme(night: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    CollectionTheme(
        Palette(0xfff6f6fd, 0xffffffff, 0xff191d40, 0xff4340bc, 0xffe3e3ff),
        Palette(0xff11132b, 0xff202344, 0xfff3f2ff, 0xffb8baff, 0xff313369),
        night,
        content,
    )
}

private val pastels = listOf(0xffffdbbe, 0xffbdece1, 0xffdad2ff, 0xffc2e4ff, 0xffffdfa0)
private val pigment = listOf(0xffff8a55, 0xff2dc4a0, 0xff8b79ff, 0xff68b2fc, 0xffffbe36)
private val navy = Color(0xff171e49)

@Composable
fun CoveBrand() {
    Row(
        horizontalArrangement = Arrangement.spacedBy(9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(30.dp)) {
            val s = size.width / 2.25f
            repeat(4) { i ->
                val v = Offset((i % 2) * (size.width - s), (i / 2) * (size.height - s))
                if (i == 1) drawCircle(Color(0xffff8e5e), s / 2, v + Offset(s / 2, s / 2))
                else
                    drawRoundRect(
                        Color(if (i == 2) 0xff847cff else 0xff514bd1),
                        v,
                        Size(s, s),
                        CornerRadius(s * .27f),
                    )
            }
        }
        Text(
            str(R.string.cove),
            fontWeight = FontWeight.Black,
            letterSpacing = (-1).sp,
            fontSize = 25.sp,
        )
    }
}

private fun DrawScope.facet(c: Color, a: Offset, b: Offset, d: Offset, e: Offset? = null) {
    val path =
        Path().apply {
            moveTo(a.x, a.y)
            lineTo(b.x, b.y)
            lineTo(d.x, d.y)
            if (e != null) lineTo(e.x, e.y)
            close()
        }
    drawPath(path, c)
}

private fun DrawScope.block(p: Offset, w: Float, height: Float, color: Color) {
    val a = p - Offset(w, 0f)
    val b = p - Offset(0f, w * .53f)
    val c = p + Offset(w, 0f)
    val d = p + Offset(0f, w * .53f)
    val down = Offset(0f, height)
    facet(lerp(color, navy, .23f), a, d, d + down, a + down)
    facet(lerp(color, navy, .48f), d, c, c + down, d + down)
    facet(color, a, b, c, d)
    drawLine(Color.White.copy(.4f), a, d, w * .035f)
    drawLine(Color.White.copy(.33f), d, c, w * .035f)
}

private fun DrawScope.marble(p: Offset, r: Float, c: Color) {
    drawCircle(Color(0x41171756), r, p + Offset(r * .15f, r * .55f))
    drawCircle(
        Brush.radialGradient(
            listOf(lerp(c, Color.White, .8f), c, lerp(c, navy, .46f)),
            p - Offset(.33f * r, .5f * r),
            r * 1.44f,
        ),
        r,
        p,
    )
}

private val motifs =
    listOf(
        "201010102",
        "101020101",
        "132213231",
        "101111010",
        "211122112",
        "010101010",
        "103020301",
        "100010001",
        "123321213",
        "112233112",
        "101333101",
        "110011110",
        "123212321",
        "110011001",
        "112112333",
        "030101010",
        "121301212",
        "112332111",
        "121212121",
        "010131010",
    )

@Composable
fun Island(
    kind: Kind,
    modifier: Modifier,
    theme: Int = kind.ordinal % 5,
    feature: Boolean = false,
) {
    val label = str(R.string.glyph, names(R.array.types)[kind.ordinal])
    val intro = remember { androidx.compose.animation.core.Animatable(if (feature) 0f else 1f) }
    LaunchedEffect(feature) {
        if (feature) intro.animateTo(1f, androidx.compose.animation.core.tween(440))
    }
    Canvas(modifier.semantics { contentDescription = label }) {
        val s = size.minDimension / 6.6f
        val origin = center + Offset(0f, s * .35f)
        val ink = Color(pigment[theme])
        val layout = motifs[kind.ordinal]
        val rise = (1f - intro.value)
        drawOval(
            Color(0x25111c5c),
            origin - Offset(s * 2.45f, s * .44f),
            Size(s * 5.15f, s * 2.62f),
        )
        block(origin + Offset(0f, s * .24f), 3.11f * s, .45f * s, Color(0xff424283))
        for (y in 0..2) for (x in 0..2) {
            val index = y * 3 + x
            val value = layout[index].digitToInt()
            val h =
                when (kind) {
                    Kind.TOWERS,
                    Kind.FUTOSHIKI,
                    Kind.RECTANGLES,
                    Kind.SIGHT -> .38f + value * .55f
                    Kind.SANDWICH,
                    Kind.DOMINO,
                    Kind.MOSAIC -> .36f + value * .25f
                    else -> .43f
                }
            val top =
                origin +
                    Offset(
                        (x - y) * s,
                        ((x + y - 2) * .53f + .24f - h - rise * (1 + value * .32f)) * s,
                    )
            val tone =
                when {
                    value == 0 -> Color(0xfffaf9ff)
                    kind in
                        listOf(
                            Kind.MINES,
                            Kind.DOTS,
                            Kind.TENTS,
                            Kind.QUEENS,
                            Kind.LIGHTS,
                            Kind.STARS,
                        ) -> Color(0xffe4e4fc)
                    value == 1 -> ink
                    value == 2 -> Color(0xff8b86ff)
                    else -> Color(0xffffc448)
                }
            block(top, s * .965f, s * h, tone)
            if (value > 0)
                when (kind) {
                    Kind.TENTS -> {
                        val at = top - Offset(0f, s * 1.04f)
                        facet(ink, top - Offset(.73f * s, 0f), at, top + Offset(0f, .4f * s))
                        facet(
                            lerp(ink, navy, .4f),
                            top + Offset(.73f * s, 0f),
                            at,
                            top + Offset(0f, .4f * s),
                        )
                    }
                    Kind.MINES,
                    Kind.DOTS,
                    Kind.LIGHTS,
                    Kind.QUEENS,
                    Kind.STARS -> {
                        marble(
                            top - Offset(0f, s * .4f),
                            s * .5f,
                            when (kind) {
                                Kind.MINES -> navy
                                Kind.LIGHTS,
                                Kind.STARS -> Color(0xffffba1f)
                                else -> ink
                            },
                        )
                        if (kind == Kind.QUEENS)
                            marble(top - Offset(0f, .96f * s), .23f * s, Color(0xffffca4a))
                    }
                    Kind.SUDOKU,
                    Kind.DOMINO,
                    Kind.MAGNETS ->
                        repeat(value) { k ->
                            drawCircle(
                                Color.White,
                                s * .122f,
                                top + Offset((k - (value - 1) * .5f) * .37f * s, 0f),
                            )
                        }
                    else -> Unit
                }
        }
    }
}

@Composable
fun DailyDeck(
    day: Long,
    requests: List<Request>,
    flags: List<Boolean>,
    resume: Boolean,
    open: (Request) -> Unit,
    again: () -> Unit,
) {
    val done = flags.count { it }
    val date = LocalDate.ofEpochDay(day).format(DateTimeFormatter.ofPattern(str(R.string.edition)))
    val scheme = MaterialTheme.colorScheme
    val kinds = names(R.array.types)
    val first = requests.first()
    val large = androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.38f
    AdaptivePair(
        primary = {
            Row(
                Modifier.fillMaxWidth().padding(vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        date,
                        style = MaterialTheme.typography.labelLarge,
                        color = scheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        str(if (done == 5) R.string.donefive else R.string.dailyname),
                        fontSize = 32.sp,
                        lineHeight = 37.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = (-1.2).sp,
                    )
                }
                Box(Modifier.size(64.dp), contentAlignment = Alignment.Center) {
                    val label = str(R.string.todayprogress, done)
                    Canvas(Modifier.fillMaxSize().semantics { contentDescription = label }) {
                        for (i in 0..4) drawArc(
                            if (flags[i]) scheme.primary else scheme.outlineVariant,
                            -88f + i * 72f,
                            62f,
                            false,
                            Offset(3.dp.toPx(), 3.dp.toPx()),
                            Size(size.width - 6.dp.toPx(), size.height - 6.dp.toPx()),
                            style = Stroke(4.dp.toPx(), cap = StrokeCap.Round),
                        )
                    }
                    Text(
                        str(R.string.dailycount, done),
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
            if (resume)
                Surface(shape = RoundedCornerShape(16.dp), color = scheme.primaryContainer) {
                    ChoiceRow(Symbol.Clock, str(R.string.ongoing), action = again)
                }
            Row(
                Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(Brush.linearGradient(listOf(Color(0xff5145d8), Color(0xff333094))))
                    .clickable(role = Role.Button, onClickLabel = str(R.string.todaytile, 1)) {
                        open(first)
                    }
                    .padding(start = 19.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text(
                        str(R.string.dimensions, first.n),
                        color = Color(0xffe1dffc),
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Text(
                        kinds[first.kind.ordinal],
                        color = Color.White,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-.7).sp,
                        lineHeight = 27.sp,
                    )
                    Row(
                        Modifier.background(Color.White, CircleShape)
                            .padding(vertical = 8.dp, horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Glyph(if (flags[0]) Symbol.Tick else Symbol.Play, 16.dp, navy)
                        Text(
                            str(if (flags[0]) R.string.solved else R.string.playtoday),
                            color = navy,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                Island(first.kind, Modifier.size(if (large) 78.dp else 130.dp), 4, true)
            }
        },
        secondary = {
            for (row in 0..1) {
                Row(
                    Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    for (col in 0..1) {
                        val i = 1 + row * 2 + col
                        val item = requests[i]
                        Column(
                            Modifier.weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(22.dp))
                                .background(Color(pastels[i - 1]))
                                .clickable(
                                    role = Role.Button,
                                    onClickLabel = str(R.string.todaytile, i + 1),
                                ) {
                                    open(item)
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Box(Modifier.fillMaxWidth()) {
                                Island(
                                    item.kind,
                                    Modifier.size(78.dp).align(Alignment.CenterStart),
                                    i - 1,
                                )
                                Box(
                                    Modifier.size(28.dp)
                                        .align(Alignment.TopEnd)
                                        .background(
                                            if (flags[i]) navy else Color.White.copy(.67f),
                                            CircleShape,
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Glyph(
                                        if (flags[i]) Symbol.Tick else Symbol.UpRight,
                                        16.dp,
                                        if (flags[i]) Color.White else navy,
                                    )
                                }
                            }
                            Text(
                                kinds[item.kind.ordinal],
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                                lineHeight = 21.sp,
                                color = navy,
                                letterSpacing = (-.45).sp,
                            )
                            Text(
                                if (flags[i]) str(R.string.solved)
                                else str(R.string.dimensions, item.n),
                                style = MaterialTheme.typography.labelMedium,
                                color = navy.copy(.8f),
                            )
                        }
                    }
                }
            }
        },
    )
}

@Composable
fun Extras(go: (Screen) -> Unit, mix: () -> Unit) {
    val entries =
        listOf(
            Triple(Screen.Saved, Symbol.Clock, R.string.resumeany),
            Triple(Screen.Stats, Symbol.Chart, R.string.days),
            Triple(Screen.School, Symbol.Book, R.string.firststeps),
            Triple(Screen.Endless, Symbol.Play, R.string.trypuzzle),
            Triple(Screen.Editor, Symbol.Draw, R.string.make),
            Triple(Screen.Print, Symbol.Print, R.string.newbook),
        )
    Surface(shape = RoundedCornerShape(20.dp)) {
        Column {
            entries.forEach { (page, icon, info) ->
                ChoiceRow(icon, str(page.title), if (page == Screen.Stats) "" else str(info)) {
                    go(page)
                }
            }
        }
    }
    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.primaryContainer) {
        ChoiceRow(Symbol.Tiles, str(R.string.mix), str(R.string.mixrule), mix)
    }
}
