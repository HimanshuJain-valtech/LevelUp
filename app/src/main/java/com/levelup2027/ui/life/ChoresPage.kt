package com.levelup2027.ui.life

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import com.levelup2027.R
import com.levelup2027.data.Chore
import com.levelup2027.domain.ChoreArea
import com.levelup2027.ui.ChipRow
import com.levelup2027.ui.SectionCard
import com.levelup2027.ui.SwitchRow
import com.levelup2027.ui.TextEntry
import java.time.DayOfWeek
import java.time.format.TextStyle

private fun ChoreArea.labelRes(): Int = when (this) {
    ChoreArea.HOME -> R.string.area_home
    ChoreArea.GROOMING -> R.string.area_grooming
}

@Composable
fun ChoresPage(state: LifeState, viewModel: LifeViewModel) {
    var editing by remember { mutableStateOf<Chore?>(null) }
    val locale = LocalLocale.current.platformLocale
    val dayNames = DayOfWeek.values().map { it.getDisplayName(TextStyle.SHORT, locale) }
    val chores = state.data.plan.chores

    ChoresCard(state, viewModel)
    OutlinedButton(onClick = {
        editing = Chore(viewModel.newId(), "", ChoreArea.HOME, 0, sort = chores.size)
    }) { Text(stringResource(R.string.add_chore)) }
    if (chores.isEmpty()) Text(stringResource(R.string.nothing_yet))

    ChoreArea.entries.forEach { area ->
        val rows = chores.filter { it.area == area }
        if (rows.isNotEmpty()) Text(stringResource(area.labelRes()), style = MaterialTheme.typography.titleLarge)
        rows.forEach { chore ->
            SectionCard {
                Text(chore.title, style = MaterialTheme.typography.titleMedium)
                val days = dayNames.filterIndexed { index, _ -> chore.daysMask and (1 shl index) != 0 }
                Text(if (days.isEmpty()) stringResource(R.string.no_days) else days.joinToString(" "))
                if (chore.note.isNotBlank()) Text(chore.note)
                if (!chore.active) Text(stringResource(R.string.switched_off))
                TextButton(onClick = { editing = chore }) { Text(stringResource(R.string.edit)) }
            }
        }
    }

    editing?.let { chore ->
        var title by remember(chore) { mutableStateOf(chore.title) }
        var area by remember(chore) { mutableStateOf(chore.area) }
        var mask by remember(chore) { mutableStateOf(chore.daysMask) }
        var active by remember(chore) { mutableStateOf(chore.active) }
        var note by remember(chore) { mutableStateOf(chore.note) }
        EditDialog(
            title = stringResource(R.string.chore),
            canSave = title.isNotBlank(),
            onDismiss = { editing = null },
            onSave = {
                editing = null
                val saved = chore.copy(
                    title = title.trim(),
                    area = area,
                    daysMask = mask,
                    active = active,
                    note = note.trim(),
                )
                viewModel.planEdit { it.saveChore(saved) }
            },
            onDelete = if (chores.none { it.id == chore.id }) {
                null
            } else {
                {
                    editing = null
                    viewModel.planEdit { it.deleteChore(chore) }
                }
            },
        ) {
            TextEntry(stringResource(R.string.name), title) { title = it }
            ChipRow(ChoreArea.entries.map { it to stringResource(it.labelRes()) }, area) { area = it }
            dayNames.forEachIndexed { index, name ->
                SwitchRow(name, mask and (1 shl index) != 0) { on ->
                    mask = if (on) mask or (1 shl index) else mask and (1 shl index).inv()
                }
            }
            SwitchRow(stringResource(R.string.active), active) { active = it }
            TextEntry(stringResource(R.string.note), note) { note = it }
        }
    }
}
