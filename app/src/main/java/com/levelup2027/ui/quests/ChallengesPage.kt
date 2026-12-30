package com.levelup2027.ui.quests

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
import com.levelup2027.data.Challenge
import com.levelup2027.domain.ChallengeMetric
import com.levelup2027.domain.ChallengeProgress
import com.levelup2027.domain.ConsistencyStats
import com.levelup2027.domain.FocusGoal
import com.levelup2027.domain.FocusGoals
import com.levelup2027.domain.Period
import com.levelup2027.ui.ButtonRow
import com.levelup2027.ui.ChipRow
import com.levelup2027.ui.DateButton
import com.levelup2027.ui.DropdownPicker
import com.levelup2027.ui.GameButton
import com.levelup2027.ui.NumberEntry
import com.levelup2027.ui.SectionCard
import com.levelup2027.ui.TextEntry
import com.levelup2027.ui.XpBar
import com.levelup2027.ui.formatDate
import com.levelup2027.ui.life.EditDialog
import com.levelup2027.ui.life.LifeState
import com.levelup2027.ui.life.LifeViewModel

private fun ChallengeMetric.labelRes(): Int = when (this) {
    ChallengeMetric.KEPT_DAYS -> R.string.metric_kept_days
    ChallengeMetric.RUN_KM -> R.string.metric_run_km
    ChallengeMetric.STRENGTH_SESSIONS -> R.string.metric_strength
    ChallengeMetric.HABIT_COUNT -> R.string.metric_kriya
    ChallengeMetric.CAREER_MIN -> R.string.metric_career
    ChallengeMetric.BOOKS -> R.string.metric_books
    ChallengeMetric.TRIPS -> R.string.metric_trips
    ChallengeMetric.MANUAL -> R.string.metric_manual
}

@Composable
fun ChallengesPage(state: LifeState, viewModel: LifeViewModel) {
    var editing by remember { mutableStateOf<Challenge?>(null) }
    val challenges = state.data.plan.challenges

    GameButton(onClick = {
        editing = Challenge(
            viewModel.newId(),
            "",
            Period.WEEK,
            ConsistencyStats.periodStart(Period.WEEK, state.today),
            ChallengeMetric.KEPT_DAYS,
            4,
        )
    }) { Text(stringResource(R.string.add_challenge)) }
    if (challenges.isEmpty()) Text(stringResource(R.string.nothing_yet))

    // Running and upcoming first, then finished, then archived.
    challenges
        .sortedWith(
            compareBy(
                { if (it.archived) 2 else if (ChallengeProgress.range(it).to < state.today) 1 else 0 },
                { it.start },
            ),
        )
        .forEach { challenge ->
            val range = ChallengeProgress.range(challenge)
            val value = ChallengeProgress.value(challenge, state.data)
            SectionCard {
                Text(challenge.title, style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.date_range, formatDate(range.from), formatDate(range.to)))
                if (challenge.metric == ChallengeMetric.MANUAL) {
                    Text(stringResource(R.string.manual_note))
                } else {
                    val target = challenge.target.coerceAtLeast(1)
                    XpBar(
                        value.toFloat() / target,
                        stringResource(R.string.challenge_progress, value, challenge.target),
                    )
                    Text(stringResource(R.string.challenge_progress, value, challenge.target))
                    if (value >= challenge.target) {
                        Text(stringResource(R.string.challenge_met))
                    } else if (range.to < state.today) {
                        Text(stringResource(R.string.challenge_over))
                    }
                }
                if (challenge.archived) Text(stringResource(R.string.archived))
                ButtonRow {
                    TextButton(onClick = { editing = challenge }) { Text(stringResource(R.string.edit)) }
                    TextButton(onClick = {
                        viewModel.planEdit { it.saveChallenge(challenge.copy(archived = !challenge.archived)) }
                    }) {
                        Text(stringResource(if (challenge.archived) R.string.restore else R.string.archive))
                    }
                    val offered = FocusGoals.offered(challenge.period, challenges, state.today)
                    if (offered.any { it.id == challenge.id }) {
                        val goal = FocusGoals.goal(state.settings, challenge.period)
                        val highlighted = goal?.challengeId == challenge.id && goal.start == challenge.start
                        TextButton(onClick = {
                            val next = if (highlighted) null else FocusGoal(challenge.start, challenge.id)
                            viewModel.updateSettings { FocusGoals.set(it, challenge.period, next) }
                        }) {
                            Text(
                                stringResource(
                                    if (highlighted) R.string.highlight_remove else R.string.highlight_add,
                                ),
                            )
                        }
                    }
                }
            }
        }

    editing?.let { challenge ->
        var title by remember(challenge) { mutableStateOf(challenge.title) }
        var period by remember(challenge) { mutableStateOf(challenge.period) }
        var start by remember(challenge) { mutableStateOf(challenge.start) }
        var metric by remember(challenge) { mutableStateOf(challenge.metric) }
        var target by remember(challenge) { mutableStateOf(challenge.target.toString()) }
        EditDialog(
            title = stringResource(R.string.challenge),
            canSave = title.isNotBlank(),
            onDismiss = { editing = null },
            onSave = {
                editing = null
                val saved = challenge.copy(
                    title = title.trim(),
                    period = period,
                    start = ConsistencyStats.periodStart(period, start),
                    metric = metric,
                    target = (target.toIntOrNull() ?: challenge.target).coerceIn(1, 1_000_000),
                )
                viewModel.planEdit { it.saveChallenge(saved) }
            },
            onDelete = if (challenges.none { it.id == challenge.id }) {
                null
            } else {
                {
                    editing = null
                    viewModel.planEdit { it.deleteChallenge(challenge) }
                }
            },
        ) {
            TextEntry(stringResource(R.string.block_title), title) { title = it }
            ChipRow(
                listOf(Period.WEEK to stringResource(R.string.week), Period.MONTH to stringResource(R.string.month)),
                period,
            ) { period = it }
            DateButton(stringResource(R.string.start), start, state.today) { start = it.coerceIn(7L, 100_000L) }
            val metrics = ChallengeMetric.entries.map { it to stringResource(it.labelRes()) }
            DropdownPicker(stringResource(metric.labelRes()), metrics) { metric = it }
            NumberEntry(stringResource(R.string.target), target) { target = it }
        }
    }
}
