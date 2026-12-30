package com.levelup2027.ui.more

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.levelup2027.data.AppContainer
import com.levelup2027.data.BackupData
import com.levelup2027.data.BackupResult
import com.levelup2027.data.DayTemplate
import com.levelup2027.data.Habit
import com.levelup2027.data.PlanData
import com.levelup2027.data.Reminder
import com.levelup2027.data.StreakPolicy
import com.levelup2027.domain.AppDay
import com.levelup2027.domain.AppSettings
import com.levelup2027.domain.BlockFields
import com.levelup2027.domain.HabitStatus
import com.levelup2027.domain.PlannedBlock
import com.levelup2027.domain.StreakEngine
import com.levelup2027.ui.UiMessage
import java.time.LocalDate
import java.time.LocalDateTime
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MoreState(
    val plan: PlanData,
    val settings: AppSettings,
    val today: Long,
    val policy: StreakPolicy,
)

class MoreViewModel(private val container: AppContainer) : ViewModel() {
    private val plans = container.plans
    private val messageChannel = Channel<UiMessage>(Channel.BUFFERED)
    val messages = messageChannel.receiveAsFlow()

    private val preview = MutableStateFlow<BackupResult?>(null)

    /** A file that was read and is waiting for the user to confirm or close. */
    val restorePreview: StateFlow<BackupResult?> = preview.asStateFlow()

    private val safety = MutableStateFlow(container.backup.hasSafetyCopy())
    val hasSafetyCopy: StateFlow<Boolean> = safety.asStateFlow()

    private val resetRunning = MutableStateFlow(false)
    val resetting: StateFlow<Boolean> = resetRunning.asStateFlow()

    private val restartChannel = Channel<Unit>(Channel.CONFLATED)

    /** Sent once after a reset: the screen then starts the app afresh. */
    val restart = restartChannel.receiveAsFlow()

    val state: StateFlow<MoreState?> = combine(plans.plan, container.settings.flow) { plan, settings ->
        val today = AppDay.today(LocalDateTime.now(), settings.rolloverMin)
        // The newest rule, even if it only starts next Monday.
        val policy = plan.policies.maxByOrNull { it.effectiveFrom }
            ?: StreakEngine.policyFor(StreakEngine.monday(today), plan.policies)
        MoreState(plan, settings, today.toEpochDay(), policy)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private fun today(): Long = state.value?.today ?: LocalDate.now().toEpochDay()

    private fun planEdit(change: suspend () -> Unit) {
        viewModelScope.launch {
            change()
            messageChannel.send(UiMessage.PLAN_UPDATED)
        }
    }

    fun undo() {
        viewModelScope.launch {
            val done = plans.undoLast()
            messageChannel.send(if (done) UiMessage.UNDONE else UiMessage.NOTHING_TO_UNDO)
        }
    }

    fun assignWeekday(weekday: Int, templateId: String) =
        planEdit { plans.assignWeekday(weekday, templateId, today()) }

    fun createTemplate(name: String) = planEdit { plans.createTemplate(name) }

    fun duplicateTemplate(source: DayTemplate, name: String) =
        planEdit { plans.duplicateTemplate(source, name, today()) }

    fun saveTemplate(template: DayTemplate) = planEdit { plans.saveTemplate(template) }

    fun archiveTemplate(template: DayTemplate) {
        viewModelScope.launch {
            val done = plans.archiveTemplate(template, today())
            messageChannel.send(if (done) UiMessage.PLAN_UPDATED else UiMessage.TEMPLATE_IN_USE)
        }
    }

    fun resetTemplate(templateId: String) = planEdit { plans.resetTemplate(templateId, today()) }

    fun saveBlock(templateId: String, block: PlannedBlock?, fields: BlockFields) =
        planEdit { plans.saveEvery(templateId, null, block, fields, today()) }

    fun deleteBlock(templateId: String, block: PlannedBlock) =
        planEdit { plans.deleteBlock(templateId, block, today()) }

    fun addHabit(habit: Habit) = planEdit { plans.addHabit(habit) }

    fun saveHabit(habit: Habit) = planEdit { plans.saveHabit(habit) }

    fun setStatus(habit: Habit, status: HabitStatus) = planEdit { plans.setHabitStatus(habit, status) }

    fun moveHabit(habitId: String, up: Boolean) = planEdit { plans.moveHabit(habitId, up) }

    fun resetHabit(habit: Habit) = planEdit { plans.resetHabit(habit) }

    fun saveReminder(reminder: Reminder) =
        planEdit { plans.edit("reminder") { container.db.lifeDao().putReminders(listOf(reminder)) } }

    fun deleteReminder(reminder: Reminder) =
        planEdit { plans.edit("delete reminder") { container.db.lifeDao().deleteReminders(listOf(reminder)) } }

    fun saveRules(settings: AppSettings, minHabits: Int, daysPerWeek: Int, passes: Int) {
        val current = state.value ?: return
        viewModelScope.launch {
            container.settings.update {
                it.copy(
                    dailyCap = settings.dailyCap,
                    rolloverMin = settings.rolloverMin,
                    sleepTargetMin = settings.sleepTargetMin,
                    usualWakeMin = settings.usualWakeMin,
                    commuteMin = settings.commuteMin,
                    lateSuggestions = settings.lateSuggestions,
                    progressionSuggestions = settings.progressionSuggestions,
                    rewardBudget = settings.rewardBudget,
                )
            }
            if (settings.dailyCap != current.settings.dailyCap) {
                container.logs.updateCap(current.today, settings.dailyCap)
            }
            val old = current.policy
            if (old.minHabits != minHabits || old.daysPerWeek != daysPerWeek || old.passesPerMonth != passes) {
                // Dated today, so weeks already under way or finished keep their rule.
                plans.savePolicy(StreakPolicy(current.today, minHabits, daysPerWeek, passes))
            }
            messageChannel.send(UiMessage.DONE)
        }
    }

    fun exportBackup(uri: Uri) = report { container.backup.export(uri) }

    fun exportCsv(uri: Uri) = report { container.backup.exportCsv(uri) }

    fun readBackup(uri: Uri) {
        viewModelScope.launch { preview.value = container.backup.read(uri) }
    }

    fun restore(data: BackupData) {
        preview.value = null
        report {
            val done = container.backup.restore(data)
            safety.value = container.backup.hasSafetyCopy()
            done
        }
    }

    fun reset() {
        if (resetRunning.value) return
        resetRunning.value = true
        viewModelScope.launch {
            if (container.reset.resetAll()) {
                restartChannel.send(Unit)
            } else {
                resetRunning.value = false
                messageChannel.send(UiMessage.FAILED)
            }
        }
    }

    fun readSafetyCopy() {
        viewModelScope.launch { preview.value = container.backup.readSafetyCopy() }
    }

    fun closePreview() {
        preview.value = null
    }

    private fun report(action: suspend () -> Boolean) {
        viewModelScope.launch {
            messageChannel.send(if (action()) UiMessage.DONE else UiMessage.FAILED)
        }
    }
}
