package com.levelup2027.ui.more

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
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
import com.levelup2027.data.Habit
import com.levelup2027.domain.Category
import com.levelup2027.domain.HabitIds
import com.levelup2027.domain.HabitStatus
import com.levelup2027.ui.ConfirmDialog
import com.levelup2027.ui.DropdownPicker
import com.levelup2027.ui.GameButton
import com.levelup2027.ui.GameOutlinedButton
import com.levelup2027.ui.NumberEntry
import com.levelup2027.ui.SectionCard
import com.levelup2027.ui.SwitchRow
import com.levelup2027.ui.TextEntry
import com.levelup2027.ui.formatDate

private fun Category.labelRes(): Int = when (this) {
    Category.FITNESS -> R.string.category_fitness
    Category.MIND -> R.string.category_mind
    Category.CAREER -> R.string.category_career
    Category.LIFE -> R.string.category_life
}

private fun HabitStatus.labelRes(): Int = when (this) {
    HabitStatus.ACTIVE -> R.string.status_active
    HabitStatus.LATER -> R.string.status_later
    HabitStatus.PAUSED -> R.string.status_paused
    HabitStatus.ARCHIVED -> R.string.archived
}

private val NewHabit = Habit(
    id = "",
    name = "",
    category = Category.LIFE,
    minText = "",
    normalText = "",
    bonusText = "",
    xpNormal = 10,
    targetPerWeek = 3,
    status = HabitStatus.ACTIVE,
)

@Composable
fun HabitsPage(state: MoreState, viewModel: MoreViewModel) {
    var editing by remember { mutableStateOf<Habit?>(null) }
    var resetting by remember { mutableStateOf<Habit?>(null) }
    // Archived habits go last so reordering only moves the others.
    val habits = state.plan.habits.sortedBy { it.status == HabitStatus.ARCHIVED }

    GameButton(onClick = { editing = NewHabit }) { Text(stringResource(R.string.new_habit)) }
    habits.forEach { habit ->
        val up = stringResource(R.string.move_up, habit.name)
        val down = stringResource(R.string.move_down, habit.name)
        SectionCard {
            Text(habit.name, style = MaterialTheme.typography.titleMedium)
            Text(stringResource(habit.status.labelRes()) + " · " + stringResource(R.string.xp_value, habit.xpNormal))
            Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                TextButton(onClick = { editing = habit }) { Text(stringResource(R.string.edit)) }
                if (habit.status == HabitStatus.ACTIVE) {
                    TextButton(onClick = { viewModel.setStatus(habit, HabitStatus.PAUSED) }) {
                        Text(stringResource(R.string.pause))
                    }
                } else {
                    TextButton(onClick = { viewModel.setStatus(habit, HabitStatus.ACTIVE) }) {
                        Text(stringResource(R.string.activate))
                    }
                }
                if (habit.status != HabitStatus.ARCHIVED) {
                    TextButton(onClick = { viewModel.setStatus(habit, HabitStatus.ARCHIVED) }) {
                        Text(stringResource(R.string.archive))
                    }
                    TextButton(
                        onClick = { viewModel.moveHabit(habit.id, true) },
                        modifier = Modifier.semantics { contentDescription = up },
                    ) { Text("↑") }
                    TextButton(
                        onClick = { viewModel.moveHabit(habit.id, false) },
                        modifier = Modifier.semantics { contentDescription = down },
                    ) { Text("↓") }
                }
                if (habit.builtIn) {
                    TextButton(onClick = { resetting = habit }) { Text(stringResource(R.string.reset)) }
                }
            }
        }
    }

    editing?.let { habit ->
        HabitDialog(habit, onDismiss = { editing = null }) {
            editing = null
            if (it.id.isEmpty()) viewModel.addHabit(it) else viewModel.saveHabit(it)
        }
    }
    resetting?.let { habit ->
        ConfirmDialog(
            stringResource(R.string.reset),
            stringResource(R.string.reset_message, habit.name),
            onDismiss = { resetting = null },
        ) {
            resetting = null
            viewModel.resetHabit(habit)
        }
    }
}

@Composable
private fun HabitDialog(habit: Habit, onDismiss: () -> Unit, onSave: (Habit) -> Unit) {
    var name by remember { mutableStateOf(habit.name) }
    var category by remember { mutableStateOf(habit.category) }
    var minText by remember { mutableStateOf(habit.minText) }
    var normalText by remember { mutableStateOf(habit.normalText) }
    var bonusText by remember { mutableStateOf(habit.bonusText) }
    var xp by remember { mutableStateOf(habit.xpNormal.toString()) }
    var target by remember { mutableStateOf(habit.targetPerWeek.toString()) }
    var hasBonus by remember { mutableStateOf(habit.hasBonus) }
    var suggestFrom by remember { mutableStateOf(habit.suggestFrom) }
    var pickingDate by remember { mutableStateOf(false) }
    val bonusAllowed = habit.id != HabitIds.SLEEP && habit.id != HabitIds.KRIYA

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.habit)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TextEntry(stringResource(R.string.name), name) { name = it }
                val categories = Category.entries.map { it to stringResource(it.labelRes()) }
                DropdownPicker(stringResource(category.labelRes()), categories) { category = it }
                TextEntry(stringResource(R.string.level_min), minText) { minText = it }
                TextEntry(stringResource(R.string.level_normal), normalText) { normalText = it }
                if (bonusAllowed) {
                    SwitchRow(stringResource(R.string.has_bonus), hasBonus) { hasBonus = it }
                }
                if (bonusAllowed && hasBonus) {
                    TextEntry(stringResource(R.string.level_bonus), bonusText) { bonusText = it }
                }
                NumberEntry(stringResource(R.string.normal_xp), xp) { xp = it }
                NumberEntry(stringResource(R.string.days_target), target) { target = it }
                val from = suggestFrom
                val fromText = if (from == null) stringResource(R.string.not_set) else formatDate(from)
                GameOutlinedButton(onClick = { pickingDate = true }) {
                    Text(stringResource(R.string.suggest_from, fromText))
                }
                if (from != null) {
                    TextButton(onClick = { suggestFrom = null }) { Text(stringResource(R.string.clear)) }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = {
                    onSave(
                        habit.copy(
                            name = name.trim(),
                            category = category,
                            minText = minText.trim(),
                            normalText = normalText.trim(),
                            bonusText = bonusText.trim(),
                            xpNormal = (xp.toIntOrNull() ?: habit.xpNormal).coerceIn(0, 1000),
                            targetPerWeek = (target.toIntOrNull() ?: habit.targetPerWeek).coerceIn(0, 7),
                            hasBonus = bonusAllowed && hasBonus,
                            suggestFrom = suggestFrom,
                            // A new habit with a start date waits to be suggested.
                            status = if (habit.id.isEmpty() && suggestFrom != null) HabitStatus.LATER else habit.status,
                        ),
                    )
                },
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )

    if (pickingDate) {
        SuggestDateDialog(suggestFrom, onDismiss = { pickingDate = false }) {
            pickingDate = false
            suggestFrom = it
        }
    }
}

private const val DAY_MILLIS = 86_400_000L

/** The picker works in UTC milliseconds; the app stores epoch days. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SuggestDateDialog(initial: Long?, onDismiss: () -> Unit, onPick: (Long?) -> Unit) {
    val picker = rememberDatePickerState(initialSelectedDateMillis = initial?.let { it * DAY_MILLIS })
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                onPick(picker.selectedDateMillis?.let { (it / DAY_MILLIS).coerceIn(0L, 100_000L) })
            }) { Text(stringResource(R.string.ok)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    ) {
        DatePicker(state = picker)
    }
}
