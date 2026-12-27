package com.levelup2027.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class VersionedEditTest {
    private val today = 100L
    private val fields = BlockFields(500, 530, "new", BlockKind.NORMAL, null)

    @Test
    fun olderRowIsClosedAndReplaced() {
        val changes = VersionedEdit.edit(block("a", 420, 450), fields, today, "a2")
        assertEquals(99L, changes.upserts[0].validTo)
        assertEquals(420, changes.upserts[0].startMin)
        assertEquals("a", changes.upserts[1].lineageId)
        assertEquals(today, changes.upserts[1].validFrom)
    }

    @Test
    fun rowStartedTodayIsUpdatedInPlace() {
        val row = block("a", 420, 450).copy(validFrom = today)
        assertEquals("a", VersionedEdit.edit(row, fields, today, "a2").upserts.single().rowId)
        assertEquals(row, VersionedEdit.delete(row, today).deletes.single())
    }

    @Test
    fun deleteClosesAnOlderRow() {
        assertEquals(99L, VersionedEdit.delete(block("a", 420, 450), today).upserts.single().validTo)
    }

    @Test
    fun resetRestoresTheSeedFromToday() {
        val seed = listOf(block("a", 420, 450))
        val current = listOf(seed[0].copy(startMin = 500), block("added", 600, 630))
        val changes = VersionedEdit.reset("office", current, seed, today) { "fresh" }
        assertEquals(listOf(99L, 99L, null), changes.upserts.map { it.validTo })
        assertEquals("a", changes.upserts.last().lineageId)
        assertEquals(420, changes.upserts.last().startMin)
    }
}
