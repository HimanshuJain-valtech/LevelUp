package com.levelup2027.ui.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.levelup2027.data.AppContainer
import com.levelup2027.data.BlockTick
import com.levelup2027.data.DayRecord
import com.levelup2027.data.DayTemplate
import com.levelup2027.data.Habit
import com.levelup2027.data.HabitLog
import com.levelup2027.data.PlanData
import com.levelup2027.data.RunSession
import com.levelup2027.domain.AppDay
import com.levelup2027.domain.AppSettings
import com.levelup2027.domain.BackupReminder
import com.levelup2027.domain.BlockFields
import com.levelup2027.domain.BlockProgress
import com.levelup2027.domain.BlockState
import com.levelup2027.domain.BlockTap
import com.levelup2027.domain.DayPlanner
import com.levelup2027.domain.HabitIds
import com.levelup2027.domain.HabitStatus
import com.levelup2027.domain.Level
import com.levelup2027.domain.LevelCurve
import com.levelup2027.domain.LevelProgress
import com.levelup2027.domain.PlanWarning
import com.levelup2027.domain.PlannedBlock
import com.levelup2027.domain.RoutinePlan
import com.levelup2027.domain.StreakEngine
import com.levelup2027.domain.StreakState
import com.levelup2027.domain.XpEngine
import com.levelup2027.ui.UiMessage
import java.time.LocalDate
import java.time.LocalDateTime
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HabitRow(val habit: Habit, val log: HabitLog?, val levels: List<Level>)

sealed interface Suggestion {
    val id: String

    data class Backup(override val id: String) : Suggestion

    data class NewHabit(override val id: String, val habit: Habit) : Suggestion
}

data class TodayState(
    val date: Long,
    val today: Long,
    val templates: List<DayTemplate>,
    val template: DayTemplate?,
    val blockStates: List<BlockState>,
    val warnings: List<PlanWarning>,
    val habits: List<Habit>,
    val rows: List<HabitRow>,
    val dayXp: Int,
    val cap: Int,
    val level: LevelProgress,
    val streak: StreakState,
    val record: DayRecord?,
    val sleepHabit: Habit?,
    val sleepLog: HabitLog?,
    val suggestion: Suggestion?,
    val settings: AppSettings,
    val runs: List<RunSession>,
    val routineName: String?,
) {
    val isPast: Boolean get() = date < today
    val isFuture: Boolean get() = date > today
}

class TodayViewModel(private val container: AppContainer) : ViewModel() {
    private val now = MutableStateFlow(LocalDateTime.now())

    /** Null follows "today", so the screen rolls over by itself. */
    private val selected = MutableStateFlow<Long?>(null)

    private val messageChannel = Channel<UiMessage>(Channel.BUFFERED)
    val messages = messageChannel.receiveAsFlow()

    val state: StateFlow<TodayState?> = combine(
        container.plans.plan,
        combine(container.logs.logs, container.logs.ticks) { l, t -> l to t },
        container.logs.days,
        container.settings.flow,
        combine(now, selected) { n, s -> n to s },
    ) { plan, (logs, ticks), days, settings, (time, picked) ->
        build(plan, logs, ticks, days, settings, time, picked)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private fun build(
        plan: PlanData,
        logs: List<HabitLog>,
        ticks: List<BlockTick>,
        days: List<DayRecord>,
        settings: AppSettings,
        time: LocalDateTime,
        picked: Long?,
    ): TodayState {
        val today = AppDay.today(time, settings.rolloverMin).toEpochDay()
        val date = picked ?: today
        val resolved = DayPlanner.resolve(date, plan)
        val next = DayPlanner.resolve(date + 1, plan)
        val dayLogs = logs.filter { it.date == date }
        val record = days.firstOrNull { it.date == date }
        val cap = record?.capSnapshot ?: settings.dailyCap
        val restDay = resolved.template?.restDay == true

        val rows = plan.habits
            .filter { habit ->
                habit.id != HabitIds.SLEEP &&
                    (habit.status == HabitStatus.ACTIVE || dayLogs.any { it.habitId == habit.id })
            }
            .map { habit ->
                val log = dayLogs.firstOrNull { it.habitId == habit.id }
                val allowed = XpEngine.allowedLevels(habit.id, habit.hasBonus, restDay)
                val levels = if (log != null && log.level !in allowed) allowed + log.level else allowed
                HabitRow(habit, log, levels)
            }

        val sleep = plan.habits.firstOrNull { it.id == HabitIds.SLEEP && it.status == HabitStatus.ACTIVE }

        val sleepLog = dayLogs.firstOrNull { it.habitId == HabitIds.SLEEP }
        val shownHabits = rows.map { it.habit.id }.toSet() +
            listOfNotNull(HabitIds.SLEEP.takeIf { sleep != null || sleepLog != null })
        val blockStates = BlockProgress.resolve(
            blocks = resolved.blocks,
            shownHabits = shownHabits,
            loggedHabits = dayLogs.map { it.habitId }.toSet(),
            ticked = ticks.filter { it.date == date }.map { it.blockKey }.toSet(),
        )

        return TodayState(
            date = date,
            today = today,
            templates = plan.templates.filter { !it.archived },
            template = resolved.template,
            blockStates = blockStates,
            warnings = DayPlanner.validate(resolved.blocks, next.blocks, settings.sleepTargetMin),
            habits = plan.habits.filter { it.status != HabitStatus.ARCHIVED },
            rows = rows,
            dayXp = XpEngine.dayTotal(dayLogs, cap),
            cap = cap,
            level = LevelCurve.progress(XpEngine.totalXp(logs, days, settings.dailyCap)),
            streak = StreakEngine.evaluate(logs, plan.policies, LocalDate.ofEpochDay(today)),
            record = record,
            sleepHabit = sleep,
            sleepLog = sleepLog,
            suggestion = if (date == today) suggestion(plan, logs, settings, today) else null,
            settings = settings,
            runs = plan.sessions.filter { it.date == date },
            routineName = RoutinePlan.routine(date, plan)?.name,
        )
    }

    private fun suggestion(plan: PlanData, logs: List<HabitLog>, settings: AppSettings, today: Long): Suggestion? {
        val backupId = "backup-" + LocalDate.ofEpochDay(today).withDayOfMonth(1)
        val due = BackupReminder.isDue(
            logs.minOfOrNull { it.date },
            settings.lastBackupAt,
            System.currentTimeMillis(),
            today,
        )
        if (due && backupId !in settings.dismissedSuggestions) return Suggestion.Backup(backupId)
        return plan.habits
            .filter {
                val from = it.suggestFrom
                it.status == HabitStatus.LATER && from != null && from <= today &&
                    "habit:${it.id}" !in settings.dismissedSuggestions
            }
            .sortedWith(compareBy({ it.suggestFrom }, { it.sort }))
            .firstOrNull()
            ?.let { Suggestion.NewHabit("habit:${it.id}", it) }
    }

    fun onResume() {
        now.value = LocalDateTime.now()
    }

    fun shiftDay(delta: Long) {
        val current = state.value ?: return
        val date = current.date + delta
        selected.value = if (date == current.today) null else date
    }

    fun goToToday() {
        selected.value = null
    }

    /** Tapping the current level again clears it. */
    fun tapLevel(row: HabitRow, level: Level) {
        val current = state.value ?: return
        if (current.isFuture) return
        val next = if (row.log?.level == level) null else level
        viewModelScope.launch { container.logs.setLevel(current.date, row.habit, next) }
    }

    /** Ticks or unticks a plan block. Habit taps and sheets are handled by the screen. */
    fun tickBlock(item: BlockState) {
        val current = state.value ?: return
        if (current.isFuture) return
        val tap = item.tap
        viewModelScope.launch {
            if (tap is BlockTap.Tick) {
                val row = current.rows.firstOrNull { it.habit.id == tap.alsoLog }
                container.logs.tick(
                    current.date,
                    item.key,
                    item.block.fields.title,
                    row?.habit,
                    row?.let { XpEngine.defaultLevel(it.levels) },
                )
            } else if (tap == BlockTap.Untick) {
                container.logs.untick(current.date, item.key)
            }
        }
    }

    fun setSleep(bedMin: Int?, wakeMin: Int?) {
        val current = state.value ?: return
        if (current.isFuture) return
        viewModelScope.launch { container.logs.setSleep(current.date, bedMin, wakeMin, current.sleepHabit) }
    }

    fun dismiss(suggestion: Suggestion) {
        viewModelScope.launch {
            container.settings.update { it.copy(dismissedSuggestions = it.dismissedSuggestions + suggestion.id) }
        }
    }

    fun addSuggested(habit: Habit) = planEdit { container.plans.setHabitStatus(habit, HabitStatus.ACTIVE) }

    fun chooseTemplate(templateId: String) {
        val date = state.value?.date ?: return
        planEdit { container.plans.chooseTemplate(date, templateId) }
    }

    fun saveForDay(block: PlannedBlock?, fields: BlockFields) {
        val date = state.value?.date ?: return
        planEdit { container.plans.saveForDay(date, block, fields) }
    }

    fun saveEvery(block: PlannedBlock?, fields: BlockFields) {
        val current = state.value ?: return
        val template = current.template ?: return
        planEdit { container.plans.saveEvery(template.id, current.date, block, fields, current.today) }
    }

    fun skip(block: PlannedBlock) {
        val date = state.value?.date ?: return
        planEdit { container.plans.skipForDay(date, block) }
    }

    fun delete(block: PlannedBlock) {
        val current = state.value ?: return
        val template = current.template ?: return
        planEdit { container.plans.deleteBlock(template.id, block, current.today) }
    }

    fun applyLate(wakeMin: Int) {
        val today = state.value?.today ?: return
        planEdit { container.plans.applyLate(today + 1, wakeMin) }
    }

    fun undo() {
        viewModelScope.launch {
            val done = container.plans.undoLast()
            messageChannel.send(if (done) UiMessage.UNDONE else UiMessage.NOTHING_TO_UNDO)
        }
    }

    private fun planEdit(change: suspend () -> Unit) {
        viewModelScope.launch {
            change()
            messageChannel.send(UiMessage.PLAN_UPDATED)
        }
    }
}
