package com.levelup2027.ui.train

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
import com.levelup2027.data.RunLog
import com.levelup2027.domain.EventType
import com.levelup2027.domain.LoadCheck
import com.levelup2027.domain.LoadWarning
import com.levelup2027.domain.RoutinePlan
import com.levelup2027.ui.ButtonRow
import com.levelup2027.ui.GameButton
import com.levelup2027.ui.GameOutlinedButton
import com.levelup2027.ui.MenuTile
import com.levelup2027.ui.SectionCard
import com.levelup2027.ui.formatDate
import java.time.LocalDate

/** The original strength plan adds a third day after this date. */
private val FRIDAY_FROM = LocalDate.of(2027, 2, 21).toEpochDay()
private const val FRIDAY_SUGGESTION = "add-friday-strength"

@Composable
fun TrainHome(state: TrainState, viewModel: TrainViewModel, open: (TrainPage, String) -> Unit) {
    var logging by remember { mutableStateOf<RunLog?>(null) }
    val today = state.today
    val monday = today - Math.floorMod(today + 3, 7L)
    val race = state.plan.events
        .filter { it.type == EventType.RACE_10K && it.date != null && it.date >= today }
        .minByOrNull { it.date ?: today }

    if (race != null) {
        val date = race.date ?: today
        SectionCard {
            Text(race.name, style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.race_countdown, formatDate(date), (date - today).toInt()))
            if (race.goal.isNotBlank()) Text(race.goal)
        }
    }

    PainCard(state)
    LoadWarnings(state, race?.date)

    Text(stringResource(R.string.this_week), style = MaterialTheme.typography.titleLarge)
    val week = state.plan.sessions.filter { it.date >= monday && it.date < monday + 7 }.sortedBy { it.date }
    if (week.isEmpty()) Text(stringResource(R.string.no_runs_planned))
    week.forEach { session ->
        val done = state.runs.any { it.date == session.date }
        SectionCard {
            Text(
                formatDate(session.date) + " · " + stringResource(session.type.labelRes()) + " · " +
                    kmText(session.distanceM),
            )
            val status = when {
                done -> R.string.status_done
                session.date < today -> R.string.status_skipped
                else -> R.string.status_planned
            }
            Text(stringResource(status), style = MaterialTheme.typography.bodySmall)
            if (!done && session.date <= today) {
                TextButton(onClick = { logging = newRun(viewModel.newId(), session.date, session.distanceM) }) {
                    Text(stringResource(R.string.log_run))
                }
            }
        }
    }
    val logRun = { logging = newRun(viewModel.newId(), today, 3000) }
    // The main action: the strength session if there is one today, else logging a run.
    if (RoutinePlan.routine(today, state.plan) == null) {
        GameButton(onClick = logRun) { Text(stringResource(R.string.log_run)) }
    } else {
        GameOutlinedButton(onClick = logRun) { Text(stringResource(R.string.log_run)) }
    }

    Text(stringResource(R.string.strength), style = MaterialTheme.typography.titleLarge)
    val routine = RoutinePlan.routine(today, state.plan)
    if (routine == null) {
        Text(stringResource(R.string.no_routine_today))
    } else {
        GameButton(onClick = { open(TrainPage.SESSION, routine.id) }) {
            Text(stringResource(R.string.start_session, routine.name))
        }
    }

    val friday = state.plan.routineDays.filter { it.weekday == 5 }
    val mondayRoutine = RoutinePlan.routine(monday, state.plan)
    if (today > FRIDAY_FROM && friday.isEmpty() && mondayRoutine != null &&
        FRIDAY_SUGGESTION !in state.settings.dismissedSuggestions
    ) {
        SectionCard {
            Text(stringResource(R.string.add_friday, mondayRoutine.name))
            ButtonRow {
                GameButton(onClick = { viewModel.assignDay(5, mondayRoutine.id) }) { Text(stringResource(R.string.apply)) }
                TextButton(onClick = { viewModel.dismiss(FRIDAY_SUGGESTION) }) { Text(stringResource(R.string.ignore)) }
            }
        }
    }

    listOf(
        TrainPage.RUN_PLAN,
        TrainPage.RUNS,
        TrainPage.ROUTINES,
        TrainPage.EVENTS,
        TrainPage.BESTS,
        TrainPage.COACH,
    ).forEach {
        MenuTile(it.icon, stringResource(it.title)) { open(it, "") }
    }

    logging?.let { run ->
        RunDialog(run, onDismiss = { logging = null }) {
            logging = null
            viewModel.saveRun(it)
        }
    }
}

@Composable
private fun PainCard(state: TrainState) {
    val latest = state.runs.filter { it.date >= state.today - 14 }.sortedByDescending { it.date }
    if (latest.firstOrNull()?.pain != true) return
    val twice = latest.getOrNull(1)?.pain == true
    SectionCard {
        Text(
            stringResource(if (twice) R.string.pain_twice else R.string.pain_once),
            color = MaterialTheme.colorScheme.tertiary,
        )
    }
}

@Composable
private fun LoadWarnings(state: TrainState, raceDate: Long?) {
    val today = state.today
    val strengthPlanned = (today until today + 21).filter { RoutinePlan.routine(it, state.plan) != null }.toSet()
    val warnings = LoadCheck.check(
        runDone = state.runs.groupBy { it.date }.mapValues { (_, runs) -> runs.sumOf { it.distanceM } },
        planned = state.plan.sessions,
        strengthDone = state.sets.map { it.date }.toSet(),
        strengthPlanned = strengthPlanned,
        raceDate = raceDate,
        today = today,
    )
    warnings.forEach { warning ->
        val text = when (warning) {
            is LoadWarning.WeeklyJump -> stringResource(
                R.string.load_jump,
                formatDate(warning.weekStart),
                kmText(warning.distanceM),
                kmText(warning.previousBestM),
            )
            is LoadWarning.LongRunNearStrength -> stringResource(R.string.load_long_strength, formatDate(warning.date))
            is LoadWarning.NoRestDay -> stringResource(R.string.load_no_rest, formatDate(warning.from))
            is LoadWarning.StrengthBeforeRace -> stringResource(R.string.load_race_strength, warning.days)
        }
        Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary)
    }
}
