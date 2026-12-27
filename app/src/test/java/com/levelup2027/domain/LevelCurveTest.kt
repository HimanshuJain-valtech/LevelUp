package com.levelup2027.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class LevelCurveTest {
    @Test
    fun totalsFollowTheCurve() {
        assertEquals(0L, LevelCurve.xpForLevel(0))
        assertEquals(100L, LevelCurve.xpForLevel(1))
        assertEquals(303L, LevelCurve.xpForLevel(2))
        assertEquals(3981L, LevelCurve.xpForLevel(10))
    }

    @Test
    fun levelChangesExactlyAtTheThreshold() {
        assertEquals(0, LevelCurve.levelForXp(0))
        assertEquals(0, LevelCurve.levelForXp(99))
        assertEquals(1, LevelCurve.levelForXp(100))
        for (level in 1..100) {
            val threshold = LevelCurve.xpForLevel(level)
            assertEquals(level - 1, LevelCurve.levelForXp(threshold - 1))
            assertEquals(level, LevelCurve.levelForXp(threshold))
        }
    }

    @Test
    fun progressIsMeasuredWithinTheCurrentLevel() {
        assertEquals(LevelProgress(0, 50, 100), LevelCurve.progress(50))
        assertEquals(LevelProgress(1, 0, 203), LevelCurve.progress(100))
        assertEquals(0.5f, LevelCurve.progress(50).fraction, 0.001f)
    }

    @Test(expected = IllegalArgumentException::class)
    fun negativeXpIsRejected() {
        LevelCurve.levelForXp(-1)
    }
}
