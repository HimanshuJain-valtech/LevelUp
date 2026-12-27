package com.levelup2027.ui.life

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.levelup2027.data.AppContainer
import com.levelup2027.data.Habit
import com.levelup2027.data.LifeRepository
import com.levelup2027.domain.AppDay
import com.levelup2027.domain.AppSettings
import com.levelup2027.domain.HabitStatus
import com.levelup2027.domain.Snapshot
import com.levelup2027.ui.UiMessage
import java.time.LocalDateTime
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LifeState(val data: Snapshot, val settings: AppSettings, val today: Long)

/** Shared by the Progress and Quests tabs, the Life pages and the cards on Today. */
class LifeViewModel(private val container: AppContainer) : ViewModel() {
    private val life = container.life
    private val now = MutableStateFlow(LocalDateTime.now())
    private val messageChannel = Channel<UiMessage>(Channel.BUFFERED)
    val messages = messageChannel.receiveAsFlow()

    val state: StateFlow<LifeState?> = combine(life.snapshot, container.settings.flow, now) { data, settings, time ->
        LifeState(data, settings, AppDay.today(time, settings.rolloverMin).toEpochDay())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun onResume() {
        now.value = LocalDateTime.now()
    }

    fun newId(): String = life.newId()

    /** An undoable change to a plan table. */
    fun planEdit(change: suspend (LifeRepository) -> Unit) {
        viewModelScope.launch {
            change(life)
            messageChannel.send(UiMessage.PLAN_UPDATED)
        }
    }

    /** A change to a log table. */
    fun write(change: suspend (LifeRepository) -> Unit) {
        viewModelScope.launch { change(life) }
    }

    fun pauseHabit(habit: Habit) =
        planEdit { container.plans.setHabitStatus(habit, HabitStatus.PAUSED) }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch { container.settings.update(transform) }
    }

    fun evaluateBadges() {
        viewModelScope.launch { life.awardBadges(container.settings.current()) }
    }

    fun undo() {
        viewModelScope.launch {
            val done = container.plans.undoLast()
            messageChannel.send(if (done) UiMessage.UNDONE else UiMessage.NOTHING_TO_UNDO)
        }
    }
}
