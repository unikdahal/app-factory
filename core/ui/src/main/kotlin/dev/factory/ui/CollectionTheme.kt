package dev.factory.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp

data class Palette(
    val paper: Long,
    val card: Long,
    val ink: Long,
    val accent: Long,
    val wash: Long,
)

@Composable
fun CollectionTheme(
    light: Palette,
    dark: Palette,
    night: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val p = if (night) dark else light
    val base = if (night) darkColorScheme() else lightColorScheme()
    val card = Color(p.card)
    val ink = Color(p.ink)
    val paper = Color(p.paper)
    val accent = Color(p.accent)
    val wash = Color(p.wash)
    val contrast = if (night) Color(p.paper) else Color.White
    MaterialTheme(
        colorScheme =
            base.copy(
                background = paper,
                onBackground = ink,
                surface = card,
                onSurface = ink,
                surfaceTint = accent,
                primary = accent,
                onPrimary = contrast,
                primaryContainer = wash,
                onPrimaryContainer = accent,
                secondary = accent,
                onSecondary = contrast,
                secondaryContainer = wash,
                onSecondaryContainer = accent,
                surfaceVariant = wash,
                onSurfaceVariant = lerp(ink, card, .28f),
                outline = lerp(ink, card, .49f),
                outlineVariant = lerp(ink, card, .86f),
                surfaceContainerLowest = paper,
                surfaceContainerLow = card,
                surfaceContainer = card,
                surfaceContainerHigh = card,
                surfaceContainerHighest = lerp(card, ink, .06f),
            ),
        shapes =
            Shapes(
                extraSmall = RoundedCornerShape(8.dp),
                small = RoundedCornerShape(12.dp),
                medium = RoundedCornerShape(16.dp),
                large = RoundedCornerShape(22.dp),
                extraLarge = RoundedCornerShape(28.dp),
            ),
        content = content,
    )
}
