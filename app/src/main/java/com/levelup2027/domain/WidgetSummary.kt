package com.levelup2027.domain

import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

data class WidgetHabit(val name: String, val done: Boolean)

data class WidgetBlock(val startMin: Int, val title: String)

/** What the home screen widget shows. No weight, sleep times or notes. */
data class WidgetSummary(
    val level: LevelProgress,
    val dayXp: Int,
    val cap: Int,
    val habits: List<WidgetHabit>,
    val week: FocusView?,
    val month: FocusView?,
    val streakWeeks: Int,
    /** Today's plan blocks that have not ended yet. */
    val upcoming: List<WidgetBlock>,
) {
    val done: Int get() = habits.count { it.done }

    companion object {
        fun from(data: Snapshot, settings: AppSettings, now: LocalDateTime): WidgetSummary {
            val day = AppDay.today(now, settings.rolloverMin)
            val today = day.toEpochDay()
            val dayLogs = data.logs.filter { it.date == today }
            val logged = dayLogs.map { it.habitId }.toSet()
            val cap = data.days.firstOrNull { it.date == today }?.capSnapshot ?: settings.dailyCap
            val habits = data.plan.habits
                .filter {
                    it.status == HabitStatus.ACTIVE || (it.id != HabitIds.SLEEP && it.id in logged)
                }
                .map { WidgetHabit(it.name, it.id in logged) }
            // Past midnight but before the rollover this is above 1440, like the block times.
            val nowMin = ChronoUnit.MINUTES.between(day.atStartOfDay(), now).toInt()
            val upcoming = DayPlanner.resolve(today, data.plan).blocks
                .filter { it.fields.endMin > nowMin }
                .map { WidgetBlock(it.fields.startMin, it.fields.title) }
            return WidgetSummary(
                level = LevelCurve.progress(XpEngine.totalXp(data.logs, data.days, settings.dailyCap)),
                dayXp = XpEngine.dayTotal(dayLogs, cap),
                cap = cap,
                habits = habits,
                week = FocusGoals.resolve(Period.WEEK, settings, data, today),
                month = FocusGoals.resolve(Period.MONTH, settings, data, today),
                streakWeeks = StreakEngine.evaluate(data.logs, data.plan.policies, day).streakWeeks,
                upcoming = upcoming,
            )
        }
    }
}
