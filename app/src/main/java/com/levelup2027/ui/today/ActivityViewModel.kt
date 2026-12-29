package com.levelup2027.ui.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.levelup2027.data.AppContainer
import com.levelup2027.data.BodyMetric
import com.levelup2027.data.RunLog
import com.levelup2027.domain.DayActivity
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface ActivityRead {
    data object Loading : ActivityRead
    data object Unavailable : ActivityRead
    data object NoPermission : ActivityRead
    data object Failed : ActivityRead
    data class Data(
        val activity: DayActivity,
        val stepsAllowed: Boolean,
        val workoutsAllowed: Boolean,
    ) : ActivityRead
}

data class ActivityState(val date: Long?, val read: ActivityRead)

/** Runs and weights already stored by the app. */
data class StoredActivity(val runs: List<RunLog>, val weights: List<BodyMetric>)

class ActivityViewModel(private val container: AppContainer) : ViewModel() {
    private data class Request(val date: Long? = null, val count: Int = 0)

    private val reader = container.health.reader
    private val request = MutableStateFlow(Request())

    val permissions: Set<String> = reader.permissions
    val stepsPermission: String = reader.stepsPermission

    private val current = MutableStateFlow(ActivityState(null, ActivityRead.Loading))
    val state: StateFlow<ActivityState> = current.asStateFlow()

    val stored: StateFlow<StoredActivity> = combine(
        container.db.trainDao().runLogs(),
        container.db.lifeDao().bodyMetrics(),
    ) { runs, weights -> StoredActivity(runs, weights) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StoredActivity(emptyList(), emptyList()))

    init {
        viewModelScope.launch {
            // A finished sync changes the stored time, which reads the day again.
            val synced = container.settings.flow.map { it.lastHealthSyncAt }.distinctUntilChanged()
            combine(request, synced) { asked, _ -> asked }.collectLatest { asked ->
                val date = asked.date ?: return@collectLatest
                if (current.value.date != date) current.value = ActivityState(date, ActivityRead.Loading)
                current.value = ActivityState(date, read(date))
            }
        }
    }

    fun show(date: Long) {
        request.update { it.copy(date = date) }
    }

    fun reload() {
        request.update { it.copy(count = it.count + 1) }
    }

    /** Imports first, then reads the day again. */
    fun refresh() {
        viewModelScope.launch {
            container.health.sync()
            reload()
        }
    }

    fun onPermissionResult() {
        reload()
        container.health.syncInBackground()
    }

    private suspend fun read(date: Long): ActivityRead = try {
        if (!reader.isAvailable()) {
            ActivityRead.Unavailable
        } else {
            val granted = reader.granted()
            val steps = reader.stepsPermission in granted
            val workouts = reader.workoutPermission in granted
            if (!steps && !workouts) {
                ActivityRead.NoPermission
            } else {
                ActivityRead.Data(reader.readDay(date, granted), steps, workouts)
            }
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        // The provider can fail in several ways; stored entries are still shown.
        ActivityRead.Failed
    }
}
