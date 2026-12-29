package com.levelup2027.ui.progress

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.levelup2027.data.AppContainer
import com.levelup2027.data.RunLog
import com.levelup2027.domain.Bucket
import com.levelup2027.domain.RangeActivity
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

sealed interface RangeRead {
    data object Loading : RangeRead
    data object Unavailable : RangeRead
    data object NoPermission : RangeRead
    data object Failed : RangeRead
    data class Data(
        val activity: RangeActivity,
        val stepsAllowed: Boolean,
        val distanceAllowed: Boolean,
        val workoutsAllowed: Boolean,
    ) : RangeRead
}

data class SyncedState(val range: Bucket?, val read: RangeRead)

class SyncedActivityViewModel(private val container: AppContainer) : ViewModel() {
    private data class Request(val range: Bucket? = null, val count: Int = 0)

    private val reader = container.health.reader
    private val request = MutableStateFlow(Request())

    val permissions: Set<String> = reader.permissions
    val stepsPermission: String = reader.stepsPermission
    val distancePermission: String = reader.distancePermission

    private val current = MutableStateFlow(SyncedState(null, RangeRead.Loading))
    val state: StateFlow<SyncedState> = current.asStateFlow()

    /** Stored runs, hidden ones included. */
    val runs: StateFlow<List<RunLog>> = container.db.trainDao().runLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch {
            // A finished sync changes the stored time, which reads the period again.
            val synced = container.settings.flow.map { it.lastHealthSyncAt }.distinctUntilChanged()
            combine(request, synced) { asked, _ -> asked }.collectLatest { asked ->
                val range = asked.range ?: return@collectLatest
                if (current.value.range != range) current.value = SyncedState(range, RangeRead.Loading)
                current.value = SyncedState(range, read(range))
            }
        }
    }

    fun show(range: Bucket) {
        request.update { it.copy(range = range) }
    }

    fun reload() {
        request.update { it.copy(count = it.count + 1) }
    }

    /** Imports first, then reads the period again. */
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

    private suspend fun read(range: Bucket): RangeRead = try {
        if (!reader.isAvailable()) {
            RangeRead.Unavailable
        } else {
            val granted = reader.granted()
            val steps = reader.stepsPermission in granted
            val distance = reader.distancePermission in granted
            val workouts = reader.workoutPermission in granted
            if (!steps && !distance && !workouts) {
                RangeRead.NoPermission
            } else {
                RangeRead.Data(reader.readRange(range.from, range.to, granted), steps, distance, workouts)
            }
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        // The provider can fail in several ways; stored entries are still shown.
        RangeRead.Failed
    }
}
