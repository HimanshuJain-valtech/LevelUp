package com.levelup2027.domain

import com.levelup2027.data.RunLog
import kotlin.math.abs
import kotlin.math.max

enum class WorkoutType { RUN, WALK, RIDE, STRENGTH, YOGA, OTHER }

/** A workout read for display; [source] is the package of the app that recorded it. */
data class Workout(
    val externalId: String,
    val type: WorkoutType,
    val title: String?,
    val startMs: Long,
    val endMs: Long,
    val durationSec: Int,
    val distanceM: Int?,
    val source: String,
)

data class DayActivity(val steps: Long?, val workouts: List<Workout>)

/** Several days read for display. Days without data are absent from the maps, not zero. */
data class RangeActivity(
    val steps: Map<Long, Long> = emptyMap(),
    val distanceM: Map<Long, Int> = emptyMap(),
    val workouts: List<Workout> = emptyList(),
)

const val STRAVA_PACKAGE = "com.strava"

/** What to list for a day: synced workouts, then stored runs that none of them stands for. */
data class DayMovement(val workouts: List<Workout>, val runs: List<RunLog>) {
    val runDistanceM: Int
        get() = workouts.filter { it.type == WorkoutType.RUN }.sumOf { it.distanceM ?: 0 } +
            runs.sumOf { it.distanceM }
}

object ActivityMerge {
    /**
     * Overlapping workouts are shown once: one in [preferred] first, else the longer
     * distance, then the longer duration.
     */
    fun dedupe(workouts: List<Workout>, preferred: Set<String> = emptySet()): List<Workout> {
        val kept = mutableListOf<Workout>()
        workouts
            .sortedWith(
                compareBy<Workout> { it.externalId !in preferred }
                    .thenByDescending { it.distanceM ?: 0 }
                    .thenByDescending { it.durationSec },
            )
            .forEach { workout -> if (kept.none { overlaps(it, workout) }) kept += workout }
        return kept.sortedBy { it.startMs }
    }

    /** The user's edits win, and hidden runs stay hidden. */
    fun day(date: Long, workouts: List<Workout>, runs: List<RunLog>): DayMovement {
        val hidden = runs.filter { it.hidden }.mapNotNull { it.externalId }.toSet()
        val hiddenWorkouts = workouts.filter { it.externalId in hidden }
        val visible = workouts.filterNot { workout ->
            workout.externalId in hidden ||
                (workout.type == WorkoutType.RUN && hiddenWorkouts.any { overlaps(it, workout) })
        }
        val linked = runs.filter { !it.hidden }
            .mapNotNull { row -> row.externalId?.let { it to row } }
            .toMap()
        val shown = dedupe(visible, linked.keys).mapNotNull { workout ->
            val row = linked[workout.externalId]
            when {
                row == null || !row.userEdited -> workout
                // Moved to another day by hand; it is listed there.
                row.date != date -> null
                else -> workout.copy(distanceM = row.distanceM, durationSec = row.durationSec ?: workout.durationSec)
            }
        }.toMutableList()
        val ids = shown.map { it.externalId }.toSet()
        val stored = runs.filter { it.date == date && !it.hidden && it.externalId !in ids }
        // A run entered by hand replaces the synced copy of it.
        stored.filter { it.source == DataSource.MANUAL }.forEach { row ->
            val copy = shown.firstOrNull { it.externalId !in linked && sameRun(row, it) }
            if (copy != null) shown.remove(copy)
        }
        return DayMovement(shown, stored)
    }

    private fun overlaps(a: Workout, b: Workout): Boolean = a.startMs < b.endMs && b.startMs < a.endMs

    private fun sameRun(row: RunLog, workout: Workout): Boolean {
        val distance = workout.distanceM ?: return false
        return workout.type == WorkoutType.RUN &&
            abs(row.distanceM - distance) <= 0.1 * max(row.distanceM, distance)
    }
}
