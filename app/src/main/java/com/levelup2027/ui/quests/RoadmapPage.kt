package com.levelup2027.ui.quests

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
import com.levelup2027.data.RoadmapItem
import com.levelup2027.domain.RoadmapArea
import com.levelup2027.ui.DropdownPicker
import com.levelup2027.ui.SectionCard
import com.levelup2027.ui.TextEntry
import com.levelup2027.ui.life.CheckRow
import com.levelup2027.ui.life.EditDialog
import com.levelup2027.ui.life.LifeState
import com.levelup2027.ui.life.LifeViewModel
import com.levelup2027.ui.life.MonthPicker
import com.levelup2027.ui.life.monthLabel
import java.time.LocalDate

fun RoadmapArea.labelRes(): Int = when (this) {
    RoadmapArea.FITNESS -> R.string.category_fitness
    RoadmapArea.CAREER -> R.string.category_career
    RoadmapArea.PERSONAL -> R.string.area_personal
    RoadmapArea.SOCIAL -> R.string.area_social
    RoadmapArea.CHALLENGE -> R.string.challenge
    RoadmapArea.REWARD -> R.string.reward
}

@Composable
fun RoadmapPage(state: LifeState, viewModel: LifeViewModel) {
    var editing by remember { mutableStateOf<RoadmapItem?>(null) }
    val items = state.data.plan.roadmap
    val today = LocalDate.ofEpochDay(state.today)

    OutlinedButton(onClick = {
        editing = RoadmapItem(
            viewModel.newId(),
            today.year * 100 + today.monthValue,
            RoadmapArea.PERSONAL,
            "",
            sort = items.size,
        )
    }) { Text(stringResource(R.string.add_goal)) }
    if (items.isEmpty()) Text(stringResource(R.string.nothing_yet))

    items.groupBy { it.month }.toSortedMap().forEach { (month, rows) ->
        Text(monthLabel(month), style = MaterialTheme.typography.titleLarge)
        SectionCard {
            rows.sortedBy { it.sort }.forEach { item ->
                CheckRow(stringResource(item.area.labelRes()) + ": " + item.text, item.done) { done ->
                    viewModel.planEdit { it.saveRoadmap(item.copy(done = done)) }
                }
                TextButton(onClick = { editing = item }) { Text(stringResource(R.string.edit)) }
            }
        }
    }

    editing?.let { item ->
        var month by remember(item) { mutableStateOf(item.month) }
        var area by remember(item) { mutableStateOf(item.area) }
        var text by remember(item) { mutableStateOf(item.text) }
        EditDialog(
            title = stringResource(R.string.roadmap),
            canSave = text.isNotBlank(),
            onDismiss = { editing = null },
            onSave = {
                editing = null
                val saved = item.copy(month = month, area = area, text = text.trim())
                viewModel.planEdit { it.saveRoadmap(saved) }
            },
            onDelete = if (items.none { it.id == item.id }) {
                null
            } else {
                {
                    editing = null
                    viewModel.planEdit { it.deleteRoadmap(item) }
                }
            },
        ) {
            MonthPicker(month) { picked -> if (picked != null) month = picked }
            val areas = RoadmapArea.entries.map { it to stringResource(it.labelRes()) }
            DropdownPicker(stringResource(area.labelRes()), areas) { area = it }
            TextEntry(stringResource(R.string.goal), text) { text = it }
        }
    }
}
