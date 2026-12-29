package com.levelup2027.data

import com.levelup2027.domain.AppSettings
import com.levelup2027.domain.DataSource
import com.levelup2027.domain.EventType
import com.levelup2027.domain.ExerciseUnit
import com.levelup2027.domain.HabitStatus
import com.levelup2027.domain.MetricType
import com.levelup2027.domain.Period
import com.levelup2027.domain.ReminderKind
import com.levelup2027.domain.RunType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupV2Test {
    private val plan = PlanData(
        templates = listOf(DayTemplate("t", "Office")),
        habits = listOf(Habit("h", "Read", com.levelup2027.domain.Category.MIND, "a", "b", "c", 10, 3, HabitStatus.ACTIVE)),
        events = listOf(Event("e", "10K", EventType.RACE_10K, 200)),
        sessions = listOf(RunSession("s", "e", 199, RunType.EASY, 3000)),
        exercises = listOf(Exercise("x", "Squat", ExerciseUnit.REPS)),
        routines = listOf(Routine("r", "A")),
        routineItems = listOf(RoutineItem("i", "r", "x", 0, 3, 8, 12)),
        routineDays = listOf(RoutineDay(1, 0, "r"), RoutineDay(2, 0, null)),
        reminders = listOf(Reminder("m", ReminderKind.HABIT, "Read", 600, 127, "h")),
    )
    private val good = BackupData(
        schemaVersion = 2,
        exportedAt = "2027-01-04T00:00:00Z",
        appVersion = "0.1.2",
        plan = plan,
        logs = emptyList(),
        days = listOf(DayRecord(100, 1380, 420, 120, sleepSource = DataSource.HEALTH, sleepExternalId = "z")),
        settings = AppSettings(seededV2 = true, rewardBudget = 500),
        runLogs = listOf(RunLog("a", 199, 3000, sessionId = "gone", source = DataSource.HEALTH, externalId = "q")),
        strengthSets = listOf(StrengthSet("k", 100, "r", "x", "Squat", ExerciseUnit.REPS, 0, 10, 7.5)),
        bodyMetrics = listOf(BodyMetric("w", 100, MetricType.WEIGHT_KG, 54.5)),
        reviews = listOf(Review(Period.WEEK, 100, "good", "less")),
        badges = listOf(BadgeEarned("first", 100)),
    )

    private fun problem(data: BackupData) =
        (BackupCodec.decode(BackupCodec.encode(data)) as BackupResult.Rejected).problem

    @Test
    fun roundTrip() {
        assertEquals(BackupResult.Ok(good), BackupCodec.decode(BackupCodec.encode(good)))
    }

    @Test
    fun versionOneFileStillRestores() {
        val text = """
            {"schemaVersion":1,"exportedAt":"2027-01-04T00:00:00Z","appVersion":"0.1.1",
             "plan":{"templates":[{"id":"t","name":"Office"}],
               "habits":[{"id":"h","name":"Read","category":"MIND","minText":"a","normalText":"b",
                 "bonusText":"","xpNormal":10,"targetPerWeek":3,"status":"ACTIVE"}]},
             "logs":[],
             "days":[{"date":100,"bedMin":1380,"wakeMin":420,"capSnapshot":120}],
             "settings":{"dailyCap":120,"seeded":true}}
        """.trimIndent()
        val result = BackupCodec.decode(text)
        assertTrue(result is BackupResult.Ok)
        val data = (result as BackupResult.Ok).data
        assertTrue(data.plan.events.isEmpty() && data.plan.meals.isEmpty() && data.runLogs.isEmpty())
        assertEquals(null, data.days.single().sleepSource)
        assertEquals(false, data.settings.seededV2)
    }

    @Test
    fun versionThreeKeepsBlockTicks() {
        val data = good.copy(schemaVersion = 3, blockTicks = listOf(BlockTick(100, "l", "Run", 5)))
        assertEquals(BackupResult.Ok(data), BackupCodec.decode(BackupCodec.encode(data)))
        assertEquals(BackupProblem.DUPLICATE, problem(data.copy(blockTicks = data.blockTicks + data.blockTicks)))
        assertEquals(
            BackupProblem.OUT_OF_RANGE,
            problem(data.copy(blockTicks = listOf(BlockTick(-1, "l", "Run", 5)))),
        )
    }

    @Test
    fun versionTwoFileWithoutTicksStillRestores() {
        val text = BackupCodec.encode(good).replace(",\"blockTicks\":[]", "")
        assertTrue("blockTicks" !in text)
        assertEquals(BackupResult.Ok(good), BackupCodec.decode(text))
    }

    @Test
    fun newRejections() {
        assertEquals(BackupProblem.DUPLICATE, problem(good.copy(runLogs = good.runLogs + good.runLogs[0].copy(id = "b"))))
        assertEquals(
            BackupProblem.DUPLICATE,
            problem(good.copy(plan = plan.copy(routineDays = plan.routineDays + RoutineDay(1, 0, null)))),
        )
        assertEquals(
            BackupProblem.OUT_OF_RANGE,
            problem(good.copy(runLogs = listOf(good.runLogs[0].copy(effort = 6)))),
        )
        assertEquals(
            BackupProblem.OUT_OF_RANGE,
            problem(good.copy(plan = plan.copy(reminders = listOf(plan.reminders[0].copy(timeMin = 1440))))),
        )
        assertEquals(
            BackupProblem.DANGLING,
            problem(good.copy(plan = plan.copy(routineItems = listOf(plan.routineItems[0].copy(exerciseId = "no"))))),
        )
        assertEquals(BackupProblem.DANGLING, problem(good.copy(plan = plan.copy(events = emptyList()))))
    }
}
