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
import com.levelup2027.data.VisionItem
import com.levelup2027.domain.RoadmapArea
import com.levelup2027.ui.DropdownPicker
import com.levelup2027.ui.SectionCard
import com.levelup2027.ui.TextEntry
import com.levelup2027.ui.life.EditDialog
import com.levelup2027.ui.life.LifeState
import com.levelup2027.ui.life.LifeViewModel

@Composable
fun VisionPage(state: LifeState, viewModel: LifeViewModel) {
    var editing by remember { mutableStateOf<VisionItem?>(null) }
    val items = state.data.plan.visionItems

    OutlinedButton(onClick = {
        editing = VisionItem(viewModel.newId(), RoadmapArea.PERSONAL, "", "", items.size)
    }) { Text(stringResource(R.string.add_vision)) }
    if (items.isEmpty()) Text(stringResource(R.string.nothing_yet))

    items.sortedBy { it.sort }.forEach { item ->
        SectionCard {
            if (item.emoji.isNotBlank()) Text(item.emoji, style = MaterialTheme.typography.displaySmall)
            Text(item.text, style = MaterialTheme.typography.titleMedium)
            Text(stringResource(item.area.labelRes()))
            TextButton(onClick = { editing = item }) { Text(stringResource(R.string.edit)) }
        }
    }

    editing?.let { item ->
        var emoji by remember(item) { mutableStateOf(item.emoji) }
        var text by remember(item) { mutableStateOf(item.text) }
        var area by remember(item) { mutableStateOf(item.area) }
        EditDialog(
            title = stringResource(R.string.vision_board),
            canSave = text.isNotBlank(),
            onDismiss = { editing = null },
            onSave = {
                editing = null
                val saved = item.copy(emoji = emoji.trim(), text = text.trim(), area = area)
                viewModel.planEdit { it.saveVision(saved) }
            },
            onDelete = if (items.none { it.id == item.id }) {
                null
            } else {
                {
                    editing = null
                    viewModel.planEdit { it.deleteVision(item) }
                }
            },
        ) {
            TextEntry(stringResource(R.string.emoji), emoji) { emoji = it.take(8) }
            TextEntry(stringResource(R.string.block_title), text) { text = it }
            val areas = RoadmapArea.entries.map { it to stringResource(it.labelRes()) }
            DropdownPicker(stringResource(area.labelRes()), areas) { area = it }
        }
    }
}
