package com.levelup2027.data

import com.levelup2027.domain.AppSettings
import com.levelup2027.domain.Category
import com.levelup2027.domain.FocusGoal
import com.levelup2027.domain.HabitStatus
import com.levelup2027.domain.Level
import kotlinx.serialization.decodeFromString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BackupTest {
    private val habit = Habit("h", "Read", Category.MIND, "a", "b", "c", 10, 3, HabitStatus.ACTIVE)
    private val good = BackupData(
        schemaVersion = 1,
        exportedAt = "2027-01-04T00:00:00Z",
        appVersion = "0.1.1",
        plan = PlanData(
            templates = listOf(DayTemplate("t", "Office")),
            blocks = listOf(TemplateBlock("r", "l", "t", 60, 90, "x")),
            habits = listOf(habit),
        ),
        logs = listOf(HabitLog(100, "h", Level.NORMAL, 10, Category.MIND, "Read", 0)),
        days = listOf(DayRecord(100, capSnapshot = 120)),
        settings = AppSettings(dismissedSuggestions = setOf("x")),
    )

    private fun problem(text: String) = (BackupCodec.decode(text) as BackupResult.Rejected).problem

    private fun problem(data: BackupData) = problem(BackupCodec.encode(data))

    @Test
    fun roundTrip() {
        assertEquals(BackupResult.Ok(good), BackupCodec.decode(BackupCodec.encode(good)))
    }

    @Test
    fun settingsWithoutTheNewFieldsUseDefaults() {
        val settings = AppJson.decodeFromString<AppSettings>("{\"dailyCap\":100}")
        assertEquals("SYSTEM", settings.themeMode)
        assertNull(settings.celebratedLevel)
        assertNull(settings.celebratedBadges)
        assertNull(settings.celebratedDay)
        assertNull(settings.healthImportFromMs)
        assertNull(settings.focusWeek)
        assertNull(settings.focusMonth)
    }

    @Test
    fun resetTimeAndFocusGoalsAreKeptAndChecked() {
        val settings = AppSettings(
            healthImportFromMs = 5,
            focusWeek = FocusGoal(100, text = "Sleep early", done = true),
            focusMonth = FocusGoal(100, challengeId = "gone"),
        )
        val data = good.copy(settings = settings)
        assertEquals(BackupResult.Ok(data), BackupCodec.decode(BackupCodec.encode(data)))
        listOf(
            settings.copy(healthImportFromMs = -1),
            settings.copy(focusWeek = FocusGoal(-1, text = "x")),
            settings.copy(focusMonth = FocusGoal(100, text = "x".repeat(201))),
        ).forEach { assertEquals(BackupProblem.OUT_OF_RANGE, problem(good.copy(settings = it))) }
    }

    @Test
    fun rejections() {
        assertEquals(BackupProblem.MALFORMED, problem("not json {"))
        assertEquals(BackupProblem.MALFORMED, problem("[]"))
        assertEquals(BackupProblem.MALFORMED, problem("{\"schemaVersion\":1}"))
        assertEquals(BackupProblem.BAD_VERSION, problem("{}"))
        assertEquals(BackupProblem.NEWER_VERSION, problem(good.copy(schemaVersion = 4)))
        assertEquals(BackupProblem.DUPLICATE, problem(good.copy(logs = good.logs + good.logs)))
        assertEquals(BackupProblem.OUT_OF_RANGE, problem(good.copy(settings = AppSettings(dailyCap = -1))))
        assertEquals(BackupProblem.DANGLING, problem(good.copy(plan = good.plan.copy(
            choices = listOf(DayChoice(100, "gone")),
        ))))
        assertEquals(BackupProblem.EMPTY, problem(good.copy(plan = PlanData())))
    }

    @Test
    fun csvQuotesAndDefusesFormulas() {
        assertEquals("\"a,\"\"b\"\"\"", Csv.cell("a,\"b\""))
        assertEquals("\"'=1+1\"", Csv.cell("=1+1"))
        assertEquals("\"'@x\"", Csv.cell("@x"))
        assertEquals("\"'-x\"", Csv.cell("-x"))
        assertEquals("\"\"", Csv.cell(""))
    }
}
