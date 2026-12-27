package com.levelup2027.ui.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.levelup2027.R
import com.levelup2027.ui.ButtonRow
import com.levelup2027.ui.SectionCard
import com.levelup2027.ui.train.kmText
import com.levelup2027.ui.train.labelRes

@Composable
fun ProgressCard(state: TodayState) {
    SectionCard {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            val description = stringResource(
                R.string.level_description,
                state.level.level,
                state.level.xpIntoLevel,
                state.level.xpNeededForNext,
            )
            Box(
                modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = description },
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(
                    progress = { state.level.fraction },
                    modifier = Modifier.size(96.dp),
                    strokeWidth = 8.dp,
                )
                Text(stringResource(R.string.level_short, state.level.level))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.day_xp, state.dayXp, state.cap),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(stringResource(R.string.level_progress, state.level.xpIntoLevel, state.level.xpNeededForNext))
            }
        }
        val streak = state.streak
        Text(stringResource(R.string.week_progress, streak.keptThisWeek, streak.daysNeeded))
        Text(stringResource(R.string.streak_weeks, streak.streakWeeks, streak.passesLeft))
        Text(
            stringResource(
                if (streak.weekSucceeded) R.string.week_won else R.string.week_open,
            ),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

/** The run and strength routine planned for the shown date, if any. */
@Composable
fun TrainingCard(state: TodayState) {
    if (state.runs.isEmpty() && state.routineName == null) return
    SectionCard {
        state.runs.forEach { run ->
            Text(
                stringResource(R.string.today_run, stringResource(run.type.labelRes()), kmText(run.distanceM)),
                style = MaterialTheme.typography.titleSmall,
            )
        }
        state.routineName?.let {
            Text(stringResource(R.string.today_strength, it), style = MaterialTheme.typography.titleSmall)
        }
    }
}

@Composable
fun SuggestionCard(suggestion: Suggestion, onAdd: (Suggestion.NewHabit) -> Unit, onNotNow: (Suggestion) -> Unit) {
    SectionCard {
        when (suggestion) {
            is Suggestion.Backup -> {
                Text(stringResource(R.string.backup_due))
                TextButton(onClick = { onNotNow(suggestion) }) { Text(stringResource(R.string.not_now)) }
            }
            is Suggestion.NewHabit -> {
                Text(
                    stringResource(R.string.ready_to_add, suggestion.habit.name),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(suggestion.habit.normalText)
                ButtonRow {
                    Button(onClick = { onAdd(suggestion) }) { Text(stringResource(R.string.add)) }
                    TextButton(onClick = { onNotNow(suggestion) }) { Text(stringResource(R.string.not_now)) }
                }
            }
        }
    }
}
