package com.levelup2027.domain

import com.levelup2027.data.DayRecord
import com.levelup2027.data.HabitLog
import kotlin.math.min
import kotlin.math.roundToInt

object XpEngine {
    fun xpFor(level: Level, xpNormal: Int): Int = when (level) {
        Level.MIN -> (xpNormal * 0.6).roundToInt()
        Level.BONUS -> (xpNormal * 1.2).roundToInt()
        Level.NORMAL, Level.REST -> xpNormal
    }

    /** Levels offered as one-tap buttons. Rest is only for Move on a rest-day template. */
    fun allowedLevels(habitId: String, hasBonus: Boolean, restDay: Boolean): List<Level> = buildList {
        add(Level.MIN)
        add(Level.NORMAL)
        if (hasBonus) add(Level.BONUS)
        if (restDay && habitId == HabitIds.MOVE) add(Level.REST)
    }

    /** The level a single tap logs. [levels] must not be empty. */
    fun defaultLevel(levels: List<Level>): Level = when {
        Level.REST in levels -> Level.REST
        Level.NORMAL in levels -> Level.NORMAL
        else -> levels.first()
    }

    /** One log per habit counts, then the day's cap applies. */
    fun dayTotal(logs: List<HabitLog>, cap: Int): Int =
        min(logs.distinctBy { it.habitId }.sumOf { it.xp }, cap)

    fun totalXp(logs: List<HabitLog>, days: List<DayRecord>, defaultCap: Int): Long {
        val caps = days.associate { it.date to it.capSnapshot }
        return logs.groupBy { it.date }.entries.sumOf { (date, dayLogs) ->
            dayTotal(dayLogs, caps[date] ?: defaultCap).toLong()
        }
    }
}
