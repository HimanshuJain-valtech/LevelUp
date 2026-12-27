package com.levelup2027.data

import com.levelup2027.domain.DayPlanner
import com.levelup2027.domain.HabitStatus
import com.levelup2027.domain.LateNightAdvisor
import com.levelup2027.domain.PlanWarning
import java.io.File
import java.time.LocalDate
import kotlinx.serialization.decodeFromString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SeedTest {
    private val seed = AppJson.decodeFromString<PlanData>(File("src/main/assets/seed/plan.json").readText())

    @Test
    fun referencesAreConsistent() {
        val templates = seed.templates.map { it.id }.toSet()
        val habits = seed.habits.map { it.id }.toSet()
        assertEquals(seed.blocks.size, seed.blocks.map { it.rowId }.toSet().size)
        assertTrue(seed.blocks.all { it.templateId in templates && it.endMin > it.startMin })
        assertTrue(seed.blocks.all { it.habitId == null || it.habitId in habits })
        assertEquals((1..7).toList(), seed.assignments.map { it.weekday }.sorted())
        assertTrue(seed.habits.filter { it.status == HabitStatus.LATER }.all { it.suggestFrom != null })
    }

    @Test
    fun kriyaIsAlwaysThirtyFiveMinutes() {
        assertTrue(seed.blocks.filter { it.habitId == "kriya" }.all { it.endMin - it.startMin == 35 })
    }

    @Test
    fun aNormalWeekHasNoWarnings() {
        val monday = LocalDate.parse("2027-01-04").toEpochDay()
        for (date in monday..monday + 6) {
            val warnings: List<PlanWarning> = DayPlanner.validate(
                DayPlanner.resolve(date, seed).blocks,
                DayPlanner.resolve(date + 1, seed).blocks,
                420,
            )
            assertEquals(emptyList<PlanWarning>(), warnings)
        }
    }

    @Test
    fun lateWakeAtHalfPastSevenHasNoOverlaps() {
        val monday = LocalDate.parse("2027-01-04").toEpochDay()
        var next = 0
        val change = LateNightAdvisor.changesFor(monday, 450, seed) { "late${next++}" }
        val applied = seed.copy(choices = listOfNotNull(change.choice), overrides = change.overrides)
        val warnings = DayPlanner.validate(
            DayPlanner.resolve(monday, applied).blocks,
            DayPlanner.resolve(monday + 1, applied).blocks,
            420,
        )
        assertTrue(warnings.none { it is PlanWarning.Overlap })
    }
}
