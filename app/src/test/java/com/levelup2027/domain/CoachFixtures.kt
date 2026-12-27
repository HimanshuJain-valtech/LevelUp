package com.levelup2027.domain

import com.levelup2027.data.Exercise
import com.levelup2027.data.PlanData
import com.levelup2027.data.Routine
import com.levelup2027.data.RoutineDay
import com.levelup2027.data.RoutineItem

fun coachItem(
    name: String = "Push-up",
    unit: ExerciseUnit = ExerciseUnit.REPS,
    sets: Int = 3,
    min: Int = 5,
    max: Int = 10,
    rest: Int = 60,
) = CoachItem(name, unit, sets, min, max, rest, "", "")

fun coachRoutine(
    items: List<CoachItem> = listOf(coachItem()),
    weekdays: List<Int> = listOf(1, 4),
) = CoachRoutine("Plan A", "Short summary", items, weekdays, listOf("Warm up"))

/** "old" on Monday and Wednesday, "other" on Friday. */
fun coachPlan() = PlanData(
    exercises = listOf(Exercise("push", "Push-up", ExerciseUnit.REPS, equipment = "Mat")),
    routines = listOf(Routine("old", "Old routine", sort = 1), Routine("other", "Other", sort = 2)),
    routineItems = listOf(
        RoutineItem("i1", "old", "push", sets = 3, minTarget = 8, maxTarget = 12, loadText = "Slow"),
    ),
    routineDays = listOf(RoutineDay(1, 0L, "old"), RoutineDay(3, 0L, "old"), RoutineDay(5, 0L, "other")),
)
