package com.inkfernstudio.shiftcalendar.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Drawn for this app on a 24 by 24 grid, one line weight, round ends. */
enum class Icon(val data: String) {
    Calendar("M4 7.5A2.5 2.5 0 0 1 6.5 5H17.500A2.5 2.5 0 0 1 20 7.500V17.500A2.5 2.5 0 0 1 17.500 20H6.500A2.5 2.5 0 0 1 4 17.500ZM8 3V6.500M16 3V6.500M4 13H20"),
    Pay("M4 7H20V18H4ZM12 9.800A2.700 2.700 0 1 0 12 15.200A2.700 2.700 0 1 0 12 9.800M7 12.500H7.010M17 12.500H17.010"),
    Alarm("M12 6A7 7 0 1 0 12 20A7 7 0 1 0 12 6M12 9.500V13L14.500 14.500M4 6.500L7 4M20 6.500L17 4"),
    More("M5 7H19M5 12H19M5 17H13"),
    Brush("M14.500 5.500L18.500 9.500L10 18C8 20 5 20 4 20C4 19 4 16 6 14ZM12.500 7.500L16.500 11.500"),
    Back("M14.500 5L7.500 12L14.500 19"),
    Next("M9.500 5L16.500 12L9.500 19"),
    Down("M5.500 9.500L12 16L18.500 9.500"),
    Up("M5.500 14.500L12 8L18.500 14.500"),
    Close("M6 6L18 18M18 6L6 18"),
    Plus("M12 5V19M5 12H19"),
    Minus("M5 12H19"),
    Check("M5 12.500L10 17.500L19.500 7"),
    Undo("M8.500 5L4.500 9L8.500 13M4.500 9H14A5 5 0 0 1 14 19H9"),
    Redo("M15.500 5L19.500 9L15.500 13M19.500 9H10A5 5 0 0 0 10 19H15"),
    Share("M12 15V4M8 7.500L12 3.500L16 7.500M6 11.500V18A2 2 0 0 0 8 20H16A2 2 0 0 0 18 18V11.500"),
    People("M9 5A3 3 0 1 0 9 11A3 3 0 1 0 9 5M3.500 19C3.500 15.500 6 14 9 14S14.500 15.500 14.500 19M15.500 5.400A3 3 0 0 1 15.500 10.600M17 14.300C19.300 14.900 20.500 16.500 20.500 19"),
    Leaf("M5 19C5 10 10 5 19 5C19 14 14.500 19 8 18M5 19C7 15 10 12 14 10"),
    Job("M4 9H20V18.500H4ZM9 9V6.500H15V9M4 13H20"),
    Shift("M4 13A8 8 0 0 1 20 13ZM2.500 16.500H21.500M7 20H17"),
    Gear("M4 7.500H12M17 7.500H20M14.500 5A2.500 2.500 0 1 0 14.500 10A2.500 2.500 0 1 0 14.500 5M4 16.500H7M12 16.500H20M9.500 14A2.500 2.500 0 1 0 9.500 19A2.500 2.500 0 1 0 9.500 14"),
    Shield("M12 3.500L19 6V11.500C19 16 16 19 12 20.500C8 19 5 16 5 11.500V6ZM9 12L11.300 14.300L15.200 10"),
    Bin("M5 7H19M10 7V4.500H14V7M7 7L8 20H16L17 7M10.500 10.500V16.500M13.500 10.500V16.500"),
    Pen("M5 19L6 15L15.500 5.500L18.500 8.500L9 18ZM13.500 7.500L16.500 10.500"),
    Note("M6 4H18V15L13.500 20H6ZM13.500 20V15H18M9 8.500H15M9 12H13"),
    Swap("M7 5L4 8L7 11M4 8H17M17 13L20 16L17 19M20 16H7"),
    Clock("M12 4A8 8 0 1 0 12 20A8 8 0 1 0 12 4M12 8V12L15 14"),
    Chart("M5 19V12M10 19V6M15 19V9.500M20 19V14"),
    Star("M12 4L14.300 9.200L20 9.800L15.800 13.600L17 19.200L12 16.300L7 19.200L8.200 13.600L4 9.800L9.700 9.200Z"),
    Copy("M9 9H19V19H9ZM15 9V5H5V15H9"),
    Grid("M4.500 4.500H10V10H4.500ZM14 4.500H19.500V10H14ZM4.500 14H10V19.500H4.500ZM14 14H19.500V19.500H14Z"),
    Search("M10.500 4.500A6 6 0 1 0 10.500 16.500A6 6 0 1 0 10.500 4.500M15 15L20 20"),
    Info("M12 4A8 8 0 1 0 12 20A8 8 0 1 0 12 4M12 11V16M12 8H12.010"),
    Bell("M6 16.500V11A6 6 0 0 1 18 11V16.500L19.500 18H4.500ZM10 20.500H14"),
    BellOff("M6 16.500V11A6 6 0 0 1 15.500 6.200M18 11V16.500L19.500 18H8M10 20.500H14M4 4L20 20"),
    Sick("M5 13C5 9 8 6 12 6S19 9 19 13S16 20 12 20S5 17 5 13M12 9.800V16.200M8.800 13H15.200"),
    File("M7 3.500H14L18.500 8V20.500H7ZM14 3.500V8H18.500"),
    Drag("M8 7H8.010M8 12H8.010M8 17H8.010M15 7H15.010M15 12H15.010M15 17H15.010"),
    Play("M8 5.500V18.500L18.500 12Z"),
}

@Composable
fun Glyph(icon: Icon, size: Dp = 24.dp, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val path = remember(icon) { PathParser().parsePathString(icon.data).toPath() }
    Canvas(modifier.size(size)) {
        scale(this.size.width / 24f, pivot = androidx.compose.ui.geometry.Offset.Zero) {
            drawPath(path, tint, style = Stroke(1.9f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}
