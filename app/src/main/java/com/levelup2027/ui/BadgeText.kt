package com.levelup2027.ui

import com.levelup2027.R
import com.levelup2027.domain.Badge

fun Badge.labelRes(): Int = when (this) {
    Badge.FIRST_LOG -> R.string.badge_first_log
    Badge.STREAK_2 -> R.string.badge_streak_2
    Badge.STREAK_4 -> R.string.badge_streak_4
    Badge.STREAK_8 -> R.string.badge_streak_8
    Badge.STREAK_12 -> R.string.badge_streak_12
    Badge.STREAK_26 -> R.string.badge_streak_26
    Badge.LEVEL_5 -> R.string.badge_level_5
    Badge.LEVEL_10 -> R.string.badge_level_10
    Badge.LEVEL_20 -> R.string.badge_level_20
    Badge.LEVEL_30 -> R.string.badge_level_30
    Badge.RUN_5K -> R.string.badge_run_5k
    Badge.RUN_10K -> R.string.badge_run_10k
    Badge.RACE_10K -> R.string.badge_race_10k
    Badge.PUSHUP_10 -> R.string.badge_pushup_10
    Badge.PULLUP_1 -> R.string.badge_pullup_1
    Badge.HANG_60 -> R.string.badge_hang_60
    Badge.KRIYA_10 -> R.string.badge_kriya_10
    Badge.KRIYA_50 -> R.string.badge_kriya_50
    Badge.KRIYA_100 -> R.string.badge_kriya_100
    Badge.BOOKS_5 -> R.string.badge_books_5
    Badge.TRIPS_6 -> R.string.badge_trips_6
    Badge.OBSTACLE -> R.string.badge_obstacle
}
