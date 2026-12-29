package com.levelup2027.domain

import com.levelup2027.data.RunLog
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ActivityStatsTest {
    private val zone = ZoneId.of("Asia/Kolkata")
    private val monday = LocalDate.of(2027, 3, 1).toEpochDay()
    private val week = Bucket(monday, monday + 6)

    private fun at(day: Long, hour: Int, minute: Int = 0): Long =
        LocalDateTime.of(LocalDate.ofEpochDay(day), LocalTime.of(hour, minute))
            .atZone(zone).toInstant().toEpochMilli()

    private fun workout(id: String, start: Long, distance: Int? = 3000, source: String = "app") =
        Workout(id, WorkoutType.RUN, null, start, start + 600_000, 600, distance, source)

    @Test
    fun workoutsAreGroupedByLocalStartDate() {
        // 00:30 local is still the previous day in UTC.
        val movements = ActivityStats.movements(
            week,
            listOf(workout("a", at(monday + 1, 0, 30)), workout("b", at(monday, 23))),
            emptyList(),
            zone,
        )
        assertEquals(setOf(monday, monday + 1), movements.keys)
        assertEquals("a", movements.getValue(monday + 1).workouts.single().externalId)
    }

    @Test
    fun aHiddenRunStaysHidden() {
        val row = RunLog("r", monday, 3000, source = DataSource.HEALTH, externalId = "a", hidden = true)
        val movements = ActivityStats.movements(week, listOf(workout("a", at(monday, 7))), listOf(row), zone)
        assertTrue(movements.isEmpty())
    }

    @Test
    fun aManualRunCountsOnce() {
        val row = RunLog("r", monday, 3000, 900)
        val movements = ActivityStats.movements(week, listOf(workout("a", at(monday, 7))), listOf(row), zone)
        assertEquals(1L, ActivityStats.total(ActivityStats.workoutCounts(movements), week))
        assertEquals(900L, ActivityStats.total(ActivityStats.activeSeconds(movements), week))
    }

    @Test
    fun noDataIsNullButZeroIsZero() {
        assertNull(ActivityStats.total(emptyMap(), week))
        assertNull(ActivityStats.dailyAverage(emptyMap(), week))
        assertNull(ActivityStats.total(mapOf(monday - 1 to 5L), week))
        assertEquals(0L, ActivityStats.total(mapOf(monday to 0L), week))
        val noDuration = ActivityStats.movements(week, emptyList(), listOf(RunLog("r", monday, 3000)), zone)
        assertNull(ActivityStats.total(ActivityStats.activeSeconds(noDuration), week))
    }

    @Test
    fun averagesIgnoreDaysWithoutData() {
        val steps = mapOf(monday to 4000L, monday + 3 to 6000L, monday + 7 to 90_000L)
        assertEquals(10_000L, ActivityStats.total(steps, week))
        assertEquals(5000L, ActivityStats.dailyAverage(steps, week))
    }

    @Test
    fun stravaWorkoutsAreCounted() {
        val movements = ActivityStats.movements(
            week,
            listOf(workout("a", at(monday, 7), source = STRAVA_PACKAGE), workout("b", at(monday + 2, 7))),
            emptyList(),
            zone,
        )
        assertEquals(1, ActivityStats.stravaCount(movements))
    }

    @Test
    fun theImportWindowIsClamped() {
        val day = 86_400_000L
        val now = 1_000 * day
        assertEquals(14L, ImportWindow.days(null, now))
        assertEquals(14L, ImportWindow.days(now - day, now))
        assertEquals(14L, ImportWindow.days(now + 5 * day, now))
        assertEquals(32L, ImportWindow.days(now - 30 * day, now))
        assertEquals(60L, ImportWindow.days(now - 200 * day, now))
    }
}
