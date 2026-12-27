package com.levelup2027.domain

import com.levelup2027.data.DayTemplate
import com.levelup2027.data.HabitLog
import com.levelup2027.data.PlanData
import com.levelup2027.data.TemplateBlock
import com.levelup2027.data.WeekdayAssignment
import java.time.LocalDate

fun day(text: String): Long = LocalDate.parse(text).toEpochDay()

fun log(date: Long, habitId: String, xp: Int = 10) =
    HabitLog(date, habitId, Level.NORMAL, xp, Category.LIFE, habitId, 0L)

fun block(
    id: String,
    start: Int,
    end: Int,
    template: String = "office",
    kind: BlockKind = BlockKind.NORMAL,
) = TemplateBlock(id, id, template, start, end, id, kind)

/** "office" on weekdays, "weekend" otherwise, plus a late template. */
fun plan() = PlanData(
    templates = listOf(DayTemplate("office", "Office"), DayTemplate("weekend", "Weekend"), DayTemplate("late", "Late")),
    blocks = listOf(
        block("wash", 390, 420),
        block("run", 420, 465),
        block("commute", 600, 645, kind = BlockKind.COMMUTE),
        block("work", 690, 1290, kind = BlockKind.WORK),
        block("lateWash", 420, 450, "late"),
        block("lateMove", 450, 470, "late"),
        block("lateCommute", 645, 690, "late", BlockKind.COMMUTE),
        block("long", 450, 510, "weekend"),
    ),
    assignments = (1..7).map { WeekdayAssignment(it, 0L, if (it <= 5) "office" else "weekend") },
)
