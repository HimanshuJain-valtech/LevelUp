package com.levelup2027.ui.quests

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.levelup2027.R
import com.levelup2027.data.RoadmapItem
import com.levelup2027.domain.RoadmapArea
import com.levelup2027.ui.DropdownPicker
import com.levelup2027.ui.GameButton
import com.levelup2027.ui.OnReward
import com.levelup2027.ui.RewardYellow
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

    GameButton(onClick = {
        editing = RoadmapItem(
            viewModel.newId(),
            today.year * 100 + today.monthValue,
            RoadmapArea.PERSONAL,
            "",
            sort = items.size,
        )
    }) { Text(stringResource(R.string.add_goal)) }
    if (items.isEmpty()) Text(stringResource(R.string.nothing_yet))

    val months = items.groupBy { it.month }.toSortedMap().toList()
    val thisMonth = today.year * 100 + today.monthValue
    Column {
        months.forEachIndexed { index, (month, rows) ->
            PathStep(month % 100, current = month == thisMonth, last = index == months.lastIndex) {
                Text(monthLabel(month), style = MaterialTheme.typography.titleLarge)
                if (month == thisMonth) {
                    Text(stringResource(R.string.roadmap_now), style = MaterialTheme.typography.labelLarge)
                }
                SectionCard {
                    rows.sortedBy { it.sort }.forEach { item ->
                        CheckRow(stringResource(item.area.labelRes()) + ": " + item.text, item.done) { done ->
                            viewModel.planEdit { it.saveRoadmap(item.copy(done = done)) }
                        }
                        TextButton(onClick = { editing = item }) { Text(stringResource(R.string.edit)) }
                    }
                }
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

/** One stop on the path: a numbered circle and the line down to the next one. */
@Composable
private fun PathStep(number: Int, current: Boolean, last: Boolean, content: @Composable ColumnScope.() -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(if (current) RewardYellow else colors.primary, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    number.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    color = if (current) OnReward else colors.onPrimary,
                )
            }
            if (!last) Box(modifier = Modifier.weight(1f).width(4.dp).background(colors.outline))
        }
        Column(
            modifier = Modifier.weight(1f).padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            content = content,
        )
    }
}
