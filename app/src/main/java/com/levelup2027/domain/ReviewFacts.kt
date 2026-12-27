package com.levelup2027.domain

import java.time.DayOfWeek
import java.time.LocalDate

/** What happened in a week or month, filled in for the review. */
data class ReviewFacts(
    val consistency: Consistency?,
    val xp: Long,
    val runs: Int,
    val runM: Int,
    val strength: Int,
    val careerMin: Int,
    val sleepMin: Int?,
    val booksDone: Int,
    val choresDone: Int,
) {
    companion object {
        fun of(data: Snapshot, period: Period, start: Long, today: Long, defaultCap: Int): ReviewFacts {
            val range = Bucket(start, ConsistencyStats.periodEnd(period, start))
            return ReviewFacts(
                consistency = ConsistencyStats.consistency(data, range, today),
                xp = XpEngine.totalXp(data.logs.filter { it.date in range }, data.days, defaultCap),
                runs = data.runs.count { it.date in range },
                runM = ConsistencyStats.runDoneM(data, range) ?: 0,
                strength = ConsistencyStats.strengthSessions(data, range) ?: 0,
                careerMin = ConsistencyStats.careerMin(data, range) ?: 0,
                sleepMin = ConsistencyStats.sleepAvgMin(data, range),
                booksDone = data.books.count { book ->
                    val date = book.finishedOn
                    book.status == BookStatus.DONE && date != null && date in range
                },
                choresDone = data.choreLogs.count { it.date in range },
            )
        }

        /** On Sundays, until this week's review is saved. */
        fun isWeeklyDue(data: Snapshot, today: Long): Boolean {
            if (LocalDate.ofEpochDay(today).dayOfWeek != DayOfWeek.SUNDAY) return false
            val monday = ConsistencyStats.periodStart(Period.WEEK, today)
            return data.reviews.none { it.period == Period.WEEK && it.start == monday }
        }
    }
}
