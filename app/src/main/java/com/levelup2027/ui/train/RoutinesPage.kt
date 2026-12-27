package com.levelup2027.ui.train

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import com.levelup2027.R
import com.levelup2027.domain.RoutinePlan
import com.levelup2027.ui.DropdownPicker
import com.levelup2027.ui.SectionCard
import com.levelup2027.ui.TextEntry
import java.time.DayOfWeek
import java.time.format.TextStyle

@Composable
fun RoutinesPage(state: TrainState, viewModel: TrainViewModel, open: (TrainPage, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    val active = state.plan.routines.filter { !it.archived }.sortedBy { it.sort }
    val locale = LocalLocale.current.platformLocale
    val none = stringResource(R.string.no_routine)

    SectionCard {
        Text(stringResource(R.string.weekdays), style = MaterialTheme.typography.titleMedium)
        (1..7).forEach { weekday ->
            // The next occurrence of this weekday shows the rule in force now.
            val date = (state.today..state.today + 6).first { Math.floorMod(it + 3, 7L).toInt() + 1 == weekday }
            val current = RoutinePlan.routine(date, state.plan)
            val day = DayOfWeek.of(weekday).getDisplayName(TextStyle.SHORT, locale)
            val options: List<Pair<String?, String>> = listOf(null to none) + active.map { it.id to it.name }
            DropdownPicker(day + ": " + (current?.name ?: none), options) { viewModel.assignDay(weekday, it) }
        }
    }

    active.forEach { routine ->
        SectionCard {
            Text(routine.name, style = MaterialTheme.typography.titleMedium)
            if (routine.note.isNotBlank()) Text(routine.note)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                TextButton(onClick = { open(TrainPage.SESSION, routine.id) }) { Text(stringResource(R.string.start)) }
                TextButton(onClick = { open(TrainPage.ROUTINE, routine.id) }) { Text(stringResource(R.string.edit)) }
                TextButton(onClick = { viewModel.archiveRoutine(routine) }) { Text(stringResource(R.string.archive)) }
            }
        }
    }

    state.plan.routines.filter { it.archived }.forEach { routine ->
        SectionCard {
            Text(routine.name + " · " + stringResource(R.string.archived))
            TextButton(onClick = { viewModel.saveRoutine(routine.copy(archived = false)) }) {
                Text(stringResource(R.string.restore))
            }
        }
    }

    TextEntry(stringResource(R.string.new_routine_name), name) { name = it }
    OutlinedButton(
        enabled = name.isNotBlank(),
        onClick = {
            viewModel.addRoutine(name.trim())
            name = ""
        },
    ) { Text(stringResource(R.string.add_routine)) }
}
