package com.levelup2027.ui.train

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.levelup2027.R
import com.levelup2027.domain.ExerciseUnit
import com.levelup2027.domain.RunType

fun RunType.labelRes(): Int = when (this) {
    RunType.EASY -> R.string.run_easy
    RunType.LONG -> R.string.run_long
    RunType.RECOVERY -> R.string.run_recovery
    RunType.RACE -> R.string.run_race
    RunType.OTHER -> R.string.run_other
}

fun ExerciseUnit.labelRes(): Int = when (this) {
    ExerciseUnit.REPS -> R.string.unit_reps
    ExerciseUnit.SECONDS -> R.string.unit_seconds
    ExerciseUnit.METERS -> R.string.unit_meters
}

@Composable
fun kmText(meters: Int): String = stringResource(R.string.km_value, "%.1f".format(meters / 1000.0))
