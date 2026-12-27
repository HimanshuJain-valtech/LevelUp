package com.levelup2027.data

import java.time.Instant
import java.time.LocalDate

object Csv {
    /** Quotes every text cell and defuses values a spreadsheet could run as a formula. */
    fun cell(value: String): String {
        val risky = value.isNotEmpty() && value[0] in "=+-@\t\r\n"
        val safe = if (risky) "'$value" else value
        return "\"" + safe.replace("\"", "\"\"") + "\""
    }

    fun habitLogs(logs: List<HabitLog>): String = buildString {
        append("date,habit_id,habit,category,level,xp,updated_at\r\n")
        logs.sortedWith(compareBy({ it.date }, { it.habitId })).forEach { log ->
            val cells = listOf(
                cell(LocalDate.ofEpochDay(log.date).toString()),
                cell(log.habitId),
                cell(log.habitName),
                cell(log.category.name),
                cell(log.level.name),
                log.xp.toString(),
                cell(Instant.ofEpochMilli(log.updatedAt).toString()),
            )
            append(cells.joinToString(",")).append("\r\n")
        }
    }
}
