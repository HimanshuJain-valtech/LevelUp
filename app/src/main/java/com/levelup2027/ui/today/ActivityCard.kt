package com.levelup2027.ui.today

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.levelup2027.R
import com.levelup2027.data.AppContainer
import com.levelup2027.data.RunLog
import com.levelup2027.domain.ActivityMerge
import com.levelup2027.domain.DataSource
import com.levelup2027.domain.HabitIds
import com.levelup2027.domain.HabitStatus
import com.levelup2027.domain.MetricType
import com.levelup2027.domain.SleepXp
import com.levelup2027.domain.Workout
import com.levelup2027.domain.WorkoutType
import com.levelup2027.ui.ButtonRow
import com.levelup2027.ui.GameButton
import com.levelup2027.ui.GameOutlinedButton
import com.levelup2027.ui.SectionCard
import com.levelup2027.ui.XpBar
import com.levelup2027.ui.formatTime
import com.levelup2027.ui.train.kmText
import java.time.Instant
import java.time.ZoneId

/** What was actually done on the shown day, synced or entered by hand. */
@Composable
fun ActivityCard(container: AppContainer, state: TodayState, onCountMove: (HabitRow) -> Unit) {
    val viewModel = viewModel { ActivityViewModel(container) }
    val loaded by viewModel.state.collectAsStateWithLifecycle()
    val stored by viewModel.stored.collectAsStateWithLifecycle()
    val request = rememberLauncherForActivityResult(PermissionController.createRequestPermissionResultContract()) {
        viewModel.onPermissionResult()
    }
    LaunchedEffect(state.date) { viewModel.show(state.date) }
    LifecycleResumeEffect(Unit) {
        viewModel.reload()
        onPauseOrDispose { }
    }

    // Never show another day's reading while the new one is on its way.
    val read = if (loaded.date == state.date) loaded.read else ActivityRead.Loading
    val data = read as? ActivityRead.Data
    val movement = ActivityMerge.day(state.date, data?.activity?.workouts.orEmpty(), stored.runs)
    val steps = data?.activity?.steps
    val bed = state.record?.bedMin
    val wake = state.record?.wakeMin
    val weight = stored.weights.lastOrNull {
        it.date == state.date && it.type == MetricType.WEIGHT_KG && !it.hidden
    }

    SectionCard {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.activity),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
            )
            TextButton(onClick = viewModel::refresh) { Text(stringResource(R.string.activity_refresh)) }
        }

        if (steps != null) Text(stringResource(R.string.activity_steps, steps))
        movement.workouts.forEach { WorkoutRow(it) }
        movement.runs.forEach { StoredRunRow(it) }
        if (bed != null && wake != null) {
            val duration = SleepXp.durationMin(bed, wake)
            Text(stringResource(R.string.slept, duration / 60, duration % 60))
        }
        if (weight != null) Text(stringResource(R.string.activity_weight, "%.1f".format(weight.value)))

        val plannedM = state.runs.sumOf { it.distanceM }
        if (plannedM > 0) {
            val progress = stringResource(
                R.string.activity_run_progress,
                "%.1f".format(movement.runDistanceM / 1000.0),
                "%.1f".format(plannedM / 1000.0),
            )
            XpBar(movement.runDistanceM.toFloat() / plannedM, progress)
            Text(progress)
        }

        when (read) {
            ActivityRead.Loading -> Text(stringResource(R.string.activity_loading))
            ActivityRead.Unavailable -> Text(stringResource(R.string.health_unavailable))
            ActivityRead.Failed -> Text(stringResource(R.string.activity_failed))
            ActivityRead.NoPermission -> AllowWorkouts { request.launch(viewModel.permissions) }
            is ActivityRead.Data -> {
                val nothing = steps == null && movement.workouts.isEmpty() && movement.runs.isEmpty() &&
                    (bed == null || wake == null) && weight == null
                if (nothing) Text(stringResource(R.string.activity_none))
                if (!read.workoutsAllowed) {
                    AllowWorkouts { request.launch(viewModel.permissions) }
                } else if (!read.stepsAllowed) {
                    GameOutlinedButton(onClick = { request.launch(setOf(viewModel.stepsPermission)) }) {
                        Text(stringResource(R.string.activity_allow_steps))
                    }
                }
            }
        }

        val move = state.rows.firstOrNull {
            it.habit.id == HabitIds.MOVE && it.habit.status == HabitStatus.ACTIVE && it.log == null
        }
        if (move != null && movement.workouts.isNotEmpty()) {
            GameButton(onClick = { onCountMove(move) }) { Text(stringResource(R.string.activity_count_move)) }
        }
    }
}

@Composable
private fun AllowWorkouts(onAllow: () -> Unit) {
    Text(stringResource(R.string.activity_no_permission))
    ButtonRow {
        GameOutlinedButton(onClick = onAllow) { Text(stringResource(R.string.health_allow)) }
    }
}

@Composable
private fun WorkoutRow(workout: Workout) {
    val name = workout.title ?: stringResource(workout.type.labelRes())
    val distance = workout.distanceM?.let { kmText(it) }
    val minutes = stringResource(R.string.minutes_value, workout.durationSec / 60)
    val start = Instant.ofEpochMilli(workout.startMs).atZone(ZoneId.systemDefault())
    val time = formatTime(start.hour * 60 + start.minute)
    val via = stringResource(
        if (workout.source == STRAVA_PACKAGE) R.string.via_strava else R.string.via_health_connect,
    )
    ActivityLine(workout.type.icon(), name, listOfNotNull(distance, minutes, time, via).joinToString(" · "))
}

@Composable
private fun StoredRunRow(run: RunLog) {
    val distance = kmText(run.distanceM)
    val minutes = run.durationSec?.let { stringResource(R.string.minutes_value, it / 60) }
    val from = stringResource(
        if (run.source == DataSource.MANUAL) R.string.activity_entered else R.string.via_health_connect,
    )
    ActivityLine(
        R.drawable.ic_run,
        stringResource(R.string.run),
        listOfNotNull(distance, minutes, from).joinToString(" · "),
    )
}

@Composable
private fun ActivityLine(@DrawableRes icon: Int, name: String, detail: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        // The name beside it says the type, so the icon needs no description.
        Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(24.dp))
        Text("$name · $detail", modifier = Modifier.weight(1f))
    }
}

private const val STRAVA_PACKAGE = "com.strava"

private fun WorkoutType.labelRes(): Int = when (this) {
    WorkoutType.RUN -> R.string.run
    WorkoutType.WALK -> R.string.workout_walk
    WorkoutType.RIDE -> R.string.workout_ride
    WorkoutType.STRENGTH -> R.string.strength
    WorkoutType.YOGA -> R.string.workout_yoga
    WorkoutType.OTHER -> R.string.workout_other
}

@DrawableRes
private fun WorkoutType.icon(): Int = when (this) {
    WorkoutType.RUN -> R.drawable.ic_run
    WorkoutType.WALK -> R.drawable.ic_map
    WorkoutType.RIDE -> R.drawable.ic_pin
    WorkoutType.STRENGTH -> R.drawable.ic_dumbbell
    WorkoutType.YOGA -> R.drawable.ic_leaf
    WorkoutType.OTHER -> R.drawable.ic_heart
}
