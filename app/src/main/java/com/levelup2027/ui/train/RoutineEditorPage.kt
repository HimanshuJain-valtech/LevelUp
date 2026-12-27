package com.levelup2027.ui.train

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.levelup2027.R
import com.levelup2027.data.Exercise
import com.levelup2027.data.RoutineItem
import com.levelup2027.domain.ExerciseUnit
import com.levelup2027.domain.Progression
import com.levelup2027.ui.ChipRow
import com.levelup2027.ui.ConfirmDialog
import com.levelup2027.ui.DropdownPicker
import com.levelup2027.ui.NumberEntry
import com.levelup2027.ui.SectionCard
import com.levelup2027.ui.TextEntry

@Composable
fun RoutineEditorPage(state: TrainState, viewModel: TrainViewModel, routineId: String) {
    val routine = state.plan.routines.firstOrNull { it.id == routineId } ?: return
    var name by remember(routine) { mutableStateOf(routine.name) }
    var note by remember(routine) { mutableStateOf(routine.note) }
    var editing by remember { mutableStateOf<RoutineItem?>(null) }
    var creating by remember { mutableStateOf(false) }
    var resetting by remember { mutableStateOf(false) }
    val exercises = state.plan.exercises.associateBy { it.id }

    TextEntry(stringResource(R.string.name), name) { name = it }
    TextEntry(stringResource(R.string.note), note) { note = it }
    OutlinedButton(
        enabled = name.isNotBlank() && (name != routine.name || note != routine.note),
        onClick = { viewModel.saveRoutine(routine.copy(name = name.trim(), note = note.trim())) },
    ) { Text(stringResource(R.string.save)) }

    state.plan.routineItems.filter { it.routineId == routineId }.sortedBy { it.sort }.forEach { item ->
        val exercise = exercises[item.exerciseId] ?: return@forEach
        val up = stringResource(R.string.move_up, exercise.name)
        val down = stringResource(R.string.move_down, exercise.name)
        SectionCard {
            Text(exercise.name, style = MaterialTheme.typography.titleMedium)
            Text(
                stringResource(
                    R.string.item_line,
                    item.sets,
                    item.minTarget,
                    item.maxTarget,
                    stringResource(exercise.unit.labelRes()),
                    item.restSec,
                ),
            )
            if (item.loadText.isNotBlank()) Text(item.loadText)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                TextButton(onClick = { editing = item }) { Text(stringResource(R.string.edit)) }
                TextButton(
                    onClick = { viewModel.moveItem(item, true) },
                    modifier = Modifier.semantics { contentDescription = up },
                ) { Text("↑") }
                TextButton(
                    onClick = { viewModel.moveItem(item, false) },
                    modifier = Modifier.semantics { contentDescription = down },
                ) { Text("↓") }
                TextButton(onClick = { viewModel.deleteItem(item) }) { Text(stringResource(R.string.delete)) }
            }
        }
    }

    val options = state.plan.exercises.filter { !it.archived }.sortedBy { it.name }.map { it to it.name }
    DropdownPicker(stringResource(R.string.add_exercise), options) { exercise ->
        val range = Progression.startRange(exercise.unit)
        viewModel.addItem(
            RoutineItem("", routineId, exercise.id, sets = 3, minTarget = range.first, maxTarget = range.last),
        )
    }
    TextButton(onClick = { creating = true }) { Text(stringResource(R.string.new_exercise)) }
    if (routine.builtIn) {
        TextButton(onClick = { resetting = true }) { Text(stringResource(R.string.reset)) }
    }

    editing?.let { item ->
        ItemDialog(item, onDismiss = { editing = null }) {
            editing = null
            viewModel.saveItem(it)
        }
    }
    if (creating) {
        ExerciseDialog(onDismiss = { creating = false }) {
            creating = false
            viewModel.addExercise(it)
        }
    }
    if (resetting) {
        ConfirmDialog(
            stringResource(R.string.reset),
            stringResource(R.string.reset_routine_message, routine.name),
            onDismiss = { resetting = false },
        ) {
            resetting = false
            viewModel.resetRoutine(routine.id)
        }
    }
}

@Composable
private fun ItemDialog(item: RoutineItem, onDismiss: () -> Unit, onSave: (RoutineItem) -> Unit) {
    var sets by remember { mutableStateOf(item.sets.toString()) }
    var min by remember { mutableStateOf(item.minTarget.toString()) }
    var max by remember { mutableStateOf(item.maxTarget.toString()) }
    var rest by remember { mutableStateOf(item.restSec.toString()) }
    var load by remember { mutableStateOf(item.loadText) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.edit_exercise)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                NumberEntry(stringResource(R.string.sets), sets) { sets = it }
                NumberEntry(stringResource(R.string.target_min), min) { min = it }
                NumberEntry(stringResource(R.string.target_max), max) { max = it }
                NumberEntry(stringResource(R.string.rest_seconds), rest) { rest = it }
                TextEntry(stringResource(R.string.load_note), load) { load = it }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val low = (min.toIntOrNull() ?: item.minTarget).coerceIn(0, 10_000)
                onSave(
                    item.copy(
                        sets = (sets.toIntOrNull() ?: item.sets).coerceIn(1, 20),
                        minTarget = low,
                        maxTarget = (max.toIntOrNull() ?: item.maxTarget).coerceIn(low, 10_000),
                        restSec = (rest.toIntOrNull() ?: item.restSec).coerceIn(0, 3600),
                        loadText = load.trim(),
                    ),
                )
            }) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun ExerciseDialog(onDismiss: () -> Unit, onSave: (Exercise) -> Unit) {
    var name by remember { mutableStateOf("") }
    var equipment by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf(ExerciseUnit.REPS) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.new_exercise)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TextEntry(stringResource(R.string.name), name) { name = it }
                TextEntry(stringResource(R.string.equipment), equipment) { equipment = it }
                ChipRow(ExerciseUnit.entries.map { it to stringResource(it.labelRes()) }, unit) { unit = it }
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank(), onClick = {
                onSave(Exercise(id = "", name = name.trim(), unit = unit, equipment = equipment.trim()))
            }) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
