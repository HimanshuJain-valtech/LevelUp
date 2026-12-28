package com.levelup2027.domain

import com.levelup2027.data.Habit
import com.levelup2027.data.HabitLog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CelebrationRulesTest {
    private val marks = CelebrationMarks(level = 2, badges = setOf("a"), day = 99)
    private val input = CelebrationInput(level = 2, badges = setOf("a"), today = 100, allDone = false)

    private fun habit(id: String, status: HabitStatus = HabitStatus.ACTIVE) =
        Habit(id, id, Category.MIND, "a", "b", "c", 10, 3, status)

    private fun log(id: String, level: Level = Level.NORMAL, date: Long = 100) =
        HabitLog(date, id, level, 10, Category.MIND, id, 0)

    @Test
    fun firstRunRecordsSilently() {
        val result = CelebrationRules.decide(CelebrationMarks(null, null, null), input.copy(allDone = true))
        assertTrue(result.celebration.isEmpty)
        assertEquals(CelebrationMarks(2, setOf("a"), 100), result.marks)
    }

    @Test
    fun severalEventsComeTogether() {
        val result = CelebrationRules.decide(marks, CelebrationInput(3, setOf("a", "b"), 100, true))
        assertEquals(Celebration(3, setOf("b"), true), result.celebration)
        assertEquals(CelebrationMarks(3, setOf("a", "b"), 100), result.marks)
    }

    @Test
    fun levelMarkOnlyRises() {
        val lower = CelebrationRules.decide(marks, input.copy(level = 1))
        assertTrue(lower.celebration.isEmpty)
        assertEquals(2, lower.marks.level)
        assertTrue(CelebrationRules.decide(lower.marks, input).celebration.isEmpty)
    }

    @Test
    fun theDayCelebratesOnce() {
        val first = CelebrationRules.decide(marks, input.copy(allDone = true))
        assertTrue(first.celebration.day)
        assertTrue(CelebrationRules.decide(first.marks, input.copy(allDone = true)).celebration.isEmpty)
    }

    @Test
    fun allDoneNeedsEveryActiveHabitExceptSleep() {
        val habits = listOf(habit("x"), habit("y"), habit(HabitIds.SLEEP), habit("z", HabitStatus.PAUSED))
        assertFalse(CelebrationRules.allDone(habits, listOf(log("x"), log("y", date = 99)), 100))
        assertTrue(CelebrationRules.allDone(habits, listOf(log("x"), log("y", Level.REST)), 100))
        assertFalse(CelebrationRules.allDone(listOf(habit(HabitIds.SLEEP)), emptyList(), 100))
    }

    @Test
    fun defaultLevelPrefersRestThenNormal() {
        assertEquals(Level.REST, XpEngine.defaultLevel(listOf(Level.MIN, Level.NORMAL, Level.REST)))
        assertEquals(Level.NORMAL, XpEngine.defaultLevel(listOf(Level.MIN, Level.NORMAL, Level.BONUS)))
        assertEquals(Level.MIN, XpEngine.defaultLevel(listOf(Level.MIN, Level.BONUS)))
    }
}
