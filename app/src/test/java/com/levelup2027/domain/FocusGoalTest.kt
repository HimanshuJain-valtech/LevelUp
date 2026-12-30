package com.levelup2027.domain

import com.levelup2027.data.Challenge
import com.levelup2027.data.PlanData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FocusGoalTest {
    private val monday = day("2027-01-04")
    private val first = day("2027-01-01")
    private val kriya = Challenge("k", "Kriya twice", Period.WEEK, monday, ChallengeMetric.HABIT_COUNT, 2)
    private val manual = Challenge("m", "Call home", Period.WEEK, monday, ChallengeMetric.MANUAL, 1)

    private fun data(vararg challenges: Challenge, logged: Int = 0) = Snapshot(
        plan = PlanData(challenges = challenges.toList()),
        logs = (0 until logged).map { log(monday + it, HabitIds.KRIYA) },
    )

    private fun week(goal: FocusGoal, data: Snapshot = Snapshot(), today: Long = monday) =
        FocusGoals.resolve(Period.WEEK, AppSettings(focusWeek = goal), data, today)

    @Test
    fun weekAndMonthGoalsEnd() {
        val goal = FocusGoal(monday, text = "Sleep early")
        assertEquals(FocusView("Sleep early", null, null, false), week(goal, today = monday + 6))
        assertNull(week(goal, today = monday + 7))

        val settings = AppSettings(focusMonth = FocusGoal(first, text = "Read"))
        assertEquals("Read", FocusGoals.resolve(Period.MONTH, settings, Snapshot(), day("2027-01-31"))?.title)
        assertNull(FocusGoals.resolve(Period.MONTH, settings, Snapshot(), day("2027-02-01")))
        assertNull(FocusGoals.resolve(Period.WEEK, settings, Snapshot(), monday))
    }

    @Test
    fun challengeProgressDecidesDone() {
        val goal = FocusGoal(monday, challengeId = "k")
        assertEquals(FocusView("Kriya twice", 1, 2, false), week(goal, data(kriya, logged = 1), monday + 1))
        assertEquals(FocusView("Kriya twice", 2, 2, true), week(goal, data(kriya, logged = 2), monday + 1))
    }

    @Test
    fun goneOrArchivedChallengeIsNotShown() {
        val goal = FocusGoal(monday, challengeId = "k")
        assertNull(week(goal, data()))
        assertNull(week(goal, data(kriya.copy(archived = true))))
    }

    @Test
    fun manualAndOwnGoalsUseTheDoneFlag() {
        val goal = FocusGoal(monday, challengeId = "m", done = true)
        assertEquals(FocusView("Call home", null, null, true), week(goal, data(manual)))
        assertEquals(true, week(FocusGoal(monday, text = "x", done = true))?.done)
    }

    @Test
    fun savingTheSameGoalKeepsDone() {
        val old = FocusGoal(monday, text = "Sleep early", done = true)
        assertEquals(old, FocusGoals.chosen(old, monday, null, " Sleep early "))
        assertEquals(false, FocusGoals.chosen(old, monday, null, "Walk").done)
        assertEquals(false, FocusGoals.chosen(old, monday + 7, null, "Sleep early").done)
        assertEquals(FocusGoal(monday, "k"), FocusGoals.chosen(old, monday, "k", "Sleep early"))
    }

    @Test
    fun onlyCurrentUnarchivedChallengesAreOffered() {
        val later = kriya.copy(id = "next", start = monday + 7)
        val old = kriya.copy(id = "old", archived = true)
        assertEquals(
            listOf(kriya),
            FocusGoals.offered(Period.WEEK, listOf(kriya, later, old), monday + 3),
        )
    }
}
