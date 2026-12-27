package com.levelup2027.domain

import java.time.LocalDate
import kotlin.math.min
import kotlin.math.roundToInt

/** An inclusive range of epoch days. */
data class Bucket(val from: Long, val to: Long) {
    operator fun contains(date: Long): Boolean = date in from..to
}

data class Consistency(val kept: Int, val days: Int)

/** Week and month aggregates. A null result means "no data", which is not the same as zero. */
object ConsistencyStats {
    fun periodStart(period: Period, date: Long): Long {
        val day = LocalDate.ofEpochDay(date)
        return when (period) {
            Period.WEEK -> StreakEngine.monday(day)
            Period.MONTH -> day.withDayOfMonth(1)
        }.toEpochDay()
    }

    fun periodEnd(period: Period, start: Long): Long = shift(period, start, 1) - 1

    fun shift(period: Period, start: Long, delta: Long): Long {
        val day = LocalDate.ofEpochDay(start)
        return when (period) {
            Period.WEEK -> day.plusWeeks(delta)
            Period.MONTH -> day.plusMonths(delta)
        }.toEpochDay()
    }

    /** Days of a week, or the weeks of a month cut to the month's edges. */
    fun buckets(period: Period, start: Long): List<Bucket> {
        val end = periodEnd(period, start)
        if (period == Period.WEEK) return (start..end).map { Bucket(it, it) }
        val result = mutableListOf<Bucket>()
        var from = start
        while (from <= end) {
            val sunday = periodStart(Period.WEEK, from) + 6
            result += Bucket(from, min(sunday, end))
            from = sunday + 1
        }
        return result
    }

    /** [count] whole weeks, the last one holding [date]. */
    fun weeksEndingAt(date: Long, count: Int): List<Bucket> {
        val last = periodStart(Period.WEEK, date)
        return (count - 1 downTo 0).map { Bucket(last - it * 7L, last - it * 7L + 6) }
    }

    /** Days with enough habits under the streak rule of their week. */
    fun keptDates(data: Snapshot, range: Bucket): List<Long> =
        data.logs
            .filter { it.date in range && it.xp > 0 }
            .groupingBy { it.date }
            .eachCount()
            .filter { (date, count) ->
                val monday = StreakEngine.monday(LocalDate.ofEpochDay(date))
                count >= StreakEngine.policyFor(monday, data.plan.policies).minHabits
            }
            .keys
            .sorted()

    /** Counted from the first log in the period up to today. */
    fun consistency(data: Snapshot, range: Bucket, today: Long): Consistency? {
        val last = min(range.to, today)
        val first = data.logs.filter { it.date >= range.from && it.date <= last }.minOfOrNull { it.date }
            ?: return null
        return Consistency(keptDates(data, Bucket(first, last)).size, (last - first + 1).toInt())
    }

    fun xpByCategory(data: Snapshot, bucket: Bucket): Map<Category, Int>? {
        val logs = data.logs.filter { it.date in bucket }
        if (logs.isEmpty()) return null
        return logs.groupBy { it.category }.mapValues { (_, list) -> list.sumOf { it.xp } }
    }

    fun runDoneM(data: Snapshot, bucket: Bucket): Int? =
        data.runs.filter { it.date in bucket }.takeIf { it.isNotEmpty() }?.sumOf { it.distanceM }

    fun runPlannedM(data: Snapshot, bucket: Bucket): Int? =
        data.plan.sessions.filter { it.date in bucket }.takeIf { it.isNotEmpty() }?.sumOf { it.distanceM }

    /** One session per day and routine. */
    fun strengthSessions(data: Snapshot, bucket: Bucket): Int? =
        data.sets.filter { it.date in bucket }
            .map { it.date to it.routineId }
            .distinct()
            .size
            .takeIf { it > 0 }

    fun sleepAvgMin(data: Snapshot, bucket: Bucket): Int? {
        val nights = data.days.filter { it.date in bucket }.mapNotNull { record ->
            val bed = record.bedMin
            val wake = record.wakeMin
            if (bed == null || wake == null) null else SleepXp.durationMin(bed, wake)
        }
        return if (nights.isEmpty()) null else nights.average().roundToInt()
    }

    fun careerMin(data: Snapshot, bucket: Bucket): Int? =
        data.careerLogs.filter { it.date in bucket }.takeIf { it.isNotEmpty() }?.sumOf { it.minutes }

    fun metricAvg(data: Snapshot, type: MetricType, bucket: Bucket): Double? {
        val values = data.metrics.filter { !it.hidden && it.type == type && it.date in bucket }.map { it.value }
        return if (values.isEmpty()) null else values.average()
    }
}
