package com.levelup2027.domain

import com.levelup2027.data.HabitLog
import com.levelup2027.data.StreakPolicy
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StreakEngineTest {
    private val rule = StreakPolicy(0L, 3, 4, 1)

    private fun week(monday: String, keptDays: Int, habits: Int = 3): List<HabitLog> =
        (0 until keptDays).flatMap { d -> (1..habits).map { log(day(monday) + d, "h$it") } }

    private fun evaluate(logs: List<HabitLog>, today: String, policies: List<StreakPolicy> = listOf(rule)) =
        StreakEngine.evaluate(logs, policies, LocalDate.parse(today))

    @Test
    fun unfinishedWeekCountsOnlyOnceItSucceeds() {
        val done = week("2027-01-04", 4)
        val short = done + week("2027-01-11", 3)
        assertEquals(1, evaluate(short, "2027-01-14").streakWeeks)
        assertFalse(evaluate(short, "2027-01-14").weekSucceeded)
        val full = done + week("2027-01-11", 4)
        assertEquals(2, evaluate(full, "2027-01-14").streakWeeks)
        assertTrue(evaluate(full, "2027-01-14").weekSucceeded)
    }

    @Test
    fun keptDayNeedsEnoughEarningHabits() {
        assertEquals(0, evaluate(week("2027-01-04", 7, habits = 2), "2027-01-10").keptThisWeek)
        val zero = week("2027-01-04", 4, habits = 2) + (0..3).map { log(day("2027-01-04") + it, "z", 0) }
        assertEquals(0, evaluate(zero, "2027-01-10").keptThisWeek)
    }

    @Test
    fun passPreservesThenReset() {
        val logs = week("2027-01-04", 4)
        // Week of 11 Jan fails: pass used, streak kept.
        assertEquals(1, evaluate(logs, "2027-01-18").streakWeeks)
        assertEquals(0, evaluate(logs, "2027-01-18").passesLeft)
        // Week of 18 Jan fails too: reset.
        assertEquals(0, evaluate(logs, "2027-01-25").streakWeeks)
    }

    @Test
    fun passBelongsToTheMonthOfTheMonday() {
        // 25 Jan week ends in February but uses January's pass; 1 Feb uses February's.
        val logs = week("2027-01-18", 4)
        assertEquals(1, evaluate(logs, "2027-02-08").streakWeeks)
        assertEquals(0, evaluate(logs, "2027-02-15").streakWeeks)
    }

    @Test
    fun newPolicyDoesNotRewriteOldWeeks() {
        val logs = week("2027-01-04", 4) + week("2027-01-11", 4)
        val stricter = StreakPolicy(day("2027-01-13"), 3, 6, 0)
        val state = evaluate(logs, "2027-01-18", listOf(rule, stricter))
        assertEquals(2, state.streakWeeks)
        assertEquals(6, state.daysNeeded)
    }

    @Test
    fun firstPolicyAppliesBeforeItStarts() {
        val late = StreakPolicy(day("2027-06-01"), 1, 1, 0)
        assertEquals(late, StreakEngine.policyFor(LocalDate.parse("2027-01-04"), listOf(late)))
    }
}
