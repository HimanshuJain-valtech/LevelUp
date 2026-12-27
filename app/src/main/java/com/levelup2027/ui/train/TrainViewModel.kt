package com.levelup2027.ui.train

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.levelup2027.data.AppContainer
import com.levelup2027.data.Event
import com.levelup2027.data.Exercise
import com.levelup2027.data.PlanData
import com.levelup2027.data.Routine
import com.levelup2027.data.RoutineItem
import com.levelup2027.data.RunLog
import com.levelup2027.data.RunSession
import com.levelup2027.data.StrengthSet
import com.levelup2027.data.TrainingBlock
import com.levelup2027.domain.AppDay
import com.levelup2027.domain.AppSettings
import com.levelup2027.domain.ProgressionStep
import com.levelup2027.domain.Progression
import com.levelup2027.ui.UiMessage
import java.time.LocalDateTime
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TrainState(
    val plan: PlanData,
    /** Hidden imported runs are left out. */
    val runs: List<RunLog>,
    val sets: List<StrengthSet>,
    val settings: AppSettings,
    val today: Long,
)

/** A set on the session screen that has not been ticked yet, or was just changed. */
data class SetDraft(val value: Int, val loadText: String)

class TrainViewModel(private val container: AppContainer) : ViewModel() {
    private val train = container.train
    private val now = MutableStateFlow(LocalDateTime.now())
    private val messageChannel = Channel<UiMessage>(Channel.BUFFERED)
    val messages = messageChannel.receiveAsFlow()

    private val draftMap = MutableStateFlow<Map<String, SetDraft>>(emptyMap())
    val drafts: StateFlow<Map<String, SetDraft>> = draftMap.asStateFlow()

    private val restEndMs = MutableStateFlow<Long?>(null)

    /** Elapsed-realtime moment the current rest ends. */
    val restEnd: StateFlow<Long?> = restEndMs.asStateFlow()

    val state: StateFlow<TrainState?> = combine(
        container.plans.plan,
        train.runs,
        train.sets,
        container.settings.flow,
        now,
    ) { plan, runs, sets, settings, time ->
        val today = AppDay.today(time, settings.rolloverMin).toEpochDay()
        TrainState(plan, runs.filter { !it.hidden }, sets, settings, today)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun onResume() {
        now.value = LocalDateTime.now()
    }

    fun newId(): String = train.newId()

    private fun planEdit(change: suspend () -> Unit) {
        viewModelScope.launch {
            change()
            messageChannel.send(UiMessage.PLAN_UPDATED)
        }
    }

    fun undo() {
        viewModelScope.launch {
            val done = container.plans.undoLast()
            messageChannel.send(if (done) UiMessage.UNDONE else UiMessage.NOTHING_TO_UNDO)
        }
    }

    fun saveRun(run: RunLog) {
        viewModelScope.launch {
            train.saveRun(run)
            messageChannel.send(UiMessage.DONE)
        }
    }

    fun deleteRun(run: RunLog) {
        viewModelScope.launch {
            train.deleteRun(run)
            messageChannel.send(UiMessage.DONE)
        }
    }

    fun saveSession(session: RunSession) = planEdit { train.saveSession(session) }

    fun deleteSession(session: RunSession) = planEdit { train.deleteSession(session) }

    fun saveEvent(event: Event, movePlan: Boolean) {
        val today = state.value?.today ?: return
        planEdit { train.saveEvent(event, movePlan, today) }
    }

    fun deleteEvent(event: Event) {
        val today = state.value?.today ?: return
        planEdit { train.deleteEvent(event, today) }
    }

    fun resetRunPlan(eventId: String) {
        val today = state.value?.today ?: return
        planEdit { train.resetRunPlan(eventId, today) }
    }

    fun saveBlock(block: TrainingBlock) = planEdit { train.saveBlock(block) }

    fun deleteBlock(block: TrainingBlock) = planEdit { train.deleteBlock(block) }

    fun addRoutine(name: String) = planEdit { train.addRoutine(name) }

    fun saveRoutine(routine: Routine) = planEdit { train.saveRoutine(routine) }

    fun archiveRoutine(routine: Routine) {
        val today = state.value?.today ?: return
        planEdit { train.archiveRoutine(routine, today) }
    }

    fun resetRoutine(routineId: String) = planEdit { train.resetRoutine(routineId) }

    fun assignDay(weekday: Int, routineId: String?) {
        val today = state.value?.today ?: return
        planEdit { train.assignDay(weekday, routineId, today) }
    }

    fun saveItem(item: RoutineItem) = planEdit { train.saveItem(item) }

    fun addItem(item: RoutineItem) = planEdit { train.addItem(item) }

    fun deleteItem(item: RoutineItem) = planEdit { train.deleteItem(item) }

    fun moveItem(item: RoutineItem, up: Boolean) = planEdit { train.moveItem(item, up) }

    fun addExercise(exercise: Exercise) = planEdit { train.saveExercise(exercise.copy(id = train.newId())) }

    fun dismiss(id: String) {
        viewModelScope.launch {
            container.settings.update { it.copy(dismissedSuggestions = it.dismissedSuggestions + id) }
        }
    }

    /** Applies a progression to the routine and remembers that it was answered. */
    fun applyProgression(item: RoutineItem, step: ProgressionStep, suggestionId: String) {
        dismiss(suggestionId)
        saveItem(
            when (step) {
                is ProgressionStep.NextExercise -> {
                    val range = Progression.startRange(step.exercise.unit)
                    item.copy(
                        exerciseId = step.exercise.id,
                        minTarget = range.first,
                        maxTarget = range.last,
                        loadText = "",
                    )
                }
                is ProgressionStep.MoreLoad -> item.copy(loadText = "${step.loadKg} kg")
            },
        )
    }

    fun setDraft(id: String, draft: SetDraft) {
        draftMap.update { it + (id to draft) }
    }

    /** Ticking a set saves it at once, so a half-finished session is never lost. */
    fun saveSet(set: StrengthSet, done: Boolean) {
        viewModelScope.launch {
            train.saveSets(set.date, if (done) listOf(set) else emptyList(), listOf(set))
        }
    }

    fun startRest(seconds: Int) {
        restEndMs.value = if (seconds > 0) SystemClock.elapsedRealtime() + seconds * 1000L else null
    }

    fun stopRest() {
        restEndMs.value = null
    }
}
