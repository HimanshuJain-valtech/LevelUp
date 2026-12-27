package com.levelup2027.domain

import com.levelup2027.data.BlockOverride
import com.levelup2027.data.DayChoice
import com.levelup2027.data.PlanData
import com.levelup2027.data.WeekdayAssignment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DayPlannerTest {
    private val monday = day("2027-01-04")

    private fun titles(date: Long, plan: PlanData) = DayPlanner.resolve(date, plan).blocks.map { it.fields.title }

    private fun edit(date: Long, lineage: String, start: Int, byUser: Boolean = true) =
        BlockOverride("o-$lineage", date, lineage, OverrideAction.EDIT, startMin = start, byUser = byUser)

    @Test
    fun choiceBeatsWeekdayAndAssignmentsAreVersioned() {
        val changed = plan().copy(assignments = plan().assignments + WeekdayAssignment(1, monday, "weekend"))
        assertEquals("office", DayPlanner.templateId(monday - 7, changed))
        assertEquals("weekend", DayPlanner.templateId(monday, changed))
        val chosen = changed.copy(choices = listOf(DayChoice(monday, "late")))
        assertEquals("late", DayPlanner.templateId(monday, chosen))
    }

    @Test
    fun overridesEditSkipAndAdd() {
        val plan = plan().copy(
            overrides = listOf(
                edit(monday, "run", 400),
                BlockOverride("s", monday, "wash", OverrideAction.SKIP),
                BlockOverride("a", monday, null, OverrideAction.ADD, 500, 530, "extra", BlockKind.FREE),
            ),
        )
        assertEquals(listOf("run", "extra", "commute", "work"), titles(monday, plan))
        assertEquals(400, DayPlanner.resolve(monday, plan).blocks.first().fields.startMin)
        assertEquals(listOf("wash", "run", "commute", "work"), titles(monday + 1, plan))
    }

    @Test
    fun overrideWinsAfterATemplateEdit() {
        val base = plan()
        val run = base.blocks.first { it.rowId == "run" }
        val future = monday + 7
        val changes = VersionedEdit.edit(run, BlockFields(430, 480, "jog", BlockKind.NORMAL, null), monday, "run-2")
        val edited = base.copy(
            blocks = base.blocks.filter { it.rowId != "run" } + changes.upserts,
            overrides = listOf(edit(future, "run", 500)),
        )
        val block = DayPlanner.resolve(future, edited).blocks.first { it.lineageId == "run" }
        assertEquals(500, block.fields.startMin)
        // The past still shows the old row, today the new one.
        assertTrue("run" in titles(monday - 3, edited))
        assertTrue("jog" in titles(monday, edited))
    }

    @Test
    fun warningsForOverlapDurationAndShortSleep() {
        val day = listOf(block("a", 600, 660), block("b", 650, 700), block("c", 800, 800), block("z", 1400, 1500))
        val planned = day.map {
            PlannedBlock(BlockFields(it.startMin, it.endMin, it.title, it.kind, null), it.lineageId, null, false)
        }
        val next = listOf(PlannedBlock(BlockFields(479, 500, "n", BlockKind.NORMAL, null), "n", null, false))
        val warnings = DayPlanner.validate(planned, next, 420)
        assertTrue(PlanWarning.Overlap("a", "b") in warnings)
        assertTrue(PlanWarning.BadDuration("c") in warnings)
        assertTrue(PlanWarning.ShortSleep(419) in warnings)
        assertEquals(3, warnings.size)
    }

    @Test
    fun noTemplateMeansEmptyDay() {
        assertNull(DayPlanner.resolve(monday, PlanData()).template)
    }
}
