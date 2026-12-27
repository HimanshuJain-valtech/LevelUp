package com.levelup2027.data

import com.levelup2027.domain.AppSettings
import com.levelup2027.domain.RunType
import java.io.File
import java.time.DayOfWeek
import java.time.LocalDate
import kotlinx.serialization.decodeFromString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Seed2Test {
    private fun load(name: String) =
        AppJson.decodeFromString<PlanData>(File("src/main/assets/seed/$name").readText())

    private val core = load("plan.json")
    private val seed = load("plan2.json")

    private val merged = seed.copy(
        templates = core.templates,
        blocks = core.blocks,
        assignments = core.assignments,
        habits = core.habits,
        policies = core.policies,
    )

    /** A fresh install must export a file it can restore, which checks keys, ranges and links. */
    @Test
    fun seededDataPassesBackupValidation() {
        val data = BackupData(
            BackupCodec.SCHEMA_VERSION, "2027-01-04T00:00:00Z", "test", merged,
            emptyList(), emptyList(), AppSettings(),
        )
        assertEquals(BackupResult.Ok(data), BackupCodec.decode(BackupCodec.encode(data)))
    }

    @Test
    fun runPlanEndsWithTheRace() {
        val race = LocalDate.parse("2027-02-07").toEpochDay()
        assertEquals(race, seed.events.first { it.id == "ev-10k" }.date)
        assertEquals(18, seed.sessions.size)
        val last = seed.sessions.maxBy { it.date }
        assertEquals(race, last.date)
        assertEquals(RunType.RACE, last.type)
        assertEquals(10_000, last.distanceM)
        assertEquals(LocalDate.parse("2026-12-29").toEpochDay(), seed.sessions.minOf { it.date })
        val days = seed.sessions.filter { it.type != RunType.RACE }
            .map { LocalDate.ofEpochDay(it.date).dayOfWeek }.toSet()
        assertEquals(setOf(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY, DayOfWeek.SATURDAY), days)
        assertEquals(12, seed.roadmap.map { it.month }.toSet().size)
    }

    @Test
    fun mealsHaveNoEggsOrSoya() {
        val banned = Regex("\\b(eggs?|soya|soy|tofu)\\b", RegexOption.IGNORE_CASE)
        assertTrue(seed.meals.none { banned.containsMatchIn(it.name + " " + it.ingredients) })
        assertTrue(seed.meals.size >= 15)
    }

    @Test
    fun remindersStartSwitchedOff() {
        assertTrue(seed.reminders.none { it.enabled })
    }
}
