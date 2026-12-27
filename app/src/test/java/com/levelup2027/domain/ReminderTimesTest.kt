package com.levelup2027.domain

import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderTimesTest {
    // 2027-01-04 is a Monday.
    private fun at(text: String) = LocalDateTime.parse(text)

    @Test
    fun todayIfStillAheadElseTheNextTickedDay() {
        assertEquals(at("2027-01-04T09:00"), ReminderTimes.next(at("2027-01-04T08:00"), 540, 127))
        assertEquals(at("2027-01-05T09:00"), ReminderTimes.next(at("2027-01-04T09:00"), 540, 127))
        assertEquals(at("2027-01-11T09:00"), ReminderTimes.next(at("2027-01-04T10:00"), 540, 1))
        assertNull(ReminderTimes.next(at("2027-01-04T08:00"), 540, 0))
    }

    @Test
    fun quietHoursWaitUntilHalfPastSix() {
        assertTrue(ReminderTimes.isQuiet(1350))
        assertTrue(ReminderTimes.isQuiet(389))
        assertTrue(!ReminderTimes.isQuiet(390))
        assertEquals(at("2027-01-05T06:30"), ReminderTimes.next(at("2027-01-04T12:00"), 1380, 127))
        assertEquals(at("2027-01-04T06:30"), ReminderTimes.next(at("2027-01-04T01:00"), 300, 127))
        // Monday's late reminder is still due on Tuesday morning.
        assertEquals(at("2027-01-05T06:30"), ReminderTimes.next(at("2027-01-05T01:00"), 1380, 1))
    }
}
