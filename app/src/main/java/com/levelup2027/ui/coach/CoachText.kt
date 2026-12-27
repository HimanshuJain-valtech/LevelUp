package com.levelup2027.ui.coach

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import com.levelup2027.R
import com.levelup2027.ai.CoachError
import com.levelup2027.ai.CoachProviderId
import com.levelup2027.domain.ProblemKind
import com.levelup2027.domain.RoutineProblem
import com.levelup2027.domain.RoutineWarning
import java.time.DayOfWeek
import java.time.format.TextStyle

fun CoachProviderId.labelRes(): Int = when (this) {
    CoachProviderId.CLAUDE -> R.string.coach_claude
    CoachProviderId.OPENAI -> R.string.coach_openai
}

private fun CoachError.textRes(): Int = when (this) {
    CoachError.NO_KEY -> R.string.coach_error_no_key
    CoachError.BAD_KEY -> R.string.coach_error_bad_key
    CoachError.FORBIDDEN -> R.string.coach_error_forbidden
    CoachError.BILLING -> R.string.coach_error_billing
    CoachError.NO_MODEL -> R.string.coach_error_no_model
    CoachError.MODEL_NOT_FOUND -> R.string.coach_error_model
    CoachError.BAD_REQUEST -> R.string.coach_error_bad_request
    CoachError.RATE_LIMIT -> R.string.coach_error_rate_limit
    CoachError.NO_NETWORK -> R.string.coach_error_network
    CoachError.TIMEOUT -> R.string.coach_error_timeout
    CoachError.SERVER -> R.string.coach_error_server
    CoachError.REFUSAL -> R.string.coach_error_refusal
    CoachError.TRUNCATED -> R.string.coach_error_truncated
    CoachError.SCHEMA_FAILED -> R.string.coach_error_schema
    CoachError.BAD_REPLY -> R.string.coach_error_reply
    CoachError.BUSY -> R.string.coach_error_busy
    CoachError.UNKNOWN -> R.string.coach_error_unknown
}

private fun RoutineProblem.textRes(): Int = when (kind) {
    ProblemKind.NAME -> R.string.coach_problem_name
    ProblemKind.ITEM_COUNT -> R.string.coach_problem_count
    ProblemKind.EXERCISE_NAME -> R.string.coach_problem_exercise
    ProblemKind.SETS -> R.string.coach_problem_sets
    ProblemKind.TARGET -> R.string.coach_problem_target
    ProblemKind.REST -> R.string.coach_problem_rest
    ProblemKind.TEXT -> R.string.coach_problem_text
    ProblemKind.WEEKDAYS -> R.string.coach_problem_weekdays
}

@Composable
fun ProblemList(problems: List<RoutineProblem>) {
    problems.forEach { problem ->
        val text = stringResource(problem.textRes())
        val item = problem.item
        Text(
            if (item == null) text else stringResource(R.string.coach_problem_item, item, text),
            color = MaterialTheme.colorScheme.error,
        )
    }
}

/** The error, rejected values and token use of the last request. */
@Composable
fun CoachStatus(ui: CoachUi) {
    ui.error?.let { Text(stringResource(it.textRes()), color = MaterialTheme.colorScheme.error) }
    ProblemList(ui.problems)
    ui.usage?.let {
        Text(
            stringResource(R.string.coach_usage, it.inputTokens, it.outputTokens),
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
fun warningText(warning: RoutineWarning): String = when (warning) {
    is RoutineWarning.HighVolume -> stringResource(R.string.coach_warn_volume, warning.sets)
    RoutineWarning.NoRestDay -> stringResource(R.string.coach_warn_no_rest)
    is RoutineWarning.RaceSoon -> stringResource(R.string.coach_warn_race, warning.days)
}

@Composable
fun weekdayName(weekday: Int): String =
    DayOfWeek.of(weekday).getDisplayName(TextStyle.SHORT, LocalLocale.current.platformLocale)
