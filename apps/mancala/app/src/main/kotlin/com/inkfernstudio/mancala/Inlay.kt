package com.inkfernstudio.mancala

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
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.res.stringResource as str
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*
import com.inkfernstudio.mancala.logic.*
import dev.factory.ui.*
import kotlin.math.*

val boards = listOf(0xffae6133, 0xff607579, 0xffbb5334, 0xffbd872e)
private val gems = listOf(0xffffd691, 0xff7ce4d4, 0xffc9d5ff)

internal fun DrawScope.gem(p: Offset, r: Float, type: Int, angle: Float) {
    val c = Color(gems[type])
    rotate(angle, p) {
        scale(.81f, 1f, p) {
            drawCircle(Color(0x990f0807), r * 1.08f, p + Offset(.1f * r, .26f * r))
            drawCircle(
                Brush.radialGradient(
                    listOf(lerp(c, Color.White, .65f), c, lerp(c, Color.Black, .54f)),
                    p - Offset(.3f * r, .4f * r),
                    1.5f * r,
                ),
                r,
                p,
            )
            drawCircle(Color.White.copy(.63f), r * .18f, p - Offset(.25f * r, .48f * r))
            if (type == 0)
                drawLine(
                    Color(0x54985429),
                    p - Offset(0f, r * .2f),
                    p + Offset(.1f * r, r * .66f),
                    .15f * r,
                    StrokeCap.Round,
                )
        }
    }
}

private fun DrawScope.bowl(
    p: Offset,
    r: Float,
    count: Int,
    seed: Int,
    store: Boolean,
    display: Boolean,
) {
    val h = if (store) r * 2.22f else r
    val d = Offset(r, h)
    val area = Size(2 * r, 2 * h)
    val corners = CornerRadius(r)
    drawRoundRect(Color(0x99ffe2a6), p - d + Offset(0f, r * .07f), area, corners)
    drawRoundRect(
        Brush.verticalGradient(
            listOf(Color(0xff1a0f0c), Color(0xff61321d), Color(0xff9e5b32)),
            p.y - h,
            p.y + h,
        ),
        p - d,
        area,
        corners,
    )
    drawRoundRect(Color(0x66240d05), p - d, area, corners, style = Stroke(r * .065f))
    val n = min(count, if (store) 16 else 10)
    repeat(n) { j ->
        val a = j * PI * 2 / max(1, n) + count * .63f
        val spread = if (n == 1 && display) 0f else if (display) .48f else .69f
        val at =
            if (store)
                p + Offset(if (j % 2 == 1) r * .39f else -r * .39f, r * (j / 2 - 3.5f) * .46f)
            else p + Offset(cos(a).toFloat(), sin(a).toFloat()) * (spread * r)
        gem(
            at,
            r * (if (display) min(.39f, 1.66f / n) else min(.235f, 1.98f / n)),
            seed,
            (a * 58).toFloat(),
        )
    }
}

fun DrawScope.grain(wood: Int) {
    val base = Color(boards[wood])
    val w = size.width
    val h = size.height
    drawRect(
        Brush.linearGradient(
            listOf(lerp(base, Color.White, .32f), base, lerp(base, Color.Black, .18f), base),
            Offset.Zero,
            Offset(w * .25f, h),
        )
    )
    repeat(68) { k ->
        val y = h * k / 67
        val dy = h * .07f * sin(k * .6f)
        val line =
            Path().apply {
                moveTo(0f, y)
                cubicTo(w * .4f, y + dy, w * .65f, y - dy, w, y + h * .013f)
            }
        drawPath(
            line,
            if (k % 4 == 0) Color(0x20ffdcac) else Color(0x14360800),
            style = Stroke(h * (if (k % 7 == 0) .012f else .004f)),
        )
    }
    drawRoundRect(
        Color(0x8fffd19b),
        cornerRadius = CornerRadius(h * .14f),
        style = Stroke(h * .032f),
    )
}

@Composable
fun DisplayBoard(b: Board, wood: Int, seed: Int) {
    val count = b.rule.n + 2
    Box(
        Modifier.fillMaxWidth()
            .aspectRatio(2.06f)
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.radialGradient(
                    listOf(Color(0xff347569), Color(0xff103b34), Color(0xff0c2d29)),
                    radius = 850f,
                )
            )
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            for (i in 0..13) {
                drawCircle(
                    Color(0x19c7f4cd),
                    w * (.09f + i * .024f),
                    Offset(0f, 0f),
                    style = Stroke(.65.dp.toPx()),
                )
                drawCircle(
                    Color(0x19c7f4cd),
                    w * (.09f + i * .024f),
                    Offset(w, size.height),
                    style = Stroke(.65.dp.toPx()),
                )
            }
            gem(Offset(.092f * w, .44f * w), .024f * w, 1, 36f)
            gem(Offset(.156f * w, .447f * w), .021f * w, 0, -40f)
            gem(Offset(.838f * w, .037f * w), .022f * w, 0, 41f)
            gem(Offset(.905f * w, .055f * w), .026f * w, 1, -25f)
        }
        val shape = RoundedCornerShape(15)
        Box(
            Modifier.align(Alignment.Center)
                .fillMaxWidth(.87f)
                .aspectRatio(count / 2.38f)
                .graphicsLayer {
                    rotationZ = -6f
                    rotationX = 19f
                    cameraDistance = 12f * density
                }
                .shadow(12.dp, shape)
                .background(Color(0xff4a2214), shape)
                .padding(bottom = 5.dp)
                .clip(shape)
        ) {
            Canvas(Modifier.fillMaxSize()) {
                grain(wood)
                val step = size.width / (count + .22f)
                val mid = size.height / 2
                for (s in 0..1) {
                    bowl(
                        Offset((if (s == 1) .61f else count - .39f) * step, mid),
                        step * .426f,
                        b.score(s),
                        seed,
                        true,
                        true,
                    )
                    b.row(s).forEachIndexed { j, i ->
                        val col = if (s == 0) j else b.rule.n - 1 - j
                        bowl(
                            Offset(
                                (col + 1.61f) * step,
                                mid + (if (s == 0) .51f else -.51f) * step,
                            ),
                            step * .43f,
                            b.cups[i],
                            if (s == 0) seed else (seed + 1) % 3,
                            false,
                            true,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PitBoard(
    b: Board,
    enabled: Boolean = false,
    mark: Int? = null,
    wood: Int = 0,
    seed: Int = 0,
    flight: Flight? = null,
    inMatch: Boolean = false,
    tap: (Int) -> Unit = {},
) {
    val legal = b.legal()
    val font = androidx.compose.ui.platform.LocalDensity.current.fontScale
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val centers = remember { mutableStateMapOf<Int, Offset>() }
        var origin by remember { mutableStateOf(Offset.Zero) }
        val minPit = maxOf(48.dp, 34.dp * font)
        val wide = maxWidth >= minPit * (b.rule.n + 2) + 12.dp
        val pitSize =
            maxOf(minPit, minOf(104.dp, (maxWidth - 12.dp) / (b.rule.n + if (wide) 2 else 0)))
        @Composable
        fun pit(i: Int, s: Int, store: Boolean = false) {
            val count = b.cups[i]
            val name = str(if (s == 0) R.string.you else R.string.them)
            val label =
                if (store) str(R.string.store, name, count)
                else str(R.string.pit, name, i - b.row(s).first + 1, count)
            val possible = enabled && i in legal
            val active = mark == i
            Box(
                Modifier.width(pitSize)
                    .height(if (store) pitSize * 2 else pitSize)
                    .onGloballyPositioned {
                        centers[i] =
                            it.positionInRoot() + Offset(it.size.width / 2f, it.size.height / 2f)
                    }
                    .then(
                        if (possible) Modifier.clickable(role = Role.Button) { tap(i) }
                        else Modifier
                    )
                    .semantics(mergeDescendants = true) {
                        contentDescription = label
                        selected = active
                    },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val r = size.width * .42f
                    bowl(center, r, count, if (s == 0) seed else (seed + 1) % 3, store, false)
                    if (active || possible) {
                        val c = if (active) Color(0xff7cfff3) else Color(0xffffefba)
                        val inset = size.width * .052f
                        drawRoundRect(
                            c,
                            Offset(inset, inset),
                            Size(size.width - inset * 2, size.height - inset * 2),
                            CornerRadius(r * 1.1f),
                            style = Stroke(if (active) 3.dp.toPx() else 1.4.dp.toPx()),
                        )
                        if (active) drawCircle(c, r * .18f, Offset(center.x, inset))
                    }
                }
                Text(
                    count.toString(),
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier =
                        Modifier.background(Color(0xd92b1811), CircleShape)
                            .padding(horizontal = 3.dp),
                )
            }
        }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.Center,
        ) {
            Box(Modifier.onGloballyPositioned { origin = it.positionInRoot() }) {
                Column(
                    Modifier.shadow(5.dp, RoundedCornerShape(20.dp))
                        .drawBehind { grain(wood) }
                        .padding(6.dp)
                ) {
                    if (!wide && !inMatch) StoreCount(b, 1)
                    if (inMatch) Direction(true)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (wide) pit(b.store(1), 1, true)
                        Column {
                            Row { for (i in b.row(1).reversed()) pit(i, 1) }
                            Row { for (i in b.row(0)) pit(i, 0) }
                        }
                        if (wide) pit(b.store(0), 0, true)
                    }
                    if (!wide && !inMatch) StoreCount(b, 0)
                    if (inMatch) Direction(false)
                }
                if (flight != null)
                    Canvas(Modifier.matchParentSize()) {
                        val from =
                            centers[flight.from]?.minus(origin)
                                ?: Offset(
                                    if (flight.from == b.store(1)) 0f else size.width,
                                    center.y,
                                )
                        val to =
                            centers[flight.to]?.minus(origin)
                                ?: Offset(if (flight.to == b.store(1)) 0f else size.width, center.y)
                        val t = flight.fraction()
                        val lift = 4f * t * (1f - t)
                        val p = from + (to - from) * t
                        drawCircle(Color(0x66210d00), 6.dp.toPx(), p + Offset(0f, 3.dp.toPx()))
                        gem(
                            p - Offset(0f, lift * 23.dp.toPx()),
                            (6 + lift * 4).dp.toPx(),
                            seed,
                            230f * t,
                        )
                    }
            }
        }
    }
}

@Composable
private fun ColumnScope.StoreCount(b: Board, s: Int) {
    Text(
        str(R.string.store, str(if (s == 0) R.string.you else R.string.them), b.score(s)),
        color = Color.White,
        style = MaterialTheme.typography.labelMedium,
        modifier =
            Modifier.align(if (s == 0) Alignment.End else Alignment.Start)
                .padding(3.dp)
                .background(Color(0xa5301910), CircleShape)
                .padding(horizontal = 10.dp, vertical = 3.dp),
    )
}

@Composable
private fun ColumnScope.Direction(upper: Boolean) {
    Canvas(Modifier.align(Alignment.CenterHorizontally).width(98.dp).height(24.dp)) {
        val accent = Color(0xffffe3af)
        rotate(if (upper) 180f else 0f) {
            val d = Offset(size.width * .45f, 0f)
            val end = center + d
            drawLine(accent, center - d, end, 1.5.dp.toPx(), StrokeCap.Round)
            for (i in listOf(-1, 1)) drawLine(
                accent,
                end,
                end - Offset(6.dp.toPx(), 4.dp.toPx() * i),
                1.5.dp.toPx(),
                StrokeCap.Round,
            )
        }
    }
}
