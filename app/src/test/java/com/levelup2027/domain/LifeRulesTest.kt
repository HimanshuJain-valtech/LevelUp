package com.levelup2027.domain

import com.levelup2027.data.BodyMetric
import com.levelup2027.data.Challenge
import com.levelup2027.data.Event
import com.levelup2027.data.Meal
import com.levelup2027.data.MealPlan
import com.levelup2027.data.PlanData
import com.levelup2027.data.Review
import com.levelup2027.data.RunLog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LifeRulesTest {
    private val monday = day("2027-03-01")

    private fun kept(date: Long) = listOf(log(date, "a"), log(date, "b"), log(date, HabitIds.KRIYA))

    private fun weight(date: String, kg: Double) =
        BodyMetric(date, day(date), MetricType.WEIGHT_KG, kg)

    @Test
    fun consistencyStartsAtTheFirstLog() {
        val data = Snapshot(logs = kept(monday + 2) + log(monday + 3, "a"))
        val result = ConsistencyStats.consistency(data, Bucket(monday, monday + 6), monday + 4)
        assertEquals(Consistency(1, 3), result)
        assertNull(ConsistencyStats.consistency(Snapshot(), Bucket(monday, monday + 6), monday + 4))
    }

    @Test
    fun missingDataIsNotZero() {
        val week = Bucket(monday, monday + 6)
        assertNull(ConsistencyStats.runDoneM(Snapshot(), week))
        assertNull(ConsistencyStats.sleepAvgMin(Snapshot(), week))
        assertNull(ConsistencyStats.careerMin(Snapshot(), week))
        assertNull(ConsistencyStats.metricAvg(Snapshot(), MetricType.WAIST_CM, week))
    }

    @Test
    fun monthBucketsCoverTheMonthOnce() {
        val buckets = ConsistencyStats.buckets(Period.MONTH, monday)
        assertEquals(monday, buckets.first().from)
        assertEquals(day("2027-03-31"), buckets.last().to)
        buckets.zipWithNext().forEach { (a, b) -> assertEquals(a.to + 1, b.from) }
    }

    @Test
    fun weightAdviceFollowsTheTrend() {
        val today = day("2027-03-15")
        fun advice(later: Double) =
            WeightTrend.advice(listOf(weight("2027-03-01", 60.0), weight("2027-03-08", later)), today)
        assertEquals(WeightAdvice.MORE, advice(60.0))
        assertEquals(WeightAdvice.STEADY, advice(60.3))
        assertEquals(WeightAdvice.LESS, advice(60.8))
        assertNull(WeightTrend.advice(listOf(weight("2027-03-08", 60.0)), today))
        assertNull(
            WeightTrend.advice(
                listOf(weight("2027-01-18", 60.0), weight("2027-01-25", 60.0)),
                day("2027-02-01"),
            ),
        )
    }

    @Test
    fun raceBadgeNeedsTheDistanceOrAResult() {
        val date = day("2027-02-07")
        val event = Event("e", "10K", EventType.RACE_10K, date)
        fun earned(events: List<Event>, metres: Int) = BadgeRules.earned(
            Snapshot(plan = PlanData(events = events), runs = listOf(RunLog("r", date, metres))),
            date,
            120,
        )
        assertFalse(Badge.RACE_10K in earned(listOf(event), 9_000))
        assertTrue(Badge.RACE_10K in earned(listOf(event), 10_000))
        assertTrue(Badge.RACE_10K in earned(listOf(event.copy(result = "Done")), 9_000))
        assertTrue(Badge.RUN_5K in earned(emptyList(), 5_000))
        assertFalse(Badge.RUN_10K in earned(emptyList(), 9_999))
    }

    @Test
    fun challengeCountsOnlyItsPeriod() {
        val challenge = Challenge("c", "Kriya", Period.WEEK, monday, ChallengeMetric.HABIT_COUNT, 5)
        val data = Snapshot(logs = kept(monday) + kept(monday + 6) + kept(monday + 7))
        assertEquals(2, ChallengeProgress.value(challenge, data))
    }

    @Test
    fun groceriesAreMergedByName() {
        val meals = listOf(
            Meal("a", "A", MealSlot.LUNCH, 10, 100, "Curd, rice"),
            Meal("b", "B", MealSlot.DINNER, 20, 200, "curd, roti"),
        )
        val plan = listOf(MealPlan(1, MealSlot.LUNCH, "a"), MealPlan(1, MealSlot.DINNER, "b"))
        val list = GroceryList.build(meals, plan)
        assertEquals(listOf("Curd", "rice", "roti"), list.map { it.name })
        assertEquals(2, list.first().meals)
        assertEquals(MealTotals(30, 300), GroceryList.dayTotals(meals, plan, 1))
    }

    @Test
    fun weeklyReviewIsDueOnSundayUntilSaved() {
        val sunday = monday + 6
        assertTrue(ReviewFacts.isWeeklyDue(Snapshot(), sunday))
        assertFalse(ReviewFacts.isWeeklyDue(Snapshot(), sunday - 1))
        assertFalse(ReviewFacts.isWeeklyDue(Snapshot(reviews = listOf(Review(Period.WEEK, monday))), sunday))
    }
}
