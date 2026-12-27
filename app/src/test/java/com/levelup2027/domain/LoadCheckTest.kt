package com.levelup2027.domain

import com.levelup2027.data.RunSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LoadCheckTest {
    private val monday = day("2027-01-11")

    private fun check(
        done: Map<Long, Int> = emptyMap(),
        planned: List<RunSession> = emptyList(),
        strength: Set<Long> = emptySet(),
        race: Long? = null,
    ) = LoadCheck.check(done, planned, emptySet(), strength, race, monday)

    private fun session(date: Long, meters: Int, type: RunType = RunType.EASY) =
        RunSession("s$date", null, date, type, meters)

    @Test
    fun quietWhenEmpty() {
        assertTrue(check().isEmpty())
    }

    @Test
    fun warnsOnABigWeeklyJump() {
        val done = mapOf(monday - 7 to 12_000)
        val result = check(done, listOf(session(monday + 1, 14_000)))
        assertEquals(listOf(LoadWarning.WeeklyJump(monday, 14_000, 12_000)), result)
        assertTrue(check(done, listOf(session(monday + 1, 13_000))).isEmpty())
    }

    @Test
    fun smallBasesDoNotWarn() {
        assertTrue(check(mapOf(monday - 7 to 5_000), listOf(session(monday + 1, 9_000))).isEmpty())
    }

    @Test
    fun longRunBesideStrengthAndNoRestDay() {
        val long = check(planned = listOf(session(monday + 5, 6_000, RunType.LONG)), strength = setOf(monday + 4))
        assertEquals(listOf(LoadWarning.LongRunNearStrength(monday + 5)), long)
        val everyDay = check(strength = (monday until monday + 7).toSet())
        assertEquals(listOf(LoadWarning.NoRestDay(monday)), everyDay)
    }

    @Test
    fun strengthBeforeARace() {
        val result = check(strength = setOf(monday, monday + 2, monday + 4), race = monday + 10)
        assertEquals(listOf(LoadWarning.StrengthBeforeRace(3)), result)
    }
}
