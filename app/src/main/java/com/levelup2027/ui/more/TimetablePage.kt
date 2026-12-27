package com.levelup2027.ui.more

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import com.levelup2027.R
import com.levelup2027.data.DayTemplate
import com.levelup2027.domain.BlockFields
import com.levelup2027.domain.DayPlanner
import com.levelup2027.domain.HabitStatus
import com.levelup2027.domain.PlannedBlock
import com.levelup2027.domain.VersionedEdit
import com.levelup2027.ui.BlockEditorSheet
import com.levelup2027.ui.ConfirmDialog
import com.levelup2027.ui.DropdownPicker
import com.levelup2027.ui.NewBlock
import com.levelup2027.ui.SectionCard
import com.levelup2027.ui.SwitchRow
import com.levelup2027.ui.TextEntry
import com.levelup2027.ui.today.BlockRow
import java.time.DayOfWeek
import java.time.format.TextStyle

@Composable
fun TimetablePage(state: MoreState, viewModel: MoreViewModel) {
    var editingBlocksOf by rememberSaveable { mutableStateOf<String?>(null) }
    val open = state.plan.templates.firstOrNull { it.id == editingBlocksOf }
    if (open != null) {
        TemplateBlocks(state, open, viewModel) { editingBlocksOf = null }
        return
    }

    var renaming by remember { mutableStateOf<DayTemplate?>(null) }
    var creating by remember { mutableStateOf(false) }
    var resetting by remember { mutableStateOf<DayTemplate?>(null) }
    val active = state.plan.templates.filter { !it.archived }

    SectionCard {
        Text(stringResource(R.string.weekdays), style = MaterialTheme.typography.titleMedium)
        DayOfWeek.values().forEach { day ->
            // Resolved without one-day choices, so this is the weekly pattern.
            val date = state.today + ((day.value - dayOfWeek(state.today) + 7) % 7)
            val id = DayPlanner.templateId(date, state.plan.copy(choices = emptyList()))
            val name = state.plan.templates.firstOrNull { it.id == id }?.name
                ?: stringResource(R.string.no_day_type)
            Text(day.getDisplayName(TextStyle.FULL, LocalLocale.current.platformLocale))
            DropdownPicker(name, active.map { it.id to it.name }) { viewModel.assignWeekday(day.value, it) }
        }
    }

    Text(stringResource(R.string.day_types), style = MaterialTheme.typography.titleLarge)
    state.plan.templates.forEach { template ->
        SectionCard {
            Text(template.name, style = MaterialTheme.typography.titleMedium)
            if (template.archived) {
                Text(stringResource(R.string.archived))
                TextButton(onClick = { viewModel.saveTemplate(template.copy(archived = false)) }) {
                    Text(stringResource(R.string.restore))
                }
            } else {
                val copyName = stringResource(R.string.copy_of, template.name)
                SwitchRow(stringResource(R.string.rest_day), template.restDay) {
                    viewModel.saveTemplate(template.copy(restDay = it))
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    TextButton(onClick = { editingBlocksOf = template.id }) {
                        Text(stringResource(R.string.edit_blocks))
                    }
                    TextButton(onClick = { viewModel.duplicateTemplate(template, copyName) }) {
                        Text(stringResource(R.string.duplicate))
                    }
                    TextButton(onClick = { renaming = template }) { Text(stringResource(R.string.rename)) }
                    TextButton(onClick = { viewModel.archiveTemplate(template) }) {
                        Text(stringResource(R.string.archive))
                    }
                    if (template.builtIn) {
                        TextButton(onClick = { resetting = template }) { Text(stringResource(R.string.reset)) }
                    }
                }
            }
        }
    }
    OutlinedButton(onClick = { creating = true }) { Text(stringResource(R.string.new_day_type)) }

    if (creating) {
        NameDialog("", onDismiss = { creating = false }) {
            creating = false
            viewModel.createTemplate(it)
        }
    }
    renaming?.let { template ->
        NameDialog(template.name, onDismiss = { renaming = null }) {
            renaming = null
            viewModel.saveTemplate(template.copy(name = it))
        }
    }
    resetting?.let { template ->
        ConfirmDialog(
            stringResource(R.string.reset),
            stringResource(R.string.reset_message, template.name),
            onDismiss = { resetting = null },
        ) {
            resetting = null
            viewModel.resetTemplate(template.id)
        }
    }
}

private fun dayOfWeek(epochDay: Long): Int = java.time.LocalDate.ofEpochDay(epochDay).dayOfWeek.value

@Composable
private fun NameDialog(initial: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var name by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.name)) },
        text = { TextEntry(stringResource(R.string.name), name) { name = it } },
        confirmButton = {
            TextButton(enabled = name.isNotBlank(), onClick = { onSave(name.trim()) }) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun TemplateBlocks(state: MoreState, template: DayTemplate, viewModel: MoreViewModel, onDone: () -> Unit) {
    var editing by remember { mutableStateOf<PlannedBlock?>(null) }
    var adding by remember { mutableStateOf(false) }
    val blocks = state.plan.blocks
        .filter { it.templateId == template.id && VersionedEdit.isOpen(it, state.today) }
        .sortedBy { it.startMin }
        .map {
            val fields = BlockFields(it.startMin, it.endMin, it.title, it.kind, it.habitId)
            PlannedBlock(fields, it.lineageId, null, false)
        }

    TextButton(onClick = onDone) { Text(stringResource(R.string.all_day_types)) }
    Text(template.name, style = MaterialTheme.typography.titleLarge)
    Text(stringResource(R.string.from_today_note))
    blocks.forEach { block -> BlockRow(block, editable = true) { editing = block } }
    OutlinedButton(onClick = { adding = true }) { Text(stringResource(R.string.add_block)) }

    val block = editing
    if (block != null || adding) {
        val close = {
            editing = null
            adding = false
        }
        BlockEditorSheet(
            initial = block?.fields ?: NewBlock,
            habits = state.plan.habits.filter { it.status != HabitStatus.ARCHIVED },
            templateName = template.name,
            onDismiss = close,
            onSaveDay = null,
            onSaveEvery = { fields ->
                viewModel.saveBlock(template.id, block, fields)
                close()
            },
            onSkip = null,
            onDelete = if (block == null) {
                null
            } else {
                {
                    viewModel.deleteBlock(template.id, block)
                    close()
                }
            },
        )
    }
}
