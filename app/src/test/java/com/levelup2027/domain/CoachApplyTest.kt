package com.levelup2027.domain

import com.levelup2027.data.RoutineDay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CoachApplyTest {
    private fun ids(): () -> String {
        var next = 0
        return { "n${next++}" }
    }

    @Test
    fun buildsTheRoutineAndArchivesTheOldOne() {
        val draft = coachRoutine(listOf(coachItem("push-UP"), coachItem("Plank", ExerciseUnit.SECONDS, min = 20)
            .copy(maxTarget = 40, loadText = "Bodyweight", note = "Breathe")))
        val changes = CoachApply.changes(coachPlan(), draft, "old", 100L, ids())

        assertEquals("Plan A", changes.routine.name)
        assertEquals(RoutineSource.AI, changes.routine.source)
        assertEquals("Short summary\nWarm up", changes.routine.note)
        assertEquals(3, changes.routine.sort)
        assertEquals("old", changes.archived?.id)
        assertEquals(true, changes.archived?.archived)
        assertEquals(listOf("Plank"), changes.newExercises.map { it.name })
        assertEquals(listOf("push", changes.newExercises.single().id), changes.items.map { it.exerciseId })
        assertEquals(listOf(0, 1), changes.items.map { it.sort })
        assertEquals("Bodyweight · Breathe", changes.items[1].loadText)
        // Monday and Thursday get the new one; Wednesday is freed; Friday stays.
        val id = changes.routine.id
        assertEquals(
            listOf(RoutineDay(1, 100L, id), RoutineDay(3, 100L, null), RoutineDay(4, 100L, id)),
            changes.days,
        )
    }

    @Test
    fun withoutWeekdaysTheOldDaysAreKept() {
        val changes = CoachApply.changes(coachPlan(), coachRoutine(weekdays = emptyList()), "old", 100L, ids())
        assertEquals(listOf(1, 3), changes.days.map { it.weekday })
    }

    @Test
    fun laterDatedDaysDoNotTakeOverAgain() {
        val plan = coachPlan().let { it.copy(routineDays = it.routineDays + RoutineDay(2, 200L, "old")) }
        val changes = CoachApply.changes(plan, coachRoutine(weekdays = listOf(1)), "old", 100L, ids())
        assertEquals(true, RoutineDay(2, 200L, null) in changes.days)
    }

    @Test
    fun replacingNothingArchivesNothing() {
        val changes = CoachApply.changes(coachPlan(), coachRoutine(), null, 100L, ids())
        assertNull(changes.archived)
        assertEquals(listOf(1, 4), changes.days.map { it.weekday })
    }
}
