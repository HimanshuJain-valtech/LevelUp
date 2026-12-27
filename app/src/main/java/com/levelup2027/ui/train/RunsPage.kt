package com.levelup2027.ui.train

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.levelup2027.R
import com.levelup2027.ui.ButtonRow
import com.levelup2027.data.RunLog
import com.levelup2027.domain.DataSource
import com.levelup2027.ui.ConfirmDialog
import com.levelup2027.ui.SectionCard
import com.levelup2027.ui.formatDate

@Composable
fun RunsPage(state: TrainState, viewModel: TrainViewModel) {
    var editing by remember { mutableStateOf<RunLog?>(null) }
    var deleting by remember { mutableStateOf<RunLog?>(null) }

    OutlinedButton(onClick = { editing = newRun(viewModel.newId(), state.today, 3000) }) {
        Text(stringResource(R.string.log_run))
    }
    if (state.runs.isEmpty()) Text(stringResource(R.string.no_runs_logged))
    state.runs.sortedByDescending { it.date }.take(60).forEach { run ->
        SectionCard {
            Text(formatDate(run.date) + " · " + kmText(run.distanceM), style = MaterialTheme.typography.titleMedium)
            run.durationSec?.let { Text(stringResource(R.string.minutes_value, it / 60)) }
            if (run.pain) Text(stringResource(R.string.had_pain))
            if (run.source == DataSource.HEALTH) Text(stringResource(R.string.from_health))
            if (run.note.isNotBlank()) Text(run.note)
            ButtonRow {
                TextButton(onClick = { editing = run }) { Text(stringResource(R.string.edit)) }
                TextButton(onClick = { deleting = run }) { Text(stringResource(R.string.delete)) }
            }
        }
    }

    editing?.let { run ->
        RunDialog(run, onDismiss = { editing = null }) {
            editing = null
            viewModel.saveRun(it)
        }
    }
    deleting?.let { run ->
        ConfirmDialog(
            stringResource(R.string.delete),
            stringResource(R.string.delete_run_message, formatDate(run.date)),
            onDismiss = { deleting = null },
        ) {
            deleting = null
            viewModel.deleteRun(run)
        }
    }
}
