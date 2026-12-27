package com.levelup2027.domain

import com.levelup2027.data.Exercise
import com.levelup2027.data.RoutineItem
import com.levelup2027.data.StrengthSet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressionTest {
    private val knee = Exercise("knee", "Knee push-up", ExerciseUnit.REPS, ladder = "push-up", ladderStep = 2)
    private val full = Exercise("full", "Push-up", ExerciseUnit.REPS, ladder = "push-up", ladderStep = 3)
    private val item = RoutineItem("i", "r", "knee", 0, 2, 6, 12)

    private fun sets(date: Long, vararg values: Int, exercise: String = "knee", load: Double? = null) =
        values.mapIndexed { index, value ->
            StrengthSet("$date-$index", date, "r", exercise, exercise, ExerciseUnit.REPS, index, value, load)
        }

    @Test
    fun nextStepAfterTwoSessionsAtTheTop() {
        val history = sets(1, 12, 12) + sets(3, 12, 13)
        assertEquals(ProgressionStep.NextExercise(full), Progression.suggest(item, listOf(knee, full), history))
    }

    @Test
    fun noSuggestionWhenShort() {
        val all = listOf(knee, full)
        assertNull(Progression.suggest(item, all, sets(3, 12, 12)))
        assertNull(Progression.suggest(item, all, sets(1, 12, 11) + sets(3, 12, 12)))
        assertNull(Progression.suggest(item, all, sets(1, 12) + sets(3, 12, 12)))
    }

    @Test
    fun moreLoadAtTheEndOfALadder() {
        val history = sets(1, 12, 12, load = 10.0) + sets(3, 12, 12, load = 10.0)
        assertEquals(ProgressionStep.MoreLoad(12.5), Progression.suggest(item, listOf(knee), history))
        assertNull(Progression.suggest(item, listOf(knee), sets(1, 12, 12) + sets(3, 12, 12)))
    }

    @Test
    fun everyFourthWeekIsLighter() {
        val start = day("2027-01-04")
        assertFalse(Progression.isLightWeek(null, start))
        assertFalse(Progression.isLightWeek(start, start + 14))
        assertTrue(Progression.isLightWeek(start, start + 21))
        assertFalse(Progression.isLightWeek(start, start + 28))
    }
}
