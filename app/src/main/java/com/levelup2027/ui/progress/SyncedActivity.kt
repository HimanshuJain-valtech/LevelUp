package com.levelup2027.ui.progress

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.levelup2027.R
import com.levelup2027.data.AppContainer
import com.levelup2027.domain.ActivityStats
import com.levelup2027.domain.Bucket
import com.levelup2027.domain.ConsistencyStats
import com.levelup2027.domain.MetricType
import com.levelup2027.domain.Period
import com.levelup2027.ui.AllowWorkouts
import com.levelup2027.ui.SectionCard
import com.levelup2027.ui.formatDate
import com.levelup2027.ui.formatTime
import com.levelup2027.ui.life.LifeState
import java.time.Instant
import java.time.ZoneId

/** Everything from Health Connect (and so Strava) for the shown week or month. */
@Composable
fun SyncedActivity(container: AppContainer, state: LifeState, period: Period, start: Long) {
    val viewModel = viewModel { SyncedActivityViewModel(container) }
    val loaded by viewModel.state.collectAsStateWithLifecycle()
    val runs by viewModel.runs.collectAsStateWithLifecycle()
    val request = rememberLauncherForActivityResult(PermissionController.createRequestPermissionResultContract()) {
        viewModel.onPermissionResult()
    }
    val range = Bucket(start, ConsistencyStats.periodEnd(period, start))
    LaunchedEffect(range) { viewModel.show(range) }
    LifecycleResumeEffect(Unit) {
        viewModel.reload()
        onPauseOrDispose { }
    }
    var selected by rememberSaveable { mutableStateOf(SyncedType.STEPS) }

    // Never show another period's reading while the new one is on its way.
    val read = if (loaded.range == range) loaded.read else RangeRead.Loading
    val data = read as? RangeRead.Data
    val shown = SyncedPeriod(
        range = range,
        loading = read == RangeRead.Loading,
        steps = data?.activity?.steps.orEmpty(),
        distanceM = data?.activity?.distanceM.orEmpty().mapValues { it.value.toLong() },
        movements = ActivityStats.movements(range, data?.activity?.workouts.orEmpty(), runs, ZoneId.systemDefault()),
        nights = state.data.days.filter { it.date in range && it.bedMin != null && it.wakeMin != null },
        weights = state.data.metrics.filter { !it.hidden && it.type == MetricType.WEIGHT_KG && it.date in range },
    )

    SectionCard {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.synced_title),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
            )
            TextButton(onClick = viewModel::refresh) { Text(stringResource(R.string.activity_refresh)) }
        }
        val syncedAt = state.settings.lastHealthSyncAt
        if (syncedAt == null) {
            Text(stringResource(R.string.synced_never))
        } else {
            val at = Instant.ofEpochMilli(syncedAt).atZone(ZoneId.systemDefault())
            val text = formatDate(at.toLocalDate().toEpochDay()) + ", " + formatTime(at.hour * 60 + at.minute)
            Text(stringResource(R.string.last_sync, text))
        }
        val strava = ActivityStats.stravaCount(shown.movements)
        if (strava > 0) Text(pluralStringResource(R.plurals.synced_strava, strava, strava))

        when (read) {
            RangeRead.Loading -> Text(stringResource(R.string.activity_loading))
            RangeRead.Unavailable -> Text(stringResource(R.string.health_unavailable))
            RangeRead.Failed -> Text(stringResource(R.string.activity_failed))
            RangeRead.NoPermission -> AllowWorkouts { request.launch(viewModel.permissions) }
            is RangeRead.Data -> if (!read.workoutsAllowed) {
                AllowWorkouts { request.launch(viewModel.permissions) }
            }
        }
    }

    SyncedTiles(shown, state.data, selected) { selected = it }

    val blocked = when (selected) {
        SyncedType.STEPS -> read == RangeRead.NoPermission || data?.stepsAllowed == false
        SyncedType.DISTANCE -> read == RangeRead.NoPermission || data?.distanceAllowed == false
        else -> false
    }
    if (blocked) {
        val permission = if (selected == SyncedType.STEPS) {
            viewModel.stepsPermission
        } else {
            viewModel.distancePermission
        }
        SyncedBlocked(selected) { request.launch(setOf(permission)) }
    } else if (!shown.loading || !selected.movement) {
        SyncedDetail(selected, shown, state.data, period)
    }
}
