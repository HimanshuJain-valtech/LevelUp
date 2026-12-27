package com.levelup2027.domain

import com.levelup2027.data.BodyMetric
import com.levelup2027.data.DayRecord
import com.levelup2027.data.RunLog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HealthMergeTest {
    private fun run(id: String, meters: Int, start: Long = 0, date: Long = 100) =
        ImportedRun(id, date, meters, 1200, start, start + 1000)

    private fun merge(imported: List<ImportedRun>, existing: List<RunLog>) =
        HealthMerge.runs(imported, existing, emptyList()) { "new" }

    @Test
    fun newRunsAreAddedOnce() {
        val added = merge(listOf(run("a", 3000)), emptyList())
        assertEquals("a", added.single().externalId)
        assertTrue(merge(listOf(run("a", 3000)), added).isEmpty())
    }

    @Test
    fun editedAndHiddenRowsNeverChange() {
        val row = RunLog("1", 100, 3000, 1200, source = DataSource.HEALTH, externalId = "a")
        assertTrue(merge(listOf(run("a", 4000)), listOf(row.copy(userEdited = true))).isEmpty())
        assertTrue(merge(listOf(run("a", 4000)), listOf(row.copy(hidden = true))).isEmpty())
        assertEquals(4000, merge(listOf(run("a", 4000)), listOf(row)).single().distanceM)
    }

    @Test
    fun aCloseManualRunWins() {
        val manual = listOf(RunLog("1", 100, 3000))
        assertTrue(merge(listOf(run("a", 3200)), manual).isEmpty())
        assertEquals(1, merge(listOf(run("a", 5000)), manual).size)
    }

    @Test
    fun overlappingRecordingsCountOnce() {
        val added = merge(listOf(run("watch", 3000, 0), run("phone", 3100, 500)), emptyList())
        assertEquals("phone", added.single().externalId)
    }

    @Test
    fun longestSleepFillsOnlyEmptyOrImportedDays() {
        val nights = listOf(
            ImportedSleep("nap", 100, 840, 900, 60),
            ImportedSleep("night", 100, 1400, 420, 460),
        )
        val filled = HealthMerge.sleep(nights, emptyList(), 120).single()
        assertEquals("night", filled.sleepExternalId)
        assertEquals(1400, filled.bedMin)
        val manual = DayRecord(100, 1380, 400, 120, sleepSource = DataSource.MANUAL)
        assertTrue(HealthMerge.sleep(nights, listOf(manual), 120).isEmpty())
        assertTrue(HealthMerge.sleep(nights, listOf(manual.copy(sleepSource = null)), 120).isEmpty())
        assertTrue(HealthMerge.sleep(nights, listOf(filled), 120).isEmpty())
    }

    @Test
    fun weightsMatchByExternalId() {
        val row = BodyMetric("1", 100, MetricType.WEIGHT_KG, 54.0, DataSource.HEALTH, "w", userEdited = true)
        val imported = listOf(ImportedWeight("w", 100, 55.0), ImportedWeight("x", 101, 55.5))
        assertEquals(listOf("x"), HealthMerge.weights(imported, listOf(row)) { "new" }.map { it.externalId })
    }
}
