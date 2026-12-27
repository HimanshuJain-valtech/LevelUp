package com.levelup2027.domain

import com.levelup2027.data.BlockOverride
import com.levelup2027.data.DayChoice
import com.levelup2027.data.PlanData
import java.time.DayOfWeek
import java.time.LocalDate

data class LateNight(val homeMin: Int, val asleepMin: Int, val wakeMin: Int)

data class LateChange(val choice: DayChoice?, val overrides: List<BlockOverride>)

object LateNightAdvisor {
    private const val WIND_DOWN_MIN = 45
    private const val SLEEP_MIN = 450
    private const val NOON = 720

    /** A finish time before noon is read as after midnight. */
    fun advise(finishMin: Int, usualWakeMin: Int = 390, commuteMin: Int = 45): LateNight {
        val finish = if (finishMin < NOON) finishMin + 1440 else finishMin
        val home = finish + commuteMin
        val asleep = home + WIND_DOWN_MIN
        val needed = asleep + SLEEP_MIN - 1440
        // Round only a sleep-driven wake, so an unchanged morning equals the usual wake.
        val wake = if (needed <= usualWakeMin) usualWakeMin else (needed + 14) / 15 * 15
        return LateNight(home, asleep, wake)
    }

    /**
     * Changes for [date] (tomorrow): weekdays switch to the Late template, then the morning
     * blocks move later so the first one starts at [wakeMin]. Free time shrinks to fit before
     * the commute or work. Hand-edited blocks stay put. Earlier automatic changes for the date
     * are ignored, so the caller replaces them with the result.
     */
    fun changesFor(date: Long, wakeMin: Int, plan: PlanData, newId: () -> String): LateChange {
        val day = LocalDate.ofEpochDay(date).dayOfWeek
        val weekend = day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY
        val hasLate = plan.templates.any { it.id == TemplateIds.LATE && !it.archived }
        val choice = if (!weekend && hasLate) DayChoice(date, TemplateIds.LATE) else null
        val clean = plan.copy(overrides = plan.overrides.filterNot { it.date == date && !it.byUser })
        val switched = if (choice == null) {
            clean
        } else {
            clean.copy(choices = clean.choices.filter { it.date != date } + choice)
        }

        val blocks = DayPlanner.resolve(date, switched).blocks
        val first = blocks.firstOrNull() ?: return LateChange(choice, emptyList())
        val delta = maxOf(0, wakeMin - first.fields.startMin)
        val anchor = blocks.indexOfFirst { it.fields.kind == BlockKind.COMMUTE || it.fields.kind == BlockKind.WORK }
        val morning = if (anchor >= 0) blocks.take(anchor) else blocks.filter { it.fields.startMin < NOON }
        if (delta == 0) return LateChange(choice, emptyList())

        val anchorStart = if (anchor >= 0) blocks[anchor].fields.startMin else null
        val overrides = morning
            .filter { !it.userEdited && it.lineageId != null }
            .map {
                val start = (it.fields.startMin + delta).coerceIn(0, 2880)
                var end = (it.fields.endMin + delta).coerceIn(0, 2880)
                if (it.fields.kind == BlockKind.FREE && anchorStart != null) end = minOf(end, anchorStart)
                if (end <= start && it.fields.kind == BlockKind.FREE) {
                    BlockOverride(
                        id = newId(),
                        date = date,
                        lineageId = it.lineageId,
                        action = OverrideAction.SKIP,
                        byUser = false,
                    )
                } else {
                    BlockOverride(
                        id = newId(),
                        date = date,
                        lineageId = it.lineageId,
                        action = OverrideAction.EDIT,
                        startMin = start,
                        endMin = end,
                        title = it.fields.title,
                        kind = it.fields.kind,
                        habitId = it.fields.habitId,
                        byUser = false,
                    )
                }
            }
        return LateChange(choice, overrides)
    }
}
