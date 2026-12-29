package com.levelup2027.domain

import com.levelup2027.data.RunLog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ActivityMergeTest {
    private fun workout(id: String, start: Long, end: Long, distance: Int?, duration: Int = 600) =
        Workout(id, WorkoutType.RUN, null, start, end, duration, distance, "app")

    @Test
    fun overlapsKeepTheLongerDistanceThenDuration() {
        val far = ActivityMerge.dedupe(listOf(workout("a", 0, 10, 3000), workout("b", 5, 15, 3100)))
        assertEquals(listOf("b"), far.map { it.externalId })
        val long = ActivityMerge.dedupe(listOf(workout("a", 0, 10, null, 700), workout("b", 5, 15, null)))
        assertEquals(listOf("a"), long.map { it.externalId })
        val apart = ActivityMerge.dedupe(listOf(workout("b", 20, 30, 1), workout("a", 0, 10, 1)))
        assertEquals(listOf("a", "b"), apart.map { it.externalId })
    }

    @Test
    fun hiddenRunsStayHidden() {
        val row = RunLog("r", 100, 3000, source = DataSource.HEALTH, externalId = "a", hidden = true)
        val day = ActivityMerge.day(100, listOf(workout("a", 0, 10, 3000), workout("b", 0, 10, 2900)), listOf(row))
        assertTrue(day.workouts.isEmpty() && day.runs.isEmpty())
    }

    @Test
    fun editedValuesWin() {
        val row = RunLog("r", 100, 5000, 1200, source = DataSource.HEALTH, externalId = "a", userEdited = true)
        val day = ActivityMerge.day(100, listOf(workout("a", 0, 10, 3000)), listOf(row))
        assertEquals(5000, day.workouts.single().distanceM)
        assertEquals(1200, day.workouts.single().durationSec)
        assertEquals(5000, day.runDistanceM)
    }

    @Test
    fun aHandEnteredRunIsNotCountedTwice() {
        val row = RunLog("r", 100, 3000)
        val day = ActivityMerge.day(100, listOf(workout("a", 0, 10, 3100)), listOf(row))
        assertTrue(day.workouts.isEmpty())
        assertEquals(3000, day.runDistanceM)
    }
}
