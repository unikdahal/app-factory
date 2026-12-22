package dev.factory.ui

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
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource as str
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*

/** Original line icons in a common 24-unit viewport. Labels live at their point of use. */
enum class Symbol(val data: String) {
    Back("M20 12H4L11 5M4 12L11 19"),
    More("M5 12h.4m6.4 0h.4m6.4 0h.4"),
    Next("M9 5L16 12L9 19"),
    UpRight("M5 19L19 5M6 5H19V18"),
    Plus("M5 12H19M12 5V19"),
    Home("M3 10L12 3L21 10V21H15V14H9V21H3Z"),
    Book("M12 6Q8 3 2 5V19Q8 17 12 20Q16 17 22 19V5Q16 3 12 6V20"),
    Grid("M3 3H21V21H3ZM9 3V21M15 3V21M3 9H21M3 15H21"),
    Tiles("M3 3H10V10H3ZM14 3H21V10H14ZM3 14H10V21H3ZM14 14H21V21H14Z"),
    Photo("M3 4H21V20H3ZM3 16L9 10L14 15L17 12L21 16M15 8H16"),
    Draw("M3 21L4 16L17 3Q19 1 22 6L8 20ZM14 6L19 11M4 16L8 20"),
    Save("M12 3V15L7 10M12 15L17 10M3 15V21H21V15"),
    Lock("M5 10H19V21H5ZM8 10V7C8 1 16 1 16 7V10M12 14V17"),
    Unlock("M5 10H19V21H5ZM8 10V7C8 1 16 1 16 6M12 14V17"),
    Tick("M4 12L10 18L21 6"),
    Tools("M3 6H6M10 6H21M3 18H14M18 18H21M6 4H10V8H6ZM14 16H18V20H14ZM3 12H21"),
    Paper("M5 2H14L20 8V22H5ZM14 2V8H20"),
    Play("M6 4L20 12L6 20Z"),
    Route("M2 6L9 3L15 6L22 3V18L15 21L9 18L2 21ZM9 3V18M15 6V21"),
    User("M3 21C3 12 21 12 21 21M8 7A4 4 0 1 0 16 7A4 4 0 1 0 8 7Z"),
    Pair(
        "M2 20C2 12 15 12 15 20M5 8A3.5 3.5 0 1 0 12 8A3.5 3.5 0 1 0 5 8M16 5C21 5 21 12 16 12M17 15Q22 16 22 20"
    ),
    Cup("M6 3H18V8C18 17 6 17 6 8ZM6 5H2Q2 12 7 12M18 5H22Q22 12 17 12M12 15V21M7 21H17"),
    Hint("M9 17C9 14 5 14 5 9A7 7 0 1 1 19 9C19 14 15 14 15 17ZM10 21H14"),
    Undo("M4 10L10 4M4 10L10 16M4 10H14C19 10 21 13 21 19"),
    Chart("M5 20V13M12 20V4M19 20V9"),
    Sun(
        "M7 12A5 5 0 1 1 17 12A5 5 0 1 1 7 12M12 2V4M12 20V22M2 12H4M20 12H22M5 5L6 6M18 18L19 19M5 19L6 18M18 6L19 5"
    ),
    Print("M6 8V3H18V8M6 17H2V8H22V17H18M6 13H18V21H6ZM18 11H19"),
    Table(
        "M2 7Q2 4 6 4H18Q22 4 22 7V17Q22 20 18 20H6Q2 20 2 17ZM6 9H7M11 9H12M16 9H17M6 15H7M11 15H12M16 15H17"
    ),
    Clock("M3 12A9 9 0 1 1 21 12A9 9 0 1 1 3 12M12 6V12L16 14"),
    Layers("M2 7L12 2L22 7L12 12ZM2 12L12 17L22 12M2 17L12 22L22 17"),
    Palette(
        "M21 11C21 1 3 0 3 12C3 21 16 24 15 19Q12 14 18 14Q21 14 21 11ZM7 12h.3M10 8h.3M15 8h.3"
    ),
    Close("M5 5L19 19M5 19L19 5"),
}

@Composable
fun Glyph(symbol: Symbol, size: Dp = 22.dp, tint: Color = LocalContentColor.current) {
    val path = remember(symbol) { PathParser().parsePathString(symbol.data).toPath() }
    Canvas(Modifier.size(size)) {
        scale(this.size.width / 24f, pivot = Offset.Zero) {
            drawPath(
                path,
                tint,
                style =
                    Stroke(
                        if (symbol == Symbol.More) 3.5f else 1.85f,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
            )
        }
    }
}

@Composable
fun GlyphButton(icon: Symbol, label: String, click: () -> Unit) {
    IconButton(
        onClick = click,
        modifier = Modifier.size(48.dp).semantics { contentDescription = label },
    ) {
        Glyph(icon)
    }
}

data class Destination(val icon: Symbol, val title: String, val open: () -> Unit)

@Composable
fun SectionBar(tabs: List<Destination>, selected: Int) {
    val colors = MaterialTheme.colorScheme
    val large = LocalDensity.current.fontScale > 1.4f
    Surface(color = colors.surface, tonalElevation = 0.dp) {
        Column {
            HorizontalDivider(color = colors.outlineVariant.copy(alpha = .5f))
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 5.dp)) {
                tabs.forEachIndexed { i, t ->
                    val active = selected == i
                    val color = if (active) colors.primary else colors.onSurfaceVariant
                    Column(
                        Modifier.weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(onClick = t.open, role = Role.Tab)
                            .semantics { this.selected = active }
                            .padding(vertical = 3.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            Modifier.width(52.dp)
                                .height(30.dp)
                                .background(
                                    if (active) colors.primaryContainer else Color.Transparent,
                                    CircleShape,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Glyph(t.icon, 21.dp, if (active) colors.onPrimaryContainer else color)
                        }
                        Text(
                            t.title,
                            color = color,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            softWrap = true,
                            fontSize = if (large) 11.sp else 12.sp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PageHeader(
    title: String,
    privacy: String,
    back: (() -> Unit)? = null,
    brand: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Surface(color = MaterialTheme.colorScheme.background) {
        Row(
            Modifier.fillMaxWidth()
                .statusBarsPadding()
                .heightIn(min = 58.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (back != null) GlyphButton(Symbol.Back, str(R.string.factory_back), back)
            else Spacer(Modifier.width(12.dp))
            Box(Modifier.weight(1f)) {
                if (brand != null) brand()
                else
                    Text(
                        title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-.5).sp,
                    )
            }
            actions()
            Box { MoreMenu(privacy, Ads.childDirected, compact = true) }
        }
    }
}

@Composable
fun ChoiceRow(icon: Symbol, label: String, value: String = "", action: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth()
            .clickable(onClick = action, role = Role.Button)
            .heightIn(min = 62.dp)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Glyph(icon, 21.dp, scheme.primary)
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.titleMedium)
            if (value.isNotEmpty())
                Text(
                    value,
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                )
        }
        Glyph(Symbol.Next, 17.dp, scheme.onSurfaceVariant)
    }
}

/** Place the main action next to its supporting content on wide screens. */
@Composable
fun AdaptivePair(primary: @Composable ColumnScope.() -> Unit, secondary: @Composable ColumnScope.() -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val gap=Arrangement.spacedBy(12.dp)
        if (maxWidth >= 580.dp) {
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(20.dp)){
                Column(Modifier.weight(1f),verticalArrangement=gap,content=primary)
                Column(Modifier.weight(1f),verticalArrangement=gap,content=secondary)
            }
        } else {
            Column(Modifier.fillMaxWidth(),verticalArrangement=gap){
                primary()
                secondary()
            }
        }
    }
}
