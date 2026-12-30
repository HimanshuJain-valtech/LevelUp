package com.levelup2027.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ImportWindowTest {
    private val dayMs = 86_400_000L
    private val now = 100 * dayMs

    @Test
    fun withoutAResetTheWindowIsUsed() {
        assertEquals(now - 14 * dayMs, ImportWindow.start(null, now, null))
        assertNull(ImportWindow.resetCutoff(null, now, null))
    }

    @Test
    fun aRecentResetCutsTheWindow() {
        val reset = now - dayMs
        assertEquals(reset, ImportWindow.start(null, now, reset))
        assertEquals(reset, ImportWindow.resetCutoff(null, now, reset))
    }

    @Test
    fun anOldResetNoLongerMatters() {
        val reset = now - 30 * dayMs
        assertEquals(now - 14 * dayMs, ImportWindow.start(now - dayMs, now, reset))
        assertNull(ImportWindow.resetCutoff(now - dayMs, now, reset))
    }

    @Test
    fun theStartStaysBeforeNow() {
        assertEquals(now - 1, ImportWindow.start(null, now, now + dayMs))
    }
}
