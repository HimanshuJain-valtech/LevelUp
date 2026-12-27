package com.levelup2027.ui.train

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.levelup2027.ui.ButtonRow
import com.levelup2027.data.RunSession
import com.levelup2027.domain.EventType
import com.levelup2027.domain.RunType
import com.levelup2027.ui.ChipRow
import com.levelup2027.ui.ConfirmDialog
import com.levelup2027.ui.DateButton
import com.levelup2027.ui.DecimalEntry
import com.levelup2027.ui.SectionCard
import com.levelup2027.ui.TextEntry
import com.levelup2027.ui.formatDate
import com.levelup2027.ui.parseDecimal
import kotlin.math.roundToInt

@Composable
fun RunPlanPage(state: TrainState, viewModel: TrainViewModel) {
    var editing by remember { mutableStateOf<RunSession?>(null) }
    var resetting by remember { mutableStateOf<String?>(null) }
    val race = state.plan.events.firstOrNull { it.type == EventType.RACE_10K }

    Text(stringResource(R.string.run_plan_note))
    OutlinedButton(onClick = {
        editing = RunSession(viewModel.newId(), race?.id, state.today, RunType.EASY, 3000)
    }) { Text(stringResource(R.string.add_run)) }
    if (race != null) {
        TextButton(onClick = { resetting = race.id }) { Text(stringResource(R.string.reset)) }
    }

    state.plan.sessions.sortedBy { it.date }.forEach { session ->
        SectionCard {
            Text(formatDate(session.date), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(session.type.labelRes()) + " · " + kmText(session.distanceM))
            if (session.note.isNotBlank()) Text(session.note)
            val done = state.runs.any { it.date == session.date }
            if (done) {
                Text(stringResource(R.string.status_done))
            } else if (session.date < state.today) {
                Text(stringResource(R.string.status_skipped))
            }
            ButtonRow {
                TextButton(onClick = { editing = session }) { Text(stringResource(R.string.edit)) }
                TextButton(onClick = { viewModel.deleteSession(session) }) { Text(stringResource(R.string.delete)) }
            }
        }
    }

    editing?.let { session ->
        SessionDialog(session, onDismiss = { editing = null }) {
            editing = null
            viewModel.saveSession(it)
        }
    }
    resetting?.let { eventId ->
        ConfirmDialog(
            stringResource(R.string.reset),
            stringResource(R.string.reset_run_plan_message),
            onDismiss = { resetting = null },
        ) {
            resetting = null
            viewModel.resetRunPlan(eventId)
        }
    }
}

@Composable
private fun SessionDialog(session: RunSession, onDismiss: () -> Unit, onSave: (RunSession) -> Unit) {
    var date by remember { mutableStateOf(session.date) }
    var type by remember { mutableStateOf(session.type) }
    var km by remember { mutableStateOf((session.distanceM / 1000.0).toString()) }
    var note by remember { mutableStateOf(session.note) }
    val distance = parseDecimal(km)?.let { (it * 1000).roundToInt() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.planned_run)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DateButton(stringResource(R.string.date), date, date) { date = it }
                ChipRow(RunType.entries.map { it to stringResource(it.labelRes()) }, type) { type = it }
                DecimalEntry(stringResource(R.string.distance_km), km) { km = it }
                TextEntry(stringResource(R.string.note), note) { note = it }
            }
        },
        confirmButton = {
            TextButton(enabled = distance != null && distance in 0..500_000, onClick = {
                onSave(session.copy(date = date, type = type, distanceM = distance ?: 0, note = note.trim()))
            }) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
