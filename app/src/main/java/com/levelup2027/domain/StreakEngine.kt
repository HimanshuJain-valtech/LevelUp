package com.levelup2027.domain

import com.levelup2027.data.HabitLog
import com.levelup2027.data.StreakPolicy
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters

data class StreakState(
    val streakWeeks: Int,
    val keptThisWeek: Int,
    val daysNeeded: Int,
    val weekSucceeded: Boolean,
    val passesLeft: Int,
)

object StreakEngine {
    private val DEFAULT = StreakPolicy(effectiveFrom = 0L, minHabits = 3, daysPerWeek = 4, passesPerMonth = 1)

    fun monday(date: LocalDate): LocalDate = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    /** The policy in force on the week's Monday, or the first one if all start later. */
    fun policyFor(monday: LocalDate, policies: List<StreakPolicy>): StreakPolicy {
        val sorted = policies.sortedBy { it.effectiveFrom }
        return sorted.lastOrNull { it.effectiveFrom <= monday.toEpochDay() } ?: sorted.firstOrNull() ?: DEFAULT
    }

    fun evaluate(logs: List<HabitLog>, policies: List<StreakPolicy>, today: LocalDate): StreakState {
        val upToToday = logs.filter { it.date <= today.toEpochDay() }
        val perDay = upToToday.filter { it.xp > 0 }.groupingBy { it.date }.eachCount()
        val current = monday(today)
        var week = upToToday.minOfOrNull { it.date }?.let { monday(LocalDate.ofEpochDay(it)) } ?: current

        fun kept(start: LocalDate, policy: StreakPolicy): Int =
            (0L..6L).count { (perDay[start.toEpochDay() + it] ?: 0) >= policy.minHabits }

        val used = HashMap<YearMonth, Int>()
        var streak = 0
        while (week.isBefore(current)) {
            val policy = policyFor(week, policies)
            val month = YearMonth.from(week)
            val passesUsed = used[month] ?: 0
            if (kept(week, policy) >= policy.daysPerWeek) {
                streak++
            } else if (passesUsed < policy.passesPerMonth) {
                used[month] = passesUsed + 1
            } else {
                streak = 0
            }
            week = week.plusWeeks(1)
        }

        // The unfinished week never breaks a streak; it counts once it succeeds.
        val policy = policyFor(current, policies)
        val keptNow = kept(current, policy)
        val succeeded = keptNow >= policy.daysPerWeek
        if (succeeded) streak++
        val passesLeft = (policy.passesPerMonth - (used[YearMonth.from(current)] ?: 0)).coerceAtLeast(0)
        return StreakState(streak, keptNow, policy.daysPerWeek, succeeded, passesLeft)
    }
}
