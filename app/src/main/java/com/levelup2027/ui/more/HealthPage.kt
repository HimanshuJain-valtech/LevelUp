package com.levelup2027.ui.more

import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.levelup2027.R
import com.levelup2027.data.AppContainer
import com.levelup2027.data.health.SyncResult
import com.levelup2027.domain.MetricType
import com.levelup2027.ui.GameButton
import com.levelup2027.ui.GameOutlinedButton
import com.levelup2027.ui.MetricSection
import com.levelup2027.ui.SectionCard
import com.levelup2027.ui.formatDate
import java.time.Instant
import java.time.ZoneId

@Composable
fun HealthPage(container: AppContainer, state: MoreState) {
    val viewModel = viewModel { HealthViewModel(container) }
    val access by viewModel.access.collectAsStateWithLifecycle()
    val result by viewModel.lastResult.collectAsStateWithLifecycle()
    val weights by viewModel.weights.collectAsStateWithLifecycle()
    val request = rememberLauncherForActivityResult(PermissionController.createRequestPermissionResultContract()) {
        viewModel.refresh()
        viewModel.sync()
    }
    LifecycleResumeEffect(Unit) {
        viewModel.refresh()
        onPauseOrDispose { }
    }

    Text(stringResource(R.string.health_rationale))
    val current = access
    if (current != null) {
        if (!current.available) {
            Text(stringResource(R.string.health_unavailable))
        } else {
            Text(stringResource(R.string.health_permissions, current.granted, current.wanted))
            GameButton(onClick = { request.launch(viewModel.permissions) }) {
                Text(stringResource(R.string.health_allow))
            }
            GameOutlinedButton(onClick = viewModel::sync, enabled = current.granted > 0) {
                Text(stringResource(R.string.sync_now))
            }
        }
    }
    state.settings.lastHealthSyncAt?.let {
        val day = Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay()
        Text(stringResource(R.string.last_sync, formatDate(day)))
    }
    when (val done = result) {
        null -> Unit
        is SyncResult.Done -> Text(stringResource(R.string.sync_done, done.runs, done.nights, done.weights))
        SyncResult.Unavailable -> Text(stringResource(R.string.health_unavailable))
        SyncResult.NoPermission -> Text(stringResource(R.string.health_no_permission))
        SyncResult.Failed -> Text(stringResource(R.string.sync_failed))
    }

    StravaSection(available = current?.available == true)

    MetricSection(MetricType.WEIGHT_KG, weights, state.today, viewModel::addWeight, viewModel::delete)
}

/** Strava is linked through Health Connect; the app never talks to Strava itself. */
@Composable
private fun StravaSection(available: Boolean) {
    val context = LocalContext.current
    var failed by remember { mutableStateOf(false) }
    SectionCard {
        Text(stringResource(R.string.strava), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.strava_intro))
        Text(stringResource(R.string.strava_steps))
        Text(stringResource(R.string.strava_note), style = MaterialTheme.typography.bodySmall)
        if (available) {
            GameOutlinedButton(onClick = {
                try {
                    context.startActivity(HealthConnectClient.getHealthConnectManageDataIntent(context))
                } catch (e: ActivityNotFoundException) {
                    failed = true
                }
            }) { Text(stringResource(R.string.open_health_connect)) }
        }
        if (failed) Text(stringResource(R.string.open_health_connect_failed))
    }
}
