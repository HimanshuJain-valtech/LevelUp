package com.levelup2027.ui.life

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.levelup2027.R
import com.levelup2027.data.Review
import com.levelup2027.domain.HabitStatus
import com.levelup2027.domain.Period
import com.levelup2027.domain.ReviewFacts
import com.levelup2027.ui.TextEntry
import com.levelup2027.ui.formatDate
import com.levelup2027.ui.train.kmText

/** Facts filled in from the logs, then two short questions. */
@Composable
fun ReviewDialog(
    state: LifeState,
    viewModel: LifeViewModel,
    period: Period,
    start: Long,
    onDismiss: () -> Unit,
) {
    val saved = state.data.reviews.firstOrNull { it.period == period && it.start == start }
    var wentWell by remember(period, start) { mutableStateOf(saved?.wentWell.orEmpty()) }
    var change by remember(period, start) { mutableStateOf(saved?.change.orEmpty()) }
    val facts = ReviewFacts.of(state.data, period, start, state.today, state.settings.dailyCap)

    EditDialog(
        title = stringResource(if (period == Period.WEEK) R.string.weekly_review else R.string.monthly_review),
        canSave = true,
        onDismiss = onDismiss,
        onSave = {
            val review = Review(period, start, wentWell.trim(), change.trim(), saved?.note.orEmpty())
            viewModel.write { it.saveReview(review) }
            onDismiss()
        },
    ) {
        Text(stringResource(R.string.from_date, formatDate(start)))
        val consistency = facts.consistency
        Text(
            if (consistency == null) {
                stringResource(R.string.no_logs_here)
            } else {
                stringResource(R.string.kept_of, consistency.kept, consistency.days)
            },
        )
        Text(stringResource(R.string.fact_xp, facts.xp.toInt()))
        Text(stringResource(R.string.fact_runs, facts.runs, kmText(facts.runM)))
        Text(stringResource(R.string.fact_strength, facts.strength))
        Text(stringResource(R.string.fact_career, facts.careerMin / 60, facts.careerMin % 60))
        val sleep = facts.sleepMin
        Text(
            if (sleep == null) {
                stringResource(R.string.fact_sleep_none)
            } else {
                stringResource(R.string.fact_sleep, sleep / 60, sleep % 60)
            },
        )
        Text(stringResource(R.string.fact_books, facts.booksDone))
        Text(stringResource(R.string.fact_chores, facts.choresDone))

        TextEntry(stringResource(R.string.went_well), wentWell) { wentWell = it }
        TextEntry(stringResource(R.string.change_next), change) { change = it }

        Text(stringResource(R.string.pause_habit_title), style = MaterialTheme.typography.titleSmall)
        state.data.plan.habits.filter { it.status == HabitStatus.ACTIVE }.forEach { habit ->
            TextButton(onClick = { viewModel.pauseHabit(habit) }) {
                Text(stringResource(R.string.pause_named, habit.name))
            }
        }
    }
}
