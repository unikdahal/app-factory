package dev.factory.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import dev.factory.core.AgeBand
import dev.factory.core.ParentalQuestion
import dev.factory.core.ageBand
import java.time.LocalDate

/**
 * The neutral age question that Google's Families policy asks for.
 * Keep it neutral: nothing filled in, and no word about what an age changes in the app.
 * https://support.google.com/googleplay/android-developer/answer/9285070
 */
@Composable
fun AgeScreen(header: @Composable () -> Unit = {}, onAnswer: (AgeBand) -> Unit) {
    var day by rememberSaveable { mutableStateOf("") }
    var month by rememberSaveable { mutableStateOf("") }
    var year by rememberSaveable { mutableStateOf("") }
    var wrong by rememberSaveable { mutableStateOf(false) }
    Surface(Modifier.fillMaxSize()) {
        Box(Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()), Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = 480.dp).fillMaxWidth().padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                header()
                Text(
                    stringResource(R.string.factory_age_title),
                    Modifier.semantics { heading() },
                    style = MaterialTheme.typography.headlineMedium,
                )
                Text(stringResource(R.string.factory_age_why))
                NumberField(day, stringResource(R.string.factory_age_day), 2) { day = it }
                NumberField(month, stringResource(R.string.factory_age_month), 2) { month = it }
                NumberField(year, stringResource(R.string.factory_age_year), 4, last = true) { year = it }
                if (wrong) Problem(stringResource(R.string.factory_age_wrong))
                Button(
                    onClick = {
                        val band = ageBand(day.toIntOrNull(), month.toIntOrNull(), year.toIntOrNull(), LocalDate.now())
                        if (band == null) wrong = true else onAnswer(band)
                    },
                    enabled = day.isNotEmpty() && month.isNotEmpty() && year.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                ) { Text(stringResource(R.string.factory_continue)) }
            }
        }
    }
}

/** Ask a grown-up before anything that leaves the app: a link, a share sheet, a settings page. */
@Composable
fun ParentalGate(onPassed: () -> Unit, onDismiss: () -> Unit) {
    var question by remember { mutableStateOf(ParentalQuestion.next()) }
    var answer by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.factory_gate_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.factory_gate_question, question.left, question.right))
                NumberField(answer, stringResource(R.string.factory_gate_answer), 4, last = true) { answer = it }
                if (wrong) Problem(stringResource(R.string.factory_gate_wrong))
            }
        },
        confirmButton = {
            TextButton(
                enabled = answer.isNotEmpty(),
                onClick = {
                    if (question.accepts(answer)) {
                        onPassed()
                    } else {
                        wrong = true
                        answer = ""
                        question = ParentalQuestion.next()
                    }
                },
            ) { Text(stringResource(R.string.factory_continue)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.factory_gate_close)) } },
    )
}

@Composable
private fun NumberField(value: String, label: String, digits: Int, last: Boolean = false, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = { typed -> onChange(typed.filter { it in '0'..'9' }.take(digits)) },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Number,
            imeAction = if (last) ImeAction.Done else ImeAction.Next,
        ),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun Problem(text: String) {
    Text(
        text,
        Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        color = MaterialTheme.colorScheme.error,
    )
}
