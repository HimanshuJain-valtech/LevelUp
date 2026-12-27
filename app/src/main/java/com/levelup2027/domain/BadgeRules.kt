package com.levelup2027.domain

import java.time.LocalDate
import kotlin.math.max
import kotlin.math.min

/** Badges give no XP and are never removed. None reward skipping rest or sleep. */
enum class Badge(val id: String) {
    FIRST_LOG("first-log"),
    STREAK_2("streak-2"),
    STREAK_4("streak-4"),
    STREAK_8("streak-8"),
    STREAK_12("streak-12"),
    STREAK_26("streak-26"),
    LEVEL_5("level-5"),
    LEVEL_10("level-10"),
    LEVEL_20("level-20"),
    LEVEL_30("level-30"),
    RUN_5K("run-5k"),
    RUN_10K("run-10k"),
    RACE_10K("race-10k"),
    PUSHUP_10("pushup-10"),
    PULLUP_1("pullup-1"),
    HANG_60("hang-60"),
    KRIYA_10("kriya-10"),
    KRIYA_50("kriya-50"),
    KRIYA_100("kriya-100"),
    BOOKS_5("books-5"),
    TRIPS_6("trips-6"),
    OBSTACLE("obstacle"),
}

object BadgeRules {
    /** The longest streak reached so far, so that a later gap takes nothing away. */
    fun bestStreak(data: Snapshot, today: Long): Int {
        val first = data.logs.minOfOrNull { it.date } ?: return 0
        var week = ConsistencyStats.periodStart(Period.WEEK, first)
        var best = 0
        while (week <= today) {
            val end = LocalDate.ofEpochDay(min(week + 6, today))
            best = max(best, StreakEngine.evaluate(data.logs, data.plan.policies, end).streakWeeks)
            week += 7
        }
        return best
    }

    fun level(data: Snapshot, defaultCap: Int): Int =
        LevelCurve.levelForXp(XpEngine.totalXp(data.logs, data.days, defaultCap))

    fun earned(data: Snapshot, today: Long, defaultCap: Int): Set<Badge> {
        val streak = bestStreak(data, today)
        val level = level(data, defaultCap)
        val longest = data.runs.filter { !it.hidden }.maxOfOrNull { it.distanceM } ?: 0
        val kriya = data.logs.count { it.habitId == HabitIds.KRIYA && it.xp > 0 }
        val exercises = data.plan.exercises.associateBy { it.id }

        fun ladder(exerciseId: String, name: String, step: Int): Boolean {
            val exercise = exercises[exerciseId] ?: return false
            return exercise.ladder == name && exercise.ladderStep >= step
        }

        val raced = data.plan.events.any { event ->
            event.type == EventType.RACE_10K && (
                event.result.isNotBlank() ||
                    data.runs.any { !it.hidden && it.date == event.date && it.distanceM >= 10_000 }
                )
        }

        val checks = mapOf(
            Badge.FIRST_LOG to (data.logs.isNotEmpty() || data.runs.isNotEmpty() || data.sets.isNotEmpty()),
            Badge.STREAK_2 to (streak >= 2),
            Badge.STREAK_4 to (streak >= 4),
            Badge.STREAK_8 to (streak >= 8),
            Badge.STREAK_12 to (streak >= 12),
            Badge.STREAK_26 to (streak >= 26),
            Badge.LEVEL_5 to (level >= 5),
            Badge.LEVEL_10 to (level >= 10),
            Badge.LEVEL_20 to (level >= 20),
            Badge.LEVEL_30 to (level >= 30),
            Badge.RUN_5K to (longest >= 5_000),
            Badge.RUN_10K to (longest >= 10_000),
            Badge.RACE_10K to raced,
            Badge.PUSHUP_10 to data.sets.any { it.value >= 10 && ladder(it.exerciseId, "push-up", 3) },
            Badge.PULLUP_1 to data.sets.any { it.value >= 1 && ladder(it.exerciseId, "pull-up", 4) },
            Badge.HANG_60 to data.sets.any {
                it.unit == ExerciseUnit.SECONDS && it.value >= 60 && it.exerciseName.contains("hang", ignoreCase = true)
            },
            Badge.KRIYA_10 to (kriya >= 10),
            Badge.KRIYA_50 to (kriya >= 50),
            Badge.KRIYA_100 to (kriya >= 100),
            Badge.BOOKS_5 to (data.books.count { it.status == BookStatus.DONE } >= 5),
            Badge.TRIPS_6 to (data.trips.count { it.status == TripStatus.DONE } >= 6),
            Badge.OBSTACLE to data.plan.events.any { it.type == EventType.OBSTACLE && it.result.isNotBlank() },
        )
        return checks.filterValues { it }.keys
    }
}
