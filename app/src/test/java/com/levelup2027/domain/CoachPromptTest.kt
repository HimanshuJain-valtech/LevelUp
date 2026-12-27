package com.levelup2027.domain

import com.levelup2027.data.RunLog
import com.levelup2027.data.StrengthSet
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CoachPromptTest {
    private fun input(weightKg: Double? = null) = CoachPromptInput(
        goal = "Finish 10K",
        equipment = "mat",
        weightKg = weightKg,
        routineId = "old",
        plan = coachPlan(),
        runs = listOf(RunLog("r", 99L, 3000, note = "SECRET-RUN-NOTE")),
        sets = listOf(StrengthSet("s", 99L, "old", "push", "Push-up", ExerciseUnit.REPS, 0, 9)),
        today = 100L,
        message = "Make it shorter",
    )

    @Test
    fun containsGoalRoutineSummaryAndMessage() {
        val text = CoachPrompt.user(input())
        assertTrue("Goal: Finish 10K" in text)
        assertTrue("Equipment: mat" in text)
        assertTrue("Current routine: Old routine" in text)
        assertTrue("Push-up: 3 sets of 8-12 REPS" in text)
        assertTrue("Runs: 1, 3000 m" in text)
        assertTrue("last 9" in text)
        assertTrue(text.endsWith("Make it shorter"))
    }

    @Test
    fun weightIsSentOnlyWhenGiven() {
        assertFalse("weight" in CoachPrompt.user(input()).lowercase())
        assertTrue("Body weight: 71.5 kg" in CoachPrompt.user(input(71.5)))
    }

    @Test
    fun neverSendsNotesOrSleep() {
        val plan = coachPlan()
        val noted = input().copy(plan = plan.copy(routines = plan.routines.map { it.copy(note = "SECRET-NOTE") }))
        val text = CoachPrompt.user(noted)
        assertFalse("SECRET" in text)
        assertFalse("sleep" in text.lowercase())
    }
}
