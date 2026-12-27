package com.levelup2027.domain

import com.levelup2027.data.Challenge

object ChallengeProgress {
    fun range(challenge: Challenge): Bucket =
        Bucket(challenge.start, ConsistencyStats.periodEnd(challenge.period, challenge.start))

    /** Manual challenges are tracked by the user, so they stay at zero here. */
    fun value(challenge: Challenge, data: Snapshot): Int {
        val range = range(challenge)
        return when (challenge.metric) {
            ChallengeMetric.KEPT_DAYS -> ConsistencyStats.keptDates(data, range).size
            ChallengeMetric.RUN_KM -> (ConsistencyStats.runDoneM(data, range) ?: 0) / 1000
            ChallengeMetric.STRENGTH_SESSIONS -> ConsistencyStats.strengthSessions(data, range) ?: 0
            ChallengeMetric.HABIT_COUNT ->
                data.logs.count { it.date in range && it.habitId == HabitIds.KRIYA && it.xp > 0 }
            ChallengeMetric.CAREER_MIN -> ConsistencyStats.careerMin(data, range) ?: 0
            ChallengeMetric.BOOKS -> data.books.count { book ->
                val date = book.finishedOn
                book.status == BookStatus.DONE && date != null && date in range
            }
            ChallengeMetric.TRIPS -> data.trips.count { trip ->
                val date = trip.date
                trip.status == TripStatus.DONE && date != null && date in range
            }
            ChallengeMetric.MANUAL -> 0
        }
    }
}
