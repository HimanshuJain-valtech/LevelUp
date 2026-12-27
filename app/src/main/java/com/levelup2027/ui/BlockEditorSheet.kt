package com.levelup2027.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ModalBottomSheet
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
import com.levelup2027.data.Habit
import com.levelup2027.domain.BlockFields
import com.levelup2027.domain.BlockKind

fun BlockKind.labelRes(): Int = when (this) {
    BlockKind.NORMAL -> R.string.kind_normal
    BlockKind.COMMUTE -> R.string.kind_commute
    BlockKind.WORK -> R.string.kind_work
    BlockKind.FREE -> R.string.kind_free
}

val NewBlock = BlockFields(startMin = 540, endMin = 570, title = "", kind = BlockKind.NORMAL, habitId = null)

/**
 * [onSaveDay] and [onSkip] are null where only template edits make sense; [onSkip] and
 * [onDelete] are null for a new block.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BlockEditorSheet(
    initial: BlockFields,
    habits: List<Habit>,
    templateName: String,
    onDismiss: () -> Unit,
    onSaveDay: ((BlockFields) -> Unit)?,
    onSaveEvery: ((BlockFields) -> Unit)?,
    onSkip: (() -> Unit)?,
    onDelete: (() -> Unit)?,
) {
    var title by remember { mutableStateOf(initial.title) }
    var start by remember { mutableStateOf(initial.startMin) }
    var end by remember { mutableStateOf(initial.endMin) }
    var kind by remember { mutableStateOf(initial.kind) }
    var habitId by remember { mutableStateOf(initial.habitId) }
    var asking by remember { mutableStateOf(false) }

    fun fields(): BlockFields {
        // An evening block ending in the small hours runs past midnight.
        val endMin = if (end < start && start >= 720 && end <= 720) end + 1440 else end
        return BlockFields(start, endMin, title.trim(), kind, habitId)
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TextEntry(stringResource(R.string.block_title), title) { title = it }
            TimeButton(stringResource(R.string.start), start, start) { start = it }
            TimeButton(stringResource(R.string.end), end % 1440, end % 1440) { end = it }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BlockKind.entries.forEach { option ->
                    val mark = if (kind == option) "✓ " else ""
                    FilterChip(
                        selected = kind == option,
                        onClick = { kind = option },
                        label = { Text(mark + stringResource(option.labelRes())) },
                    )
                }
            }
            val none = stringResource(R.string.no_habit)
            val linked = habits.firstOrNull { it.id == habitId }?.name ?: none
            val options: List<Pair<String?, String>> = listOf(null to none) + habits.map { it.id to it.name }
            DropdownPicker(stringResource(R.string.linked_habit, linked), options) { habitId = it }
            Button(
                enabled = title.isNotBlank(),
                onClick = {
                    when {
                        onSaveDay == null -> onSaveEvery?.invoke(fields())
                        onSaveEvery == null -> onSaveDay(fields())
                        else -> asking = true
                    }
                },
            ) { Text(stringResource(R.string.save)) }
            if (onSkip != null) {
                TextButton(onClick = onSkip) { Text(stringResource(R.string.skip_today)) }
            }
            if (onDelete != null) {
                TextButton(onClick = onDelete) { Text(stringResource(R.string.delete_block, templateName)) }
            }
        }
    }

    if (asking) {
        AlertDialog(
            onDismissRequest = { asking = false },
            title = { Text(stringResource(R.string.apply_to)) },
            confirmButton = {
                TextButton(onClick = {
                    asking = false
                    onSaveEvery?.invoke(fields())
                }) { Text(stringResource(R.string.every_template, templateName)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    asking = false
                    onSaveDay?.invoke(fields())
                }) { Text(stringResource(R.string.just_this_day)) }
            },
        )
    }
}
