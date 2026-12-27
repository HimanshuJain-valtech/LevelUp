package com.levelup2027.ui.train

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.unit.dp
import com.levelup2027.R
import com.levelup2027.data.Event
import com.levelup2027.data.TrainingBlock
import com.levelup2027.domain.EventType
import com.levelup2027.ui.ButtonRow
import com.levelup2027.ui.ConfirmDialog
import com.levelup2027.ui.DateButton
import com.levelup2027.ui.NumberEntry
import com.levelup2027.ui.SectionCard
import com.levelup2027.ui.TextEntry
import com.levelup2027.ui.formatDate

private fun EventType.labelRes(): Int = when (this) {
    EventType.RACE_10K -> R.string.event_10k
    EventType.OBSTACLE -> R.string.event_obstacle
    EventType.OTHER -> R.string.event_other
}

@Composable
fun EventsPage(state: TrainState, viewModel: TrainViewModel) {
    var editing by remember { mutableStateOf<Event?>(null) }
    var editingBlock by remember { mutableStateOf<TrainingBlock?>(null) }
    /** A saved event waiting for the "move the plan" answer. */
    var moving by remember { mutableStateOf<Event?>(null) }
    var deleting by remember { mutableStateOf<Event?>(null) }

    OutlinedButton(onClick = {
        editing = Event(viewModel.newId(), "", EventType.OTHER, sort = state.plan.events.size)
    }) { Text(stringResource(R.string.add_event)) }

    state.plan.events.forEach { event ->
        val blocks = state.plan.trainingBlocks.filter { it.eventId == event.id }.sortedByDescending { it.startWeeksBefore }
        SectionCard {
            Text(event.name, style = MaterialTheme.typography.titleMedium)
            val date = event.date
            Text(if (date == null) stringResource(R.string.no_event_date) else formatDate(date))
            if (event.goal.isNotBlank()) Text(stringResource(R.string.goal_line, event.goal))
            if (event.result.isNotBlank()) Text(stringResource(R.string.result_line, event.result))
            ButtonRow {
                TextButton(onClick = { editing = event }) { Text(stringResource(R.string.edit)) }
                TextButton(onClick = { deleting = event }) { Text(stringResource(R.string.delete_event)) }
            }

            blocks.forEach { block ->
                Text(
                    stringResource(R.string.block_weeks, block.name, block.startWeeksBefore, block.endWeeksBefore),
                    style = MaterialTheme.typography.titleSmall,
                )
                if (block.focus.isNotBlank()) Text(block.focus)
                if (date != null) {
                    Text(
                        stringResource(
                            R.string.block_dates,
                            formatDate(date - block.startWeeksBefore * 7L),
                            formatDate(date - block.endWeeksBefore * 7L),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                ButtonRow {
                    TextButton(onClick = { editingBlock = block }) { Text(stringResource(R.string.edit)) }
                    TextButton(onClick = { viewModel.deleteBlock(block) }) { Text(stringResource(R.string.delete)) }
                }
            }
            if (event.type == EventType.OBSTACLE) {
                TextButton(onClick = {
                    editingBlock = TrainingBlock(viewModel.newId(), event.id, "", "", 4, 0, blocks.size)
                }) { Text(stringResource(R.string.add_training_block)) }
            }
        }
    }

    deleting?.let { event ->
        ConfirmDialog(
            title = stringResource(R.string.delete_event),
            message = stringResource(R.string.delete_event_message, event.name),
            onDismiss = { deleting = null },
        ) {
            deleting = null
            viewModel.deleteEvent(event)
        }
    }

    editing?.let { event ->
        EventDialog(event, state.today, onDismiss = { editing = null }) { saved ->
            editing = null
            val old = state.plan.events.firstOrNull { it.id == saved.id }
            val hasPlan = state.plan.sessions.any { it.eventId == saved.id }
            if (hasPlan && old?.date != null && saved.date != null && old.date != saved.date) {
                moving = saved
            } else {
                viewModel.saveEvent(saved, false)
            }
        }
    }

    moving?.let { event ->
        val short = (event.date ?: state.today) - state.today < 28
        AlertDialog(
            onDismissRequest = { moving = null },
            title = { Text(stringResource(R.string.move_plan_title)) },
            text = {
                val message = stringResource(R.string.move_plan_message)
                Text(if (short) message + " " + stringResource(R.string.move_plan_short) else message)
            },
            confirmButton = {
                TextButton(onClick = {
                    moving = null
                    viewModel.saveEvent(event, true)
                }) { Text(stringResource(R.string.apply)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    moving = null
                    viewModel.saveEvent(event, false)
                }) { Text(stringResource(R.string.leave_plan)) }
            },
        )
    }

    editingBlock?.let { block ->
        BlockDialog(block, onDismiss = { editingBlock = null }) {
            editingBlock = null
            viewModel.saveBlock(it)
        }
    }
}

@Composable
private fun EventDialog(event: Event, today: Long, onDismiss: () -> Unit, onSave: (Event) -> Unit) {
    var name by remember { mutableStateOf(event.name) }
    var date by remember { mutableStateOf(event.date) }
    var goal by remember { mutableStateOf(event.goal) }
    var result by remember { mutableStateOf(event.result) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(event.type.labelRes())) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TextEntry(stringResource(R.string.name), name) { name = it }
                DateButton(stringResource(R.string.date), date, today) { date = it }
                if (date != null) {
                    TextButton(onClick = { date = null }) { Text(stringResource(R.string.clear)) }
                }
                TextEntry(stringResource(R.string.goal), goal) { goal = it }
                TextEntry(stringResource(R.string.result), result) { result = it }
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank(), onClick = {
                onSave(event.copy(name = name.trim(), date = date, goal = goal.trim(), result = result.trim()))
            }) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun BlockDialog(block: TrainingBlock, onDismiss: () -> Unit, onSave: (TrainingBlock) -> Unit) {
    var name by remember { mutableStateOf(block.name) }
    var focus by remember { mutableStateOf(block.focus) }
    var start by remember { mutableStateOf(block.startWeeksBefore.toString()) }
    var end by remember { mutableStateOf(block.endWeeksBefore.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.training_block)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TextEntry(stringResource(R.string.name), name) { name = it }
                TextEntry(stringResource(R.string.focus), focus) { focus = it }
                NumberEntry(stringResource(R.string.starts_weeks_before), start) { start = it }
                NumberEntry(stringResource(R.string.ends_weeks_before), end) { end = it }
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank(), onClick = {
                val from = (start.toIntOrNull() ?: 0).coerceIn(0, 104)
                val to = (end.toIntOrNull() ?: 0).coerceIn(0, from)
                onSave(block.copy(name = name.trim(), focus = focus.trim(), startWeeksBefore = from, endWeeksBefore = to))
            }) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
