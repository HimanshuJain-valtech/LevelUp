package com.levelup2027.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class RoutineValidatorTest {
    private fun kinds(routine: CoachRoutine) = RoutineValidator.problems(routine).map { it.kind }

    private fun itemKinds(item: CoachItem) = kinds(coachRoutine(listOf(item)))

    @Test
    fun aNormalRoutinePasses() {
        assertEquals(emptyList<ProblemKind>(), kinds(coachRoutine()))
    }

    @Test
    fun boundariesPass() {
        val items = listOf(
            coachItem(sets = 1, min = 1, max = 50, rest = 0),
            coachItem(sets = 8, unit = ExerciseUnit.SECONDS, min = 5, max = 300, rest = 300),
            coachItem(unit = ExerciseUnit.METERS, min = 5, max = 500),
        )
        assertEquals(emptyList<ProblemKind>(), kinds(coachRoutine(items)))
    }

    @Test
    fun itemCountIsOneToTwelve() {
        assertEquals(listOf(ProblemKind.ITEM_COUNT), kinds(coachRoutine(emptyList())))
        assertEquals(listOf(ProblemKind.ITEM_COUNT), kinds(coachRoutine(List(13) { coachItem() })))
    }

    @Test
    fun absurdItemValuesAreRejected() {
        assertEquals(listOf(ProblemKind.SETS), itemKinds(coachItem(sets = 0)))
        assertEquals(listOf(ProblemKind.SETS), itemKinds(coachItem(sets = 9)))
        assertEquals(listOf(ProblemKind.TARGET), itemKinds(coachItem(min = 0)))
        assertEquals(listOf(ProblemKind.TARGET), itemKinds(coachItem(max = 51)))
        assertEquals(listOf(ProblemKind.TARGET), itemKinds(coachItem(min = 12, max = 8)))
        assertEquals(listOf(ProblemKind.TARGET), itemKinds(coachItem(unit = ExerciseUnit.SECONDS, min = 4, max = 30)))
        assertEquals(listOf(ProblemKind.REST), itemKinds(coachItem(rest = -1)))
        assertEquals(listOf(ProblemKind.REST), itemKinds(coachItem(rest = 301)))
        assertEquals(listOf(ProblemKind.EXERCISE_NAME), itemKinds(coachItem(name = " ")))
        assertEquals(listOf(ProblemKind.EXERCISE_NAME), itemKinds(coachItem(name = "x".repeat(61))))
        assertEquals(listOf(ProblemKind.TEXT), itemKinds(coachItem().copy(note = "x".repeat(301))))
    }

    @Test
    fun absurdRoutineValuesAreRejected() {
        assertEquals(listOf(ProblemKind.NAME), kinds(coachRoutine().copy(routineName = "")))
        assertEquals(listOf(ProblemKind.TEXT), kinds(coachRoutine().copy(summary = "x".repeat(2001))))
        assertEquals(listOf(ProblemKind.TEXT), kinds(coachRoutine().copy(cautions = List(11) { "a" })))
        assertEquals(listOf(ProblemKind.WEEKDAYS), kinds(coachRoutine(weekdays = listOf(8))))
        assertEquals(listOf(ProblemKind.WEEKDAYS), kinds(coachRoutine(weekdays = listOf(1, 1))))
    }

    @Test
    fun warnsOnVolumeNoRestAndNearRace() {
        val heavy = coachRoutine(List(4) { coachItem(sets = 8) })
        assertEquals(
            listOf(RoutineWarning.HighVolume(32), RoutineWarning.NoRestDay, RoutineWarning.RaceSoon(14)),
            RoutineValidator.warnings(heavy, (1..7).toSet(), 114L, 100L),
        )
    }

    @Test
    fun noWarningsForAnEasyWeek() {
        assertEquals(
            emptyList<RoutineWarning>(),
            RoutineValidator.warnings(coachRoutine(), setOf(1, 4), 115L, 100L),
        )
    }
}
