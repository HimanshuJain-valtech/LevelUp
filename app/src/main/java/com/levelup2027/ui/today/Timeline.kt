package com.levelup2027.ui.today

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.levelup2027.R
import com.levelup2027.domain.BlockKind
import com.levelup2027.domain.PlanWarning
import com.levelup2027.domain.PlannedBlock
import com.levelup2027.ui.RewardYellow
import com.levelup2027.ui.SectionCard
import com.levelup2027.ui.formatTime
import com.levelup2027.ui.labelRes

/** The done control of a plan row on [date]. */
class TickControl(val date: Long, val done: Boolean, val enabled: Boolean, val onTap: () -> Unit)

@Composable
fun BlockRow(block: PlannedBlock, editable: Boolean, tick: TickControl? = null, onEdit: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    // The kind is also written out, so the dot colour is only a hint.
    val dot = when (block.fields.kind) {
        BlockKind.NORMAL -> colors.primary
        BlockKind.COMMUTE -> colors.tertiary
        BlockKind.WORK -> colors.outline
        BlockKind.FREE -> RewardYellow
    }
    val done = tick?.done == true
    if (tick != null) {
        // A new tick (not a change of day) gets a light buzz, like the habit tiles.
        var seen by remember(tick.date) { mutableStateOf(tick.done) }
        val haptics = LocalHapticFeedback.current
        LaunchedEffect(tick.date, tick.done) {
            if (tick.done && !seen) haptics.performHapticFeedback(HapticFeedbackType.Confirm)
            seen = tick.done
        }
    }
    SectionCard(container = if (done) colors.surfaceVariant else colors.surface) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (tick != null) {
                val label = stringResource(R.string.block_done_label, block.fields.title)
                Checkbox(
                    checked = tick.done,
                    onCheckedChange = { tick.onTap() },
                    enabled = tick.enabled,
                    modifier = Modifier.semantics { contentDescription = label },
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Surface(
                    shape = CircleShape,
                    color = if (done) colors.surface else colors.primaryContainer,
                    contentColor = if (done) colors.onSurface else colors.onPrimaryContainer,
                ) {
                    Text(
                        formatTime(block.fields.startMin) + " – " + formatTime(block.fields.endMin),
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(dot))
                    Text(block.fields.title, style = MaterialTheme.typography.titleMedium)
                }
                Text(stringResource(block.fields.kind.labelRes()), style = MaterialTheme.typography.bodySmall)
            }
            if (editable) {
                TextButton(onClick = onEdit) { Text(stringResource(R.string.edit)) }
            }
        }
    }
}

@Composable
fun WarningText(warning: PlanWarning) {
    val text = when (warning) {
        is PlanWarning.Overlap -> stringResource(R.string.warn_overlap, warning.first, warning.second)
        is PlanWarning.BadDuration -> stringResource(R.string.warn_duration, warning.title)
        is PlanWarning.ShortSleep ->
            stringResource(R.string.warn_sleep, warning.minutes / 60, warning.minutes % 60)
    }
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary)
}
