package com.levelup2027.ui.today

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.levelup2027.R
import com.levelup2027.domain.Level
import com.levelup2027.domain.SleepXp
import com.levelup2027.domain.XpEngine
import com.levelup2027.ui.SectionCard
import com.levelup2027.ui.TimeButton

private fun Level.labelRes(): Int = when (this) {
    Level.MIN -> R.string.level_min
    Level.NORMAL -> R.string.level_normal
    Level.BONUS -> R.string.level_bonus
    Level.REST -> R.string.level_rest
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitCard(row: HabitRow, enabled: Boolean, onTap: (Level) -> Unit) {
    SectionCard {
        Text(row.habit.name, style = MaterialTheme.typography.titleMedium)
        Text(
            stringResource(R.string.min_line, row.habit.minText),
            style = MaterialTheme.typography.bodySmall,
        )
        Text(
            stringResource(R.string.normal_line, row.habit.normalText),
            style = MaterialTheme.typography.bodySmall,
        )
        if (row.habit.hasBonus && row.habit.bonusText.isNotBlank()) {
            Text(
                stringResource(R.string.bonus_line, row.habit.bonusText),
                style = MaterialTheme.typography.bodySmall,
            )
        }
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            row.levels.forEach { level ->
                val selected = row.log?.level == level
                val xp = row.log?.takeIf { selected }?.xp ?: XpEngine.xpFor(level, row.habit.xpNormal)
                val mark = if (selected) "✓ " else ""
                FilterChip(
                    selected = selected,
                    enabled = enabled,
                    onClick = { onTap(level) },
                    label = { Text(mark + stringResource(level.labelRes()) + " +" + xp) },
                )
            }
        }
    }
}

@Composable
fun SleepCard(state: TodayState, onChange: (Int?, Int?) -> Unit) {
    val bed = state.record?.bedMin
    val wake = state.record?.wakeMin
    val enabled = !state.isFuture
    SectionCard {
        Text(
            state.sleepHabit?.name ?: stringResource(R.string.sleep),
            style = MaterialTheme.typography.titleMedium,
        )
        TimeButton(stringResource(R.string.bedtime), bed, 1380, enabled) { onChange(it, wake) }
        TimeButton(stringResource(R.string.wake_time), wake, state.settings.usualWakeMin, enabled) {
            onChange(bed, it)
        }
        if (bed != null && wake != null) {
            val duration = SleepXp.durationMin(bed, wake)
            Text(stringResource(R.string.slept, duration / 60, duration % 60))
            val log = state.sleepLog
            if (log != null) {
                Text(stringResource(R.string.sleep_earned, log.xp))
            } else if (state.sleepHabit != null) {
                Text(stringResource(R.string.sleep_kind))
            }
        }
        if (enabled && (bed != null || wake != null)) {
            TextButton(onClick = { onChange(null, null) }) { Text(stringResource(R.string.clear)) }
        }
    }
}
