package com.levelup2027.domain

import com.levelup2027.data.BodyMetric
import java.time.LocalDate

/** MORE and LESS only ever change the extra food; the advice is never a deficit. */
enum class WeightAdvice { MORE, LESS, STEADY }

object WeightTrend {
    val START: Long = LocalDate.of(2027, 2, 8).toEpochDay()
    private const val SLOW_KG = 0.1
    private const val FAST_KG = 0.5
    private const val EPSILON = 1e-9

    /** Compares the two latest finished weeks that have a weight. */
    fun advice(metrics: List<BodyMetric>, today: Long): WeightAdvice? {
        if (today < START) return null
        val current = ConsistencyStats.periodStart(Period.WEEK, today)
        val weeks = metrics
            .filter { !it.hidden && it.type == MetricType.WEIGHT_KG && it.date < current }
            .groupBy { ConsistencyStats.periodStart(Period.WEEK, it.date) }
            .toList()
            .sortedBy { it.first }
        if (weeks.size < 2) return null
        val (earlier, earlierRows) = weeks[weeks.size - 2]
        val (later, laterRows) = weeks.last()
        // Old or far-apart weighings say little about the trend now.
        if (current - later > 14 || later - earlier > 28) return null
        val change = laterRows.map { it.value }.average() - earlierRows.map { it.value }.average()
        val perWeek = change / ((later - earlier) / 7.0)
        return when {
            perWeek < SLOW_KG - EPSILON -> WeightAdvice.MORE
            perWeek > FAST_KG + EPSILON -> WeightAdvice.LESS
            else -> WeightAdvice.STEADY
        }
    }
}
