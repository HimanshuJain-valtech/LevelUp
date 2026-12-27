package com.levelup2027.domain

import com.levelup2027.data.RunSession

sealed interface LoadWarning {
    data class WeeklyJump(val weekStart: Long, val distanceM: Int, val previousBestM: Int) : LoadWarning
    data class LongRunNearStrength(val date: Long) : LoadWarning
    data class NoRestDay(val from: Long) : LoadWarning
    data class StrengthBeforeRace(val days: Int) : LoadWarning
}

/** Soft training-load warnings. Past days use what was done, later days what is planned. */
object LoadCheck {
    private const val MIN_BASE_M = 10_000

    fun check(
        runDone: Map<Long, Int>,
        planned: List<RunSession>,
        strengthDone: Set<Long>,
        strengthPlanned: Set<Long>,
        raceDate: Long?,
        today: Long,
    ): List<LoadWarning> {
        val plannedByDate = planned.groupBy { it.date }.mapValues { (_, list) -> list.sumOf { it.distanceM } }
        fun run(date: Long): Int = runDone[date] ?: if (date >= today) plannedByDate[date] ?: 0 else 0
        fun strength(date: Long): Boolean = date in strengthDone || (date >= today && date in strengthPlanned)
        fun week(start: Long): Int = (start until start + 7).sumOf { run(it) }

        val warnings = mutableListOf<LoadWarning>()
        val monday = today - Math.floorMod(today + 3, 7L)

        listOf(monday, monday + 7).forEach { start ->
            val best = (1..4).maxOf { week(start - 7L * it) }
            val distance = week(start)
            if (best > MIN_BASE_M && distance * 10L > best * 11L) {
                warnings += LoadWarning.WeeklyJump(start, distance, best)
            }
        }

        planned
            .filter { it.type == RunType.LONG && it.date >= today && it.date < today + 14 }
            .firstOrNull { s -> (s.date - 1..s.date + 1).any { strength(it) } }
            ?.let { warnings += LoadWarning.LongRunNearStrength(it.date) }

        (today - 6..today + 7)
            .firstOrNull { from -> (from until from + 7).all { run(it) > 0 || strength(it) } }
            ?.let { warnings += LoadWarning.NoRestDay(it) }

        if (raceDate != null && raceDate >= today && raceDate <= today + 21) {
            val days = (raceDate - 14 until raceDate).count { strength(it) }
            if (days > 2) warnings += LoadWarning.StrengthBeforeRace(days)
        }
        return warnings
    }
}
