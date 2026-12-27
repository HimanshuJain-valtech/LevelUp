package com.levelup2027.ui.train

import android.os.SystemClock
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.levelup2027.R
import com.levelup2027.ui.ButtonRow
import com.levelup2027.data.Exercise
import com.levelup2027.data.RoutineItem
import com.levelup2027.data.StrengthSet
import com.levelup2027.domain.Progression
import com.levelup2027.domain.ProgressionStep
import com.levelup2027.ui.DecimalEntry
import com.levelup2027.ui.SectionCard
import com.levelup2027.ui.Stepper
import com.levelup2027.ui.formatDate
import com.levelup2027.ui.parseDecimal
import kotlinx.coroutines.delay

/** Logs today's sets for one routine, prefilled with what was done last time. */
@Composable
fun SessionPage(state: TrainState, viewModel: TrainViewModel, routineId: String) {
    val routine = state.plan.routines.firstOrNull { it.id == routineId } ?: return
    val exercises = state.plan.exercises.associateBy { it.id }
    val today = state.today
    Text(routine.name + " · " + formatDate(today), style = MaterialTheme.typography.titleMedium)

    val monday = today - Math.floorMod(today + 3, 7L)
    val lightYes = "light-yes:$monday"
    val lightNo = "light-no:$monday"
    val dismissed = state.settings.dismissedSuggestions
    val light = lightYes in dismissed
    if (state.settings.progressionSuggestions && !light && lightNo !in dismissed &&
        Progression.isLightWeek(state.sets.minOfOrNull { it.date }, today)
    ) {
        SectionCard {
            Text(stringResource(R.string.light_week))
            ButtonRow {
                Button(onClick = { viewModel.dismiss(lightYes) }) { Text(stringResource(R.string.apply)) }
                TextButton(onClick = { viewModel.dismiss(lightNo) }) { Text(stringResource(R.string.ignore)) }
            }
        }
    }

    RestTimer(viewModel)

    state.plan.routineItems.filter { it.routineId == routineId }.sortedBy { it.sort }.forEach { item ->
        val exercise = exercises[item.exerciseId] ?: return@forEach
        ExerciseCard(state, viewModel, item, exercise, light)
    }
}

@Composable
private fun ExerciseCard(
    state: TrainState,
    viewModel: TrainViewModel,
    item: RoutineItem,
    exercise: Exercise,
    light: Boolean,
) {
    val drafts by viewModel.drafts.collectAsStateWithLifecycle()
    val today = state.today
    val history = state.sets.filter { it.exerciseId == exercise.id }
    val lastDate = history.filter { it.date < today }.maxOfOrNull { it.date }
    val last = history.filter { it.date == lastDate }.sortedBy { it.setIndex }
    val count = if (light) (item.sets - 1).coerceAtLeast(1) else item.sets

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
            style = MaterialTheme.typography.bodySmall,
        )
        if (item.loadText.isNotBlank()) Text(item.loadText, style = MaterialTheme.typography.bodySmall)
        if (last.isNotEmpty()) {
            Text(
                stringResource(R.string.last_time, last.joinToString(", ") { it.value.toString() }),
                style = MaterialTheme.typography.bodySmall,
            )
        }

        val suggestionId = "prog:${item.id}:${exercise.id}:$lastDate"
        val step = if (state.settings.progressionSuggestions && suggestionId !in state.settings.dismissedSuggestions) {
            Progression.suggest(item, state.plan.exercises, history.filter { it.date < today })
        } else {
            null
        }
        if (step != null) {
            val text = when (step) {
                is ProgressionStep.NextExercise -> stringResource(R.string.progress_next, step.exercise.name)
                is ProgressionStep.MoreLoad -> stringResource(R.string.progress_load, step.loadKg.toString())
            }
            Text(text, color = MaterialTheme.colorScheme.tertiary)
            ButtonRow {
                TextButton(onClick = { viewModel.applyProgression(item, step, suggestionId) }) {
                    Text(stringResource(R.string.apply))
                }
                TextButton(onClick = { viewModel.dismiss(suggestionId) }) { Text(stringResource(R.string.ignore)) }
            }
        }

        repeat(count) { index ->
            val id = "$today:${item.routineId}:${item.id}:${exercise.id}:$index"
            val saved = history.firstOrNull { it.id == id }
            val previous = last.getOrNull(index) ?: last.lastOrNull()
            val draft = drafts[id] ?: SetDraft(
                value = saved?.value ?: previous?.value ?: item.minTarget,
                loadText = (saved ?: previous)?.loadKg?.toString().orEmpty(),
            )
            fun set(current: SetDraft) = StrengthSet(
                id = id,
                date = today,
                routineId = item.routineId,
                exerciseId = exercise.id,
                exerciseName = exercise.name,
                unit = exercise.unit,
                setIndex = index,
                value = current.value,
                loadKg = parseDecimal(current.loadText)?.takeIf { it in 0.0..2000.0 },
            )
            fun change(next: SetDraft) {
                viewModel.setDraft(id, next)
                if (saved != null) viewModel.saveSet(set(next), true)
            }

            val label = stringResource(R.string.set_number, index + 1)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(label, modifier = Modifier.weight(1f))
                Stepper(label, draft.value) { change(draft.copy(value = it)) }
                val done = stringResource(R.string.set_done, index + 1, exercise.name)
                Checkbox(
                    checked = saved != null,
                    onCheckedChange = { checked ->
                        viewModel.saveSet(set(draft), checked)
                        if (checked) viewModel.startRest(item.restSec)
                    },
                    modifier = Modifier.semantics { contentDescription = done },
                )
            }
            // One weight field per exercise is enough for dumbbell work; it follows the first set.
            if (index == 0 && exercise.equipment.contains("Dumbbell", ignoreCase = true)) {
                DecimalEntry(stringResource(R.string.load_kg), draft.loadText) { text ->
                    change(draft.copy(loadText = text))
                }
            }
        }
    }
}

@Composable
private fun RestTimer(viewModel: TrainViewModel) {
    val end by viewModel.restEnd.collectAsStateWithLifecycle()
    val until = end ?: return
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(until) {
        do {
            now = SystemClock.elapsedRealtime()
            delay(250)
        } while (now < until)
    }
    val left = ((until - now + 999) / 1000).coerceAtLeast(0)
    SectionCard {
        Text(
            if (left > 0) stringResource(R.string.rest_left, left.toInt()) else stringResource(R.string.rest_over),
            style = MaterialTheme.typography.headlineSmall,
        )
        TextButton(onClick = viewModel::stopRest) { Text(stringResource(R.string.stop_timer)) }
    }
}
