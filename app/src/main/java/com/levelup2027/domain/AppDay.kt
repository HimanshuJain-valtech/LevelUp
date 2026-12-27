package com.levelup2027.domain

import java.time.LocalDate
import java.time.LocalDateTime

object AppDay {
    const val DEFAULT_ROLLOVER_MIN = 180

    /** The app's "today": before the rollover time it is still the previous date. */
    fun today(now: LocalDateTime, rolloverMin: Int = DEFAULT_ROLLOVER_MIN): LocalDate =
        now.minusMinutes(rolloverMin.toLong()).toLocalDate()
}
