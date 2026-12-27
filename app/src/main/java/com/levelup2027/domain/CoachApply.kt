package com.levelup2027.domain

import com.levelup2027.data.Exercise
import com.levelup2027.data.PlanData
import com.levelup2027.data.Routine
import com.levelup2027.data.RoutineDay
import com.levelup2027.data.RoutineItem

/** The rows that applying a draft writes. */
data class CoachChanges(
    val routine: Routine,
    val archived: Routine?,
    val newExercises: List<Exercise>,
    val items: List<RoutineItem>,
    val days: List<RoutineDay>,
)

object CoachApply {
    private fun current(plan: PlanData, weekday: Int, today: Long): String? = plan.routineDays
        .filter { it.weekday == weekday && it.validFrom <= today }
        .maxByOrNull { it.validFrom }
        ?.routineId

    /** The draft's weekdays; without any, those of the routine it replaces. */
    private fun targetDays(plan: PlanData, draft: CoachRoutine, replacedId: String?, today: Long): Set<Int> =
        draft.weekdays.toSet().ifEmpty {
            if (replacedId == null) emptySet() else (1..7).filter { current(plan, it, today) == replacedId }.toSet()
        }

    /** Weekday to routine id from today on, once applied. [newId] stands for the new routine. */
    fun weekdaysAfter(
        plan: PlanData,
        draft: CoachRoutine,
        replacedId: String?,
        today: Long,
        newId: String,
    ): Map<Int, String?> {
        val target = targetDays(plan, draft, replacedId, today)
        return (1..7).associateWith { weekday ->
            val now = current(plan, weekday, today)
            when {
                weekday in target -> newId
                now == replacedId -> null
                else -> now
            }
        }
    }

    fun changes(
        plan: PlanData,
        draft: CoachRoutine,
        replacedId: String?,
        today: Long,
        newId: () -> String,
    ): CoachChanges {
        val routineId = newId()
        val replaced = plan.routines.firstOrNull { it.id == replacedId && !it.archived }
        val routine = Routine(
            id = routineId,
            name = draft.routineName.trim(),
            note = (listOf(draft.summary) + draft.cautions).map { it.trim() }.filter { it.isNotEmpty() }
                .joinToString("\n"),
            source = RoutineSource.AI,
            sort = (plan.routines.maxOfOrNull { it.sort } ?: 0) + 1,
        )

        val added = mutableListOf<Exercise>()
        val items = draft.items.mapIndexed { index, item ->
            val name = item.exerciseName.trim()
            // Same name and unit, else the targets would mean something else.
            val exercise = (plan.exercises.filter { !it.archived } + added)
                .firstOrNull { it.name.equals(name, ignoreCase = true) && it.unit == item.unit }
                ?: Exercise(id = newId(), name = name, unit = item.unit).also { added.add(it) }
            RoutineItem(
                id = newId(),
                routineId = routineId,
                exerciseId = exercise.id,
                sort = index,
                sets = item.sets,
                minTarget = item.minTarget,
                maxTarget = item.maxTarget,
                restSec = item.restSec,
                loadText = listOf(item.loadText, item.note).map { it.trim() }.filter { it.isNotEmpty() }
                    .joinToString(" · "),
            )
        }

        val target = targetDays(plan, draft, replaced?.id, today)
        val days = mutableListOf<RoutineDay>()
        for (weekday in 1..7) {
            // Changes already dated later must not take over again.
            val later = plan.routineDays.filter { it.weekday == weekday && it.validFrom > today }
            if (weekday in target) {
                days.add(RoutineDay(weekday, today, routineId))
                later.forEach { days.add(RoutineDay(weekday, it.validFrom, routineId)) }
            } else if (replaced != null) {
                if (current(plan, weekday, today) == replaced.id) days.add(RoutineDay(weekday, today, null))
                later.filter { it.routineId == replaced.id }
                    .forEach { days.add(RoutineDay(weekday, it.validFrom, null)) }
            }
        }
        return CoachChanges(routine, replaced?.copy(archived = true), added, items, days)
    }
}
