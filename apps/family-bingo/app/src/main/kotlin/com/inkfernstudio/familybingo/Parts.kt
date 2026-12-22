package com.inkfernstudio.familybingo

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Back, a stitched title and room for one or two round patches. */
@Composable
fun TopRow(title: String, onBack: () -> Unit, modifier: Modifier = Modifier, actions: @Composable RowScope.() -> Unit = {}) {
    Row(modifier.fillMaxWidth().heightIn(min = 56.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        RoundPatch(Icon.BACK, stringResource(R.string.back), onTap = onBack)
        Box(Modifier.weight(1f)) { Stitched(title, cell = 3.6f.dp) }
        actions()
    }
}

/** A page that scrolls, with the same margins everywhere and a sensible width on a tablet. */
@Composable
fun ScrollPage(title: String, onBack: () -> Unit, wide: Dp = 640.dp, actions: @Composable RowScope.() -> Unit = {}, content: @Composable ColumnScope.() -> Unit) {
    val below = WindowInsets.safeDrawing.asPaddingValues().calculateBottomPadding()
    Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)), Alignment.TopCenter) {
        Column(Modifier.widthIn(max = wide).fillMaxSize()) {
            TopRow(title, onBack, Modifier.padding(horizontal = 14.dp, vertical = 4.dp), actions)
            Column(
                Modifier.weight(1f).fillMaxWidth().meltingEdges(12.dp, below + 12.dp).verticalScroll(rememberScrollState()).padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = below + 24.dp),
                Arrangement.spacedBy(16.dp), content = content,
            )
        }
    }
}

/** A sheet of paper with a printed heading. */
@Composable
fun Sheet(title: String?, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().paper(table).padding(horizontal = 18.dp, vertical = 16.dp), Arrangement.spacedBy(12.dp)) {
        if (title != null) Text(title, Modifier.semantics { heading() }, color = table.print, style = Type.title)
        content()
    }
}

@Composable
fun Note(text: String, modifier: Modifier = Modifier) = Text(text, modifier, color = table.printSoft, style = Type.body)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Choices(modifier: Modifier = Modifier, content: @Composable FlowRowScope.() -> Unit) =
    FlowRow(modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp), content = content)

/** On or off, as a button that slides through a buttonhole. The words say it too. */
@Composable
fun Switch(label: String, note: String?, on: Boolean, modifier: Modifier = Modifier, onChange: (Boolean) -> Unit) {
    val look = table
    val state = stringResource(if (on) R.string.on else R.string.off)
    val move = androidx.compose.animation.core.animateFloatAsState(if (on) 1f else 0f, label = "switch")
    Row(
        modifier.fillMaxWidth().press(role = Role.Switch) { onChange(!on) }.semantics(mergeDescendants = true) { stateDescription = state }.defaultMinSize(minHeight = 54.dp),
        Arrangement.spacedBy(14.dp), Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, color = look.print, style = Type.strong)
            if (note != null) Text(note, color = look.printSoft, style = Type.small)
        }
        androidx.compose.foundation.Canvas(Modifier.size(58.dp, 32.dp)) {
            val r = size.height / 2
            val round = androidx.compose.ui.geometry.CornerRadius(r)
            drawRoundRect(lerp(look.paperShade, look.print, move.value * .85f), cornerRadius = round)
            drawRoundRect(look.printSoft.copy(alpha = .5f), cornerRadius = round, style = androidx.compose.ui.graphics.drawscope.Stroke(1.5f.dp.toPx()))
            val x = r + (size.width - 2 * r) * move.value
            val at = androidx.compose.ui.geometry.Offset(x, r)
            drawCircle(androidx.compose.ui.graphics.Color.Black.copy(alpha = .25f), r * .8f, at + androidx.compose.ui.geometry.Offset(0f, r * .12f))
            drawCircle(lerp(look.printSoft, look.gold, move.value), r * .8f, at)
            for (dx in listOf(-1f, 1f)) for (dy in listOf(-1f, 1f)) drawCircle(look.print.copy(alpha = .75f), r * .11f, at + androidx.compose.ui.geometry.Offset(dx, dy) * (r * .24f))
        }
    }
}

/** Minus, a number, plus. */
@Composable
fun Stepper(label: String, value: String, less: Boolean, more: Boolean, onStep: (Int) -> Unit) {
    val look = table
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), color = look.print, style = Type.strong)
        StepButton(Icon.MINUS, stringResource(R.string.less, label), less) { onStep(-1) }
        Text(value, Modifier.widthIn(min = 44.dp), color = look.print, style = Type.head, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        StepButton(Icon.PLUS, stringResource(R.string.more, label), more) { onStep(1) }
    }
}

@Composable
private fun StepButton(icon: Icon, label: String, enabled: Boolean, onTap: () -> Unit) {
    val look = table
    Box(
        Modifier.size(50.dp).press(enabled = enabled, onTap = onTap).semantics { contentDescription = label }
            .patch(look, if (enabled) look.print else lerp(look.paper, look.printSoft, .3f), look.gold.copy(alpha = if (enabled) 1f else .3f), lift = 0.dp),
        Alignment.Center,
    ) { Drawn(icon, 20.dp, look.paper) }
}

/** One line to write on, like a form. */
@Composable
fun WriteLine(
    value: String, label: String, modifier: Modifier = Modifier, max: Int = 14, style: TextStyle = Type.title,
    capitals: KeyboardCapitalization = KeyboardCapitalization.Words, onChange: (String) -> Unit,
) {
    val look = table
    BasicTextField(
        value, { typed -> onChange(typed.replace("\n", "").take(max)) },
        modifier.fillMaxWidth().semantics { contentDescription = label },
        textStyle = style.copy(color = look.print), singleLine = true, cursorBrush = SolidColor(look.print),
        keyboardOptions = KeyboardOptions(capitals, autoCorrectEnabled = false, imeAction = ImeAction.Done),
    ) { field ->
        Column(Modifier.defaultMinSize(minHeight = 50.dp), Arrangement.Bottom) {
            Box(Modifier.padding(bottom = 6.dp)) {
                if (value.isEmpty()) Text(label, color = look.printSoft.copy(alpha = .75f), style = style.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Normal))
                field()
            }
            Seam(color = look.printSoft)
        }
    }
}

/** Side by side when there is room, one under the other on a phone held upright. */
@Composable
fun TwoSides(modifier: Modifier = Modifier, first: @Composable ColumnScope.() -> Unit, second: @Composable ColumnScope.() -> Unit) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        if (maxWidth >= 600.dp) Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            Column(Modifier.weight(1f), Arrangement.spacedBy(16.dp), content = first)
            Column(Modifier.weight(1f), Arrangement.spacedBy(16.dp), content = second)
        } else Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            first()
            second()
        }
    }
}

@Composable
fun Gap(height: Dp) = Spacer(Modifier.height(height))

@Composable
fun Centered(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) = Box(modifier.fillMaxWidth(), Alignment.Center, content = content)
