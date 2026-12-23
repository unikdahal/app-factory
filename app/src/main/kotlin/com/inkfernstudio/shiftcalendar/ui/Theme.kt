package com.inkfernstudio.shiftcalendar.ui

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.inkfernstudio.shiftcalendar.R
import com.inkfernstudio.shiftcalendar.domain.ThemeChoice

@Immutable
data class Tones(
    val dark: Boolean,
    val back: Color,
    val card: Color,
    val well: Color,
    val line: Color,
    val ink: Color,
    val soft: Color,
    val act: Color,
    val onAct: Color,
    val bad: Color,
    val good: Color,
)

private val Light = Tones(
    false, Color(0xFFEEF2F6), Color(0xFFFFFFFF), Color(0xFFE4EAF0), Color(0xFFD3DBE4), Color(0xFF17203A), Color(0xFF566079),
    Color(0xFF2B4BC9), Color.White, Color(0xFFB3261E), Color(0xFF1C6B4A),
)
private val Dark = Tones(
    true, Color(0xFF0E1226), Color(0xFF1A2140), Color(0xFF242C52), Color(0xFF323B66), Color(0xFFE9EDF7), Color(0xFFABB4CE),
    Color(0xFF9DB2FF), Color(0xFF0E1226), Color(0xFFFFB4AB), Color(0xFF8FDCB8),
)
private val Black = Dark.copy(back = Color.Black, card = Color(0xFF10152B), well = Color(0xFF1B2240))

val LocalTones = staticCompositionLocalOf { Light }
val tones: Tones @Composable get() = LocalTones.current

/** The colours a shift can have. The first six are the sky from dawn to night. */
object Palette {
    private val light = longArrayOf(
        0xFFF6B04A, 0xFF7CC4EC, 0xFFE8879B, 0xFF343A86, 0xFFC4A3EA, 0xFFDDE4EB, 0xFF7CCBA8, 0xFFF39272,
        0xFFF2D04E, 0xFFAED67A, 0xFF66C9C4, 0xFFB4C0CD, 0xFFEBA3D3, 0xFFD6AC80, 0xFF8FA6F5, 0xFFFFA8AB,
    )
    const val NIGHT = 3
    const val OFF = 5
    const val LEAVE = 6
    val size get() = light.size

    fun of(index: Int, dark: Boolean): Color = when {
        index == NIGHT && dark -> Color(0xFF8C97F2)
        index == OFF && dark -> Color(0xFF2A3257)
        else -> Color(light[Math.floorMod(index, light.size)])
    }

    fun on(index: Int, dark: Boolean): Color = when {
        index == NIGHT -> if (dark) Color(0xFF0E1226) else Color.White
        index == OFF && dark -> Color(0xFFC9D1E8)
        else -> Color(0xFF17203A)
    }
}

/** The colour of the sky at a minute of the day, top and bottom. */
object Sky {
    private val stops = listOf(
        0 to (0xFF10163A to 0xFF2B327A), 270 to (0xFF1C2358 to 0xFF55508F), 360 to (0xFF6C7FC0 to 0xFFF6B04A), 480 to (0xFF7CC4EC to 0xFFFBE3B8),
        720 to (0xFF5CB4E8 to 0xFFC9E8F7), 1020 to (0xFF74B7E2 to 0xFFF8D6A6), 1140 to (0xFF7C6FB8 to 0xFFF0937F), 1230 to (0xFF343A86 to 0xFFC66C95),
        1320 to (0xFF191F52 to 0xFF3D3F8C), 1440 to (0xFF10163A to 0xFF2B327A),
    )

    fun at(minute: Int): Pair<Color, Color> {
        val m = Math.floorMod(minute, 1440)
        val next = stops.indexOfFirst { it.first > m }.coerceAtLeast(1)
        val (a, from) = stops[next - 1]
        val (b, to) = stops[next]
        val part = (m - a) / (b - a).toFloat()
        return lerp(Color(from.first), Color(to.first), part) to lerp(Color(from.second), Color(to.second), part)
    }
}

val Atkinson = FontFamily(
    Font(R.font.atkinson_400, FontWeight.Normal),
    Font(R.font.atkinson_600, FontWeight.SemiBold),
    Font(R.font.atkinson_800, FontWeight.ExtraBold),
)

private fun style(size: Int, line: Int, weight: FontWeight = FontWeight.Normal) =
    TextStyle(fontFamily = Atkinson, fontSize = size.sp, lineHeight = line.sp, fontWeight = weight, fontFeatureSettings = "tnum")

object Type {
    val huge = style(44, 48, FontWeight.ExtraBold)
    val title = style(26, 32, FontWeight.ExtraBold)
    val head = style(19, 25, FontWeight.ExtraBold)
    val strong = style(16, 22, FontWeight.SemiBold)
    val body = style(16, 23)
    val small = style(14, 19)
    val smallStrong = style(14, 19, FontWeight.SemiBold)
    val tiny = style(12, 16, FontWeight.SemiBold)
}

@Composable
fun ShiftTheme(choice: ThemeChoice = ThemeChoice.SYSTEM, content: @Composable () -> Unit) {
    val night = isSystemInDarkTheme()
    val t = when (choice) {
        ThemeChoice.SYSTEM -> if (night) Dark else Light
        ThemeChoice.LIGHT -> Light
        ThemeChoice.DARK -> Dark
        ThemeChoice.BLACK -> Black
    }
    val base = if (t.dark) darkColorScheme() else lightColorScheme()
    val scheme = base.copy(
        primary = t.act, onPrimary = t.onAct, primaryContainer = t.act, onPrimaryContainer = t.onAct,
        secondaryContainer = t.well, onSecondaryContainer = t.ink, tertiaryContainer = t.well, onTertiaryContainer = t.ink,
        background = t.back, onBackground = t.ink, surface = t.card, onSurface = t.ink, onSurfaceVariant = t.soft, surfaceVariant = t.well,
        surfaceContainer = t.card, surfaceContainerLow = t.card, surfaceContainerLowest = t.card, surfaceContainerHigh = t.card,
        surfaceContainerHighest = t.well, outline = t.soft, outlineVariant = t.line, error = t.bad,
    )
    val view = LocalView.current
    if (!view.isInEditMode) SideEffect {
        (view.context as? Activity)?.window?.let { w ->
            WindowCompat.getInsetsController(w, view).apply { isAppearanceLightStatusBars = !t.dark; isAppearanceLightNavigationBars = !t.dark }
        }
    }
    MaterialTheme(
        colorScheme = scheme,
        shapes = Shapes(RoundedCornerShape(8.dp), RoundedCornerShape(10.dp), RoundedCornerShape(16.dp), RoundedCornerShape(22.dp), RoundedCornerShape(28.dp)),
        typography = Typography(
            bodyLarge = Type.body, bodyMedium = Type.body, bodySmall = Type.small, titleLarge = Type.title, titleMedium = Type.head,
            titleSmall = Type.strong, labelLarge = Type.strong, labelMedium = Type.tiny, labelSmall = Type.tiny, headlineLarge = Type.title,
            headlineMedium = Type.title, headlineSmall = Type.head, displayLarge = Type.huge, displayMedium = Type.huge, displaySmall = Type.title,
        ),
    ) {
        CompositionLocalProvider(LocalTones provides t, LocalContentColor provides t.ink, LocalTextStyle provides Type.body, content = content)
    }
}
