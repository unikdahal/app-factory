package com.inkfernstudio.shiftcalendar.ui

import androidx.compose.ui.res.stringResource
import com.inkfernstudio.shiftcalendar.R
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@Composable
fun Card(modifier: Modifier = Modifier, pad: Dp = 16.dp, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val base = modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(tones.card)
    Column((if (onClick != null) base.clickable(role = Role.Button, onClick = onClick) else base).padding(pad), content = content)
}

@Composable
fun BigButton(text: String, modifier: Modifier = Modifier, icon: Icon? = null, enabled: Boolean = true, onClick: () -> Unit) {
    val back by animateColorAsState(if (enabled) tones.act else tones.well, label = "button")
    Row(
        modifier.heightIn(min = 54.dp).clip(RoundedCornerShape(18.dp)).background(back)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick).padding(horizontal = 22.dp, vertical = 14.dp),
        Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally), Alignment.CenterVertically,
    ) {
        val ink = if (enabled) tones.onAct else tones.soft
        if (icon != null) Glyph(icon, 22.dp, ink)
        Text(text, style = Type.strong, color = ink, textAlign = TextAlign.Center)
    }
}

@Composable
fun SoftButton(text: String, modifier: Modifier = Modifier, icon: Icon? = null, color: Color = tones.act, back: Color = tones.well, onClick: () -> Unit) {
    Row(
        modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(16.dp)).background(back)
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp),
        Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Alignment.CenterVertically,
    ) {
        if (icon != null) Glyph(icon, 20.dp, color)
        Text(text, style = Type.strong, color = color, textAlign = TextAlign.Center)
    }
}

@Composable
fun RoundButton(icon: Icon, label: String, modifier: Modifier = Modifier, tint: Color = tones.ink, back: Color = Color.Transparent, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        modifier.size(48.dp).clip(CircleShape).background(back).clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        Alignment.Center,
    ) { Glyph(icon, 24.dp, if (enabled) tint else tones.line) }
}

@Composable
fun Pick(text: String, chosen: Boolean, modifier: Modifier = Modifier, dot: Color? = null, onClick: () -> Unit) {
    val back by animateColorAsState(if (chosen) tones.ink else tones.well, label = "pick")
    Row(
        modifier.heightIn(min = 48.dp).padding(vertical = 4.dp).clip(RoundedCornerShape(14.dp)).background(back)
            .clickable(role = Role.RadioButton, onClick = onClick).semantics { selected = chosen }.padding(horizontal = 14.dp, vertical = 9.dp),
        Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Alignment.CenterVertically,
    ) {
        if (dot != null) Box(Modifier.size(12.dp).clip(CircleShape).background(dot))
        Text(text, style = Type.smallStrong, color = if (chosen) tones.back else tones.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

/** A row of choices that scrolls sideways when the words are long. */
@Composable
fun <T> Picks(options: List<Pair<T, String>>, value: T, modifier: Modifier = Modifier, onPick: (T) -> Unit) {
    Row(modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
        options.forEach { (key, label) -> Pick(label, key == value) { onPick(key) } }
    }
}

@Composable
fun Heading(text: String, modifier: Modifier = Modifier, trailing: (@Composable () -> Unit)? = null) {
    Row(modifier.fillMaxWidth().padding(start = 4.dp, top = 14.dp, bottom = 4.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Text(text, Modifier.weight(1f).semantics { heading() }, style = Type.head)
        trailing?.invoke()
    }
}

@Composable
fun Quiet(text: String, modifier: Modifier = Modifier, style: TextStyle = Type.small) = Text(text, modifier, style = style, color = tones.soft)

@Composable
fun Line(modifier: Modifier = Modifier) = Box(modifier.fillMaxWidth().heightIn(min = 1.dp, max = 1.dp).background(tones.line))

/** One line of a list: icon, title, small text and something at the end. */
@Composable
fun ListRow(
    title: String, modifier: Modifier = Modifier, sub: String? = null, icon: Icon? = null, tint: Color = tones.act,
    leading: (@Composable () -> Unit)? = null, trailing: (@Composable RowScope.() -> Unit)? = null, onClick: (() -> Unit)? = null,
) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 56.dp).clip(RoundedCornerShape(14.dp))
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier).padding(horizontal = 4.dp, vertical = 8.dp),
        Arrangement.spacedBy(14.dp), Alignment.CenterVertically,
    ) {
        leading?.invoke()
        if (icon != null) Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(tones.well), Alignment.Center) { Glyph(icon, 22.dp, tint) }
        Column(Modifier.weight(1f)) {
            Text(title, style = Type.strong)
            if (!sub.isNullOrEmpty()) Quiet(sub)
        }
        if (trailing != null) trailing() else if (onClick != null) Glyph(Icon.Next, 18.dp, tones.soft)
    }
}

@Composable
fun Toggle(title: String, value: Boolean, modifier: Modifier = Modifier, sub: String? = null, onChange: (Boolean) -> Unit) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 56.dp).clip(RoundedCornerShape(14.dp)).clickable(role = Role.Switch) { onChange(!value) }
            .padding(horizontal = 4.dp, vertical = 6.dp),
        Arrangement.spacedBy(14.dp), Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = Type.strong)
            if (sub != null) Quiet(sub)
        }
        Switch(value, onChange, colors = SwitchDefaults.colors(checkedTrackColor = tones.act, checkedThumbColor = tones.onAct, uncheckedTrackColor = tones.well, uncheckedThumbColor = tones.soft, uncheckedBorderColor = tones.line))
    }
}

@Composable
fun Field(
    value: String, label: String, modifier: Modifier = Modifier, number: Boolean = false, lines: Int = 1, suffix: String? = null, error: String? = null,
    onChange: (String) -> Unit,
) {
    OutlinedTextField(
        value, onChange, modifier.fillMaxWidth(), label = { Text(label) }, textStyle = Type.body, singleLine = lines == 1, minLines = lines,
        maxLines = if (lines == 1) 1 else 8, shape = RoundedCornerShape(14.dp), isError = error != null,
        suffix = suffix?.let { { Text(it) } }, supportingText = error?.let { { Text(it) } },
        keyboardOptions = if (number) KeyboardOptions(keyboardType = KeyboardType.Decimal) else KeyboardOptions(KeyboardCapitalization.Sentences),
        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = tones.act, unfocusedBorderColor = tones.line, focusedLabelColor = tones.act, unfocusedLabelColor = tones.soft),
    )
}

/** Shows a value, opens a picker. */
@Composable
fun ValueBox(label: String, value: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(14.dp)).background(tones.well).clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 56.dp).padding(horizontal = 14.dp, vertical = 9.dp),
    ) {
        Text(label, style = Type.tiny, color = tones.soft)
        Text(value, style = Type.head)
    }
}

@Composable
fun TimeBox(label: String, minute: Int, modifier: Modifier = Modifier, onPick: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    ValueBox(label, clock(ctx(), minute), modifier) { open = true }
    if (open) TimeDialog(minute, { open = false }) { open = false; onPick(it) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeDialog(minute: Int, onClose: () -> Unit, onPick: (Int) -> Unit) {
    val state = rememberTimePickerState(Math.floorMod(minute, 1440) / 60, Math.floorMod(minute, 60), is24(ctx()))
    AlertDialog(
        onDismissRequest = onClose, containerColor = tones.card,
        confirmButton = { TextButton({ onPick(state.hour * 60 + state.minute) }) { Text(stringResource(R.string.set)) } },
        dismissButton = { TextButton(onClose) { Text(stringResource(R.string.cancel)) } },
        text = { Box(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), Alignment.Center) { TimePicker(state) } },
    )
}

@Composable
fun DateBox(label: String, date: LocalDate, modifier: Modifier = Modifier, onPick: (LocalDate) -> Unit) {
    var open by remember { mutableStateOf(false) }
    ValueBox(label, dayYear(ctx(), date), modifier) { open = true }
    if (open) DateDialog(date, { open = false }) { open = false; onPick(it) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateDialog(date: LocalDate, onClose: () -> Unit, onPick: (LocalDate) -> Unit) {
    val state = rememberDatePickerState(date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
    DatePickerDialog(
        onDismissRequest = onClose,
        confirmButton = {
            TextButton({ state.selectedDateMillis?.let { onPick(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) } }) { Text(stringResource(R.string.choose)) }
        },
        dismissButton = { TextButton(onClose) { Text(stringResource(R.string.cancel)) } },
    ) { DatePicker(state) }
}

@Composable
fun Stepper(label: String, text: String, modifier: Modifier = Modifier, onLess: (() -> Unit)?, onMore: (() -> Unit)?) {
    Row(modifier.fillMaxWidth().heightIn(min = 56.dp).padding(start = 4.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = Type.strong)
        RoundButton(Icon.Minus, stringResource(R.string.less, label), back = tones.well, enabled = onLess != null) { onLess?.invoke() }
        Text(text, Modifier.widthIn(min = 76.dp), style = Type.strong, textAlign = TextAlign.Center)
        RoundButton(Icon.Plus, stringResource(R.string.more, label), back = tones.well, enabled = onMore != null) { onMore?.invoke() }
    }
}

@Composable
fun Ask(title: String, text: String? = null, yes: String, no: String = stringResource(R.string.cancel), danger: Boolean = false, onClose: () -> Unit, extra: (@Composable () -> Unit)? = null, onYes: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose, containerColor = tones.card,
        title = { Text(title, style = Type.head) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(12.dp)) {
                if (text != null) Text(text, style = Type.body)
                extra?.invoke()
            }
        },
        confirmButton = { TextButton(onYes) { Text(yes, color = if (danger) tones.bad else tones.act, style = Type.strong) } },
        dismissButton = { TextButton(onClose) { Text(no, style = Type.strong) } },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Sheet(onClose: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    ModalBottomSheet(onDismissRequest = onClose, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = tones.card, contentColor = tones.ink) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 20.dp).navigationBarsPadding(),
            Arrangement.spacedBy(10.dp), content = content,
        )
    }
}

/** A page with a back button and a scrolling column. */
@Composable
fun Page(title: String, actions: @Composable RowScope.() -> Unit = {}, bottom: (@Composable () -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val nav = LocalNav.current
    Column(Modifier.fillMaxSize().background(tones.back)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(start = 6.dp, end = 8.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            RoundButton(Icon.Back, stringResource(R.string.back)) { nav.back() }
            Text(title, Modifier.weight(1f).padding(start = 4.dp).semantics { heading() }, style = Type.title, maxLines = 2, overflow = TextOverflow.Ellipsis)
            actions()
        }
        Box(Modifier.weight(1f).fillMaxWidth(), Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = 640.dp).fillMaxWidth().verticalScroll(rememberScrollState()).then(if (bottom == null) Modifier.bottomSafe() else Modifier).padding(PaddingValues(16.dp, 8.dp, 16.dp, 28.dp)),
                Arrangement.spacedBy(12.dp), content = content,
            )
        }
        if (bottom != null) Box(Modifier.fillMaxWidth().background(tones.card).bottomSafe().padding(horizontal = 16.dp, vertical = 10.dp), Alignment.Center) {
            Box(Modifier.widthIn(max = 608.dp).fillMaxWidth()) { bottom() }
        }
    }
}

/** The letter of a shift on its colour. */
@Composable
fun Badge(letter: String, color: Int, modifier: Modifier = Modifier, size: Dp = 40.dp) {
    Box(
        modifier.size(size).clip(RoundedCornerShape(size / 4)).background(Palette.of(color, tones.dark)), Alignment.Center,
    ) { Text(letter, style = if (letter.length > 2) Type.tiny else Type.strong, color = Palette.on(color, tones.dark), maxLines = 1) }
}

@Composable
fun ColorPicks(value: Int, onPick: (Int) -> Unit) {
    val dark = tones.dark
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        (0 until Palette.size).chunked(8).forEach { row ->
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                row.forEach { i ->
                    val chosen = i == value
                    val name = stringResource(R.string.colour, i + 1)
                    Box(
                        Modifier.weight(1f).heightIn(min = 48.dp).clip(CircleShape).clickable(role = Role.RadioButton) { onPick(i) }
                            .semantics { contentDescription = name; selected = chosen },
                        Alignment.Center,
                    ) {
                        Box(
                            Modifier.size(36.dp).clip(CircleShape).background(Palette.of(i, dark)).then(if (chosen) Modifier.border(3.dp, tones.ink, CircleShape) else Modifier),
                            Alignment.Center,
                        ) { if (chosen) Glyph(Icon.Check, 18.dp, Palette.on(i, dark)) }
                    }
                }
            }
        }
    }
}

@Composable
fun Empty(icon: Icon, title: String, text: String, button: String? = null, onClick: () -> Unit = {}) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 36.dp), Arrangement.spacedBy(10.dp), Alignment.CenterHorizontally) {
        Box(Modifier.size(84.dp).clip(RoundedCornerShape(28.dp)).background(tones.well), Alignment.Center) { Glyph(icon, 40.dp, tones.act) }
        Spacer(Modifier.size(4.dp))
        Text(title, style = Type.head, textAlign = TextAlign.Center)
        Text(text, style = Type.body, color = tones.soft, textAlign = TextAlign.Center)
        if (button != null) { Spacer(Modifier.size(4.dp)); BigButton(button, onClick = onClick) }
    }
}
