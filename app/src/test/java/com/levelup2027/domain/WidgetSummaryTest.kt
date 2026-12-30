package com.levelup2027.domain

import com.levelup2027.data.Habit
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WidgetSummaryTest {
    private val monday = day("2027-01-04")

    private fun habit(id: String, status: HabitStatus = HabitStatus.ACTIVE) =
        Habit(id, id, Category.LIFE, "a", "b", "c", 10, 3, status)

    private fun summary(data: Snapshot, now: String, settings: AppSettings = AppSettings()) =
        WidgetSummary.from(data, settings, LocalDateTime.parse(now))

    @Test
    fun countsTodaysHabitsWithSleep() {
        val data = Snapshot(
            plan = plan().copy(
                habits = listOf(
                    habit(HabitIds.SLEEP),
                    habit("read"),
                    habit("paused", HabitStatus.PAUSED),
                    habit("done", HabitStatus.PAUSED),
                ),
            ),
            logs = listOf(log(monday, HabitIds.SLEEP), log(monday, "done"), log(monday - 1, "read")),
        )
        val result = summary(data, "2027-01-04T12:00")
        assertEquals(
            listOf(WidgetHabit(HabitIds.SLEEP, true), WidgetHabit("read", false), WidgetHabit("done", true)),
            result.habits,
        )
        assertEquals(2, result.done)
        assertEquals(20, result.dayXp)
        assertEquals(120, result.cap)
    }

    @Test
    fun pausedSleepIsLeftOut() {
        val data = Snapshot(plan = plan().copy(habits = listOf(habit(HabitIds.SLEEP, HabitStatus.PAUSED))))
        assertEquals(emptyList<WidgetHabit>(), summary(data, "2027-01-04T12:00").habits)
    }

    @Test
    fun finishedBlocksAreNotUpcoming() {
        val result = summary(Snapshot(plan = plan()), "2027-01-04T12:00")
        assertEquals(listOf(WidgetBlock(690, "work")), result.upcoming)
    }

    @Test
    fun beforeTheRolloverItIsStillTheSameDay() {
        val base = plan()
        val data = Snapshot(plan = base.copy(blocks = base.blocks + block("nightShift", 1410, 1500)))
        val result = summary(data, "2027-01-05T00:30")
        assertEquals(listOf(WidgetBlock(1410, "nightShift")), result.upcoming)
    }

    @Test
    fun carriesTheHighlightedGoals() {
        val settings = AppSettings(focusWeek = FocusGoal(monday, text = "Sleep early"))
        val result = summary(Snapshot(plan = plan()), "2027-01-04T12:00", settings)
        assertEquals("Sleep early", result.week?.title)
        assertNull(result.month)
        assertEquals(0, result.streakWeeks)
    }
}
