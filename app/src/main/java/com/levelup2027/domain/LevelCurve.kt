package com.levelup2027.domain

import kotlin.math.pow
import kotlin.math.roundToLong

data class LevelProgress(
    val level: Int,
    val xpIntoLevel: Long,
    val xpNeededForNext: Long,
) {
    val fraction: Float get() = xpIntoLevel.toFloat() / xpNeededForNext
}

object LevelCurve {
    /** Total XP needed to reach [level]. Level 0 starts at 0 XP. */
    fun xpForLevel(level: Int): Long {
        require(level >= 0) { "level must not be negative" }
        return (100.0 * level.toDouble().pow(1.6)).roundToLong()
    }

    fun levelForXp(xp: Long): Int {
        require(xp >= 0) { "xp must not be negative" }
        // Estimate with the inverse curve, then correct for rounding.
        var level = (xp / 100.0).pow(1.0 / 1.6).toInt()
        while (xpForLevel(level + 1) <= xp) level++
        while (level > 0 && xpForLevel(level) > xp) level--
        return level
    }

    fun progress(xp: Long): LevelProgress {
        val level = levelForXp(xp)
        val floor = xpForLevel(level)
        return LevelProgress(level, xp - floor, xpForLevel(level + 1) - floor)
    }
}
