package com.levelup2027.domain

import java.time.LocalDate
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class XpRulesTest {
    @Test
    fun dayRollsOverAtThreeByDefault() {
        assertEquals(LocalDate.parse("2027-01-04"), AppDay.today(LocalDateTime.parse("2027-01-05T02:59")))
        assertEquals(LocalDate.parse("2027-01-05"), AppDay.today(LocalDateTime.parse("2027-01-05T03:00")))
        assertEquals(LocalDate.parse("2027-01-05"), AppDay.today(LocalDateTime.parse("2027-01-05T00:00"), 0))
    }

    @Test
    fun levelsScaleAndRound() {
        assertEquals(15, XpEngine.xpFor(Level.MIN, 25))
        assertEquals(30, XpEngine.xpFor(Level.BONUS, 25))
        assertEquals(3, XpEngine.xpFor(Level.MIN, 5))
        assertEquals(18, XpEngine.xpFor(Level.BONUS, 15))
        assertEquals(XpEngine.xpFor(Level.NORMAL, 25), XpEngine.xpFor(Level.REST, 25))
    }

    @Test
    fun restIsOnlyForMoveOnRestDays() {
        assertTrue(Level.REST in XpEngine.allowedLevels(HabitIds.MOVE, true, true))
        assertFalse(Level.REST in XpEngine.allowedLevels(HabitIds.MOVE, true, false))
        assertFalse(Level.REST in XpEngine.allowedLevels("family", true, true))
        assertFalse(Level.BONUS in XpEngine.allowedLevels("kriya", false, false))
    }

    @Test
    fun capAndOneLogPerHabit() {
        val date = day("2027-01-04")
        assertEquals(25, XpEngine.dayTotal(listOf(log(date, "move", 25), log(date, "move", 25)), 120))
        assertEquals(120, XpEngine.dayTotal(listOf(log(date, "a", 70), log(date, "b", 70)), 120))
    }

    @Test
    fun sleepUsesDurationOnly() {
        assertEquals(420, SleepXp.durationMin(1380, 360))
        assertEquals(420, SleepXp.durationMin(30, 450))
        assertEquals(0, SleepXp.durationMin(400, 400))
        assertEquals(Level.NORMAL, SleepXp.level(420, 420))
        assertEquals(Level.MIN, SleepXp.level(419, 420))
        assertEquals(Level.MIN, SleepXp.level(390, 420))
        assertNull(SleepXp.level(389, 420))
        assertEquals(Level.NORMAL, SleepXp.level(600, 420))
    }

    @Test
    fun backupReminderAfterThirtyDays() {
        val ms = 86_400_000L
        assertFalse(BackupReminder.isDue(null, null, 100 * ms, 100))
        assertFalse(BackupReminder.isDue(71, null, 100 * ms, 100))
        assertTrue(BackupReminder.isDue(70, null, 100 * ms, 100))
        assertFalse(BackupReminder.isDue(1, 71 * ms, 100 * ms, 100))
        assertTrue(BackupReminder.isDue(1, 70 * ms, 100 * ms, 100))
    }
}
