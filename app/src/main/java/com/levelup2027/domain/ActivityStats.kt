package com.levelup2027.domain

import com.levelup2027.data.RunLog
import java.time.Instant
import java.time.ZoneId
import kotlin.math.roundToLong

/** Totals of synced and stored activity. A null result means "no data", which is not zero. */
object ActivityStats {
    /**
     * [ActivityMerge.day] for each day of [range] that has something to list. [runs] must include
     * hidden ones, so that they stay hidden.
     */
    fun movements(range: Bucket, workouts: List<Workout>, runs: List<RunLog>, zone: ZoneId): Map<Long, DayMovement> {
        val byDate = workouts.groupBy { Instant.ofEpochMilli(it.startMs).atZone(zone).toLocalDate().toEpochDay() }
        return (range.from..range.to)
            .associateWith { ActivityMerge.day(it, byDate[it].orEmpty(), runs) }
            .filterValues { it.workouts.isNotEmpty() || it.runs.isNotEmpty() }
    }

    fun workoutCounts(movements: Map<Long, DayMovement>): Map<Long, Long> =
        movements.mapValues { (_, day) -> (day.workouts.size + day.runs.size).toLong() }

    /** Days where no entry has a duration are left out. */
    fun activeSeconds(movements: Map<Long, DayMovement>): Map<Long, Long> =
        movements.mapNotNull { (date, day) ->
            val seconds = day.workouts.map { it.durationSec } + day.runs.mapNotNull { it.durationSec }
            if (seconds.isEmpty()) null else date to seconds.sumOf { it.toLong() }
        }.toMap()

    fun total(byDay: Map<Long, Long>, bucket: Bucket): Long? =
        byDay.filterKeys { it in bucket }.values.takeIf { it.isNotEmpty() }?.sum()

    /** Over the days that have data only. */
    fun dailyAverage(byDay: Map<Long, Long>, bucket: Bucket): Long? =
        byDay.filterKeys { it in bucket }.values.takeIf { it.isNotEmpty() }?.average()?.roundToLong()

    fun stravaCount(movements: Map<Long, DayMovement>): Int =
        movements.values.sumOf { day -> day.workouts.count { it.source == STRAVA_PACKAGE } }
}
