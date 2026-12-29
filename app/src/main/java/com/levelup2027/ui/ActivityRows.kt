package com.levelup2027.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.levelup2027.R
import com.levelup2027.data.RunLog
import com.levelup2027.domain.DataSource
import com.levelup2027.domain.STRAVA_PACKAGE
import com.levelup2027.domain.Workout
import com.levelup2027.domain.WorkoutType
import com.levelup2027.ui.train.kmText
import java.time.Instant
import java.time.ZoneId

/** Activity lines shared by Today and Progress. */

@Composable
internal fun AllowWorkouts(onAllow: () -> Unit) {
    Text(stringResource(R.string.activity_no_permission))
    ButtonRow {
        GameOutlinedButton(onClick = onAllow) { Text(stringResource(R.string.health_allow)) }
    }
}

@Composable
internal fun WorkoutRow(workout: Workout) {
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
internal fun StoredRunRow(run: RunLog) {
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
