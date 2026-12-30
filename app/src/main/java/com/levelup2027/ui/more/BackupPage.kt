package com.levelup2027.ui.more

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.levelup2027.R
import com.levelup2027.data.BackupProblem
import com.levelup2027.data.BackupResult
import com.levelup2027.ui.ConfirmDialog
import com.levelup2027.ui.GameButton
import com.levelup2027.ui.GameOutlinedButton
import com.levelup2027.ui.formatDate
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

private fun BackupProblem.labelRes(): Int = when (this) {
    BackupProblem.UNREADABLE -> R.string.problem_unreadable
    BackupProblem.MALFORMED -> R.string.problem_malformed
    BackupProblem.NEWER_VERSION -> R.string.problem_newer
    BackupProblem.BAD_VERSION -> R.string.problem_version
    BackupProblem.DUPLICATE -> R.string.problem_duplicate
    BackupProblem.OUT_OF_RANGE -> R.string.problem_range
    BackupProblem.DANGLING -> R.string.problem_dangling
    BackupProblem.EMPTY -> R.string.problem_empty
}

@Composable
fun BackupPage(state: MoreState, viewModel: MoreViewModel) {
    val preview by viewModel.restorePreview.collectAsStateWithLifecycle()
    val hasSafetyCopy by viewModel.hasSafetyCopy.collectAsStateWithLifecycle()
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) {
        if (it != null) viewModel.exportBackup(it)
    }
    val csv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) {
        if (it != null) viewModel.exportCsv(it)
    }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
        if (it != null) viewModel.readBackup(it)
    }

    Text(stringResource(R.string.not_encrypted))
    val last = state.settings.lastBackupAt
    Text(
        if (last == null) {
            stringResource(R.string.never_backed_up)
        } else {
            val day = Instant.ofEpochMilli(last).atZone(ZoneId.systemDefault()).toLocalDate()
            stringResource(R.string.last_backup, formatDate(day.toEpochDay()))
        },
    )
    GameButton(onClick = { export.launch("levelup-backup-${LocalDate.now()}.json") }) {
        Text(stringResource(R.string.export_backup))
    }
    GameOutlinedButton(onClick = { open.launch(arrayOf("*/*")) }) { Text(stringResource(R.string.restore_backup)) }
    GameOutlinedButton(onClick = { csv.launch("levelup-habits-${LocalDate.now()}.csv") }) {
        Text(stringResource(R.string.export_csv))
    }

    if (hasSafetyCopy) {
        GameOutlinedButton(onClick = viewModel::readSafetyCopy) { Text(stringResource(R.string.before_restore)) }
    }

    ResetCard(viewModel) { export.launch("levelup-backup-${LocalDate.now()}.json") }

    when (val result = preview) {
        null -> Unit
        is BackupResult.Ok -> {
            val data = result.data
            ConfirmDialog(
                stringResource(R.string.restore_backup),
                stringResource(
                    R.string.restore_preview,
                    data.exportedAt.take(10),
                    data.plan.templates.size,
                    data.plan.habits.size,
                    data.logs.size,
                    data.days.size,
                ),
                onDismiss = viewModel::closePreview,
            ) { viewModel.restore(data) }
        }
        is BackupResult.Rejected -> AlertDialog(
            onDismissRequest = viewModel::closePreview,
            title = { Text(stringResource(R.string.cannot_restore)) },
            text = { Text(stringResource(result.problem.labelRes(), result.detail)) },
            confirmButton = {
                TextButton(onClick = viewModel::closePreview) { Text(stringResource(R.string.ok)) }
            },
        )
    }
}
