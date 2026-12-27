package com.levelup2027.domain

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

object ReminderTimes {
    private const val QUIET_START = 22 * 60 + 30
    private const val QUIET_END = 6 * 60 + 30

    fun isQuiet(minuteOfDay: Int): Boolean = minuteOfDay >= QUIET_START || minuteOfDay < QUIET_END

    /**
     * The next moment after [now] to notify, or null when no day is ticked. [daysMask] bit 0 is
     * Monday. A time inside the quiet hours waits until they end.
     */
    fun next(now: LocalDateTime, timeMin: Int, daysMask: Int): LocalDateTime? {
        if (daysMask and 127 == 0) return null
        // Yesterday's late reminder can still be due this morning.
        for (offset in -1L..8L) {
            val date = now.toLocalDate().plusDays(offset)
            if (daysMask and (1 shl (date.dayOfWeek.value - 1)) == 0) continue
            val fire = fireAt(date, timeMin)
            if (fire.isAfter(now)) return fire
        }
        return null
    }

    private fun fireAt(date: LocalDate, timeMin: Int): LocalDateTime {
        val quietEnd = LocalTime.of(QUIET_END / 60, QUIET_END % 60)
        return when {
            timeMin >= QUIET_START -> date.plusDays(1).atTime(quietEnd)
            timeMin < QUIET_END -> date.atTime(quietEnd)
            else -> date.atTime(timeMin / 60, timeMin % 60)
        }
    }
}
