package com.levelup2027.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.levelup2027.R

private const val DAY_MS = 86_400_000L

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateButton(label: String, date: Long?, defaultDate: Long, onPick: (Long) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val value = if (date == null) stringResource(R.string.not_set) else formatDate(date)
    OutlinedButton(onClick = { open = true }) { Text("$label: $value") }
    if (open) {
        // The picker works in UTC days, which map directly to epoch days.
        val state = rememberDatePickerState(initialSelectedDateMillis = (date ?: defaultDate) * DAY_MS)
        DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                TextButton(onClick = {
                    open = false
                    state.selectedDateMillis?.let { onPick(it / DAY_MS) }
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = { TextButton(onClick = { open = false }) { Text(stringResource(R.string.cancel)) } },
        ) { DatePicker(state = state) }
    }
}

/** One choice out of a few, as a scrolling row of chips. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> ChipRow(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { (value, text) ->
            val mark = if (value == selected) "✓ " else ""
            FilterChip(selected = value == selected, onClick = { onSelect(value) }, label = { Text(mark + text) })
        }
    }
}

@Composable
fun DecimalEntry(label: String, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = { text -> onChange(text.filter { it.isDigit() || it == '.' || it == ',' }.take(7)) },
        label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}

fun parseDecimal(text: String): Double? = text.replace(',', '.').toDoubleOrNull()

/** Big minus and plus buttons around a number. [what] names it for screen readers. */
@Composable
fun Stepper(what: String, value: Int, step: Int = 1, onChange: (Int) -> Unit) {
    val less = stringResource(R.string.decrease, what)
    val more = stringResource(R.string.increase, what)
    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedButton(
            onClick = { onChange((value - step).coerceAtLeast(0)) },
            modifier = Modifier.semantics { contentDescription = less },
        ) { Text("−") }
        Text(" $value ")
        OutlinedButton(
            onClick = { onChange((value + step).coerceAtMost(10_000)) },
            modifier = Modifier.semantics { contentDescription = more },
        ) { Text("+") }
    }
}
