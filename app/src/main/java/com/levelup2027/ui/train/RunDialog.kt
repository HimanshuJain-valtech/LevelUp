package com.levelup2027.ui.train

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.levelup2027.R
import com.levelup2027.data.RunLog
import com.levelup2027.ui.ChipRow
import com.levelup2027.ui.DateButton
import com.levelup2027.ui.DecimalEntry
import com.levelup2027.ui.NumberEntry
import com.levelup2027.ui.SwitchRow
import com.levelup2027.ui.TextEntry
import com.levelup2027.ui.parseDecimal
import kotlin.math.roundToInt

fun newRun(id: String, date: Long, distanceM: Int) = RunLog(id = id, date = date, distanceM = distanceM)

@Composable
fun RunDialog(run: RunLog, onDismiss: () -> Unit, onSave: (RunLog) -> Unit) {
    var date by remember { mutableStateOf(run.date) }
    var km by remember { mutableStateOf((run.distanceM / 1000.0).toString()) }
    var minutes by remember { mutableStateOf(run.durationSec?.let { (it / 60).toString() }.orEmpty()) }
    var effort by remember { mutableStateOf(run.effort) }
    var pain by remember { mutableStateOf(run.pain) }
    var note by remember { mutableStateOf(run.note) }

    val distance = parseDecimal(km)?.let { (it * 1000).roundToInt() }
    val valid = distance != null && distance in 1..500_000

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.run)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DateButton(stringResource(R.string.date), date, date) { date = it }
                DecimalEntry(stringResource(R.string.distance_km), km) { km = it }
                NumberEntry(stringResource(R.string.duration_minutes), minutes) { minutes = it }
                Text(stringResource(R.string.effort))
                ChipRow((1..5).map { it to it.toString() }, effort) { effort = if (effort == it) null else it }
                SwitchRow(stringResource(R.string.had_pain), pain) { pain = it }
                TextEntry(stringResource(R.string.note), note) { note = it }
            }
        },
        confirmButton = {
            TextButton(enabled = valid, onClick = {
                val typed = minutes.toIntOrNull()?.coerceAtMost(2880)
                // Keep the seconds of an imported run unless the minutes were changed.
                val duration = run.durationSec?.takeIf { typed == it / 60 } ?: typed?.let { it * 60 }
                onSave(
                    run.copy(
                        date = date,
                        distanceM = distance ?: run.distanceM,
                        durationSec = duration,
                        effort = effort,
                        pain = pain,
                        note = note.trim(),
                    ),
                )
            }) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
