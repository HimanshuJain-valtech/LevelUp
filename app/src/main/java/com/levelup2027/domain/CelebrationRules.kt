package com.levelup2027.domain

import com.levelup2027.data.Habit
import com.levelup2027.data.HabitLog

/** What has already been celebrated. Null level or badges means "not recorded yet". */
data class CelebrationMarks(val level: Int?, val badges: Set<String>?, val day: Long?)

data class CelebrationInput(val level: Int, val badges: Set<String>, val today: Long, val allDone: Boolean)

/** Everything to celebrate at once, shown in one dialog. */
data class Celebration(val level: Int? = null, val badges: Set<String> = emptySet(), val day: Boolean = false) {
    val isEmpty: Boolean get() = level == null && badges.isEmpty() && !day

    operator fun plus(other: Celebration): Celebration =
        Celebration(other.level ?: level, badges + other.badges, day || other.day)
}

data class CelebrationDecision(val celebration: Celebration, val marks: CelebrationMarks)

object CelebrationRules {
    /** Every active habit except sleep has a log today, and there is at least one. */
    fun allDone(habits: List<Habit>, logs: List<HabitLog>, today: Long): Boolean {
        val active = habits.filter { it.status == HabitStatus.ACTIVE && it.id != HabitIds.SLEEP }
        val logged = logs.filter { it.date == today }.map { it.habitId }.toSet()
        return active.isNotEmpty() && active.all { it.id in logged }
    }

    /**
     * Marks only move forward, so nothing is celebrated twice. The first run records what is
     * already there without celebrating it.
     */
    fun decide(marks: CelebrationMarks, input: CelebrationInput): CelebrationDecision {
        val silent = marks.level == null || marks.badges == null
        val dayIsNew = input.allDone && (marks.day == null || input.today > marks.day)
        val next = CelebrationMarks(
            level = maxOf(marks.level ?: input.level, input.level),
            badges = marks.badges.orEmpty() + input.badges,
            day = if (dayIsNew) input.today else marks.day,
        )
        val celebration = if (silent) {
            Celebration()
        } else {
            Celebration(
                level = input.level.takeIf { it > (marks.level ?: it) },
                badges = input.badges - marks.badges.orEmpty(),
                day = dayIsNew,
            )
        }
        return CelebrationDecision(celebration, next)
    }
}
