package com.levelup2027.ui.today

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.levelup2027.R
import com.levelup2027.ui.ButtonRow
import com.levelup2027.ui.GameButton
import com.levelup2027.ui.LevelHero
import com.levelup2027.ui.SectionCard
import com.levelup2027.ui.StatPill
import com.levelup2027.ui.train.kmText
import com.levelup2027.ui.train.labelRes

@Composable
fun StatPills(state: TodayState) {
    val weeks = state.streak.streakWeeks
    ButtonRow {
        StatPill(
            R.drawable.ic_flame,
            weeks.toString(),
            pluralStringResource(R.plurals.streak_weeks, weeks, weeks),
        )
        StatPill(
            R.drawable.ic_star,
            stringResource(R.string.xp_value, state.dayXp),
            stringResource(R.string.day_xp, state.dayXp, state.cap),
        )
    }
}

@Composable
fun TodayHero(state: TodayState) {
    val streak = state.streak
    LevelHero(state.level) {
        Text(
            stringResource(R.string.week_progress, streak.keptThisWeek, streak.daysNeeded),
            style = MaterialTheme.typography.titleMedium,
        )
        Text(stringResource(R.string.passes_left, streak.passesLeft))
        Text(stringResource(if (streak.weekSucceeded) R.string.week_won else R.string.week_open))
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
                    GameButton(onClick = { onAdd(suggestion) }) { Text(stringResource(R.string.add)) }
                    TextButton(onClick = { onNotNow(suggestion) }) { Text(stringResource(R.string.not_now)) }
                }
            }
        }
    }
}
