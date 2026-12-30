package com.levelup2027.data

import com.levelup2027.domain.FocusGoal
import com.levelup2027.domain.FocusGoals

/**
 * Range and reference checks for the version 2 tables. They must accept everything the app
 * itself can write: a rejected own backup would be lost data. Log rows are allowed to point
 * at plan rows that no longer exist (undo can remove them).
 */
internal object BackupChecks {
    fun outOfRange(data: BackupData): String? {
        val p = data.plan
        val s = data.settings
        return when {
            !p.events.all { optionalDate(it.date) } -> "events"
            !p.sessions.all { date(it.date) && it.distanceM in 0..500_000 } -> "sessions"
            !p.trainingBlocks.all {
                it.startWeeksBefore in 0..104 && it.endWeeksBefore in 0..it.startWeeksBefore
            } -> "trainingBlocks"
            !p.exercises.all { it.ladderStep in 0..100 } -> "exercises"
            !p.routineItems.all {
                it.sets in 1..20 && it.minTarget in 0..10_000 && it.maxTarget in 0..10_000 &&
                    it.restSec in 0..3600
            } -> "routineItems"
            !p.routineDays.all { it.weekday in 1..7 && date(it.validFrom) } -> "routineDays"
            !p.roadmap.all { month(it.month) } -> "roadmap"
            !p.challenges.all { date(it.start) && it.target in 0..1_000_000 } -> "challenges"
            !p.rewards.all {
                it.threshold in 0..100_000 && optionalMoney(it.cost) && optionalDate(it.claimedOn)
            } -> "rewards"
            !p.chores.all { it.daysMask in 0..127 } -> "chores"
            !p.meals.all { it.proteinG in 0..1000 && it.kcal in 0..10_000 } -> "meals"
            !p.mealPlan.all { it.weekday in 1..7 } -> "mealPlan"
            !p.projects.all { it.month == null || month(it.month) } -> "projects"
            !p.reminders.all { it.timeMin in 0..1439 && it.daysMask in 0..127 } -> "reminders"
            !data.runLogs.all {
                date(it.date) && it.distanceM in 0..500_000 &&
                    (it.durationSec == null || it.durationSec in 0..172_800) &&
                    (it.effort == null || it.effort in 1..5)
            } -> "runLogs"
            !data.strengthSets.all {
                date(it.date) && it.setIndex in 0..1000 && it.value in 0..100_000 &&
                    (it.loadKg == null || it.loadKg in 0.0..2000.0)
            } -> "strengthSets"
            !data.bodyMetrics.all { date(it.date) && it.value in 0.0..1000.0 } -> "bodyMetrics"
            !data.choreLogs.all { date(it.date) } -> "choreLogs"
            !data.books.all { optionalDate(it.finishedOn) } -> "books"
            !data.trips.all { optionalDate(it.date) && optionalMoney(it.cost) } -> "trips"
            !data.careerLogs.all { date(it.date) && it.minutes in 0..1440 } -> "careerLogs"
            !data.reviews.all { date(it.start) } -> "reviews"
            !data.badges.all { date(it.date) } -> "badges"
            !data.blockTicks.all { date(it.date) } -> "blockTicks"
            s.proteinMinG !in 0..1000 || s.proteinMaxG !in 0..1000 || s.surplusMinKcal !in 0..5000 ||
                s.surplusMaxKcal !in 0..5000 || !optionalMoney(s.rewardBudget) ||
                !focus(s.focusWeek) || !focus(s.focusMonth) ||
                (s.healthImportFromMs != null && s.healthImportFromMs < 0) -> "settings"
            else -> null
        }
    }

    fun dangling(plan: PlanData): String? {
        val events = plan.events.map { it.id }.toSet()
        val exercises = plan.exercises.map { it.id }.toSet()
        val routines = plan.routines.map { it.id }.toSet()
        val meals = plan.meals.map { it.id }.toSet()
        val habits = plan.habits.map { it.id }.toSet()
        return when {
            plan.sessions.any { it.eventId != null && it.eventId !in events } -> "sessions"
            plan.trainingBlocks.any { it.eventId !in events } -> "trainingBlocks"
            plan.routineItems.any { it.routineId !in routines || it.exerciseId !in exercises } -> "routineItems"
            plan.routineDays.any { it.routineId != null && it.routineId !in routines } -> "routineDays"
            plan.mealPlan.any { it.mealId !in meals } -> "mealPlan"
            plan.reminders.any { it.habitId != null && it.habitId !in habits } -> "reminders"
            else -> null
        }
    }

    private fun date(value: Long) = value in 0L..100_000L

    private fun focus(goal: FocusGoal?) =
        goal == null || (date(goal.start) && goal.text.length <= FocusGoals.MAX_TEXT)

    private fun optionalDate(value: Long?) = value == null || date(value)

    private fun optionalMoney(value: Int?) = value == null || value in 0..1_000_000_000

    private fun month(value: Int) = value / 100 in 1900..9999 && value % 100 in 1..12
}
