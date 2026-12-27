package com.levelup2027.domain

import com.levelup2027.data.PlanData
import com.levelup2027.data.Routine
import java.time.LocalDate

object RoutinePlan {
    fun routineId(date: Long, plan: PlanData): String? {
        val weekday = LocalDate.ofEpochDay(date).dayOfWeek.value
        return plan.routineDays
            .filter { it.weekday == weekday && it.validFrom <= date }
            .maxByOrNull { it.validFrom }
            ?.routineId
    }

    fun routine(date: Long, plan: PlanData): Routine? {
        val id = routineId(date, plan) ?: return null
        return plan.routines.firstOrNull { it.id == id && !it.archived }
    }
}
