package com.levelup2027.domain

import com.levelup2027.data.RunSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RunPlanShifterTest {
    private fun run(id: String, date: String, type: RunType = RunType.EASY, edited: Boolean = false) =
        RunSession(id, "e", day(date), type, 3000, userEdited = edited)

    private val sessions = listOf(
        run("past", "2027-01-05"),
        run("logged", "2027-01-12"),
        run("mine", "2027-01-14", edited = true),
        run("next", "2027-01-19"),
        run("race", "2027-02-07", RunType.RACE),
    )

    private fun shift(to: String) =
        RunPlanShifter.shift(sessions, setOf("logged"), day("2027-02-07"), day(to), day("2027-01-11"))

    @Test
    fun movesByWholeWeeksAndKeepsProtectedRows() {
        val result = shift("2027-02-21")
        assertEquals(listOf("next", "race"), result.updates.map { it.id })
        assertEquals(day("2027-02-02"), result.updates.first { it.id == "next" }.date)
        assertEquals(day("2027-02-21"), result.updates.first { it.id == "race" }.date)
        assertTrue(result.removes.isEmpty())
        assertFalse(result.shortNotice)
    }

    @Test
    fun raceRowGetsTheExactDate() {
        val result = shift("2027-02-20")
        // Same week as before, so only the race row changes.
        assertEquals(listOf("race"), result.updates.map { it.id })
        assertEquals(day("2027-02-20"), result.updates.single().date)
    }

    @Test
    fun runsThatNoLongerFitAreDroppedNotStacked() {
        val result = shift("2027-01-24")
        assertEquals(listOf("next"), result.removes.map { it.id })
        assertTrue(result.shortNotice)
    }
}
