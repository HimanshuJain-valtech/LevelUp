package com.levelup2027.domain

enum class ProblemKind { NAME, ITEM_COUNT, EXERCISE_NAME, SETS, TARGET, REST, TEXT, WEEKDAYS }

/** [item] counts from 1; null when the problem is not about one exercise. */
data class RoutineProblem(val kind: ProblemKind, val item: Int? = null)

sealed interface RoutineWarning {
    data class HighVolume(val sets: Int) : RoutineWarning
    data object NoRestDay : RoutineWarning
    data class RaceSoon(val days: Int) : RoutineWarning
}

object RoutineValidator {
    val ITEMS = 1..12
    val SETS = 1..8
    val REST = 0..300
    const val MAX_SESSION_SETS = 30
    const val RACE_DAYS = 14

    fun targetRange(unit: ExerciseUnit): IntRange = when (unit) {
        ExerciseUnit.REPS -> 1..50
        ExerciseUnit.SECONDS -> 5..300
        ExerciseUnit.METERS -> 5..500
    }

    /** Hard rejects. A routine with any of these is never applied. */
    fun problems(routine: CoachRoutine): List<RoutineProblem> = buildList {
        if (routine.routineName.isBlank() || routine.routineName.length > 60) add(RoutineProblem(ProblemKind.NAME))
        if (routine.items.size !in ITEMS) add(RoutineProblem(ProblemKind.ITEM_COUNT))
        routine.items.forEachIndexed { index, item ->
            val number = index + 1
            if (item.exerciseName.isBlank() || item.exerciseName.length > 60) {
                add(RoutineProblem(ProblemKind.EXERCISE_NAME, number))
            }
            if (item.sets !in SETS) add(RoutineProblem(ProblemKind.SETS, number))
            val range = targetRange(item.unit)
            if (item.minTarget !in range || item.maxTarget !in range || item.minTarget > item.maxTarget) {
                add(RoutineProblem(ProblemKind.TARGET, number))
            }
            if (item.restSec !in REST) add(RoutineProblem(ProblemKind.REST, number))
            if (item.loadText.length > 100 || item.note.length > 300) add(RoutineProblem(ProblemKind.TEXT, number))
        }
        if (routine.summary.length > 2000 || routine.cautions.size > 10 || routine.cautions.any { it.length > 500 }) {
            add(RoutineProblem(ProblemKind.TEXT))
        }
        if (routine.weekdays.any { it !in 1..7 } || routine.weekdays.size != routine.weekdays.toSet().size) {
            add(RoutineProblem(ProblemKind.WEEKDAYS))
        }
    }

    /** [trainingDays] are the weekdays with any routine or run once this one is applied. */
    fun warnings(
        routine: CoachRoutine,
        trainingDays: Set<Int>,
        raceDate: Long?,
        today: Long,
    ): List<RoutineWarning> = buildList {
        val sets = routine.items.sumOf { it.sets }
        if (sets > MAX_SESSION_SETS) add(RoutineWarning.HighVolume(sets))
        if (trainingDays.containsAll((1..7).toList())) add(RoutineWarning.NoRestDay)
        val days = raceDate?.minus(today)
        if (days != null && days in 0L..RACE_DAYS.toLong()) add(RoutineWarning.RaceSoon(days.toInt()))
    }
}
