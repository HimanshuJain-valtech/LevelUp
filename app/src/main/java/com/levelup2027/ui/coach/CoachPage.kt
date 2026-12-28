package com.levelup2027.ui.coach

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.levelup2027.R
import com.levelup2027.ai.KeyInfo
import com.levelup2027.data.AppContainer
import com.levelup2027.ui.DropdownPicker
import com.levelup2027.ui.GameButton
import com.levelup2027.ui.GameOutlinedButton
import com.levelup2027.ui.SwitchRow
import com.levelup2027.ui.TextEntry

/** Ask, compare, edit, apply. */
@Composable
fun CoachPage(container: AppContainer, openSetup: () -> Unit) {
    val viewModel = viewModel { CoachViewModel(container) }
    val loaded by viewModel.data.collectAsStateWithLifecycle()
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val form by viewModel.form.collectAsStateWithLifecycle()
    var preview by remember { mutableStateOf<CoachRequest?>(null) }
    LifecycleResumeEffect(Unit) {
        viewModel.onResume()
        onPauseOrDispose { }
    }
    val data = loaded ?: return

    GameOutlinedButton(onClick = openSetup) { Text(stringResource(R.string.coach_setup)) }

    val draft = ui.draft
    if (draft != null) {
        CoachStatus(ui)
        CoachReview(data, draft, ui.replacedId, viewModel)
        return
    }

    val hasKey = ui.keys[data.provider] is KeyInfo.Saved
    if (!hasKey) Text(stringResource(R.string.coach_error_no_key))

    TextEntry(stringResource(R.string.coach_goal), form.goal ?: data.defaultGoal) { text ->
        viewModel.editForm { it.copy(goal = text.take(500)) }
    }
    TextEntry(stringResource(R.string.equipment), form.equipment ?: data.defaultEquipment) { text ->
        viewModel.editForm { it.copy(equipment = text.take(500)) }
    }
    val routineId = if (form.routineChosen) form.routineId else data.defaultRoutineId
    val routines = data.plan.routines.filter { !it.archived }.sortedBy { it.sort }
    val none = stringResource(R.string.coach_no_routine)
    val options: List<Pair<String?, String>> = listOf(null to none) + routines.map { it.id to it.name }
    val chosen = routines.firstOrNull { it.id == routineId }?.name ?: none
    DropdownPicker(stringResource(R.string.coach_replace, chosen), options) { id ->
        viewModel.editForm { it.copy(routineChosen = true, routineId = id) }
    }
    data.weightKg?.let { weight ->
        SwitchRow(stringResource(R.string.coach_include_weight, weight.toString()), form.includeWeight) { on ->
            viewModel.editForm { it.copy(includeWeight = on) }
        }
    }
    TextEntry(stringResource(R.string.coach_message), form.message) { text ->
        viewModel.editForm { it.copy(message = text.take(2000)) }
    }

    val ready = hasKey && !ui.busy && form.message.isNotBlank()
    GameOutlinedButton(enabled = form.message.isNotBlank(), onClick = { preview = viewModel.buildRequest() }) {
        Text(stringResource(R.string.coach_preview))
    }
    GameButton(
        enabled = ready,
        onClick = {
            val request = viewModel.buildRequest() ?: return@GameButton
            // The first request to a provider goes out only from the preview.
            if (data.provider.name in data.settings.coachPreviewSeen) {
                viewModel.send(request)
            } else {
                preview = request
            }
        },
    ) { Text(stringResource(R.string.coach_send)) }
    if (ui.busy) {
        LinearProgressIndicator()
        Text(stringResource(R.string.coach_waiting))
        TextButton(onClick = viewModel::cancel) { Text(stringResource(R.string.cancel)) }
    }
    CoachStatus(ui)
    Text(stringResource(R.string.coach_billing), style = MaterialTheme.typography.bodySmall)

    preview?.let { request ->
        val provider = stringResource(data.provider.labelRes())
        AlertDialog(
            onDismissRequest = { preview = null },
            title = { Text(stringResource(R.string.coach_preview_title, provider, data.model)) },
            text = {
                Column(
                    modifier = Modifier.heightIn(max = 400.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(stringResource(R.string.coach_preview_instructions), style = MaterialTheme.typography.titleSmall)
                    Text(request.system)
                    Text(stringResource(R.string.coach_preview_data), style = MaterialTheme.typography.titleSmall)
                    Text(request.user)
                    Text(stringResource(R.string.coach_preview_format), style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(
                    enabled = ready,
                    onClick = {
                        preview = null
                        viewModel.send(request)
                    },
                ) { Text(stringResource(R.string.coach_send)) }
            },
            dismissButton = { TextButton(onClick = { preview = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}
