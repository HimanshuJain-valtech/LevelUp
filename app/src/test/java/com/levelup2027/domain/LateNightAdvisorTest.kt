package com.levelup2027.domain

import com.levelup2027.data.BlockOverride
import com.levelup2027.data.PlanData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LateNightAdvisorTest {
    private val monday = day("2027-01-04")
    private var next = 0
    private fun id() = "id${next++}"

    @Test
    fun wakeTimes() {
        assertEquals(390, LateNightAdvisor.advise(21 * 60 + 30).wakeMin)
        assertEquals(450, LateNightAdvisor.advise(22 * 60 + 30).wakeMin)
        assertEquals(570, LateNightAdvisor.advise(30).wakeMin)
        assertEquals(465, LateNightAdvisor.advise(22 * 60 + 31).wakeMin)
    }

    @Test
    fun weekdaySwitchesToLateAndShiftsMorning() {
        val change = LateNightAdvisor.changesFor(monday, 450, plan(), ::id)
        assertEquals("late", change.choice?.templateId)
        assertEquals(listOf("lateWash", "lateMove"), change.overrides.map { it.lineageId })
        assertEquals(listOf(450, 480), change.overrides.map { it.startMin })
    }

    @Test
    fun weekendKeepsTemplateAndUserEditsStay() {
        val saturday = monday + 5
        assertNull(LateNightAdvisor.changesFor(saturday, 480, plan(), ::id).choice)
        assertEquals(480, LateNightAdvisor.changesFor(saturday, 480, plan(), ::id).overrides.single().startMin)
        // Never earlier than the template's first block (07:30).
        assertEquals(0, LateNightAdvisor.changesFor(saturday, 390, plan(), ::id).overrides.size)
        val edited = plan().copy(
            overrides = listOf(BlockOverride("u", saturday, "long", OverrideAction.EDIT, startMin = 500)),
        )
        assertEquals(0, LateNightAdvisor.changesFor(saturday, 540, edited, ::id).overrides.size)
    }

    private fun apply(wake: Int, plan: PlanData): PlanData {
        val change = LateNightAdvisor.changesFor(monday, wake, plan, ::id)
        val kept = plan.overrides.filterNot { it.date == monday && !it.byUser }
        return plan.copy(
            choices = listOfNotNull(change.choice),
            overrides = kept + change.overrides,
        )
    }

    private fun times(plan: PlanData) =
        DayPlanner.resolve(monday, plan).blocks.map { Triple(it.lineageId, it.fields.startMin, it.fields.endMin) }

    private fun withBuffer(start: Int, end: Int) = plan().copy(
        blocks = plan().blocks + block("buffer", start, end, "late", BlockKind.FREE),
    )

    @Test
    fun freeTimeIsClippedAtTheCommute() {
        val times = times(apply(450, withBuffer(570, 645)))
        assertTrue(Triple("buffer", 600, 645) in times)
    }

    @Test
    fun freeTimeWithNoRoomIsSkipped() {
        val result = apply(450, withBuffer(620, 645))
        assertEquals(OverrideAction.SKIP, result.overrides.single { it.lineageId == "buffer" }.action)
        assertFalse(times(result).any { it.first == "buffer" })
    }

    @Test
    fun applyingAgainReplacesTheEarlierChange() {
        val base = withBuffer(620, 645)
        assertEquals(times(apply(435, base)), times(apply(435, apply(450, base))))
    }

    @Test
    fun handEditedBlockIsUntouched() {
        val edited = plan().copy(
            overrides = listOf(BlockOverride("u", monday, "lateMove", OverrideAction.EDIT, startMin = 500, endMin = 520)),
        )
        val result = apply(450, edited)
        assertTrue(Triple("lateMove", 500, 520) in times(result))
        assertEquals(listOf("u"), result.overrides.filter { it.lineageId == "lateMove" }.map { it.id })
    }
}
