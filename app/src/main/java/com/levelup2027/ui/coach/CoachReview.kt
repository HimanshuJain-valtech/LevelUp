package com.levelup2027.ui.coach

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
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
import com.levelup2027.R
import com.levelup2027.domain.CoachApply
import com.levelup2027.domain.CoachItem
import com.levelup2027.domain.CoachRoutine
import com.levelup2027.domain.ExerciseUnit
import com.levelup2027.domain.RoutineValidator
import com.levelup2027.ui.ButtonRow
import com.levelup2027.ui.ChipRow
import com.levelup2027.ui.GameButton
import com.levelup2027.ui.NumberEntry
import com.levelup2027.ui.SectionCard
import com.levelup2027.ui.TextEntry
import com.levelup2027.ui.train.labelRes

private const val NEW = "new"

@Composable
private fun itemLine(name: String, sets: Int, min: Int, max: Int, unit: ExerciseUnit, rest: Int): String =
    name + ": " + stringResource(R.string.item_line, sets, min, max, stringResource(unit.labelRes()), rest)

/** Before and after. All model text is plain text. */
@Composable
fun CoachReview(data: CoachData, draft: CoachRoutine, replacedId: String?, viewModel: CoachViewModel) {
    var editing by remember { mutableStateOf<Int?>(null) }
    val replaced = data.plan.routines.firstOrNull { it.id == replacedId && !it.archived }

    Text(stringResource(R.string.coach_before), style = MaterialTheme.typography.titleLarge)
    SectionCard {
        if (replaced == null) {
            Text(stringResource(R.string.coach_no_routine))
        } else {
            Text(replaced.name, style = MaterialTheme.typography.titleMedium)
            val exercises = data.plan.exercises.associateBy { it.id }
            data.plan.routineItems.filter { it.routineId == replaced.id }.sortedBy { it.sort }.forEach { item ->
                val exercise = exercises[item.exerciseId] ?: return@forEach
                Text(itemLine(exercise.name, item.sets, item.minTarget, item.maxTarget, exercise.unit, item.restSec))
                if (item.loadText.isNotBlank()) Text(item.loadText, style = MaterialTheme.typography.bodySmall)
            }
        }
    }

    Text(stringResource(R.string.coach_after), style = MaterialTheme.typography.titleLarge)
    var name by remember { mutableStateOf(draft.routineName) }
    TextEntry(stringResource(R.string.name), name) {
        name = it
        viewModel.editDraft(draft.copy(routineName = it))
    }
    Text(draft.summary)
    draft.items.forEachIndexed { index, item ->
        SectionCard {
            Text(itemLine(item.exerciseName, item.sets, item.minTarget, item.maxTarget, item.unit, item.restSec))
            if (item.loadText.isNotBlank()) Text(item.loadText)
            if (item.note.isNotBlank()) Text(item.note, style = MaterialTheme.typography.bodySmall)
            ButtonRow {
                TextButton(onClick = { editing = index }) { Text(stringResource(R.string.edit)) }
                TextButton(
                    onClick = { viewModel.editDraft(draft.copy(items = draft.items.filterIndexed { i, _ -> i != index })) },
                ) { Text(stringResource(R.string.delete)) }
            }
        }
    }

    Text(stringResource(R.string.weekdays), style = MaterialTheme.typography.titleMedium)
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        (1..7).forEach { weekday ->
            val selected = weekday in draft.weekdays
            val mark = if (selected) "✓ " else ""
            val label = mark + weekdayName(weekday)
            FilterChip(
                selected = selected,
                onClick = {
                    val days = if (selected) draft.weekdays - weekday else (draft.weekdays + weekday).sorted()
                    viewModel.editDraft(draft.copy(weekdays = days))
                },
                label = { Text(label) },
            )
        }
    }

    val before = CoachApply.weekdaysAfter(data.plan, draft.copy(weekdays = emptyList()), null, data.today, NEW)
    val after = CoachApply.weekdaysAfter(data.plan, draft, replaced?.id, data.today, NEW)
    val names = data.plan.routines.filter { !it.archived }.associate { it.id to it.name }
    val rest = stringResource(R.string.no_routine)
    SectionCard {
        (1..7).forEach { weekday ->
            val old = names[before[weekday]] ?: rest
            val new = if (after[weekday] == NEW) draft.routineName else names[after[weekday]] ?: rest
            Text(stringResource(R.string.coach_day_change, weekdayName(weekday), old, new))
        }
    }

    draft.cautions.forEach { Text("• $it", color = MaterialTheme.colorScheme.tertiary) }

    val runDays = data.plan.sessions
        .filter { it.date >= data.today && it.date < data.today + 7 }
        .map { Math.floorMod(it.date + 3, 7L).toInt() + 1 }
    val trainingDays = after.filterValues { it != null }.keys + runDays
    RoutineValidator.warnings(draft, trainingDays, data.raceDate, data.today).forEach {
        Text(warningText(it), color = MaterialTheme.colorScheme.tertiary)
    }
    val problems = RoutineValidator.problems(draft)
    ProblemList(problems)

    if (replaced != null) Text(stringResource(R.string.coach_apply_hint, replaced.name))
    GameButton(enabled = problems.isEmpty(), onClick = viewModel::apply) { Text(stringResource(R.string.apply)) }
    TextButton(onClick = viewModel::discardDraft) { Text(stringResource(R.string.coach_discard)) }

    editing?.let { index ->
        val item = draft.items.getOrNull(index) ?: return@let
        CoachItemDialog(item, onDismiss = { editing = null }) { changed ->
            editing = null
            viewModel.editDraft(draft.copy(items = draft.items.mapIndexed { i, it -> if (i == index) changed else it }))
        }
    }
}

@Composable
private fun CoachItemDialog(item: CoachItem, onDismiss: () -> Unit, onSave: (CoachItem) -> Unit) {
    var name by remember { mutableStateOf(item.exerciseName) }
    var unit by remember { mutableStateOf(item.unit) }
    var sets by remember { mutableStateOf(item.sets.toString()) }
    var min by remember { mutableStateOf(item.minTarget.toString()) }
    var max by remember { mutableStateOf(item.maxTarget.toString()) }
    var rest by remember { mutableStateOf(item.restSec.toString()) }
    var load by remember { mutableStateOf(item.loadText) }
    var note by remember { mutableStateOf(item.note) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.edit_exercise)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TextEntry(stringResource(R.string.name), name) { name = it }
                ChipRow(ExerciseUnit.entries.map { it to stringResource(it.labelRes()) }, unit) { unit = it }
                NumberEntry(stringResource(R.string.sets), sets) { sets = it }
                NumberEntry(stringResource(R.string.target_min), min) { min = it }
                NumberEntry(stringResource(R.string.target_max), max) { max = it }
                NumberEntry(stringResource(R.string.rest_seconds), rest) { rest = it }
                TextEntry(stringResource(R.string.load_note), load) { load = it }
                TextEntry(stringResource(R.string.note), note) { note = it }
            }
        },
        confirmButton = {
            // Out-of-range values are listed on the review screen and block Apply.
            TextButton(onClick = {
                onSave(
                    CoachItem(
                        exerciseName = name.trim(),
                        unit = unit,
                        sets = sets.toIntOrNull() ?: item.sets,
                        minTarget = min.toIntOrNull() ?: item.minTarget,
                        maxTarget = max.toIntOrNull() ?: item.maxTarget,
                        restSec = rest.toIntOrNull() ?: item.restSec,
                        loadText = load.trim(),
                        note = note.trim(),
                    ),
                )
            }) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
