package com.levelup2027.domain

/** Sleep XP depends on how long was slept, never on the wake time. */
object SleepXp {
    private const val GRACE_MIN = 30

    /** Handles a bedtime before or after midnight. */
    fun durationMin(bedMin: Int, wakeMin: Int): Int = ((wakeMin - bedMin) % 1440 + 1440) % 1440

    /** Null means no XP this time. */
    fun level(durationMin: Int, targetMin: Int): Level? = when {
        durationMin >= targetMin -> Level.NORMAL
        durationMin >= targetMin - GRACE_MIN -> Level.MIN
        else -> null
    }
}
