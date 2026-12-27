package com.levelup2027.domain

import com.levelup2027.data.Exercise
import com.levelup2027.data.RoutineItem
import com.levelup2027.data.StrengthSet

sealed interface ProgressionStep {
    data class NextExercise(val exercise: Exercise) : ProgressionStep
    data class MoreLoad(val loadKg: Double) : ProgressionStep
}

data class PersonalBest(
    val exerciseId: String,
    val name: String,
    val unit: ExerciseUnit,
    val value: Int,
    val loadKg: Double?,
)

object Progression {
    private const val LOAD_STEP_KG = 2.5

    /** Top of the range in every set, in each of the last two sessions of this exercise. */
    fun suggest(
        item: RoutineItem,
        exercises: List<Exercise>,
        history: List<StrengthSet>,
    ): ProgressionStep? {
        val exercise = exercises.firstOrNull { it.id == item.exerciseId } ?: return null
        val recent = history
            .filter { it.exerciseId == item.exerciseId }
            .groupBy { it.date }
            .entries
            .sortedByDescending { it.key }
            .take(2)
            .map { it.value }
        if (recent.size < 2) return null
        val atTop = recent.all { sets -> sets.size >= item.sets && sets.all { it.value >= item.maxTarget } }
        if (!atTop) return null

        val next = exercise.ladder?.let { ladder ->
            exercises
                .filter { it.ladder == ladder && !it.archived && it.ladderStep > exercise.ladderStep }
                .minByOrNull { it.ladderStep }
        }
        if (next != null) return ProgressionStep.NextExercise(next)
        val load = recent.first().mapNotNull { it.loadKg }.maxOrNull() ?: return null
        return if (load > 0) ProgressionStep.MoreLoad(load + LOAD_STEP_KG) else null
    }

    /** A comfortable starting range for an exercise measured in [unit]. */
    fun startRange(unit: ExerciseUnit): IntRange = when (unit) {
        ExerciseUnit.REPS -> 5..10
        ExerciseUnit.SECONDS -> 15..30
        ExerciseUnit.METERS -> 20..40
    }

    /** Every fourth week of training, counted from the first logged one, is lighter. */
    fun isLightWeek(firstDate: Long?, today: Long): Boolean {
        if (firstDate == null) return false
        fun week(date: Long) = Math.floorDiv(date + 3, 7L)
        return Math.floorMod(week(today) - week(firstDate), 4L) == 3L
    }

    fun bests(sets: List<StrengthSet>): List<PersonalBest> = sets
        .groupBy { it.exerciseId }
        .map { (id, list) ->
            val latest = list.maxBy { it.date }
            PersonalBest(id, latest.exerciseName, latest.unit, list.maxOf { it.value }, list.mapNotNull { it.loadKg }.maxOrNull())
        }
        .sortedBy { it.name }
}
